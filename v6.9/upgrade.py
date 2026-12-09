from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 60; versionName '6.9-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index('for(int k=1;k<5;k++){final LinearLayout panel=details[k];button33(panel,"Gem Index')
b=t.index('\n',a)
t=t[:a]+t[b:]
a=t.index(' void openGem61(')
b=t.index(' void collapseCalc62(',a)
t=t[:a]+t[b:]
assert 'openGem61(' not in t
assert 'gemMarket68(details[1],details[2]);' in t
s.write_text(t)
