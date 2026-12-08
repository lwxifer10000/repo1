from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 25; versionName '3.4'","versionCode 26; versionName '3.5'"))
j=p/"src/main/java/ro/spotpatru"
s=j/"Spot.java"
t=s.read_text()
t=t.replace('label33(extra33,"⚡ METAL PRICES",23,0xFFEAC875);','header35(extra33);')
t=t.replace('    int miniPeriod=7;', ''' void header35(LinearLayout parent){
 LinearLayout header=new LinearLayout(this);header.setOrientation(0);header.setGravity(android.view.Gravity.CENTER);header.setPadding(dp(4),dp(10),dp(4),dp(10));parent.addView(header,new LinearLayout.LayoutParams(-1,-2));
 header.addView(bolt(false),new LinearLayout.LayoutParams(dp(28),dp(34)));
 TextView title=new TextView(this);title.setText("METAL PRICES");title.setLetterSpacing(.15f);title.setTextSize(20);title.setGravity(android.view.Gravity.CENTER);title.setSingleLine(true);title.setTextColor(0xFFEAC875);header.addView(title,new LinearLayout.LayoutParams(-2,-2));
 header.addView(bolt(true),new LinearLayout.LayoutParams(dp(28),dp(34)));
 title.postDelayed(new Runnable(){int i=0;public void run(){if(isFinishing()||isDestroyed()||!title.isAttachedToWindow())return;title.setTextColor(rows[i++%4].getCurrentTextColor());title.setAlpha(.45f);title.animate().alpha(1f).setDuration(350).start();title.postDelayed(this,1000);}},1000);
 }
 void alertCard35(LinearLayout c,int m,org.json.JSONObject x){
 int color=rows[m].getCurrentTextColor();double q=quote33(m),target=x.optDouble("v");boolean above=x.optBoolean("above");
 label33(c,new String[]{"Au","Ag","Pd","Pt"}[m]+" · "+metals[m],23,color);
 label33(c,above?"Alertă de creștere":"Alertă de scădere",14,0xFFAAAAAA);
 LinearLayout pair=new LinearLayout(this);c.addView(pair);for(int i=0;i<2;i++){LinearLayout cell=new LinearLayout(this);cell.setOrientation(1);pair.addView(cell,new LinearLayout.LayoutParams(0,-2,1));label33(cell,i==0?"Preț actual":"Prag stabilit",13,0xFFAAAAAA);label33(cell,money33(i==0?q:target)+"/g",18,i==0?color:Color.WHITE);}
 if(Double.isFinite(q)&&q>0&&target>0){boolean hit=above?q>=target:q<=target;android.widget.ProgressBar bar=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress(hit?1000:(int)(1000*(above?q/target:target/q)));bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));c.addView(bar,new LinearLayout.LayoutParams(-1,dp(8)));label33(c,hit?"Prag atins":money33(Math.abs(q-target))+"/g până la prag",14,hit?0xFF46E58D:0xFFAAAAAA);}
 }
    int miniPeriod=7;''')
a=t.index('label33(c,metals[m],21,rows[m].getCurrentTextColor());',t.index('}else if(tab==2)'))
b=t.index('android.widget.Switch sw=',a)
t=t[:a]+'alertCard35(c,m,x);'+t[b:]
t=t.replace('b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(metals[x.optInt("m")]+" · Prag atins").setContentText(money33(q)+"/g").setAutoCancel(true).build()', '''b.setSmallIcon(android.R.drawable.ic_dialog_info).setColor(rows[x.optInt("m")].getCurrentTextColor()).setContentTitle(new String[]{"Au","Ag","Pd","Pt"}[x.optInt("m")]+" · "+metals[x.optInt("m")]+" · Prag atins").setContentText(money33(q)+"/g").setStyle(new android.app.Notification.BigTextStyle().bigText(money33(q)+"/g · "+(x.optBoolean("above")?"Prag superior depășit":"Sub pragul stabilit")+"\\\\nPrag: "+money33(x.optDouble("v"))+"/g")).setContentIntent(android.app.PendingIntent.getActivity(this,3300+i,new android.content.Intent(this,Spot.class),android.app.PendingIntent.FLAG_UPDATE_CURRENT|android.app.PendingIntent.FLAG_IMMUTABLE)).setAutoCancel(true).build()'''.replace('\\\\n','\\n'))
s.write_text(t)
# Localize Java UI literals, preserving protocol keys and identifiers.
pairs={"Cotații":"Quotes","Portofoliu":"Portfolio","Alerte":"Alerts","Aur":"Gold","Argint":"Silver","Paladiu":"Palladium","Platină":"Platinum","Portofoliul meu":"My portfolio","Valoare totală actuală":"Current total value","Capital investit":"Invested capital","Profit / pierdere":"Profit / loss","Achiziție":"Purchase","Valoare":"Value","Șterge":"Delete","Adaugă metal":"Add metal","Alerte de preț":"Price alerts","Alertă de creștere":"Price increase alert","Alertă de scădere":"Price decrease alert","Preț actual":"Current price","Prag stabilit":"Target price","Prag atins":"Target reached","până la prag":"to target","Activă":"Active","Adaugă alertă":"Add alert","Alertă nouă":"New alert","Adaugă achiziție":"Add purchase","Greutate":"Weight","Puritate":"Purity","Cost total":"Total cost","Salvează":"Save","Anulează":"Cancel","Verifică valorile":"Check values","Indisponibil":"Unavailable","Prag superior depășit":"Upper target exceeded","Sub pragul stabilit":"Below target","Prag":"Target","Peste":"Above","Sub":"Below","Verificare la actualizarea cotațiilor în aplicație.":"Checked when quotes refresh in the app.","Metal · Greutate în grame":"Metal · Weight in grams","Cantitatea în grame":"Weight in grams","Sursă cotații":"Quote source","Configurează cheia API":"Configure API key","Configurează cheia sursei":"Configure source key","Folosește cheia existentă":"Use existing key","Conectat":"Connected","Actualizat":"Updated","Istoric indisponibil":"History unavailable","Istoric":"History","Minim":"Minimum","Maxim":"Maximum","sesiuni":"sessions","Monedă":"Currency","Eroare":"Error","Reîncearcă":"Retry","Închide":"Close","Zile":"Days","Săptămână":"Week","Lună":"Month","An":"Year","Astăzi":"Today","Date indisponibile":"Data unavailable","Sursă":"Source","Actualizare":"Refresh","Setări":"Settings"}
import json
for f in j.glob("*.java"):
 if f.name not in ("Spot.java","History.java"):continue
 src=f.read_text()
 def localize(m):
  literal=m.group(0)
  if not any(ch.isalpha() for ch in literal):return literal
  inner=literal[1:-1]
  translated=inner
  for ro,en in sorted(pairs.items(),key=lambda x:-len(x[0])):
   translated=re.sub(r'(?<![\w])'+re.escape(ro)+r'(?![\w])',lambda _:en,translated)
  if translated==inner:return literal
  # Skip literals used as switch cases or constant declarations.
  if re.search(r'\bcase\s*$',src[max(0,m.start()-20):m.start()]):return literal
  return '(java.util.Locale.getDefault().getLanguage().equals("ro")?'+literal+':"'+translated+'")'
 src=re.sub(r'"(?:\\.|[^"\\])*"',localize,src)
 f.write_text(src)
