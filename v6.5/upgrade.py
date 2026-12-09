from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 56; versionName '6.5-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace("OpenRouter","Gemini 3.5 Flash-Lite").replace("openrouter/free","gemini-3.5-flash-lite").replace("or64key","gemini65key").replace("or64model","gemini65model").replace("or64:","gemini65:")
t=re.sub(r' EditText model=new EditText\(this\);[^\n]*\n button33\(panel,tr36\("Modele disponibile"[^\n]*\n',' label33(panel,"gemini-3.5-flash-lite",14,0xFFEAC875);\n',t)
t=t.replace('.putString("gemini65model",model.getText().toString().trim())','')
t=t.replace('model=prefs.getString("gemini65model","gemini-3.5-flash-lite")','model="gemini-3.5-flash-lite"')
a=t.index(' org.json.JSONObject body=',t.index('void orEstimate64'))
b=t.index(' conn=',a)
t=t[:a]+''' org.json.JSONObject body=new org.json.JSONObject().put("tools",new org.json.JSONArray().put(new org.json.JSONObject().put("google_search",new org.json.JSONObject()))).put("contents",new org.json.JSONArray().put(new org.json.JSONObject().put("parts",new org.json.JSONArray().put(new org.json.JSONObject().put("text","Research current comparable gemstone offers online. Provide low, median and high total price in requested currency, price per carat, date and source URLs. Do not invent prices or sources. If no comparable evidence say unavailable. Respond in "+tr36("Romanian","English")+". Stone: "+query)))));
'''+t[b:]
t=t.replace('https://openrouter.ai/api/v1/chat/completions','https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent').replace('conn.setRequestProperty("Authorization","Bearer "+key)','conn.setRequestProperty("x-goog-api-key",key)')
a=t.index(' org.json.JSONObject response=',t.index('void orEstimate64'))
b=t.index('String value=',a)
t=t[:a]+''' org.json.JSONObject response=new org.json.JSONObject(out.toString("UTF-8"));org.json.JSONObject candidate=response.getJSONArray("candidates").getJSONObject(0);org.json.JSONArray parts=candidate.getJSONObject("content").getJSONArray("parts");StringBuilder display=new StringBuilder();for(int i=0;i<parts.length();i++){org.json.JSONObject part=parts.getJSONObject(i);if(!part.optBoolean("thought"))display.append(part.optString("text",""));}
 org.json.JSONObject grounding=candidate.optJSONObject("groundingMetadata");org.json.JSONArray chunks=grounding==null?null:grounding.optJSONArray("groundingChunks");if(chunks==null||chunks.length()==0)throw new Exception("No verified search sources");for(int i=0;i<chunks.length();i++){org.json.JSONObject web=chunks.getJSONObject(i).optJSONObject("web");if(web!=null)display.append("\\n").append(web.optString("title")).append(" · ").append(web.optString("uri"));}
 '''+t[b:]
t=t.replace('+"\\n"+saved));}finally', '+" ("+e.getMessage()+")\\n"+saved));}finally')
a=t.index(' TextView attribution=label33(')
b=t.index('\n',t.index(' attribution.setOnClickListener',a))
t=t[:a]+''' TextView gemDiamond65=label33(diamond,"",14,0xFFEAC875);
 button33(diamond,"Gemini 3.5 Flash-Lite",()->{try{double w=Double.parseDouble(weight.getText().toString().replace(',','.'));if(!Double.isFinite(w)||w<=0)throw new Exception();String q="Natural GIA diamond; "+w+" ct; "+colour.getSelectedItem()+"; "+clarity.getSelectedItem()+"; "+shape.getSelectedItem()+"; "+currency;if(orKey64().isEmpty()){orSettings64();return;}new ThemedBuilder(this).setTitle("Gemini").setMessage(tr36("Căutarea online poate fi taxată. Continui?","Online search may incur charges. Continue?")).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Continuă","Continue"),(d,k)->orEstimate64(q,"gemini65:"+q,gemDiamond65)).show();}catch(Exception e){weight.setError(tr36("Greutate invalidă","Invalid weight"));}});
'''+t[b:]
t=t.replace('c.addView(msg,new LinearLayout.LayoutParams(-1,-2));new ThemedBuilder','c.addView(msg,new LinearLayout.LayoutParams(-1,-2));label33(c,"CaratAtlas · CC BY 4.0 · https://caratatlas.com/api",13,0xFFEAC875);new ThemedBuilder')
t=t.replace('Pietrele colorate: calcul manual.','').replace('Colored gemstones: manual calculation.','')
s.write_text(t)
