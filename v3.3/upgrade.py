from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 23; versionName '3.2'","versionCode 24; versionName '3.3'"))
j=p/"src/main/java/ro/spotpatru"
h=j/"History.java"
h.write_text(h.read_text().replace('String currency="USD"','String currency="RON"').replace('fx.setText("USD ▾")','fx.setText("RON ▾")'))
s=j/"Spot.java"
t=s.read_text().replace('new String[6]','new String[4]').replace(',"GoldAPI.dev","GoldPrice.dev"','').replace('Math.min(5,prefs.getInt("provider",0))','Math.min(3,prefs.getInt("provider",0))')
t=t.replace('parent.addView(footer32);','parent.addView(footer32);parent.post(()->install33(parent));')
t=t.replace('    int miniPeriod=7;', '''    LinearLayout shell33,nav33,extra33; android.view.View home33; int tab33=0;
 void install33(LinearLayout parent){
 if(shell33!=null)return;
 android.view.ViewGroup content=findViewById(android.R.id.content);
 if(content.getChildCount()==0)return;
 home33=content.getChildAt(0);content.removeView(home33);
 shell33=new LinearLayout(this);shell33.setOrientation(1);shell33.setBackgroundColor(Color.BLACK);content.addView(shell33,new android.view.ViewGroup.LayoutParams(-1,-1));
 shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));
 nav33=new LinearLayout(this);nav33.setBackgroundColor(0xFF15171C);shell33.addView(nav33,new LinearLayout.LayoutParams(-1,dp(72)));
 for(int i=0;i<4;i++){final int k=i;Button b=new Button(this);b.setText(new String[]{"⌁\\\\nCotații","▣\\\\nPortofoliu","♧\\\\nAlerte","⚙\\\\nSetări"}[i]);b.setAllCaps(false);b.setTextSize(12);b.setPadding(0,0,0,0);nav33.addView(b,new LinearLayout.LayoutParams(0,-1,1));b.setOnClickListener(v->show33(k));}
 show33(0);
 }
 org.json.JSONArray list33(String id){try{return new org.json.JSONArray(prefs.getString(id,"[]"));}catch(Exception e){return new org.json.JSONArray();}}
 void save33(String id,org.json.JSONArray a){prefs.edit().putString(id,a.toString()).apply();}
 TextView label33(LinearLayout p,String text,int size,int color){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(8),dp(8),dp(8),dp(8));p.addView(v);return v;}
 Button button33(LinearLayout p,String text,Runnable action){Button b=new Button(this);b.setText(text);p.addView(b);styleButtons(b);b.setOnClickListener(v->action.run());return b;}
 LinearLayout card33(LinearLayout p,int color){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(12),dp(12),dp(12),dp(12));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF121315);bg.setCornerRadius(dp(22));bg.setStroke(dp(1),color);c.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(8));p.addView(c,lp);return c;}
 double quote33(int i){try{return new org.json.JSONObject(prefs.getString("p"+provider+"RON","{}")).getJSONObject("rates").getDouble("RON"+codes[i])/31.1034768;}catch(Exception e){return Double.NaN;}}
 String money33(double x){return Double.isFinite(x)?String.format(new java.util.Locale("ro","RO"),"%,.2f RON",x):"Indisponibil";}
 void show33(int tab){
 tab33=tab;for(int i=0;i<4;i++){Button b=(Button)nav33.getChildAt(i);b.setTextColor(i==tab?0xFFEAC875:0xFFAAAAAA);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(i==tab?0xFF4B3E24:0xFF15171C);bg.setCornerRadius(dp(24));b.setBackground(bg);}
 if(shell33.getChildCount()>2)shell33.removeViewAt(1);
 home33.setVisibility(tab==0?android.view.View.VISIBLE:android.view.View.GONE);if(tab==0)return;
 android.widget.ScrollView sc=new android.widget.ScrollView(this);shell33.addView(sc,1,new LinearLayout.LayoutParams(-1,0,1));extra33=new LinearLayout(this);extra33.setOrientation(1);extra33.setPadding(dp(16),dp(16),dp(16),dp(16));sc.addView(extra33);
 label33(extra33,"⚡ METAL PRICES",23,0xFFEAC875);
 if(tab==1){label33(extra33,"Portofoliul meu",24,Color.WHITE);org.json.JSONArray a=list33("hold33");double total=0,cost=0;boolean known=true;
 for(int i=0;i<a.length();i++){org.json.JSONObject x=a.optJSONObject(i);double q=quote33(x.optInt("m"));if(!Double.isFinite(q))known=false;else total+=q*x.optDouble("g")*x.optDouble("p")/1000;cost+=x.optDouble("cost");}
 LinearLayout summary=card33(extra33,0xFFEAC875);label33(summary,"Valoare totală actuală",14,0xFFAAAAAA);label33(summary,money33(known?total:Double.NaN),28,0xFFEAC875);label33(summary,"Capital investit: "+money33(cost),16,Color.WHITE);label33(summary,"Profit / pierdere: "+money33(known?total-cost:Double.NaN),17,total>=cost?0xFF46E58D:0xFFFF626D);
 if(known&&total>0){LinearLayout allocation=new LinearLayout(this);summary.addView(allocation,new LinearLayout.LayoutParams(-1,dp(12)));for(int m=0;m<4;m++){double part=0;for(int i=0;i<a.length();i++){org.json.JSONObject x=a.optJSONObject(i);if(x.optInt("m")==m)part+=quote33(m)*x.optDouble("g")*x.optDouble("p")/1000;}if(part>0){android.view.View segment=new android.view.View(this);segment.setBackgroundColor(rows[m].getCurrentTextColor());allocation.addView(segment,new LinearLayout.LayoutParams(0,-1,(float)part));}}}
 for(int i=0;i<a.length();i++){final int index=i;org.json.JSONObject x=a.optJSONObject(i);int m=x.optInt("m");LinearLayout c=card33(extra33,rows[m].getCurrentTextColor());label33(c,metals[m],21,rows[m].getCurrentTextColor());label33(c,x.optDouble("g")+" g · "+x.optDouble("p")+" ‰",16,Color.WHITE);label33(c,"Achiziție: "+money33(x.optDouble("cost")),15,Color.WHITE);double val=quote33(m)*x.optDouble("g")*x.optDouble("p")/1000;label33(c,"Valoare: "+money33(val),19,rows[m].getCurrentTextColor());label33(c,"Profit / pierdere: "+money33(val-x.optDouble("cost")),15,Color.WHITE);button33(c,"Șterge",()->{a.remove(index);save33("hold33",a);show33(1);});}
 button33(extra33,"+ Adaugă metal",()->edit33(false));
 }else if(tab==2){label33(extra33,"Alerte de preț",24,Color.WHITE);org.json.JSONArray a=list33("alerts33");for(int i=0;i<a.length();i++){final int index=i;org.json.JSONObject x=a.optJSONObject(i);int m=x.optInt("m");LinearLayout c=card33(extra33,rows[m].getCurrentTextColor());label33(c,metals[m],21,rows[m].getCurrentTextColor());label33(c,(x.optBoolean("above")?"Peste ":"Sub ")+money33(x.optDouble("v"))+"/g",20,Color.WHITE);label33(c,"Preț actual: "+money33(quote33(m))+"/g",15,0xFFAAAAAA);android.widget.Switch sw=new android.widget.Switch(this);sw.setText("Activă");sw.setChecked(x.optBoolean("on"));c.addView(sw);sw.setOnCheckedChangeListener((b,on)->{try{x.put("on",on);x.put("fired",false);save33("alerts33",a);}catch(Exception ignored){}});button33(c,"Șterge",()->{a.remove(index);save33("alerts33",a);show33(2);});}button33(extra33,"+ Adaugă alertă",()->edit33(true));label33(extra33,"Verificare la actualizarea cotațiilor în aplicație.",13,0xFFAAAAAA);
 }else{label33(extra33,"Setări",24,Color.WHITE);label33(extra33,"Metal Prices 3.3 · GPL-3.0",18,0xFFEAC875);label33(extra33,"Date locale · Temă AMOLED",16,Color.WHITE);}
 label33(extra33,"Metal Prices · GPL-3.0",12,0xFF888888);
 }
 void edit33(boolean alert){
 LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(16),dp(12),dp(16),dp(12));android.widget.Spinner m=new android.widget.Spinner(this);m.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,metals));c.addView(m);
 EditText first=new EditText(this);first.setInputType(8194);first.setHint(alert?"Prag RON/g":"Greutate (g)");c.addView(first);
 EditText purity=new EditText(this),cost=new EditText(this);android.widget.Switch above=new android.widget.Switch(this);above.setText("Peste prag (oprit = sub prag)");above.setChecked(true);
 if(alert)c.addView(above);else{purity.setInputType(8194);purity.setText("1000");purity.setHint("Puritate ‰");c.addView(purity);cost.setInputType(8194);cost.setHint("Cost total RON");c.addView(cost);}
 AlertDialog d=new ThemedBuilder(this).setTitle(alert?"Alertă nouă":"Adaugă achiziție").setView(c).setPositiveButton("Salvează",null).setNegativeButton("Anulează",null).show();
 d.getButton(-1).setOnClickListener(v->{try{double f=Double.parseDouble(first.getText().toString().replace(',','.'));if(!Double.isFinite(f)||f<=0)throw new Exception();org.json.JSONObject x=new org.json.JSONObject().put("m",m.getSelectedItemPosition());if(alert)x.put("v",f).put("above",above.isChecked()).put("on",true);else{double pp=Double.parseDouble(purity.getText().toString().replace(',','.')),cc=Double.parseDouble(cost.getText().toString().replace(',','.'));if(!Double.isFinite(pp)||!Double.isFinite(cc)||pp<=0||pp>1000||cc<0)throw new Exception();x.put("g",f).put("p",pp).put("cost",cc);}String id=alert?"alerts33":"hold33";org.json.JSONArray a=list33(id);a.put(x);save33(id,a);d.dismiss();if(alert&&android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},33);show33(alert?2:1);}catch(Exception e){first.setError("Verifică valorile");}});
 }
 void checkAlerts33(){
 if(!"RON".equals(currency))return;
 org.json.JSONArray a=list33("alerts33");for(int i=0;i<a.length();i++){try{org.json.JSONObject x=a.getJSONObject(i);if(!x.optBoolean("on"))continue;double q=quote33(x.optInt("m"));if(!Double.isFinite(q))continue;boolean hit=x.optBoolean("above")?q>=x.optDouble("v"):q<=x.optDouble("v");if(hit&&!x.optBoolean("fired")){
 android.app.NotificationManager nm=(android.app.NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(android.os.Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new android.app.NotificationChannel("prices33","Alerte de preț",android.app.NotificationManager.IMPORTANCE_DEFAULT));
 if(android.os.Build.VERSION.SDK_INT<33||checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED){android.app.Notification.Builder b=android.os.Build.VERSION.SDK_INT>=26?new android.app.Notification.Builder(this,"prices33"):new android.app.Notification.Builder(this);nm.notify(3300+i,b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(metals[x.optInt("m")]+" · Prag atins").setContentText(money33(q)+"/g").setAutoCancel(true).build());x.put("fired",true);}
 }else if(!hit)x.put("fired",false);}catch(Exception ignored){}}save33("alerts33",a);
 }
    int miniPeriod=7;'''.replace('\\\\n','\\n'))
t=t.replace('recordWeekly(source,base,result);','recordWeekly(source,base,result);runOnUiThread(()->checkAlerts33());')
s.write_text(t)
m=p/"src/main/AndroidManifest.xml"
m.write_text(m.read_text().replace('<application','<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>\\n<application',1).replace('"/>\\n<application','"/>\\n<application'.replace('\\n','\n')))
