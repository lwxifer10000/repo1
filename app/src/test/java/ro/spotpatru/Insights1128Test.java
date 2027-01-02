package ro.spotpatru;
import java.time.*;
import java.util.Locale;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class Insights1128Test {
    @Test public void partSale(){
        double net=Insights1128.net(3,10,5,1.25);
        assertEquals(27.25,net,1e-10);
        assertEquals(12.25,Insights1128.profit(3,10,50,net),1e-10);
        assertTrue(Double.isNaN(Insights1128.profit(11,10,50,net)));
        assertTrue(Double.isNaN(Insights1128.net(1,10,100,0)));
        assertTrue(Double.isNaN(Insights1128.net(1,10,2,-1)));
    }
    @Test public void datedFlows()throws Exception{
        LocalDate today=LocalDate.of(2026,1,1);
        JSONObject row=new JSONObject().put("date","2025-01-01").put("cost",100);
        JSONArray rows=new JSONArray().put(row);
        assertEquals(.1,Insights1128.xirr(rows,new JSONArray(),110,today),1e-8);
        assertEquals(-.2,Insights1128.xirr(rows,new JSONArray(),80,today),1e-8);
        row.put("sold",today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()).put("sale",105);
        assertEquals(.05,Insights1128.xirr(new JSONArray(),rows,0,today),1e-8);
        row.remove("date");assertTrue(Double.isNaN(Insights1128.xirr(rows,new JSONArray(),110,today)));
    }
    @Test public void repeatAndDistance(){
        assertFalse(Insights1128.repeat(true,100,2000000,0));
        assertFalse(Insights1128.repeat(true,100,900099,15));
        assertTrue(Insights1128.repeat(true,100,900100,15));
        assertEquals(.25,Insights1128.distance(80,100,true),1e-10);
        assertEquals(0,Insights1128.distance(80,100,false),1e-10);
    }
    @Test public void observedRange()throws Exception{
        JSONObject days=new JSONObject();
        Insights1128.observe(days,"1",1,100,0);
        Insights1128.observe(days,"31",2,4,2);
        Insights1128.observe(days,"31",2,200,2);
        Insights1128.observe(days,"31",3,6,2);
        assertEquals(1,days.length());
        JSONObject d=days.getJSONObject("31");
        assertEquals(2,d.getInt("n"));assertEquals(6,d.getDouble("high"),0);
        assertEquals(4,d.getDouble("low"),0);
    }
    @Test public void finePrecision(){
        assertEquals("0,0003",Insights1128.precise(.0003,Locale.forLanguageTag("ro")));
        assertEquals("-0.001",Insights1128.precise(-.001,Locale.US));
    }
}
