from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 68; versionName '7.7-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
t=t.replace('new int[]{0xFF1B1D24,0xFF101217}','new int[]{0xFF181818,0xFF181818}').replace('tileFrame.setStroke(dp(1),card.getCurrentTextColor())','tileFrame.setStroke(dp(1),0xFF353535)').replace('metalFrame.setStroke(dp(1),view.getCurrentTextColor())','metalFrame.setStroke(dp(1),0xFF353535)').replace('bg.setStroke(dp(1),tab33==3?0xFF252629:color)','bg.setStroke(dp(1),0xFF353535)').replace('bg.setColor(0xFF121315)','bg.setColor(0xFF181818)')
anchor='head58.setAllCaps(false);'
assert anchor in t
t=t.replace(anchor,anchor+'''head58.setTextSize(15);head58.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);head58.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.LEFT);head58.setCompoundDrawablePadding(dp(7));head58.setCompoundDrawables(badge77(metal),null,null,null);''',1)
t=t.replace('head58.setPadding(0,0,0,0)','head58.setPadding(dp(7),0,dp(4),0)')
t=t.replace('head58.setTextColor(card.getCurrentTextColor())','head58.setTextColor(Color.WHITE)')
a=t.index(' void setMetalText(') if ' void setMetalText(' in t else t.index('void setMetalText(')
t=t[:a]+'''
 android.graphics.drawable.Drawable badge77(final int metal){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){final android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();p.setColor(new int[]{0xFFEAC875,0xFFC5C7CB,0xFFA8B9C9,0xFFB9CEDC}[metal]);c.drawRoundRect(b.left,b.top,b.right,b.bottom,dp(8),dp(8),p);p.setColor(0xFF171717);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);p.setTextSize(dp(14));p.setTextAlign(android.graphics.Paint.Align.CENTER);c.drawText(new String[]{"Au","Ag","Pd","Pt"}[metal],b.exactCenterX(),b.exactCenterY()-(p.ascent()+p.descent())/2,p);}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(34),dp(34));return d;}
 '''+t[a:]
anchor='span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),0,end,33);'
assert anchor in t
t=t.replace(anchor,anchor+'''if(end<value.length()){int stop=value.indexOf("\\n",end+1);if(stop<0)stop=value.length();if(stop>end+1){span.setSpan(new android.text.style.RelativeSizeSpan(1.16f),end+1,stop,33);span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),end+1,stop,33);}}''',1)
t=t.replace('new android.text.style.ForegroundColorSpan(0xFFB94A4A)','new android.text.style.ForegroundColorSpan(0xFFF3F3F3)')
t=t.replace('p.setColor(0xFFEAC875);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap','p.setColor(tab33==k?0xFFEAC875:0xFFB8B8B8);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap',1) if 'p.setColor(0xFFEAC875);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap' in t[t.index('void install33('):] else t
# Refresh icon drawing after navigation without changing tab logic.
t=t.replace('item.setOnClickListener(v->show33(k));','item.setOnClickListener(v->{show33(k);for(int j=0;j<nav33.getChildCount();j++){android.view.View child=nav33.getChildAt(j);if(child instanceof LinearLayout){LinearLayout item77=(LinearLayout)child;item77.getChildAt(0).invalidate();}}});')
s.write_text(t)
