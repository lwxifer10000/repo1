from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 64; versionName '7.3-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
t=t.replace('"https://build.nvidia.com/"}','"https://build.nvidia.com/","https://integrate.api.nvidia.com/v1/models","https://docs.api.nvidia.com/","https://github.com/lwxifer10000/repo1","https://raw.githubusercontent.com/lwxifer10000/repo1/main/data/gemfields.json"}')
a=t.index(' void nvSettings70()');b=t.index(' void nv70(',a)
t=t[:a]+''' void nvSettings70(){
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);
 EditText key=new EditText(this);key.setInputType(129);key.setHint("NVIDIA API key");key.setText(nvRead70("nvKey"));panel.addView(key);
 EditText model=new EditText(this);model.setSingleLine(true);model.setHint("Model ID");model.setText(prefs.getString("nvModel73","nvidia/nemotron-3.5-super-vl-120b-a12b"));panel.addView(model);
 TextView status=label33(panel,"",13,0xFFEAC875);
 button33(panel,tr36("Actualizează lista modelelor","Refresh model list"),()->{
 String token=key.getText().toString().trim();if(token.isEmpty()){key.setError("API key required");return;}
 status.setText("NVIDIA…");new Thread(()->{javax.net.ssl.HttpsURLConnection c=null;try{
 c=(javax.net.ssl.HttpsURLConnection)new java.net.URL("https://integrate.api.nvidia.com/v1/models").openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("Authorization","Bearer "+token);int code=c.getResponseCode();if(code!=200)throw new Exception("HTTP "+code);
 java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=c.getInputStream()){byte[] buf=new byte[4096];int k;while((k=in.read(buf))!=-1){o.write(buf,0,k);if(o.size()>4000000)throw new Exception("Response too large");}}
 org.json.JSONArray data=new org.json.JSONObject(o.toString("UTF-8")).getJSONArray("data");java.util.TreeSet<String> ids=new java.util.TreeSet<>();for(int i=0;i<data.length();i++){String id=data.getJSONObject(i).optString("id");if(!id.isEmpty())ids.add(id);}String[] models=ids.toArray(new String[0]);runOnUiThread(()->{status.setText(models.length+" models");new ThemedBuilder(this).setTitle("NVIDIA NIM").setItems(models,(d,i)->model.setText(models[i])).show();});
 }catch(Exception e){String msg=e.getMessage();runOnUiThread(()->status.setText(msg!=null&&msg.matches("HTTP [0-9]+")?msg:tr36("Listă indisponibilă","List unavailable")));}finally{if(c!=null)c.disconnect();}}).start();});
 label33(panel,tr36("Lista poate include modele incompatibile cu chat. Estimări fără acces web verificat.","List may include non-chat models. Estimates without verified web access."),13,0xFFEAC875);
 AlertDialog dialog=new ThemedBuilder(this).setTitle("NVIDIA NIM").setView(panel).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Salvează","Save"),null).show();
 dialog.getButton(-1).setOnClickListener(v->{try{String id=model.getText().toString().trim();if(id.isEmpty()){model.setError("Model ID required");return;}prefs.edit().putString("nvKey",nvEncrypt70(key.getText().toString().trim())).putString("nvModel73",id).apply();dialog.dismiss();}catch(Exception e){key.setError("Keystore unavailable");}});
 }
'''+t[b:]
t=t.replace('.put("model","nvidia/nemotron-3-super-120b-a12b")','.put("model",prefs.getString("nvModel73","nvidia/nemotron-3.5-super-vl-120b-a12b"))')
t=t.replace('msg:tr36("Răspuns indisponibil","Response unavailable")','msg+(msg.equals("HTTP 410")||msg.equals("HTTP 404")?tr36(" · Schimbă modelul din Setări."," · Change model in Settings."):msg.equals("HTTP 401")?tr36(" · Verifică cheia API."," · Check API key."):msg.equals("HTTP 429")?tr36(" · Limită de cereri."," · Rate limit."):""):tr36("Răspuns indisponibil","Response unavailable")')
s.write_text(t)
