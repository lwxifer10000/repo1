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
 JSONObject r=null;
 for(String host:new String[]{"query1.finance.yahoo.com","query2.finance.yahoo.com"})try{
 r=historyRequest("https://"+host+"/v8/finance/chart/"+java.net.URLEncoder.encode(symbol,"UTF-8")+"?range=1y&interval=1d").getJSONObject("chart").getJSONArray("result").getJSONObject(0);break;
 }catch(Exception ignored){}
 if(r==null)throw new java.io.IOException("Yahoo indisponibil");
 JSONArray ts=r.getJSONArray("timestamp"),cl=r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
 TreeMap<LocalDate,Double> values=new TreeMap<>();
 for(int i=0;i<ts.length();i++){double v=cl.optDouble(i,Double.NaN);if(v>0&&Double.isFinite(v))values.put(Instant.ofEpochSecond(ts.getLong(i)).atZone(ZoneOffset.UTC).toLocalDate(),v);}
 if(values.size()<2)throw new IllegalStateException("date insuficiente");
 LocalDate end=values.lastKey();if(end.isBefore(today.minusDays(4)))throw new IllegalStateException("date vechi");
 values.headMap(start,false).clear();
 if(values.size()<2)throw new IllegalStateException("date insuficiente");
 if(!base.equals("USD")){
 JSONObject fx=Quotes.get("https://api.frankfurter.dev/v1/"+start.minusDays(7)+".."+end+"?base=USD&symbols="+base).getJSONObject("rates");
 TreeMap<LocalDate,Double> rates=new TreeMap<>();Iterator<String> it=fx.keys();while(it.hasNext()){String d=it.next();rates.put(LocalDate.parse(d),fx.getJSONObject(d).getDouble(base));}
 for(Iterator<Map.Entry<LocalDate,Double>> i=values.entrySet().iterator();i.hasNext();){Map.Entry<LocalDate,Double> e=i.next();Map.Entry<LocalDate,Double> rate=rates.floorEntry(e.getKey());if(rate==null||!QuoteEngine.positive(rate.getValue()))i.remove();else e.setValue(e.getValue()*rate.getValue());}if(values.size()<2)throw new java.io.IOException("Insufficient FX");
 }
 return remember(base,code,values,"Yahoo futures");
 }
 static JSONObject historyRequest(String url)throws Exception{
 javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)new java.net.URL(url).openConnection();
 try{c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("User-Agent","Mozilla/5.0");c.setRequestProperty("Accept","application/json");
 try(java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String l;while((l=reader.readLine())!=null)b.append(l);return new JSONObject(b.toString());}
 }finally{c.disconnect();}
 }
 static final class Series{final long[] dates;final double[] values;Series(long[] dates,double[] values){this.dates=dates;this.values=values;}}
 static final java.util.concurrent.ConcurrentHashMap<String,Series> series=new java.util.concurrent.ConcurrentHashMap<>();
 static Series snapshot(String id){return series.get(id);}
 static void load(android.content.SharedPreferences prefs,String id){if(series.containsKey(id))return;try{JSONArray a=new JSONArray(prefs.getString("trend119:"+id,"[]"));if(a.length()<2||a.length()>400)return;long[] dates=new long[a.length()];double[] values=new double[a.length()];for(int i=0;i<a.length();i++){JSONArray x=a.getJSONArray(i);dates[i]=x.getLong(0);values[i]=x.getDouble(1);if(!QuoteEngine.positive(values[i])||(i>0&&dates[i]<=dates[i-1]))return;}series.putIfAbsent(id,new Series(dates,values));}catch(Exception ignored){}}
 static void save(android.content.SharedPreferences prefs,String id){Series snap=snapshot(id);if(snap==null)return;try{JSONArray a=new JSONArray();for(int i=0;i<snap.dates.length;i++)a.put(new JSONArray().put(snap.dates[i]).put(snap.values[i]));prefs.edit().putString("trend119:"+id,a.toString()).apply();}catch(Exception ignored){}}

 static final java.util.concurrent.ConcurrentHashMap<String,double[]> hourly=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.concurrent.ConcurrentHashMap<String,Long> hourlyTimes=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.Set<String> hourlyBusy=java.util.concurrent.ConcurrentHashMap.newKeySet();
 static void intraday(String base,String code){
 String id=base+code;if(System.currentTimeMillis()-hourlyTimes.getOrDefault(id,0L)<300000||!hourlyBusy.add(id))return;
 new Thread(()->{try{
 String symbol=code.equals("XAU")?"GC=F":code.equals("XAG")?"SI=F":code.equals("XPD")?"PA=F":"PL=F";
 JSONObject r=null;for(String host:new String[]{"query1.finance.yahoo.com","query2.finance.yahoo.com"})try{r=historyRequest("https://"+host+"/v8/finance/chart/"+java.net.URLEncoder.encode(symbol,"UTF-8")+"?range=5d&interval=15m").getJSONObject("chart").getJSONArray("result").getJSONObject(0);break;}catch(Exception ignored){}
 if(r==null)throw new Exception();
 JSONArray ts=r.getJSONArray("timestamp"),cl=r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
 double fx=base.equals("USD")?1:Quotes.get("https://api.frankfurter.dev/v1/latest?base=USD&symbols="+base).getJSONObject("rates").getDouble(base);
 java.util.ArrayList<Double> a=new java.util.ArrayList<>();long cutoff=System.currentTimeMillis()/1000-86400;
 for(int i=0;i<ts.length();i++){double v=cl.optDouble(i,Double.NaN);if(ts.getLong(i)>=cutoff&&v>0&&Double.isFinite(v))a.add(v*fx);}
 hourly.put(id,a.stream().mapToDouble(Double::doubleValue).toArray());
 }catch(Exception e){hourly.remove(id);}finally{hourlyTimes.put(id,System.currentTimeMillis());hourlyBusy.remove(id);}}).start();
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
