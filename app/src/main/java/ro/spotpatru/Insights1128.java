// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import org.json.*;

final class Insights1128 {
    private Insights1128(){}
    static double profit(double grams,double available,double capital,double net){
        if(!QuoteEngine.positive(grams)||grams>available||!QuoteEngine.positive(available)||!Double.isFinite(capital)||!Double.isFinite(net))return Double.NaN;
        return MoneyMath.subtract(net,MoneyMath.portion(capital,grams,available));
    }
    static double net(double grams,double bid,double percent,double fixed){
        if(!QuoteEngine.positive(grams)||!QuoteEngine.positive(bid)||!(percent>=0&&percent<100)||!Double.isFinite(fixed)||fixed<0)return Double.NaN;
        return BigDecimal.valueOf(grams).multiply(BigDecimal.valueOf(bid))
            .multiply(BigDecimal.ONE.subtract(BigDecimal.valueOf(percent).movePointLeft(2))).subtract(BigDecimal.valueOf(fixed)).doubleValue();
    }
    static String precise(double v,Locale locale){
        if(!Double.isFinite(v))return "—";
        if(v==0||Math.abs(v)>=.01)return String.format(locale,"%.2f",v);
        if(Math.abs(v)<.000001)return String.format(locale,"%.2e",v);
        return String.format(locale,"%.6f",v).replaceFirst("0+$","");
    }
    // One sign change guarantees a unique root. Never invent missing purchase dates.
    static double xirr(JSONArray holdings,JSONArray sold,double value,LocalDate today){
        if(!Double.isFinite(value)||value<0)return Double.NaN;
        TreeMap<LocalDate,BigDecimal> flow=new TreeMap<>();
        try{
            for(JSONArray group:new JSONArray[]{holdings,sold}){
                String last="";LocalDate bought=null;
                for(int i=0;i<group.length();i++){
                    JSONObject row=group.getJSONObject(i);
                    String raw=row.getString("date");
                    if(!last.equals(raw)||bought==null){bought=LocalDate.parse(raw);last=raw;}
                    double cost=row.getDouble("cost");
                    if(cost<0||bought.isAfter(today))return Double.NaN;
                    flow.merge(bought,BigDecimal.valueOf(cost).negate(),BigDecimal::add);
                    if(group==sold){
                        long at=row.getLong("sold");double proceeds=row.getDouble("sale");
                        LocalDate sale=Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate();
                        if(at<=0||sale.isAfter(today)||sale.isBefore(bought)||proceeds<0)return Double.NaN;
                        flow.merge(sale,BigDecimal.valueOf(proceeds),BigDecimal::add);
                    }
                }
            }
            flow.merge(today,BigDecimal.valueOf(value),BigDecimal::add);
            flow.values().removeIf(n->n.signum()==0);
            if(flow.size()<2||flow.firstEntry().getValue().signum()>=0||flow.lastEntry().getValue().signum()<=0)return Double.NaN;
            double[] years=new double[flow.size()],amount=new double[flow.size()];
            boolean positive=false;int i=0;
            for(Map.Entry<LocalDate,BigDecimal> entry:flow.entrySet()){
                amount[i]=entry.getValue().doubleValue();
                if(!Double.isFinite(amount[i])||positive&&amount[i]<0)return Double.NaN;
                positive|=amount[i]>0;
                years[i++]=(entry.getKey().toEpochDay()-flow.firstKey().toEpochDay())/365d;
            }
            double low=-15,high=15;
            for(int step=0;step<68;step++){
                double mid=step==0?low:step==1?high:(low+high)/2,sum=0;
                double anchor=mid<0?years[i-1]:0;
                for(int j=0;j<i;j++)sum+=amount[j]*Math.exp(-mid*(years[j]-anchor));
                if(!Double.isFinite(sum)||step==0&&sum<0||step==1&&sum>0)return Double.NaN;
                if(sum==0)return Math.expm1(mid);
                if(step>=2){if(sum>0)low=mid;else high=mid;}
            }
            return Math.expm1((low+high)/2);
        }catch(Exception invalid){return Double.NaN;}
    }
    static boolean repeat(boolean fired,long sent,long now,int minutes){
        return fired&&minutes>=15&&sent>0&&now>=sent&&now-sent>=minutes*60000L;
    }
    static double distance(double price,double target,boolean above){
        if(!QuoteEngine.positive(price)||!QuoteEngine.positive(target))return Double.POSITIVE_INFINITY;
        return Math.max(0,(above?target-price:price-target)/price);
    }
    // One record per observed market date, in the chosen display currency.
    static JSONObject observe(JSONObject days,String day,long time,double price,long cutoff)throws JSONException{
        if(!QuoteEngine.positive(price))return days;
        Iterator<String> keys=days.keys();
        while(keys.hasNext())if(Long.parseLong(keys.next())<cutoff)keys.remove();
        JSONObject d=days.optJSONObject(day);
        if(d==null){d=new JSONObject().put("first",price).put("low",price).put("high",price).put("n",0);days.put(day,d);}
        if(time<=d.optLong("at"))return days;
        d.put("at",time).put("last",price).put("low",Math.min(d.getDouble("low"),price))
            .put("high",Math.max(d.getDouble("high"),price)).put("n",d.optInt("n")+1);
        return days;
    }
}
