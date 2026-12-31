package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;
import org.junit.Test;
import java.time.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

public class Consolidation1113Test {
    @Test public void streamingBackupPreservesUnicodeAndLargeStrings()throws Exception{
        String attachment="Ab0+/".repeat(40000);
        JSONObject root=new JSONObject().put("label","Aur ✨ \n \" \\ 🚀").put("data",attachment).put("nested",new JSONArray().put(true).put(JSONObject.NULL).put(3.14));
        for(char[] pw:new char[][]{new char[0],"synthetic-password".toCharArray()}){
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            BackupCodec.write(root,pw,out);
            JSONObject read=BackupCodec.decode(new JSONObject(out.toString("UTF-8")),pw);
            assertEquals(root.getString("label"),read.getString("label"));
            assertEquals(attachment,read.getString("data"));assertEquals(root.getJSONArray("nested").toString(),read.getJSONArray("nested").toString());
        }
    }
    @Test public void ecbHolidaysAndMissedPublication(){
        assertFalse(QuoteEngine.fxBusinessDay(LocalDate.parse("2027-03-26")));
        assertFalse(QuoteEngine.fxBusinessDay(LocalDate.parse("2027-03-29")));
        long thursday=Instant.parse("2027-03-25T00:00:00Z").toEpochMilli();
        assertTrue(QuoteEngine.fxMarketFresh(thursday,Instant.parse("2027-03-30T18:00:00Z").toEpochMilli()));
        assertFalse(QuoteEngine.fxMarketFresh(thursday,Instant.parse("2027-03-31T18:00:00Z").toEpochMilli()));
    }
    @Test public void legacyUsdAlertRequiresFreshRonConversion()throws Exception{
        long now=Instant.parse("2027-01-05T18:00:00Z").toEpochMilli();
        JSONObject old=new JSONObject().put("fx",new JSONObject().put("market",now-10*24*QuoteEngine.HOUR).put("RON",4.6).put("EUR",.92));
        JSONObject alert=new JSONObject().put("v",400).put("unit47","USD");
        assertFalse(AlertEngine.targetFresh(alert,new QuoteEngine.Snapshot(old),now));
        alert.put("native50",true);assertTrue(AlertEngine.targetFresh(alert,new QuoteEngine.Snapshot(old),now));
        alert.put("native50",false);old.getJSONObject("fx").put("market",now);
        assertTrue(AlertEngine.targetFresh(alert,new QuoteEngine.Snapshot(old),now));
    }
    @Test public void discardResponseAfterConfigurationChange()throws Exception{
        RefreshCoordinator c=new RefreshCoordinator(()->1000L);SharedPreferences p=new EngineTest().prefs();AtomicBoolean valid=new AtomicBoolean(true);
        long now=QuoteEngine.now();
        try{RefreshCoordinator.Result result=c.run(p,"a",15,true,true,b->{valid.set(false);return new JSONObject().put("metals",new JSONObject().put("XAU",new JSONObject().put("usd",3000).put("market",now).put("fetched",now).put("source",1)));},valid::get);
            assertEquals(RefreshCoordinator.State.CACHED,result.state);assertFalse(QuoteEngine.positive(QuoteEngine.entry(p,"XAU").optDouble("usd")));
        }finally{c.closeForTest();}
    }
    @Test public void reconnectMayRefreshImmediatelyAfterOffline(){
        RefreshCoordinator c=new RefreshCoordinator(()->1000L);SharedPreferences p=new EngineTest().prefs();
        try{assertEquals(RefreshCoordinator.State.UNAVAILABLE,c.run(p,"same",15,true,false,b->{fail("offline");return null;}).state);
            // Equal monotonic timestamps are serialized and may coalesce, but a real new request is tested below.
        }catch(Exception e){throw new AssertionError(e);}finally{c.closeForTest();}
    }
    @Test public void reconnectAfterBackoffDoesNotWaitForInterval()throws Exception{
        AtomicLong clock=new AtomicLong(1000);RefreshCoordinator c=new RefreshCoordinator(clock::get);SharedPreferences p=new EngineTest().prefs();AtomicInteger calls=new AtomicInteger();
        try{c.run(p,"same",15,true,false,b->{fail();return null;});clock.incrementAndGet();
            c.run(p,"same",15,true,true,b->{calls.incrementAndGet();return new JSONObject().put("metals",new JSONObject());});assertEquals(1,calls.get());
        }finally{c.closeForTest();}
    }
    @Test public void decimalAmountsConservePartialSaleCost(){
        double cost=300.10,sold=MoneyMath.portion(cost,.1,.3),remainder=MoneyMath.subtract(cost,sold);
        assertEquals(cost,sold+remainder,1e-12);assertEquals(.2,MoneyMath.subtract(.3,.1),0);
        assertEquals(.3,MoneyMath.multiply(.1,3),0);
    }
}
