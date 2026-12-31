package ro.spotpatru;

import org.json.*;
import java.net.URL;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;

/** Provider adapter, normalized to USD per troy ounce with source timestamps. */
final class Quotes {
    @FunctionalInterface interface Transport { JSONObject request(String url,String header,String key)throws Exception; }
    static final class HttpError extends IOException {
        final int status;
        HttpError(int status){super("Quote endpoint HTTP "+status);this.status=status;}
    }
    static JSONObject get(String url)throws Exception{return request(url,null,"");}
    static JSONObject request(String url,String header,String key)throws Exception {
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        try{c.setRequestProperty("User-Agent","MetalPrices/11.10 (Android)");c.setRequestProperty("Accept","application/json");c.setConnectTimeout(10000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(false);if(header!=null)c.setRequestProperty(header,key);
            int status=c.getResponseCode();if(status<200||status>=300)throw new HttpError(status);
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>8_000_000)throw new IOException("Response too large");out.write(b,0,n);}return new JSONObject(out.toString("UTF-8"));
            }
        }catch(HttpError e){throw e;}catch(IOException e){throw new IOException("Quote network request failed");}finally{c.disconnect();}
    }
    static void put(JSONObject out,String code,double value,Object timestamp,int source)throws JSONException{
        long market=QuoteEngine.parseTime(timestamp),now=QuoteEngine.now();
        if(!QuoteEngine.positive(value)||market>now+300000)return;
        out.put(code,new JSONObject().put("usd",value).put("market",market).put("fetched",now).put("source",source));
    }
    static JSONObject usd(int source,String key)throws Exception{return usd(source,key,Quotes::request);}
    static JSONObject usd(int source,String key,Transport transport)throws Exception{
        JSONObject out=new JSONObject();String[] codes=QuoteEngine.METALS,names={"gold","silver","palladium","platinum"};
        if(source==0){
            JSONObject root=transport.request("https://api.metalpriceapi.com/v1/latest?base=USD&currencies=XAU,XAG,XPD,XPT","X-API-KEY",key);
            if(!root.optBoolean("success")||!"USD".equals(root.optString("base")))throw new IOException("Invalid response");
            JSONObject r=root.getJSONObject("rates");
            for(String code:codes){double v=r.optDouble("USD"+code);if(!QuoteEngine.positive(v)){double inverse=r.optDouble(code);if(QuoteEngine.positive(inverse))v=1/inverse;}put(out,code,v,root.opt("timestamp"),source);}
        }else if(source==1){
            for(String code:codes)try{JSONObject q=transport.request("https://api.gold-api.com/price/"+code,null,"");if(!code.equals(q.optString("symbol",code)))continue;put(out,code,q.optDouble("price"),q.opt("updatedAt"),source);}catch(Exception ignored){}
        }else if(source==2){
            JSONObject root=transport.request("https://api.metals.dev/v1/latest?api_key="+java.net.URLEncoder.encode(key,"UTF-8")+"&currency=USD&unit=toz",null,""),m=root.getJSONObject("metals");
            if(!"success".equalsIgnoreCase(root.optString("status"))||!"USD".equalsIgnoreCase(root.optString("currency"))||!"toz".equalsIgnoreCase(root.optString("unit")))throw new IOException("Invalid currency, status or unit");
            for(int i=0;i<4;i++)put(out,codes[i],m.optDouble(names[i]),root.opt("timestamp"),source);
        }else if(source==3){
            for(String code:codes)try{
                JSONObject q;
                try{q=transport.request("https://www.goldapi.io/api/price/"+code+"/USD","x-access-token",key);}
                catch(HttpError ex){if(ex.status!=404&&ex.status!=410)throw ex;q=transport.request("https://www.goldapi.io/api/"+code+"/USD","x-access-token",key);}
                if(!"USD".equalsIgnoreCase(q.optString("currency","USD"))||!code.equalsIgnoreCase(q.optString("metal",code)))continue;
                put(out,code,q.optDouble("price"),q.opt("timestamp"),source);
            }catch(Exception ignored){}
        }else if(source==4){
            JSONArray a=transport.request("https://api.goldprice.dev/v1/prices",null,"").getJSONArray("symbols");
            for(int i=0;i<a.length();i++){JSONObject q=a.getJSONObject(i);String code=q.optString("symbol");if(!java.util.Arrays.asList(codes).contains(code)||!"USD".equals(q.optString("quote_currency"))||!"troy_ounce".equals(q.optString("unit"))||!"spot".equals(q.optString("contract_type"))||q.optBoolean("is_stale",true))continue;put(out,code,q.optDouble("price"),q.opt("computed_at"),source);}
        }else if(source==5){
            JSONObject m=transport.request("https://ounceprice.com/data/spot.json",null,"").getJSONObject("metals");for(int i=0;i<4;i++){JSONObject record=m.optJSONObject(names[i]);JSONObject q=record==null?null:record.optJSONObject("latest");if(q!=null)put(out,codes[i],q.optDouble("usd"),q.opt("date"),source);}
        }else throw new IOException("Unknown provider");
        if(out.length()==0)throw new IOException("No valid quotes");return out;
    }
    // Health probes and backward compatibility: returns normalized rates only.
    static String provider(int source,String base,String key)throws Exception{
        JSONObject q=usd(source,key),rates=new JSONObject();double fx=base.equals("USD")?1:QuoteEngine.fx().getDouble(base);
        for(String code:QuoteEngine.METALS){JSONObject item=q.optJSONObject(code);if(item!=null)rates.put(base+code,item.getDouble("usd")*fx);}
        return new JSONObject().put("rates",rates).put("base",base).toString();
    }
    static String fallback(String base)throws Exception{return provider(1,base,"");}
}
