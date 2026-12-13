from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 85; versionName '9.6-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a='d.addView(dailyPanel92,new LinearLayout.LayoutParams(-1,-2));'
assert a in t
t=t.replace(a,'LinearLayout.LayoutParams dailySpace96=new LinearLayout.LayoutParams(-1,-2);dailySpace96.setMargins(dp(2),dp(10),dp(2),dp(10));d.addView(dailyPanel92,dailySpace96);')
t=t.replace('dailyPanel92.setPadding(dp(8),dp(8),dp(8),dp(8))','dailyPanel92.setPadding(dp(12),dp(12),dp(12),dp(12))')
s.write_text(t)
