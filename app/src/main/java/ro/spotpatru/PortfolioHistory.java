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
            JSONObject point=new JSONObject().put("time",at).put("value",metrics.value).put("cost",metrics.cost);
            if(!append(points,point))return false;
            ledger.write("history37",points);return true;
        }
    }
    // Bucket by UTC hour, not by time since the last replacement.
    static boolean append(JSONArray points,JSONObject point)throws JSONException {
        long at=point.getLong("time"),latest=0;int index=-1;
        if(at<=0)return false;
        for(int i=0;i<points.length();i++){long t=points.getJSONObject(i).optLong("time");if(t>=latest){latest=t;index=i;}}
        if(at<latest)return false;
        if(index>=0&&at/QuoteEngine.HOUR==latest/QuoteEngine.HOUR)points.put(index,point);
        else points.put(point);
        return true;
    }
}
