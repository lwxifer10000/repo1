package ro.spotpatru;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Consolidation1115Test {
    @Test public void restrictCredentialDestinationsAndRejectLookalikes()throws Exception{
        assertEquals("api.metalpriceapi.com",SecureEndpoint.url("https://api.metalpriceapi.com/v1/latest","X-API-KEY").getHost());
        assertEquals("query1.finance.yahoo.com",SecureEndpoint.url("https://query1.finance.yahoo.com/v8/finance/chart/GC%3DF",null).getHost());
        for(String url:new String[]{"http://api.metalpriceapi.com/","https://api.metalpriceapi.com.evil.example/","https://api.metalpriceapi.com@evil.example/","https://evil.example/","https://api.metalpriceapi.com:444/","https://api.metalpriceapi.com/#frag","file:///data/test"}){
            try{SecureEndpoint.url(url,null);fail("Unexpected allowed destination");}catch(IOException expected){}
        }
        try{SecureEndpoint.url("https://api.gold-api.com/price/XAU","X-API-KEY");fail("Cross-provider token");}catch(IOException expected){}
    }
    private static JSONObject parse(byte[] plain)throws Exception{return new JSONObject(new String(plain,StandardCharsets.UTF_8));}
    @Test public void canonicalStreamCompatibleWithPreviousEnvelope()throws Exception{
        JSONObject root=new JSONObject().put("name","Test aur é 🚀").put("data","ABcd1234".repeat(20000));
        char[] pw="synthetic-only".toCharArray();byte[] archive=BackupCodec.encode(root,pw).getBytes(StandardCharsets.UTF_8);
        assertTrue(StreamingEnvelope.canonical(new ByteArrayInputStream(archive)));
        assertFalse(StreamingEnvelope.canonical(new ByteArrayInputStream("{}".getBytes(StandardCharsets.UTF_8))));
        assertEquals(root.toString(),StreamingEnvelope.read(new ByteArrayInputStream(archive),archive.length,pw,Consolidation1115Test::parse).toString());
        assertEquals(root.toString(),BackupCodec.decode(new JSONObject(new String(archive,StandardCharsets.UTF_8)),pw).toString());
    }
    @Test public void canonicalStreamNeverParsesUnauthenticatedOrTrailingData()throws Exception{
        byte[] archive=BackupCodec.encode(new JSONObject().put("holdings","synthetic"),"fixture".toCharArray()).getBytes(StandardCharsets.US_ASCII);byte[] tampered=archive.clone();int index=new String(tampered,StandardCharsets.US_ASCII).indexOf("\"payload\":\"")+11;tampered[index]=(byte)(tampered[index]=='A'?'B':'A');
        AtomicBoolean parsed=new AtomicBoolean();BackupCodec.Decoder decoder=bytes->{parsed.set(true);return parse(bytes);};
        byte[] trailing=java.util.Arrays.copyOf(archive,archive.length+1);trailing[trailing.length-1]='x';
        for(byte[] malformed:new byte[][]{tampered,trailing,java.util.Arrays.copyOf(archive,archive.length-2)}){
            try{StreamingEnvelope.read(new ByteArrayInputStream(malformed),1024,"fixture".toCharArray(),decoder);fail("Invalid archive");}catch(Exception expected){}
            assertFalse(parsed.get());
        }
        try{StreamingEnvelope.read(new ByteArrayInputStream(archive),archive.length-1,"fixture".toCharArray(),decoder);fail("Size limit");}catch(IOException expected){}
        assertFalse(parsed.get());
    }
    @Test public void rejectMalformedProviderUpdatesWithoutDestroyingCache()throws Exception{
        android.content.SharedPreferences p=new EngineTest().prefs();long t=QuoteEngine.now();
        JSONObject valid=new JSONObject().put("source",1).put("usd",1000).put("market",t).put("fetched",t);
        JSONObject fx=new JSONObject().put("RON",4.5).put("EUR",.9).put("market",t).put("fetched",t);
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",valid)).put("fx",fx));
        JSONObject bad=new JSONObject(valid.toString()).put("market",t+24*QuoteEngine.HOUR).put("usd",2);
        JSONObject badFx=new JSONObject(fx.toString()).put("RON",-5).put("fetched",t+1000);
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",bad)).put("fx",badFx));
        assertEquals(1000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);assertEquals(4.5,QuoteEngine.snapshot(p).ron,0);
        assertEquals(RefreshCoordinator.State.UNAVAILABLE,QuoteEngine.classify(new JSONObject().put("metals",new JSONObject().put("XAU",bad)),t));
    }
    @Test public void immediateOfflineAndReconnectOutsideCooldown()throws Exception{
        android.content.SharedPreferences p=new EngineTest().prefs();AtomicLong clock=new AtomicLong(1000);RefreshCoordinator c=new RefreshCoordinator(clock::get);AtomicInteger loads=new AtomicInteger();
        long t=QuoteEngine.now();JSONObject metals=new JSONObject();for(String code:QuoteEngine.METALS)metals.put(code,new JSONObject().put("source",1).put("usd",1000).put("market",t).put("fetched",t));
        JSONObject response=new JSONObject().put("metals",metals).put("fx",new JSONObject().put("RON",4.5).put("EUR",.9).put("market",t).put("fetched",t));
        RefreshCoordinator.Loader loader=b->{loads.incrementAndGet();return response;};
        try{assertEquals(RefreshCoordinator.State.COMPLETE,c.run(p,"a",15,true,true,loader).state);clock.addAndGet(100);
            assertEquals(RefreshCoordinator.Reason.OFFLINE,c.run(p,"a",15,true,false,loader).reason);assertEquals(1,loads.get());
            assertEquals(RefreshCoordinator.State.COMPLETE,c.run(p,"a",15,true,true,loader).state);assertEquals(2,loads.get());
        }finally{c.closeForTest();}
    }
    @Test public void validUpdatesRecoverFromFutureDatedLegacyCache()throws Exception{
        android.content.SharedPreferences p=new EngineTest().prefs();long t=QuoteEngine.now(),future=t+24*QuoteEngine.HOUR;
        JSONObject poisoned=new JSONObject().put("source",1).put("usd",2000).put("market",future).put("fetched",future);
        JSONObject badFx=new JSONObject().put("RON",7).put("EUR",1.2).put("market",future).put("fetched",future);
        p.edit().putString(QuoteEngine.CACHE,new JSONObject().put("metals",new JSONObject().put("XAU",poisoned)).put("fx",badFx).toString()).apply();
        JSONObject good=new JSONObject().put("source",1).put("usd",1000).put("market",t).put("fetched",t);
        JSONObject goodFx=new JSONObject().put("RON",4.5).put("EUR",.9).put("market",t).put("fetched",t);
        // Bad or absent updates must not erase the existing display cache.
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",poisoned)));
        assertEquals(2000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",good)).put("fx",goodFx));
        assertEquals(1000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);assertEquals(4.5,QuoteEngine.snapshot(p).ron,0);
        assertTrue(QuoteEngine.positive(QuoteEngine.price(p,"XAU","RON",true)));
        JSONObject older=new JSONObject(good.toString()).put("market",t-1000).put("usd",500);
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",older)));
        assertEquals(1000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);
    }
    @Test public void automaticReconnectDoesNotWaitForOfflineBackoff()throws Exception{
        android.content.SharedPreferences p=new EngineTest().prefs();AtomicLong clock=new AtomicLong(1000);RefreshCoordinator c=new RefreshCoordinator(clock::get);AtomicInteger loads=new AtomicInteger();
        long t=QuoteEngine.now();JSONObject metals=new JSONObject();for(String code:QuoteEngine.METALS)metals.put(code,new JSONObject().put("source",1).put("usd",1000).put("market",t).put("fetched",t));
        JSONObject result=new JSONObject().put("metals",metals).put("fx",new JSONObject().put("RON",4.5).put("EUR",.9).put("market",t).put("fetched",t));
        RefreshCoordinator.Loader loader=b->{loads.incrementAndGet();return result;};
        try{assertEquals(RefreshCoordinator.Reason.OFFLINE,c.run(p,"a",15,false,false,loader).reason);
            clock.addAndGet(100);assertEquals(RefreshCoordinator.State.COMPLETE,c.run(p,"a",15,false,true,loader).state);assertEquals(1,loads.get());
            clock.addAndGet(100);c.run(p,"a",15,false,true,loader);assertEquals(1,loads.get());
        }finally{c.closeForTest();}
    }
    @Test public void providerRejectsNegativeMarketTime()throws Exception{
        JSONObject out=Quotes.usd(1,"",(url,header,key)->new JSONObject().put("price",1000).put("updatedAt",url.endsWith("XAU")?-1:QuoteEngine.now()/1000));
        assertFalse(out.has("XAU"));assertEquals(3,out.length());
    }
    @Test public void chartDecimationPreservesBothExtremaAndEndpoints()throws Exception{
        JSONArray rows=new JSONArray();for(int i=1;i<=20000;i++)rows.put(new JSONObject().put("time",i*900000L).put("value",i==12341?999999:i==19000?1:100).put("cost",i==3421?888888:i==8412?2:80));
        PortfolioViewData.HistoryGraph g=new PortfolioViewData.HistoryGraph(rows);
        assertTrue(g.times.length<=PortfolioViewData.HistoryGraph.MAX_RENDER_POINTS);assertEquals(1,g.min,0);assertEquals(999999,g.max,0);
        assertTrue(java.util.Arrays.stream(g.costs).anyMatch(v->v==888888));assertTrue(java.util.Arrays.stream(g.costs).anyMatch(v->v==2));assertEquals(900000,g.times[0]);assertEquals(20000*900000L,g.times[g.times.length-1]);assertEquals(20000,rows.length());
    }
    @Test public void malformedLegacyReferencesAndAmbiguousAliasesRejected()throws Exception{
        assertTrue(PortableBackup.safeLegacyReference("content://com.android.providers.downloads.documents/document/12"));
        assertFalse(PortableBackup.safeLegacyReference("file:///data/data/ro.spotpatru/shared_prefs/quotes.xml"));assertFalse(PortableBackup.safeLegacyReference("https://example.com/image.jpg"));
        JSONObject ambiguous=new JSONObject().put("holdings",new JSONArray()).put("alerts",new JSONArray()).put("hold33",new JSONArray());
        try{PortableBackup.validate(ambiguous);fail("Ambiguous collections");}catch(JSONException expected){}
    }
}
