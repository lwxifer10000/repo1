#!/usr/bin/env python3
"""Independent, public endpoint coverage report. Does not read customer data or credentials."""
import argparse, datetime, json, math, pathlib, urllib.request, urllib.error
CODES=("XAU","XAG","XPD","XPT")
NAMES=("gold","silver","palladium","platinum")
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args,**kwargs): return None
opener=urllib.request.build_opener(NoRedirect())
def get(url):
    req=urllib.request.Request(url,headers={"User-Agent":"MetalPrices/11.23 (health check)","Accept":"application/json"})
    with opener.open(req,timeout=15) as f:
        data=f.read(8_000_001)
        if len(data)>8_000_000: raise ValueError("response size")
        return json.loads(data)
def positive(v):
    if isinstance(v,bool):return False
    try:return math.isfinite(float(v)) and float(v)>0
    except (ValueError,TypeError,OverflowError):return False
def gold():
    found=[]
    for c in CODES:
        try:
            q=get("https://api.gold-api.com/price/"+c)
            if positive(q.get("price")) and q.get("updatedAt") and q.get("symbol",c)==c:found.append(c)
        except Exception:pass
    return found
def goldprice():
    def read(url):
        return {q["symbol"] for q in get(url)["symbols"] if q.get("symbol") in CODES and q.get("quote_currency")=="USD" and q.get("unit")=="troy_ounce" and q.get("contract_type")=="spot" and not q.get("is_stale",True) and positive(q.get("price")) and q.get("computed_at")}
    try:
        found=read("https://api.goldprice.dev/v1/prices")
        if found:return sorted(found)
    except urllib.error.HTTPError as e:
        if e.code not in (400,404,410):raise
    found=set()
    for c in CODES:
        try:found.update(read("https://api.goldprice.dev/v1/prices?symbol="+c+"-USD-SPOT")&{c})
        except urllib.error.HTTPError as e:
            if e.code in (401,403,429,503):break
        except Exception:pass
    return sorted(found)
def xaus():
    r=get("https://xaus.com/api/v1/spot?currency=USD&unit=oz&compact=1")
    return ["XAU"] if r.get("data_state",{}).get("status")=="fresh" and r.get("stale") is False and r.get("price_as_of") and positive(r.get("spot_usd_oz")) and r.get("xau",{}).get("currency")=="USD" and r.get("xau",{}).get("unit")=="troy_oz" else []
def ounceprice():
    m=get("https://ounceprice.com/data/spot.json")["metals"]
    return [c for c,n in zip(CODES,NAMES) if positive(m[n]["latest"].get("usd")) and m[n]["latest"].get("date")]
def fx():
    r=get("https://api.frankfurter.dev/v1/latest?base=USD&symbols=RON,EUR")
    return [k for k in ("RON","EUR") if positive(r["rates"].get(k)) and r.get("date")]
def hawk():
    import csv
    with opener.open(urllib.request.Request("https://ouncehawk.com/csv/precious-metals-spot.csv",headers={"User-Agent":"MetalPrices/11.30 (health check)","Accept":"text/csv"}),timeout=15) as f:
        rows=list(csv.DictReader(f.read(65536).decode("utf-8-sig").splitlines()))
    print("OunceHawk CC BY 4.0",[(r.get("symbol"),r.get("updated_utc"),r.get("source_url")) for r in rows[:4]])
    if not rows or list(rows[0])!="symbol,metal,spot_usd_oz,price_per_gram_usd,price_per_kg_usd,best_dealer_premium_pct,updated_utc,source_url".split(","):
        print("OunceHawk schema",list(rows[0]) if rows else [])
        return []
    return [r["symbol"] for r in rows if positive(r["price_per_gram_usd"]) and abs(float(r["spot_usd_oz"])/31.1034768-float(r["price_per_gram_usd"]))<=max(.011,.001*float(r["price_per_gram_usd"])) and r.get("symbol") in CODES and positive(r.get("spot_usd_oz")) and r.get("updated_utc") and r.get("source_url")]
def candidate():
    data=get("https://metalmetric.com/api/gpt?action=spot_prices&metal=all")
    prices=data.get("prices",{})
    return [c for c in ("XPD","XPT") if isinstance(prices.get(c),dict) and positive(prices[c].get("usd_per_oz")) and prices[c].get("timestamp")]
def main():
    parser=argparse.ArgumentParser();parser.add_argument("--output",default="provider-health.json");parser.add_argument("--require-coverage",action="store_true");args=parser.parse_args()
    checks={};coverage=set()
    for name,method,expected in [("ouncehawk",hawk,CODES),("candidate_only",candidate,("XPD","XPT")),("gold_api",gold,CODES),("goldprice_dev",goldprice,CODES),("ounceprice_daily",ounceprice,CODES),("xaus_gold",xaus,("XAU",)),("frankfurter_fx",fx,("RON","EUR"))]:
        try:
            found=method();missing=sorted(set(expected)-set(found));checks[name]={"available":sorted(found),"missing":missing,"status":"ok" if not missing else "partial" if found else "unavailable"}
            if name in ("gold_api","goldprice_dev","xaus_gold","ouncehawk"):coverage.update(found)
        except Exception as e:checks[name]={"available":[],"missing":list(expected),"status":"unavailable","error":type(e).__name__+str(getattr(e,"code",""))}
    redundancy={c:sum(c in checks[name]["available"] for name in ("gold_api","goldprice_dev","xaus_gold","ouncehawk")) for c in CODES}
    report={"spot_source_count":redundancy,"utc":datetime.datetime.now(datetime.timezone.utc).isoformat(),"sources":checks,"spot_coverage":sorted(coverage),"missing_spot":sorted(set(CODES)-coverage),"fx_complete":checks["frankfurter_fx"]["status"]=="ok"}
    pathlib.Path(args.output).write_text(json.dumps(report,indent=2)+"\n")
    print(json.dumps(report,indent=2))
    if args.require_coverage and (report["missing_spot"] or not report["fx_complete"]):raise SystemExit(1)
if __name__=="__main__":main()
