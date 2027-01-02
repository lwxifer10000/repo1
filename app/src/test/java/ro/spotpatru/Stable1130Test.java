// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class Stable1130Test{
    @Test public void sharedReference(){
        TreeMap<Long,Double> a=new TreeMap<>(),b=new TreeMap<>();
        a.put(10L,5d);a.put(20L,10d);b.put(20L,20d);b.put(30L,40d);a.put(30L,9d);
        List<TreeMap<Long,Double>> lines=Series1130.normalize(Arrays.asList(a,b),0);
        assertEquals(20L,lines.get(0).firstKey().longValue());
        assertEquals(-10,lines.get(0).get(30L),1e-8);assertEquals(100,lines.get(1).get(30L),0);
    }
    @Test public void tolerance(){
        TreeMap<Long,Double> a=new TreeMap<>();a.put(1000000L,5d);
        assertEquals(5,Analytics1130.match(a,1300000,Analytics1130.ALIGN),0);
        assertTrue(Double.isNaN(Analytics1130.match(a,1300001,Analytics1130.ALIGN)));
        assertTrue(Double.isNaN(Analytics1130.match(a,699999,Analytics1130.ALIGN)));
    }
    @Test public void movingAverage(){
        TreeMap<Long,Double> a=new TreeMap<>();
        for(int i=1;i<=7;i++)a.put(i*86400000L,(double)i);
        assertEquals(4,Analytics1130.mean(a,7).lastEntry().getValue(),0);a.remove(86400000L*4);
        assertTrue(Analytics1130.mean(a,7).isEmpty());
    }
    @Test public void liquidationAndBudget(){
        assertEquals(100,Analytics1130.minimum(810,10,10,10),1e-8);
        assertEquals(2380,Analytics1130.maximum(400,7.5,20,20,0),1e-8);
        assertTrue(Double.isNaN(Analytics1130.minimum(50,0,10,0)));
    }
    @Test public void csvConversion()throws Exception{
        String csv="symbol,metal,spot_usd_oz,price_per_gram_usd,price_per_kg_usd,best_dealer_premium_pct,updated_utc,source_url\n";
        String pd="XPD,Palladium,933.104304,30,30000,,2026-01-01T10:01:02Z,https://ouncehawk.com/\n";
        JSONObject p=Quotes.hawk(csv+pd);
        assertEquals(7,p.getJSONObject("XPD").getInt("source"));assertEquals(0,Quotes.hawk(csv+pd.replace(",30,",",300,")).length());
        assertThrows(java.io.IOException.class,()->Quotes.hawk(csv+pd+pd));
        assertNotEquals(ProviderBackoff.prefix(7),ProviderBackoff.prefix(QuoteEngine.FX_SOURCE));
        assertNotEquals(ProviderBackoff.prefix(7),ProviderBackoff.prefix(6));
    }
    @Test public void selective()throws Exception{
        JSONObject root=new JSONObject().put("settings",new JSONObject()).put("hold33",new JSONArray()).put("alerts33",new JSONArray());
        Archive1130.select(root,2);assertFalse(root.has("settings"));assertFalse(root.has("hold33"));assertTrue(root.has("alerts33"));
        assertThrows(java.io.IOException.class,()->Archive1130.select(root,0));
    }
}
