from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 55; versionName '6.4-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index('for(int k=1;k<5;k++){final LinearLayout panel=details[k];')
b=t.index('LinearLayout diamond=details[0];',a)
t=t[:a]+'''for(int k=1;k<5;k++){final int n=k;final LinearLayout panel=details[k];
 Spinner quality=new Spinner(this);quality.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{tr36("Comercială","Commercial"),tr36("Bună","Good"),tr36("Superioară","Fine"),tr36("Excepțională","Exceptional")}));quality.setSelection(1);panel.addView(quality);
 Spinner treatment=new Spinner(this);treatment.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{tr36("Naturală netratată","Natural untreated"),tr36("Naturală tratată","Natural treated"),tr36("Sintetică","Synthetic")}));panel.addView(treatment);
 TextView result=label33(panel,"",14,colors[k]);
 button33(panel,tr36("Estimare online · OpenRouter","Online estimate · OpenRouter"),()->{
 try{double w=Double.parseDouble(weight.getText().toString().replace(',','.'));if(!Double.isFinite(w)||w<=0)throw new Exception();String unit=currency;String query=names[n]+"; "+w+" ct; "+quality.getSelectedItem()+"; "+treatment.getSelectedItem()+"; "+unit;
 String cache="or64:"+query;String saved=prefs.getString(cache,"");if(!saved.isEmpty())result.setText(tr36("Ultima evaluare: ","Last estimate: ")+saved);
 if(orKey64().isEmpty()){orSettings64();return;}
 new ThemedBuilder(this).setTitle("OpenRouter").setMessage(tr36("Căutarea online poate costa credite chiar și cu un model gratuit. Continui?","Online search may cost credits even with a free model. Continue?")).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Continuă","Continue"),(d,x)->orEstimate64(query,cache,result)).show();
 }catch(Exception e){weight.setError(tr36("Greutate invalidă","Invalid weight"));}});
 }
 '''+t[b:]
a=t.index('void settings39(){')+len('void settings39(){')
t=t[:a]+'''button33(extra33,"OpenRouter · AI",()->orSettings64());'''+t[a:]
a=t.rfind('}')
t=t[:a]+''' 
 javax.crypto.SecretKey orSecret64() throws Exception{
 java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);
 if(!ks.containsAlias("metal-or64")){javax.crypto.KeyGenerator gen=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");gen.init(new android.security.keystore.KeyGenParameterSpec.Builder("metal-or64",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());gen.generateKey();}
 return (javax.crypto.SecretKey)ks.getKey("metal-or64",null);
 }
 String orKey64(){try{String v=prefs.getString("or64key","");if(v.isEmpty())return "";String[] parts=v.split(":");javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");c.init(javax.crypto.Cipher.DECRYPT_MODE,orSecret64(),new javax.crypto.spec.GCMParameterSpec(128,android.util.Base64.decode(parts[0],2)));return new String(c.doFinal(android.util.Base64.decode(parts[1],2)),java.nio.charset.StandardCharsets.UTF_8);}catch(Exception e){return "";}}
 void orSave64(String key)throws Exception{if(key.isEmpty()){prefs.edit().remove("or64key").apply();return;}javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");c.init(javax.crypto.Cipher.ENCRYPT_MODE,orSecret64());prefs.edit().putString("or64key",android.util.Base64.encodeToString(c.getIV(),2)+":"+android.util.Base64.encodeToString(c.doFinal(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)),2)).apply();}
 void orSettings64(){
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(16),dp(12),dp(16),dp(12));
 EditText key=new EditText(this);key.setInputType(129);key.setHint("OpenRouter API key");key.setText(orKey64());panel.addView(key);
 EditText model=new EditText(this);model.setSingleLine(true);model.setHint("Model ID");model.setText(prefs.getString("or64model","openrouter/free"));panel.addView(model);
 button33(panel,tr36("Modele disponibile","Available models"),()->new Thread(()->{try{org.json.JSONArray data=new org.json.JSONObject(Quotes.get("https://openrouter.ai/api/v1/models")).getJSONArray("data");java.util.ArrayList<String> ids=new java.util.ArrayList<>();for(int i=0;i<data.length();i++)ids.add(data.getJSONObject(i).getString("id"));java.util.Collections.sort(ids);String[] items=ids.toArray(new String[0]);runOnUiThread(()->new ThemedBuilder(this).setTitle("OpenRouter").setItems(items,(d,k)->model.setText(items[k])).show());}catch(Exception e){runOnUiThread(()->model.setError(tr36("Lista indisponibilă","List unavailable")));}}).start());
 label33(panel,tr36("Căutarea web poate fi taxată. Datele sunt trimise furnizorului AI.","Web search may be billed. Data is sent to the AI provider."),14,0xFFEAC875);
 modern46(panel);AlertDialog dialog=new ThemedBuilder(this).setTitle("OpenRouter").setView(panel).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Salvează","Save"),null).show();
 dialog.getButton(-1).setOnClickListener(v->{try{orSave64(key.getText().toString().trim());prefs.edit().putString("or64model",model.getText().toString().trim()).apply();dialog.dismiss();}catch(Exception e){key.setError(tr36("Stocare securizată indisponibilă","Secure storage unavailable"));}});
 }
 void orEstimate64(String query,String cache,TextView result){
 String key=orKey64(),model=prefs.getString("or64model","openrouter/free");result.setText(tr36("Se caută online…","Searching online…"));
 new Thread(()->{java.net.HttpURLConnection conn=null;try{
 org.json.JSONObject body=new org.json.JSONObject().put("model",model).put("max_tokens",900).put("plugins",new org.json.JSONArray().put(new org.json.JSONObject().put("id","web").put("max_results",5))).put("messages",new org.json.JSONArray().put(new org.json.JSONObject().put("role","user").put("content","Research current comparable gemstone offers online. Provide low, median and high total price in requested currency, price per carat, date and source URLs. Do not invent prices or sources. If no comparable evidence say unavailable. This is an estimate, not appraisal. Stone: "+query)));
 conn=(java.net.HttpURLConnection)new java.net.URL("https://openrouter.ai/api/v1/chat/completions").openConnection();conn.setConnectTimeout(15000);conn.setReadTimeout(60000);conn.setRequestMethod("POST");conn.setRequestProperty("Authorization","Bearer "+key);conn.setRequestProperty("Content-Type","application/json");conn.setDoOutput(true);try(java.io.OutputStream out=conn.getOutputStream()){out.write(body.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));}
 int status=conn.getResponseCode();if(status!=200)throw new Exception("HTTP "+status);
 java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=conn.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>1000000)throw new Exception("Response too large");}}
 org.json.JSONObject response=new org.json.JSONObject(out.toString("UTF-8"));org.json.JSONObject msg=response.getJSONArray("choices").getJSONObject(0).getJSONObject("message");String answer=msg.optString("content","");if(answer.trim().isEmpty())throw new Exception("Empty response");org.json.JSONArray annotations=msg.optJSONArray("annotations");StringBuilder display=new StringBuilder(answer);if(annotations!=null)for(int i=0;i<annotations.length();i++){org.json.JSONObject citation=annotations.getJSONObject(i).optJSONObject("url_citation");if(citation!=null)display.append("\\n").append(citation.optString("url"));}
 org.json.JSONObject usage=response.optJSONObject("usage");if(usage!=null&&usage.has("cost"))display.append("\\nCost USD: ").append(usage.optString("cost"));String value=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.US).format(new java.util.Date())+"\\n"+display; prefs.edit().putString(cache,value).apply();runOnUiThread(()->result.setText(value));
 }catch(Exception e){String saved=prefs.getString(cache,"");runOnUiThread(()->result.setText(tr36("Evaluare indisponibilă. Verifică cheia, modelul și creditele.","Estimate unavailable. Check key, model and credits.")+"\\n"+saved));}finally{if(conn!=null)conn.disconnect();}}).start();
 }
'''+t[a:]
s.write_text(t)
