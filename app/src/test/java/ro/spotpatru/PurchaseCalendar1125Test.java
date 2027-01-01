package ro.spotpatru;

import java.util.Locale;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PurchaseCalendar1125Test {
    private JSONObject row(String date,double cost)throws Exception{
        return new JSONObject().put("m",0).put("date",date).put("cost",cost);
    }
    private String[] rows(JSONArray a,String unit,double rate,Locale locale)throws Exception{
        return PurchaseCalendar1125.rows(a,unit,rate,locale,"Unknown date","Unavailable");
    }
    @Test public void strictMonthAndLegacyDates(){
        assertEquals("2024-02",PurchaseCalendar1125.month("2024-02-29"));
        assertEquals("2024-02",PurchaseCalendar1125.month("2024-02"));
        assertEquals("2024-02",PurchaseCalendar1125.month("2024-02-29T12:00:00Z"));
        assertEquals("2024-02",PurchaseCalendar1125.month(" 2024-02-29 "));
        for(String bad:new String[]{"","2024-13","2023-02-29","2024-02-any","2024-04-31","2024-01-00","2024-00","2024-01-01garbage"})
            assertEquals(bad,"",PurchaseCalendar1125.month(bad));
    }
    @Test public void aggregatesExactCostsKeepsUnknownLastAndIgnoresLegacyStone()throws Exception{
        JSONArray a=new JSONArray().put(row("2026-12-01",.1)).put(row("2026-12-02",.2)).put(row("2025-01",50)).put(row("",3)).put(row("2026-13",2)).put(row("2026-12",1000).put("m",4));
        String before=a.toString();
        assertArrayEquals(new String[]{"2025-01 · 50.00 RON","2026-12 · 0.30 RON","Unknown date · 5.00 RON"},rows(a,"RON",1,Locale.US));
        assertEquals(before,a.toString());
        assertArrayEquals(new String[]{"2025-01 · 10.00 EUR","2026-12 · 0.06 EUR","Unknown date · 1.00 EUR"},rows(a,"EUR",.2,Locale.US));
        assertArrayEquals(new String[]{"2025-01 · 10,00 EUR","2026-12 · 0,06 EUR","Unknown date · 1,00 EUR"},rows(a,"EUR",.2,new Locale("ro")));
    }
    @Test public void unavailableRateAndEmpty()throws Exception{
        assertArrayEquals(new String[0],rows(new JSONArray(),"RON",1,Locale.US));
        JSONArray a=new JSONArray().put(row("2026-12",1));
        for(double rate:new double[]{Double.NaN,0,-1,Double.POSITIVE_INFINITY})
            assertArrayEquals(new String[]{"2026-12 · Unavailable USD"},rows(a,"USD",rate,Locale.US));
    }
    @Test public void invalidAcquisitionCostsFailRatherThanReportFalseTotals()throws Exception{
        try{rows(new JSONArray().put(row("2026-12",-1)),"RON",1,Locale.US);fail("Negative amount accepted");}catch(IllegalArgumentException expected){}
        try{rows(new JSONArray().put(new JSONObject().put("m",0).put("date","2026-12")),"RON",1,Locale.US);fail("Missing amount accepted");}catch(IllegalArgumentException expected){}
    }
    @Test public void largePortfolioPreservesEveryContribution()throws Exception{
        JSONArray holdings=new JSONArray();
        for(int i=0;i<100000;i++)holdings.put(row("2026-12-01",.01));
        assertArrayEquals(new String[]{"2026-12 · 1,000.00 RON"},rows(holdings,"RON",1,Locale.US));
    }
    @Test public void interruptedWorkDoesNotPublishPartialTotals()throws Exception{
        Thread.currentThread().interrupt();
        try{rows(new JSONArray().put(row("2026-12",1)),"RON",1,Locale.US);fail("Cancelled work continued");}
        catch(InterruptedException expected){}
        finally{Thread.interrupted();}
    }
}
