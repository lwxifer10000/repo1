from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 48; versionName '5.7-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
needle='spark.setOnClickListener(v->showMetalHistory(metal));'
assert needle in t
t=t.replace(needle,needle+'''
 Button collapse57=new Button(this);collapse57.setAllCaps(false);collapse57.setTextColor(card.getCurrentTextColor());collapse57.setTextSize(18);collapse57.setPadding(0,0,0,0);collapse57.setMinHeight(0);collapse57.setMinimumHeight(0);collapse57.setBackgroundColor(android.graphics.Color.TRANSPARENT);
 tile.addView(collapse57,new LinearLayout.LayoutParams(-1,dp(44)));
 Runnable toggle57=()->{boolean open=prefs.getBoolean("metal57open:"+metal,true);spark.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);collapse57.setText(open?"⌃":"⌄");collapse57.setContentDescription(open?tr36("Minimizează graficul","Collapse chart"):tr36("Extinde graficul","Expand chart"));};
 collapse57.setOnClickListener(v->{prefs.edit().putBoolean("metal57open:"+metal,!prefs.getBoolean("metal57open:"+metal,true)).apply();toggle57.run();});toggle57.run();
 ''',1)
# Keep the existing tile frame logic valid with the additional control.
t=t.replace('((LinearLayout)view.getParent()).getChildCount()==2','((LinearLayout)view.getParent()).getChildCount()>=2')
s.write_text(t)
