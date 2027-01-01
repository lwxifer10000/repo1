package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;

/** One pass over all holdings, with four cached marks from one coherent quote snapshot. */
final class PortfolioMetrics {
    final double[] prices,parts,grossGrams;
    final boolean[] held,partKnown,partFresh;
    final double value,cost;
    final boolean known,fresh;
    private PortfolioMetrics(double[] prices,double[] parts,double[] grossGrams,boolean[] held,boolean[] partKnown,boolean[] partFresh,double value,double cost,boolean known,boolean fresh){
        this.prices=prices;this.parts=parts;this.grossGrams=grossGrams;this.held=held;this.partKnown=partKnown;this.partFresh=partFresh;this.value=value;this.cost=cost;this.known=known;this.fresh=fresh;
    }
    static PortfolioMetrics compute(JSONArray rows,SharedPreferences p){
        QuoteEngine.Snapshot snap=QuoteEngine.snapshot(p);long at=QuoteEngine.now();double[] marks=new double[4];boolean[] current=new boolean[4];
        for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(p,snap,QuoteEngine.METALS[i],"RON",false,at);current[i]=QuoteEngine.positive(QuoteEngine.price(p,snap,QuoteEngine.METALS[i],"RON",true,at));}
        return compute(rows,marks,current);
    }
    static PortfolioMetrics compute(JSONArray rows,double[] marks,boolean[] current){
        java.math.BigDecimal value=java.math.BigDecimal.ZERO,cost=java.math.BigDecimal.ZERO;boolean known=true,fresh=true;
        java.math.BigDecimal[] totals=new java.math.BigDecimal[4],grams=new java.math.BigDecimal[4];
        java.util.Arrays.fill(totals,java.math.BigDecimal.ZERO);java.util.Arrays.fill(grams,java.math.BigDecimal.ZERO);
        double[] parts=new double[4],grossGrams=new double[4];
        boolean[] held=new boolean[4],partKnown=new boolean[4],partFresh=new boolean[4],weightKnown=new boolean[4];
        java.util.Arrays.fill(partKnown,true);java.util.Arrays.fill(partFresh,true);java.util.Arrays.fill(weightKnown,true);
        for(int i=0;i<rows.length();i++){
            JSONObject x=rows.optJSONObject(i);if(x==null){known=false;fresh=false;continue;}int m=x.optInt("m",-1);
            double c=x.optDouble("cost");if(Double.isFinite(c))cost=cost.add(MoneyMath.decimal(c));else{known=false;fresh=false;}
            if(m<0||m>=marks.length||m>=held.length){known=false;fresh=false;continue;}
            held[m]=true;
            double g=x.optDouble("g"),p=x.optDouble("p");
            if(QuoteEngine.positive(g))grams[m]=grams[m].add(MoneyMath.decimal(g));else weightKnown[m]=false;
            if(!QuoteEngine.positive(g)||!QuoteEngine.positive(p)||p>1000||!QuoteEngine.positive(marks[m])){
                known=false;fresh=false;partKnown[m]=false;partFresh[m]=false;continue;
            }
            try{
                java.math.BigDecimal price=MoneyMath.mark(marks[m],g,p);
                if(!Double.isFinite(price.doubleValue()))throw new ArithmeticException();
                value=value.add(price);totals[m]=totals[m].add(price);
                if(!current[m]){fresh=false;partFresh[m]=false;}
            }catch(RuntimeException e){known=false;fresh=false;partKnown[m]=false;partFresh[m]=false;}
        }
        for(int i=0;i<parts.length;i++){
            parts[i]=totals[i].doubleValue();grossGrams[i]=grams[i].doubleValue();
            if(!weightKnown[i]||!Double.isFinite(grossGrams[i]))grossGrams[i]=Double.NaN;
            if(!Double.isFinite(parts[i])){partKnown[i]=false;partFresh[i]=false;known=false;fresh=false;}
            if(!held[i]){partKnown[i]=false;partFresh[i]=false;}
        }
        if(!Double.isFinite(value.doubleValue())||!Double.isFinite(cost.doubleValue())){known=false;fresh=false;}
        return new PortfolioMetrics(marks.clone(),parts,grossGrams,held,partKnown,partFresh,value.doubleValue(),cost.doubleValue(),known,fresh);
    }
    double sharePercent(int metal){
        return known&&value>0&&partKnown[metal]?100*(parts[metal]/value):Double.NaN;
    }
}
