from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 15; versionName '2.4'","versionCode 16; versionName '2.5'"))
s=j/"Trend.java"
t=s.read_text()
a=t.index(" LocalDate today=")
b=t.index(" String symbol=",a)
t=t[:a]+''' LocalDate today=LocalDate.now(ZoneOffset.UTC),start=today.minusDays(90);
'''+t[b:]
t=t.replace("range=10d&interval=1d","range=3mo&interval=1d")
a=t.index(" Map.Entry<LocalDate,Double> first=")
t=t[:a]+''' values.headMap(start,false).clear();
 if(values.size()<2)throw new IllegalStateException();
 if(!base.equals("USD")){
 JSONObject fx=Quotes.get("https://api.frankfurter.dev/v1/"+start.minusDays(7)+".."+end+"?base=USD&symbols="+base).getJSONObject("rates");
 TreeMap<LocalDate,Double> rates=new TreeMap<>();Iterator<String> it=fx.keys();while(it.hasNext()){String d=it.next();rates.put(LocalDate.parse(d),fx.getJSONObject(d).getDouble(base));}
 for(Map.Entry<LocalDate,Double> e:values.entrySet())e.setValue(e.getValue()*rates.floorEntry(e.getKey()).getValue());
 }
 return streak(values,"Yahoo futures");
 }
 static String streak(NavigableMap<LocalDate,Double> values,String source){
 Iterator<Map.Entry<LocalDate,Double>> it=values.descendingMap().entrySet().iterator();
 Map.Entry<LocalDate,Double> latest=it.next(),last=latest;int direction=0,count=0;
 while(it.hasNext()){
 Map.Entry<LocalDate,Double> prev=it.next();
 int sign=Math.abs(last.getValue()/prev.getValue()-1)<0.0000001?0:Double.compare(last.getValue(),prev.getValue());
 if(count==0)direction=sign;else if(sign!=direction)break;
 count++;last=prev;
 }
 long days=java.time.temporal.ChronoUnit.DAYS.between(last.getKey(),latest.getKey());
 return (direction>0?"↑":direction<0?"↓":"=")+" "+count+(count==1?" sesiune":" sesiuni")+(direction>0?" în creștere":direction<0?" în scădere":" stabile")+" · "+days+(days==1?" zi":" zile")+" · "+source;
 }
}
'''
s.write_text(t)
s=j/"Spot.java"
t=s.read_text()
t=t.replace('return localTrend(metal);','return "· Istoric online indisponibil / în curs";')
t=t.replace('full.setSpan(new android.text.style.ForegroundColorSpan(trend.startsWith("↑")?0xFF36C778:trend.startsWith("↓")?0xFFE05252:0xFF999999),start,full.length(),33);','''full.setSpan(new android.text.style.ForegroundColorSpan(view.getCurrentTextColor()),start,full.length(),33);
 if(trend.startsWith("↑")||trend.startsWith("↓")||trend.startsWith("=")){
 final int tint=trend.startsWith("↑")?0xFF46E58D:trend.startsWith("↓")?0xFFFF626D:0xFF999999;
 full.setSpan(new android.text.style.ReplacementSpan(){
 public int getSize(android.graphics.Paint p,CharSequence text,int st,int en,android.graphics.Paint.FontMetricsInt fm){return dp(30);}
 public void draw(android.graphics.Canvas c,CharSequence text,int st,int en,float x,int top,int y,int bottom,android.graphics.Paint original){
 android.graphics.Paint p=new android.graphics.Paint(3);float r=dp(10),cx=x+dp(13),cy=y-dp(6);
 p.setColor(tint);p.setAlpha(35+(int)(25*(1+Math.sin(android.os.SystemClock.uptimeMillis()/350.0))));c.drawCircle(cx,cy,r,p);
 p.setAlpha(255);p.setStrokeWidth(dp(2));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);p.setStyle(android.graphics.Paint.Style.STROKE);
 android.graphics.Path path=new android.graphics.Path();float k=dp(5);
 if(trend.startsWith("=")){c.drawLine(cx-k,cy-dp(2),cx+k,cy-dp(2),p);c.drawLine(cx-k,cy+dp(2),cx+k,cy+dp(2),p);}else{
 float d=trend.startsWith("↑")?1:-1;path.moveTo(cx-k,cy+d*k);path.lineTo(cx+k,cy-d*k);path.lineTo(cx,cy-d*k);path.moveTo(cx+k,cy-d*k);path.lineTo(cx+k,cy);c.drawPath(path,p);}
 view.postInvalidateDelayed(100);
 }
 },start+1,start+2,33);
 }
 android.graphics.drawable.GradientDrawable metalFrame=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xFF1B1D24,0xFF101217});
 metalFrame.setCornerRadius(dp(24));metalFrame.setStroke(dp(1),view.getCurrentTextColor());view.setBackground(metalFrame);view.setPadding(dp(18),dp(16),dp(18),dp(16));''')
s.write_text(t)
