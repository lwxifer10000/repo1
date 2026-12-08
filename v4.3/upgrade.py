from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 34; versionName '4.3'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
# Explicitly place the shared header in the quotes shell, outside the scrolling content.
t=t.replace('shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));','shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));')
t=t.replace('parent.post(()->install33(parent));','parent.post(()->{ensureBrand43(parent);install33(parent);});')
t=t.replace('void header35(LinearLayout parent){parent.addView(brand42(false),new LinearLayout.LayoutParams(-1,dp(72)));}','''void header35(LinearLayout parent){android.view.View logo=brand42(false);logo.setTag("brand43");parent.addView(logo,new LinearLayout.LayoutParams(-1,dp(72)));}
 void ensureBrand43(LinearLayout parent){if(parent.findViewWithTag("brand43")==null){android.view.View logo=brand42(false);logo.setTag("brand43");parent.addView(logo,0,new LinearLayout.LayoutParams(-1,dp(72)));}}''')
# The overlay must remain above any content installed asynchronously.
t=t.replace('show33(0);','show33(0);if(shield40!=null)shield40.bringToFront();',1)
t=t.replace('float x=large?w/2:w/2-dp(94),y=large?h/2:h/2;','float x=large?w/2:w/2-dp(94),y=large?h*.28f:h/2;')
t=t.replace('content.addView(shield40,new android.widget.FrameLayout.LayoutParams(-1,-1));','content.addView(shield40,new android.widget.FrameLayout.LayoutParams(-1,-1));shield40.setElevation(dp(100));shield40.bringToFront();')
t=t.replace('authenticate40(()->{if(shield40!=null){content.removeView(shield40);shield40=null;}},()->finish());','shield40.post(()->{if(isFinishing()||shield40==null)return;shield40.bringToFront();shield40.postOnAnimation(()->authenticate40(()->{if(shield40!=null){content.removeView(shield40);shield40=null;}},()->finish()));});')
# Fetch public reference FX rates independently of metal API currency selection.
t=t.replace('double fx42(String unit){if("RON".equals(unit))return 1;','double fx42(String unit){if("RON".equals(unit))return 1;double saved=Double.longBitsToDouble(prefs.getLong("fx43:"+unit,Double.doubleToLongBits(Double.NaN)));if(Double.isFinite(saved)&&saved>0)return saved;')
t=t.replace('void currencies42(LinearLayout parent,double total){','''boolean fxBusy43=false;
 void refreshFx43(){if(fxBusy43||System.currentTimeMillis()-prefs.getLong("fx43:time",0)<3600000)return;fxBusy43=true;new Thread(()->{boolean success=false;java.net.HttpURLConnection conn=null;try{conn=(java.net.HttpURLConnection)new java.net.URL("https://api.frankfurter.dev/v1/latest?base=RON&symbols=EUR,USD").openConnection();conn.setConnectTimeout(10000);conn.setReadTimeout(10000);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=conn.getInputStream()){byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}org.json.JSONObject rates=new org.json.JSONObject(out.toString("UTF-8")).getJSONObject("rates");double eur=rates.getDouble("EUR"),usd=rates.getDouble("USD");if(eur>0&&usd>0&&Double.isFinite(eur)&&Double.isFinite(usd)){prefs.edit().putLong("fx43:EUR",Double.doubleToLongBits(eur)).putLong("fx43:USD",Double.doubleToLongBits(usd)).putLong("fx43:time",System.currentTimeMillis()).apply();success=true;}}catch(Exception ignored){}finally{if(conn!=null)conn.disconnect();}final boolean ok=success;runOnUiThread(()->{fxBusy43=false;if(ok&&!isFinishing()&&tab33==1)show33(1);});}).start();}
 void currencies42(LinearLayout parent,double total){refreshFx43();''')
t=t.replace('b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));if(unit.equals(portfolio42))','LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);lp.setMargins(dp(4),dp(8),dp(4),dp(8));b.setLayoutParams(lp);b.setPadding(dp(4),0,dp(4),0);if(unit.equals(portfolio42))')
t=t.replace('lp.setMargins(0,dp(3),0,dp(3));','lp.setMargins(dp(4),dp(7),dp(4),dp(7));')
t=t.replace('b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));','b.setMinHeight(dp(54));b.setMinimumHeight(dp(54));')
s.write_text(t)
