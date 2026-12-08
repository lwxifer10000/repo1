from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 39; versionName '4.8'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text().replace('if(prefs!=null&&!offline45())checkUpdate45(false);','')
t=t.replace('void schedule47(){','void schedule47(){try{schedule48();}catch(RuntimeException e){prefs.edit().putBoolean("bg47",false).apply();toast45(tr36("Actualizarea în fundal nu este disponibilă","Background refresh unavailable"));}}\n void schedule48(){')
t=t.replace('bg.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("bg47",on).apply();schedule47();});','bg.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("bg47",on).apply();schedule47();if(on&&!prefs.getBoolean("bg47",false))bg.setChecked(false);});')
# Android requires the network-state permission for network-constrained jobs.
s.write_text(t)
m=p/"src/main/AndroidManifest.xml"
a=m.read_text()
if 'android.permission.ACCESS_NETWORK_STATE' not in a:a=a.replace('<application','<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"/>\n<application',1)
m.write_text(a)
