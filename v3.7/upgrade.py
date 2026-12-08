from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 27; versionName '3.6'","versionCode 28; versionName '3.7'"))
j=p/"src/main/java/ro/spotpatru"
s=j/"Spot.java"
t=s.read_text()
t=t.replace('title.setLetterSpacing(.15f);','title.setLetterSpacing(.15f);title.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);')
t=t.replace('if(index>=0)a.put(index,x);else a.put(x);save33(id,a);','if(!alert){x.put("name",name37.getText().toString()).put("maker",maker37.getText().toString()).put("serial",serial37.getText().toString()).put("date",date37.getText().toString()).put("shop",shop37.getText().toString());}if(index>=0)a.put(index,x);else a.put(x);save33(id,a);')
t=t.replace('if(index>=0){org.json.JSONObject old=list33', '''EditText name37=new EditText(this),maker37=new EditText(this),serial37=new EditText(this),date37=new EditText(this),shop37=new EditText(this);if(!alert){EditText[] fields={name37,maker37,serial37,date37,shop37};String[] hints={"Denumire produs","Producător","Serie","Data achiziției","Magazin"};String[] keys37={"name","maker","serial","date","shop"};org.json.JSONObject old37=index>=0?list33("hold33").optJSONObject(index):null;for(int z=0;z<fields.length;z++){fields[z].setHint(hints[z]);if(old37!=null)fields[z].setText(old37.optString(keys37[z]));c.addView(fields[z]);}}
 if(index>=0){org.json.JSONObject old=list33''')
t=t.replace('setView(c).setPositiveButton','setView(scroll37(c)).setPositiveButton')
t=t.replace('label33(c,x.optDouble("g")+" g · "+x.optDouble("p")+" ‰",16,Color.WHITE);','''if(!x.optString("name").isEmpty())label33(c,x.optString("name"),20,rows[m].getCurrentTextColor());for(String key:new String[]{"maker","serial","date","shop"})if(!x.optString(key).isEmpty())label33(c,x.optString(key),14,Color.WHITE);label33(c,x.optDouble("g")+" g · "+x.optDouble("p")+" ‰",16,Color.WHITE);''')
t=t.replace('if(known&&cost>0)label33(summary,','history37(summary);if(known&&cost>0)label33(summary,')
t=t.replace('recordWeekly(source,base,result);runOnUiThread(()->checkAlerts33());','recordWeekly(source,base,result);runOnUiThread(()->{if("RON".equals(base)&&source==provider)record37();checkAlerts33();});')
t=t.replace('    int miniPeriod=7;', ''' android.widget.ScrollView scroll37(LinearLayout c){android.widget.ScrollView sc=new android.widget.ScrollView(this);sc.addView(c);return sc;}
 void record37(){try{org.json.JSONArray holdings=list33("hold33");if(holdings.length()==0)return;double value=0,cost=0;for(int k=0;k<holdings.length();k++){org.json.JSONObject x=holdings.getJSONObject(k);double q=quote33(x.optInt("m"));if(!Double.isFinite(q)||q<=0)return;value+=q*x.optDouble("g")*x.optDouble("p")/1000;cost+=x.optDouble("cost");}org.json.JSONArray a=list33("history37");long now=System.currentTimeMillis();org.json.JSONObject point=new org.json.JSONObject().put("time",now).put("value",value).put("cost",cost);if(a.length()>0&&now-a.getJSONObject(a.length()-1).optLong("time")<3600000)a.put(a.length()-1,point);else a.put(point);while(a.length()>10000)a.remove(0);save33("history37",a);}catch(Exception ignored){}}
 void history37(LinearLayout parent){label33(parent,"Evoluția portofoliului",18,0xFFEAC875);org.json.JSONArray a=list33("history37");if(a.length()<2){label33(parent,"Istoricul se formează la actualizarea cotațiilor.",14,0xFFAAAAAA);return;}android.view.View chart=new android.view.View(this){protected void onDraw(android.graphics.Canvas canvas){android.graphics.Paint paint=new android.graphics.Paint(3);double min=Double.MAX_VALUE,max=0;for(int k=0;k<a.length();k++){org.json.JSONObject x=a.optJSONObject(k);min=Math.min(min,Math.min(x.optDouble("value"),x.optDouble("cost")));max=Math.max(max,Math.max(x.optDouble("value"),x.optDouble("cost")));}double range=Math.max(1,max-min);for(String key:new String[]{"value","cost"}){paint.setColor(key.equals("value")?0xFFEAC875:0xFF999999);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(dp(2));android.graphics.Path path=new android.graphics.Path();for(int k=0;k<a.length();k++){float px=dp(8)+(getWidth()-dp(16))*k/(float)(a.length()-1),py=(float)(dp(8)+(getHeight()-dp(16))*(max-a.optJSONObject(k).optDouble(key))/range);if(k==0)path.moveTo(px,py);else path.lineTo(px,py);}canvas.drawPath(path,paint);}}};parent.addView(chart,new LinearLayout.LayoutParams(-1,dp(140)));label33(parent,"Auriu: valoare · Gri: capital investit",12,0xFFAAAAAA);}
    int miniPeriod=7;''')
s.write_text(t)
for f in [s,j/"History.java"]:
 text=f.read_text().replace('java.util.Locale.getDefault().getLanguage().equals("ro")','true')
 f.write_text(text)
