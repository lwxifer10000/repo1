from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 54; versionName '6.3-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index(' void collapseCalc62(');b=t.index('\n }',a)+3
t=t[:a]+''' void collapseCalc62(LinearLayout card,TextView heading,String key){
 card.setTag("calc62:"+key);
 card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setMinimumHeight(0);
 android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setColor(0xFF101214);frame.setCornerRadius(dp(20));frame.setStroke(dp(1),0xFF8B7441);card.setBackground(frame);
 LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.setMargins(dp(10),dp(5),dp(10),dp(5));card.setLayoutParams(outer);
 LinearLayout body=new LinearLayout(this);body.setOrientation(1);
 for(int i=0;i<card.getChildCount();){android.view.View child=card.getChildAt(i);if(child==heading){i++;continue;}android.view.ViewGroup.LayoutParams lp=child.getLayoutParams();card.removeViewAt(i);body.addView(child,lp);}
 card.removeView(heading);
 LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);card.addView(header,new LinearLayout.LayoutParams(-1,dp(56)));
 boolean metal="metals".equals(key);
 android.view.View icon=new android.view.View(this){android.graphics.Paint paint=new android.graphics.Paint(3);
 void poly(android.graphics.Canvas c,float[] points){android.graphics.Path path=new android.graphics.Path();path.moveTo(points[0],points[1]);for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);path.close();c.drawPath(path,paint);}
 protected void onDraw(android.graphics.Canvas c){c.save();c.scale(getWidth()/32f,getHeight()/32f);paint.setColor(0xFFEAC875);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(1.6f);paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
 if(metal){poly(c,new float[]{10,4,22,4,26,13,6,13});poly(c,new float[]{5,17,13,17,17,26,1,26});poly(c,new float[]{20,17,28,17,31,26,16,26});}
 else{poly(c,new float[]{2,11,8,4,24,4,30,11,16,28});c.drawLine(2,11,30,11,paint);c.drawLine(8,4,16,28,paint);c.drawLine(24,4,16,28,paint);}c.restore();}
 };
 header.addView(icon,new LinearLayout.LayoutParams(dp(26),dp(26)));
 heading.setText(metal?tr36("Calculator metale prețioase","Precious metals calculator"):tr36("Calculator pietre prețioase","Gemstone calculator"));heading.setTextSize(17);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);heading.setTextColor(0xFFEAC875);heading.setGravity(android.view.Gravity.CENTER_VERTICAL);heading.setPadding(dp(8),0,dp(4),0);heading.setMaxLines(2);header.addView(heading,new LinearLayout.LayoutParams(0,-1,1));
 TextView arrow=new TextView(this);arrow.setTextSize(20);arrow.setTextColor(0xFFEAC875);arrow.setGravity(android.view.Gravity.CENTER);header.addView(arrow,new LinearLayout.LayoutParams(dp(28),-1));
 card.addView(body,new LinearLayout.LayoutParams(-1,-2));
 Runnable update=()->{boolean open=prefs.getBoolean("calc62:"+key,true);arrow.setText(open?"▴":"▾");body.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);header.setContentDescription(heading.getText()+" · "+(open?tr36("Minimizează","Collapse"):tr36("Extinde","Expand")));};
 header.setOnClickListener(v->{prefs.edit().putBoolean("calc62:"+key,!prefs.getBoolean("calc62:"+key,true)).apply();update.run();});update.run();
 }'''+t[b:]
s.write_text(t)
