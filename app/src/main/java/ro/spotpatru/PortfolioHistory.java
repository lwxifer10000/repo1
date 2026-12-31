package ro.spotpatru;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;

/** One foreground/background writer sharing the ledger lock and source freshness checks. */
final class PortfolioHistory {
    static boolean record(Context c,SharedPreferences p,long at)throws Exception{
        Ledger ledger=Ledger.get(c);synchronized(ledger){
            JSONArray holdings=ledger.visible("hold33");if(holdings.length()==0)return false;
            QuoteEngine.Snapshot snap=QuoteEngine.snapshot(p);double[] marks=new double[4];boolean[] fresh=new boolean[4];
            for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(p,snap,QuoteEngine.METALS[i],"RON",true,at);fresh[i]=QuoteEngine.positive(marks[i]);}
            PortfolioMetrics metrics=PortfolioMetrics.compute(holdings,marks,fresh);
            if(!metrics.fresh||!metrics.known||!Double.isFinite(metrics.value)||!Double.isFinite(metrics.cost))return false;
            JSONArray points=ledger.visible("history37");
            long latest=points.length()==0?0:points.getJSONObject(points.length()-1).optLong("time");
            if(at<latest)return false; // a clock rollback never replaces a newer observation
            JSONObject point=new JSONObject().put("time",at).put("value",metrics.value).put("cost",metrics.cost);
            if(latest>0&&at-latest<QuoteEngine.HOUR)points.put(points.length()-1,point);else points.put(point);
            while(points.length()>10000)points.remove(0);
            ledger.write("history37",points);return true;
        }
    }
}
