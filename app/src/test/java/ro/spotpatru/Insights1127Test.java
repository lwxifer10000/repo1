package ro.spotpatru;

import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Insights1127Test {
    @Test public void weightedCostAndSaleWithFee() throws Exception {
        JSONArray rows=new JSONArray().put(new JSONObject().put("m",0).put("g",10).put("p",750).put("cost",300).put("costUnit61","RON"))
            .put(new JSONObject().put("m",0).put("g",5).put("p",500).put("cost",100).put("costUnit61","EUR").put("costOriginal61",25));
        Insights1127.Basis b=PortfolioMetrics.compute(rows,new double[]{50,1,1,1},new boolean[]{true,true,true,true}).basis[0];
        assertEquals(10,b.grams(),0);assertEquals(40,b.average(),0);
        assertEquals(495,b.net(50,1),0);assertEquals(400,b.net(b.breakEven(2),2),1e-8);
        assertEquals(25,b.fxEffect(new double[]{1,.2,.22}),1e-8);
        assertTrue(Double.isNaN(b.fxEffect(new double[]{1,Double.NaN,.22})));
        assertTrue(Double.isNaN(b.net(-1,1)));assertTrue(Double.isNaN(b.net(40,100)));
    }
    @Test public void legacyCostDoesNotInventCurrency() throws Exception {
        Insights1127.Basis b=new Insights1127.Basis();
        b.add(new JSONObject().put("g",3).put("p",999.9).put("cost",100));
        assertEquals(2.9997,b.grams(),1e-10);
        assertTrue(Double.isNaN(b.fxEffect(new double[]{1,.2,.22})));
    }
    @Test public void medianExcludesDailyAndOld()throws Exception{
        long now=200000000L;JSONObject root=new JSONObject(),sources=new JSONObject();root.put(ProviderDiagnostics1124.SOURCES,sources);
        for(int i=0;i<6;i++){
            JSONObject q=new JSONObject().put("source",i).put("market",i==3||i==4?1:now).put("fetched",now).put("usd",new int[]{99,100,130,80,40,70}[i]);
            sources.put(""+i,new JSONObject().put("quotes",new JSONObject().put("XAU",q)));
        }
        assertEquals(100,Insights1127.median(root,"XAU",now),0);
        assertTrue(Double.isNaN(Insights1127.median(root,"XAG",now)));
        assertEquals(30,Insights1127.difference(130,100),1e-8);
        assertTrue(Insights1127.dailyOld(1,now));assertFalse(Insights1127.dailyOld(now,now));
    }
    @Test public void statisticsSkipRetriesAndResetForNewKey()throws Exception{
        JSONObject store=new JSONObject(),x=new JSONObject().put("at",1).put("revision",1).put("elapsed",230).put("received",new JSONObject().put("XAU",1));
        Insights1127.record(store,x);Insights1127.record(store,x);
        Insights1127.record(store,x.put("at",2).put("state","SKIPPED"));
        JSONObject s=store.getJSONObject("stats1127");
        assertEquals(1,s.getInt("count"));assertEquals(230,s.getInt("ms"));
        Insights1127.record(store,x.put("state","FAILED").put("revision",2).put("received",new JSONObject()));
        assertEquals(0,store.getJSONObject("stats1127").optInt("usable"));
    }
    @Test public void sharedHistoryRanges()throws Exception{
        JSONArray rows=new JSONArray().put(new JSONObject().put("time",1).put("value",2).put("cost",1));
        PortfolioViewData.HistoryGraph[] g=PortfolioViewData.HistoryGraph.ranges(rows);
        assertSame(g[0],g[3]);
    }
}
