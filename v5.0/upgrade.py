from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 41; versionName '5.0-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
def method(name,fn):
 global t
 a=t.index(name); b=t.index('{',a); depth=1;i=b+1
 while depth:
  if t[i]=='{':depth+=1
  if t[i]=='}':depth-=1
  i+=1
 t=t[:a]+fn(t[a:i])+t[i:]
# Preserve existing RON-normalized legacy alerts; new alerts store native thresholds.
method('void edit36(',lambda x:x.replace('final String[] alertUnit47={"RON"};', 'final String[] alertUnit47={alert&&index>=0?unit50(list33("alerts33").optJSONObject(index)):"RON"};').replace('button33(c,"RON ▾"','button33(c,alertUnit47[0]+" ▾"').replace('unit47.setText(alertUnit47[0]+" ▾");','unit47.setText(alertUnit47[0]+" ▾");firstHint50(c,alertUnit47[0]);').replace('first.setText(String.valueOf(old.optDouble(alert?"v":"g")));','first.setText(String.valueOf(alert?target50(old):old.optDouble("g")));').replace('double fx=fx42(alertUnit47[0]);if(!Double.isFinite(fx)||fx<=0)throw new Exception();x.put("v",f/fx).put("unit47",alertUnit47[0])','x.put("v",f).put("native50",true).put("unit47",alertUnit47[0])').replace('modern46(c);pickers47(c);','form50(c);').replace('modern46(c);AlertDialog','form50(c);AlertDialog').replace('AlertDialog d=new ThemedBuilder','firstHint50(c,alertUnit47[0]);AlertDialog d=new ThemedBuilder') if 'alertUnit47' in x else x)
method('void alertCard35(',lambda x:x.replace('quote33(m)','quote50(m,unit50(x))').replace('x.optDouble("v")','target50(x)').replace('money33(i==0?q:target)','money50(i==0?q:target,unit50(x))').replace('money33(Math.abs(q-target))','money50(Math.abs(q-target),unit50(x))'))
method('void checkAlerts33(',lambda x:x.replace('quote33(x.optInt("m"))','quote50(x.optInt("m"),unit50(x))').replace('x.optDouble("v")','target50(x)').replace('money33(q)','money50(q,unit50(x))').replace('money33(target50(x))','money50(target50(x),unit50(x))'))
method('void editAlert38(',lambda x:x.replace('modern46(c);pickers47(c);','').replace('modern46(c);','').replace('new ThemedBuilder(this).setTitle','form50(c);new ThemedBuilder(this).setTitle',1))
# Match first purity entry regardless of localization wrapper.
a=t.index('final String[][] purityNames32');b=t.index(';',a)
t=t[:a]+'''final String[][] purityNames32={{"1000 ‰","24K","22K","18K","14K","9K"},{"1000 ‰","999","925","800"},{"1000 ‰","999","950","500"},{"1000 ‰","999","950","900","850"}}'''+t[b:]
t=t.replace('    int miniPeriod=7;',r''' String unit50(org.json.JSONObject x){if(x==null)return "RON";String u=x.optString("unit47","RON");return u.equals("EUR")||u.equals("USD")?u:"RON";}
 double target50(org.json.JSONObject x){double v=x.optDouble("v");return x.optBoolean("native50")||unit50(x).equals("RON")?v:v*fx42(unit50(x));}
 double quote50(int m,String unit){try{double q=new org.json.JSONObject(prefs.getString("last44:"+unit,"{}")).optDouble(unit+codes[m])/31.1034768;if(Double.isFinite(q)&&q>0)return q;}catch(Exception ignored){}return quote33(m)*fx42(unit);}
 String money50(double n,String unit){return Double.isFinite(n)?String.format(java.util.Locale.getDefault(),"%.2f %s",n,unit):"—";}
 void firstHint50(LinearLayout c,String unit){for(int i=0;i<c.getChildCount();i++){android.view.View v=c.getChildAt(i);if(v instanceof EditText){((EditText)v).setHint(tr36("Prag ","Target ")+unit+"/g");break;}}}
 void form50(LinearLayout c){c.setPadding(dp(20),dp(12),dp(20),dp(12));modern46(c);pickers47(c);for(int i=0;i<c.getChildCount();i++){android.view.View v=c.getChildAt(i);if(v.getVisibility()==android.view.View.GONE)continue;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));v.setLayoutParams(lp);if(v instanceof Button){v.setMinimumHeight(dp(52));styleButtons((Button)v);}}}
    int miniPeriod=7;''')
# Do not change purchase field hint.
t=t.replace('firstHint50(c,alertUnit47[0]);AlertDialog','if(alert)firstHint50(c,alertUnit47[0]);AlertDialog')
s.write_text(t)
