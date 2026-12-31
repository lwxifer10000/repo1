package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;
import org.junit.Test;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

public class RefreshCoordinatorTest {
    private SharedPreferences prefs(){return new EngineTest().prefs();}
    private JSONObject quote(long market,long fetched,double value)throws Exception{return new JSONObject().put("source",1).put("usd",value).put("market",market).put("fetched",fetched);}
    private JSONObject response(int count)throws Exception{long t=QuoteEngine.now();JSONObject m=new JSONObject();for(int i=0;i<count;i++)m.put(QuoteEngine.METALS[i],quote(t,t,3000+i));return new JSONObject().put("metals",m).put("fx",new JSONObject().put("market",t).put("fetched",t).put("RON",4.6).put("EUR",.92));}
    @Test public void sameTimestampOlderFetchCannotOverwrite()throws Exception{
        SharedPreferences p=prefs();long t=QuoteEngine.now();QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",quote(t,t,3000))));
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",quote(t,t-1,2000))));assertEquals(3000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);
    }
    @Test public void snapshotIsCoherentAndChangesAfterMerge()throws Exception{
        SharedPreferences p=prefs();QuoteEngine.merge(p,response(4));QuoteEngine.Snapshot s=QuoteEngine.snapshot(p);assertSame(s,QuoteEngine.snapshot(p));long t=QuoteEngine.now()+1000;
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",quote(t,t,2000))));assertNotSame(s,QuoteEngine.snapshot(p));assertEquals(3000/QuoteEngine.OZ,s.price("XAU","USD",true,t),1e-8);
    }
    @Test public void partialFailureBackoffAndRecovery()throws Exception{
        AtomicLong clock=new AtomicLong(1000);RefreshCoordinator c=new RefreshCoordinator(clock::get);SharedPreferences p=prefs();AtomicInteger calls=new AtomicInteger();
        try{RefreshCoordinator.Loader partial=b->{calls.incrementAndGet();return response(1);};assertEquals(RefreshCoordinator.State.PARTIAL,c.run(p,"a",15,false,true,partial).state);
            clock.addAndGet(30000);c.run(p,"a",15,false,true,partial);assertEquals(1,calls.get());clock.addAndGet(120000);
            assertEquals(RefreshCoordinator.State.PARTIAL,c.run(p,"a",15,false,true,partial).state);assertEquals(2,calls.get());clock.addAndGet(240001);
            assertEquals(RefreshCoordinator.State.COMPLETE,c.run(p,"a",15,false,true,b->response(4)).state);assertEquals(900000,RefreshCoordinator.delay(0,15));
        }finally{c.closeForTest();}
    }
    @Test public void foregroundAndBackgroundShareOneAttempt()throws Exception{
        RefreshCoordinator c=new RefreshCoordinator(()->System.nanoTime()/1_000_000L);SharedPreferences p=prefs();AtomicInteger calls=new AtomicInteger();CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);ExecutorService callers=Executors.newFixedThreadPool(2);
        try{RefreshCoordinator.Loader load=b->{calls.incrementAndGet();entered.countDown();assertTrue(release.await(3,TimeUnit.SECONDS));return response(4);};
            Future<?> first=callers.submit(()->c.run(p,"same",30,false,true,load));assertTrue(entered.await(3,TimeUnit.SECONDS));Future<?> second=callers.submit(()->c.run(p,"same",30,true,true,load));release.countDown();first.get(5,TimeUnit.SECONDS);second.get(5,TimeUnit.SECONDS);assertEquals(1,calls.get());
        }finally{release.countDown();callers.shutdownNow();c.closeForTest();}
    }
    @Test public void configurationChangeIsNotBlockedByPreviousBackoff()throws Exception{
        AtomicLong clock=new AtomicLong(1000);RefreshCoordinator c=new RefreshCoordinator(clock::get);SharedPreferences p=prefs();try{
            c.run(p,"a",60,false,false,b->{fail("Offline loader used");return null;});assertEquals(RefreshCoordinator.State.COMPLETE,c.run(p,"b",60,true,true,b->response(4)).state);
        }finally{c.closeForTest();}
    }
    @Test public void offlineDoesNotOverwriteExistingQuote()throws Exception{
        RefreshCoordinator c=new RefreshCoordinator(()->1000);SharedPreferences p=prefs();QuoteEngine.merge(p,response(4));try{assertEquals(RefreshCoordinator.State.UNAVAILABLE,c.run(p,"a",15,true,false,b->{fail();return null;}).state);assertEquals(3000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);}finally{c.closeForTest();}
    }
    @Test public void deadlineDoesNotReturnLateResult()throws Exception{
        RefreshCoordinator c=new RefreshCoordinator(()->1000);try{try{c.bounded(b->{Thread.sleep(1500);return response(4);},100);fail("deadline missed");}catch(java.io.IOException expected){} }finally{c.closeForTest();}
    }
    @Test public void fxCacheAndIntervalAge()throws Exception{
        SharedPreferences p=prefs();QuoteEngine.merge(p,response(4));long t=QuoteEngine.now();assertFalse(QuoteEngine.fxDue(p,t));assertTrue(QuoteEngine.fxDue(p,t+7*QuoteEngine.HOUR));assertTrue(QuoteEngine.dueIn(p,15,t+10*60_000)<=300000);assertEquals(0,QuoteEngine.dueIn(p,15,t+16*60_000));
    }
    @Test public void readBackDigestDetectsTruncation()throws Exception{byte[] bytes={1,2,3};PortableBackup.verifyBytes(bytes,bytes.clone());try{PortableBackup.verifyBytes(bytes,new byte[]{1,2});fail();}catch(java.io.IOException expected){}}

    @Test public void manualCooldownDistinguishesProviderFailureAndReconnect()throws Exception{
        AtomicLong clock=new AtomicLong(1000);RefreshCoordinator c=new RefreshCoordinator(clock::get);SharedPreferences p=prefs();AtomicInteger calls=new AtomicInteger();
        try{RefreshCoordinator.Loader unavailable=b->{calls.incrementAndGet();throw new java.io.IOException("Unavailable");};
            assertEquals(RefreshCoordinator.Reason.PROVIDERS,c.run(p,"a",15,true,true,unavailable).reason);
            clock.addAndGet(1000);assertEquals(RefreshCoordinator.Reason.PROVIDERS,c.run(p,"a",15,true,true,unavailable).reason);assertEquals(1,calls.get());
            clock.addAndGet(RefreshCoordinator.MANUAL_COOLDOWN);assertEquals(RefreshCoordinator.Reason.FX_ONLY,c.run(p,"a",15,true,true,b->response(0)).reason);
            clock.addAndGet(RefreshCoordinator.MANUAL_COOLDOWN);assertEquals(RefreshCoordinator.Reason.OFFLINE,c.run(p,"a",15,true,false,unavailable).reason);
            assertEquals(RefreshCoordinator.State.COMPLETE,c.run(p,"a",15,true,true,b->response(4)).state);
        }finally{c.closeForTest();}
    }
}
