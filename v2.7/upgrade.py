from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 17; versionName '2.6'","versionCode 18; versionName '2.7'"))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index(" flash.postDelayed(new Runnable()")
b=t.index("}},1000);",a)+len("}},1000);")
t=t[:a]+''' flash.setText("M E T A L   P R I C E S");flash.setTextSize(17);flash.setGravity(android.view.Gravity.CENTER);flash.setSingleLine(true);
 if(flash.getParent() instanceof LinearLayout){
 LinearLayout parent=(LinearLayout)flash.getParent();int pos=parent.indexOfChild(flash);parent.removeView(flash);
 LinearLayout header=new LinearLayout(this);header.setOrientation(0);header.setGravity(android.view.Gravity.CENTER);header.setPadding(dp(4),dp(10),dp(4),dp(10));
 parent.addView(header,pos,new LinearLayout.LayoutParams(-1,-2));
 android.widget.ImageView left=bolt(false),right=bolt(true);
 header.addView(left,new LinearLayout.LayoutParams(dp(28),dp(34)));
 header.addView(flash,new LinearLayout.LayoutParams(-2,-2));
 header.addView(right,new LinearLayout.LayoutParams(dp(28),dp(34)));
 flash.postDelayed(new Runnable(){int index=0;public void run(){if(isFinishing()||isDestroyed())return;flash.setTextColor(rows[index%4].getCurrentTextColor());index++;flash.postDelayed(this,1000);}},1000);
 }'''+t[b:]
needle="    void setMetalText(TextView view,String value){"
assert needle in t
t=t.replace(needle,'''    android.widget.ImageView bolt(boolean mirror){
 android.widget.ImageView v=new android.widget.ImageView(this);
 v.setImageDrawable(new android.graphics.drawable.Drawable(){
 public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/32f);android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(0xFFFFD477);android.graphics.Path path=new android.graphics.Path();path.moveTo(15,1);path.lineTo(3,18);path.lineTo(11,18);path.lineTo(8,31);path.lineTo(22,12);path.lineTo(13,12);path.close();c.drawPath(path,p);c.restore();}
 public void setAlpha(int a){} public void setColorFilter(android.graphics.ColorFilter f){} public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 });
 v.setScaleX(mirror?-1f:1f);v.setContentDescription("Fulger");
 android.animation.ObjectAnimator pulse=android.animation.ObjectAnimator.ofFloat(v,"alpha",0.48f,1f);pulse.setDuration(850);pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);pulse.start();
 v.addOnAttachStateChangeListener(new android.view.View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(android.view.View w){if(!pulse.isStarted())pulse.start();}public void onViewDetachedFromWindow(android.view.View w){pulse.cancel();}});
 return v;
 }
'''+needle)
t=t.replace('view.setPadding(dp(10),dp(12),dp(10),dp(12));view.setTextSize(15);','view.setPadding(dp(12),dp(18),dp(12),dp(18));view.setTextSize(16);view.setMinHeight(dp(164));')
t=t.replace('card.setTextSize(15);','card.setTextSize(16);card.setMinHeight(dp(164));')
s.write_text(t)
