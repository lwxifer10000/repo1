// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import java.time.*;
import java.util.*;
import org.json.*;

final class Series1130 {
    final List<TreeMap<Long,Double>> lines=new ArrayList<>();
    final TreeMap<Long,Double> ratio=new TreeMap<>();
    final double[] low=new double[4];
    final long tolerance;
    Series1130(JSONObject[] maps,long end,int days){
        tolerance=days==1?Analytics1130.ALIGN:0;
        for(int i=0;i<4;i++){
            TreeMap<Long,Double> data=new TreeMap<>();lines.add(data);low[i]=Double.POSITIVE_INFINITY;
            for(long d=end-days+1;d<=end;d++){
                JSONObject row=maps[i].optJSONObject(String.valueOf(d));if(row==null)continue;
                JSONArray ticks=days==1?row.optJSONArray("ticks"):null;
                if(ticks==null){
                    long time=days==1?row.optLong("at"):LocalDate.ofEpochDay(d).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
                    if(time>0&&QuoteEngine.positive(row.optDouble("last")))data.put(time,row.optDouble("last"));
                }else for(int t=0;t<ticks.length();t++){
                    JSONArray point=ticks.optJSONArray(t);
                    if(point!=null&&point.optLong(0)>0&&QuoteEngine.positive(point.optDouble(1)))data.put(point.optLong(0),point.optDouble(1));
                }
                if(QuoteEngine.positive(row.optDouble("low")))low[i]=Math.min(low[i],row.optDouble("low"));
            }
        }
        for(Map.Entry<Long,Double> gold:lines.get(0).entrySet()){
            double silver=Analytics1130.match(lines.get(1),gold.getKey(),tolerance);
            if(QuoteEngine.positive(silver))ratio.put(gold.getKey(),gold.getValue()/silver);
        }
    }
    static List<TreeMap<Long,Double>> normalize(List<TreeMap<Long,Double>> series,long tolerance){
        long start=Analytics1130.common(series,tolerance);
        List<TreeMap<Long,Double>> result=new ArrayList<>();
        TreeSet<Long> all=new TreeSet<>();
        if(start>=0)for(TreeMap<Long,Double> line:series)all.addAll(line.tailMap(start).keySet());
        for(TreeMap<Long,Double> line:series){
            TreeMap<Long,Double> values=new TreeMap<>();result.add(values);
            if(start<0||line.isEmpty())continue;
            double first=Analytics1130.match(line,start,tolerance);
            for(long t:all){
                double change=Insights1127.difference(Analytics1130.match(line,t,tolerance),first);
                if(Double.isFinite(change))values.put(t,change);
            }
        }
        return result;
    }
}
