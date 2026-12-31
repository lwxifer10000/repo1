package ro.spotpatru;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class PortfolioMetricsTest {
 @Test public void fiveThousandHoldingsIncludedInAllocationAndTotals()throws Exception{
   JSONArray data=new JSONArray();for(int i=0;i<5000;i++)data.put(new JSONObject().put("m",i%4).put("g",10).put("p",750).put("cost",100));
   PortfolioMetrics result=PortfolioMetrics.compute(data,new double[]{10,20,30,40},new boolean[]{true,true,true,true});assertTrue(result.known);assertTrue(result.fresh);assertEquals(937500,result.value,0);assertEquals(500000,result.cost,0);assertEquals(375000,result.parts[3],0);
 }
 @Test public void missingQuoteNeverPretendsToBeZero()throws Exception{
   JSONArray data=new JSONArray().put(new JSONObject().put("m",0).put("g",10).put("p",750).put("cost",100));PortfolioMetrics result=PortfolioMetrics.compute(data,new double[]{Double.NaN,20,30,40},new boolean[]{false,true,true,true});assertFalse(result.known);assertFalse(result.fresh);assertEquals(100,result.cost,0);
 }
 @Test public void cachedPriceRetainsTotalButNotFreshIndicator()throws Exception{
   JSONArray data=new JSONArray().put(new JSONObject().put("m",0).put("g",10).put("p",750).put("cost",100));PortfolioMetrics result=PortfolioMetrics.compute(data,new double[]{10,20,30,40},new boolean[]{false,true,true,true});assertTrue(result.known);assertFalse(result.fresh);assertEquals(75,result.value,0);
 }
}
