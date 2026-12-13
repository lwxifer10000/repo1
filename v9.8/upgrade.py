from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 87; versionName '9.8-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a='tile.setPadding(dp(12),dp(8),dp(12),dp(12));'
assert a in t
t=t.replace(a,'tile.setPadding(dp(16),dp(14),dp(16),dp(18));')
t=t.replace('lp.setMargins(dp(4),dp(5),dp(4),dp(5));LinearLayout tile','lp.setMargins(dp(2),dp(8),dp(2),dp(8));LinearLayout tile')
t=t.replace('d.addView(actions92,new LinearLayout.LayoutParams(-1,-2));','LinearLayout.LayoutParams actionSpace98=new LinearLayout.LayoutParams(-1,-2);actionSpace98.setMargins(0,dp(12),0,dp(12));d.addView(actions92,actionSpace98);')
t=t.replace('cp95=new LinearLayout.LayoutParams(0,dp(60),1)','cp95=new LinearLayout.LayoutParams(0,dp(70),1)').replace('dailyParams92=new LinearLayout.LayoutParams(0,dp(60),1)','dailyParams92=new LinearLayout.LayoutParams(0,dp(70),1)').replace('actions92.addView(history85,new LinearLayout.LayoutParams(0,dp(60),1))','actions92.addView(history85,new LinearLayout.LayoutParams(0,dp(70),1))')
s.write_text(t)
