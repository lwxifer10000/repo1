from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
s=j/"Spot.java"
t=s.read_text()
a=t.index(" String weekly(int metal){")
b=t.index("    void setMetalText",a)
local=t[a:b].replace("String weekly(int metal)","String localTrend(int metal)")
t=t[:a]+''' final java.util.concurrent.ConcurrentHashMap<String,String> onlineTrends=new java.util.concurrent.ConcurrentHashMap<>();
 final java.util.Set<String> trendBusy=java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<String,Boolean>());
 String weekly(int metal){
 final int source=provider;final String base=currency, code=codes[metal], token=keys[source]==null?"":keys[source];
 final String id=source+":"+base+":"+code+":"+token;
 String found=onlineTrends.get(id);
 if(found!=null&&!found.isEmpty())return found;
 if(found==null&&trendBusy.add(id))new Thread(()->{
 String result="";
 try{result=Trend.fetch(source,base,code,token);}catch(Exception ignored){}
 onlineTrends.put(id,result);trendBusy.remove(id);
 runOnUiThread(()->{if(provider==source&&currency.equals(base)&&java.util.Objects.equals(keys[source]==null?"":keys[source],token)){
 TextView row=rows[metal];String value=row.getText().toString();int cut=value.lastIndexOf('\\n');if(cut>=0)setMetalText(row,value.substring(0,cut));}});
 }).start();
 return localTrend(metal);
 }
'''+local+t[b:]
t=t.replace("if(v instanceof Button){Button b=(Button)v;","if(v instanceof TextView){TextView tv=(TextView)v;int style=tv.getTypeface()==null?0:tv.getTypeface().getStyle();tv.setTypeface(android.graphics.Typeface.create(v instanceof Button?\"sans-serif-medium\":\"sans-serif\",style));}if(v instanceof Button){Button b=(Button)v;")
t=t.replace("int metal=-1;for(int i=0;i<rows.length;i++)","view.setTypeface(android.graphics.Typeface.create(\"sans-serif\",0));int metal=-1;for(int i=0;i<rows.length;i++)")
s.write_text(t)
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 14; versionName '2.3'","versionCode 15; versionName '2.4'"))
(j/"Trend.java").write_text('''package ro.spotpatru;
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
 LocalDate today=LocalDate.now(ZoneOffset.UTC),start=today.minusDays(3);
 if(source==3&&!key.isEmpty())try{
 String url="https://www.goldapi.io/api/"+code+"/"+base;
 JSONObject current=Quotes.request(url,"x-access-token",key);
 for(int n=3;n>=1;n--)try{
 JSONObject old=Quotes.request(url+"/"+today.minusDays(n).format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE),"x-access-token",key);
 return label(old.getDouble("price"),current.getDouble("price"),n,"GoldAPI.io");
 }catch(Exception ignored){}
 }catch(Exception ignored){}
 String symbol=code.equals("XAU")?"GC=F":code.equals("XAG")?"SI=F":code.equals("XPD")?"PA=F":"PL=F";
 JSONObject r=Quotes.get("https://query1.finance.yahoo.com/v8/finance/chart/"+java.net.URLEncoder.encode(symbol,"UTF-8")+"?range=10d&interval=1d").getJSONObject("chart").getJSONArray("result").getJSONObject(0);
 JSONArray ts=r.getJSONArray("timestamp"),cl=r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
 TreeMap<LocalDate,Double> values=new TreeMap<>();
 for(int i=0;i<ts.length();i++){double v=cl.optDouble(i,Double.NaN);if(v>0&&Double.isFinite(v))values.put(Instant.ofEpochSecond(ts.getLong(i)).atZone(ZoneOffset.UTC).toLocalDate(),v);}
 if(values.size()<2)throw new IllegalStateException();
 LocalDate end=values.lastKey();if(end.isBefore(today.minusDays(4)))throw new IllegalStateException();
 Map.Entry<LocalDate,Double> first=values.ceilingEntry(end.minusDays(3));if(first==null||!first.getKey().isBefore(end))throw new IllegalStateException();
 double a=first.getValue(),b=values.lastEntry().getValue();
 if(!base.equals("USD")){
 JSONObject fx=Quotes.get("https://api.frankfurter.dev/v1/"+first.getKey().minusDays(7)+".."+end+"?base=USD&symbols="+base).getJSONObject("rates");
 TreeMap<LocalDate,Double> rates=new TreeMap<>();Iterator<String> it=fx.keys();while(it.hasNext()){String d=it.next();rates.put(LocalDate.parse(d),fx.getJSONObject(d).getDouble(base));}
 a*=rates.floorEntry(first.getKey()).getValue();b*=rates.floorEntry(end).getValue();
 }
 return label(a,b,java.time.temporal.ChronoUnit.DAYS.between(first.getKey(),end),"Yahoo futures");
 }
}
''')
