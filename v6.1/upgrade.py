from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 52; versionName '6.1-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace('heading32.setText("▤  Calculator");','heading32.setText(tr36("▤  Calculator metale prețioase","▤  Precious metals calculator"));')
t=t.replace('label33(c,tr36("Calculator pietre prețioase","Gemstone calculator"),23,0xFFEAC875);','TextView gemHeading=label33(c,tr36("◇  Calculator pietre prețioase","◇  Gemstone calculator"),23,0xFFEAC875);gemHeading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);')
a=t.index(' void edit36(boolean alert,int index)');b=t.index(' void checkAlerts33()',a)
part=t[a:b]
needle='EditText purity=new EditText(this),cost=new EditText(this);'
assert needle in part
part=part.replace(needle,needle+'''final org.json.JSONObject purchaseOld61=!alert&&index>=0?list33("hold33").optJSONObject(index):null;
 final String[] purchaseUnit61={purchaseOld61!=null?purchaseOld61.optString("costUnit61","RON"):portfolio42};
 if(!alert){Button purchaseCurrency61=button33(c,currencyLabel54(purchaseUnit61[0])+" ▾",()->{});purchaseCurrency61.setOnClickListener(v->new ThemedBuilder(this).setTitle(tr36("Moneda achiziției","Purchase currency")).setItems(new String[]{"RON","EUR","USD"},(dialog,k)->{purchaseUnit61[0]=new String[]{"RON","EUR","USD"}[k];purchaseCurrency61.setText(currencyLabel54(purchaseUnit61[0])+" ▾");cost.setHint(tr36("Cost total","Total cost")+" "+purchaseUnit61[0]);}).show());}
 ''')
part=part.replace('cost.setHint((java.util.Locale.getDefault().getLanguage().equals("ro")?"Cost total RON":"Total cost RON"));','cost.setHint(tr36("Cost total","Total cost")+" "+purchaseUnit61[0]);')
part=part.replace('cost.setText(String.valueOf(old.optDouble("cost",0)));','cost.setText(String.valueOf(old.optDouble("costOriginal61",old.optDouble("cost",0))));')
needle='x.put("g",f).put("p",pp).put("cost",cc);'
assert needle in part
part=part.replace(needle,'''double rate=fx42(purchaseUnit61[0]);if(purchaseOld61!=null&&purchaseUnit61[0].equals(purchaseOld61.optString("costUnit61","RON")))rate=purchaseOld61.optDouble("costFx61",rate);if(!Double.isFinite(rate)||rate<=0){cost.setError(tr36("Curs valutar indisponibil. Actualizează cotațiile.","Exchange rate unavailable. Refresh quotes."));refreshFx43();return;}double ron=cc/rate;if(!Double.isFinite(ron))throw new Exception();x.put("g",f).put("p",pp).put("cost",ron).put("costOriginal61",cc).put("costUnit61",purchaseUnit61[0]).put("costFx61",rate);''')
t=t[:a]+part+t[b:]
needle='LinearLayout diamond=details[0];'
t=t.replace(needle,'''for(int k=1;k<5;k++){final LinearLayout panel=details[k];button33(panel,"Gem Index ↗",()->openGem61("https://gemindex.world/"));button33(panel,"Ruby Glint ↗",()->openGem61("https://rubyglint.com/gem-prices"));}
 '''+needle)
a=t.rfind('}')
t=t[:a]+''' void openGem61(String url){try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)));}catch(Exception ignored){}}
'''+t[a:]
s.write_text(t)
