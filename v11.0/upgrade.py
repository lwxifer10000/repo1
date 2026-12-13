from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 99; versionName '11.0-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index("for(int i=0;i<choices.length;i++)",t.index("class ThemedBuilder"))
b=t.index("dialog.show();decorateDialog(dialog);",a)
old=t[a:b]
t=t[:a]+'''boolean sourceMenu110=java.util.Arrays.equals(choices,providers);
 boolean currencyMenu110=choices.length==3&&java.util.Arrays.asList(choices).containsAll(java.util.Arrays.asList("RON","EUR","USD"));
 if(sourceMenu110||currencyMenu110){choices110(panel,dialog,choices,choiceListener,sourceMenu110);}else{'''+old+'''}\n '''+t[b:]
t=t.replace('LinearLayout gem76=card33(extra33,0xFFEAC875);label33(gem76,tr36("Evaluarea pietrelor prețioase","Gemstone valuation"),19,0xFFEAC875);button33(gem76,tr36("Configurare AI · NVIDIA NIM","AI configuration · NVIDIA NIM"),()->nvSettings70());','')
t=t.replace('"https://caratatlas.com/api","https://www.gemfieldsgroup.com/","https://build.nvidia.com/",','')
a=t.rfind("}")
t=t[:a]+'''
 final long[] checked110=new long[providers.length];
 final int[] health110=new int[providers.length];
 final String[] testedKey110=new String[providers.length];
 final boolean[] checking110=new boolean[providers.length];
 final java.util.ArrayList<android.widget.TextView> dots110=new java.util.ArrayList<>();
 void paint110(android.widget.TextView dot,int state){dot.setTextColor(state==1?0xFF39C77B:state==2?0xFFE05252:state==3?0xFFEAC875:0xFF888888);dot.setContentDescription(state==1?tr36("Funcțională","Working"):state==2?tr36("Indisponibilă","Unavailable"):state==3?tr36("Verificare","Checking"):tr36("Neverificată","Unchecked"));}
 void choices110(LinearLayout panel,AlertDialog dialog,CharSequence[] choices,android.content.DialogInterface.OnClickListener listener,boolean sources){
 if(sources)dots110.clear();
 for(int i=0;i<choices.length;i++){final int k=i;String name=choices[i].toString();boolean selected=sources?i==provider:name.equals(currency);
 LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(9),0,dp(9),0);row.setBackground(frame84(selected?0xFF30291D:0xFF202020,selected?0xFFC5AA76:0xFF343434,12));
 LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(42));lp.setMargins(0,dp(3),0,dp(3));panel.addView(row,lp);
 TextView icon=new TextView(this);icon.setText(sources?new String[]{"▤","ϟ","◇","◈","◎","∿"}[i]:name.equals("RON")?"🇷🇴":name.equals("EUR")?"🇪🇺":"🇺🇸");icon.setTextSize(14);icon.setTextColor(0xFFE8D6B5);row.addView(icon,new LinearLayout.LayoutParams(dp(25),-2));
 TextView label=new TextView(this);label.setText(name);label.setTextSize(14);label.setTextColor(0xFFE8D6B5);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
 if(!sources){TextView sub=new TextView(this);sub.setText(name.equals("RON")?tr36("Leu românesc","Romanian leu"):name.equals("EUR")?"Euro":tr36("Dolar american","US dollar"));sub.setTextSize(10);sub.setTextColor(0xFFAAAAAA);row.addView(sub,new LinearLayout.LayoutParams(-2,-2));}
 if(sources){TextView dot=new TextView(this);dot.setText("●");dot.setTextSize(12);row.addView(dot,new LinearLayout.LayoutParams(dp(20),-2));dots110.add(dot);paint110(dot,health110[i]);}
 TextView tick=new TextView(this);tick.setGravity(android.view.Gravity.CENTER);tick.setText(selected?"✓":"○");tick.setTextSize(15);tick.setTextColor(selected?0xFFE8D6B5:0xFF625B50);row.addView(tick,new LinearLayout.LayoutParams(dp(22),-2));
 row.setOnClickListener(v->{dialog.dismiss();listener.onClick(dialog,k);});
 }
 if(sources)for(int i=0;i<providers.length;i++)probe110(i);
 }
 void probe110(final int i){
 final String token=keys[i]==null?"":keys[i];
 if(!eligible76(i)){health110[i]=0;paint110(dots110.get(i),0);return;}
 if(checking110[i]){paint110(dots110.get(i),3);return;}
 if(token.equals(testedKey110[i])&&android.os.SystemClock.elapsedRealtime()-checked110[i]<300000L&&checked110[i]>0){paint110(dots110.get(i),health110[i]);return;}
 if(offline45()){paint110(dots110.get(i),0);return;}
 checking110[i]=true;paint110(dots110.get(i),3);
 new Thread(()->{int state=2;try{String raw;
 if(i==0){raw=Quotes.get("https://api.metalpriceapi.com/v1/latest?api_key="+java.net.URLEncoder.encode(token,"UTF-8")+"&base=USD&currencies=XAU,XAG,XPD,XPT").toString();}
 else raw=Quotes.provider(i,"USD",token);
 org.json.JSONObject root=new org.json.JSONObject(raw);org.json.JSONObject rates=root.getJSONObject("rates");boolean valid=true;for(String code:codes){double value=rates.optDouble("USD"+code,rates.optDouble(code));if(!Double.isFinite(value)||value<=0)valid=false;}if(valid&&root.optBoolean("success",true))state=1;
 }catch(Exception ignored){}final int result=state;runOnUiThread(()->{checking110[i]=false;health110[i]=result;testedKey110[i]=token;checked110[i]=android.os.SystemClock.elapsedRealtime();if(i<dots110.size())paint110(dots110.get(i),result);});}).start();
 }
'''+t[a:]
s.write_text(t)
