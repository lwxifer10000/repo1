package ro.spotpatru;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;

/** One foreground/background writer sharing the ledger lock and source freshness checks. */
final class PortfolioHistory {
    static boolean record(Context c,SharedPreferences p,long at)throws Exception{
        return record(Ledger.get(c),p,at,false);
    }
    static void recordMutation(Ledger ledger){
        try{record(ledger,ledger.legacy,QuoteEngine.now(),true);}catch(Exception e){android.util.Log.w("MetalPrices","Portfolio event history deferred");}
    }
    private static boolean record(Ledger ledger,SharedPreferences p,long at,boolean event)throws Exception{
        synchronized(ledger){
            JSONArray holdings=ledger.visible("hold33");Ledger.CollectionSnapshot history=ledger.collectionSnapshot("history37");JSONArray points=history.visible;
            if(holdings.length()==0){
                if(points.length()==0&&!event)return false;
                if(!event&&points.length()>0){JSONObject latest=null;for(int i=0;i<points.length();i++){JSONObject x=points.getJSONObject(i);if(latest==null||x.optLong("time")>=latest.optLong("time"))latest=x;}if(latest!=null&&latest.optDouble("value")==0&&latest.optDouble("cost")==0)return false;}
            }
            QuoteEngine.Snapshot snap=QuoteEngine.snapshot(p);double[] marks=new double[4];boolean[] fresh=new boolean[4];
            for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(p,snap,QuoteEngine.METALS[i],"RON",true,at);fresh[i]=QuoteEngine.positive(marks[i]);}
            PortfolioMetrics metrics=PortfolioMetrics.compute(holdings,marks,fresh);
            if(!metrics.fresh||!metrics.known||!Double.isFinite(metrics.value)||!Double.isFinite(metrics.cost))return false;
            JSONObject point=new JSONObject().put("time",at).put("value",metrics.value).put("cost",metrics.cost);
            Finance1129.stamp(point,metrics,fresh);
            if(event)point.put("event1122",true);
            if(!append(points,point))return false;
            ledger.writePrepared(history,points,false);return true;
        }
    }
    // Bucket by UTC hour, not by time since the last replacement.
    static boolean append(JSONArray points,JSONObject point)throws JSONException {
        long at=point.getLong("time"),latest=0;int index=-1;
        if(at<=0)return false;
        for(int i=0;i<points.length();i++){long t=points.getJSONObject(i).optLong("time");if(t>=latest){latest=t;index=i;}}
        if(at<latest)return false;
        if(index>=0&&(at==latest||at/QuoteEngine.HOUR==latest/QuoteEngine.HOUR&&!point.optBoolean("event1122")&&!points.getJSONObject(index).optBoolean("event1122")))points.put(index,point);
        else points.put(point);
        return true;
    }
}
