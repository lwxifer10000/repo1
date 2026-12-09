// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import org.json.*;
import java.net.URL;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
final class Quotes {
 static JSONObject get(String url)throws Exception { HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();try{c.setConnectTimeout(10000);c.setReadTimeout(10000);c.setInstanceFollowRedirects(false);try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String l;while((l=r.readLine())!=null)b.append(l);return new JSONObject(b.toString());}}finally{c.disconnect();}}
 static String fallback(String base)throws Exception {double fx=1;if(!base.equals("USD"))fx=get("https://api.frankfurter.dev/v1/latest?base=USD&symbols="+base).getJSONObject("rates").getDouble(base);JSONObject rates=new JSONObject();for(String metal:Spot.codes){try{JSONObject q=get("https://api.gold-api.com/price/"+metal);double p=q.getDouble("price")*fx;if(p>0&&Double.isFinite(p))rates.put(base+metal,p);}catch(Exception ignored){}}if(rates.length()==0)throw new IOException();return new JSONObject().put("rates",rates).put("base",base).toString();}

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
}
