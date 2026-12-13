from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 83; versionName '9.4-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace('calcHead93.addView(calcArrow93,new LinearLayout.LayoutParams(dp(30),dp(30)));','')
t=t.replace('calc93.setOrientation(1);','calc93.setOrientation(1);LinearLayout calcBar94=new LinearLayout(this);calcBar94.setGravity(android.view.Gravity.END);calc93.addView(calcBar94);calcBar94.addView(calcArrow93,new LinearLayout.LayoutParams(dp(32),dp(32)));')
t=t.replace('calcToggle93,new LinearLayout.LayoutParams(-2,dp(38))','calcToggle93,new LinearLayout.LayoutParams(-2,dp(44))').replace('dailyParams92=new LinearLayout.LayoutParams(0,dp(36),1)','dailyParams92=new LinearLayout.LayoutParams(0,dp(44),1)').replace('actions92.addView(history85,new LinearLayout.LayoutParams(0,dp(36),1))','actions92.addView(history85,new LinearLayout.LayoutParams(0,dp(44),1))').replace('dailyParams92.setMargins(0,0,dp(6),0)','dailyParams92.setMargins(0,0,dp(8),0)').replace('header93.addView(close,new LinearLayout.LayoutParams(-2,dp(36)))','header93.addView(close,new LinearLayout.LayoutParams(-2,dp(44)))')
s.write_text(t)
s=p/"src/main/java/ro/spotpatru/History.java"
t=s.read_text().replace('a.dp(36)','a.dp(44)').replace('a.dp(52)','a.dp(56)').replace('host.tr36("Futures lunare","Monthly futures")','host.tr36("Cotații istorice","Historical quotes")')
t=t.replace('history93.setText(host.tr36("Cotații istorice","Historical quotes")+(open?"  ⌃":"  ⌄"));','history93.setText(host.tr36("Cotații istorice","Historical quotes"));android.graphics.drawable.Drawable arrow94=host.chevron91(Math.max(0,selected));arrow94.setBounds(0,0,host.dp(24),host.dp(24));history93.setCompoundDrawables(null,null,arrow94,null);')
t=t.replace('p.addView(quotes91,new LinearLayout.LayoutParams(-1,-2));','p.addView(quotes91,p.indexOfChild(periods),new LinearLayout.LayoutParams(-1,-2));')
s.write_text(t)
