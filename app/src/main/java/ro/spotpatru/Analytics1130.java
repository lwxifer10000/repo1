// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import java.time.*;
import java.util.*;
import org.json.*;

final class Analytics1130 {
    static final long ALIGN=300000;
    static final int[] PERIODS={1,7,30,365};
    final double[] returnsByMetal=new double[4],annual=new double[4],profit=new double[4];
    final ArrayList<JSONObject> top=new ArrayList<>();
    final TreeMap<Long,Double> comparison=new TreeMap<>();
    final TreeMap<Long,Double> capital=new TreeMap<>(),valuation=new TreeMap<>();
    final List<TreeMap<Long,Integer>> byMetal=new ArrayList<>();
    final JSONObject[] settings=new JSONObject[4];
    final PortfolioMetrics metrics;
    final double[] rates=new double[3];
    final long now;
    static double match(NavigableMap<Long,Double> series,long time,long tolerance){
        Long left=series.floorKey(time),right=series.ceilingKey(time);
        if(left!=null&&time-left<=tolerance&&(right==null||time-left<=right-time))return series.get(left);
        if(right!=null&&right-time<=tolerance)return series.get(right);
        return Double.NaN;
    }
    static long common(List<TreeMap<Long,Double>> lines,long tolerance){
        TreeSet<Long> keys=new TreeSet<>();int n=0;
        for(TreeMap<Long,Double> line:lines)if(!line.isEmpty()){keys.addAll(line.keySet());n++;}
        if(n<2)return -1;
        outer:for(long t:keys){
            for(TreeMap<Long,Double> line:lines)if(!line.isEmpty()&&!QuoteEngine.positive(match(line,t,tolerance)))continue outer;
            return t;
        }
        return -1;
    }
    static TreeMap<Long,Double> mean(TreeMap<Long,Double> series,int days){
        TreeMap<Long,Double> output=new TreeMap<>();
        ArrayDeque<Map.Entry<Long,Double>> q=new ArrayDeque<>();double sum=0;
        for(Map.Entry<Long,Double> point:series.entrySet()){
            q.add(point);sum+=point.getValue();
            while(Observations1128.day(point.getKey())-Observations1128.day(q.getFirst().getKey())>=days)sum-=q.remove().getValue();
            if(q.size()==days)output.put(point.getKey(),sum/days);
        }
        return output;
    }
    static double gain(JSONObject row,PortfolioMetrics metrics){
        int m=row.optInt("m",-1);
        if(m<0||m>3||!metrics.partKnown[m])return Double.NaN;
        return metrics.prices[m]*row.optDouble("g")*row.optDouble("p")/1000-row.optDouble("cost");
    }
    static double minimum(double paid,double grams,double fee,double spread){
        return grams>0&&fee>=0&&fee<100&&spread>=0&&spread<100?paid/grams/(1-fee/100)/(1-spread/100):Double.NaN;
    }
    static double maximum(double spot,double fine,double discount,double shipping,double costs){
        return QuoteEngine.positive(spot)&&fine>0&&discount>=0&&discount<=100?spot*fine*(1-discount/100)-shipping-costs:Double.NaN;
    }
    static Analytics1130 load(Ledger ledger,android.content.SharedPreferences prefs)throws Exception{
        JSONArray h,s,history,offline;
        synchronized(ledger){
            h=ledger.visible("hold33");s=ledger.visible("sales38");history=ledger.visible("history37");offline=ledger.visible(Ledger.EVENTS1123);
        }
        Analytics1130 result=new Analytics1130(h,s,history,offline,PortfolioMetrics.compute(h,prefs),QuoteEngine.now());
        QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);
        for(int i=0;i<3;i++)result.rates[i]=QuoteEngine.ronFx(snap,new String[]{"RON","EUR","USD"}[i]);
        for(int i=0;i<4;i++){
            String key="assumptions1130:"+QuoteEngine.METALS[i];
            result.settings[i]=prefs.contains(key)?new JSONObject(Ledger.open(key,prefs.getString(key,""))):new JSONObject();
        }
        return result;
    }
    Analytics1130(JSONArray h,JSONArray s,JSONArray hist,JSONArray offline,PortfolioMetrics metrics,long now)throws Exception{
        this.metrics=metrics;this.now=now;
        Arrays.fill(profit,Double.NaN);Arrays.fill(returnsByMetal,Double.NaN);Arrays.fill(annual,Double.NaN);
        long cutoff=0;for(int i=0;i<offline.length();i++)cutoff=Math.max(cutoff,offline.getJSONObject(i).optLong("time"));
        JSONArray[] open=new JSONArray[4],closed=new JSONArray[4];
        for(int m=0;m<4;m++){byMetal.add(new TreeMap<>());open[m]=new JSONArray();closed[m]=new JSONArray();}
        PriorityQueue<JSONObject> best=new PriorityQueue<>(Comparator.comparingDouble(row->gain(row,metrics)));
        double[] realized=new double[4];LocalDate today=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate();
        for(JSONArray group:new JSONArray[]{h,s})for(int i=0;i<group.length();i++){
            JSONObject row=group.getJSONObject(i);int m=row.optInt("m",-1);if(m<0||m>3)continue;
            try{long at=LocalDate.parse(row.optString("date")).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();byMetal.get(m).merge(at,1,(a,b)->a|b);}catch(java.time.DateTimeException ignored){}
            if(group==h){
                open[m].put(row);double g=gain(row,metrics);
                if(Double.isFinite(g)&&(best.size()<10||gain(best.peek(),metrics)<g)){best.add(row);if(best.size()>10)best.poll();}
            }else{
                closed[m].put(row);long sold=row.optLong("sold");if(sold<=0)continue;
                byMetal.get(m).merge(sold,2,(a,b)->a|b);
                for(int k=0;k<4;k++)if(sold>now-PERIODS[k]*86400000L&&sold<=now)realized[k]+=row.optDouble("sale")-row.optDouble("cost");
            }
        }
        while(!best.isEmpty())top.add(0,best.poll());
        JSONObject[] base=new JSONObject[4];double[] factor={1,1,1,1};int[] count=new int[4];
        double cumulative=1;
        for(int i=0;i<hist.length();i++){
            JSONObject row=hist.getJSONObject(i);long t=row.optLong("time");
            if(t<=0||t>now)continue;
            for(int k=0;k<4;k++)if(t<=now-PERIODS[k]*86400000L&&(base[k]==null||t>base[k].optLong("time")))base[k]=row;
            if(i==0)continue;
            JSONObject prev=hist.getJSONObject(i-1);JSONArray units=prev.optJSONArray("fine1129"),prices=prev.optJSONArray("marks1129"),next=row.optJSONArray("marks1129");
            boolean valid=prev.optLong("time")>cutoff&&prev.optLong("time")<t&&units!=null&&prices!=null&&next!=null&&(row.optBoolean("event1122")||row.optString("fine1129").equals(prev.optString("fine1129")));
            double link=valid?Finance1129.link(prev,row):Double.NaN;
            if(!QuoteEngine.positive(link)){comparison.clear();cumulative=1;}
            else{
                if(comparison.isEmpty())comparison.put(prev.getLong("time"),100d);
                cumulative*=link;if(Double.isFinite(cumulative))comparison.put(t,100*cumulative);
            }
            for(int m=0;m<4;m++){
                if(!valid||!QuoteEngine.positive(units.optDouble(m))||!QuoteEngine.positive(prices.optDouble(m))||!QuoteEngine.positive(next.optDouble(m))){factor[m]=1;count[m]=0;continue;}
                factor[m]*=next.optDouble(m)/prices.optDouble(m);count[m]++;
            }
        }
        for(int k=0;k<4;k++){
            if(count[k]>0&&metrics.held[k])returnsByMetal[k]=100*(factor[k]-1);
            if(metrics.partKnown[k]||!metrics.held[k])annual[k]=Insights1128.xirr(open[k],closed[k],metrics.held[k]?metrics.parts[k]:0,today);
            long start=now-PERIODS[k]*86400000L;
            if(metrics.known&&base[k]!=null&&start-base[k].optLong("time")<=3600000L&&cutoff<base[k].optLong("time"))
                profit[k]=metrics.value-metrics.cost+realized[k]-base[k].optDouble("value")+base[k].optDouble("cost");
        }
        PortfolioViewData.HistoryGraph graph=new PortfolioViewData.HistoryGraph(hist);
        for(int i=0;i<graph.times.length;i++){
            capital.put(graph.times[i],graph.costs[i]);valuation.put(graph.times[i],graph.values[i]);
        }
    }
}
