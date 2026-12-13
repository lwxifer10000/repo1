from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 106","versionCode 107").replace("11.7-beta","11.8-beta"))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace('b.setCompoundDrawablePadding(dp(8));}b.setMinimumHeight', '''b.setCompoundDrawablePadding(dp(8));b.setText(n.replace("▲","").replace("▼","").replace("▴","").replace("▾","").trim());b.setText(metalName54(metal));b.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);b.setBackgroundColor(android.graphics.Color.TRANSPARENT);android.graphics.drawable.Drawable arrow=chevron118(n.contains("▲")||n.contains("▴"));b.setCompoundDrawables(d,null,arrow,null);b.setPadding(dp(5),0,dp(5),0);}b.setMinimumHeight''')
t=t.replace('v.setTextSize(13);v.setPadding(dp(9),dp(9),dp(9),dp(9));','''v.setTextSize(14);String raw=v.getText().toString();int colon=raw.indexOf(':');if(colon>=0){android.text.SpannableString value=new android.text.SpannableString(raw.substring(0,colon)+"\\n"+raw.substring(colon+1).trim());value.setSpan(new android.text.style.RelativeSizeSpan(.78f),0,colon,0);value.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),colon+1,value.length(),0);v.setText(value);}v.setPadding(dp(9),dp(9),dp(9),dp(9));''')
t=t.replace('for(String unit:new String[]{"RON","EUR","USD"})label33(parent,money42(total,unit),16,0xFFEAC875);','''StringBuilder equivalents=new StringBuilder();for(String unit:new String[]{"RON","EUR","USD"})if(!unit.equals(portfolio42)){if(equivalents.length()>0)equivalents.append(" · ");equivalents.append(money42(total,unit));}TextView equivalent=label33(parent,equivalents.toString(),12,0xFFAAAAAA);equivalent.setGravity(android.view.Gravity.CENTER);''')
t=t.replace('button33(row,unit,()->{portfolio42=unit;', 'button33(row,("RON".equals(unit)?"🇷🇴 ":"EUR".equals(unit)?"🇪🇺 ":"🇺🇸 ")+unit,()->{portfolio42=unit;')
t=t.replace('summary.addView(donut,new LinearLayout.LayoutParams(-1,dp(150)))','summary.addView(donut,new LinearLayout.LayoutParams(-1,dp(112)))')
t=t.replace('paint.setStrokeWidth(dp(18));float radius','paint.setStrokeWidth(dp(10));float radius')
t=t.replace('start+=angle;}}};summary.addView(donut','''start+=angle;}int largest=0;for(int k=1;k<4;k++)if(parts[k]>parts[largest])largest=k;paint.setStyle(android.graphics.Paint.Style.FILL);paint.setColor(0xFFE8D6B5);paint.setTextAlign(android.graphics.Paint.Align.CENTER);paint.setTextSize(dp(19));canvas.drawText(String.format(java.util.Locale.getDefault(),"%.0f%%",100*parts[largest]/sum),cx,cy,paint);paint.setTextSize(dp(11));canvas.drawText(metalName54(largest),cx,cy+dp(16),paint);}}};summary.addView(donut''')
a=t.rfind('}')
t=t[:a]+'''
 android.graphics.drawable.Drawable chevron118(final boolean up){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();float x=b.exactCenterX(),y=b.exactCenterY();p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(0xFF24211B);c.drawCircle(x,y,b.width()/2f,p);p.setColor(0xFFD8BD86);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);float k=dp(5);c.drawLine(x-k,y+(up?k/2:-k/2),x,y+(up?-k/2:k/2),p);c.drawLine(x,y+(up?-k/2:k/2),x+k,y+(up?k/2:-k/2),p);}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(30),dp(30));return d;}
'''+t[a:]
s.write_text(t)
