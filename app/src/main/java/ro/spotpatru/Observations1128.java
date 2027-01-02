// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;
import java.time.*;

final class Observations1128 {
    private Observations1128(){}
    static long day(long stamp){return Instant.ofEpochMilli(stamp).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();}
    static String name(String code,String unit){return "spotDays1128:"+unit+code;}
    static synchronized void record(SharedPreferences p){
        long now=QuoteEngine.now(),today=day(now);
        QuoteEngine.Snapshot snap=QuoteEngine.snapshot(p);
        SharedPreferences.Editor edit=p.edit();
        boolean changed=false;
        for(int i=0;i<QuoteEngine.METALS.length;i++){
            String code=QuoteEngine.METALS[i];long stamp=snap.marketAt(i);
            if(stamp<=0||stamp>now)continue;
            String key=String.valueOf(day(stamp));
            for(String unit:QuoteEngine.UNITS){
                double price=snap.price(code,unit,true,now);
                if(!QuoteEngine.positive(price))continue;
                String name=name(code,unit);
                if(p.getLong(name+":last",0)>=stamp)continue;
                try{
                    JSONObject days=new JSONObject(p.getString(name,"{}"));
                    Insights1128.observe(days,key,stamp,price,today-365);
                    JSONObject daily=days.getJSONObject(key);
                    JSONArray ticks=daily.optJSONArray("ticks");
                    if(ticks==null)ticks=new JSONArray();
                    while(ticks.length()>=96)ticks.remove(0);
                    daily.put("ticks",ticks.put(new JSONArray().put(stamp).put(price)));
                    JSONObject prior=days.optJSONObject(String.valueOf(day(stamp)-1));
                    if(prior!=null)prior.remove("ticks");
                    edit.putString(name,days.toString()).putLong(name+":last",stamp);changed=true;
                }catch(Exception ignored){edit.remove(name);changed=true;}
            }
        }
        if(changed)edit.apply();
    }
    static final String HISTORY="sentAlerts1128";
    static JSONArray history(SharedPreferences p)throws Exception{
        String raw=p.getString(HISTORY,"");
        return raw.isEmpty()?new JSONArray():new JSONArray(Ledger.open(HISTORY,raw));
    }
    static void append(SharedPreferences p,JSONArray batch){
        if(batch.length()==0)return;
        try{
            JSONArray previous=history(p),out=new JSONArray();
            for(int i=batch.length()-1;i>=0&&out.length()<100;i--)out.put(batch.get(i));
            for(int i=0;i<previous.length()&&out.length()<100;i++)out.put(previous.get(i));
            p.edit().putString(HISTORY,Ledger.seal(HISTORY,out.toString())).apply();
        }catch(Exception e){android.util.Log.w("MetalPrices","Alert history unavailable");}
    }
    static JSONArray ordered(JSONArray rows,SharedPreferences p){
        if(!p.getBoolean("nearest1128",false))return rows;
        QuoteEngine.Snapshot snap=QuoteEngine.snapshot(p);long now=QuoteEngine.now();
        java.util.ArrayList<JSONObject> items=new java.util.ArrayList<>();
        java.util.IdentityHashMap<JSONObject,Double> keys=new java.util.IdentityHashMap<>();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            int m=row.optInt("m",-1);
            double price=m<0||m>=4||!AlertEngine.targetFresh(row,snap,now)?Double.NaN:snap.price(QuoteEngine.METALS[m],row.optString("unit47","RON"),true,now);
            keys.put(row,Insights1128.distance(price,Policy1129.target(row,snap,p,now),row.optBoolean("above")));items.add(row);
        }
        items.sort(java.util.Comparator.comparingDouble(keys::get));
        JSONArray result=new JSONArray();for(JSONObject item:items)result.put(item);
        return result;
    }
}
