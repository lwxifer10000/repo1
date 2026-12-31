package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.*;

/** Detached view model: complete reads and aggregates happen off the UI thread. */
final class PortfolioViewData {
    final JSONArray holdings,sales,history;
    final PortfolioMetrics metrics;
    final double realized,fx;
    private PortfolioViewData(JSONArray holdings,JSONArray sales,JSONArray history,PortfolioMetrics metrics,double realized,double fx){
        this.holdings=holdings;this.sales=sales;this.history=history;this.metrics=metrics;this.realized=realized;this.fx=fx;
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
