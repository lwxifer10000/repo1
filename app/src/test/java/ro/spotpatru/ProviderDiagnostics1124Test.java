package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class ProviderDiagnostics1124Test {
    private JSONObject quote(int source,long t,double value)throws Exception{return new JSONObject().put("source",source).put("usd",value).put("market",t).put("fetched",t);}
    private JSONObject metals(JSONObject q)throws Exception{return new JSONObject().put("XAU",q);}
    private JSONObject update(int source,JSONObject record)throws Exception{return new JSONObject().put(ProviderDiagnostics1124.UPDATES,new JSONObject().put(String.valueOf(source),record));}
    private SharedPreferences prefs(){return new EngineTest().prefs();}
    private JSONObject outcome(int source,long rev,long t,double v)throws Exception{return ProviderDiagnostics1124.outcome(rev,t,true,100,metals(quote(source,t,v)),ProviderDiagnostics1124.NONE);}
    @Test public void priorActiveCacheMigratesWithoutInventingAuthentication()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();
        p.edit().putString(QuoteEngine.CACHE,new JSONObject().put("metals",metals(quote(0,t,3000))).toString()).apply();
        JSONObject root=QuoteEngine.read(p);assertEquals(3000,ProviderDiagnostics1124.quote(root,0,"XAU").getDouble("usd"),0);
        assertEquals("UNVERIFIED",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.attempt(root,0,0)));
        QuoteEngine.merge(p,new JSONObject());assertEquals(3000,ProviderDiagnostics1124.quote(QuoteEngine.read(p),0,"XAU").getDouble("usd"),0);
    }
    @Test public void comparisonKeepsSourceCacheAndDoesNotMutateActivePrice()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();
        QuoteEngine.merge(p,new JSONObject().put("metals",metals(quote(1,t,3000))));
        QuoteEngine.merge(p,update(0,outcome(0,0,t-1000,3010).put("probe",true)));
        JSONObject root=QuoteEngine.read(p);assertEquals("OLDER",ProviderDiagnostics1124.mismatch(root,0,"XAU",0,true,true,t));
        assertEquals(3000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);
        assertEquals(3010,ProviderDiagnostics1124.quote(root,0,"XAU").getDouble("usd"),0);
        assertEquals(3000,ProviderDiagnostics1124.quote(root,1,"XAU").getDouble("usd"),0);
    }
    @Test public void selectedSourceCanReplaceWithNewerQuoteWithoutLosingPriorProvider()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();QuoteEngine.merge(p,new JSONObject().put("metals",metals(quote(1,t-1000,3000))));
        QuoteEngine.merge(p,update(0,outcome(0,0,t,3020)).put("metals",metals(quote(0,t,3020))));
        JSONObject root=QuoteEngine.read(p);assertEquals(0,QuoteEngine.entry(p,"XAU").getInt("source"));assertEquals("SELECTED",ProviderDiagnostics1124.mismatch(root,0,"XAU",0,true,true,t));
        assertEquals(3000,ProviderDiagnostics1124.quote(root,1,"XAU").getDouble("usd"),0);
    }
    @Test public void authenticationRevisionNeverReusesOldValidationEvidence()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();QuoteEngine.merge(p,update(0,outcome(0,0,t,3000)));
        assertEquals("VALID",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.attempt(QuoteEngine.read(p),0,0)));
        p.edit().putLong(ProviderBackoff.revisionName(0),1).apply();
        QuoteEngine.merge(p,update(0,outcome(0,0,t+1000,9000)));
        JSONObject root=QuoteEngine.read(p);assertEquals("UNVERIFIED",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.attempt(root,0,1)));assertEquals(3000,ProviderDiagnostics1124.quote(root,0,"XAU").getDouble("usd"),0);
    }
    @Test public void deniedKeyAndQuotaAreNotReportedAsValid()throws Exception{
        long t=QuoteEngine.now();JSONObject denied=ProviderDiagnostics1124.outcome(0,t,true,50,new JSONObject(),ProviderDiagnostics1124.error(new Quotes.HttpError(401)));
        assertEquals("REJECTED",ProviderDiagnostics1124.keyState(0,true,denied));assertEquals("AUTH",ProviderDiagnostics1124.error(new Quotes.HttpError(403)));
        assertEquals("LIMIT",ProviderDiagnostics1124.error(new Quotes.HttpError(429)));assertEquals("UNVERIFIED",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.outcome(0,t,true,0,new JSONObject(),"LIMIT")));
        assertEquals("PUBLIC",ProviderDiagnostics1124.keyState(4,false,denied));assertEquals("MISSING",ProviderDiagnostics1124.keyState(0,false,denied));
    }
    @Test public void cooldownPreservesLastResultAndExplainsFallback()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();QuoteEngine.merge(p,new JSONObject().put("metals",metals(quote(1,t,3000))));
        QuoteEngine.merge(p,update(0,outcome(0,0,t,3010)));
        QuoteEngine.merge(p,update(0,ProviderDiagnostics1124.observation(0,t+1,true,ProviderDiagnostics1124.SKIPPED,ProviderDiagnostics1124.COOLDOWN)));
        JSONObject root=QuoteEngine.read(p);assertEquals("VALID",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.attempt(root,0,0)));assertEquals("COOLDOWN",ProviderDiagnostics1124.mismatch(root,0,"XAU",0,true,true,t+1));
        assertEquals(3010,ProviderDiagnostics1124.quote(root,0,"XAU").getDouble("usd"),0);
    }
    @Test public void olderSourceQuoteCannotCorruptCacheAndUnknownResponsesAreSanitized()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();QuoteEngine.merge(p,update(0,outcome(0,0,t,3000)));
        JSONObject raw=metals(quote(0,t-1000,1000).put("key","sensitive").put("response","private"));
        raw.put("XAG",quote(1,t,100));raw.put("XPD",quote(0,t+QuoteEngine.HOUR,100));
        JSONObject clean=ProviderDiagnostics1124.sanitizedQuotes(raw,0,t);assertEquals(1,clean.length());assertFalse(clean.toString().contains("sensitive"));assertFalse(clean.toString().contains("private"));
        QuoteEngine.merge(p,update(0,ProviderDiagnostics1124.outcome(0,t+1,true,20,clean,"NONE")));
        assertEquals(3000,ProviderDiagnostics1124.quote(QuoteEngine.read(p),0,"XAU").getDouble("usd"),0);
    }
    @Test public void deadlineDoesNotClaimSuccessAndDailyNeverClaimsLive()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();JSONObject a=ProviderDiagnostics1124.observation(0,t,true,"RUNNING","NONE").put("received",metals(quote(0,t,3000)));
        QuoteEngine.merge(p,update(0,a));JSONObject result=ProviderDiagnostics1124.attempt(QuoteEngine.read(p),0,0);
        assertEquals("PARTIAL",result.getString("state"));assertEquals("TIMEOUT",result.getString("reason"));assertEquals(1,result.getInt("fresh"));
        JSONObject daily=ProviderDiagnostics1124.outcome(0,t,false,12,metals(quote(5,t,3000)),"NONE");assertEquals(0,daily.getInt("fresh"));assertTrue(daily.getBoolean("daily"));
    }
}
