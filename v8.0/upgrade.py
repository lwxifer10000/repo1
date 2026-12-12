from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 69; versionName '8.0-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
t=t.replace('0xFFEAC875','0xFFE8D6B5').replace('0xFF40351F','0xFF2C2419').replace('0xFF181818','0xFF101010').replace('0xFF353535','0xFF302A20')
t=t.replace('label.setTextColor(0xFFE8D6B5);','label.setTextColor(i==tab?0xFFE8D6B5:0xFFAAAAAA);')
t=t.replace('p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(dp(large?23:20))','p.setTypeface(android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL));p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(dp(large?27:23))')
t=t.replace('c.drawText("METAL PRICES",tx,ty,p)','c.drawText("Metal Prices",tx,ty,p)').replace('new int[]{0xFFB38A40,0xFFFFF0BD,0xFFE8D6B5}','new int[]{0xFFC6A575,0xFFE8D6B5,0xFFC6A575}')
t=t.replace('p.setColor(new int[]{0xFFE8D6B5,0xFFC5C7CB,0xFFA8B9C9,0xFFB9CEDC}[metal]);c.drawRoundRect','int[] tones={0xFFC6A575,0xFF92999F,0xFF777180,0xFF75889D};int[] lights={0xFFE8D6B5,0xFFDDE1E5,0xFFC5C0CC,0xFFC5D2DF};p.setShader(new android.graphics.LinearGradient(b.left,b.top,b.right,b.bottom,new int[]{lights[metal],tones[metal],lights[metal]},null,android.graphics.Shader.TileMode.CLAMP));c.drawRoundRect').replace('dp(8),dp(8),p);p.setColor(0xFF171717);','dp(8),dp(8),p);p.setShader(null);p.setColor(0xFF171717);')
t=t.replace('head58.setText(metalName54(metal)+(open?"  ▴":"  ▾"));','head58.setText(metalName54(metal)+(open?"  ▴":"  · "+compact80(metal)+"  ▾"));')
anchor=' android.graphics.drawable.Drawable badge77('
assert anchor in t
t=t.replace(anchor,''' String compact80(int m){try{double q=new org.json.JSONObject(cached44(currency)).getJSONObject("rates").getDouble(currency+codes[m])/31.1034768;if(Double.isFinite(q)&&q>0)return String.format(java.util.Locale.getDefault(),"%.2f %s/g",q,currency);}catch(Exception ignored){}return "—";}
 '''+anchor,1)
# Update compact headers on quote refresh as well.
anchor='void setMetalText(TextView view,String value){'
assert anchor in t
t=t.replace(anchor,anchor+'''if(view.getParent() instanceof LinearLayout){LinearLayout tile80=(LinearLayout)view.getParent();if(tile80.getChildCount()>0&&tile80.getChildAt(0) instanceof Button){for(int m=0;m<rows.length;m++)if(rows[m]==view&&!prefs.getBoolean("open58:"+m,true))((Button)tile80.getChildAt(0)).setText(metalName54(m)+"  · "+compact80(m)+"  ▾");}}''',1)
t=t.replace('v.setTextSize(size);v.setTextColor(color);','v.setTextSize(size);v.setTextColor(color);if(size>=28)v.setTypeface(android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL));')
s.write_text(t)

t=s.read_text()
# Refine all native cards, buttons, form controls and calculator surfaces.
for a,b in [('0xFF252832','0xFF141414'),('0xFFF7D077','0xFFE8D6B5'),('0xFF655334','0xFF55452F'),('0xFF24211B','0xFF17140F'),('0xFF121315','0xFF101010'),('0xFF171717','0xFF141414'),('0xFF8B7441','0xFF55452F'),('0xFF101214','0xFF100E0B')]:
 t=t.replace(a,b)
t=t.replace('bg.setStroke(dp(1),0xFFE8D6B5)','bg.setStroke(dp(1),0xFF55452F)')
t=t.replace('c.setPadding(dp(12),dp(12),dp(12),dp(12))','c.setPadding(dp(16),dp(16),dp(16),dp(16))')
t=t.replace('bg.setCornerRadius(dp(22))','bg.setCornerRadius(dp(24))')
t=t.replace('view.setTextSize(16);view.setMinHeight(dp(190))','view.setTextSize(17);view.setMinHeight(dp(130))')
t=t.replace('view.setPadding(dp(12),dp(18),dp(12),dp(18))','view.setPadding(dp(16),dp(12),dp(16),dp(12))')
t=t.replace('new android.text.style.RelativeSizeSpan(1.16f)','new android.text.style.RelativeSizeSpan(1.35f)')
t=t.replace('label33(c,money50(i==0?q:target,unit50(x))+"/g",18','label33(c,money50(i==0?q:target,unit50(x))+"/g",28')
t=t.replace('moneyPortfolio42(known?total:Double.NaN),28','moneyPortfolio42(known?total:Double.NaN),36')
# Centered emblem and title, same brand view on biometric shield.
t=t.replace('float size=dp(large?130:48);float x=large?w/2:w/2-dp(94),y=large?h*.28f:h/2','float size=dp(large?110:42);float x=w/2,y=large?h*.28f:dp(25)')
t=t.replace('float tx=large?w/2:w/2+dp(28),ty=large?y+size/2+dp(30):y+dp(7)','float tx=w/2,ty=large?y+size/2+dp(34):dp(76)')
t=t.replace('parent.addView(logo,new LinearLayout.LayoutParams(-1,dp(72)))','parent.addView(logo,new LinearLayout.LayoutParams(-1,dp(88)))')
t=t.replace('parent.addView(logo,0,new LinearLayout.LayoutParams(-1,dp(72)))','parent.addView(logo,0,new LinearLayout.LayoutParams(-1,dp(88)))')
t=t.replace('if(large&&isShown())postInvalidateDelayed(40);','if(large){p.setColor(0xFFAAAAAA);p.setTextSize(dp(14));p.setTypeface(android.graphics.Typeface.DEFAULT);c.drawText(tr36("Protecție biometrică","Biometric protection"),w/2,ty+dp(34),p);}')
s.write_text(t)
