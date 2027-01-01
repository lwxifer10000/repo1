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
 @Test public void breakdownUsesGrossWeightAndPurityAdjustedValueAcrossAllPages()throws Exception{
   JSONArray data=new JSONArray();
   for(int i=0;i<36;i++)data.put(new JSONObject().put("m",0).put("g",2).put("p",500).put("cost",10));
   data.put(new JSONObject().put("m",1).put("g",10).put("p",925).put("cost",50));
   data.put(new JSONObject().put("m",2).put("g",5).put("p",999).put("cost",50));
   data.put(new JSONObject().put("m",3).put("g",0.06479891).put("p",999).put("cost",20));
   PortfolioMetrics r=PortfolioMetrics.compute(data,new double[]{10,20,30,40},new boolean[]{true,true,true,true});
   assertTrue(r.known);assertTrue(r.fresh);
   assertArrayEquals(new double[]{72,10,5,0.06479891},r.grossGrams,1e-10);
   assertArrayEquals(new double[]{360,185,149.85,2.5893644436},r.parts,1e-8);
   double share=0;for(int m=0;m<4;m++){assertTrue(r.held[m]);assertTrue(r.partKnown[m]);assertTrue(r.partFresh[m]);share+=r.sharePercent(m);}
   assertEquals(r.value,java.util.Arrays.stream(r.parts).sum(),1e-8);assertEquals(100,share,1e-8);
 }
 @Test public void missingPriceStillKeepsWeightsAndOtherMetalValuesWithoutFalseShare()throws Exception{
   JSONArray data=new JSONArray().put(new JSONObject().put("m",0).put("g",2).put("p",999).put("cost",100))
     .put(new JSONObject().put("m",3).put("g",5).put("p",800).put("cost",100));
   PortfolioMetrics r=PortfolioMetrics.compute(data,new double[]{Double.NaN,20,30,40},new boolean[]{false,true,true,false});
   assertFalse(r.known);assertFalse(r.fresh);assertTrue(r.held[0]);assertFalse(r.partKnown[0]);assertEquals(2,r.grossGrams[0],0);
   assertTrue(r.partKnown[3]);assertFalse(r.partFresh[3]);assertEquals(5,r.grossGrams[3],0);assertEquals(160,r.parts[3],0);
   assertFalse(r.held[1]);assertFalse(r.partKnown[1]);assertTrue(Double.isNaN(r.sharePercent(3)));assertEquals(200,r.cost,0);
 }
 @Test public void emptyPortfolioDoesNotInventMetalRowsOrPercentages(){
   PortfolioMetrics r=PortfolioMetrics.compute(new JSONArray(),new double[]{Double.NaN,20,30,40},new boolean[]{false,true,true,true});
   assertTrue(r.known);assertEquals(0,r.value,0);for(int m=0;m<4;m++){assertFalse(r.held[m]);assertFalse(r.partKnown[m]);assertTrue(Double.isNaN(r.sharePercent(m)));}
 }
 @Test public void invalidWeightDoesNotAdvertisePartialWeightOrValue()throws Exception{
   JSONArray data=new JSONArray().put(new JSONObject().put("m",0).put("g",2).put("p",999).put("cost",100))
     .put(new JSONObject().put("m",0).put("g",-1).put("p",800).put("cost",100));
   PortfolioMetrics r=PortfolioMetrics.compute(data,new double[]{10,20,30,40},new boolean[]{true,true,true,true});
   assertFalse(r.known);assertFalse(r.partKnown[0]);assertTrue(Double.isNaN(r.grossGrams[0]));
 }
}
