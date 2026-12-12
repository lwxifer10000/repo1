from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 71; versionName '8.2-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
t=t.replace('card.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);','card.setVisibility(android.view.View.GONE);')
a=t.index(' label33(d,tr36("Valoarea metalului","Metal value")')
b=t.index(' label33(d,tr36("Sursă selectată:',a)
t=t[:a]+t[b:]
t=t.replace(' label33(d,tr36("Sursă selectată: ","Selected source: ")+providers[provider],12,0xFFAAAAAA);','')
t=t.replace('Futures · curs valutar recent','Istoric futures').replace('Futures · date disponibile','Istoric futures')
t=t.replace('Yahoo futures','Futures').replace('Yahoo Futures','Futures')
s.write_text(t)
