// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Arrays;
import org.json.*;

/** Cost basis for open positions only. No simulated amount is written to the ledger. */
final class Insights1127 {
    private Insights1127() {}
    static final class Basis {
        private BigDecimal fine=BigDecimal.ZERO, cost=BigDecimal.ZERO;
        private final BigDecimal[] original={BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO};
        private boolean valid=true, convertible=true;
        void add(JSONObject row) {
            double g=row.optDouble("g"), p=row.optDouble("p"), c=row.optDouble("cost");
            if(!QuoteEngine.positive(g)||!QuoteEngine.positive(p)||p>1000||!Double.isFinite(c)||c<0){
                valid=false;return;
            }
            fine=fine.add(BigDecimal.valueOf(g).multiply(BigDecimal.valueOf(p)).movePointLeft(3));
            cost=cost.add(BigDecimal.valueOf(c));
            String unit=row.optString("costUnit61","");
            int index=Arrays.asList("RON","EUR","USD").indexOf(unit);
            double paid=index==0?c:row.optDouble("costOriginal61");
            if(index<0||!Double.isFinite(paid)||paid<0)convertible=false;
            else original[index]=original[index].add(BigDecimal.valueOf(paid));
        }
        double grams(){return valid?fine.doubleValue():Double.NaN;}
        double capital(){return valid?cost.doubleValue():Double.NaN;}
        double average(){return valid&&fine.signum()>0?cost.divide(fine,MathContext.DECIMAL128).doubleValue():Double.NaN;}
        // Revalue each original payment in RON using today's units per RON.
        double fxEffect(double[] rates){
            if(!valid||!convertible)return Double.NaN;
            BigDecimal delta=cost.negate();
            for(int i=0;i<original.length;i++)if(original[i].signum()!=0){
                if(!QuoteEngine.positive(rates[i]))return Double.NaN;
                delta=delta.add(original[i].divide(BigDecimal.valueOf(rates[i]),MathContext.DECIMAL128));
            }
            return delta.doubleValue();
        }
        double net(double bid,double fee){
            if(!valid||!QuoteEngine.positive(bid)||!Double.isFinite(fee)||fee<0||fee>=100)return Double.NaN;
            return fine.multiply(BigDecimal.valueOf(bid)).multiply(BigDecimal.ONE.subtract(BigDecimal.valueOf(fee).movePointLeft(2))).doubleValue();
        }
        double breakEven(double fee){
            return fee>=0&&fee<100?average()/(1-fee/100):Double.NaN;
        }
    }
    static int alertIndex(JSONArray rows,String id){
        if(id==null||id.isEmpty())return -1;
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);
            if(row!=null&&id.equals(row.optString("id119")))return i;
        }
        return -1;
    }
    static boolean dailyOld(long market,long now){
        return market<=0||market>now+300000||now-market>36*3600000L;
    }
    static double median(JSONObject root,String code,long now){
        double[] a=new double[QuoteEngine.SOURCE_COUNT];int n=0;
        for(int i=0;i<a.length;i++){
            JSONObject q=ProviderDiagnostics1124.quote(root,i,code);
            if(QuoteEngine.fresh(q,now)&&QuoteEngine.positive(q.optDouble("usd")))a[n++]=q.optDouble("usd");
        }
        if(n<3)return Double.NaN;
        Arrays.sort(a,0,n);
        return (a[(n-1)/2]+a[n/2])/2;
    }
    static double difference(double price,double reference){
        return QuoteEngine.positive(price)&&QuoteEngine.positive(reference)?(price/reference-1)*100:Double.NaN;
    }
    static void record(JSONObject store,JSONObject result)throws JSONException{
        if(ProviderDiagnostics1124.SKIPPED.equals(result.optString("state")))return;
        long at=result.optLong("at"),rev=result.optLong("revision");
        JSONObject stats=store.optJSONObject("stats1127");
        if(stats==null||stats.optLong("revision",-1)!=rev)stats=new JSONObject().put("revision",rev);
        if(at<=stats.optLong("last"))return;
        stats.put("last",at).put("count",stats.optLong("count")+1);
        if(QuoteEngine.obj(result,"received").length()>0)stats.put("usable",stats.optLong("usable")+1);
        long ms=result.optLong("elapsed",-1);
        if(ms>=0)stats.put("ms",stats.optLong("ms")+ms).put("timed",stats.optLong("timed")+1);
        store.put("stats1127",stats);
    }
}
