package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;

/** Detached view model: complete reads and aggregates happen off the UI thread. */
final class PortfolioViewData {
    final JSONArray holdings,sales;
    final HistoryGraph historyGraph;
    final PortfolioMetrics metrics;
    final double realized,fx;
    private PortfolioViewData(JSONArray holdings,JSONArray sales,JSONArray history,PortfolioMetrics metrics,double realized,double fx){
        this.holdings=holdings;this.sales=sales;this.historyGraph=new HistoryGraph(history);this.metrics=metrics;this.realized=realized;this.fx=fx;
    }
    static final class HistoryGraph{
        final double[] values,costs; final long[] times;
        final double min,max;
        HistoryGraph(JSONArray rows){java.util.ArrayList<JSONObject> sorted=new java.util.ArrayList<>();for(int i=0;i<rows.length();i++){JSONObject x=rows.optJSONObject(i);if(x!=null)sorted.add(x);}sorted.sort(java.util.Comparator.comparingLong(x->x.optLong("time")));
            values=new double[sorted.size()];costs=new double[sorted.size()];times=new long[sorted.size()];double lo=Double.MAX_VALUE,hi=0;
            for(int i=0;i<sorted.size();i++){JSONObject x=sorted.get(i);times[i]=x.optLong("time");double value=x==null?0:x.optDouble("value",0),cost=x==null?0:x.optDouble("cost",0);
                values[i]=Double.isFinite(value)?value:0;costs[i]=Double.isFinite(cost)?cost:0;lo=Math.min(lo,Math.min(values[i],costs[i]));hi=Math.max(hi,Math.max(values[i],costs[i]));}
            min=values.length==0?0:lo;max=hi;
        }
        float fraction(int i){if(times.length<2)return 0;long span=times[times.length-1]-times[0];return span>0?(float)((double)(times[i]-times[0])/span):i/(float)(times.length-1);}
    }
    static PortfolioViewData load(Ledger ledger,SharedPreferences prefs,String unit){
        synchronized(ledger){
            JSONArray holding=ledger.visible("hold33"),sold=ledger.visible("sales38"),history=ledger.visible("history37");
            double realized=MoneyMath.realized(sold);
            QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);long at=QuoteEngine.now();
            double[] marks=new double[4];boolean[] fresh=new boolean[4];
            for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",false,at);fresh[i]=QuoteEngine.positive(QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",true,at));}
            return new PortfolioViewData(holding,sold,history,PortfolioMetrics.compute(holding,marks,fresh),realized,QuoteEngine.ronFx(snap,unit));
        }
    }
}
