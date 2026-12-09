from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 57; versionName '6.6-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index(' TextView attribution=label33(')
b=t.index('\n',t.index(' attribution.setOnClickListener',a))
t=t[:a]+t[b:]
t=t.replace('c.addView(msg,new LinearLayout.LayoutParams(-1,-2));new ThemedBuilder','c.addView(msg,new LinearLayout.LayoutParams(-1,-2));label33(c,"CaratAtlas · CC BY 4.0 · https://caratatlas.com/api",13,0xFFEAC875);new ThemedBuilder')
t=t.replace('void settings39(){','void settings39(){prefs.edit().remove("or64key").remove("gemini65key").remove("or64model").remove("gemini65model").apply();')
s.write_text(t)
