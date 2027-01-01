package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;
import java.time.*;

/** Single cache: per metal USD/troy ounce, provider, market time, fetch time and FX. */
final class QuoteEngine {
    static final String[] METALS={"XAU","XAG","XPD","XPT"};
    static final String[] UNITS={"RON","EUR","USD"};
    static final int SOURCE_COUNT=7, FX_SOURCE=7, DAILY_SOURCE=5;
    static boolean liveSource(int source){return source>=0&&source<SOURCE_COUNT&&source!=DAILY_SOURCE;}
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
        return liveSource(source)&&market>0&&market<=at+300000&&at-market<=2*HOUR&&fetch>0&&fetch<=at+300000&&at-fetch<=2*HOUR;
    }
    static boolean needs(SharedPreferences p,int interval){return dueIn(p,interval,now())==0;}
    static long dueIn(SharedPreferences p,int interval,long at){Snapshot snap=snapshot(p);long period=RefreshCoordinator.interval(interval),next=period;for(long t:snap.fetches){if(t<=0||t>at+300000)return 0;next=Math.min(next,period-Math.max(0,at-t));}return Math.max(0,next);}
    /** Immutable parsed view, reused while the single serialized preference is unchanged. */
    static final class Snapshot {
        private final double[] prices=new double[4];
        private final boolean[] fresh=new boolean[4];
        private final long[] markets=new long[4],fetches=new long[4];
        private final int[] sources=new int[4];
        final double ron,eur; final long fxMarket,fxFetched;
        Snapshot(JSONObject input){JSONObject metals=obj(input,"metals"),fx=obj(input,"fx");for(int i=0;i<METALS.length;i++){JSONObject q=obj(metals,METALS[i]);prices[i]=q.optDouble("usd");markets[i]=marketTime(q);fetches[i]=q.optLong("fetched");sources[i]=q.optInt("source",-1);fresh[i]=liveSource(sources[i]);}ron=fx.optDouble("RON");eur=fx.optDouble("EUR");fxMarket=fx.optLong("market");fxFetched=fx.optLong("fetched");}
        double fx(String unit){return "USD".equals(unit)?1:"RON".equals(unit)?ron:"EUR".equals(unit)?eur:Double.NaN;}
        boolean fxFresh(String unit,long at){return "USD".equals(unit)||positive(fx(unit))&&fxMarketFresh(fxMarket,at);}
        double price(String code,String unit,boolean mustFresh,long at){int i=Arrays.asList(METALS).indexOf(code);if(i<0)return Double.NaN;double rate=fx(unit);if(mustFresh&&(!fresh[i]||markets[i]<=0||markets[i]>at+300000||at-markets[i]>2*HOUR||fetches[i]<=0||fetches[i]>at+300000||at-fetches[i]>2*HOUR||!fxFresh(unit,at)))return Double.NaN;return positive(prices[i])&&positive(rate)&&positive(prices[i]*rate)?prices[i]*rate/OZ:Double.NaN;}
    }
    private static String snapshotRaw; private static Snapshot snapshotCached;
    static synchronized Snapshot snapshot(SharedPreferences p){String raw=p.getString(CACHE,"{}");if(snapshotCached==null||!raw.equals(snapshotRaw)){snapshotCached=new Snapshot(objJson(raw));snapshotRaw=raw;}return snapshotCached;}
    static double usdFx(SharedPreferences p,String unit){return snapshot(p).fx(unit);}
    static double ronFx(SharedPreferences p,String unit){return ronFx(snapshot(p),unit);}
    static double ronFx(Snapshot snap,String unit){if("RON".equals(unit))return 1;double r=snap.ron,u=snap.fx(unit);return positive(r)&&positive(u)?u/r:Double.NaN;}
    static boolean fxMarketFresh(long published,long at){
        if(published<=0||published>at+HOUR||at-published>8*24*HOUR)return false;
        java.time.LocalDate date=Instant.ofEpochMilli(published).atZone(ZoneOffset.UTC).toLocalDate();
        ZonedDateTime local=Instant.ofEpochMilli(at).atZone(ZoneId.of("Europe/Brussels"));
        // Daily reference rates are published on working days (allow one additional weekday for holidays).
        LocalDate expected=local.toLocalDate();
        if(local.getHour()<17)expected=expected.minusDays(1);
        int weekdays=0;
        for(LocalDate day=date.plusDays(1);!day.isAfter(expected);day=day.plusDays(1))
            if(fxBusinessDay(day))weekdays++;
        return weekdays<=1;
    }
    // TARGET settlement calendar used by the ECB reference-rate publisher.
    static boolean fxBusinessDay(LocalDate d){
        if(d.getDayOfWeek()==DayOfWeek.SATURDAY||d.getDayOfWeek()==DayOfWeek.SUNDAY)return false;
        int m=d.getMonthValue(),day=d.getDayOfMonth();
        if(m==1&&day==1||m==5&&day==1||m==12&&(day==25||day==26))return false;
        int y=d.getYear(),a=y%19,b=y/100,c=y%100,h=(19*a+b-b/4-(b-(b+8)/25+1)/3+15)%30,l=(32+2*(b%4)+2*(c/4)-h-c%4)%7;
        int n=h+l-7*((a+11*h+22*l)/451)+114;
        LocalDate easter=LocalDate.of(y,n/31,n%31+1);
        return !d.equals(easter.minusDays(2))&&!d.equals(easter.plusDays(1));
    }
    static boolean marketClosedWindow(long at){
        ZonedDateTime utc=Instant.ofEpochMilli(at).atZone(ZoneOffset.UTC);
        // Conservative: Saturday only; Sunday evening/Friday vary across providers.
        return utc.getDayOfWeek()==DayOfWeek.SATURDAY;
    }
    static boolean conversionFresh(JSONObject snapshot,String unit,long at){return new Snapshot(snapshot).fxFresh(unit,at);}
    static boolean fxDue(SharedPreferences p,long at){Snapshot s=snapshot(p);return !positive(s.ron)||!positive(s.eur)||!s.fxFresh("RON",at)||s.fxFetched<=0||s.fxFetched>at+300000||at-s.fxFetched>=6*HOUR;}
    static double price(SharedPreferences p,String code,String unit,boolean mustFresh){return price(p,snapshot(p),code,unit,mustFresh,now());}
    static double price(SharedPreferences p,Snapshot snap,String code,String unit,boolean mustFresh,long at){double v=snap.price(code,unit,mustFresh,at);if(positive(v))return v;if(!mustFresh){double old=objJson(p.getString("last44:"+unit,"{}")).optDouble(unit+code);if(positive(old))return old/OZ;}return Double.NaN;}
    static String rates(SharedPreferences p,String unit){
        JSONObject out=new JSONObject(),r=new JSONObject();Snapshot snap=snapshot(p);long at=now();
        try{for(String code:METALS){double v=price(p,snap,code,unit,false,at);if(positive(v))r.put(unit+code,v*OZ);}out.put("rates",r).put("base",unit);}catch(JSONException e){throw new IllegalStateException(e);}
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
    static JSONObject fx()throws Exception{return fx(new Quotes.Budget(24000));}
    static JSONObject fx(Quotes.Budget budget)throws Exception{
        JSONObject root=Quotes.request("https://api.frankfurter.dev/v1/latest?base=USD&symbols=RON,EUR",null,"",budget),r=root.getJSONObject("rates");
        double ron=r.getDouble("RON"),eur=r.getDouble("EUR");long ts=parseTime(root.optString("date"));if(!positive(ron)||!positive(eur)||ts==0||ts>now()+HOUR)throw new java.io.IOException("Invalid FX");
        return new JSONObject().put("RON",ron).put("EUR",eur).put("market",ts).put("fetched",now());
    }
    private static long monotonic(){return android.os.SystemClock.elapsedRealtime();}
    private static final ProviderBackoff BACKOFF=new ProviderBackoff();
    static JSONObject coordinatedFx(SharedPreferences prefs,Quotes.Budget budget)throws Exception{
        long rev=BACKOFF.prepare(prefs,FX_SOURCE,monotonic(),now());
        if(!BACKOFF.allowed(FX_SOURCE,monotonic()))throw new java.io.IOException("FX retry deferred");
        try{JSONObject currency=fx(budget);BACKOFF.succeeded(prefs,FX_SOURCE,rev);return currency;}
        catch(Exception e){if(!Thread.currentThread().isInterrupted())BACKOFF.failed(prefs,FX_SOURCE,rev,monotonic(),now(),e);throw e;}
    }
    static JSONObject refresh(int preferred,String[] tokens,boolean fallback,SharedPreferences prefs,Quotes.Budget budget,long[] revisions)throws Exception{
        for(int i=0;i<SOURCE_COUNT;i++)if(revisions[i]!=BACKOFF.prepare(prefs,i,monotonic(),now()))throw new java.io.IOException("Configuration changed");
        JSONObject results=new JSONObject();JSONObject response=new JSONObject().put("metals",results).put("fx",JSONObject.NULL);
        boolean fxDue=fxDue(prefs,now());
        if(fxDue)try{
            JSONObject currency=coordinatedFx(prefs,budget);response.put("fx",currency);budget.publish(response);
        }catch(Exception ignored){}
        for(int i=0;i<SOURCE_COUNT&&budget.available();i++){
            int source=(preferred+i)%SOURCE_COUNT;if(i>0&&!fallback)break;
            if(source!=1&&source<4&&(tokens[source]==null||tokens[source].trim().isEmpty()))continue;
            if(!BACKOFF.allowed(source,monotonic())||ProviderBackoff.revision(prefs,source)!=revisions[source])continue;
            if(source==DAILY_SOURCE&&!reserveDaily1123(prefs,now()))continue;
            final boolean[] failed={false};
            try{Quotes.usd(source,tokens[source]==null?"":tokens[source],(url,header,key)->Quotes.request(url,header,key,budget),
                incoming->{long at=now();for(String code:METALS){JSONObject q=incoming.optJSONObject(code);if(!validQuote(q,at))continue;JSONObject chosen=results.optJSONObject(code);
                    if(!validQuote(chosen,at)||(!fresh(chosen,at)&&fresh(q,at)&&preferred!=5)||(!fresh(chosen,at)&&!fresh(q,at)&&preferred!=5&&newer(q,chosen)))results.put(code,q);}
                    budget.publish(response);
                },error->{if(!failed[0]){failed[0]=true;BACKOFF.failed(prefs,source,revisions[source],monotonic(),now(),error);}else if(error instanceof Quotes.HttpError&&((Quotes.HttpError)error).stopProvider())BACKOFF.failed(prefs,source,revisions[source],monotonic(),now(),error);});
                if(!failed[0])BACKOFF.succeeded(prefs,source,revisions[source]);
                if(results.length()==METALS.length){boolean complete=preferred==5||!fallback||marketClosedWindow(now());if(!complete){complete=true;for(String code:METALS)if(!fresh(results.getJSONObject(code),now()))complete=false;}if(complete)break;}
            }catch(Exception ex){if(!failed[0]&&!Thread.currentThread().isInterrupted())BACKOFF.failed(prefs,source,revisions[source],monotonic(),now(),ex);}
        }
        if(results.length()==0&&response.isNull("fx"))throw new java.io.IOException("Quote sources unavailable");
        return response;
    }
    @android.annotation.SuppressLint("ApplySharedPref")
    static synchronized boolean reserveDaily1123(SharedPreferences prefs,long at){
        long prior=prefs.getLong("dailySourceAttempt1123",0);
        if(prior>0&&prior<=at+300000&&at-prior<24*HOUR)return false;
        return prefs.edit().putLong("dailySourceAttempt1123",at).commit();
    }
    static RefreshCoordinator.State classify(JSONObject incoming,long at){
        JSONObject metals=obj(incoming==null?new JSONObject():incoming,"metals");int valid=0,current=0;
        for(String code:METALS){JSONObject q=metals.optJSONObject(code);if(validQuote(q,at)){valid++;if(fresh(q,at))current++;}}
        if(valid==0)return RefreshCoordinator.State.UNAVAILABLE;
        if(current==METALS.length)return RefreshCoordinator.State.COMPLETE;
        if(valid==METALS.length)return RefreshCoordinator.State.STALE;
        return RefreshCoordinator.State.PARTIAL;
    }
    static boolean newer(JSONObject next,JSONObject old){return old==null||marketTime(next)>marketTime(old)||marketTime(next)==marketTime(old)&&next.optLong("fetched")>old.optLong("fetched");}
    static boolean validQuote(JSONObject q,long at){if(q==null||!positive(q.optDouble("usd")))return false;long market=marketTime(q),fetched=q.optLong("fetched",0);int source=q.optInt("source",-1);return source>=0&&source<SOURCE_COUNT&&market>=0&&market<=at+300000&&fetched>0&&fetched<=at+300000;}
    static boolean validFx(JSONObject q,long at){return q!=null&&positive(q.optDouble("RON"))&&positive(q.optDouble("EUR"))&&marketTime(q)>0&&marketTime(q)<=at+HOUR&&q.optLong("fetched")>0&&q.optLong("fetched")<=at+300000;}
    static synchronized void merge(SharedPreferences p,JSONObject incoming)throws JSONException{
        if(incoming==null)return;long at=now();
        JSONObject snapshot=read(p),saved=obj(snapshot,"metals"),got=obj(incoming,"metals");
        for(String code:METALS){JSONObject q=got.optJSONObject(code);if(!validQuote(q,at))continue;
            JSONObject old=saved.optJSONObject(code);
            // Earlier versions or a wall-clock correction can leave an invalid future-dated cache.
            // Keep it for offline display until a valid replacement actually arrives.
            if(!validQuote(old,at)||newer(q,old))saved.put(code,q);}
        snapshot.put("metals",saved);JSONObject newFx=incoming.optJSONObject("fx"),oldFx=snapshot.optJSONObject("fx");if(validFx(newFx,at)&&(!validFx(oldFx,at)||newer(newFx,oldFx)))snapshot.put("fx",newFx);
        p.edit().putString(CACHE,snapshot.toString()).apply();
    }
    static String fxStatus1122(SharedPreferences p,String unit,boolean ro){
        if("USD".equals(unit))return "";
        Snapshot snap=snapshot(p);if(!positive(snap.fx(unit)))return ro?" · Curs valutar indisponibil":" · FX unavailable";if(snap.fxMarket<=0)return ro?" · Curs salvat, dată necunoscută":" · Cached FX, date unknown";
        String day=Instant.ofEpochMilli(snap.fxMarket).atZone(ZoneOffset.UTC).toLocalDate().toString();
        return (ro?"\nCurs valutar: ":"\nExchange rate: ")+day+" · "+(snap.fxFresh(unit,now())?(ro?"actual":"current"):(ro?"salvat / vechi":"cached / stale"));
    }
    static String status(SharedPreferences p,String code,String[] sources,boolean ro){
        JSONObject q=entry(p,code);if(!positive(q.optDouble("usd"))){for(String unit:UNITS)if(positive(objJson(p.getString("last44:"+unit,"{}")).optDouble(unit+code)))return ro?"Date migrate · sursă necunoscută":"Migrated cache · source unknown";return ro?"Indisponibil":"Unavailable";}
        int i=q.optInt("source",-1);String name=i>=0&&i<sources.length?sources[i]:(ro?"Date migrate":"Migrated");
        if(i==4)name+=" · https://goldprice.dev";else if(i==5)name+=" · https://ounceprice.com";else if(i==6)name+=" · https://xaus.com";
        if(q.optInt("delayMinutes1123")>0)name+=" · "+q.optInt("delayMinutes1123")+(ro?" min întârziere":" min delayed");
        long market=marketTime(q);String date=market==0?(ro?"oră necunoscută":"time unknown"):java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(market));
        long fetched=q.optLong("fetched",0);String check=fetched<=0?"":(ro?" · verificat ":" · checked ")+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(fetched));
        return name+" · "+date+check+" · "+(fresh(q,now())?(ro?"Actual":"Fresh"):(i==5?(ro?"Zilnic":"Daily"):(ro?"Salvat / vechi":"Cached / stale")));
    }
}
