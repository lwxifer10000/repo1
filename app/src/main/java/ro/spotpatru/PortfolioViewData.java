package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;

/** Detached view model: complete reads and aggregates happen off the UI thread. */
final class PortfolioViewData {
    final JSONArray holdings,sales,offlineEvents;
    final int holdingCount,saleCount;
    // Keep only counts and aggregates in the overview's long-lived view listeners.
    private PortfolioViewData(PortfolioViewData source){
        holdings=new JSONArray();sales=new JSONArray();
        holdingCount=source.holdingCount;saleCount=source.saleCount;
        offlineEvents=source.offlineEvents;historyRanges=source.historyRanges;historyGraph=source.historyGraph;
        analysis=source.analysis;annual=source.annual;metrics=source.metrics;realized=source.realized;fx=source.fx;currencyFx=source.currencyFx;
    }
    PortfolioViewData overview(){return new PortfolioViewData(this);}
    final HistoryGraph historyGraph;
    static final int[] HISTORY_DAYS={7,30,90,0};
    final HistoryGraph[] historyRanges;
    final PortfolioMetrics metrics;

    final Finance1129 analysis; final double realized,fx,annual;
    final double[] currencyFx;
    private PortfolioViewData(JSONArray holdings,JSONArray sales,JSONArray history,JSONArray offlineEvents,PortfolioMetrics metrics,double realized,double fx,double[] currencyFx,boolean overview){
        this.historyRanges=HistoryGraph.ranges(history);this.historyGraph=historyRanges[3];
        analysis=overview?new Finance1129(holdings,history,metrics,offlineEvents,sales,historyGraph.times):null;annual=overview&&metrics.known?Insights1128.xirr(holdings,sales,metrics.value,java.time.LocalDate.now()):Double.NaN;
        this.holdings=holdings;this.sales=sales;holdingCount=holdings.length();saleCount=sales.length();this.offlineEvents=offlineEvents;this.metrics=metrics;this.realized=realized;this.fx=fx;this.currencyFx=currencyFx;
    }
    static final class HistoryGraph{
        final double[] values,costs; final long[] times;
        final double min,max;
        static final int MAX_RENDER_POINTS=2048;
        HistoryGraph(JSONArray rows){this(sortedRows(rows));}
        private static java.util.ArrayList<JSONObject> sortedRows(JSONArray rows){
            java.util.ArrayList<JSONObject> sorted=new java.util.ArrayList<>();
            for(int i=0;i<rows.length();i++){JSONObject x=rows.optJSONObject(i);if(x!=null)sorted.add(x);}
            sorted.sort(java.util.Comparator.comparingLong(x->x.optLong("time")));return sorted;
        }
        static HistoryGraph[] ranges(JSONArray rows){
            java.util.ArrayList<JSONObject> sorted=sortedRows(rows);HistoryGraph[] graphs=new HistoryGraph[HISTORY_DAYS.length];
            long last=sorted.isEmpty()?0:sorted.get(sorted.size()-1).optLong("time");
            for(int k=0;k<graphs.length;k++){
                int start=0;if(HISTORY_DAYS[k]>0){long cutoff=last-HISTORY_DAYS[k]*86400000L;
                    int lo=0,hi=sorted.size();while(lo<hi){int mid=(lo+hi)>>>1;if(sorted.get(mid).optLong("time")<cutoff)lo=mid+1;else hi=mid;}start=lo;}
                // Equal ranges can share their read-only arrays, including empty portfolios.
                for(int prior=0;prior<k;prior++){
                    HistoryGraph previous=graphs[prior];
                    if(sorted.isEmpty()||previous.times.length>0&&previous.times[0]==sorted.get(start).optLong("time")){
                        graphs[k]=previous;break;
                    }
                }
                if(graphs[k]==null)graphs[k]=new HistoryGraph(sorted.subList(start,sorted.size()));
            }
            return graphs;
        }
        private HistoryGraph(java.util.List<JSONObject> sorted){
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
        float fraction(int i){if(times.length<2)return 0;double span=(double)times[times.length-1]-times[0];return span>0?(float)(((double)times[i]-times[0])/span):i/(float)(times.length-1);}
    }
    static JSONArray filter1122(JSONArray source,int metal,String query){
        if(metal<0&&(query==null||query.trim().isEmpty()))return source;
        String q=query==null?"":query.trim().toLowerCase(java.util.Locale.ROOT);JSONArray result=new JSONArray();
        for(int i=0;i<source.length();i++){
            JSONObject row=source.optJSONObject(i);if(row==null||metal>=0&&row.optInt("m",-1)!=metal)continue;
            String value=(row.optString("name")+" "+row.optString("maker")+" "+row.optString("serial")+" "+row.optString("shop")+" "+row.optString("date")).toLowerCase(java.util.Locale.ROOT);
            if(q.isEmpty()||value.contains(q))result.put(row);
        }
        return result;
    }
    static PortfolioViewData load(Ledger ledger,SharedPreferences prefs,String unit){return load(ledger,prefs,unit,0,-1,"");}
    /** A detail page does not load or decimate history or the other record collection. */
    static PortfolioViewData load(Ledger ledger,SharedPreferences prefs,String unit,int panel,int metal,String query){
        JSONArray holding,sold,history,offlineEvents;QuoteEngine.Snapshot snap;long at;
        synchronized(ledger){
            holding=panel==2?new JSONArray():ledger.visible("hold33");sold=panel==1?new JSONArray():ledger.visible("sales38");history=panel==0?ledger.visible("history37"):new JSONArray();offlineEvents=panel==0?ledger.visible(Ledger.EVENTS1123):new JSONArray();
            snap=QuoteEngine.snapshot(prefs);at=QuoteEngine.now();
        }
        if(panel==1)holding=filter1122(holding,metal,query);
        if(panel==2)sold=filter1122(sold,metal,query);
        double realized=MoneyMath.realized(sold);
        double[] marks=new double[4];boolean[] fresh=new boolean[4];
        for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",false,at);fresh[i]=QuoteEngine.positive(QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",true,at));}
        return new PortfolioViewData(holding,sold,history,offlineEvents,PortfolioMetrics.compute(holding,marks,fresh),realized,QuoteEngine.ronFx(snap,unit),new double[]{QuoteEngine.ronFx(snap,"RON"),QuoteEngine.ronFx(snap,"EUR"),QuoteEngine.ronFx(snap,"USD")},panel==0);
    }
}
