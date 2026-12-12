from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 74; versionName '8.5-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
t=t.replace('miniPeriod=prefs.getInt("miniPeriod",7);','miniPeriod=7;')
t=t.replace('parent.addView(periods30,at++,new LinearLayout.LayoutParams(-1,-2));','parent.addView(periods30,at++,new LinearLayout.LayoutParams(-1,-2));periods30.setVisibility(android.view.View.GONE);')
t=t.replace('button33(d,tr36("Istoric","History"),()->showMetalHistory(m));','Button history85=button33(d,tr36("Istoric","History"),()->showMetalHistory(m));history85.setCompoundDrawables(icon85(false),null,null,null);history85.setCompoundDrawablePadding(dp(8));')
t=t.replace('label33(d,tr36("Calculator","Calculator"),17,0xFFE8D6B5);','TextView title85=label33(d,tr36("Calculator","Calculator"),17,0xFFE8D6B5);title85.setCompoundDrawables(icon85(true),null,null,null);title85.setCompoundDrawablePadding(dp(8));')
t=t.replace('line83.addView(weight83,new LinearLayout.LayoutParams(0,-2,1));','LinearLayout weightBox85=field85(line83,tr36("Greutate · grame","Weight · grams"));weight83.setBackground(frame84(0xFF171717,0xFF39332A,12));weight83.setPadding(dp(12),0,dp(12),0);weightBox85.addView(weight83,new LinearLayout.LayoutParams(-1,dp(48)));')
t=t.replace('line83.addView(purity83,new LinearLayout.LayoutParams(dp(110),-2));','LinearLayout purityBox85=field85(line83,tr36("Puritate","Purity"));purity83.setBackground(frame84(0xFF171717,0xFF39332A,12));purity83.setPadding(dp(10),0,dp(10),0);purityBox85.addView(purity83,new LinearLayout.LayoutParams(-1,dp(48)));')
a=t.rfind('}')
t=t[:a]+'''
 LinearLayout field85(LinearLayout row,String name){LinearLayout field=new LinearLayout(this);field.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(10));row.addView(field,lp);label33(field,name,12,0xFFAAAAAA);return field;}
 android.graphics.drawable.Drawable icon85(final boolean calculator){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFFE8D6B5);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);if(calculator){c.drawRoundRect(5,2,19,22,2,2,p);c.drawLine(8,7,16,7,p);for(int y:new int[]{11,15,19})for(int x:new int[]{9,15})c.drawPoint(x,y,p);}else{c.drawArc(3,3,21,21,205,315,false,p);c.drawLine(3,4,3,10,p);c.drawLine(3,10,9,10,p);c.drawLine(12,7,12,12,p);c.drawLine(12,12,16,14,p);}c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(20),dp(20));return d;}
'''+t[a:]
s.write_text(t)
