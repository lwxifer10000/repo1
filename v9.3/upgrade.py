from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 82; versionName '9.3-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
a=t.index('TextView title85=label33(d,');b=t.index('weight83.addTextChangedListener',a)
part=t[a:b]
start=part.index('LinearLayout line83')
part=part[start:].replace('d.addView(line83','calc93.addView(line83').replace('d.addView(result84','calc93.addView(result84')
t=t[:a]+'''LinearLayout calcHead93=new LinearLayout(this);calcHead93.setGravity(android.view.Gravity.CENTER);d.addView(calcHead93,new LinearLayout.LayoutParams(-1,-2));Button calcToggle93=new Button(this);calcToggle93.setText(tr36("Calculator","Calculator"));historyButton90(calcToggle93,false);calcToggle93.setBackground(frame84(0xFF211B12,0xFF65543A,24));calcToggle93.setCompoundDrawables(icon85(true),null,null,null);calcToggle93.setCompoundDrawablePadding(dp(6));calcHead93.addView(calcToggle93,new LinearLayout.LayoutParams(-2,dp(38)));android.view.View calcArrow93=new android.view.View(this);calcArrow93.setBackground(chevron91(m));calcHead93.addView(calcArrow93,new LinearLayout.LayoutParams(dp(30),dp(30)));LinearLayout calc93=new LinearLayout(this);calc93.setOrientation(1);d.addView(calc93,new LinearLayout.LayoutParams(-1,-2));boolean calcOpen93=prefs.getBoolean("calcOpen93:"+m,false);calc93.setVisibility(calcOpen93?android.view.View.VISIBLE:android.view.View.GONE);calcArrow93.setRotation(calcOpen93?180:0);android.view.View.OnClickListener toggle93=v->{boolean open=calc93.getVisibility()!=android.view.View.VISIBLE;calc93.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);calcArrow93.animate().rotation(open?180:0).setDuration(160).start();prefs.edit().putBoolean("calcOpen93:"+m,open).apply();};calcToggle93.setOnClickListener(toggle93);calcArrow93.setOnClickListener(toggle93);
 '''+part+t[b:]
# Move calculator after action row regardless of original order.
t=t.replace('dailyPanels92[m]=dailyPanel92;','dailyPanels92[m]=dailyPanel92;')
anchor='weight83.addTextChangedListener'
idx=t.index(anchor,t.index('LinearLayout calcHead93'))
t=t[:idx]+'''d.removeView(calcHead93);d.removeView(calc93);d.addView(calcHead93);d.addView(calc93);
 '''+t[idx:]
# Header row: move existing back into shared row, hide original heading.
t=t.replace('content.addView(close,back91);','LinearLayout header93=new LinearLayout(this);header93.setTag("historyHeader93");header93.setGravity(android.view.Gravity.CENTER_VERTICAL);content.addView(header93,new LinearLayout.LayoutParams(-1,-2));header93.addView(close,new LinearLayout.LayoutParams(-2,dp(36)));')
t=t.replace('TextView heading=text(metalName54(metal),26);','TextView heading=text(metalName54(metal),26);heading.setVisibility(android.view.View.GONE);')
a=t.rfind("}")
t=t[:a]+'''
 android.graphics.drawable.Drawable zoomIcon93(int type,boolean selected){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(selected?0xFF17130C:0xFFE8D6B5);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);if(type==2){for(int x:new int[]{4,20})for(int y:new int[]{4,20}){c.drawLine(x,y,x+(x==4?5:-5),y,p);c.drawLine(x,y,x,y+(y==4?5:-5),p);}}else{c.drawCircle(10,10,6,p);c.drawLine(14.5f,14.5f,20,20,p);c.drawLine(7,10,13,10,p);if(type==1)c.drawLine(10,7,10,13,p);}c.restore();}public void setAlpha(int a){}public void setColorFilter(android.graphics.ColorFilter f){}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(18),dp(18));return d;}
'''+t[a:]
s.write_text(t)
s=p/"src/main/java/ro/spotpatru/History.java";t=s.read_text()
t=t.replace('final TextView stats;','final TextView stats; Button history93; LinearLayout stats93;')
t=t.replace('fx.setText(a.tr36("Monedă","Currency")+" · RON")','fx.setText("RON")').replace('fx.setText(a.tr36("Monedă","Currency")+" · "+currency)','fx.setText(currency)')
a=t.index('LinearLayout.LayoutParams fx92=');b=t.index('fx.setOnClickListener',a)
t=t[:a]+'''LinearLayout header93=(LinearLayout)p.findViewWithTag("historyHeader93");history93=new Button(a);history93.setText(a.tr36("Cotații istorice","Historical quotes"));LinearLayout.LayoutParams mid93=new LinearLayout.LayoutParams(0,a.dp(36),1);mid93.setMargins(a.dp(8),0,a.dp(8),0);if(header93!=null){header93.addView(history93,mid93);header93.addView(fx,new LinearLayout.LayoutParams(-2,a.dp(36)));}else{p.addView(history93);p.addView(fx);}history93.setOnClickListener(v->{cache.edit().putBoolean("historyOpen92",!cache.getBoolean("historyOpen92",true)).apply();render91();});'''+t[b:]
t=t.replace('a.historyButton90(fx,false);','a.historyButton90(fx,false);a.historyButton90(history93,false);history93.setTextSize(11);history93.setBackground(a.frame84(0xFF211B12,0xFF65543A,24));history93.setCompoundDrawables(a.icon85(false),null,null,null);fx.setCompoundDrawables(a.icon84(false),null,null,null);fx.setCompoundDrawablePadding(a.dp(4));')
t=t.replace('lp90.setMargins(a.dp(2),0,a.dp(2),0)','lp90.setMargins(a.dp(4),a.dp(4),a.dp(4),a.dp(4))').replace('lp90.setMargins(a.dp(2),a.dp(4),a.dp(2),a.dp(4))','lp90.setMargins(a.dp(4),a.dp(4),a.dp(4),a.dp(4))')
t=t.replace('a.dp(38),1','a.dp(52),1').replace('a.historyButton90(button,period==m);','a.historyButton90(button,period==m);button.setCompoundDrawables(null,a.calendar92(),null,null);')
t=t.replace('a.historyButton90(button,false);button.setOnClickListener','a.historyButton90(button,false);button.setCompoundDrawables(null,a.zoomIcon93(label.equals("−")?0:label.equals("+")?1:2,false),null,null);button.setOnClickListener')
a=t.index('LinearLayout head=new LinearLayout(host);',t.index('void render91()'));b=t.index('NavigableMap<Integer,Double> data=base();',a)
t=t[:a]+'''boolean open=cache.getBoolean("historyOpen92",true);quotes91.setVisibility(open?VISIBLE:GONE);if(history93!=null){history93.setText(host.tr36("Cotații istorice","Historical quotes")+(open?"  ⌃":"  ⌄"));}if(!open)return;host.label33(quotes91,host.tr36("Futures lunare","Monthly futures")+" · "+currency+"/g",12,0xFFAAAAAA);'''+t[b:]
# Four statistic cards, placed below chart before historical list.
t=t.replace('p.addView(quotes91,new LinearLayout.LayoutParams(-1,-2));','stats93=new LinearLayout(a);stats93.setOrientation(1);p.addView(stats93,new LinearLayout.LayoutParams(-1,-2));p.addView(quotes91,new LinearLayout.LayoutParams(-1,-2));stats.setVisibility(GONE);')
a=t.index('stats.setText(host.tr36("Minim"');b=t.index('render91();',a)
t=t[:a]+'''if(stats93!=null){stats93.removeAllViews();String[] names={host.tr36("Minim","Minimum"),host.tr36("Maxim","Maximum"),host.tr36("Medie","Average"),host.tr36("Variație","Change")};double[] nums={Collections.min(m.values()),Collections.max(m.values()),sum/m.size(),last-first};for(int i=0;i<2;i++){LinearLayout row=new LinearLayout(host);stats93.addView(row);for(int j=0;j<2;j++){int k=i*2+j;LinearLayout card=new LinearLayout(host);card.setOrientation(1);card.setPadding(host.dp(8),host.dp(8),host.dp(8),host.dp(8));card.setBackground(host.frame84(0xFF171717,0xFF39332A,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(host.dp(4),host.dp(4),host.dp(4),host.dp(4));row.addView(card,lp);host.label33(card,names[k],12,0xFFAAAAAA);host.label33(card,price(nums[k])+" "+currency+"/g",15,k==3?(nums[k]>=0?0xFF65C991:0xFFFF626D):0xFFE8D6B5);}}}'''+t[b:]
s.write_text(t)
