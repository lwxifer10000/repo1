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
