from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 18; versionName '2.7'","versionCode 19; versionName '2.8'"))
j=p/"src/main/java/ro/spotpatru"
s=j/"Trend.java"
t=s.read_text().replace(" static String streak(NavigableMap<LocalDate,Double> values,String source){"," static final java.util.concurrent.ConcurrentHashMap<String,double[]> charts=new java.util.concurrent.ConcurrentHashMap<>();\n static String remember(String base,String code,NavigableMap<LocalDate,Double> values,String source){double[] a=values.values().stream().mapToDouble(Double::doubleValue).toArray();charts.put(base+code,a);return streak(values,source);}\n static String streak(NavigableMap<LocalDate,Double> values,String source){")
t=t.replace('return streak(values,"Yahoo futures");','return remember(base,code,values,"Yahoo futures");').replace('return streak(direct,"GoldAPI.io");','return remember(base,code,direct,"GoldAPI.io");').replace('return st;','return remember(base,code,direct,"GoldAPI.io");').replace('n<=90','n<=4')
s.write_text(t)
s=j/"Spot.java"
t=s.read_text()
needle='card.setTextSize(16);card.setMinHeight(dp(164));'
assert needle in t
t=t.replace('pair.addView(card,lp);'+needle,'''LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);pair.addView(tile,lp);tile.addView(card,new LinearLayout.LayoutParams(-1,-2));card.setTextSize(16);card.setMinHeight(dp(164));final int metal=r*2+k;android.view.View spark=new android.view.View(this){
 protected void onDraw(android.graphics.Canvas c){super.onDraw(c);double[] all=Trend.charts.get(currency+codes[metal]);android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(card.getCurrentTextColor());if(all==null||all.length<2){p.setTextSize(dp(11));c.drawText("Istoric indisponibil",dp(8),dp(20),p);}else{int start=Math.max(0,all.length-7);double lo=all[start],hi=lo;for(int i=start;i<all.length;i++){lo=Math.min(lo,all[i]);hi=Math.max(hi,all[i]);}android.graphics.Path path=new android.graphics.Path();for(int i=start;i<all.length;i++){float x=dp(8)+(getWidth()-dp(16))*(i-start)/(float)(all.length-start-1);float y=dp(6)+(getHeight()-dp(22))*(float)(hi==lo?.5:(hi-all[i])/(hi-lo));if(i==start)path.moveTo(x,y);else path.lineTo(x,y);}p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawPath(path,p);p.setStyle(android.graphics.Paint.Style.FILL);p.setTextSize(dp(10));c.drawText(String.format(java.util.Locale.ROOT,"%+.2f%% · %d sesiuni",(all[all.length-1]/all[start]-1)*100,all.length-start),dp(8),getHeight()-dp(3),p);}if(isShown())postInvalidateDelayed(2000);}
 };tile.addView(spark,new LinearLayout.LayoutParams(-1,dp(54)));spark.setOnClickListener(v->showMetalHistory(metal));''')
needle='    android.widget.ImageView bolt(boolean mirror){'
assert needle in t
t=t.replace(needle,'''    void extras(boolean portfolio){
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(16),dp(12),dp(16),dp(12));
 String[] names={"Aur","Argint","Paladiu","Platină"};
 android.widget.Spinner metal=new android.widget.Spinner(this);metal.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names));panel.addView(metal);
 EditText weight=new EditText(this);weight.setHint("Greutate (g)");weight.setInputType(8194);panel.addView(weight);
 EditText cost=new EditText(this);cost.setHint(portfolio?"Cost total de achiziție ("+currency+")":"Puritate (‰, de exemplu 925)");cost.setInputType(8194);panel.addView(cost);
 EditText spot=new EditText(this);spot.setHint("Cotație curentă "+currency+"/g");spot.setInputType(8194);panel.addView(spot);
 TextView result=new TextView(this);result.setTextColor(0xFFEAC875);result.setTextSize(17);panel.addView(result);
 Button calculate=new Button(this);calculate.setText(portfolio?"Calculează și salvează":"Calculează");panel.addView(calculate);
 Runnable load=()->{int i=metal.getSelectedItemPosition();if(portfolio){weight.setText(prefs.getString("portfolio:g:"+i,""));cost.setText(prefs.getString("portfolio:cost:"+currency+":"+i,""));}else cost.setText("999");double[] a=Trend.charts.get(currency+codes[i]);spot.setText(a!=null&&a.length>0?String.format(java.util.Locale.ROOT,"%.4f",a[a.length-1]/31.1034768):"");result.setText("");};
 metal.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> a,android.view.View v,int pos,long id){load.run();}public void onNothingSelected(android.widget.AdapterView<?> a){}});
 calculate.setOnClickListener(v->{try{double w=Double.parseDouble(weight.getText().toString().replace(',','.')),k=Double.parseDouble(cost.getText().toString().replace(',','.')),q=Double.parseDouble(spot.getText().toString().replace(',','.'));if(!Double.isFinite(w)||!Double.isFinite(k)||!Double.isFinite(q)||w<=0||q<=0||k<0||(!portfolio&&k>1000))throw new Exception();double value=w*q*(portfolio?1:k/1000);if(portfolio){int i=metal.getSelectedItemPosition();prefs.edit().putString("portfolio:g:"+i,weight.getText().toString()).putString("portfolio:cost:"+currency+":"+i,cost.getText().toString()).apply();result.setText(String.format(java.util.Locale.ROOT,"Valoare: %.2f %s\\nProfit / pierdere: %+.2f %s",value,currency,value-k,currency));}else result.setText(String.format(java.util.Locale.ROOT,"Metal pur: %.3f g\\nValoare: %.2f %s",w*k/1000,value,currency));}catch(Exception e){result.setText("Verifică valorile introduse.");}});
 TextView note=new TextView(this);note.setText("Cotația precompletată provine din istoricul disponibil și poate fi modificată.");panel.addView(note);
 styleButtons(panel);new ThemedBuilder(this).setTitle(portfolio?"Portofoliu local":"Calculator de puritate").setView(panel).setPositiveButton("Închide",null).show();
 }
'''+needle)
needle='flash.setText("M E T A L   P R I C E S");'
t=t.replace(needle,'''LinearLayout nav=new LinearLayout(this);nav.setOrientation(0);String[] labels={"Cotații","Portofoliu","Puritate"};for(int n=0;n<labels.length;n++){final int tab=n;Button item=new Button(this);item.setText(labels[n]);item.setTextSize(11);nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));item.setOnClickListener(v->{if(tab==0)page.requestFocus();else extras(tab==1);});}page.addView(nav);styleButtons(nav);
 '''+needle)
s.write_text(t)
