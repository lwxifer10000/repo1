from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 76; versionName '8.7-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
a=t.index("long cutoff=",t.index("int start86("))
b=t.index("return a.length-i",a)
t=t[:a]+"int i=Math.max(0,a.length-7);"+t[b:]
t=t.replace("· 7Z","· 7S").replace("Evoluție · ultimele 7 zile","Evoluție · ultimele 7 sesiuni").replace("Trend · last 7 days","Trend · last 7 sessions")
t=t.replace("long end=java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay(),begin=end-6;","")
t=t.replace("(float)Math.max(0,Math.min(6,dates[j]-begin))/6","(float)(j-i)/(a.length-i-1)")
t=t.replace("for(int k=0;k<7;k++){String day=java.time.LocalDate.ofEpochDay(begin+k)","for(int k=0;k<a.length-i;k++){String day=java.time.LocalDate.ofEpochDay(dates[i+k])")
t=t.replace("float x=l+(r-l)*k/6;","float x=l+(r-l)*k/(a.length-i-1);")
t=t.replace("dp(210)))","dp(244)))")
a=t.index('p.setTextSize(dp(11));c.drawText(String.format(java.util.Locale.getDefault(),"Min %.2f"',t.index("void chart86("))
b=t.index("}",a)
t=t[:a]+'''float mid=width/2f;for(int k=0;k<2;k++){float x=k==0?l:mid+dp(3),right=k==0?mid-dp(3):width-dp(4);p.setColor(0xFF171717);c.drawRoundRect(x,dp(162),right,dp(218),dp(10),dp(10),p);p.setColor(0xFF39332A);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(1));c.drawRoundRect(x,dp(162),right,dp(218),dp(10),dp(10),p);p.setStyle(android.graphics.Paint.Style.FILL);p.setTextSize(dp(10));p.setColor(k==0?0xFFFF9299:0xFF65C991);c.drawText(k==0?tr36("Minim · sesiuni","Low · sessions"):tr36("Maxim · sesiuni","High · sessions"),x+dp(9),dp(177),p);p.setTextSize(dp(18));p.setColor(0xFFE8D6B5);c.drawText(String.format(java.util.Locale.getDefault(),"%.2f",(k==0?lo:hi)/31.1034768),x+dp(9),dp(198),p);p.setTextSize(dp(10));p.setColor(0xFFAAAAAA);c.drawText(currency+"/g",x+dp(9),dp(211),p);}p.setColor(change);p.setTextSize(dp(11));c.drawText(String.format(java.util.Locale.getDefault(),"%+.2f %s/g · %d %s",delta,currency,a.length-i,tr36("sesiuni","sessions")),l,dp(236),p);'''+t[b:]
t=t.replace('+"  ⌄"','') if False else t.replace('pick86.setText(options[ k]+"  ⌄")','pick86.setText(options[k])')
t=t.replace('pick86.setText(options[k]+"  ⌄")','pick86.setText(options[k])').replace('pick86.setText(options83[0]+"  ⌄")','pick86.setText(options83[0])')
t=t.replace('new LinearLayout.LayoutParams(0,dp(56),choice==source','new LinearLayout.LayoutParams(0,dp(44),choice==source').replace('choice.setTextSize(15)','choice.setTextSize(13)')
t=t.replace('pick86,new LinearLayout.LayoutParams(-1,dp(48))','pick86,new LinearLayout.LayoutParams(-1,dp(40))').replace('weight83,new LinearLayout.LayoutParams(-1,dp(48))','weight83,new LinearLayout.LayoutParams(-1,dp(40))')
t=t.replace('pick86.setAllCaps(false);','pick86.setAllCaps(false);pick86.setTextSize(13);pick86.setPadding(dp(4),0,dp(4),0);pick86.setMinHeight(0);pick86.setMinimumHeight(0);')
t=t.replace('history85.setCompoundDrawablePadding(dp(8));','''history85.setCompoundDrawablePadding(dp(6));history85.setTextSize(13);history85.setAllCaps(false);history85.setMinHeight(0);history85.setMinimumHeight(0);history85.setMinWidth(0);history85.setMinimumWidth(0);history85.setPadding(dp(12),0,dp(12),0);history85.setBackground(frame84(0xFF211C14,0xFF65543A,12));LinearLayout.LayoutParams h87=new LinearLayout.LayoutParams(-2,dp(36));h87.gravity=android.view.Gravity.END;history85.setLayoutParams(h87);history85.setText(tr36("Istoric  ›","History  ›"));''')
s.write_text(t)
