#!/usr/bin/env bash
# Read-only Stable release preflight. Does not sign or publish. Run after CI succeeds.
set -euo pipefail
[[ $# == 4 ]] || { echo "Usage: $0 OWNER/REPO SHA VALIDATION_RUN DEVICE_RUN" >&2; exit 64; }
repo="$1" sha="$2" validation="$3" device="$4"
[[ "$sha" =~ ^[0-9a-f]{40}$ && "$validation" =~ ^[0-9]+$ && "$device" =~ ^[0-9]+$ ]]
[[ "$validation" != "$device" ]]
version="$(sed -nE "s/.*versionName '([^']+)'.*/\\1/p" app/build.gradle)"
[[ "$version" =~ ^[0-9]+\.[0-9]+$ ]]
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
for id in "$validation" "$device"; do
  gh api "repos/$repo/actions/runs/$id" > "$work/$id.json"
  gh api "repos/$repo/actions/runs/$id/jobs?per_page=100" > "$work/$id-jobs.json"
done
python3 - "$work" "$sha" "$version" "$validation" "$device" <<'PY'
import json,sys,pathlib
work,sha,version,validation,device=sys.argv[1:]
work=pathlib.Path(work)
for ident,workflow in [(validation,"android.yml"),(device,"device.yml")]:
    run=json.loads((work/(ident+".json")).read_text())
    assert run["head_sha"]==sha and run["head_branch"]=="metal-prices-"+version+"-stable", "Wrong commit/branch"
    assert run["path"].split("@")[0]==".github/workflows/"+workflow
    assert run["status"]=="completed" and run["conclusion"]=="success"
    jobs=json.loads((work/(ident+"-jobs.json")).read_text())["jobs"]
    assert jobs and all(j["conclusion"]=="success" for j in jobs)
    if workflow=="device.yml":
        assert any("36" in j["name"] for j in jobs) and any("37" in j["name"] for j in jobs)
print("Stable gates verified for exact commit",sha,"version",version)
PY
