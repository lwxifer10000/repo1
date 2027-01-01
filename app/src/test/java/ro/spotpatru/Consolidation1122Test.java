package ro.spotpatru;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Consolidation1122Test {
    static final String HEADER="record_type,id,purchase_date,sale_date,seller_name,order_number,payment_method,shipping_cost,tax_amount,payment_fees,other_fees,product_name,metal,product_type,product_form,unit_weight,weight_unit,purity,quantity,quantity_remaining,unit_purchase_price,spot_price_per_ounce,purchase_notes,purchase_line_total,quantity_sold,sale_price_per_unit,cost_basis_per_unit,sale_notes,total_proceeds,total_cost_basis,realized_profit_loss,realized_profit_loss_percent,allocation_sale_id,allocation_purchase_id,quantity_allocated,unit_cost_basis,allocated_cost_basis";
    static String row(String... pairs){Map<String,String> m=new HashMap<>();for(int i=0;i<pairs.length;i+=2)m.put(pairs[i],pairs[i+1]);List<String> out=new ArrayList<>();for(String col:HEADER.split(",")){String v=m.getOrDefault(col,"");out.add("\""+v.replace("\"","\"\"")+"\"");}return String.join(",",out);}
    static String fixture(){
        return "# Synthetic Stars-Stacks interchange fixture\r\n"+HEADER+"\r\n"+
          row("record_type","purchase","id","101","purchase_date","2025-03-03","seller_name","Example, Ltd.","product_name","Silver \"round\"","metal","XAG","unit_weight","1","weight_unit","OZT","purity","0.9","quantity","4","quantity_remaining","2","unit_purchase_price","25","purchase_line_total","100","purchase_notes","two\nlines")+"\r\n"+
          row("record_type","sale","id","201","sale_date","2025-05-05","product_name","Silver \"round\"","quantity_sold","2","sale_price_per_unit","35","total_proceeds","70","total_cost_basis","50")+"\r\n"+
          row("record_type","sale_allocation","id","301","allocation_sale_id","201","allocation_purchase_id","101","quantity_allocated","2","unit_cost_basis","25","allocated_cost_basis","50")+"\r\n";
    }
    static StarsCsv1122.Document parse(String content)throws Exception{return StarsCsv1122.parse(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));}
    static StarsCsv1122.Result convert()throws Exception{return StarsCsv1122.convert(parse(fixture()),"EUR",(day,unit)->new JSONObject().put("rate",day.getMonthValue()==3?0.2:0.25).put("date",day.toString()));}
    @Test public void actualInterchangeColumnsAndHistoricalFx()throws Exception{
        StarsCsv1122.Result result=convert();assertEquals(1,result.holdings.length());assertEquals(1,result.sales.length());
        JSONObject h=result.holdings.getJSONObject(0),sale=result.sales.getJSONObject(0);
        assertEquals(62.2069536,h.getDouble("g"),1e-8);assertEquals(900,h.getDouble("p"),1e-12);assertEquals(250,h.getDouble("cost"),1e-9);
        assertEquals(250,sale.getDouble("cost"),1e-9);assertEquals(280,sale.getDouble("sale"),1e-9);
        assertEquals("Silver \"round\"",h.getString("name"));assertEquals("Example, Ltd.",h.getString("shop"));assertEquals("two\nlines",h.getString("starsNotes1122"));
        assertEquals("2025-03-03",h.getString("costFxDate119"));assertEquals("2025-05-05",sale.getString("saleFxDate1122"));
        assertEquals("EUR",h.getString("costUnit61"));assertEquals("purchase:101",h.getString("stars1122"));assertEquals("allocation:301",sale.getString("stars1122"));
    }
    @Test public void rejectsBrokenAllocationAndMissingRate()throws Exception{
        try{parse(fixture().replace("\"301\"","\"301\"").replace("\"201\",\"101\",\"2\",","\"201\",\"999\",\"2\","));fail("Unknown purchase accepted");}catch(IOException expected){}
        try{StarsCsv1122.convert(parse(fixture()),"EUR",(day,unit)->new JSONObject().put("rate",0.2).put("date",day.minusDays(8).toString()));fail("Stale FX accepted");}catch(IOException expected){}
    }
    @Test public void nativeCsvRemainsCompatible()throws Exception{
        StarsCsv1122.Document d=parse("\uFEFFmetal,grams,purity,cost_RON\r\nXAU,2,585,400\r\n");
        assertTrue(d.legacy);assertEquals(400,StarsCsv1122.convert(d,"RON",(day,u)->{throw new AssertionError();}).holdings.getJSONObject(0).getDouble("cost"),0);
    }
    @Test public void eventPointsAreNotOverwrittenByRegularRefresh()throws Exception{
        long hour=QuoteEngine.HOUR*10000;JSONArray a=new JSONArray();
        assertTrue(PortfolioHistory.append(a,new JSONObject().put("time",hour+1).put("value",100).put("cost",50)));
        assertTrue(PortfolioHistory.append(a,new JSONObject().put("time",hour+2).put("value",0).put("cost",0).put("event1122",true)));
        assertTrue(PortfolioHistory.append(a,new JSONObject().put("time",hour+3).put("value",0).put("cost",0)));
        assertEquals(3,a.length());assertEquals(100,a.getJSONObject(0).getDouble("value"),0);
    }
    @Test public void collectionLimitsAllowReductionButRejectGrowth()throws Exception{
        Ledger.checkGrowth("hold33",100001,100000);Ledger.checkGrowth("hold33",100000,100000);
        try{Ledger.checkGrowth("hold33",100000,100001);fail("Over-limit append accepted");}catch(IOException expected){}
    }
    @Test public void filtersPreserveUnfilteredRecords()throws Exception{
        JSONArray a=new JSONArray().put(new JSONObject().put("m",0).put("name","Test gold")).put(new JSONObject().put("m",1).put("shop","Test silver"));
        assertEquals(1,PortfolioViewData.filter1122(a,1,"SILVER").length());assertEquals(0,PortfolioViewData.filter1122(a,0,"silver").length());assertEquals(2,a.length());
    }
}
