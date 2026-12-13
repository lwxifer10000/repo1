from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 93; versionName '10.4-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index('LinearLayout weightRow102=')
b=t.index('boolean[] lock102=',a)
t=t[:a]+'''LinearLayout weightRow102=new LinearLayout(this);weightRow102.setBaselineAligned(false);weightRow102.setGravity(android.view.Gravity.TOP);android.view.ViewGroup oldWeight104=(android.view.ViewGroup)weight83.getParent();oldWeight104.removeView(weight83);android.view.ViewGroup oldRow104=(android.view.ViewGroup)oldWeight104.getParent();oldRow104.removeView(oldWeight104);EditText oz102=new EditText(this);oz102.setInputType(8194);weightField104(weightRow102,tr36("Grame (g)","Grams (g)"),weight83);weightField104(weightRow102,tr36("Uncii troy (oz)","Troy ounces (oz)"),oz102);calc93.addView(section104(tr36("Calculator","Calculator"),"",icon85(true)),1,new LinearLayout.LayoutParams(-1,-2));calc93.addView(weightRow102,2,new LinearLayout.LayoutParams(-1,-2));TextView conversion102=new TextView(this);conversion102.setText("1 oz = 31,1034768 g");conversion102.setTextColor(0xFFAAAAAA);conversion102.setTextSize(11);conversion102.setGravity(android.view.Gravity.CENTER);calc93.addView(conversion102,3,new LinearLayout.LayoutParams(-1,-2));'''+t[b:]
a=t.index(' void showDaily101(');b=t.index(' void bindWeight102(',a)
part=t[a:b]
part=part.replace('scroll.setFillViewport(true)','scroll.setFillViewport(false)').replace('setLayout(-1,-1)','setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(20),dp(520)),-2)')
t=t[:a]+part+t[b:]
t=re.sub(r'TextView foot=new TextView\(this\);foot.setText\(tr36\("Sursă: Yahoo Finance.*?panel.addView\(foot,new LinearLayout.LayoutParams\(-1,-2\)\);','',t)
a=t.index('void about54()');b=t.index('String[] links={',a);c=t.index('};',b)+2
t=t[:b]+'''String[] links={"https://metalpriceapi.com","https://gold-api.com","https://metals.dev","https://www.goldapi.io","https://goldprice.dev","https://ounceprice.com","https://finance.yahoo.com","https://frankfurter.dev","https://github.com/lwxifer10000/repo1"};'''+t[c:]
# Keep other active integrations documented separately rather than silently deleting their attribution.
t=t.replace('"https://frankfurter.dev","https://github.com/lwxifer10000/repo1"}','"https://frankfurter.dev","https://caratatlas.com/api","https://www.gemfieldsgroup.com/","https://build.nvidia.com/","https://github.com/lwxifer10000/repo1"}')
a=t.rfind('}')
t=t[:a]+'''
 void weightField104(LinearLayout row,String name,EditText input){LinearLayout field=new LinearLayout(this);field.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(8));row.addView(field,lp);TextView label=new TextView(this);label.setText(name);label.setTextSize(12);label.setTextColor(0xFFAAAAAA);label.setGravity(android.view.Gravity.CENTER);label.setPadding(0,dp(6),0,dp(8));field.addView(label,new LinearLayout.LayoutParams(-1,-2));input.setSingleLine(true);input.setTextSize(15);input.setGravity(android.view.Gravity.CENTER_VERTICAL);input.setPadding(dp(8),0,dp(8),0);input.setBackground(frame84(0xFF171717,0xFF39332A,12));field.addView(input,new LinearLayout.LayoutParams(-1,dp(48)));}
 LinearLayout section104(String name,String subtitle,android.graphics.drawable.Drawable drawable){LinearLayout section=new LinearLayout(this);section.setOrientation(1);section.setGravity(android.view.Gravity.CENTER);section.setPadding(0,dp(8),0,dp(12));android.widget.ImageView image=new android.widget.ImageView(this);image.setImageDrawable(drawable);section.addView(image,new LinearLayout.LayoutParams(dp(28),dp(28)));TextView title=new TextView(this);title.setText(name);title.setTextSize(22);title.setTextColor(0xFFE8D6B5);title.setGravity(android.view.Gravity.CENTER);section.addView(title,new LinearLayout.LayoutParams(-1,-2));if(!subtitle.isEmpty()){TextView sub=new TextView(this);sub.setText(subtitle);sub.setTextSize(12);sub.setTextColor(0xFFAAAAAA);sub.setGravity(android.view.Gravity.CENTER);section.addView(sub,new LinearLayout.LayoutParams(-1,-2));}return section;}
'''+t[a:]
s.write_text(t)
s=p/"src/main/java/ro/spotpatru/History.java"
t=s.read_text()
a='LinearLayout periods=new LinearLayout(a);'
assert a in t
t=t.replace(a,'p.addView(a.section104(a.tr36("Istoric","History"),a.tr36("Evoluția cotațiilor","Price evolution"),a.icon85(false)),new LinearLayout.LayoutParams(-1,-2));'+a)
s.write_text(t)
