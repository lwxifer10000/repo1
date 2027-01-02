// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import java.math.*;
import java.util.*;
import org.json.*;

final class Finance1129 {
    static final MathContext MC=MathContext.DECIMAL128;
    static BigDecimal n(double v){
        if(!Double.isFinite(v)||v<0)throw new IllegalArgumentException();
        return BigDecimal.valueOf(v);
    }
    static double finite(BigDecimal v){
        double amount=v.doubleValue();if(!Double.isFinite(amount))throw new ArithmeticException();return amount;
    }
    static final class Offer {
        final double fine,total,unit,spotValue,premium,net,profit,breakEven,average;
        final int metal;
        Offer(int m,double grams,double purity,double price,double shipping,double costs,double bid,double fee,double spot,double held,double capital){
            if(m<0||m>3||!(grams>0&&purity>0&&purity<=1000&&price>0&&fee>=0&&fee<100))throw new IllegalArgumentException();
            metal=m;
            BigDecimal weight=n(grams).multiply(n(purity)).movePointLeft(3);
            BigDecimal sum=n(price).add(n(shipping)).add(n(costs));
            BigDecimal keep=BigDecimal.ONE.subtract(n(fee).movePointLeft(2));
            fine=finite(weight);total=finite(sum);unit=finite(sum.divide(weight,MC));
            if(fine<=0||unit<=0)throw new ArithmeticException();
            spotValue=QuoteEngine.positive(spot)?finite(weight.multiply(n(spot))):Double.NaN;
            premium=QuoteEngine.positive(spot)?Insights1127.difference(unit,spot):Double.NaN;
            BigDecimal proceeds=weight.multiply(n(bid)).multiply(keep);
            net=bid>0?finite(proceeds):Double.NaN;
            profit=bid>0?finite(proceeds.subtract(sum)):Double.NaN;
            breakEven=finite(sum.divide(weight.multiply(keep),MC));
            average=Double.isFinite(capital)&&Double.isFinite(held)?finite(sum.add(n(capital)).divide(weight.add(n(held)),MC)):Double.NaN;
        }
    }
    static final class Group {
        BigDecimal fine=BigDecimal.ZERO,cost=BigDecimal.ZERO;
        double value;int count;
        void add(BigDecimal weight,double paid,double mark){
            fine=fine.add(weight);cost=cost.add(n(paid));count++;
            value+=weight.doubleValue()*mark;
        }
        double average(){return fine.signum()>0?cost.divide(fine,MC).doubleValue():Double.NaN;}
    }
    final Map<String,Group> purities=new TreeMap<>();
    final Group[] kinds={new Group(),new Group(),new Group(),new Group()};
    final double twr;
    final long since;
    final double[] realized;
    Finance1129(JSONArray rows,JSONArray history,PortfolioMetrics metrics){
        this(rows,history,metrics,new JSONArray(),new JSONArray(),new long[0]);
    }
    Finance1129(JSONArray rows,JSONArray history,PortfolioMetrics metrics,JSONArray offline,JSONArray sales,long[] times){
        realized=new double[times.length];
        for(int i=0;i<sales.length();i++){
            JSONObject row=sales.optJSONObject(i);if(row==null||row.optLong("sold")<=0)continue;
            int k=Arrays.binarySearch(times,row.optLong("sold"));if(k<0)k=-1-k;
            if(k<times.length)realized[k]+=row.optDouble("sale")-row.optDouble("cost");
        }
        for(int i=1;i<realized.length;i++)realized[i]+=realized[i-1];
        long cutoff=0;
        for(int i=0;i<offline.length();i++){
            JSONObject event=offline.optJSONObject(i);
            if(event!=null)cutoff=Math.max(cutoff,event.optLong("time"));
        }
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            int m=row.optInt("m",-1),type=row.optInt("product1129",0);
            double p=row.optDouble("p"),g=row.optDouble("g"),paid=row.optDouble("cost");
            if(m<0||m>=4||!QuoteEngine.positive(g)||!QuoteEngine.positive(p)||p>1000||!Double.isFinite(paid)||paid<0)continue;
            BigDecimal fine=n(g).multiply(n(p)).movePointLeft(3);
            String key=QuoteEngine.METALS[m]+" · "+n(p).stripTrailingZeros().toPlainString()+"‰";
            purities.computeIfAbsent(key,k->new Group()).add(fine,paid,metrics.prices[m]);
            kinds[type>=0&&type<4?type:0].add(fine,paid,metrics.prices[m]);
        }
        // Reprice the previous basket immediately before each observed change in quantities.
        double factor=1;long first=0;int periods=0;
        for(int i=history.length()-1;i>0;i--){
            JSONObject a=history.optJSONObject(i-1),b=history.optJSONObject(i);
            if(a==null||b==null||b.optLong("time")<=a.optLong("time")||a.optLong("time")<=cutoff)break;
            if(!b.optBoolean("event1122")&&!a.optString("fine1129").equals(b.optString("fine1129")))break;
            double change=link(a,b);if(!Double.isFinite(change))break;
            factor*=change;first=a.optLong("time");periods++;
        }
        since=first;twr=periods>0&&Double.isFinite(factor)?(factor-1)*100:Double.NaN;
    }
    static double link(JSONObject a,JSONObject b){
        JSONArray grams=a.optJSONArray("fine1129"),prices=b.optJSONArray("marks1129");
        if(grams==null||prices==null||grams.length()!=4||prices.length()!=4||!QuoteEngine.positive(a.optDouble("value")))return Double.NaN;
        double end=0;
        for(int m=0;m<4;m++){
            double g=grams.optDouble(m),q=prices.optDouble(m);
            if(!Double.isFinite(g)||g<0||g>0&&!QuoteEngine.positive(q))return Double.NaN;
            if(g>0)end+=g*q;
        }
        return end>0?end/a.optDouble("value"):Double.NaN;
    }
    static void stamp(JSONObject point,PortfolioMetrics metrics,boolean[] fresh)throws JSONException{
        JSONArray grams=new JSONArray(),prices=new JSONArray();
        for(int i=0;i<4;i++){grams.put(metrics.basis[i].grams());prices.put(fresh[i]?metrics.prices[i]:0d);}
        point.put("fine1129",grams).put("marks1129",prices);
    }
}
