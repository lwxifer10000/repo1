from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 33; versionName '4.2'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index("void header35(")
b=t.index("{",a)
depth=1
i=b+1
while depth:
 if t[i]=="{": depth+=1
 if t[i]=="}": depth-=1
 i+=1
t=t[:a]+'''void header35(LinearLayout parent){parent.addView(brand42(false),new LinearLayout.LayoutParams(-1,dp(72)));}
 android.view.View brand42(boolean large){return new android.view.View(this){
 android.graphics.Paint p=new android.graphics.Paint(3);
 void polygon(android.graphics.Canvas c,float[] xy,int color,boolean stroke){android.graphics.Path path=new android.graphics.Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);path.close();p.setColor(color);p.setStyle(stroke?android.graphics.Paint.Style.STROKE:android.graphics.Paint.Style.FILL);p.setStrokeWidth(2);c.drawPath(path,p);}
 protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();float phase=(float)(.5+.5*Math.sin(android.os.SystemClock.uptimeMillis()*Math.PI/1500));float size=dp(large?130:48);float x=large?w/2:w/2-dp(94),y=large?h/2:h/2;c.save();c.translate(x-size/2,y-size/2);c.scale(size/100,size/100);polygon(c,new float[]{50,4,91,27,91,73,50,96,9,73,9,27},0xFF14120D,false);polygon(c,new float[]{50,4,91,27,91,73,50,96,9,73,9,27},0xFFEAC875,true);p.setAlpha(100+(int)(155*phase));polygon(c,new float[]{22,68,31,34,50,53,69,34,78,68,65,68,61,51,50,64,39,51,35,68},0xFFEAC875,false);c.restore();p.setStyle(android.graphics.Paint.Style.FILL);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(dp(large?23:20));float tx=large?w/2:w/2+dp(28),ty=large?y+size/2+dp(30):y+dp(7);p.setShader(new android.graphics.LinearGradient(tx-dp(100),0,tx+dp(100),0,new int[]{0xFFB38A40,0xFFFFF0BD,0xFFEAC875},new float[]{0,.25f+.5f*phase,1},android.graphics.Shader.TileMode.CLAMP));c.drawText("METAL PRICES",tx,ty,p);p.setShader(null);if(large){p.setColor(0xFF888888);p.setTextSize(dp(12));c.drawText(tr36("ACCES PROTEJAT","PROTECTED ACCESS"),tx,ty+dp(24),p);}if(isShown())postInvalidateDelayed(40);}
 }; }
 String portfolio42="RON";
 double fx42(String unit){if("RON".equals(unit))return 1;for(int m=0;m<4;m++){try{double r=new org.json.JSONObject(prefs.getString("p"+provider+"RON","{}")).getJSONObject("rates").getDouble("RON"+codes[m]);double q=new org.json.JSONObject(prefs.getString("p"+provider+unit,"{}")).getJSONObject("rates").getDouble(unit+codes[m]);if(r>0&&q>0&&Double.isFinite(q/r))return q/r;}catch(Exception ignored){}}return Double.NaN;}
 String money42(double v,String unit){double n=v*fx42(unit);return Double.isFinite(n)?String.format(java.util.Locale.getDefault(),"%,.2f %s",n,unit):tr36("Indisponibil","Unavailable")+" "+unit;}
 void currencies42(LinearLayout parent,double total){LinearLayout row=new LinearLayout(this);parent.addView(row);for(String unit:new String[]{"RON","EUR","USD"}){Button b=button33(row,unit,()->{portfolio42=unit;prefs.edit().putString("portfolio42",unit).apply();show33(1);});b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));if(unit.equals(portfolio42))b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF655334));}for(String unit:new String[]{"RON","EUR","USD"})label33(parent,money42(total,unit),16,0xFFEAC875);}
 '''+t[i:]
t=t.replace('shield40=new android.view.View(this);','shield40=brand42(true);')
t=t.replace('shield40.setBackgroundColor(Color.BLACK);','getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);shield40.setBackgroundColor(Color.BLACK);')
t=t.replace('super.onStart();gate40();','super.onStart();gate40();')
# Keep secure recents whenever authentication is enabled.
t=t.replace('prefs.edit().putBoolean("lock40",on).apply();','prefs.edit().putBoolean("lock40",on).apply();if(on)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);')
t=t.replace('parent.addView(footer32);','')
# Remove only footer labels, not license information elsewhere.
t=re.sub(r'label33\(extra33,"Metal Prices[^"]*GPL-3\.0"[^;]*;','',t)
a=t.index("if(tab==1){",t.index("void show33("))
b=t.index("}else if(tab==2)",a)
part=t[a:b]
part=part.replace("money33(","moneyPortfolio42(")
part=part.replace("LinearLayout summary=card33(extra33,0xFFEAC875);","portfolio42=prefs.getString(\"portfolio42\",\"RON\");LinearLayout summary=card33(extra33,0xFFEAC875);currencies42(summary,known?total:Double.NaN);")
t=t[:a]+part+t[b:]
t=t.replace(' String money42(', ' String moneyPortfolio42(double v){return money42(v,portfolio42);}\n String money42(')
s.write_text(t)
