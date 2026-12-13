from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 89; versionName '10.0-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a='d.addView(calc93,calcSpace97);'
assert a in t
t=t.replace(a,'''actions92.setGravity(android.view.Gravity.CENTER_VERTICAL);actions92.setBaselineAligned(false);actions92.setClipChildren(false);actions92.setClipToPadding(false);actions92.setPadding(dp(2),dp(4),dp(2),dp(4));d.setClipChildren(false);d.setClipToPadding(false);for(int j100=0;j100<actions92.getChildCount();j100++){android.view.View child100=actions92.getChildAt(j100);LinearLayout.LayoutParams lp100=new LinearLayout.LayoutParams(0,dp(72),1);lp100.gravity=android.view.Gravity.CENTER_VERTICAL;lp100.setMargins(0,0,j100==2?0:dp(8),0);child100.setLayoutParams(lp100);child100.setTranslationY(0);if(child100 instanceof Button){Button b100=(Button)child100;b100.post(()->{b100.setTranslationY(0);b100.setGravity(android.view.Gravity.CENTER);b100.setPadding(dp(3),dp(7),dp(3),dp(7));b100.setBackground(new android.graphics.drawable.InsetDrawable(frame84(0xFF211B12,0xFF65543A,12),dp(1)));});}}d.addView(calc93,calcSpace97);''')
s.write_text(t)
