from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 18; versionName '2.7'","versionCode 20; versionName '2.9'"))
j=p/"src/main/java/ro/spotpatru"
s=j/"Trend.java"
t=s.read_text().replace(" static String streak(NavigableMap<LocalDate,Double> values,String source){"," static final java.util.concurrent.ConcurrentHashMap<String,double[]> charts=new java.util.concurrent.ConcurrentHashMap<>();\n static String remember(String base,String code,NavigableMap<LocalDate,Double> values,String source){charts.put(base+code,values.values().stream().mapToDouble(Double::doubleValue).toArray());return streak(values,source);}\n static String streak(NavigableMap<LocalDate,Double> values,String source){")
t=t.replace('return streak(values,"Yahoo futures");','return remember(base,code,values,"Yahoo futures");').replace('return streak(direct,"GoldAPI.io");','return remember(base,code,direct,"GoldAPI.io");').replace('return st;','return remember(base,code,direct,"GoldAPI.io");')
s.write_text(t)
s=j/"Spot.java"
t=s.read_text()
needle='card.setTextSize(16);card.setMinHeight(dp(164));'
assert needle in t
t=t.replace('pair.addView(card,lp);'+needle,'''LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setPadding(dp(2),dp(2),dp(2),dp(8));pair.addView(tile,lp);tile.addView(card,new LinearLayout.LayoutParams(-1,-2));card.setTextSize(16);card.setMinHeight(dp(164));final int metal=r*2+k;
 android.graphics.drawable.GradientDrawable tileFrame=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xFF1B1D24,0xFF101217});tileFrame.setCornerRadius(dp(24));tileFrame.setStroke(dp(1),card.getCurrentTextColor());tile.setBackground(tileFrame);card.setBackgroundColor(android.graphics.Color.TRANSPARENT);
 android.view.View spark=new android.view.View(this){
 protected void onDraw(android.graphics.Canvas c){super.onDraw(c);double[] all=Trend.charts.get(currency+codes[metal]);android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(card.getCurrentTextColor());if(all==null||all.length<2){p.setTextSize(dp(10));c.drawText("Istoric indisponibil",dp(10),dp(20),p);}else{int start=Math.max(0,all.length-7);double lo=all[start],hi=lo;for(int i=start;i<all.length;i++){lo=Math.min(lo,all[i]);hi=Math.max(hi,all[i]);}android.graphics.Path path=new android.graphics.Path();for(int i=start;i<all.length;i++){float x=dp(10)+(getWidth()-dp(20))*(i-start)/(float)(all.length-start-1);float y=dp(5)+(getHeight()-dp(22))*(float)(hi==lo?.5:(hi-all[i])/(hi-lo));if(i==start)path.moveTo(x,y);else path.lineTo(x,y);}p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawPath(path,p);p.setStyle(android.graphics.Paint.Style.FILL);p.setTextSize(dp(10));c.drawText(String.format(java.util.Locale.ROOT,"%+.2f%% · %d sesiuni",(all[all.length-1]/all[start]-1)*100,all.length-start),dp(10),getHeight()-dp(3),p);}if(isShown())postInvalidateDelayed(2000);}
 };tile.addView(spark,new LinearLayout.LayoutParams(-1,dp(54)));spark.setOnClickListener(v->showMetalHistory(metal));''')
t=t.replace('view.setBackground(metalFrame);','if(view.getParent() instanceof LinearLayout && ((LinearLayout)view.getParent()).getChildCount()==2 && ((LinearLayout)view.getParent()).getChildAt(0)==view){((LinearLayout)view.getParent()).setBackground(metalFrame);view.setBackgroundColor(android.graphics.Color.TRANSPARENT);}else view.setBackground(metalFrame);')
s.write_text(t)
