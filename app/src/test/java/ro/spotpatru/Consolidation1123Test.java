package ro.spotpatru;

import java.io.*;
import java.time.*;
import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Consolidation1123Test {
    static String purchase(int remaining){return Consolidation1122Test.row("record_type","purchase","id","101","purchase_date","2025-03-03","product_name","Silver round","metal","XAG","unit_weight","10","weight_unit","G","purity","0.9","quantity","4","quantity_remaining",String.valueOf(remaining),"unit_purchase_price","25","purchase_line_total","100");}
    static String sale(int id,int day,int qty,double cost){return Consolidation1122Test.row("record_type","sale","id",String.valueOf(id),"sale_date","2025-05-"+String.format(Locale.ROOT,"%02d",day),"product_name","Silver round","quantity_sold",String.valueOf(qty),"sale_price_per_unit","35","total_proceeds",String.valueOf(qty*35),"total_cost_basis",String.valueOf(cost));}
    static String allocation(int id,int sale,int qty,double cost){return Consolidation1122Test.row("record_type","sale_allocation","id",String.valueOf(id),"allocation_sale_id",String.valueOf(sale),"allocation_purchase_id","101","quantity_allocated",String.valueOf(qty),"allocated_cost_basis",String.valueOf(cost));}
    static StarsCsv1122.Result source(int remaining,String... lines)throws Exception{
        String raw=Consolidation1122Test.HEADER+"\n"+purchase(remaining)+"\n"+String.join("\n",lines);
        return StarsCsv1122.convert(Consolidation1122Test.parse(raw),"EUR",(day,unit)->new JSONObject().put("rate",day.getMonthValue()==3?.2:.25).put("date",day.toString()));
    }
    static StarsCsv1122.Result partial()throws Exception{return source(2,sale(201,5,2,50),allocation(301,201,2,50));}
    static StarsCsv1122.Result closed()throws Exception{return source(0,sale(201,5,2,50),allocation(301,201,2,50),sale(202,6,2,50),allocation(302,202,2,50));}
    @Test public void successiveImportsCloseAndConserveCost()throws Exception{
        StarsMerge1123.Plan initial=StarsMerge1123.plan(new JSONArray(),new JSONArray(),source(4));
        JSONObject original=initial.holdings.getJSONObject(0);original.put("id119","local-id").put("photo45","content://fixture/doc").put("name","locally named");
        StarsMerge1123.Plan reduced=StarsMerge1123.plan(initial.holdings,initial.sales,partial());
        assertEquals(1,reduced.updated);assertEquals(1,reduced.addedSales);assertEquals(20,reduced.holdings.getJSONObject(0).getDouble("g"),0);assertEquals(250,reduced.holdings.getJSONObject(0).getDouble("cost"),0);
        assertEquals("local-id",reduced.holdings.getJSONObject(0).getString("id119"));assertEquals("locally named",reduced.holdings.getJSONObject(0).getString("name"));assertEquals("content://fixture/doc",reduced.sales.getJSONObject(0).getString("photo45"));
        assertEquals(40,original.getDouble("g"),0);
        StarsMerge1123.Plan done=StarsMerge1123.plan(reduced.holdings,reduced.sales,closed());
        assertEquals(1,done.closed);assertEquals(0,done.holdings.length());assertEquals(2,done.sales.length());assertEquals(500,done.sales.getJSONObject(0).getDouble("cost")+done.sales.getJSONObject(1).getDouble("cost"),0);
        StarsMerge1123.Plan repeated=StarsMerge1123.plan(done.holdings,done.sales,closed());assertEquals(2,repeated.duplicates);assertEquals(0,repeated.addedSales);
    }
    @Test public void legacyFingerprintCanReconcileFirstLaterSale()throws Exception{
        StarsMerge1123.Plan initial=StarsMerge1123.plan(new JSONArray(),new JSONArray(),partial());
        for(JSONArray group:new JSONArray[]{initial.holdings,initial.sales})for(int i=0;i<group.length();i++){
            JSONObject x=group.getJSONObject(i);x.remove("starsStable1123");x.remove("starsRemaining1123");x.remove("starsPurchaseId1123");x.remove("starsQuantity1123");
        }
        StarsMerge1123.Plan done=StarsMerge1123.plan(initial.holdings,initial.sales,closed());
        assertEquals(1,done.closed);assertEquals(0,done.holdings.length());assertEquals(2,done.sales.length());
        assertTrue(done.sales.getJSONObject(0).has("starsStable1123"));assertFalse(initial.sales.getJSONObject(0).has("starsStable1123"));
    }
    @Test public void manualChangesAndConflictingSourceAreNotOverwritten()throws Exception{
        StarsMerge1123.Plan initial=StarsMerge1123.plan(new JSONArray(),new JSONArray(),source(4));
        initial.holdings.getJSONObject(0).put("g",39);
        try{StarsMerge1123.plan(initial.holdings,initial.sales,closed());fail("Local changes lost");}catch(IOException expected){}
        assertEquals(39,initial.holdings.getJSONObject(0).getDouble("g"),0);assertEquals(0,initial.sales.length());
    }
    @Test public void fullySoldCostsMustReconcile()throws Exception{
        try{source(0,sale(201,5,4,120),allocation(301,201,4,120));fail("Excessive allocated basis accepted");}catch(IOException expected){}
        try{source(0,sale(201,5,4,90),allocation(301,201,4,90));fail("Missing basis accepted");}catch(IOException expected){}
        assertEquals(1,source(0,sale(201,5,4,100),allocation(301,201,4,100)).sales.length());
    }
    @Test public void manualRatesAreDateSpecificAndFlagged()throws Exception{
        LocalDate a=LocalDate.of(2025,3,3),b=LocalDate.of(2025,5,5);
        PurchaseFx.Batch batch=new PurchaseFx.Batch(new HashSet<>(Arrays.asList(a,b)),"EUR");
        batch.manual(a,5);assertEquals(Collections.singletonList(b),batch.missing());
        try{batch.resolve(b,"EUR");fail("Missing date accepted");}catch(IOException expected){}
        batch.manual(b,4);assertEquals(.2,batch.resolve(a,"EUR").getDouble("rate"),0);assertTrue(batch.resolve(a,"EUR").getBoolean("manual"));
        StarsCsv1122.Result converted=StarsCsv1122.convert(partial().source,"EUR",batch);
        assertTrue(converted.holdings.getJSONObject(0).getBoolean("costFxManual1122"));assertTrue(converted.sales.getJSONObject(0).getBoolean("saleFxManual1123"));
    }
    @Test public void goldPriceNewContractAndKeyScope()throws Exception{
        JSONObject q=new JSONObject().put("symbol","XAU").put("quote_currency","USD").put("unit","troy_ounce").put("contract_type","spot").put("is_stale",false).put("price","3000.25").put("computed_at",Instant.now().toString());
        JSONObject result=Quotes.usd(4,"fixture",(url,header,key)->{
            assertEquals("Authorization",header);assertEquals("Bearer fixture",key);
            if(!url.contains("?"))throw new Quotes.HttpError(400);
            return new JSONObject().put("symbols",new JSONArray().put(q)).put("delayed_minutes",15);
        });
        assertEquals(1,result.length());assertEquals(3000.25,result.getJSONObject("XAU").getDouble("usd"),0);assertEquals(15,result.getJSONObject("XAU").getInt("delayMinutes1123"));
        assertEquals("api.goldprice.dev",SecureEndpoint.url("https://api.goldprice.dev/v1/prices","Authorization").getHost());
        try{SecureEndpoint.url("https://xaus.com/api/v1/spot","Authorization");fail("Credential sent to unrelated host");}catch(IOException expected){}
    }
    @Test public void xausOnlyUsesIndependentlyTimestampedGold()throws Exception{
        JSONObject fixture=new JSONObject().put("xau",new JSONObject().put("currency","USD").put("unit","troy_oz")).put("spot_usd_oz",3000).put("silver_usd_oz",40).put("price_as_of",Instant.now().toString()).put("stale",false).put("data_state",new JSONObject().put("status","fresh"));
        JSONObject q=Quotes.usd(6,"",(u,h,k)->fixture);assertEquals(1,q.length());assertTrue(QuoteEngine.fresh(q.getJSONObject("XAU"),QuoteEngine.now()));
        fixture.put("stale",true);try{Quotes.usd(6,"",(u,h,k)->fixture);fail("Stale gold treated as live");}catch(IOException expected){}
    }
}
