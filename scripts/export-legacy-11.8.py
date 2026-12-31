#!/usr/bin/env python3
"""Read-only local recovery from an explicitly connected, authorized Metal Prices 11.8 device."""
import argparse, base64, json, math, mimetypes, os, re, shlex, subprocess, sys
import uuid, xml.etree.ElementTree as ET
from pathlib import Path
from urllib.parse import urlparse

PACKAGE = "ro.spotpatru"
COLLECTIONS = ("hold33", "alerts33", "sales38", "history37", "alerts38")
SETTINGS = ("currency", "provider", "auto44", "interval47", "bg47", "portfolio42", "privacy38", "hide45")
MAX_ATTACH = 24 * 1024 * 1024

def require(condition, message):
    if not condition: raise ValueError(message)

def number(value, lower=0, strict=False):
    return isinstance(value, (int, float)) and not isinstance(value, bool) and math.isfinite(value) and (value > lower if strict else value >= lower)

def parse_preferences(xml):
    require(len(xml) <= 48 * 1024 * 1024, "Preferences exceed recovery limit")
    root = ET.fromstring(xml)
    require(root.tag == "map", "Invalid Android preferences")
    result = {}
    for child in root:
        key = child.get("name")
        if key not in COLLECTIONS + SETTINGS: continue  # No API credentials, locks or other secrets.
        require(key not in result, "Duplicate preference")
        if child.tag == "string": result[key] = child.text or ""
        elif child.tag == "boolean": result[key] = child.get("value") == "true"
        elif child.tag == "int": result[key] = int(child.get("value"))
        else: raise ValueError("Unexpected preference type")
    return result

def make_backup(xml, read_attachment):
    prefs = parse_preferences(xml)
    result = {"schema": 2, "settings": {}, "attachments": {}}
    total = 0
    for collection in COLLECTIONS:
        records = json.loads(prefs.get(collection, "[]"))
        require(isinstance(records, list) and len(records) <= 10000 and all(isinstance(x, dict) for x in records), "Invalid " + collection)
        result[collection] = records
        for record in records:
            if collection == "history37":
                require(number(record.get("time"), strict=True) and number(record.get("value")) and number(record.get("cost")), "Invalid history record")
                continue
            if collection == "alerts38": continue
            require(type(record.get("m")) is int and 0 <= record["m"] <= 4, "Invalid metal")
            if collection == "alerts33":
                require(number(record.get("v"), strict=True), "Invalid alert")
                record["fired"] = False
                continue
            require(number(record.get("g"), strict=True) and number(record.get("p"), strict=True) and record["p"] <= 1000 and number(record.get("cost")), "Invalid holding")
            if collection == "sales38":
                require(number(record.get("sale")) and number(record.get("sold"), strict=True), "Invalid sale")
            for key in ("photo45", "invoice45"):
                uri = record.get(key)
                if not uri: continue
                require(isinstance(uri, str) and urlparse(uri).scheme == "content" and not any(c in uri for c in "\r\n\x00"), "Unsupported document URI; save the original file manually")
                data, mime = read_attachment(uri, key, MAX_ATTACH-total)
                require(data and total+len(data) <= MAX_ATTACH, "Document missing, empty or over backup limit")
                total += len(data)
                ident = str(uuid.uuid4())
                result["attachments"][ident] = {"mime": mime, "data": base64.b64encode(data).decode("ascii")}
                record[key] = "backup119:" + ident
    for key in SETTINGS:
        if key not in prefs: continue
        val = prefs[key]
        if key in ("currency","portfolio42") and val in ("RON","EUR","USD"): result["settings"][key] = val
        elif key in ("auto44","bg47","privacy38","hide45") and type(val) is bool: result["settings"][key] = val
        elif key == "provider" and type(val) is int and 0 <= val <= 5: result["settings"][key] = val
        elif key == "interval47" and type(val) is int and val in (15,30,60): result["settings"][key] = val
    return result

def adb_read(args, max_bytes=48*1024*1024):
    # Stream stdout to enforce a strict size limit. Do not expose private payload or URI in errors.
    proc = subprocess.Popen(args, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
    try:
        # timeout for stalled device commands handled by the system timeout wrapper
        data = proc.stdout.read(max_bytes + 1)
        if len(data) > max_bytes: raise ValueError("Input exceeds safe size limit")
        if proc.wait(timeout=10) != 0: raise ValueError("ADB read failed")
        return data
    finally:
        if proc.poll() is None: proc.kill(); proc.wait()

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", required=True, type=Path, help="new local JSON file (contains sensitive financial records)")
    parser.add_argument("--serial", help="explicit ADB device serial if more than one device")
    parser.add_argument("--attachment-map", type=Path, help="optional JSON map of content URIs to local copies of original files")
    args = parser.parse_args()
    require(not args.output.exists(), "Output already exists; choose a fresh path")
    cmd = ["timeout", "45", "adb"] + (["-s", args.serial] if args.serial else [])
    meta = adb_read(cmd + ["shell", "dumpsys", "package", PACKAGE], 4*1024*1024).decode("utf-8", "replace")
    require(re.search(r"\bversionCode=107\b", meta), "Expected installed Metal Prices 11.8 (versionCode 107)")
    xml = adb_read(cmd + ["exec-out", "run-as", PACKAGE, "cat", "shared_prefs/quotes.xml"])
    manual = json.loads(args.attachment_map.read_text()) if args.attachment_map else {}
    require(isinstance(manual, dict), "Invalid document map")
    def attachment(uri, key, maximum):
        require(maximum > 0, "Attachment limit exceeded")
        mime = "application/pdf" if key == "invoice45" else "image/jpeg"
        if uri in manual:
            file = Path(manual[uri])
            require(file.is_file() and file.stat().st_size <= maximum, "Manual document missing or too large")
            return file.read_bytes(), mimetypes.guess_type(file.name)[0] or mime
        command = shlex.join(["run-as", PACKAGE, "content", "read", "--uri", uri])
        try: return adb_read(cmd + ["exec-out", command], maximum), mime
        except ValueError: raise ValueError("A document cannot be read; copy original documents and use --attachment-map before uninstalling") from None
    data = make_backup(xml, attachment)
    encoded = json.dumps(data, ensure_ascii=False, allow_nan=False, separators=(",",":")).encode()
    fd = os.open(args.output, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
    try:
        with os.fdopen(fd, "wb") as stream:
            stream.write(encoded); stream.flush(); os.fsync(stream.fileno())
        require(json.loads(args.output.read_bytes()) == data, "Backup verification failed")
    except BaseException:
        args.output.unlink(missing_ok=True)
        raise
    print("Verified local backup:", ", ".join(f"{k}={len(data[k])}" for k in COLLECTIONS), f"attachments={len(data['attachments'])}")
    print("Keep this private JSON file and a second copy. No device data was changed or removed.")

if __name__ == "__main__":
    try: main()
    except Exception as exc:
        # Never print XML, credential values, or document URI.
        print("Recovery stopped:", str(exc) if isinstance(exc, ValueError) and not isinstance(exc, json.JSONDecodeError) else type(exc).__name__, file=sys.stderr)
        sys.exit(1)
