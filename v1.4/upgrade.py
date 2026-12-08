from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,pairs):
 s=path.read_text()
 for a,b in pairs:
  assert a in s,a
  s=s.replace(a,b)
 path.write_text(s)
edit(p/"build.gradle",[("versionCode 4; versionName '1.3'","versionCode 5; versionName '1.4'")])
edit(j/"Spot.java",[
('text("Metal pur  ·  Trage în jos pentru actualizare",16);',''),
('Calculator · metal pur (grame)','Calculator · metal (grame)'),
('+" "+currency+"/g   ·   "+n.format(p)+" "+currency+"/oz t','+" "+currency+"/g'),
('pe uncie troy','pe gram'),
('String currency, key="";','String currency, key=""; int provider=0; final String[] keys=new String[6]; static final String[] providers={"MetalpriceAPI","Gold API","Metals.Dev","GoldAPI.io","GoldAPI.dev","GoldPrice.dev"};'),
('currency=prefs.getString("currency","RON");','currency=prefs.getString("currency","RON");provider=Math.max(0,Math.min(5,prefs.getInt("provider",0)));'),
('LinearLayout root=page;','Button source=new Button(this);source.setText("Sursă: "+providers[provider]+" ▾");page.addView(source);source.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Sursă cotații").setItems(providers,(d,i)->{provider=i;prefs.edit().putInt("provider",i).apply();source.setText("Sursă: "+providers[i]+" ▾");reset();}).show());LinearLayout root=page;'),
('auth.setText("Cheie MetalpriceAPI")','auth.setText("Configurează cheia sursei")'),
('key=e.getText().toString().trim();reset();','keys[provider]=e.getText().toString().trim();reset();'),
('prefs.getString(currency,"{}")','prefs.getString("p"+provider+currency,"{}")'),
('final String base=currency, token=key;','final int source=provider;final String base=currency, token=keys[source]==null?"":keys[source];'),
('try{if(token.isEmpty())throw new IOException();','try{if(source!=0){raw=Quotes.provider(source,base,token);msg="Sursă: "+providers[source];}else{if(token.isEmpty())throw new IOException();'),
('format(new Date());}catch(Exception e){try{raw=Quotes.fallback(base);msg="Sursă: Gold API · verifică ora cotației.";}catch(Exception ignored){msg="Actualizare nereușită. Cotațiile salvate nu sunt noi.";}}','format(new Date());}}catch(Exception e){msg="Sursa "+providers[source]+" indisponibilă. Verifică cheia și limita API. Datele salvate nu sunt noi.";}'),
('putString(base,result)','putString("p"+source+base,result)'),
('MetalpriceAPI / Gold API · verificare spot','Sursa selectată · verificare spot'),
('panel.setColor(0xFF101214)','panel.setColor(0xFF171A20)'),
('panel.setCornerRadius(dp(16))','panel.setCornerRadius(dp(24))'),
('rows[i]=text("",19)','rows[i]=text("",22)'),
('lp.setMargins(dp(4),dp(4),dp(4),dp(4))','lp.setMargins(dp(4),dp(8),dp(4),dp(8))')
])
edit(j/"History.java",[
('values=series;','values=new TreeMap<>();for(Map.Entry<Integer,Double> point:series.entrySet())values.put(point.getKey(),point.getValue()/31.1034768);'),
('/oz t','/g')
])
q=j/"Quotes.java"
s=q.read_text()
pos=s.rfind("}")
s=s[:pos]+"""
 static JSONObject request(String url,String header,String key)throws Exception {
 HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
 try{c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(false);if(header!=null)c.setRequestProperty(header,key);
 try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String l;while((l=r.readLine())!=null)b.append(l);return new JSONObject(b.toString());}}finally{c.disconnect();}
 }
 static String provider(int source,String base,String key)throws Exception {
 if(source==1)return fallback(base);
 if(key.isEmpty())throw new IOException("API key required");
 double fx=base.equals("USD")?1:get("https://api.frankfurter.dev/v1/latest?base=USD&symbols="+base).getJSONObject("rates").getDouble(base);
 JSONObject rates=new JSONObject();
 if(source==2){
 JSONObject m=get("https://api.metals.dev/v1/latest?api_key="+java.net.URLEncoder.encode(key,"UTF-8")+"&currency=USD&unit=toz").getJSONObject("metals");
 String[] names={"gold","silver","palladium","platinum"};
 for(int i=0;i<4;i++){double v=m.optDouble(names[i]);if(v>0&&Double.isFinite(v))rates.put(base+Spot.codes[i],v*fx);}
 }else if(source==3){
 for(String metal:Spot.codes){try{double v=request("https://www.goldapi.io/api/"+metal+"/USD","x-access-token",key).getDouble("price");if(v>0&&Double.isFinite(v))rates.put(base+metal,v*fx);}catch(Exception ignored){}}
 }else {throw new IOException("Provider not yet supported");}
 if(rates.length()==0)throw new IOException();
 return new JSONObject().put("rates",rates).put("base",base).toString();
 }
"""+s[pos:]
q.write_text(s)
