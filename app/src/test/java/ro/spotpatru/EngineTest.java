package ro.spotpatru;
import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
import java.util.*;
import java.time.*;
public class EngineTest {
    @Test public void singleUnitConversion(){assertEquals(120.0,3732.417216/QuoteEngine.OZ,1e-8);}
    @Test public void preciseWeight(){assertEquals(3000,10*400*.75,0);}
    @Test public void timestamps(){assertEquals(1700000000000L,QuoteEngine.parseTime(1700000000));assertEquals(Instant.parse("2026-12-13T10:00:00Z").toEpochMilli(),QuoteEngine.parseTime("2026-12-13T10:00:00Z"));assertEquals(0,QuoteEngine.parseTime("bad"));}
    @Test public void freshnessIsPerMetal()throws Exception{
        long n=QuoteEngine.now();
        JSONObject fresh=new JSONObject().put("source",1).put("market",n-1000).put("fetched",n);
        JSONObject stale=new JSONObject().put("source",1).put("market",n-3*QuoteEngine.HOUR).put("fetched",n);
        assertTrue(QuoteEngine.fresh(fresh,n));assertFalse(QuoteEngine.fresh(stale,n));
        assertFalse(QuoteEngine.fresh(fresh.put("source",5),n));
        assertFalse(QuoteEngine.fresh(fresh.put("source",1).put("market",0),n));
        assertFalse(QuoteEngine.fresh(fresh.put("market",n+3600000),n));
    }
    @Test public void noAlertOnInvalid(){assertFalse(AlertEngine.hit(true,Double.NaN,100));assertFalse(AlertEngine.hit(false,0,100));assertTrue(AlertEngine.hit(true,110,100));assertTrue(AlertEngine.hit(false,90,100));assertFalse(AlertEngine.hit(false,110,100));}
    @Test public void encryptedBackupRoundTrip()throws Exception{
        JSONObject root=new JSONObject().put("schema",2).put("hold33",new JSONArray()).put("alerts33",new JSONArray());
        String protectedData=BackupCodec.encode(root,"secure-pass".toCharArray());assertFalse(protectedData.contains("hold33"));
        assertTrue(BackupCodec.decode(new JSONObject(protectedData),"secure-pass".toCharArray()).has("hold33"));
        try{BackupCodec.decode(new JSONObject(protectedData),"wrong".toCharArray());fail("Wrong password");}catch(javax.crypto.AEADBadTagException expected){}
        JSONObject bad=new JSONObject(protectedData);byte[] bytes=Base64.getDecoder().decode(bad.getString("payload"));bytes[0]^=1;bad.put("payload",Base64.getEncoder().encodeToString(bytes));try{BackupCodec.decode(bad,"secure-pass".toCharArray());fail("Tampered backup");}catch(javax.crypto.AEADBadTagException expected){}
    }
    @Test public void legacyBackupMigration()throws Exception{
        JSONObject root=new JSONObject().put("holdings",new JSONArray().put(new JSONObject().put("m",4).put("g",10).put("p",999).put("cost",10))).put("alerts",new JSONArray());
        PortableBackup.validate(root);assertEquals(4,root.getJSONArray("hold33").getJSONObject(0).getInt("m"));
    }
    @Test public void invalidBackupRejected()throws Exception{
        JSONObject root=new JSONObject().put("hold33",new JSONArray().put(new JSONObject().put("m",0).put("g",1).put("p",1001).put("cost",1))).put("alerts33",new JSONArray());
        try{PortableBackup.validate(root);fail("Invalid purity");}catch(JSONException expected){}
    }
    @Test public void ledgerAssignsStableUniqueIds()throws Exception{
        JSONArray a=new JSONArray().put(new JSONObject()).put(new JSONObject());
        Ledger.normalize(a);String first=a.getJSONObject(0).getString("id119");assertNotEquals(first,a.getJSONObject(1).getString("id119"));Ledger.normalize(a);assertEquals(first,a.getJSONObject(0).getString("id119"));
    }
    @Test public void futuresTrend(){TreeMap<LocalDate,Double> values=new TreeMap<>();values.put(LocalDate.of(2026,1,1),100.);values.put(LocalDate.of(2026,1,2),101.);values.put(LocalDate.of(2026,1,3),103.);assertTrue(Trend.streak(values,"fixture").contains("2 sesiuni"));}

    android.content.SharedPreferences prefs(){
        java.util.Map<String,Object> data=new java.util.HashMap<>();
        java.lang.reflect.InvocationHandler editor=(proxy,m,args)->{switch(m.getName()){case "putBoolean":case "putInt":case "putLong":case "putString":data.put((String)args[0],args[1]);return proxy;case "apply":return null;case "commit":return true;default:throw new UnsupportedOperationException(m.getName());}};
        return (android.content.SharedPreferences)java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{android.content.SharedPreferences.class},(proxy,m,args)->{switch(m.getName()){case "getInt":case "getBoolean":case "getLong":case "getString":return data.getOrDefault(args[0],args[1]);case "edit":return java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{android.content.SharedPreferences.Editor.class},editor);default:throw new UnsupportedOperationException(m.getName());}});
    }
    @Test public void partialRefreshDoesNotChangeOtherMetalTime()throws Exception{
        android.content.SharedPreferences p=prefs();long n=QuoteEngine.now();
        JSONObject first=new JSONObject().put("source",1).put("usd",100).put("market",n-3*QuoteEngine.HOUR).put("fetched",n-3*QuoteEngine.HOUR);
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAG",first)));
        JSONObject gold=new JSONObject().put("source",1).put("usd",3000).put("market",n-1000).put("fetched",n);
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",gold)));
        assertEquals(first.getLong("market"),QuoteEngine.entry(p,"XAG").getLong("market"));
        assertTrue(Double.isNaN(QuoteEngine.price(p,"XAG","USD",true)));
        assertEquals(3000/QuoteEngine.OZ,QuoteEngine.price(p,"XAU","USD",true),1e-8);
        QuoteEngine.merge(p,new JSONObject().put("metals",new JSONObject().put("XAU",first)));
        assertEquals(3000,QuoteEngine.entry(p,"XAU").getDouble("usd"),0);
    }
}
