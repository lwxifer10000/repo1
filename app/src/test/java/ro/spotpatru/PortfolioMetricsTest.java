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
 @Test public void exactFinenessGroupsAreDistinctAndSumToMetalTotalsAcrossPages()throws Exception{
   JSONArray data=new JSONArray();
   for(int i=0;i<36;i++)data.put(new JSONObject().put("m",0).put("g",2).put("p",585).put("cost",10));
   data.put(new JSONObject().put("m",0).put("g",5).put("p",750).put("cost",20));
   data.put(new JSONObject().put("m",0).put("g",1).put("p",999.9).put("cost",20));
   data.put(new JSONObject().put("m",0).put("g",1).put("p",999.99).put("cost",20));
   data.put(new JSONObject().put("m",1).put("g",38).put("p",900).put("cost",50));
   data.put(new JSONObject().put("m",1).put("g",1).put("p",925).put("cost",50));
   data.put(new JSONObject().put("m",2).put("g",3).put("p",950).put("cost",50));
   data.put(new JSONObject().put("m",3).put("g",9).put("p",999.5).put("cost",50));
   PortfolioMetrics r=PortfolioMetrics.compute(data,new double[]{10,20,30,40},new boolean[]{true,true,true,true});
   java.util.List<PortfolioMetrics.PurityTotal> gold=r.purityTotals.get(0);
   assertEquals(4,gold.size());assertEquals(999.99,gold.get(0).purity,0);assertEquals(999.9,gold.get(1).purity,0);
   assertEquals(750,gold.get(2).purity,0);assertEquals(37.5,gold.get(2).value,0);
   assertEquals(585,gold.get(3).purity,0);assertEquals(36,gold.get(3).count);assertEquals(72,gold.get(3).grams,0);assertEquals(421.2,gold.get(3).value,1e-10);
   assertEquals(925,r.purityTotals.get(1).get(0).purity,0);assertEquals(684,r.purityTotals.get(1).get(1).value,0);
   for(int m=0;m<4;m++){
     double value=0,grams=0;
     for(PortfolioMetrics.PurityTotal group:r.purityTotals.get(m)){assertTrue(group.known);assertTrue(group.fresh);value+=group.value;grams+=group.grams;}
     assertEquals(r.parts[m],value,1e-9);assertEquals(r.grossGrams[m],grams,1e-9);
   }
   assertEquals("14.04",PortfolioMetrics.goldCarats(585).toPlainString());assertEquals("18",PortfolioMetrics.goldCarats(750).toPlainString());assertEquals("23.9976",PortfolioMetrics.goldCarats(999.9).toPlainString());
 }
 @Test public void purityBreakdownDoesNotInventValuesForInvalidOrMissingData()throws Exception{
   JSONArray data=new JSONArray().put(new JSONObject().put("m",0).put("g",2).put("p",585).put("cost",10))
     .put(new JSONObject().put("m",0).put("g",1).put("p",0).put("cost",10))
     .put(new JSONObject().put("m",0).put("g",1).put("p",1001).put("cost",10))
     .put(new JSONObject().put("m",1).put("g",3).put("p",925).put("cost",10))
     .put(new JSONObject().put("m",2).put("g",-1).put("p",950).put("cost",10));
   PortfolioMetrics r=PortfolioMetrics.compute(data,new double[]{10,Double.NaN,30,40},new boolean[]{false,false,true,true});
   assertFalse(r.known);assertFalse(r.partKnown[0]);assertEquals(2,r.purityTotals.get(0).size());
   PortfolioMetrics.PurityTotal good=r.purityTotals.get(0).get(0),invalid=r.purityTotals.get(0).get(1);
   assertTrue(good.known);assertFalse(good.fresh);assertEquals(11.7,good.value,1e-10);
   assertTrue(Double.isNaN(invalid.purity));assertEquals(2,invalid.count);assertFalse(invalid.known);assertTrue(Double.isNaN(invalid.value));assertEquals(2,invalid.grams,0);
   PortfolioMetrics.PurityTotal missing=r.purityTotals.get(1).get(0);assertFalse(missing.known);assertTrue(Double.isNaN(missing.value));assertEquals(3,missing.grams,0);
   assertTrue(Double.isNaN(r.purityTotals.get(2).get(0).grams));assertFalse(r.purityTotals.get(2).get(0).known);
   assertTrue(r.purityTotals.get(3).isEmpty());
 }
 @Test public void everyDistinctFractionalPurityRemainsAvailableEvenInLargeLedgers()throws Exception{
   JSONArray data=new JSONArray();for(int i=0;i<1000;i++)data.put(new JSONObject().put("m",0).put("g",1).put("p",500+i/1000.0).put("cost",1));
   PortfolioMetrics r=PortfolioMetrics.compute(data,new double[]{10,20,30,40},new boolean[]{true,true,true,true});
   assertEquals(1000,r.purityTotals.get(0).size());assertEquals(500.999,r.purityTotals.get(0).get(0).purity,0);assertEquals(500,r.purityTotals.get(0).get(999).purity,0);
   assertEquals(r.parts[0],r.purityTotals.get(0).stream().mapToDouble(x->x.value).sum(),1e-8);
 }
}
