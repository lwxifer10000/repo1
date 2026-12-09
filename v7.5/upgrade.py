from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 66; versionName '7.5-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
t=t.replace('String[] keys=new String[4]','String[] keys=new String[6]').replace('"MetalpriceAPI","Gold API","Metals.Dev","GoldAPI.io"','"MetalpriceAPI","Gold API","Metals.Dev","GoldAPI.io","GoldPrice.dev","Ounceprice"').replace('Math.min(3,prefs.getInt("provider",0))','Math.min(5,prefs.getInt("provider",0))').replace('if(i==1)reset();','if(i==1||i>=4)reset();').replace('if(next!=1&&(next>=keys.length','if(next!=1&&next<4&&(next>=keys.length')
t=t.replace('"https://github.com/lwxifer10000/repo1"}','"https://github.com/lwxifer10000/repo1","https://goldprice.dev","https://ounceprice.com","https://creativecommons.org/licenses/by/4.0/"}')
anchor='void draw(String message){'
assert anchor in t
t=t.replace(anchor,anchor+'''
 if(provider>=4){String url=provider==4?"https://goldprice.dev":"https://ounceprice.com";String info=provider==4?tr36("GoldPrice.dev · întârziere 15 min","GoldPrice.dev · 15 min delay"):tr36("Ounceprice · date zilnice · CC BY 4.0","Ounceprice · daily data · CC BY 4.0");try{JSONObject q=new JSONObject(prefs.getString("p"+provider+currency,"{}"));info+=" · "+q.optString("sourceDate","");}catch(Exception ignored){}status.setOnClickListener(v->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)));}catch(Exception ignored){}});message=message+"\\\\n"+info+" · "+url;}else status.setOnClickListener(null);
 ''',1)
s.write_text(t)
s=p/"src/main/java/ro/spotpatru/Quotes.java";t=s.read_text()
anchor='if(source==1)return fallback(base);'
assert anchor in t
t=t.replace(anchor,anchor+'if(source==4||source==5)return public75(source,base);')
a=t.rfind('}')
t=t[:a]+'''
 static JSONObject daily75;static long dailyTime75;
 static synchronized JSONObject daily75()throws Exception{long now=System.currentTimeMillis();if(daily75==null||now-dailyTime75>=86400000L){daily75=get("https://ounceprice.com/data/spot.json");dailyTime75=now;}return daily75;}
 static String public75(int source,String base)throws Exception{
 JSONObject rates=new JSONObject();String date="";
 double fx=base.equals("USD")?1:get("https://api.frankfurter.dev/v1/latest?base=USD&symbols="+base).getJSONObject("rates").getDouble(base);
 if(source==4){JSONArray a=get("https://api.goldprice.dev/v1/prices").getJSONArray("symbols");for(int i=0;i<a.length();i++){JSONObject q=a.getJSONObject(i);String code=q.optString("symbol");if(!java.util.Arrays.asList(Spot.codes).contains(code)||!"USD".equals(q.optString("quote_currency"))||!"troy_ounce".equals(q.optString("unit"))||!"spot".equals(q.optString("contract_type"))||q.optBoolean("is_stale",true))continue;double v=q.getDouble("price");if(v>0&&Double.isFinite(v*fx)){rates.put(base+code,v*fx);String d=q.getString("computed_at");if(date.isEmpty()||d.compareTo(date)<0)date=d;}}}
 else{JSONObject m=daily75().getJSONObject("metals");String[] names={"gold","silver","palladium","platinum"};for(int i=0;i<4;i++){JSONObject q=m.getJSONObject(names[i]).getJSONObject("latest");double v=q.getDouble("usd");String d=q.getString("date");if(!d.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||!(v>0)||!Double.isFinite(v*fx))throw new IOException("Invalid daily quote");rates.put(base+Spot.codes[i],v*fx);if(date.isEmpty()||d.compareTo(date)<0)date=d;}}
 if(rates.length()!=4)throw new IOException("Incomplete quotes");return new JSONObject().put("rates",rates).put("base",base).put("sourceDate",date).toString();
 }
'''+t[a:]
s.write_text(t)
