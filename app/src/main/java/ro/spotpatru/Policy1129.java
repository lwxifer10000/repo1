// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

final class Policy1129 {
    static boolean quiet(int start,int end,int hour){
        if(start<0||end<0||start==end)return false;
        return start<end?hour>=start&&hour<end:hour>=start||hour<end;
    }
    static double threshold(JSONObject row,double original){
        double percent=row.optDouble("percent1129",0),base=row.optDouble("base1129");
        if(!QuoteEngine.positive(percent)||!QuoteEngine.positive(base))return original;
        return base*(1+(row.optBoolean("above")?1:-1)*percent/100);
    }
    static boolean rearm(boolean above,double price,double target,double band){
        if(!(band>=0&&band<100))band=0;
        return above?price<target*(1-band/100):price>target*(1+band/100);
    }
    static double extreme(JSONObject days,long today,int window,boolean high){
        double best=Double.NaN;
        for(int i=1;i<=window;i++){
            JSONObject d=days.optJSONObject(Long.toString(today-i));if(d==null)continue;
            double v=d.optDouble(high?"high":"low");
            if(QuoteEngine.positive(v)&&(!Double.isFinite(best)||(high?v>best:v<best)))best=v;
        }
        return best;
    }
    private static final Map<String,Range> ranges=new HashMap<>();
    private static final class Range{
        final String raw;
        final long day;
        final double value;
        Range(String raw,long day,double value){this.raw=raw;this.day=day;this.value=value;}
    }
    static synchronized double cachedExtreme(String code,String unit,String raw,long day,int window,boolean high){
        String key=code+unit+window+high;
        Range previous=ranges.get(key);
        if(previous!=null&&previous.day==day&&raw.equals(previous.raw))return previous.value;
        double value=extreme(QuoteEngine.objJson(raw),day,window,high);
        if(ranges.size()>=96&&!ranges.containsKey(key))ranges.clear();
        ranges.put(key,new Range(raw,day,value));
        return value;
    }
    static double target(JSONObject row,QuoteEngine.Snapshot snap,SharedPreferences prefs,long now){
        int window=row.optInt("range1129",0),m=row.optInt("m",-1);
        if(window!=7&&window!=30&&window!=90&&window!=365)return threshold(row,AlertEngine.target(row,snap));
        if(m<0||m>3)return Double.NaN;
        String unit=row.optString("unit47","RON");
        String raw=prefs.getString(Observations1128.name(QuoteEngine.METALS[m],unit),"{}");
        return cachedExtreme(QuoteEngine.METALS[m],unit,raw,Observations1128.day(now),window,row.optBoolean("above"));
    }
    static void record(JSONObject store,JSONObject result)throws JSONException{
        if(ProviderDiagnostics1124.SKIPPED.equals(result.optString("state")))return;
        long at=result.optLong("at"),rev=result.optLong("revision");
        JSONObject stats=store.optJSONObject("window1129");
        if(stats==null||stats.optLong("rev",-1)!=rev)stats=new JSONObject().put("rev",rev);
        if(at<=stats.optLong("last"))return;
        JSONArray list=stats.optJSONArray("hours");if(list==null)list=new JSONArray();
        long hour=at/3600000;
        while(list.length()>0&&list.getJSONObject(0).optLong("h")<=hour-720)list.remove(0);
        JSONObject bucket=list.optJSONObject(list.length()-1);
        if(bucket==null||bucket.optLong("h")!=hour){bucket=new JSONObject().put("h",hour);list.put(bucket);}
        JSONObject received=QuoteEngine.obj(result,"received");
        boolean ok=received.length()>0;
        bucket.put("n",bucket.optInt("n")+1).put("ok",bucket.optInt("ok")+(ok?1:0));
        long elapsed=result.optLong("elapsed",-1);
        if(elapsed>=0)bucket.put("ms",bucket.optLong("ms")+elapsed).put("t",bucket.optInt("t")+1);
        bucket.put("requests",bucket.optLong("requests")+result.optInt("calls1130",0));
        stats.put("fail",ok?0:stats.optInt("fail")+1).put("last",at).put("hours",list);
        store.put("window1129",stats);
    }
    static long[] stats(JSONObject stats,int hours,long at){
        long[] sum=new long[4];JSONArray rows=stats.optJSONArray("hours");if(rows==null)return sum;
        for(int i=rows.length()-1;i>=0;i--){
            JSONObject b=rows.optJSONObject(i);if(b==null)continue;
            long age=at/3600000-b.optLong("h");if(age>=hours)break;if(age<0)continue;
            sum[0]+=b.optInt("n");sum[1]+=b.optInt("ok");sum[2]+=b.optLong("ms");sum[3]+=b.optInt("t");
        }
        return sum;
    }
    static long requests(JSONObject window,long since){
        long n=0;JSONArray hours=window.optJSONArray("hours");if(hours==null)return n;
        for(int i=0;i<hours.length();i++){JSONObject h=hours.optJSONObject(i);if(h!=null&&h.optLong("h")>=since/3600000)n+=h.optLong("requests");}
        return n;
    }
    static double score(JSONObject store,JSONObject quote,long now){
        long[] totals=stats(QuoteEngine.obj(store,"window1129"),168,now);
        double availability=(totals[1]+1d)/(totals[0]+2d);
        double latency=totals[3]>0?totals[2]/(double)totals[3]:2000;
        double age=Math.max(0,now-QuoteEngine.marketTime(quote))/7200000d;
        return 60*Math.max(0,1-age)+30*availability+10/(1+latency/1000);
    }
    static void best(JSONObject root,JSONObject results,long now,SharedPreferences prefs)throws JSONException{
        for(String code:QuoteEngine.METALS){
            JSONObject chosen=results.optJSONObject(code);double highest=-1;
            for(int i=0;i<QuoteEngine.SOURCE_COUNT;i++){
                JSONObject store=ProviderDiagnostics1124.state(root,i),q=ProviderDiagnostics1124.quote(root,i,code);
                if(!QuoteEngine.fresh(q,now)||!QuoteEngine.positive(q.optDouble("usd")))continue;
                if(ProviderDiagnostics1124.supportsKey(i)){
                    JSONObject attempt=ProviderDiagnostics1124.attempt(root,i,ProviderBackoff.revision(prefs,i));
                    if(!QuoteEngine.obj(attempt,"received").has(code)||ProviderDiagnostics1124.AUTH.equals(attempt.optString("reason")))continue;
                }
                if(chosen!=null&&QuoteEngine.fresh(chosen,now)&&QuoteEngine.marketTime(q)<QuoteEngine.marketTime(chosen))continue;
                double score=score(store,q,now);
                if(score>highest){highest=score;results.put(code,new JSONObject(q.toString()).put("ranked1129",true));}
            }
        }
    }
}
