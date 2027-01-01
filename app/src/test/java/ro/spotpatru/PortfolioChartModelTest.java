package ro.spotpatru;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PortfolioChartModelTest {
    private JSONObject point(long time,double value,double cost)throws Exception{return new JSONObject().put("time",time).put("value",value).put("cost",cost);}
    @Test public void periodsAreFilteredBeforeDecimationAndKeepAllHistory()throws Exception{
        JSONArray rows=new JSONArray();long day=86400000L,base=1700000000000L;
        for(int i=0;i<20000;i++)rows.put(point(base+i*3600000L,i==19998?999999:i+10,100));
        PortfolioViewData.HistoryGraph[] g=PortfolioViewData.HistoryGraph.ranges(rows);
        assertEquals(4,g.length);assertEquals(169,g[0].times.length);assertEquals(721,g[1].times.length);
        assertEquals(base+19999*3600000L-7*day,g[0].times[0]);
        for(PortfolioViewData.HistoryGraph x:g){assertTrue(x.times.length<=2048);assertEquals(999999,x.max,0);assertEquals(base+19999*3600000L,x.times[x.times.length-1]);}
        assertEquals(base,g[3].times[0]);assertEquals(20000,rows.length());
    }
    @Test public void nearestUsesRealIrregularTimestampsNotPointIndex()throws Exception{
        PortfolioViewData.HistoryGraph graph=new PortfolioViewData.HistoryGraph(new JSONArray().put(point(100,30,10)).put(point(10,11,10)).put(point(20,15,10)));
        assertEquals(0,PortfolioChartModel.nearest(graph,-1));assertEquals(1,PortfolioChartModel.nearest(graph,.15f));assertEquals(2,PortfolioChartModel.nearest(graph,.95f));assertEquals(2,PortfolioChartModel.nearest(graph,Float.NaN));
    }
    @Test public void oneAndZeroPointsSafe()throws Exception{
        PortfolioViewData.HistoryGraph empty=new PortfolioViewData.HistoryGraph(new JSONArray());
        assertEquals(-1,PortfolioChartModel.nearest(empty,.5f));
        PortfolioViewData.HistoryGraph single=new PortfolioViewData.HistoryGraph(new JSONArray().put(point(10,10,9)));
        assertEquals(0,PortfolioChartModel.nearest(single,.9f));
        assertEquals(.5f,PortfolioChartModel.normalized(10,10,10),0);
    }
    @Test public void allocationAngleAndKeyboardSkipEmptyMetals(){
        double[] parts={80,15,0,5};
        assertEquals(0,PortfolioChartModel.largest(parts,100));
        assertEquals(0,PortfolioChartModel.atAngle(parts,100,0));assertEquals(1,PortfolioChartModel.atAngle(parts,100,300));assertEquals(3,PortfolioChartModel.atAngle(parts,100,-3));
        assertEquals(3,PortfolioChartModel.next(parts,100,1,1));assertEquals(1,PortfolioChartModel.next(parts,100,3,-1));assertEquals(0,PortfolioChartModel.next(parts,100,3,1));
        assertEquals(0,PortfolioChartModel.share(parts,100,2),0);assertEquals(-1,PortfolioChartModel.largest(new double[4],0));
    }
    @Test public void cachedHistoricalRonConvertsWithKnownFxOnly(){
        assertEquals(100,PortfolioChartModel.converted(500,.2),0);assertTrue(Double.isNaN(PortfolioChartModel.converted(500,Double.NaN)));
        assertTrue(Double.isNaN(PortfolioChartModel.converted(Double.MAX_VALUE,100)));
        assertEquals(.5f,PortfolioChartModel.normalized(0,-Double.MAX_VALUE,Double.MAX_VALUE),.0001);
    }
    @Test public void reducedMotionRequiresAllConditions(){
        assertTrue(PortfolioChartModel.animationsAllowed(false,true,true,true));
        assertFalse(PortfolioChartModel.animationsAllowed(true,true,true,true));assertFalse(PortfolioChartModel.animationsAllowed(false,false,true,true));
        assertFalse(PortfolioChartModel.animationsAllowed(false,true,false,true));assertFalse(PortfolioChartModel.animationsAllowed(false,true,true,false));
    }
}
