from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 20; versionName '2.9'","versionCode 21; versionName '3.0'"))
j=p/"src/main/java/ro/spotpatru"
s=j/"Trend.java"
t=s.read_text()
a=t.index(" if(source==3&&!key.isEmpty())try{")
b=t.index(" String symbol=",a)
t=t[:a]+t[b:]
t=t.replace('today.minusDays(90)','today.minusDays(365)').replace('range=3mo&interval=1d','range=1y&interval=1d')
t=t.replace(' static final java.util.concurrent.ConcurrentHashMap<String,double[]> charts=', ''' static final java.util.concurrent.ConcurrentHashMap<String,long[]> dates=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.concurrent.ConcurrentHashMap<String,double[]> hourly=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.concurrent.ConcurrentHashMap<String,Long> hourlyTimes=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.Set<String> hourlyBusy=java.util.concurrent.ConcurrentHashMap.newKeySet();
 static void intraday(String base,String code){
 String id=base+code;if(System.currentTimeMillis()-hourlyTimes.getOrDefault(id,0L)<300000||!hourlyBusy.add(id))return;
 new Thread(()->{try{
 String symbol=code.equals("XAU")?"GC=F":code.equals("XAG")?"SI=F":code.equals("XPD")?"PA=F":"PL=F";
 JSONObject r=null;for(String host:new String[]{"query1.finance.yahoo.com","query2.finance.yahoo.com"})try{r=historyRequest("https://"+host+"/v8/finance/chart/"+java.net.URLEncoder.encode(symbol,"UTF-8")+"?range=5d&interval=15m").getJSONObject("chart").getJSONArray("result").getJSONObject(0);break;}catch(Exception ignored){}
 if(r==null)throw new Exception();
 JSONArray ts=r.getJSONArray("timestamp"),cl=r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
 double fx=base.equals("USD")?1:Quotes.get("https://api.frankfurter.dev/v1/latest?base=USD&symbols="+base).getJSONObject("rates").getDouble(base);
 java.util.ArrayList<Double> a=new java.util.ArrayList<>();long cutoff=System.currentTimeMillis()/1000-86400;
 for(int i=0;i<ts.length();i++){double v=cl.optDouble(i,Double.NaN);if(ts.getLong(i)>=cutoff&&v>0&&Double.isFinite(v))a.add(v*fx);}
 hourly.put(id,a.stream().mapToDouble(Double::doubleValue).toArray());
 }catch(Exception e){hourly.remove(id);}finally{hourlyTimes.put(id,System.currentTimeMillis());hourlyBusy.remove(id);}}).start();
 }
 static final java.util.concurrent.ConcurrentHashMap<String,double[]> charts=''')
t=t.replace('charts.put(base+code,values.values().stream().mapToDouble(Double::doubleValue).toArray());','dates.put(base+code,values.keySet().stream().mapToLong(LocalDate::toEpochDay).toArray());charts.put(base+code,values.values().stream().mapToDouble(Double::doubleValue).toArray());')
s.write_text(t)
s=j/"Spot.java"
t=s.read_text()
t=t.replace('    void setMetalText(TextView view,String value){','''    int miniPeriod=7;
    TextView ratio30;
    void updateRatio30(){
 if(ratio30==null)return;
 try{org.json.JSONObject rates=new org.json.JSONObject(prefs.getString("p"+provider+currency,"{}")).getJSONObject("rates");double a=rates.getDouble(currency+"XAU"),b=rates.getDouble(currency+"XAG");if(!(a>0&&b>0&&Double.isFinite(a/b)))throw new Exception();ratio30.setText(String.format(java.util.Locale.ROOT,"GOLD / SILVER RATIO\\n%.2f : 1 · cotații salvate",a/b));}catch(Exception e){ratio30.setText("GOLD / SILVER RATIO\\nDate indisponibile");}
 }
    void setMetalText(TextView view,String value){''')
t=t.replace('int at=parent.indexOfChild(rows[0]);','''int at=parent.indexOfChild(rows[0]);
 page.setBackgroundColor(0xFF000000);getWindow().setStatusBarColor(0xFF000000);getWindow().setNavigationBarColor(0xFF000000);
 miniPeriod=prefs.getInt("miniPeriod",7);
 LinearLayout periods30=new LinearLayout(this);parent.addView(periods30,at++,new LinearLayout.LayoutParams(-1,-2));
 int[] days30={1,7,30,365};String[] labels30={"24H","7Z","30Z","1A"};
 for(int z=0;z<4;z++){final int day=days30[z];Button option=new Button(this);option.setText(labels30[z]);option.setTextSize(12);option.setPadding(0,0,0,0);periods30.addView(option,new LinearLayout.LayoutParams(0,-2,1));styleButtons(option);option.setAlpha(miniPeriod==day?1f:.55f);option.setOnClickListener(v->{miniPeriod=day;prefs.edit().putInt("miniPeriod",day).apply();for(int x=0;x<4;x++)periods30.getChildAt(x).setAlpha(days30[x]==day?1f:.55f);if(day==1)for(String code:codes)Trend.intraday(currency,code);});}
 if(miniPeriod==1)for(String code:codes)Trend.intraday(currency,code);
 ratio30=new TextView(this);ratio30.setTextColor(0xFFEAC875);ratio30.setTextSize(16);ratio30.setGravity(android.view.Gravity.CENTER);ratio30.setPadding(dp(12),dp(12),dp(12),dp(12));
 android.graphics.drawable.GradientDrawable ratioBg=new android.graphics.drawable.GradientDrawable();ratioBg.setColor(0xFF15171C);ratioBg.setCornerRadius(dp(18));ratioBg.setStroke(dp(1),0xFF655638);ratio30.setBackground(ratioBg);
 ''')
t=t.replace('};tile.addView(spark,new LinearLayout.LayoutParams(-1,dp(54)));','};tile.addView(spark,new LinearLayout.LayoutParams(-1,dp(100)));')
a=t.index(' protected void onDraw(android.graphics.Canvas c){super.onDraw(c);double[] all=Trend.charts')
b=t.index('\n };tile.addView(spark',a)
t=t[:a]+''' protected void onDraw(android.graphics.Canvas c){
 super.onDraw(c);String id=currency+codes[metal];if(miniPeriod==1)Trend.intraday(currency,codes[metal]);
 double[] all=miniPeriod==1?Trend.hourly.get(id):Trend.charts.get(id);long[] dates=Trend.dates.get(id);
 android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(card.getCurrentTextColor());p.setTextSize(dp(10));
 int start=0;if(all!=null&&miniPeriod!=1&&dates!=null&&dates.length==all.length){long cutoff=java.time.LocalDate.now(java.time.ZoneOffset.UTC).minusDays(miniPeriod).toEpochDay();while(start<dates.length&&dates[start]<cutoff)start++;}
 if(all==null||all.length-start<2){c.drawText("Istoric insuficient",dp(8),dp(20),p);}else{
 double lo=all[start],hi=lo;for(int i=start;i<all.length;i++){lo=Math.min(lo,all[i]);hi=Math.max(hi,all[i]);}
 android.graphics.Path path=new android.graphics.Path();float l=dp(8),r=getWidth()-dp(8);
 for(int i=start;i<all.length;i++){float x=l+(r-l)*(i-start)/(float)(all.length-start-1);float y=dp(5)+dp(34)*(float)(hi==lo?.5:(hi-all[i])/(hi-lo));if(i==start)path.moveTo(x,y);else path.lineTo(x,y);}
 p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawPath(path,p);p.setStyle(android.graphics.Paint.Style.FILL);
 double change=(all[all.length-1]/all[start]-1)*100;p.setColor(change>=0?0xFF46E58D:0xFFFF626D);
 c.drawText(String.format(java.util.Locale.ROOT,"%+.2f%% · %s",change,miniPeriod==1?"24H":miniPeriod==365?"1A":miniPeriod+"Z"),l,dp(53),p);
 p.setColor(card.getCurrentTextColor());String min=String.format(java.util.Locale.ROOT,"Min %.2f",lo/31.1034768),max=String.format(java.util.Locale.ROOT,"Max %.2f",hi/31.1034768);
 c.drawText(min,l,dp(70),p);c.drawText(max,r-p.measureText(max),dp(70),p);
 float pos=(float)(hi==lo?.5:(all[all.length-1]-lo)/(hi-lo));p.setColor(0xFF35373C);c.drawRoundRect(l,dp(80),r,dp(84),dp(2),dp(2),p);p.setColor(card.getCurrentTextColor());c.drawCircle(l+(r-l)*pos,dp(82),dp(4),p);
 p.setTextSize(dp(8));c.drawText(miniPeriod==1?"Futures · curs valutar recent":"Futures · date disponibile",l,dp(97),p);
 }if(metal==0)updateRatio30();if(isShown())postInvalidateDelayed(2000);
 }
'''+t[b:]
t=t.replace('spark.setOnClickListener(v->showMetalHistory(metal));}}','spark.setOnClickListener(v->showMetalHistory(metal));}}\\n parent.addView(ratio30,at+2,new LinearLayout.LayoutParams(-1,-2));updateRatio30();'.replace('\\n','\n'))
t=t.replace('0xFF08090B','0xFF000000')
s.write_text(t)
