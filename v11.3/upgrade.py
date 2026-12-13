from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 102; versionName '11.3-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace("java.time.LocalDate.now(java.time.ZoneOffset.UTC)","java.time.LocalDate.now()")
# Keep quote refresh independent of history; history is refreshed by lifecycle and midnight.
t=t.replace("now-trendTimes.getOrDefault(id,0L)>300000L","!java.time.Instant.ofEpochMilli(trendTimes.getOrDefault(id,0L)).atZone(java.time.ZoneId.systemDefault()).toLocalDate().equals(java.time.LocalDate.now())")
# Hook existing resume if present, otherwise add override.
hook="refreshHistory113();"
m=re.search(r'void\s+onResume\s*\(\s*\)\s*\{',t)
if m:
    t=t[:m.end()]+hook+t[m.end():]
else:
    t=t[:t.rfind('}')]+ " @Override protected void onResume(){super.onResume();refreshHistory113();}\n"+t[t.rfind('}'):]
# Style portfolio after its existing view hierarchy is built.
m=re.search(r'void\s+show33\s*\(int\s+tab\)\s*\{',t)
assert m
t=t[:m.end()]+"if(tab==1)new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{if(tab33==1&&extra33!=null)stylePortfolio113(extra33);});"+t[m.end():]
a=t.rfind('}')
t=t[:a]+'''
 final android.os.Handler midnight113=new android.os.Handler(android.os.Looper.getMainLooper());
 final Runnable midnightTask113=()->refreshHistory113();
 void refreshHistory113(){
 midnight113.removeCallbacks(midnightTask113);
 if(prefs!=null&&rows!=null&&rows[0]!=null){trendTimes.clear();for(int i=0;i<codes.length;i++)weekly(i);}
 java.time.ZonedDateTime now=java.time.ZonedDateTime.now();
 long delay=java.time.Duration.between(now,now.toLocalDate().plusDays(1).atStartOfDay(now.getZone())).toMillis();
 midnight113.postDelayed(midnightTask113,Math.max(1000,delay));
 }
 void stylePortfolio113(android.view.View v){
 if(v instanceof Button){Button b=(Button)v;String label=b.getText().toString();String low=label.toLowerCase(java.util.Locale.ROOT);
 boolean add=low.contains("adaug")||low.contains("add");
 b.setAllCaps(false);b.setTextSize(13);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setPadding(dp(10),dp(6),dp(10),dp(6));b.setGravity(android.view.Gravity.CENTER);
 b.setTextColor(add?0xFF17130C:0xFFE8D6B5);b.setBackground(frame84(add?0xFFC6A575:0xFF191919,0xFF65543A,12));
 if(low.contains("ascunde")||low.contains("hide")||low.contains("afișează")||low.contains("show")){b.setCompoundDrawables(eye113(low.contains("ascunde")||low.contains("hide")),null,null,null);b.setCompoundDrawablePadding(dp(6));}
 }else if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)stylePortfolio113(g.getChildAt(i));}
 }
 android.graphics.drawable.Drawable eye113(boolean hide){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){final android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFFC6A575);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.7f);android.graphics.Path path=new android.graphics.Path();path.moveTo(2,12);path.quadTo(12,-2,22,12);path.quadTo(12,26,2,12);c.drawPath(path,p);c.drawCircle(12,12,3,p);if(hide)c.drawLine(3,3,21,21,p);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(22),dp(22));return d;}
'''+t[a:]
s.write_text(t)
