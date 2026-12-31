package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;
import java.time.*;

/** Single cache: per metal USD/troy ounce, provider, market time, fetch time and FX. */
final class QuoteEngine {
    static final String[] METALS={"XAU","XAG","XPD","XPT"};
    static final String[] UNITS={"RON","EUR","USD"};
    static final long HOUR=3600000L;
    static final double OZ=31.1034768;
    static final String CACHE="quote119";
    static boolean positive(double v){return Double.isFinite(v)&&v>0;}
    static long now(){return System.currentTimeMillis();}
    static long parseTime(Object value){
        try {
            if(value instanceof Number){long n=((Number)value).longValue();return n<100000000000L?n*1000:n;}
            String s=String.valueOf(value);
            if(s.matches("[0-9]+"))return parseTime(Long.parseLong(s));
            if(s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))return LocalDate.parse(s).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
            return Instant.parse(s).toEpochMilli();
        }catch(Exception e){return 0;}
    }
    static synchronized JSONObject read(SharedPreferences p){
        try{return new JSONObject(p.getString(CACHE,"{}"));}catch(Exception e){return new JSONObject();}
    }
    static JSONObject obj(JSONObject j,String key){JSONObject o=j.optJSONObject(key);return o==null?new JSONObject():o;}
    static JSONObject entry(SharedPreferences p,String code){return obj(obj(read(p),"metals"),code);}
    static long marketTime(JSONObject q){return q.optLong("market",0);}
    static boolean fresh(JSONObject q,long at){
        long market=marketTime(q), fetch=q.optLong("fetched",0);
        int source=q.optInt("source",-1);
        // Daily benchmark is not a live alert source. Unknown dates are never fresh.
        return source>=0&&source<5&&market>0&&market<=at+300000&&at-market<=2*HOUR&&fetch>0&&fetch<=at+300000&&at-fetch<=2*HOUR;
    }
    static boolean needs(SharedPreferences p,int interval){JSONObject all=obj(read(p),"metals");long n=now();for(String code:METALS){long t=obj(all,code).optLong("fetched",0);if(t<=0||t>n+300000||n-t>=Math.max(15,interval)*60000L)return true;}return false;}
    static double usdFx(SharedPreferences p,String unit){if("USD".equals(unit))return 1;return obj(read(p),"fx").optDouble(unit,Double.NaN);}
    static double ronFx(SharedPreferences p,String unit){if("RON".equals(unit))return 1;double r=usdFx(p,"RON"),u=usdFx(p,unit);return positive(r)&&positive(u)?u/r:Double.NaN;}
    static boolean conversionFresh(JSONObject snapshot,String unit,long at){if("USD".equals(unit))return true;long fx=obj(snapshot,"fx").optLong("market",0);return fx>0&&fx<=at+HOUR&&at-fx<=5*24*HOUR;}
    static double price(SharedPreferences p,String code,String unit,boolean mustFresh){
        JSONObject snap=read(p),q=obj(obj(snap,"metals"),code);double usd=q.optDouble("usd"),fx="USD".equals(unit)?1:obj(snap,"fx").optDouble(unit,Double.NaN);
        if(mustFresh&&(!fresh(q,now())||!conversionFresh(snap,unit,now())))return Double.NaN;
        if(positive(usd)&&positive(fx)&&positive(usd*fx))return usd*fx/OZ; if(!mustFresh){double old=objJson(p.getString("last44:"+unit,"{}")).optDouble(unit+code);if(positive(old))return old/OZ;}return Double.NaN;
    }
    static String rates(SharedPreferences p,String unit){
        JSONObject out=new JSONObject(),r=new JSONObject();
        try{for(String code:METALS){double v=price(p,code,unit,false);if(positive(v))r.put(unit+code,v*OZ);}out.put("rates",r).put("base",unit);}catch(JSONException e){throw new IllegalStateException(e);}
        return out.toString();
    }
    static synchronized void migrate(SharedPreferences p)throws JSONException{
        if(p.contains(CACHE))return;
        JSONObject snap=new JSONObject(),metals=new JSONObject(),fx=new JSONObject();
        double r=Double.longBitsToDouble(p.getLong("fx43:USD",Double.doubleToLongBits(Double.NaN))),e=Double.longBitsToDouble(p.getLong("fx43:EUR",Double.doubleToLongBits(Double.NaN)));
        if(positive(r)){fx.put("RON",1/r);if(positive(e))fx.put("EUR",e/r);}
        fx.put("market",0);
        for(String code:METALS){double v=objJson(p.getString("last44:USD","{}")).optDouble("USD"+code);if(!positive(v)&&positive(r))v=objJson(p.getString("last44:RON","{}")).optDouble("RON"+code)*r;
            if(positive(v))metals.put(code,new JSONObject().put("usd",v).put("market",0).put("fetched",0).put("source",-1));}
        snap.put("metals",metals).put("fx",fx);if(!p.edit().putString(CACHE,snap.toString()).commit())throw new IllegalStateException("Cache migration failed");
    }
    static JSONObject objJson(String raw){try{return new JSONObject(raw);}catch(Exception e){return new JSONObject();}}
    static JSONObject fx()throws Exception{
        JSONObject root=Quotes.get("https://api.frankfurter.dev/v1/latest?base=USD&symbols=RON,EUR"),r=root.getJSONObject("rates");
        double ron=r.getDouble("RON"),eur=r.getDouble("EUR");long ts=parseTime(root.optString("date"));if(!positive(ron)||!positive(eur)||ts==0||ts>now()+HOUR)throw new java.io.IOException("Invalid FX");
        return new JSONObject().put("RON",ron).put("EUR",eur).put("market",ts).put("fetched",now());
    }
    static JSONObject refresh(int preferred,String[] tokens,boolean fallback,SharedPreferences prefs)throws Exception{
        JSONObject results=new JSONObject();Exception last=null;long started=now();
        for(int i=0;i<6;i++){
            int source=(preferred+i)%6;if(i>0&&!fallback)break;
            if(source!=1&&source<4&&(tokens[source]==null||tokens[source].trim().isEmpty()))continue;
            try{JSONObject incoming=Quotes.usd(source,tokens[source]==null?"":tokens[source]);
                for(String code:METALS){JSONObject q=incoming.optJSONObject(code);if(q!=null){JSONObject chosen=results.optJSONObject(code);if(chosen==null||(!fresh(chosen,now())&&fresh(q,now())&&preferred!=5))results.put(code,q);}}
                if(results.length()==METALS.length){boolean complete=preferred==5||!fallback;if(!complete){complete=true;for(String code:METALS)if(!fresh(results.getJSONObject(code),now()))complete=false;}if(complete)break;}
            }catch(Exception ex){last=ex;}
            if(Thread.currentThread().isInterrupted()||now()-started>90000)break;
        }
        JSONObject currency=null;try{currency=fx();}catch(Exception e){last=e;}
        if(results.length()==0&&currency==null)throw new java.io.IOException("Quote sources unavailable",last);
        return new JSONObject().put("metals",results).put("fx",currency==null?JSONObject.NULL:currency);
    }
    static synchronized void merge(SharedPreferences p,JSONObject incoming)throws JSONException{
        JSONObject snapshot=read(p),saved=obj(snapshot,"metals"),got=obj(incoming,"metals");
        for(String code:METALS){JSONObject q=got.optJSONObject(code);if(q==null||!positive(q.optDouble("usd")))continue;
            JSONObject old=saved.optJSONObject(code);if(old==null||marketTime(q)>=marketTime(old)||(marketTime(old)==0&&q.optLong("fetched")>old.optLong("fetched")))saved.put(code,q);}
        snapshot.put("metals",saved);JSONObject newFx=incoming.optJSONObject("fx");if(newFx!=null&&newFx.optLong("market")>=obj(snapshot,"fx").optLong("market"))snapshot.put("fx",newFx);
        p.edit().putString(CACHE,snapshot.toString()).apply();
    }
    static String status(SharedPreferences p,String code,String[] sources,boolean ro){
        JSONObject q=entry(p,code);if(!positive(q.optDouble("usd"))){for(String unit:UNITS)if(positive(objJson(p.getString("last44:"+unit,"{}")).optDouble(unit+code)))return ro?"Date migrate · sursă necunoscută":"Migrated cache · source unknown";return ro?"Indisponibil":"Unavailable";}
        int i=q.optInt("source",-1);String name=i>=0&&i<sources.length?sources[i]:(ro?"Date migrate":"Migrated");
        long market=marketTime(q);String date=market==0?(ro?"oră necunoscută":"time unknown"):java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(market));
        return name+" · "+date+" · "+(fresh(q,now())?(ro?"Actual":"Fresh"):(i==5?(ro?"Zilnic":"Daily"):(ro?"Salvat / vechi":"Cached / stale")));
    }
}
