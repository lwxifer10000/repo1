from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 50; versionName '5.9-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
needle='head58.setOnClickListener(v->{prefs.edit().putBoolean("open58:"+metal,!prefs.getBoolean("open58:"+metal,true)).apply();state58.run();});state58.run();'
assert needle in t
t=t.replace(needle,needle+'if(metal==4){android.view.View spacer=new android.view.View(this);LinearLayout.LayoutParams blank=new LinearLayout.LayoutParams(0,1,1);blank.setMargins(dp(4),dp(5),dp(4),dp(5));pair.addView(spacer,blank);}')
needle='weight.addTextChangedListener(watch);for(EditText price:prices)price.addTextChangedListener(watch);modern46(c);'
assert needle in t
t=t.replace(needle,needle+'''
 label33(c,tr36("Diamant natural certificat GIA · estimare online","Natural GIA-certified diamond · online estimate"),16,0xFFEAC875);
 Spinner colour=new Spinner(this),clarity=new Spinner(this),shape=new Spinner(this);
 String[][] options={{"D","E","F","G","H","I","J","K","L","M"},{"FL","IF","VVS1","VVS2","VS1","VS2","SI1","SI2"},{"round","oval","princess"}};
 Spinner[] selectors={colour,clarity,shape};String[] titles={tr36("Culoare","Colour"),tr36("Claritate","Clarity"),tr36("Tăietură","Shape")};
 for(int k=0;k<3;k++){label33(c,titles[k],14,0xFFEAC875);android.widget.ArrayAdapter<String> adapter=new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,options[k]);selectors[k].setAdapter(adapter);c.addView(selectors[k]);}
 colour.setSelection(3);clarity.setSelection(5);
 TextView result59=label33(c,"—",16,0xFFEAC875);
 button33(c,tr36("Verifică prețul diamantului","Check diamond price"),()->{
 double carat;try{carat=Double.parseDouble(weight.getText().toString().replace(',','.'));}catch(Exception e){carat=0;}
 if(!(carat>=0.25&&carat<=15)){result59.setText(tr36("Introdu între 0,25 și 15 carate.","Enter 0.25 to 15 carats."));return;}
 final String unit=currency;
 final String query="carat="+carat+"&colour="+colour.getSelectedItem()+"&clarity="+clarity.getSelectedItem()+"&shape="+shape.getSelectedItem()+"&currency=USD";
 final String cacheKey="diamond59:"+query+":"+unit;
 result59.setText(tr36("Se verifică…","Checking…"));
 new Thread(()->{String output;try{
 long now=System.currentTimeMillis();String cached=prefs.getString(cacheKey,"");
 if(!cached.isEmpty()&&now-prefs.getLong(cacheKey+":time",0)<86400000L){output=cached;}else{
 JSONObject q=Quotes.get("https://caratatlas.com/api/v1/price?"+query);
 double fx=unit.equals("USD")?1:Quotes.get("https://api.frankfurter.dev/v1/latest?base=USD&symbols="+unit).getJSONObject("rates").getDouble(unit);
 double total=q.getDouble("total")*fx,per=q.getDouble("per_carat")*fx,low=q.getJSONObject("range").getDouble("low")*fx,high=q.getJSONObject("range").getDouble("high")*fx;
 if(!(total>0&&per>0&&low>0&&high>=low&&Double.isFinite(total)&&Double.isFinite(high)))throw new Exception();
 output=String.format(java.util.Locale.getDefault(),"%.2f %s · %.2f %s/ct\\n%.2f – %.2f %s\\nCaratAtlas · %s",total,unit,per,unit,low,high,unit,q.getString("updated"));
 prefs.edit().putString(cacheKey,output).putLong(cacheKey+":time",now).apply();
 }
 }catch(Exception e){String cached=prefs.getString(cacheKey,"");output=cached.isEmpty()?tr36("Sursă indisponibilă. Folosește calculatorul manual.","Source unavailable. Use manual calculator."):cached+"\\n"+tr36("Date salvate","Cached data");}
 final String shown=output;runOnUiThread(()->{if(!isDestroyed())result59.setText(shown);});
 }).start();
 });
 TextView attribution=label33(c,"CaratAtlas · CC BY 4.0 · https://caratatlas.com/api",13,0xFFEAC875);
 attribution.setOnClickListener(v->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://caratatlas.com/api")));}catch(Exception ignored){}});
 label33(c,tr36("Estimare de piață, nu evaluare individuală. Pietrele colorate: calcul manual.","Market benchmark, not an appraisal. Colored gemstones: manual calculation."),13,0xFFAAAAAA);
 modern46(c);
 ''')
s.write_text(t)
