// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Stable1129Test {
    @Test public void dealerSimulation(){
        Finance1129.Offer o=new Finance1129.Offer(0,10,750,600,60,15,100,10,100,7.5,825);
        assertEquals(90,o.unit,0);assertEquals(100,o.average,0);assertEquals(100,o.breakEven,0);
        assertEquals(0,o.profit,0);assertEquals(-10,o.premium,1e-8);
        assertThrows(IllegalArgumentException.class,()->new Finance1129.Offer(1,1,1000,1,-1,0,0,0,1,0,0));
    }
    @Test public void overnight(){
        assertTrue(Policy1129.quiet(22,7,23));assertTrue(Policy1129.quiet(22,7,0));
        assertFalse(Policy1129.quiet(22,7,7));assertFalse(Policy1129.quiet(-1,7,2));
        assertFalse(Policy1129.quiet(0,0,2));assertTrue(Policy1129.quiet(9,12,9));
    }
    @Test public void thresholdCrossing()throws Exception{
        JSONObject rule=new JSONObject().put("base1129",10).put("percent1129",5);
        assertEquals(9.5,Policy1129.threshold(rule,0),1e-8);
        assertEquals(10.5,Policy1129.threshold(rule.put("above",true),0),1e-8);
        assertFalse(Policy1129.rearm(true,99,100,2));assertTrue(Policy1129.rearm(true,97,100,2));
        assertTrue(Policy1129.rearm(false,103,100,2));assertFalse(Policy1129.rearm(false,101,100,2));
        JSONObject days=new JSONObject().put("8",new JSONObject().put("low",3).put("high",7)).put("10",new JSONObject().put("low",1));
        assertEquals(3,Policy1129.extreme(days,10,7,false),0);assertEquals(7,Policy1129.extreme(days,10,7,true),0);
        assertTrue(Double.isNaN(Policy1129.extreme(days,19,7,false)));
    }
    @Test public void cashFlowNeutral()throws Exception{
        JSONObject a=new JSONObject().put("value",50).put("fine1129",new JSONArray("[5,0,0,0]"));
        JSONObject b=new JSONObject().put("value",240).put("marks1129",new JSONArray("[12,0,0,0]")).put("event1122",true);
        assertEquals(1.2,Finance1129.link(a,b),1e-9);
        assertTrue(Double.isNaN(Finance1129.link(a,new JSONObject())));
    }
    @Test public void rollingStats()throws Exception{
        long h=3600000L;JSONObject store=new JSONObject();
        JSONObject obs=new JSONObject().put("revision",1).put("at",h).put("received",new JSONObject().put("XPT",1)).put("elapsed",280);
        Policy1129.record(store,obs);Policy1129.record(store,obs);
        Policy1129.record(store,obs.put("at",26*h).put("received",new JSONObject()));
        JSONObject window=store.getJSONObject("window1129");
        assertArrayEquals(new long[]{1,0,280,1},Policy1129.stats(window,24,26*h));
        assertArrayEquals(new long[]{2,1,560,2},Policy1129.stats(window,168,26*h));
        assertEquals(0,Policy1129.stats(window,720,747*h)[0]);
    }
    @Test public void scale()throws Exception{
        for(int size:new int[]{50000,100000}){
            JSONArray rows=new JSONArray();long start=System.nanoTime();
            for(int i=0;i<size;i++)rows.put(new JSONObject().put("m",i%4).put("p",750).put("g",2).put("cost",100));
            PortfolioMetrics metrics=PortfolioMetrics.compute(rows,new double[]{100,100,100,100},new boolean[]{true,true,true,true});
            Finance1129 study=new Finance1129(rows,new JSONArray(),metrics);
            assertEquals(size*150d,metrics.value,0);assertEquals(size,study.kinds[0].count);assertEquals(4,study.purities.size());
            System.out.println("Scale "+size+" rows in "+(System.nanoTime()-start)/1000000+" ms");
        }
    }

    @Test public void skippedProbeAndRevisionChange()throws Exception{
        android.content.SharedPreferences prefs=new EngineTest().prefs();
        java.util.concurrent.atomic.AtomicLong clock=new java.util.concurrent.atomic.AtomicLong(1000);
        RefreshCoordinator lane=new RefreshCoordinator(clock::get);
        int[] sources={0};
        assertEquals(-1,lane.probeSources1124(prefs,sources,true));
        assertEquals(10,lane.probeSources1124(prefs,sources,true));
        clock.addAndGet(9500);
        assertEquals(1,lane.probeSources1124(prefs,sources,true));
        prefs.edit().putLong(ProviderBackoff.revisionName(0),1).apply();
        assertEquals(-1,lane.probeSources1124(prefs,sources,true));
    }
    @Test public void observedReturnStopsAtMissingValuation()throws Exception{
        JSONObject a=new JSONObject().put("time",100).put("value",50).put("fine1129",new JSONArray("[5,0,0,0]"));
        JSONObject b=new JSONObject().put("time",200).put("value",240).put("marks1129",new JSONArray("[12,0,0,0]")).put("event1122",true);
        JSONArray history=new JSONArray().put(a).put(b),empty=new JSONArray();
        PortfolioMetrics metrics=PortfolioMetrics.compute(empty,new double[4],new boolean[4]);
        assertEquals(20,new Finance1129(empty,history,metrics).twr,1e-8);
        JSONArray offline=new JSONArray().put(new JSONObject().put("time",150));
        JSONArray sales=new JSONArray().put(new JSONObject().put("sold",150).put("sale",101).put("cost",38));
        Finance1129 analysis=new Finance1129(empty,history,metrics,offline,sales,new long[]{100,200});
        assertTrue(Double.isNaN(analysis.twr));assertArrayEquals(new double[]{0,63},analysis.realized,0);
    }
    @Test public void dailyQuoteExcludedFromRanking()throws Exception{
        android.content.SharedPreferences prefs=new EngineTest().prefs();
        long t=QuoteEngine.now();
        JSONObject prices=new JSONObject().put("XAU",new JSONObject().put("usd",100).put("source",1).put("market",t-1000).put("fetched",t));
        JSONObject root=new JSONObject().put("metals",prices);
        JSONObject out=new JSONObject().put("XAU",new JSONObject().put("usd",110).put("source",5).put("market",t).put("fetched",t));
        Policy1129.best(root,out,t,prefs);
        assertEquals(1,out.getJSONObject("XAU").getInt("source"));
    }
}
