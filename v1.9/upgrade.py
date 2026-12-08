from pathlib import Path
import re
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 9; versionName '1.8'","versionCode 10; versionName '1.9'")
s=j/"Spot.java"
edit(s,'History history=History.attach(this,content);history.load(metal);','''TextView heading=text(metals[metal],26);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);heading.setTextColor(rows[metal].getCurrentTextColor());
 History history=History.attach(this,content);history.load(metal);''')
t=s.read_text()
# Remove any remaining static history heading and subtitle from the main page.
t=re.sub(r'text\("Istoric",\s*26\);','',t)
t=re.sub(r'text\("Istoric disponibil · USD, EUR, RON pe gram · Lunar",\s*\d+\);','',t)
s.write_text(t)
h=j/"History.java"
edit(h,'hideMetalSelectors(p);','''hideMetalSelectors(p);
 for(int i=p.getChildCount()-1;i>=0;i--){android.view.View child=p.getChildAt(i);if(child instanceof LinearLayout){LinearLayout group=(LinearLayout)child;boolean any=false;for(int k=0;k<group.getChildCount();k++)if(group.getChildAt(k).getVisibility()!=android.view.View.GONE)any=true;if(!any)group.setVisibility(android.view.View.GONE);}}''')
edit(h,'p.addView(this,new LinearLayout.LayoutParams(-1,a.dp(300)));','''android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setColor(0xFF171A20);frame.setCornerRadius(a.dp(20));frame.setStroke(a.dp(1),0xFFEAC875);
 LinearLayout chartFrame=new LinearLayout(a);chartFrame.setOrientation(1);chartFrame.setPadding(a.dp(2),a.dp(2),a.dp(2),a.dp(2));chartFrame.setBackground(frame);
 LinearLayout.LayoutParams chartParams=new LinearLayout.LayoutParams(-1,-2);chartParams.setMargins(a.dp(4),a.dp(8),a.dp(4),a.dp(8));p.addView(chartFrame,chartParams);chartFrame.addView(this,new LinearLayout.LayoutParams(-1,a.dp(300)));''')
# Yahoo range=max requests the complete available series.
t=h.read_text()
t=t.replace('period1=0&period2=', 'period1=0&period2=')
t=re.sub(r'period1=0&period2="\s*\+\s*[^;\n]+?\+\s*"&interval=1mo', 'range=max&interval=1mo',t)
# Hide any metal-choice button by matching the full metal name even if decorated.
t=t.replace('(?i)^(aur|argint|paladiu|platină|platina|gold|silver|palladium|platinum)(\\\\s.*)?$', '(?iu).*(aur|argint|paladiu|platină|platina|gold|silver|palladium|platinum).*')
h.write_text(t)
