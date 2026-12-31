package ro.spotpatru;
import org.json.*;
import org.junit.Test;
import java.time.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class Consolidation1112Test {
    @Test public void httpRetryAfterAndProviderIsolation(){
        ProviderBackoff b=new ProviderBackoff();
        b.configuration(1,"a");b.configuration(2,"b");
        long now=10000;
        assertEquals(120000,Quotes.retryAfter("120",now));
        assertEquals(0,Quotes.retryAfter("invalid",now));
        b.failed(1,now,new Quotes.HttpError(429,3600000));
        assertFalse(b.allowed(1,now+3599999));assertTrue(b.allowed(2,now));
        b.configuration(2,"changed");assertFalse(b.allowed(1,now+1000));
        b.configuration(1,"a");assertFalse(b.allowed(1,now+1000));
        b.configuration(1,"new");assertTrue(b.allowed(1,now));
    }
    @Test public void rateLimitStopsPerMetalRequestsAndKeepsPartial()throws Exception{
        AtomicInteger calls=new AtomicInteger(),limited=new AtomicInteger();
        JSONObject out=Quotes.usd(1,"",(u,h,k)->{
            if(calls.incrementAndGet()==2)throw new Quotes.HttpError(429,900000);
            return new JSONObject().put("price",3000).put("updatedAt",Instant.now().toString());
        },q->{},e->limited.incrementAndGet());
        assertEquals(2,calls.get());assertEquals(1,limited.get());assertTrue(out.has("XAU"));assertEquals(1,out.length());
    }
    @Test public void partialProgressSurvivesDeadline()throws Exception{
        RefreshCoordinator c=new RefreshCoordinator(()->1L);
        try{
            JSONObject out=c.bounded(b->{b.publish(new JSONObject().put("metals",new JSONObject().put("XAU",new JSONObject().put("usd",3000))));Thread.sleep(1500);return new JSONObject();},300);
            assertTrue(out.getJSONObject("metals").has("XAU"));
        }finally{c.closeForTest();}
    }
    @Test public void staleAndDailyAreNotComplete()throws Exception{
        long now=QuoteEngine.now();JSONObject m=new JSONObject();
        for(String code:QuoteEngine.METALS)m.put(code,new JSONObject().put("usd",1000).put("market",now-3*QuoteEngine.HOUR).put("fetched",now).put("source",1));
        JSONObject response=new JSONObject().put("metals",m);
        assertEquals(RefreshCoordinator.State.STALE,QuoteEngine.classify(response,now));
        m.getJSONObject("XAU").put("source",5).put("market",now);
        assertEquals(RefreshCoordinator.State.STALE,QuoteEngine.classify(response,now));
        m.remove("XAG");assertEquals(RefreshCoordinator.State.PARTIAL,QuoteEngine.classify(response,now));
    }
    @Test public void fxGraceIncludesWeekendNotMultipleMissedBusinessDays(){
        long friday=Instant.parse("2026-07-10T00:00:00Z").toEpochMilli();
        assertTrue(QuoteEngine.fxMarketFresh(friday,Instant.parse("2026-07-12T18:00:00Z").toEpochMilli()));
        assertTrue(QuoteEngine.fxMarketFresh(friday,Instant.parse("2026-07-13T18:00:00Z").toEpochMilli()));
        assertFalse(QuoteEngine.fxMarketFresh(friday,Instant.parse("2026-07-14T18:00:00Z").toEpochMilli()));
    }
    @Test public void attachmentDigestValidation()throws Exception{
        byte[] bytes={1,2,3};JSONObject entry=new JSONObject().put("sha256",PortableBackup.digest(bytes));
        PortableBackup.verifyAttachment(entry,bytes);PortableBackup.verifyAttachment(new JSONObject(),bytes);
        try{PortableBackup.verifyAttachment(entry,new byte[]{1,2,4});fail("Corruption accepted");}catch(java.io.IOException expected){}
    }
}
