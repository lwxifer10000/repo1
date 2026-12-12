from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 70; versionName '8.1-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
a=t.index('for(int r=0;r<2;r++){LinearLayout pair=')
b=t.index('android.graphics.drawable.GradientDrawable tileFrame',a)
t=t[:a]+'''for(int r=0;r<4;r++){LinearLayout pair=new LinearLayout(this);pair.setOrientation(1);parent.addView(pair,at+r,new LinearLayout.LayoutParams(-1,-2));
 for(int k=0;k<1;k++){final int metal=r;TextView card=rows[metal];LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(4),dp(5),dp(4),dp(5));LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setPadding(dp(12),dp(8),dp(12),dp(12));pair.addView(tile,lp);tile.addView(card,new LinearLayout.LayoutParams(-1,-2));card.setTextSize(17);card.setMinHeight(0);
 '''+t[b:]
a=t.index('Button head58=new Button(this);')
b=t.index('state58.run();',t.index('head58.setOnClickListener',a))+len('state58.run();')
# Include trailing listener closure and initial state call.
b=t.index('state58.run();',b)+len('state58.run();')
t=t[:a]+'''LinearLayout head81=new LinearLayout(this);head81.setGravity(android.view.Gravity.CENTER_VERTICAL);tile.addView(head81,0,new LinearLayout.LayoutParams(-1,dp(72)));
 TextView symbol81=new TextView(this);symbol81.setBackground(badge77(metal));head81.addView(symbol81,new LinearLayout.LayoutParams(dp(46),dp(46)));
 LinearLayout name81=new LinearLayout(this);name81.setOrientation(1);name81.setPadding(dp(10),0,0,0);head81.addView(name81,new LinearLayout.LayoutParams(0,-2,1));label33(name81,metalName54(metal),18,Color.WHITE);label33(name81,codes[metal]+" · Spot",11,0xFFAAAAAA);
 LinearLayout prices81=new LinearLayout(this);prices81.setOrientation(1);prices81.setGravity(android.view.Gravity.RIGHT);head81.addView(prices81,new LinearLayout.LayoutParams(-2,-2));price81[metal]=label33(prices81,"—",20,card.getCurrentTextColor());change81[metal]=label33(prices81,"—",12,0xFFAAAAAA);
 TextView arrow81=label33(head81,"⌄",20,0xFFAAAAAA);arrow81.setPadding(dp(8),0,0,0);
 LinearLayout detail81=new LinearLayout(this);detail81.setOrientation(1);tile.addView(detail81,new LinearLayout.LayoutParams(-1,-2));details81[metal]=detail81;
 Runnable state58=()->{boolean open=prefs.getBoolean("open58:"+metal,metal==0);card.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);spark.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);detail81.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);arrow81.setText(open?"⌃":"⌄");update81(metal);};
 head81.setOnClickListener(v->{v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);prefs.edit().putBoolean("open58:"+metal,!prefs.getBoolean("open58:"+metal,metal==0)).apply();state58.run();});state58.run();'''+t[b:]
# Keep tile background and row visibility with additional children.
t=t.replace('((LinearLayout)view.getParent()).getChildCount()==3 && ((LinearLayout)view.getParent()).getChildAt(1)==view','((LinearLayout)view.getParent()).getChildAt(1)==view')
t=t.replace('k>=at+2;k--','k>=at+4;k--')
t=t.replace('dp(115)));spark.setOnClickListener','dp(200)));spark.setOnClickListener')
# Enlarge existing chart, preserve real history data and futures attribution.
a=t.index('android.view.View spark=new android.view.View(this)')
b=t.index('};tile.addView(spark',a)
chart=t[a:b]
for x,y in [(97,182),(84,169),(82,167),(80,165),(70,155),(53,138),(42,127),(34,119)]:
 chart=chart.replace('dp('+str(x)+')','dp('+str(y)+')')
t=t[:a]+chart+t[b:]
a=t.index('void setMetalText(TextView view,String value){')
t=t[:a]+t[a:].replace('void setMetalText(TextView view,String value){','void setMetalText(TextView view,String value){for(int m=0;m<rows.length;m++)if(rows[m]==view)update81(m);',1)
a=t.rfind('}')
t=t[:a]+'''
 TextView[] price81=new TextView[4],change81=new TextView[4];LinearLayout[] details81=new LinearLayout[4];
 void update81(int m){if(price81[m]==null)return;price81[m].setText(compact80(m));double[] h=Trend.hourly.get(currency+codes[m]);double pct=Double.NaN;if(h!=null&&h.length>1&&h[0]>0)pct=(h[h.length-1]/h[0]-1)*100;change81[m].setText(Double.isFinite(pct)?String.format(java.util.Locale.getDefault(),"%+.2f%% · Futures",pct):"—");change81[m].setTextColor(!Double.isFinite(pct)?0xFFAAAAAA:pct>=0?0xFF81B9A1:0xFFD68C91);
 LinearLayout d=details81[m];if(d==null)return;d.removeAllViews();double q=Double.NaN;try{q=new org.json.JSONObject(cached44(currency)).getJSONObject("rates").getDouble(currency+codes[m])/31.1034768;}catch(Exception ignored){}
 label33(d,tr36("Valoarea metalului","Metal value"),17,0xFFE8D6B5);
 for(int g:new int[]{1,5,10,20,50,100,1000}){LinearLayout line=new LinearLayout(this);d.addView(line);TextView key=label33(line,g+" g",14,0xFFAAAAAA);key.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));label33(line,Double.isFinite(q)?String.format(java.util.Locale.getDefault(),"%.2f %s",q*g,currency):"—",15,Color.WHITE);}
 if(m==0){label33(d,tr36("Cotație după puritate","Price by purity"),17,0xFFE8D6B5);for(int k:new int[]{24,22,18,14,9})label33(d,k+"K · "+(Double.isFinite(q)?String.format(java.util.Locale.getDefault(),"%.2f %s/g",q*k/24,currency):"—"),15,Color.WHITE);}
 label33(d,tr36("Sursă selectată: ","Selected source: ")+providers[provider],12,0xFFAAAAAA);
 button33(d,tr36("Istoric","History"),()->showMetalHistory(m));
 }
'''+t[a:]
s.write_text(t)
