from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 84; versionName '9.5-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
anchor="d.removeView(calcHead93);d.removeView(calc93);d.addView(calcHead93);d.addView(calc93);"
assert anchor in t
t=t.replace(anchor,'''d.removeView(calcHead93);d.removeView(calc93);calcHead93.removeView(calcToggle93);LinearLayout.LayoutParams cp95=new LinearLayout.LayoutParams(0,dp(44),1);cp95.setMargins(0,0,dp(6),0);actions92.addView(calcToggle93,1,cp95);for(int i95=0;i95<actions92.getChildCount();i95++){android.view.View v95=actions92.getChildAt(i95);if(v95 instanceof Button){Button b95=(Button)v95;b95.setTextSize(11);b95.setPadding(dp(2),0,dp(2),0);b95.setMinWidth(0);b95.setMinimumWidth(0);b95.setCompoundDrawablePadding(dp(2));b95.setCompoundDrawables(null,null,null,null);b95.setMaxLines(2);}}d.addView(calc93);''')
s.write_text(t)
s=p/"src/main/java/ro/spotpatru/History.java"
t=s.read_text()
t=t.replace('history93.setOnClickListener(v->','history93.setVisibility(GONE);history93.setOnClickListener(v->')
t=t.replace('quotes91.setVisibility(open?VISIBLE:GONE);','quotes91.setVisibility(GONE);')
s.write_text(t)
