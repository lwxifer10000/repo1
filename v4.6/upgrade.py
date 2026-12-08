from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 37; versionName '4.6'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
def method(name,body):
 global t
 a=t.index(name); b=t.index('{',a); i=b+1; depth=1
 while depth:
  if t[i]=='{':depth+=1
  if t[i]=='}':depth-=1
  i+=1
 t=t[:a]+body+t[i:]
# Static common branding; keep lock animation.
t=t.replace('float phase=(float)(.5+.5*Math.sin(android.os.SystemClock.uptimeMillis()*Math.PI/1500));','float phase=large?(float)(.5+.5*Math.sin(android.os.SystemClock.uptimeMillis()*Math.PI/1500)):.5f;').replace('if(isShown())postInvalidateDelayed(40);','if(large&&isShown())postInvalidateDelayed(40);')
# Put common header outside all scroll containers.
a=t.index('android.view.View oldBrand=home33.findViewWithTag("brand43");')
b=t.index('shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));',a)+len('shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));')
t=t[:a]+'''android.view.View oldBrand=home33.findViewWithTag("brand43");if(oldBrand!=null&&oldBrand.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)oldBrand.getParent()).removeView(oldBrand);header35(shell33);shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));'''+t[b:]
t=t.replace('if(shell33.getChildCount()>2)shell33.removeViewAt(1);','if(shell33.getChildCount()>3)shell33.removeViewAt(2);').replace('shell33.addView(sc,1,','shell33.addView(sc,2,').replace('header35(extra33);','')
method('void nav38(boolean show)','void nav38(boolean show){if(nav33!=null){hidden38=false;nav33.animate().cancel();nav33.setTranslationY(0);nav33.setVisibility(android.view.View.VISIBLE);}}')
method('void watch38(android.view.View v)','void watch38(android.view.View v){}')
t=t.replace('nav33.setBackground(bar);','nav33.setBackgroundColor(Color.BLACK);').replace('navParams.setMargins(dp(10),0,dp(10),0);','navParams.setMargins(0,0,0,0);')
t=t.replace('p.setColor(tab33==k?0xFFEAC875:0xFF96999F);','p.setColor(0xFFEAC875);').replace('label.setTextColor(i==tab?0xFFEAC875:0xFF96999F);','label.setTextColor(0xFFEAC875);').replace('icon.invalidate();','icon.invalidate();if(i==tab){icon.setScaleX(.82f);icon.setScaleY(.82f);icon.animate().scaleX(1f).scaleY(1f).setDuration(220).start();}')
# Screenshot setting independent of authentication.
t=t.replace('getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);shield40.setBackgroundColor','shield40.setBackgroundColor').replace('if(on)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);','')
t=t.replace('super.onStart();gate40();','super.onStart();if(prefs!=null)privacy38();gate40();')
method('boolean offline45()','boolean offline45(){return false;}')
method('void settings45()','void settings45(){}')
method('void settings39()',r'''void settings39(){label33(extra33,tr36("Setări","Settings"),24,Color.WHITE);
 LinearLayout sources=card33(extra33,0xFFEAC875);label33(sources,tr36("Surse de cotații","Quote sources"),19,0xFFEAC875);android.widget.Switch auto=new android.widget.Switch(this);auto.setText(tr36("Schimbare automată a sursei","Automatic source fallback"));auto.setChecked(prefs.getBoolean("auto44",true));sources.addView(auto);auto.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("auto44",on).apply());
 LinearLayout lang=card33(extra33,0xFFEAC875);label33(lang,tr36("Limba aplicației","App language"),19,0xFFEAC875);row46(lang,new String[]{"Română","English"},new Runnable[]{()->language39("ro"),()->language39("en")});
 LinearLayout sec=card33(extra33,0xFFEAC875);label33(sec,tr36("Securitate","Security"),19,0xFFEAC875);android.widget.Switch lock=new android.widget.Switch(this);lock.setText(tr36("Autentificare biometrică sau PIN","Biometric or PIN authentication"));lock.setChecked(prefs.getBoolean("lock40",false));sec.addView(lock);lock.setOnCheckedChangeListener((b,on)->{if(changing40)return;authenticate40(()->prefs.edit().putBoolean("lock40",on).apply(),()->{changing40=true;lock.setChecked(!on);changing40=false;});});android.widget.Switch privacy=new android.widget.Switch(this);privacy.setText(tr36("Blochează capturile de ecran","Block screenshots"));privacy.setChecked(prefs.getBoolean("privacy38",false));sec.addView(privacy);privacy.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("privacy38",on).apply();privacy38();});
 LinearLayout data=card33(extra33,0xFFEAC875);label33(data,tr36("Date și backup","Data and backup"),19,0xFFEAC875);button33(data,tr36("Backup local","Local backup"),()->export36(false));button33(data,tr36("Restaurare date","Restore data"),()->restore36());button33(data,"Import CSV",()->pick45(451,"text/*"));button33(data,"Export CSV",()->export36(true));button33(data,"Export PDF",()->pdf38());button33(data,tr36("Raport anual PDF","Annual PDF report"),()->annual45());button33(data,tr36("Verifică actualizările GitHub","Check GitHub updates"),()->checkUpdate45(true));}''')
t=t.replace('if(tab==0)applyCustom45();','if(tab==0){for(int i=0;i<4;i++)if(rows[i]!=null)rows[i].setVisibility(android.view.View.VISIBLE);}')
# Portfolio currency display, retain RON storage and alert thresholds.
for name in ['stats45','calendar45','simulate45','sales38','writeAnnual45','writePdf38']:
 a=t.index('void '+name+'(');b=t.index('{',a);i=b+1;depth=1
 while depth:
  if t[i]=='{':depth+=1
  if t[i]=='}':depth-=1
  i+=1
 part=t[a:i].replace('money33(','moneyPortfolio42(')
 t=t[:a]+part+t[i:]
t=t.replace('portfolioTools45();if(prefs.getBoolean','portfolio42=prefs.getString("portfolio42","RON");portfolioTools45();if(prefs.getBoolean')
t=t.replace('void sell38(int index){EditText price=new EditText(this);price.setHint("Încasare netă RON");','void sell38(int index){EditText price=new EditText(this);price.setHint(tr36("Încasare netă ","Net proceeds ")+portfolio42);')
t=t.replace('if(!Double.isFinite(v)||v<0)return;org.json.JSONArray a=list33("hold33"),sales=', 'double fx=fx42(portfolio42);if(!Double.isFinite(v)||v<0||!Double.isFinite(fx)||fx<=0)return;v/=fx;org.json.JSONArray a=list33("hold33"),sales=')
method('void portfolioTools45()',r'''void portfolioTools45(){LinearLayout c=card33(extra33,0xFFEAC875);boolean hidden=prefs.getBoolean("hide45",false);button33(c,hidden?tr36("◉ Arată portofoliul","◉ Show portfolio"):tr36("◉ Ascunde portofoliul","◉ Hide portfolio"),()->{prefs.edit().putBoolean("hide45",!hidden).apply();show33(1);});if(hidden)return;LinearLayout body=section46(c,"tools",tr36("Instrumente","Tools"));row46(body,new String[]{tr36("Inventar","Inventory"),tr36("Calendar","Calendar")},new Runnable[]{()->inventory45(),()->calendar45()});row46(body,new String[]{tr36("Statistici","Statistics"),tr36("Vânzare","Sale")},new Runnable[]{()->stats45(),()->simulate45(false)});button33(body,tr36("Scenarii de preț","Price scenarios"),()->simulate45(true));}''')
# Collapsible holding cards, preserve stable id across edits where possible.
t=t.replace('LinearLayout c=card33(extra33,rows[m].getCurrentTextColor());label33(c,metals[m],21,rows[m].getCurrentTextColor());','LinearLayout outer=card33(extra33,rows[m].getCurrentTextColor());LinearLayout c=section46(outer,"holding:"+x.optString("serial")+":"+x.optString("date")+":"+index,metals[m]);',1)
t=t.replace('    int miniPeriod=7;',r''' void row46(LinearLayout parent,String[] labels,Runnable[] actions){LinearLayout row=new LinearLayout(this);parent.addView(row);for(int i=0;i<labels.length;i++){Button b=button33(row,labels[i],actions[i]);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));b.setLayoutParams(lp);b.setTextSize(13);b.setGravity(android.view.Gravity.CENTER);}}
 LinearLayout section46(LinearLayout parent,String key,String title){boolean open=prefs.getBoolean("section46:"+key,true);LinearLayout body=new LinearLayout(this);body.setOrientation(1);Button toggle=button33(parent,title+(open?"  ▴":"  ▾"),()->{});parent.addView(body);body.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);toggle.setOnClickListener(v->{boolean next=body.getVisibility()!=android.view.View.VISIBLE;body.setVisibility(next?android.view.View.VISIBLE:android.view.View.GONE);toggle.setText(title+(next?"  ▴":"  ▾"));prefs.edit().putBoolean("section46:"+key,next).apply();});return body;}
 void modern46(android.view.View v){if(v instanceof EditText||v instanceof android.widget.Spinner){android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF171717);bg.setCornerRadius(dp(12));bg.setStroke(dp(1),0xFF655334);v.setBackground(bg);v.setPadding(dp(12),dp(12),dp(12),dp(12));if(v instanceof EditText){((EditText)v).setTextColor(Color.WHITE);((EditText)v).setHintTextColor(0xFFAAAAAA);}}if(v instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)v;for(int i=0;i<group.getChildCount();i++)modern46(group.getChildAt(i));}}
    int miniPeriod=7;''')
t=t.replace('new ThemedBuilder(this).setTitle("Alertă nouă").setView(c)','new ThemedBuilder(this).setTitle("Alertă nouă").setView(c)') 
t=t.replace('AlertDialog d=new ThemedBuilder(this).setTitle(alert?','modern46(c);AlertDialog d=new ThemedBuilder(this).setTitle(alert?')
t=t.replace('c.addView(above);new ThemedBuilder(this).setTitle("Alertă nouă")','c.addView(above);modern46(c);new ThemedBuilder(this).setTitle("Alertă nouă")')
s.write_text(t)
res=p/"src/main/res"
d=res/"drawable"
(d/"brand46_foreground.xml").write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><group android:pivotX="54" android:pivotY="54" android:scaleX=".70" android:scaleY=".70"><path android:fillColor="#14120D" android:strokeColor="#EAC875" android:strokeWidth="2" android:pathData="M54,15L88,34L88,74L54,93L20,74L20,34Z"/><path android:fillColor="#EAC875" android:pathData="M31,69L38,41L54,56L70,41L77,69L66,69L63,55L54,66L45,55L42,69Z"/></group></vector>''')
mip=res/"mipmap-anydpi-v26"
mip.mkdir(parents=True,exist_ok=True)
(mip/"brand46.xml").write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@android:color/black"/><foreground android:drawable="@drawable/brand46_foreground"/></adaptive-icon>''')
legacy=res/"mipmap-anydpi"
legacy.mkdir(parents=True,exist_ok=True)
(legacy/"brand46.xml").write_text((d/"brand45.xml").read_text())
m=p/"src/main/AndroidManifest.xml"
m.write_text(m.read_text().replace("@drawable/brand45","@mipmap/brand46"))
