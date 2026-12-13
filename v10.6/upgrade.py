from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 95; versionName '10.6-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
assert '+" "+currency+" ("+symbol+")"' in t
t=t.replace('+" "+currency+" ("+symbol+")"','+" "+currency')
s.write_text(t)
