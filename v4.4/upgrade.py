from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 35; versionName '4.4'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
# Install logo in a dedicated fixed slot of the quotes tab, independent of legacy header.
t=t.replace('shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));','''android.view.View oldBrand=home33.findViewWithTag("brand43");if(oldBrand!=null&&oldBrand.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)oldBrand.getParent()).removeView(oldBrand);LinearLayout quotes44=new LinearLayout(this);quotes44.setOrientation(1);header35(quotes44);quotes44.addView(home33,new LinearLayout.LayoutParams(-1,0,1));home33=quotes44;shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));''')
t=t.replace('parent.post(()->{ensureBrand43(parent);install33(parent);});','parent.post(()->install33(parent));')
# Keep a reference to the source selector for automatic switching.
t=t.replace('Button source=new Button(this);','Button source=new Button(this);source44=source;')
t=t.replace('void settings39(){','''void settings39(){LinearLayout sources44=card33(extra33,0xFFEAC875);label33(sources44,tr36("Surse de cotații","Quote sources"),19,0xFFEAC875);android.widget.Switch auto44=new android.widget.Switch(this);auto44.setText(tr36("Schimbare automată a sursei","Automatic source fallback"));auto44.setChecked(prefs.getBoolean("auto44",true));sources44.addView(auto44);auto44.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("auto44",on).apply());label33(sources44,tr36("Dacă o sursă nu răspunde, încearcă următoarea disponibilă. Offline se păstrează ultimele prețuri.","If a source fails, try another available provider. Offline, keep the last prices."),13,0xFFAAAAAA);''')
# Cache valid per-metal quotes independently of provider; migrate older cached quotes on read.
t=t.replace('prefs.getString("p"+provider+currency,"{}")','cached44(currency)')
t=t.replace('prefs.getString("p"+provider+"RON","{}")','cached44("RON")')
t=t.replace('recordWeekly(source,base,result);','remember44(base,result);recordWeekly(source,base,result);')
t=t.replace('msg="Sursa "+providers[source]+" indisponibilă.', 'runOnUiThread(()->fallback44(source,base));msg="Sursa "+providers[source]+" indisponibilă.')
t=t.replace('    int miniPeriod=7;', ''' Button source44;
 long fallbackTime44=0;int attempts44=0;
 void fallback44(int failed,String base){if(!prefs.getBoolean("auto44",true)||provider!=failed||!currency.equals(base)||isFinishing())return;long now=System.currentTimeMillis();if(now-fallbackTime44>120000){attempts44=0;}fallbackTime44=now;if(attempts44>=providers.length-1)return;for(int step=1;step<providers.length;step++){int next=(failed+step)%providers.length;if(next!=1&&(next>=keys.length||keys[next]==null||keys[next].isEmpty()))continue;attempts44++;provider=next;prefs.edit().putInt("provider",next).apply();if(source44!=null)source44.setText(providers[next]+" ▾");reset();return;}}
 void remember44(String base,String raw){try{org.json.JSONObject incoming=new org.json.JSONObject(raw).getJSONObject("rates"),saved=new org.json.JSONObject(prefs.getString("last44:"+base,"{}"));boolean any=false;for(String code:codes){double v=incoming.optDouble(base+code);if(Double.isFinite(v)&&v>0){saved.put(base+code,v);any=true;}}if(any)prefs.edit().putString("last44:"+base,saved.toString()).putLong("last44:time:"+base,System.currentTimeMillis()).apply();}catch(Exception ignored){}}
 String cached44(String base){try{org.json.JSONObject merged=new org.json.JSONObject(prefs.getString("last44:"+base,"{}"));for(int step=0;step<providers.length;step++){int n=(provider+step)%providers.length;try{org.json.JSONObject old=new org.json.JSONObject(prefs.getString("p"+n+base,"{}")).getJSONObject("rates");for(String code:codes){double v=old.optDouble(base+code);if(!merged.has(base+code)&&Double.isFinite(v)&&v>0)merged.put(base+code,v);}}catch(Exception ignored){}}return new org.json.JSONObject().put("rates",merged).put("base",base).toString();}catch(Exception e){return "{}";}}
    int miniPeriod=7;''')
t=t.replace('long ok=prefs.getLong(id31,0);','long ok=Math.max(prefs.getLong(id31,0),prefs.getLong("last44:time:"+currency,0));')
t=t.replace('new java.text.SimpleDateFormat("HH:mm",','new java.text.SimpleDateFormat("dd.MM HH:mm",')
s.write_text(t)
