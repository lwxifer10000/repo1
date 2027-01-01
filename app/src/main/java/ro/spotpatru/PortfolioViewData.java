package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;

/** Detached view model: complete reads and aggregates happen off the UI thread. */
final class PortfolioViewData {
    final JSONArray holdings,sales;
    final HistoryGraph historyGraph;
    final PortfolioMetrics metrics;
    final double realized,fx;
    final double[] currencyFx;
    private PortfolioViewData(JSONArray holdings,JSONArray sales,JSONArray history,PortfolioMetrics metrics,double realized,double fx,double[] currencyFx){
        this.holdings=holdings;this.sales=sales;this.historyGraph=new HistoryGraph(history);this.metrics=metrics;this.realized=realized;this.fx=fx;this.currencyFx=currencyFx;
    }
    static final class HistoryGraph{
        final double[] values,costs; final long[] times;
        final double min,max;
        static final int MAX_RENDER_POINTS=2048;
        HistoryGraph(JSONArray rows){java.util.ArrayList<JSONObject> sorted=new java.util.ArrayList<>();for(int i=0;i<rows.length();i++){JSONObject x=rows.optJSONObject(i);if(x!=null)sorted.add(x);}sorted.sort(java.util.Comparator.comparingLong(x->x.optLong("time")));
            int n=sorted.size();java.util.ArrayList<Integer> selected=new java.util.ArrayList<>();double lo=Double.MAX_VALUE,hi=0;
            if(n<=MAX_RENDER_POINTS){for(int i=0;i<n;i++)selected.add(i);}
            else{
                // Retain first/last and both extrema of both series in each chronological bucket.
                selected.add(0);int buckets=(MAX_RENDER_POINTS-2)/4;
                for(int bucket=0;bucket<buckets;bucket++){
                    int start=1+(int)((long)(n-2)*bucket/buckets),end=1+(int)((long)(n-2)*(bucket+1)/buckets);
                    if(start>=end)continue;int minV=start,maxV=start,minC=start,maxC=start;
                    for(int i=start+1;i<end;i++){JSONObject x=sorted.get(i);if(number(x,"value")<number(sorted.get(minV),"value"))minV=i;if(number(x,"value")>number(sorted.get(maxV),"value"))maxV=i;if(number(x,"cost")<number(sorted.get(minC),"cost"))minC=i;if(number(x,"cost")>number(sorted.get(maxC),"cost"))maxC=i;}
                    int[] indices={minV,maxV,minC,maxC};java.util.Arrays.sort(indices);for(int index:indices)if(selected.get(selected.size()-1)!=index)selected.add(index);
                }
                selected.add(n-1);
            }
            values=new double[selected.size()];costs=new double[selected.size()];times=new long[selected.size()];
            for(int i=0;i<selected.size();i++){JSONObject x=sorted.get(selected.get(i));times[i]=x.optLong("time");values[i]=number(x,"value");costs[i]=number(x,"cost");lo=Math.min(lo,Math.min(values[i],costs[i]));hi=Math.max(hi,Math.max(values[i],costs[i]));}
            min=values.length==0?0:lo;max=hi;
        }
        private static double number(JSONObject x,String key){double v=x.optDouble(key,0);return Double.isFinite(v)?v:0;}
        float fraction(int i){if(times.length<2)return 0;long span=times[times.length-1]-times[0];return span>0?(float)((double)(times[i]-times[0])/span):i/(float)(times.length-1);}
    }
    static PortfolioViewData load(Ledger ledger,SharedPreferences prefs,String unit){
        JSONArray holding,sold,history;QuoteEngine.Snapshot snap;long at;
        synchronized(ledger){holding=ledger.visible("hold33");sold=ledger.visible("sales38");history=ledger.visible("history37");snap=QuoteEngine.snapshot(prefs);at=QuoteEngine.now();}
            double realized=MoneyMath.realized(sold);
            double[] marks=new double[4];boolean[] fresh=new boolean[4];
            for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",false,at);fresh[i]=QuoteEngine.positive(QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",true,at));}
            return new PortfolioViewData(holding,sold,history,PortfolioMetrics.compute(holding,marks,fresh),realized,QuoteEngine.ronFx(snap,unit),new double[]{QuoteEngine.ronFx(snap,"RON"),QuoteEngine.ronFx(snap,"EUR"),QuoteEngine.ronFx(snap,"USD")});
    }
}
