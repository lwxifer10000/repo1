from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 23; versionName '3.2'","versionCode 24; versionName '3.3'"))
j=p/"src/main/java/ro/spotpatru"
h=j/"History.java"
t=h.read_text().replace('String currency="USD"','String currency="RON"').replace('fx.setText("USD ▾")','fx.setText("RON ▾")')
h.write_text(t)
s=j/"Spot.java"
t=s.read_text().replace(',"GoldAPI.dev","GoldPrice.dev"','').replace('Math.min(5,prefs.getInt("provider",0))','Math.min(3,prefs.getInt("provider",0))').replace('new String[6]','new String[4]')
t=t.replace('parent.addView(footer32);','parent.addView(footer32);new Dashboard33(this,parent).attach();')
t=t.replace('recordWeekly(source,base,result);','recordWeekly(source,base,result);Dashboard33.check(this,base,result);')
s.write_text(t)
(j/"Dashboard33.java").write_text(r'''package ro.spotpatru;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
class Dashboard33 {
 final Spot a; final LinearLayout page; LinearLayout shell,extra,nav; View quotes; int tab;
 final String[] names={"Aur","Argint","Paladiu","Platină"};
 final int[] colors={0xFFEAC875,0xFFCFD4DC,0xFFA3C5B9,0xFFC5B9D8};
 Dashboard33(Spot a,LinearLayout page){this.a=a;this.page=page;}
 int dp(int n){return a.dp(n);}
 GradientDrawable bg(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(20));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 TextView text(LinearLayout p,String s,int size,int color){TextView v=new TextView(a);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(8),dp(8),dp(8),dp(8));p.addView(v);return v;}
 Button button(LinearLayout p,String s,Runnable r){Button b=new Button(a);b.setText(s);p.addView(b);a.styleButtons(b);b.setOnClickListener(v->r.run());return b;}
 void attach(){
 quotes=page;while(quotes.getParent() instanceof View && !(quotes instanceof ScrollView))quotes=(View)quotes.getParent();
 if(!(quotes instanceof ScrollView)||!(quotes.getParent() instanceof android.view.ViewGroup))return;
 android.view.ViewGroup old=(android.view.ViewGroup)quotes.getParent();old.removeView(quotes);
 shell=new LinearLayout(a);shell.setOrientation(1);shell.setBackgroundColor(Color.BLACK);old.addView(shell,new android.view.ViewGroup.LayoutParams(-1,-1));
 shell.addView(quotes,new LinearLayout.LayoutParams(-1,0,1));
 ScrollView scroll=new ScrollView(a);extra=new LinearLayout(a);extra.setOrientation(1);extra.setPadding(dp(12),dp(12),dp(12),dp(12));scroll.addView(extra);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));scroll.setVisibility(View.GONE);
 nav=new LinearLayout(a);nav.setBackgroundColor(0xFF15171C);shell.addView(nav,new LinearLayout.LayoutParams(-1,dp(72)));
 String[] labels={"▥\nCotații","▣\nPortofoliu","♧\nAlerte","⚙\nSetări"};
 for(int i=0;i<4;i++){final int k=i;TextView v=new TextView(a);v.setText(labels[i]);v.setTextSize(13);v.setGravity(Gravity.CENTER);nav.addView(v,new LinearLayout.LayoutParams(0,-1,1));v.setOnClickListener(w->{tab=k;render();});}
 render();
 }
 JSONArray load(String key){try{return new JSONArray(a.prefs.getString(key,"[]"));}catch(Exception e){return new JSONArray();}}
 void save(String key,JSONArray data){a.prefs.edit().putString(key,data.toString()).apply();}
 void remove(String key,int index){JSONArray data=load(key);data.remove(index);save(key,data);render();}
 String fmt(double v){return Double.isFinite(v)?String.format(new java.util.Locale("ro","RO"),"%,.2f",v):"—";}
 double quote(int m,String currency){try{return new JSONObject(a.prefs.getString("p"+a.provider+currency,"{}")).getJSONObject("rates").getDouble(Spot.codes[m].equals("")?"":currency+Spot.codes[m])/31.1034768;}catch(Exception e){return Double.NaN;}}
 LinearLayout card(int color){LinearLayout c=new LinearLayout(a);c.setOrientation(1);c.setPadding(dp(8),dp(8),dp(8),dp(8));c.setBackground(bg(0xFF121315,color));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));extra.addView(c,lp);return c;}
 void render(){
 quotes.setVisibility(tab==0?View.VISIBLE:View.GONE);((View)extra.getParent()).setVisibility(tab==0?View.GONE:View.VISIBLE);
 for(int i=0;i<4;i++){TextView v=(TextView)nav.getChildAt(i);v.setTextColor(i==tab?colors[0]:0xFFAAAAAA);v.setBackground(bg(i==tab?0xFF40351F:0xFF15171C,0));}
 if(tab==0)return;extra.removeAllViews();text(extra,"⚡ METAL PRICES",23,colors[0]);
 if(tab==1){text(extra,"Portofoliul meu",24,Color.WHITE);JSONArray data=load("portfolio33");double total=0,cost=0;boolean complete=true;
 for(int i=0;i<data.length();i++){JSONObject o=data.optJSONObject(i);double q=quote(o.optInt("m"),"RON");if(!Double.isFinite(q))complete=false;else total+=q*o.optDouble("g")*o.optDouble("p")/1000;cost+=o.optDouble("cost");}
 LinearLayout summary=card(colors[0]);text(summary,"Valoare totală actuală",15,0xFFAAAAAA);text(summary,complete?fmt(total)+" RON":"Cotații RON indisponibile",26,colors[0]);text(summary,"Capital investit: "+fmt(cost)+" RON",16,Color.WHITE);if(complete)text(summary,"Profit / pierdere: "+fmt(total-cost)+" RON",18,total>=cost?0xFF46E58D:0xFFFF626D);
 for(int i=0;i<data.length();i++){final int index=i;JSONObject o=data.optJSONObject(i);int m=o.optInt("m");LinearLayout c=card(colors[m]);text(c,names[m],20,colors[m]);text(c,o.optDouble("g")+" g · "+o.optDouble("p")+"‰",16,Color.WHITE);text(c,"Cost: "+fmt(o.optDouble("cost"))+" RON",15,Color.WHITE);double val=quote(m,"RON")*o.optDouble("g")*o.optDouble("p")/1000;text(c,"Valoare: "+fmt(val)+" RON",18,colors[m]);text(c,"Profit / pierdere: "+fmt(val-o.optDouble("cost"))+" RON",15,Color.WHITE);button(c,"Șterge",()->new AlertDialog.Builder(a).setMessage("Ștergi achiziția?").setPositiveButton("Da",(d,k)->remove("portfolio33",index)).setNegativeButton("Nu",null).show());}
 button(extra,"+ Adaugă metal",()->form(false));
 }else if(tab==2){text(extra,"Alerte de preț",24,Color.WHITE);JSONArray data=load("alerts33");for(int i=0;i<data.length();i++){final int index=i;JSONObject o=data.optJSONObject(i);int m=o.optInt("m");LinearLayout c=card(colors[m]);text(c,names[m],20,colors[m]);text(c,(o.optBoolean("above")?"Peste ":"Sub ")+fmt(o.optDouble("target"))+" RON/g",20,colors[m]);text(c,"Preț actual: "+fmt(quote(m,"RON"))+" RON/g",15,Color.WHITE);Switch sw=new Switch(a);sw.setText("Activă");sw.setTextColor(Color.WHITE);sw.setChecked(o.optBoolean("on"));c.addView(sw);sw.setOnCheckedChangeListener((b,on)->{try{o.put("on",on);o.put("sent",false);save("alerts33",data);}catch(Exception ignored){}});button(c,"Șterge",()->remove("alerts33",index));}button(extra,"+ Adaugă alertă",()->form(true));text(extra,"Verificare la actualizarea cotațiilor RON. Fără notificări garantate când aplicația este închisă.",13,0xFFAAAAAA);
 }else{text(extra,"Setări",24,Color.WHITE);text(extra,"Temă AMOLED · Date locale",16,Color.WHITE);button(extra,"Permisiune notificări",()->permission(a));text(extra,"Metal Prices 3.3 · GPL-3.0",16,colors[0]);}
 }
 EditText field(LinearLayout p,String hint){EditText e=new EditText(a);e.setHint(hint);e.setInputType(8194);p.addView(e);return e;}
 void form(boolean alert){LinearLayout p=new LinearLayout(a);p.setOrientation(1);p.setPadding(dp(16),dp(8),dp(16),dp(8));Spinner m=new Spinner(a);m.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,names));p.addView(m);Spinner direction=new Spinner(a);EditText g,pu,co;
 if(alert){direction.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"Peste","Sub"}));p.addView(direction);g=field(p,"Prag RON/g");pu=null;co=null;}else{g=field(p,"Greutate (g)");pu=field(p,"Puritate ‰");pu.setText("1000");co=field(p,"Cost total RON");}
 AlertDialog d=new AlertDialog.Builder(a).setTitle(alert?"Alertă nouă":"Achiziție nouă").setView(p).setPositiveButton("Salvează",null).setNegativeButton("Anulează",null).create();d.show();d.getButton(-1).setOnClickListener(v->{try{double w=number(g);if(w<=0)throw new Exception();JSONObject o=new JSONObject().put("m",m.getSelectedItemPosition());String key=alert?"alerts33":"portfolio33";if(alert){o.put("target",w).put("above",direction.getSelectedItemPosition()==0).put("on",true);permission(a);}else{double purity=number(pu),cost=number(co);if(purity<=0||purity>1000||cost<0)throw new Exception();o.put("g",w).put("p",purity).put("cost",cost);}JSONArray data=load(key);data.put(o);save(key,data);d.dismiss();render();}catch(Exception e){g.setError("Verifică valorile");}});}
 double number(EditText e){double n=Double.parseDouble(e.getText().toString().replace(',','.'));if(!Double.isFinite(n))throw new IllegalArgumentException();return n;}
 static void permission(Spot a){if(android.os.Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},33);}
 static void check(Spot a,String base,String raw){if(!base.equals("RON"))return;try{JSONArray data=new JSONArray(a.prefs.getString("alerts33","[]"));JSONObject rates=new JSONObject(raw).getJSONObject("rates");NotificationManager nm=(NotificationManager)a.getSystemService(Context.NOTIFICATION_SERVICE);nm.createNotificationChannel(new NotificationChannel("prices33","Alerte metale",NotificationManager.IMPORTANCE_DEFAULT));for(int i=0;i<data.length();i++){JSONObject o=data.getJSONObject(i);if(!o.optBoolean("on"))continue;double q=rates.optDouble(base+Spot.codes[o.getInt("m")],Double.NaN)/31.1034768;if(!Double.isFinite(q))continue;boolean hit=o.optBoolean("above")?q>=o.getDouble("target"):q<=o.getDouble("target");if(hit&&!o.optBoolean("sent")&& (android.os.Build.VERSION.SDK_INT<33||a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED)){nm.notify(3300+i,new Notification.Builder(a,"prices33").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Metal Prices · Alertă").setContentText(Spot.codes[o.getInt("m")]+" · "+String.format("%.2f RON/g",q)).setAutoCancel(true).build());o.put("sent",true);}else if(!hit)o.put("sent",false);}a.prefs.edit().putString("alerts33",data.toString()).apply();}catch(Exception ignored){}}
}
''')
m=p/"src/main/AndroidManifest.xml"
t=m.read_text().replace("<application",'<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/><application',1)
m.write_text(t)
