package ro.spotpatru;

import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Consolidation1114Test {
    JSONObject point(long time)throws Exception{return new JSONObject().put("time",time).put("value",10).put("cost",9);}
    @Test public void stableHourlyBucketsDoNotLoseHistory()throws Exception{
        JSONArray history=new JSONArray();long hour=QuoteEngine.HOUR*10000;
        for(int i=0;i<16;i++)assertTrue(PortfolioHistory.append(history,point(hour+i*900000L)));
        assertEquals(4,history.length());assertEquals(hour+15*900000L,history.getJSONObject(3).getLong("time"));
        assertFalse(PortfolioHistory.append(history,point(hour)));assertEquals(4,history.length());
    }
    @Test public void irregularAndUnsortedHistoryUsesTimeAxis()throws Exception{
        PortfolioViewData.HistoryGraph graph=new PortfolioViewData.HistoryGraph(new JSONArray().put(point(100)).put(point(10)).put(point(20)));
        assertArrayEquals(new long[]{10,20,100},graph.times);assertEquals(1f/9,graph.fraction(1),0.00001);
    }
    @Test public void plaintextRequiresExplicitConsent(){
        try{BackupCodec.requireConsent(new char[0],false);fail("Implicit plaintext");}catch(IllegalArgumentException expected){}
        BackupCodec.requireConsent(new char[0],true);BackupCodec.requireConsent("secret".toCharArray(),false);
    }
    @Test public void csvRoundtripAboveOldLimit()throws Exception{
        JSONArray records=new JSONArray();String[] codes={"XAU","XAG","XPD","XPT"};
        for(int i=0;i<12001;i++)records.put(new JSONObject().put("m",i%4).put("g",.2).put("p",999).put("cost",10.01));
        ByteArrayOutputStream out=new ByteArrayOutputStream();CsvPortfolio.write(records,codes,out);
        JSONArray result=CsvPortfolio.parse(new ByteArrayInputStream(out.toByteArray()),codes);assertEquals(records.length(),result.length());assertEquals(10.01,result.getJSONObject(12000).getDouble("cost"),0);
    }
    @Test public void invalidCsvFailsWholeParse()throws Exception{
        for(String invalid:new String[]{"XAU,2,999,-1","XAU,NaN,999,1","XAU,2,1001,1","a".repeat(513)}){
            try{CsvPortfolio.parse(new ByteArrayInputStream((CsvPortfolio.HEADER+"\nXAU,1,999,2\n"+invalid).getBytes(StandardCharsets.UTF_8)),new String[]{"XAU"});fail("Accepted "+invalid);}catch(IOException expected){}
        }
    }
    @Test public void realizedUsesDecimalIntermediates()throws Exception{
        JSONArray rows=new JSONArray();for(int i=0;i<1000;i++)rows.put(new JSONObject().put("sale",.3).put("cost",.2));
        assertEquals(100.0,MoneyMath.realized(rows),0);
    }
    @Test public void wallClockRollbackDoesNotSuppressRetry(){assertTrue(Trend.recent(2000,1000,5000));assertFalse(Trend.recent(1000,2000,5000));assertFalse(Trend.recent(8000,2000,5000));}
}
