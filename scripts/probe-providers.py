#!/usr/bin/env python3
"""Independent, public endpoint coverage report. Does not read customer data or credentials."""
import argparse, datetime, json, math, pathlib, urllib.request, urllib.error
CODES=("XAU","XAG","XPD","XPT")
NAMES=("gold","silver","palladium","platinum")
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args,**kwargs): return None
opener=urllib.request.build_opener(NoRedirect())
def get(url):
    req=urllib.request.Request(url,headers={"User-Agent":"MetalPrices/11.15 (health check)","Accept":"application/json"})
    with opener.open(req,timeout=15) as f:
        data=f.read(8_000_001)
        if len(data)>8_000_000: raise ValueError("response size")
        return json.loads(data)
def positive(v):return isinstance(v,(int,float)) and math.isfinite(v) and v>0
def gold():
    found=[]
    for c in CODES:
        try:
            q=get("https://api.gold-api.com/price/"+c)
            if positive(q.get("price")) and q.get("updatedAt") and q.get("symbol",c)==c:found.append(c)
        except Exception:pass
    return found
def goldprice():
    return sorted({q["symbol"] for q in get("https://api.goldprice.dev/v1/prices")["symbols"] if q.get("symbol") in CODES and q.get("quote_currency")=="USD" and q.get("unit")=="troy_ounce" and q.get("contract_type")=="spot" and not q.get("is_stale",True) and positive(q.get("price")) and q.get("computed_at")})
def ounceprice():
    m=get("https://ounceprice.com/data/spot.json")["metals"]
    return [c for c,n in zip(CODES,NAMES) if positive(m[n]["latest"].get("usd")) and m[n]["latest"].get("date")]
def fx():
    r=get("https://api.frankfurter.dev/v1/latest?base=USD&symbols=RON,EUR")
    return [k for k in ("RON","EUR") if positive(r["rates"].get(k)) and r.get("date")]
def main():
    parser=argparse.ArgumentParser();parser.add_argument("--output",default="provider-health.json");parser.add_argument("--require-coverage",action="store_true");args=parser.parse_args()
    checks={};coverage=set()
    for name,method,expected in [("gold_api",gold,CODES),("goldprice_dev",goldprice,CODES),("ounceprice_daily",ounceprice,CODES),("frankfurter_fx",fx,("RON","EUR"))]:
        try:
            found=method();missing=sorted(set(expected)-set(found));checks[name]={"available":sorted(found),"missing":missing,"status":"ok" if not missing else "partial" if found else "unavailable"}
            if name in ("gold_api","goldprice_dev"):coverage.update(found)
        except Exception as e:checks[name]={"available":[],"missing":list(expected),"status":"unavailable","error":type(e).__name__}
    report={"utc":datetime.datetime.now(datetime.timezone.utc).isoformat(),"sources":checks,"spot_coverage":sorted(coverage),"missing_spot":sorted(set(CODES)-coverage),"fx_complete":checks["frankfurter_fx"]["status"]=="ok"}
    pathlib.Path(args.output).write_text(json.dumps(report,indent=2)+"\n")
    print(json.dumps(report,indent=2))
    if args.require_coverage and (report["missing_spot"] or not report["fx_complete"]):raise SystemExit(1)
if __name__=="__main__":main()
