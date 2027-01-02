package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;
import java.time.*;

/** Authoritative quote snapshot and bounded per-provider diagnostic/quote cache. */
final class QuoteEngine {
    static final String[] METALS={"XAU","XAG","XPD","XPT"};
    static final String[] UNITS={"RON","EUR","USD"};
    static final int SOURCE_COUNT=8, FX_SOURCE=8, DAILY_SOURCE=5;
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
        int sourceAt(int m){return sources[m];}
        long marketAt(int m){return markets[m];}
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
    /** One source attempt, shared by ordinary refresh and explicit diagnostic probes.
     * Probe results never become selected quotes merely because the user compared sources. */
    static void attempt1124(int source,String key,SharedPreferences prefs,Quotes.Budget budget,long revision,JSONObject response,boolean diagnostic,Quotes.Progress progress)throws Exception{
        JSONObject updates=obj(response,ProviderDiagnostics1124.UPDATES);response.put(ProviderDiagnostics1124.UPDATES,updates);
        String index=String.valueOf(source);long at=now(),start=monotonic();
        boolean authenticated=ProviderDiagnostics1124.supportsKey(source)&&key!=null&&!key.isEmpty();
        String skip=ProviderDiagnostics1124.NONE;
        if(!ProviderDiagnostics1124.eligible(source,key))skip=ProviderDiagnostics1124.KEY;
        else if(ProviderBackoff.revision(prefs,source)!=revision)skip=ProviderDiagnostics1124.CONFIG;
        else if(!BACKOFF.allowed(source,monotonic()))skip=ProviderDiagnostics1124.COOLDOWN;
        else if(diagnostic&&at-ProviderDiagnostics1124.attempt(read(prefs),source,revision).optLong("at",0)<RefreshCoordinator.MANUAL_COOLDOWN)skip=ProviderDiagnostics1124.COOLDOWN;
        else if(source==DAILY_SOURCE&&!reserveDaily1123(prefs,at))skip=ProviderDiagnostics1124.DAILY;
        if(!ProviderDiagnostics1124.NONE.equals(skip)){updates.put(index,ProviderDiagnostics1124.observation(revision,at,authenticated,ProviderDiagnostics1124.SKIPPED,skip).put("probe",diagnostic));budget.publish(response);return;}
        budget.calls=0;budget.limit=budget.remainingQuota=-1;
        JSONObject running=ProviderDiagnostics1124.observation(revision,at,authenticated,ProviderDiagnostics1124.RUNNING,ProviderDiagnostics1124.NONE).put("probe",diagnostic);
        updates.put(index,running);budget.publish(response);
        final JSONObject[] received={new JSONObject()};final String[] issue={ProviderDiagnostics1124.NONE};final boolean[] failed={false};
        Quotes.Failure failure=error->{
            issue[0]=ProviderDiagnostics1124.stronger(issue[0],ProviderDiagnostics1124.error(error));
            if(!failed[0]){failed[0]=true;if(!Thread.currentThread().isInterrupted())BACKOFF.failed(prefs,source,revision,monotonic(),now(),error);}
            else if(error instanceof Quotes.HttpError&&((Quotes.HttpError)error).stopProvider()&&!Thread.currentThread().isInterrupted())BACKOFF.failed(prefs,source,revision,monotonic(),now(),error);
        };
        try{
            Quotes.usd(source,key==null?"":key,(url,header,token)->Quotes.request(url,header,token,budget),incoming->{
                received[0]=ProviderDiagnostics1124.sanitizedQuotes(incoming,source,now());running.put("received",received[0]);running.put("reason",issue[0]);progress.accept(received[0]);budget.publish(response);
            },failure);
            if(!failed[0])BACKOFF.succeeded(prefs,source,revision);
        }catch(Exception e){failure.accept(e);}
        if(Thread.currentThread().isInterrupted()||!budget.available())issue[0]=ProviderDiagnostics1124.stronger(issue[0],ProviderDiagnostics1124.TIMEOUT);
        updates.put(index,ProviderDiagnostics1124.outcome(revision,now(),authenticated,monotonic()-start,received[0],issue[0]).put("probe",diagnostic).put("limit1129",budget.limit).put("left1129",budget.remainingQuota).put("calls1130",budget.calls));budget.publish(response);
    }
    static void prepareSources1124(SharedPreferences prefs,long[] revisions)throws Exception{
        for(int i=0;i<SOURCE_COUNT;i++)if(revisions[i]!=BACKOFF.prepare(prefs,i,monotonic(),now()))throw new java.io.IOException("Configuration changed");
    }
    static JSONObject probe1124(SharedPreferences prefs,int[] sources,String[] keys,Quotes.Budget budget,long[] revisions)throws Exception{
        prepareSources1124(prefs,revisions);
        JSONObject response=new JSONObject().put(ProviderDiagnostics1124.UPDATES,new JSONObject());
        for(int source:sources){if(!budget.available())break;if(source>=0&&source<SOURCE_COUNT)attempt1124(source,keys[source],prefs,budget,revisions[source],response,true,incoming->{});}
        return response;
    }
    static JSONObject refresh(int preferred,String[] tokens,boolean fallback,SharedPreferences prefs,Quotes.Budget budget,long[] revisions)throws Exception{
        prepareSources1124(prefs,revisions);
        JSONObject results=new JSONObject();JSONObject response=new JSONObject().put("metals",results).put("fx",JSONObject.NULL).put(ProviderDiagnostics1124.UPDATES,new JSONObject());
        boolean fxDue=fxDue(prefs,now());
        if(fxDue)try{
            JSONObject currency=coordinatedFx(prefs,budget);response.put("fx",currency);budget.publish(response);
        }catch(Exception ignored){}
        boolean compare=fallback&&preferred!=DAILY_SOURCE&&prefs.getBoolean("best1129",false);
        int second=preferred==7?1:7;
        boolean compared=false;
        for(int i=0;i<SOURCE_COUNT&&budget.available();i++){
            int source=(preferred+i)%SOURCE_COUNT;if(i>0&&!fallback)break;
            attempt1124(source,tokens[source],prefs,budget,revisions[source],response,false,incoming->{
                long at=now();for(String code:METALS){JSONObject q=incoming.optJSONObject(code);if(!validQuote(q,at))continue;JSONObject chosen=results.optJSONObject(code);
                    if(!validQuote(chosen,at)||(!fresh(chosen,at)&&fresh(q,at)&&preferred!=DAILY_SOURCE)||(!fresh(chosen,at)&&!fresh(q,at)&&preferred!=DAILY_SOURCE&&newer(q,chosen)))results.put(code,q);}
            });
            if(results.length()==METALS.length){boolean complete=preferred==DAILY_SOURCE||!fallback||marketClosedWindow(now());if(!complete){complete=true;for(String code:METALS)if(!fresh(results.getJSONObject(code),now()))complete=false;}if(complete){
                if(compare&&!compared&&source!=second&&obj(response,ProviderDiagnostics1124.UPDATES).optJSONObject(String.valueOf(second))==null&&!marketClosedWindow(now())){
                    long last=ProviderDiagnostics1124.attempt(read(prefs),second,revisions[second]).optLong("at");
                    if(now()-last>=(second==7?30:15)*60000L&&budget.available()){
                        compared=true;attempt1124(second,tokens[second],prefs,budget,revisions[second],response,false,other->{});
                    }
                }
                break;
            }}
        }
        // Even total failure carries useful, sanitized diagnostics; the previous valid quote is preserved.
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
        ProviderDiagnostics1124.merge(p,snapshot,incoming,at);
        if(got.length()>0&&p.getBoolean("best1129",false)&&p.getBoolean("auto44",true)&&p.getInt("provider",0)!=DAILY_SOURCE)Policy1129.best(snapshot,got,at,p);
        for(String code:METALS){JSONObject q=got.optJSONObject(code);if(!validQuote(q,at))continue;
            JSONObject old=saved.optJSONObject(code);
            // Earlier versions or a wall-clock correction can leave an invalid future-dated cache.
            // Keep it for offline display until a valid replacement actually arrives.
            if(!validQuote(old,at)||newer(q,old))saved.put(code,q);}
        snapshot.put("metals",saved);ProviderDiagnostics1124.merge(p,snapshot,new JSONObject(),at);JSONObject newFx=incoming.optJSONObject("fx"),oldFx=snapshot.optJSONObject("fx");if(validFx(newFx,at)&&(!validFx(oldFx,at)||newer(newFx,oldFx)))snapshot.put("fx",newFx);
        p.edit().putString(CACHE,snapshot.toString()).apply();
    }
    static String fxStatus1122(SharedPreferences p,String unit,boolean ro){
        if("USD".equals(unit))return "";
        Snapshot snap=snapshot(p);if(!positive(snap.fx(unit)))return ro?" · Curs valutar indisponibil":" · FX unavailable";if(snap.fxMarket<=0)return ro?" · Curs salvat, dată necunoscută":" · Cached FX, date unknown";
        String day=Instant.ofEpochMilli(snap.fxMarket).atZone(ZoneOffset.UTC).toLocalDate().toString();
        return (ro?"\nCurs valutar: ":"\nExchange rate: ")+day+" · "+(snap.fxFresh(unit,now())?(ro?"actual":"current"):(ro?"salvat / vechi":"cached / stale"));
    }
    static String status(SharedPreferences p,String code,String[] sources,boolean ro){
        return status(p,read(p),code,sources,ro);
    }
    static String status(SharedPreferences p,JSONObject root,String code,String[] sources,boolean ro){
        JSONObject q=obj(obj(root,"metals"),code);if(!positive(q.optDouble("usd"))){for(String unit:UNITS)if(positive(objJson(p.getString("last44:"+unit,"{}")).optDouble(unit+code)))return ro?"Date migrate · sursă necunoscută":"Migrated cache · source unknown";return ro?"Indisponibil":"Unavailable";}
        int i=q.optInt("source",-1);String name=i>=0&&i<sources.length?sources[i]:(ro?"Date migrate":"Migrated");
        if(i==4)name+=" · https://goldprice.dev";else if(i==5)name+=" · https://ounceprice.com";else if(i==6)name+=" · https://xaus.com";
        if(q.optInt("delayMinutes1123")>0)name+=" · "+q.optInt("delayMinutes1123")+(ro?" min întârziere":" min delayed");
        long market=marketTime(q);String date=market==0?(ro?"oră necunoscută":"time unknown"):java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(market));
        long fetched=q.optLong("fetched",0);String check=fetched<=0?"":(ro?" · verificat ":" · checked ")+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(fetched));
        return name+" · "+date+check+" · "+(fresh(q,now())?(ro?"Actual":"Fresh"):(i==DAILY_SOURCE?(Insights1127.dailyOld(market,now())?(ro?"Referință zilnică veche":"Old daily reference"):(ro?"Zilnic":"Daily")):(ro?"Salvat / vechi":"Cached / stale")));
    }
}
