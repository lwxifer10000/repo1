from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 59; versionName '6.8-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
anchor='LinearLayout diamond=details[0];'
assert anchor in t
t=t.replace(anchor,'''gemMarket68(details[1],details[2]);
 '''+anchor)
t=t.replace('"https://caratatlas.com/api"}','"https://caratatlas.com/api","https://www.gemfieldsgroup.com/"}')
a=t.rfind('}')
t=t[:a]+''' void gemMarket68(LinearLayout ruby,LinearLayout emerald){
 TextView r=label33(ruby,"",14,0xFFF05B70),e=label33(emerald,"",14,0xFF42CF91);
 Runnable render=()->{try{org.json.JSONObject j=new org.json.JSONObject(prefs.getString("gemMarket68","{}"));String[] keys={"ruby","emerald","emeraldCommercial"};String[] names={tr36("Calitate mixtă","Mixed quality"),tr36("Calitate superioară","Higher quality"),tr36("Calitate comercială","Commercial quality")};String[] lines=new String[3];for(int i=0;i<3;i++){org.json.JSONObject x=j.getJSONObject(keys[i]);double usd=x.getDouble("usd");if(!Double.isFinite(usd)||usd<=0)throw new Exception();lines[i]=names[i]+": "+String.format(java.util.Locale.US,"%.2f USD/ct",usd)+" · "+x.getString("date");}String title=tr36("Gemfields · Licitații de pietre brute (nu evaluare individuală)","Gemfields · Rough stone auctions (not individual appraisal)");r.setText(title+"\\\\n"+lines[0]);e.setText(title+"\\\\n"+lines[1]+"\\\\n"+lines[2]);}catch(Exception ex){r.setText(tr36("Date Gemfields indisponibile","Gemfields data unavailable"));e.setText(r.getText());}};
 Runnable refresh=()->new Thread(()->{try{org.json.JSONObject j=Quotes.get("https://raw.githubusercontent.com/lwxifer10000/repo1/main/data/gemfields.json");for(String k:new String[]{"ruby","emerald","emeraldCommercial"}){org.json.JSONObject x=j.getJSONObject(k);double n=x.getDouble("usd");if(!Double.isFinite(n)||n<=0||!x.getString("date").matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new Exception();}prefs.edit().putString("gemMarket68",j.toString()).putLong("gemMarketTime68",System.currentTimeMillis()).apply();runOnUiThread(render);}catch(Exception ex){runOnUiThread(()->android.widget.Toast.makeText(this,tr36("Actualizare indisponibilă; datele salvate sunt păstrate.","Refresh unavailable; saved data retained."),android.widget.Toast.LENGTH_SHORT).show());}}).start();
 button33(ruby,tr36("Actualizează Gemfields","Refresh Gemfields"),refresh);button33(emerald,tr36("Actualizează Gemfields","Refresh Gemfields"),refresh);render.run();if(System.currentTimeMillis()-prefs.getLong("gemMarketTime68",0)>86400000L)refresh.run();
 }
'''+t[a:]
s.write_text(t)
