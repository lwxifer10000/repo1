from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 67; versionName '7.6-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
old='button33(extra33,"NVIDIA · API",()->nvSettings70());'
assert old in t
t=t.replace(old,'')
anchor='LinearLayout lang=card33(extra33,0xFFEAC875);'
assert anchor in t
t=t.replace(anchor,'''LinearLayout gem76=card33(extra33,0xFFEAC875);label33(gem76,tr36("Evaluarea pietrelor prețioase","Gemstone valuation"),19,0xFFEAC875);button33(gem76,tr36("Configurare AI · NVIDIA NIM","AI configuration · NVIDIA NIM"),()->nvSettings70());
 '''+anchor,1)
a=t.index('String[] links={',t.index('void about54('));b=t.index('};',a)
t=t[:a]+'''String[] links={"https://metalpriceapi.com","https://gold-api.com","https://metals.dev","https://www.goldapi.io","https://goldprice.dev","https://ounceprice.com","https://finance.yahoo.com","https://frankfurter.dev","https://caratatlas.com/api","https://www.gemfieldsgroup.com/","https://build.nvidia.com/","https://github.com/lwxifer10000/repo1"'''+t[b:]
t=t.replace('url.contains("caratatlas")?','(url.contains("caratatlas")||url.contains("ounceprice"))?')
a=t.index(' void fallback44(');b=t.index(' void remember44(',a)
t=t[:a]+''' boolean eligible76(int n){return n>=0&&n<providers.length&&(n==1||n>=4||(n<keys.length&&keys[n]!=null&&!keys[n].trim().isEmpty()));}
 void fallback44(int failed,String base){if(offline45()||!prefs.getBoolean("auto44",true)||provider!=failed||!currency.equals(base)||isFinishing())return;long now=android.os.SystemClock.elapsedRealtime();if(now-fallbackTime44>120000L)attempts44=0;fallbackTime44=now;if(attempts44>=providers.length-1)return;for(int step=1;step<providers.length;step++){int next=(failed+step)%providers.length;if(!eligible76(next))continue;attempts44++;provider=next;prefs.edit().putInt("provider",next).apply();if(source44!=null)source44.setText(providers[next]+" ▾");reset();return;}}
'''+t[b:]
anchor='if(result!=null){prefs.edit().putString("p"+source+base,result)'
assert anchor in t
t=t.replace(anchor,'if(result!=null){attempts44=0;prefs.edit().putString("p"+source+base,result)',1)
anchor='settings47(sources);'
assert anchor in t
t=t.replace(anchor,anchor+'''label33(sources,tr36("Surse automate disponibile:","Available automatic sources:"),14,0xFFEAC875);for(int i=0;i<providers.length;i++)label33(sources,providers[i]+" · "+(eligible76(i)?tr36("Disponibilă","Eligible"):tr36("Necesită cheie API","API key required")),13,0xFFEAC875);''',1)
s.write_text(t)
