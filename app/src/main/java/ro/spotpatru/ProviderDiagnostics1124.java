package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

/** Bounded provider-specific observations. No secrets, URLs, response bodies or exception messages.
 * Quote data is independent of authentication evidence; changing a key invalidates the latter. */
final class ProviderDiagnostics1124 {
    static final String SOURCES="sources1124", UPDATES="sourceUpdates1124";
    static final String NEVER="NEVER", RUNNING="RUNNING", OK="OK", PARTIAL="PARTIAL", STALE="STALE", FAILED="FAILED", SKIPPED="SKIPPED";
    static final String NONE="NONE", AUTH="AUTH", LIMIT="LIMIT", HTTP="HTTP", NETWORK="NETWORK", EMPTY="EMPTY", KEY="KEY", COOLDOWN="COOLDOWN", DAILY="DAILY", TIMEOUT="TIMEOUT", CONFIG="CONFIG";
    static boolean requiresKey(int source){return source==0||source==2||source==3;}
    static boolean supportsKey(int source){return requiresKey(source)||source==4;}
    static boolean eligible(int source,String key){return source>=0&&source<QuoteEngine.SOURCE_COUNT&&(!requiresKey(source)||key!=null&&!key.isEmpty());}
    static String error(Exception e){
        if(e instanceof Quotes.HttpError){int n=((Quotes.HttpError)e).status;return n==401||n==403?AUTH:n==429?LIMIT:HTTP;}
        return NETWORK;
    }
    static String stronger(String first,String next){if(AUTH.equals(first)||AUTH.equals(next))return AUTH;if(LIMIT.equals(first)||LIMIT.equals(next))return LIMIT;return NONE.equals(first)?next:first;}
    static JSONObject sanitizedQuotes(JSONObject incoming,int source,long at)throws JSONException{
        JSONObject out=new JSONObject();
        for(String code:QuoteEngine.METALS){JSONObject q=incoming.optJSONObject(code);if(!QuoteEngine.validQuote(q,at)||q.optInt("source",-1)!=source)continue;
            JSONObject item=new JSONObject().put("usd",q.getDouble("usd")).put("market",QuoteEngine.marketTime(q)).put("fetched",q.getLong("fetched")).put("source",source);
            if(q.optInt("delayMinutes1123")>0)item.put("delayMinutes1123",q.optInt("delayMinutes1123"));
            out.put(code,item);
        }return out;
    }
    static JSONObject observation(long rev,long at,boolean authenticated,String state,String reason)throws JSONException{
        return new JSONObject().put("revision",rev).put("at",at).put("authenticated",authenticated).put("state",state).put("reason",reason).put("elapsed",-1).put("received",new JSONObject());
    }
    static JSONObject outcome(long rev,long at,boolean authenticated,long elapsed,JSONObject received,String issue)throws JSONException{
        int valid=received.length(),fresh=0;boolean daily=false;
        for(String code:QuoteEngine.METALS){JSONObject q=received.optJSONObject(code);if(q!=null){if(QuoteEngine.fresh(q,at))fresh++;daily|=q.optInt("source",-1)==QuoteEngine.DAILY_SOURCE;}}
        String state=valid==0?FAILED:valid<QuoteEngine.METALS.length||!NONE.equals(issue)?PARTIAL:fresh==valid?OK:STALE;
        // A provider with an intentionally limited scope still has a partial metal coverage.
        if(valid==0&&NONE.equals(issue))issue=EMPTY;
        return observation(rev,at,authenticated,state,issue).put("elapsed",Math.max(0,elapsed)).put("received",received).put("fresh",fresh).put("daily",daily);
    }
    static JSONObject state(JSONObject root,int source){return QuoteEngine.obj(QuoteEngine.obj(root,SOURCES),String.valueOf(source));}
    static JSONObject quote(JSONObject root,int source,String code){
        JSONObject q=QuoteEngine.obj(QuoteEngine.obj(state(root,source),"quotes"),code);
        if(QuoteEngine.positive(q.optDouble("usd")))return q;
        // Migration: only the previously displayed vendor for each metal is recoverable.
        JSONObject active=QuoteEngine.obj(QuoteEngine.obj(root,"metals"),code);
        return active.optInt("source",-1)==source?active:new JSONObject();
    }
    static JSONObject attempt(JSONObject root,int source,long revision){
        JSONObject a=QuoteEngine.obj(state(root,source),"attempt");return a.optLong("revision",-1)==revision?a:new JSONObject();
    }
    static JSONObject decision(JSONObject root,int source,long revision){
        JSONObject a=QuoteEngine.obj(state(root,source),"decision");return a.optLong("revision",-1)==revision?a:new JSONObject();
    }
    static String keyState(int source,boolean configured,JSONObject attempt){
        if(!supportsKey(source)||!configured&&!requiresKey(source))return "PUBLIC";
        if(!configured)return "MISSING";
        if(!attempt.optBoolean("authenticated"))return "UNVERIFIED";
        if(AUTH.equals(attempt.optString("reason")))return "REJECTED";
        return QuoteEngine.obj(attempt,"received").length()>0?"VALID":"UNVERIFIED";
    }
    static void merge(SharedPreferences prefs,JSONObject root,JSONObject incoming,long now)throws JSONException{
        JSONObject stores=QuoteEngine.obj(root,SOURCES),active=QuoteEngine.obj(root,"metals"),updates=QuoteEngine.obj(incoming,UPDATES);
        // Seed prior version's displayed quotes without inventing validation status.
        for(String code:QuoteEngine.METALS){JSONObject q=active.optJSONObject(code);if(!QuoteEngine.validQuote(q,now))continue;int source=q.optInt("source");
            JSONObject store=QuoteEngine.obj(stores,String.valueOf(source)),quotes=QuoteEngine.obj(store,"quotes");
            if(QuoteEngine.newer(q,quotes.optJSONObject(code)))quotes.put(code,q);
            store.put("quotes",quotes);stores.put(String.valueOf(source),store);
        }
        for(int source=0;source<QuoteEngine.SOURCE_COUNT;source++){
            String index=String.valueOf(source);JSONObject next=updates.optJSONObject(index);if(next==null)continue;
            long rev=next.optLong("revision",-1);if(rev!=ProviderBackoff.revision(prefs,source))continue;
            JSONObject store=QuoteEngine.obj(stores,index),quotes=QuoteEngine.obj(store,"quotes");long when=next.optLong("at");
            JSONObject last=QuoteEngine.obj(store,"decision");if(when<=0||when<last.optLong("at")||when>now+300000)continue;
            // A deadline may return a snapshot during the network attempt. Do not report a live connection.
            if(RUNNING.equals(next.optString("state"))){
                JSONObject received=sanitizedQuotes(QuoteEngine.obj(next,"received"),source,now);
                next=outcome(rev,now,next.optBoolean("authenticated"),Math.max(0,now-when),received,TIMEOUT).put("probe",next.optBoolean("probe"));
            }
            JSONObject received=sanitizedQuotes(QuoteEngine.obj(next,"received"),source,now);
            for(String code:QuoteEngine.METALS){JSONObject q=received.optJSONObject(code);if(q!=null&&QuoteEngine.newer(q,quotes.optJSONObject(code)))quotes.put(code,q);}
            Insights1127.record(store,next);Policy1129.record(store,next);
            store.put("quotes",quotes).put("decision",next);
            if(!SKIPPED.equals(next.optString("state")))store.put("attempt",next);
            stores.put(index,store);
        }
        if(stores.length()>0)root.put(SOURCES,stores);
    }
    static String mismatch(JSONObject root,int preferred,String code,long revision,boolean fallback,boolean online,long now){
        JSONObject active=QuoteEngine.obj(QuoteEngine.obj(root,"metals"),code);
        if(!QuoteEngine.positive(active.optDouble("usd")))return "UNAVAILABLE";
        if(active.optInt("source",-1)==preferred)return QuoteEngine.fresh(active,now)?"SELECTED":"SAVED";
        if(!online)return "OFFLINE";
        JSONObject a=attempt(root,preferred,revision),d=decision(root,preferred,revision),r=QuoteEngine.obj(QuoteEngine.obj(a,"received"),code);
        if(SKIPPED.equals(d.optString("state")))return d.optString("reason",COOLDOWN);
        if(QuoteEngine.positive(r.optDouble("usd"))&&QuoteEngine.marketTime(r)<QuoteEngine.marketTime(active))return "OLDER";
        if(a.length()==0)return "UNVERIFIED";
        if(!NONE.equals(a.optString("reason",NONE)))return a.optString("reason");
        if(!QuoteEngine.positive(r.optDouble("usd")))return "NO_METAL";
        if(a.optBoolean("probe"))return "PROBE_ONLY";
        return fallback?"FALLBACK":"OTHER_SAVED";
    }
}
