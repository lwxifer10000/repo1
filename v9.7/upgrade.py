from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 86; versionName '9.7-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a='d.addView(calc93);'
assert a in t
t=t.replace(a,'calc93.setPadding(dp(12),dp(12),dp(12),dp(12));calc93.setBackground(frame84(0xFF101010,0xFF39332A,16));LinearLayout.LayoutParams calcSpace97=new LinearLayout.LayoutParams(-1,-2);calcSpace97.setMargins(dp(2),dp(10),dp(2),dp(10));d.addView(calc93,calcSpace97);')
t=t.replace('b95.setCompoundDrawables(null,null,null,null);','b95.setCompoundDrawables(null,i95==0?calendar92():i95==1?icon85(true):icon85(false),null,null);b95.setBackground(frame84(0xFF211B12,0xFF65543A,14));b95.setTextColor(0xFFE8D6B5);b95.setGravity(android.view.Gravity.CENTER);')
t=t.replace('cp95=new LinearLayout.LayoutParams(0,dp(44),1)','cp95=new LinearLayout.LayoutParams(0,dp(60),1)').replace('dailyParams92=new LinearLayout.LayoutParams(0,dp(44),1)','dailyParams92=new LinearLayout.LayoutParams(0,dp(60),1)').replace('actions92.addView(history85,new LinearLayout.LayoutParams(0,dp(44),1))','actions92.addView(history85,new LinearLayout.LayoutParams(0,dp(60),1))').replace('cp95.setMargins(0,0,dp(6),0)','cp95.setMargins(0,0,dp(8),0)')
s.write_text(t)
s=p/"src/main/java/ro/spotpatru/History.java"
t=s.read_text()
a='if(header93!=null){header93.addView(history93,mid93);header93.addView(fx,new LinearLayout.LayoutParams(-2,a.dp(44)));}else{p.addView(history93);p.addView(fx);}'
assert a in t
t=t.replace(a,'''if(header93==null){header93=new LinearLayout(a);header93.setGravity(android.view.Gravity.CENTER_VERTICAL);android.view.View back97=p.getChildAt(0);if(back97 instanceof Button){p.removeView(back97);header93.addView(back97,new LinearLayout.LayoutParams(-2,a.dp(44)));}p.addView(header93,0,new LinearLayout.LayoutParams(-1,-2));}android.view.View space97=new android.view.View(a);header93.addView(space97,new LinearLayout.LayoutParams(0,1,1));header93.addView(fx,new LinearLayout.LayoutParams(-2,a.dp(44)));''')
s.write_text(t)
