from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 100; versionName '11.1-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
assert 'choice==source?1.4f:1f' in t
t=t.replace('choice==source?1.4f:1f','1f')
anchor='choice.setCompoundDrawables(icon84(choice==source),null,null,null);'
assert anchor in t
t=t.replace(anchor,'''choice.setCompoundDrawables(null,null,null,null);choice.setGravity(android.view.Gravity.CENTER);choice.setSingleLine(true);choice.setMinWidth(0);choice.setMinimumWidth(0);choice.setPadding(0,0,0,0);choice.setTextColor(android.graphics.Color.TRANSPARENT);final boolean db111=choice==source;choice.setBackground(new android.graphics.drawable.Drawable(){final android.graphics.Paint paint=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){String name=choice.getText().toString().replace("▾","").replace("⌄","").trim();paint.setTypeface(choice.getTypeface());paint.setTextSize(choice.getTextSize());paint.setColor(0xFFFFFFFF);float gap=dp(7),size=dp(20),width=paint.measureText(name),x=getBounds().exactCenterX()-(size+gap+width)/2f,y=getBounds().exactCenterY();android.graphics.drawable.Drawable icon=icon84(db111);icon.setBounds(Math.round(x),Math.round(y-size/2),Math.round(x+size),Math.round(y+size/2));icon.draw(c);c.drawText(name,x+size+gap,y-(paint.ascent()+paint.descent())/2,paint);}public void setAlpha(int a){paint.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){paint.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}});choice.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){choice.invalidate();}public void afterTextChanged(android.text.Editable e){}});''')
# Remove source arrow from the underlying button text as well.
t=re.sub(r'(providers\[[^\]]+\])\s*\+\s*" ▾"',r'\1',t)
t=t.replace('icon.setTextSize(14);icon.setTextColor(0xFFE8D6B5);row.addView(icon','icon.setTextSize(14);icon.setGravity(android.view.Gravity.CENTER);icon.setTextColor(0xFFE8D6B5);row.addView(icon')
t=t.replace('dot.setTextSize(12);row.addView(dot','dot.setTextSize(12);dot.setGravity(android.view.Gravity.CENTER);row.addView(dot')
anchor='if(sources)dots110.clear();'
assert anchor in t
t=t.replace(anchor,'''if(panel.getChildCount()>0&&panel.getChildAt(0) instanceof TextView){TextView title=(TextView)panel.getChildAt(0);title.setGravity(android.view.Gravity.CENTER);title.setCompoundDrawables(null,icon84(sources),null,null);title.setCompoundDrawablePadding(dp(6));title.setPadding(0,dp(6),0,dp(8));}if(sources)dots110.clear();''')
s.write_text(t)
