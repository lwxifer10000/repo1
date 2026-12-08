from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 16; versionName '2.5'","versionCode 17; versionName '2.6'"))
s=j/"Spot.java"
t=s.read_text()
a=t.index(" final java.util.concurrent.ConcurrentHashMap<String,String> onlineTrends")
b=t.index(" String localTrend",a)
t=t[:a]+''' final java.util.concurrent.ConcurrentHashMap<String,String> onlineTrends=new java.util.concurrent.ConcurrentHashMap<>();
 final java.util.concurrent.ConcurrentHashMap<String,Long> trendTimes=new java.util.concurrent.ConcurrentHashMap<>();
 final java.util.Set<String> trendBusy=java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<String,Boolean>());
 String weekly(int metal){
 final int source=provider;final String base=currency, code=codes[metal], token=keys[source]==null?"":keys[source];
 final String id=source+":"+base+":"+code+":"+token;
 final String cache="trend26:"+source+":"+base+":"+code;
 String found=onlineTrends.get(id);long now=System.currentTimeMillis();
 if(now-trendTimes.getOrDefault(id,0L)>300000L&&trendBusy.add(id))new Thread(()->{
 String result;
 try{result=Trend.fetch(source,base,code,token);prefs.edit().putString(cache,result).apply();}catch(Exception e){String saved=prefs.getString(cache,"");result=saved.isEmpty()?"· Istoric: "+e.getMessage():saved+" · salvat";}
 onlineTrends.put(id,result);trendTimes.put(id,System.currentTimeMillis());trendBusy.remove(id);
 runOnUiThread(()->{if(provider==source&&currency.equals(base)&&java.util.Objects.equals(keys[source]==null?"":keys[source],token)){
 TextView row=rows[metal];String value=row.getText().toString();int cut=value.lastIndexOf('\\n');if(cut>=0)setMetalText(row,value.substring(0,cut));}});
 }).start();
 return found==null?"· Se încarcă istoricul":found;
 }
'''+t[b:]
t=t.replace('view.setPadding(dp(18),dp(16),dp(18),dp(16));','view.setPadding(dp(10),dp(12),dp(10),dp(12));view.setTextSize(15);')
# Reparent existing cards after the existing click listeners have been installed.
needle='styleButtons(page);'
assert needle in t
t=t.replace(needle,'''styleButtons(page);if(rows[0]!=null&&rows[0].getParent() instanceof LinearLayout){
 LinearLayout parent=(LinearLayout)rows[0].getParent();int at=parent.indexOfChild(rows[0]);
 for(TextView card:rows)parent.removeView(card);
 for(int r=0;r<2;r++){LinearLayout pair=new LinearLayout(this);pair.setOrientation(0);parent.addView(pair,at+r,new LinearLayout.LayoutParams(-1,-2));
 for(int k=0;k<2;k++){TextView card=rows[r*2+k];LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(4),dp(5),dp(4),dp(5));pair.addView(card,lp);card.setTextSize(15);}}
 }''',1)
s.write_text(t)
s=j/"Trend.java"
t=s.read_text()
a=t.index(" String symbol=")
t=t[:a]+''' if(source==3&&!key.isEmpty())try{
 TreeMap<LocalDate,Double> direct=new TreeMap<>();
 String url="https://www.goldapi.io/api/"+code+"/"+base;
 JSONObject current=Quotes.request(url,"x-access-token",key);direct.put(today,current.getDouble("price"));
 for(int n=1;n<=90;n++){
 LocalDate d=today.minusDays(n);if(d.getDayOfWeek()==DayOfWeek.SATURDAY||d.getDayOfWeek()==DayOfWeek.SUNDAY)continue;
 try{JSONObject old=Quotes.request(url+"/"+d.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE),"x-access-token",key);direct.put(d,old.getDouble("price"));}catch(Exception e){break;}
 if(direct.size()>=3){String st=streak(direct,"GoldAPI.io");if(!st.startsWith("↑ "+(direct.size()-1)+" ")&&!st.startsWith("↓ "+(direct.size()-1)+" ")&&!st.startsWith("= "+(direct.size()-1)+" "))return st;}
 }
 if(direct.size()>=2)return streak(direct,"GoldAPI.io");
 }catch(Exception ignored){}
'''+t[a:]
a=t.index(' JSONObject r=Quotes.get(')
b=t.index(' JSONArray ts=',a)
t=t[:a]+''' JSONObject r=null;
 for(String host:new String[]{"query1.finance.yahoo.com","query2.finance.yahoo.com"})try{
 r=historyRequest("https://"+host+"/v8/finance/chart/"+java.net.URLEncoder.encode(symbol,"UTF-8")+"?range=3mo&interval=1d").getJSONObject("chart").getJSONArray("result").getJSONObject(0);break;
 }catch(Exception ignored){}
 if(r==null)throw new java.io.IOException("Yahoo indisponibil");
'''+t[b:]
t=t.replace('if(values.size()<2)throw new IllegalStateException();','if(values.size()<2)throw new IllegalStateException("date insuficiente");').replace('throw new IllegalStateException();','throw new IllegalStateException("date vechi");')
a=t.index(' static String streak(')
t=t[:a]+''' static JSONObject historyRequest(String url)throws Exception{
 javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)new java.net.URL(url).openConnection();
 try{c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("User-Agent","Mozilla/5.0");c.setRequestProperty("Accept","application/json");
 try(java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String l;while((l=reader.readLine())!=null)b.append(l);return new JSONObject(b.toString());}
 }finally{c.disconnect();}
 }
'''+t[a:]
s.write_text(t)
