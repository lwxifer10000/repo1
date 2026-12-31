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
        final double[] values,costs;
        final double min,max;
        HistoryGraph(JSONArray rows){values=new double[rows.length()];costs=new double[rows.length()];double lo=Double.MAX_VALUE,hi=0;
            for(int i=0;i<rows.length();i++){JSONObject x=rows.optJSONObject(i);double value=x==null?0:x.optDouble("value",0),cost=x==null?0:x.optDouble("cost",0);
                values[i]=Double.isFinite(value)?value:0;costs[i]=Double.isFinite(cost)?cost:0;lo=Math.min(lo,Math.min(values[i],costs[i]));hi=Math.max(hi,Math.max(values[i],costs[i]));}
            min=values.length==0?0:lo;max=hi;
        }
    }
    static PortfolioViewData load(Ledger ledger,SharedPreferences prefs,String unit){
        synchronized(ledger){
            JSONArray holding=ledger.visible("hold33"),sold=ledger.visible("sales38"),history=ledger.visible("history37");
            double realized=0;for(int i=0;i<sold.length();i++){JSONObject x=sold.optJSONObject(i);realized+=x.optDouble("sale")-x.optDouble("cost");}
            QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);long at=QuoteEngine.now();
            double[] marks=new double[4];boolean[] fresh=new boolean[4];
            for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",false,at);fresh[i]=QuoteEngine.positive(QuoteEngine.price(prefs,snap,QuoteEngine.METALS[i],"RON",true,at));}
            return new PortfolioViewData(holding,sold,history,PortfolioMetrics.compute(holding,marks,fresh),realized,QuoteEngine.ronFx(snap,unit));
        }
    }
}
