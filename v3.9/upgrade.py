from pathlib import Path
import re,ast
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 29; versionName '3.8'","versionCode 30; versionName '3.9'"))
j=p/"src/main/java/ro/spotpatru"
s=j/"Spot.java"
t=s.read_text()
t=t.replace('for(int i=0;i<3;i++){final int k=i;LinearLayout item','for(int i=0;i<4;i++){final int k=i;LinearLayout item').replace('tab33=tab;for(int i=0;i<3;i++)','tab33=tab;for(int i=0;i<4;i++)')
t=t.replace('new String[]{(true?"Cotații":"Quotes"),(true?"Portofoliu":"Portfolio"),(true?"Alerte":"Alerts")}','new String[]{(true?"Cotații":"Quotes"),(true?"Portofoliu":"Portfolio"),(true?"Alerte":"Alerts"),(true?"Setări":"Settings")}')
t=t.replace('}else{path.moveTo(4,17);','}else if(k==3){c.drawCircle(12,12,7,p);c.drawCircle(12,12,3,p);for(int z=0;z<8;z++){double a=z*Math.PI/4;c.drawLine((float)(12+7*Math.cos(a)),(float)(12+7*Math.sin(a)),(float)(12+10*Math.cos(a)),(float)(12+10*Math.sin(a)),p);}}else{path.moveTo(4,17);')
t=t.replace('header35(extra33);','header35(extra33);if(tab==3){settings39();return;}')
t=t.replace('    int miniPeriod=7;', ''' void settings39(){label33(extra33,tr36("Setări","Settings"),24,Color.WHITE);LinearLayout lang=card33(extra33,0xFFEAC875);label33(lang,tr36("Limba aplicației","App language"),19,0xFFEAC875);button33(lang,"Română",()->language39("ro"));button33(lang,"English",()->language39("en"));LinearLayout security=card33(extra33,0xFFEAC875);label33(security,tr36("Securitate","Security"),19,0xFFEAC875);android.widget.Switch privacy=new android.widget.Switch(this);privacy.setText(tr36("Blochează capturile de ecran","Block screenshots"));privacy.setChecked(prefs.getBoolean("privacy38",false));security.addView(privacy);privacy.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("privacy38",on).apply();privacy38();});LinearLayout data=card33(extra33,0xFFEAC875);label33(data,tr36("Date și backup","Data and backup"),19,0xFFEAC875);button33(data,tr36("Backup local","Local backup"),()->export36(false));button33(data,tr36("Restaurare date","Restore data"),()->restore36());button33(data,"Export CSV",()->export36(true));button33(data,"Export PDF",()->pdf38());button33(data,tr36("Verifică actualizările GitHub","Check GitHub updates"),()->startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/lwxifer10000/repo1/releases/latest"))));label33(extra33,"Metal Prices 3.9 · GPL-3.0",14,0xFFAAAAAA);}
 void language39(String language){getSharedPreferences("language39",0).edit().putString("lang",language).commit();java.util.Locale.setDefault(new java.util.Locale(language));recreate();}
 @Override protected void attachBaseContext(android.content.Context base){String language=base.getSharedPreferences("language39",0).getString("lang","ro");java.util.Locale locale=new java.util.Locale(language);java.util.Locale.setDefault(locale);android.content.res.Configuration config=new android.content.res.Configuration(base.getResources().getConfiguration());config.setLocale(locale);super.attachBaseContext(base.createConfigurationContext(config));}
    int miniPeriod=7;''')
s.write_text(t)
for f in [s,j/"History.java"]:
 src=f.read_text()
 src=re.sub(r'\(true\?(?=")', '(java.util.Locale.getDefault().getLanguage().equals("ro")?',src)
 src=src.replace('return true?ro:en;', 'return java.util.Locale.getDefault().getLanguage().equals("ro")?ro:en;')
 f.write_text(src)
h=j/"History.java"
src=h.read_text()
if 'void attachBaseContext(' not in src:
 src=re.sub(r'(class History[^{]*\{)',r'\1\n @Override protected void attachBaseContext(android.content.Context base){String language=base.getSharedPreferences("language39",0).getString("lang","ro");java.util.Locale locale=new java.util.Locale(language);java.util.Locale.setDefault(locale);android.content.res.Configuration config=new android.content.res.Configuration(base.getResources().getConfiguration());config.setLocale(locale);super.attachBaseContext(base.createConfigurationContext(config));}',src,count=1)
h.write_text(src)
