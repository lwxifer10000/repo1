package ro.spotpatru;
import org.json.*;
import java.time.*;
import java.util.*;
final class Trend {
 static String label(double first,double last,long days,String source){
 if(!(first>0&&last>0&&Double.isFinite(first)&&Double.isFinite(last))||days<1||days>3)throw new IllegalArgumentException();
 double change=(last/first-1)*100;
 return (Math.abs(change)<0.005?"=":change>0?"↑":"↓")+" "+String.format(Locale.ROOT,"%+.2f%%",change)+" · "+days+(days==1?" zi":" zile")+" · "+source;
 }
 static String fetch(int source,String base,String code,String key)throws Exception{
 LocalDate today=LocalDate.now(ZoneOffset.UTC),start=today.minusDays(365);
 String symbol=code.equals("XAU")?"GC=F":code.equals("XAG")?"SI=F":code.equals("XPD")?"PA=F":"PL=F";
 JSONObject r=dailyRaw(symbol,today);
 JSONArray ts=r.getJSONArray("timestamp"),cl=r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
 TreeMap<LocalDate,Double> values=new TreeMap<>();
 for(int i=0;i<ts.length();i++){double v=cl.optDouble(i,Double.NaN);if(v>0&&Double.isFinite(v))values.put(Instant.ofEpochSecond(ts.getLong(i)).atZone(ZoneOffset.UTC).toLocalDate(),v);}
 if(values.size()<2)throw new IllegalStateException("date insuficiente");
 LocalDate end=values.lastKey();if(end.isBefore(today.minusDays(4)))throw new IllegalStateException("date vechi");
 values.headMap(start,false).clear();
 if(values.size()<2)throw new IllegalStateException("date insuficiente");
 if(!base.equals("USD")){
 NavigableMap<LocalDate,Double> rates=historicalFx(start.minusDays(7),today,base);
 for(Iterator<Map.Entry<LocalDate,Double>> i=values.entrySet().iterator();i.hasNext();){Map.Entry<LocalDate,Double> e=i.next();Map.Entry<LocalDate,Double> rate=rates.floorEntry(e.getKey());if(rate==null||!QuoteEngine.positive(rate.getValue()))i.remove();else e.setValue(e.getValue()*rate.getValue());}if(values.size()<2)throw new java.io.IOException("Insufficient FX");
 }
 return remember(base,code,values,"Yahoo futures");
 }
 private static final Map<String,JSONObject> DAILY_RAW=new java.util.concurrent.ConcurrentHashMap<>();
 private static final Map<String,Object> DAILY_LOCKS=new java.util.concurrent.ConcurrentHashMap<>();
 private static final Map<String,LocalDate> DAILY_DATE=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.concurrent.ExecutorService dailyWorker=java.util.concurrent.Executors.newFixedThreadPool(2,r->{Thread t=new Thread(r,"metal-daily-history");t.setDaemon(true);return t;});
 static JSONObject dailyRaw(String symbol,LocalDate date)throws Exception{
     synchronized(DAILY_LOCKS.computeIfAbsent(symbol,k->new Object())){JSONObject saved=DAILY_RAW.get(symbol);if(saved!=null&&date.equals(DAILY_DATE.get(symbol)))return saved;
         for(String host:new String[]{"query1.finance.yahoo.com","query2.finance.yahoo.com"})try{
             JSONObject r=historyRequest("https://"+host+"/v8/finance/chart/"+java.net.URLEncoder.encode(symbol,"UTF-8")+"?range=1y&interval=1d").getJSONObject("chart").getJSONArray("result").getJSONObject(0);
             if(r.optJSONArray("timestamp")==null||r.getJSONArray("timestamp").length()<2)continue;
             DAILY_RAW.put(symbol,r);DAILY_DATE.put(symbol,date);return r;
         }catch(Exception ignored){}
         throw new java.io.IOException("Yahoo unavailable");
     }
 }
 // One immutable daily historical FX response shared across all four metals and both currencies.
 private static final Object fxLock=new Object();private static LocalDate fxFrom,fxTo;
 private static Map<String,NavigableMap<LocalDate,Double>> fxHistory=Collections.emptyMap();
 static NavigableMap<LocalDate,Double> historicalFx(LocalDate from,LocalDate to,String unit)throws Exception{
 synchronized(fxLock){if(fxFrom==null||from.isBefore(fxFrom)||!to.equals(fxTo)||!fxHistory.containsKey(unit)){
 if(fxFrom!=null&&fxFrom.isBefore(from))from=fxFrom;
 JSONObject root=Quotes.get("https://api.frankfurter.dev/v1/"+from+".."+to+"?base=USD&symbols=RON,EUR").getJSONObject("rates");Map<String,NavigableMap<LocalDate,Double>> next=new HashMap<>();
 for(String currency:new String[]{"RON","EUR"}){TreeMap<LocalDate,Double> rates=new TreeMap<>();Iterator<String> it=root.keys();while(it.hasNext()){String date=it.next();double rate=root.getJSONObject(date).optDouble(currency);if(QuoteEngine.positive(rate))rates.put(LocalDate.parse(date),rate);}if(rates.isEmpty())throw new java.io.IOException("Insufficient FX");next.put(currency,Collections.unmodifiableNavigableMap(rates));}
 fxHistory=next;fxFrom=from;fxTo=to;
 }NavigableMap<LocalDate,Double> result=fxHistory.get(unit);if(result==null)throw new java.io.IOException("Unsupported FX");return result.subMap(from,true,to,true);}
 }
 static JSONObject historyRequest(String url)throws Exception{
     Quotes.Budget budget=new Quotes.Budget(24000);javax.net.ssl.HttpsURLConnection c=SecureEndpoint.connect(url,null);
     try{budget.attach(c);c.setConnectTimeout(budget.remaining(10000));c.setReadTimeout(budget.remaining(12000));c.setRequestProperty("User-Agent","Mozilla/5.0");c.setRequestProperty("Accept","application/json");
         int status=c.getResponseCode();if(status<200||status>=300)throw new java.io.IOException("History unavailable");
         try(java.io.InputStream in=c.getInputStream();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] buffer=new byte[8192];int n;while(true){c.setReadTimeout(budget.remaining(12000));n=in.read(buffer);if(n<0)break;if(out.size()+n>8_000_000)throw new java.io.IOException("History response too large");out.write(buffer,0,n);}budget.remaining(1);return new JSONObject(out.toString("UTF-8"));}
     }finally{budget.detach(c);c.disconnect();}
 }
 static final class Series{final long[] dates;final double[] values;Series(long[] dates,double[] values){this.dates=dates;this.values=values;}}
 static final java.util.concurrent.ConcurrentHashMap<String,Series> series=new java.util.concurrent.ConcurrentHashMap<>();
 static Series snapshot(String id){return series.get(id);}
 static void load(android.content.SharedPreferences prefs,String id){if(series.containsKey(id))return;try{JSONArray a=new JSONArray(prefs.getString("trend119:"+id,"[]"));if(a.length()<2||a.length()>400)return;long[] dates=new long[a.length()];double[] values=new double[a.length()];for(int i=0;i<a.length();i++){JSONArray x=a.getJSONArray(i);dates[i]=x.getLong(0);values[i]=x.getDouble(1);if(!QuoteEngine.positive(values[i])||(i>0&&dates[i]<=dates[i-1]))return;}series.putIfAbsent(id,new Series(dates,values));}catch(Exception ignored){}}
 static void save(android.content.SharedPreferences prefs,String id){Series snap=snapshot(id);if(snap==null)return;try{JSONArray a=new JSONArray();for(int i=0;i<snap.dates.length;i++)a.put(new JSONArray().put(snap.dates[i]).put(snap.values[i]));prefs.edit().putString("trend119:"+id,a.toString()).apply();}catch(Exception ignored){}}

 static final java.util.concurrent.ConcurrentHashMap<String,double[]> hourly=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.concurrent.ConcurrentHashMap<String,Long> hourlyTimes=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.Set<String> hourlyBusy=java.util.concurrent.ConcurrentHashMap.newKeySet();
 static final java.util.concurrent.ExecutorService hourlyWorker=java.util.concurrent.Executors.newFixedThreadPool(2,r->{Thread t=new Thread(r,"metal-history");t.setDaemon(true);return t;});
 private static final Map<String,JSONObject> INTRADAY_RAW=new java.util.concurrent.ConcurrentHashMap<>();
 private static final Map<String,Long> INTRADAY_ATTEMPT=new java.util.concurrent.ConcurrentHashMap<>();
 static boolean recent(long now,long at,long interval){return at>0&&now>=at&&now-at<interval;}
 static JSONObject intradayRaw(String symbol,long now)throws Exception{
     synchronized(DAILY_LOCKS.computeIfAbsent("intraday:"+symbol,k->new Object())){
         if(recent(now,INTRADAY_ATTEMPT.getOrDefault(symbol,0L),300000)){JSONObject saved=INTRADAY_RAW.get(symbol);if(saved!=null)return saved;throw new java.io.IOException("History retry deferred");}
         INTRADAY_ATTEMPT.put(symbol,now);INTRADAY_RAW.remove(symbol);
         for(String host:new String[]{"query1.finance.yahoo.com","query2.finance.yahoo.com"})try{JSONObject raw=historyRequest("https://"+host+"/v8/finance/chart/"+java.net.URLEncoder.encode(symbol,"UTF-8")+"?range=5d&interval=15m").getJSONObject("chart").getJSONArray("result").getJSONObject(0);if(raw.getJSONArray("timestamp").length()<2)continue;INTRADAY_RAW.put(symbol,raw);return raw;}catch(Exception ignored){}
         throw new java.io.IOException("History unavailable");
     }
 }
 static final Map<String,Long> hourlySuccess=new java.util.concurrent.ConcurrentHashMap<>();
 static void intraday(String base,String code,android.content.SharedPreferences prefs){
 String id=base+code;if(recent(System.currentTimeMillis(),hourlyTimes.getOrDefault(id,0L),300000)||!hourlyBusy.add(id))return;
 hourlyWorker.execute(()->{try{
 String symbol=code.equals("XAU")?"GC=F":code.equals("XAG")?"SI=F":code.equals("XPD")?"PA=F":"PL=F";
 JSONObject r=intradayRaw(symbol,System.currentTimeMillis());
 JSONArray ts=r.getJSONArray("timestamp"),cl=r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
 double fx=QuoteEngine.usdFx(prefs,base);if(!QuoteEngine.positive(fx)||!QuoteEngine.snapshot(prefs).fxFresh(base,QuoteEngine.now())){RefreshCoordinator.refreshFx(prefs);fx=QuoteEngine.usdFx(prefs,base);}if(!QuoteEngine.positive(fx)||!QuoteEngine.snapshot(prefs).fxFresh(base,QuoteEngine.now()))throw new java.io.IOException("FX unavailable");
 java.util.ArrayList<Double> a=new java.util.ArrayList<>();long cutoff=System.currentTimeMillis()/1000-86400;
 for(int i=0;i<ts.length();i++){double v=cl.optDouble(i,Double.NaN);if(ts.getLong(i)>=cutoff&&v>0&&Double.isFinite(v))a.add(v*fx);}
 if(a.size()<2)throw new java.io.IOException("Insufficient intraday observations");hourly.put(id,a.stream().mapToDouble(Double::doubleValue).toArray());hourlySuccess.put(id,System.currentTimeMillis());
 }catch(Exception e){/* retain previous converted series on transient errors */}finally{hourlyTimes.put(id,System.currentTimeMillis());hourlyBusy.remove(id);}});
 }
 
 static String remember(String base,String code,NavigableMap<LocalDate,Double> values,String source){series.put(base+code,new Series(values.keySet().stream().mapToLong(LocalDate::toEpochDay).toArray(),values.values().stream().mapToDouble(Double::doubleValue).toArray()));return streak(values,source);}
 static String streak(NavigableMap<LocalDate,Double> values,String source){
 Iterator<Map.Entry<LocalDate,Double>> it=values.descendingMap().entrySet().iterator();
 Map.Entry<LocalDate,Double> latest=it.next(),last=latest;int direction=0,count=0;
 while(it.hasNext()){
 Map.Entry<LocalDate,Double> prev=it.next();
 int sign=Math.abs(last.getValue()/prev.getValue()-1)<0.0000001?0:Double.compare(last.getValue(),prev.getValue());
 if(count==0)direction=sign;else if(sign!=direction)break;
 count++;last=prev;
 }
 long days=java.time.temporal.ChronoUnit.DAYS.between(last.getKey(),latest.getKey());
 return (direction>0?"↑":direction<0?"↓":"=")+" "+count+(count==1?" sesiune":" sesiuni")+(direction>0?" în creștere":direction<0?" în scădere":" stabile")+" · "+days+(days==1?" zi":" zile")+" · "+source;
 }
}
