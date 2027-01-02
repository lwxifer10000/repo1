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
        final long retryAfter;
        HttpError(int status){this(status,0);}
        HttpError(int status,long retryAfter){super("Quote endpoint HTTP "+status);this.status=status;this.retryAfter=retryAfter;}
        boolean stopProvider(){return status==401||status==403||status==429||status==503;}
    }
    static long retryAfter(String header,long now){
        if(header==null)return 0;
        try{return Math.min(7*24*QuoteEngine.HOUR,Math.max(0,Math.multiplyExact(Long.parseLong(header.trim()),1000L)));}catch(Exception ignored){}
        try{return Math.min(7*24*QuoteEngine.HOUR,Math.max(0,java.time.ZonedDateTime.parse(header,java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-now));}catch(Exception ignored){return 0;}
    }
    /** Monotonic per-refresh deadline, shared across every provider and fallback. */
    static final class Budget {
        long limit=-1,remainingQuota=-1;int calls;
        static long count(String v){return v!=null&&v.matches("[0-9]{1,14}")?Long.parseLong(v):-1;}
        private final long deadline;
        private volatile boolean cancelled;
        private volatile String progress;
        private final java.util.concurrent.atomic.AtomicReference<HttpsURLConnection> active=new java.util.concurrent.atomic.AtomicReference<>();
        void attach(HttpsURLConnection c)throws IOException{active.set(c);if(cancelled){active.compareAndSet(c,null);c.disconnect();throw new IOException("Request cancelled");}}
        void detach(HttpsURLConnection c){active.compareAndSet(c,null);}
        synchronized void publish(JSONObject snapshot){if(!cancelled)progress=snapshot.toString();}
        synchronized JSONObject partial(){return progress==null?null:QuoteEngine.objJson(progress);}
        Budget(long millis){deadline=System.nanoTime()+java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(millis);}
        int remaining(int cap)throws IOException{
            long ns=deadline-System.nanoTime();if(cancelled||Thread.currentThread().isInterrupted()||ns<=0)throw new IOException("Request deadline");
            return (int)Math.max(1,Math.min(cap,java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(ns)));
        }
        boolean available(){try{remaining(1);return true;}catch(IOException e){return false;}}
        synchronized void cancel(){cancelled=true;HttpsURLConnection c=active.getAndSet(null);if(c!=null){Thread closer=new Thread(c::disconnect,"metal-network-cancel");closer.setDaemon(true);closer.start();}}
    }
    static JSONObject get(String url)throws Exception{return request(url,null,"");}
    static JSONObject request(String url,String header,String key)throws Exception{return request(url,header,key,new Budget(24000));}
    static JSONObject request(String url,String header,String key,Budget budget)throws Exception {
        int connect=budget.remaining(10000);HttpsURLConnection c=SecureEndpoint.connect(url,header);
        try{budget.attach(c);c.setRequestProperty("User-Agent","MetalPrices/11.24 (Android)");c.setRequestProperty("Accept",url.equals(HAWK)?"text/csv":"application/json");c.setConnectTimeout(connect);c.setReadTimeout(budget.remaining(12000));c.setInstanceFollowRedirects(false);if(header!=null)c.setRequestProperty(header,key);
            budget.calls++;int status=c.getResponseCode();
            budget.limit=Budget.count(c.getHeaderField("X-RateLimit-Limit"));
            budget.remainingQuota=Budget.count(c.getHeaderField("X-RateLimit-Remaining"));budget.remaining(12000);if(status<200||status>=300)throw new HttpError(status,retryAfter(c.getHeaderField("Retry-After"),QuoteEngine.now()));
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[4096];while(true){c.setReadTimeout(budget.remaining(12000));int n=in.read(b);if(n==-1)break;if(out.size()+n>(url.equals(HAWK)?65536:8_000_000))throw new IOException("Response too large");out.write(b,0,n);}budget.remaining(1);return url.equals(HAWK)?hawk(out.toString("UTF-8")):new JSONObject(out.toString("UTF-8"));
            }
        }catch(HttpError e){throw e;}catch(IOException e){throw new IOException("Quote network request failed");}finally{budget.detach(c);c.disconnect();}
    }
    static final String HAWK="https://ouncehawk.com/csv/precious-metals-spot.csv";
    static JSONObject hawk(String csv)throws IOException,JSONException{
        String[] lines=csv.replace("\ufeff","").replace("\"","").split("\\r?\\n");
        if(lines.length<2||!lines[0].trim().equals("symbol,metal,spot_usd_oz,price_per_gram_usd,price_per_kg_usd,best_dealer_premium_pct,updated_utc,source_url"))throw new IOException("Unexpected CSV");
        JSONObject result=new JSONObject();
        for(int i=1;i<lines.length;i++){
            String[] fields=lines[i].split(",",-1);
            if(fields.length!=8||!java.util.Arrays.asList(QuoteEngine.METALS).contains(fields[0])||!fields[7].startsWith("https://ouncehawk.com/"))continue;
            if(result.has(fields[0]))throw new IOException("Duplicate quote");
            if(QuoteEngine.parseTime(fields[6])<=0)continue;
            try{
                double oz=Double.parseDouble(fields[2]),grams=Double.parseDouble(fields[3]);
                if(!QuoteEngine.positive(grams)||Math.abs(oz/31.1034768-grams)>Math.max(.011,.001*grams))continue;
                put(result,fields[0],oz,fields[6],7);
            }catch(NumberFormatException ignored){}
        }
        return result;
    }
    static void put(JSONObject out,String code,double value,Object timestamp,int source)throws JSONException{
        long market=QuoteEngine.parseTime(timestamp),now=QuoteEngine.now();
        if(!QuoteEngine.positive(value)||market<0||market>now+300000)return;
        out.put(code,new JSONObject().put("usd",value).put("market",market).put("fetched",now).put("source",source));
    }
    static JSONObject usd(int source,String key)throws Exception{return usd(source,key,Quotes::request);}
    static JSONObject usd(int source,String key,Transport transport)throws Exception{return usd(source,key,transport,q->{},e->{});}
    interface Progress {void accept(JSONObject quotes)throws Exception;}
    interface Failure {void accept(Exception error);}
    static JSONObject usd(int source,String key,Transport transport,Progress progress,Failure failure)throws Exception{
        JSONObject out=new JSONObject();String[] codes=QuoteEngine.METALS,names={"gold","silver","palladium","platinum"};
        if(source==0){
            JSONObject root=transport.request("https://api.metalpriceapi.com/v1/latest?base=USD&currencies=XAU,XAG,XPD,XPT","X-API-KEY",key);
            if(!root.optBoolean("success")||!"USD".equals(root.optString("base")))throw new IOException("Invalid response");
            JSONObject r=root.getJSONObject("rates");
            for(String code:codes){double v=r.optDouble("USD"+code);if(!QuoteEngine.positive(v)){double inverse=r.optDouble(code);if(QuoteEngine.positive(inverse))v=1/inverse;}put(out,code,v,root.opt("timestamp"),source);}
        }else if(source==1){
            for(String code:codes)try{JSONObject q=transport.request("https://api.gold-api.com/price/"+code,null,"");if(!code.equals(q.optString("symbol",code)))continue;put(out,code,q.optDouble("price"),q.opt("updatedAt"),source);progress.accept(out);}catch(Exception e){failure.accept(e);if(e instanceof HttpError&&((HttpError)e).stopProvider()||Thread.currentThread().isInterrupted())break;}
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
                put(out,code,q.optDouble("price"),q.opt("timestamp"),source);progress.accept(out);
            }catch(Exception e){failure.accept(e);if(e instanceof HttpError&&((HttpError)e).stopProvider()||Thread.currentThread().isInterrupted())break;}
        }else if(source==4){
            String header=key.isEmpty()?null:"Authorization",token=key.isEmpty()?"":"Bearer "+key;
            boolean individual=false;
            try{JSONObject root=transport.request("https://api.goldprice.dev/v1/prices",header,token);parseGoldPrice1123(root,out,null);progress.accept(out);individual=out.length()==0;}
            catch(HttpError ex){if(ex.status!=400&&ex.status!=404&&ex.status!=410)throw ex;individual=true;}
            catch(JSONException ex){individual=true;}
            if(individual)for(String code:codes)try{
                parseGoldPrice1123(transport.request("https://api.goldprice.dev/v1/prices?symbol="+code+"-USD-SPOT",header,token),out,code);progress.accept(out);
            }catch(Exception e){failure.accept(e);if(e instanceof HttpError&&((HttpError)e).stopProvider()||Thread.currentThread().isInterrupted())break;}
        }else if(source==5){
            JSONObject m=transport.request("https://ounceprice.com/data/spot.json",null,"").getJSONObject("metals");for(int i=0;i<4;i++){JSONObject record=m.optJSONObject(names[i]);JSONObject q=record==null?null:record.optJSONObject("latest");if(q!=null)put(out,codes[i],q.optDouble("usd"),q.opt("date"),source);}
        }else if(source==6){
            JSONObject root=transport.request("https://xaus.com/api/v1/spot?currency=USD&unit=oz&compact=1",null,"");
            JSONObject x=root.getJSONObject("xau");
            if(!"USD".equals(x.optString("currency"))||!"troy_oz".equals(x.optString("unit"))||!QuoteEngine.positive(root.optDouble("spot_usd_oz")))throw new IOException("Invalid XAUS quote");
            if(!root.optBoolean("stale",true)&&"fresh".equals(root.optJSONObject("data_state")==null?"":root.getJSONObject("data_state").optString("status"))){
                long at=QuoteEngine.parseTime(root.opt("price_as_of"));if(at>0)put(out,"XAU",root.optDouble("spot_usd_oz"),at,source);
            }
            // Silver has no independently documented quote timestamp; do not call it fresh spot.
        }else if(source==7){
            JSONObject values=transport.request(HAWK,null,"");
            for(String code:codes)if(values.has(code))out.put(code,values.getJSONObject(code));
        }else throw new IOException("Unknown provider");
        if(out.length()==0)throw new IOException("No valid quotes");progress.accept(out);return out;
    }
    static void parseGoldPrice1123(JSONObject root,JSONObject out,String requested)throws Exception{
        JSONArray a=root.getJSONArray("symbols");int delay=Math.max(0,root.optInt("delayed_minutes",0));
        for(int i=0;i<a.length();i++){JSONObject q=a.getJSONObject(i);String code=q.optString("symbol");
            if(requested!=null&&!requested.equals(code)||!java.util.Arrays.asList(QuoteEngine.METALS).contains(code)||!"USD".equals(q.optString("quote_currency"))||!"troy_ounce".equals(q.optString("unit"))||!"spot".equals(q.optString("contract_type"))||q.optBoolean("is_stale",true)||QuoteEngine.parseTime(q.opt("computed_at"))<=0)continue;
            put(out,code,q.optDouble("price"),q.opt("computed_at"),4);if(out.has(code))out.getJSONObject(code).put("delayMinutes1123",delay);
        }
    }
    // Health probes and backward compatibility: returns normalized rates only.
    static String provider(int source,String base,String key)throws Exception{
        JSONObject q=usd(source,key),rates=new JSONObject();double fx=base.equals("USD")?1:QuoteEngine.fx().getDouble(base);
        for(String code:QuoteEngine.METALS){JSONObject item=q.optJSONObject(code);if(item!=null)rates.put(base+code,item.getDouble("usd")*fx);}
        return new JSONObject().put("rates",rates).put("base",base).toString();
    }
    static String fallback(String base)throws Exception{return provider(1,base,"");}
}
