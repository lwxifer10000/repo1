from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 63; versionName '7.2-beta'",g.read_text()))
j=p/"src/main/java/ro/spotpatru"
s=j/"Spot.java";t=s.read_text()
a=t.index(' void gems58(')
b=t.index(' void hideCopperSelector60',a)
# Restrict array/loop reversal to code outside the five gemstone calculator.
part=t[a:b]
t=t[:a]+'GEM_PLACEHOLDER_72'+t[b:]
t=t.replace(',"XCU"','').replace(',"Cupru"','').replace(',"Copper"','').replace(',"Cu"','').replace(',(java.util.Locale.getDefault().getLanguage().equals("ro")?"Cupru":"Copper")','')
t=t.replace('new TextView[5]','new TextView[4]').replace('new double[5]','new double[4]').replace('new boolean[5]','new boolean[4]').replace(',0xFFB87333','').replace(',{"","999","995","990"}','').replace(',{1000,999,995,990}','')
for v in ['i','m','k']:t=t.replace('for(int '+v+'=0;'+v+'<5;'+v+'++)','for(int '+v+'=0;'+v+'<4;'+v+'++)')
t=t.replace('for(int r=0;r<3;r++)','for(int r=0;r<2;r++)').replace('x.optInt("m")>4','x.optInt("m")>3')
t=re.sub(r'if\(metal==4\)\{android\.view\.View spacer=.*?pair\.addView\(spacer,blank\);\}','',t)
t=t.replace('parent.post(()->hideCopperSelector60(parent));','').replace('if(raw!=null)raw=Quotes.copper58(raw,base);','')
a=t.index(' void hideCopperSelector60(');b=t.index('\n }',a)+3
t=t[:a]+t[b:]
t=t.replace('GEM_PLACEHOLDER_72',part)
# Filter legacy copper records on read, preserving original stored records.
a=t.index('JSONArray list33(');b=t.index('{',a)
# Rename original reader and add wrapper using its return type.
t=t[:a]+t[a:].replace('JSONArray list33(','JSONArray listRaw72(',1)
a=t.rfind('}')
t=t[:a]+''' org.json.JSONArray list33(String id){org.json.JSONArray raw=listRaw72(id),out=new org.json.JSONArray();for(int i=0;i<raw.length();i++){Object v=raw.opt(i);if(v instanceof org.json.JSONObject&&((org.json.JSONObject)v).optInt("m",-1)==4)continue;out.put(v);}return out;}
'''+t[a:]
s.write_text(t)
for name in ['Quotes.java','History.java','Trend.java']:
 s=j/name;t=s.read_text().replace(',"XCU"','').replace(',"copper"','').replace(',"HG"','').replace('if("XCU".equals(metal))continue;','').replace('i<names.length;i++','i<4;i++').replace('(i==4?453.59237:31.1034768)','31.1034768').replace(':code.equals("XCU")?"HG=F"','').replace('*(code.equals("XCU")?31.1034768/453.59237:1)','')
 t=t.replace(' static String copper58(String raw,String base){return raw;}','')
 s.write_text(t)
