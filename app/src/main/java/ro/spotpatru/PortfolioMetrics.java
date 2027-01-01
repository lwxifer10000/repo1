package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;
import java.math.BigDecimal;
import java.util.*;

/** One pass over all holdings, with four cached marks from one coherent quote snapshot. */
final class PortfolioMetrics {
    final Insights1127.Basis[] basis;
    final double[] prices,parts,grossGrams;
    final boolean[] held,partKnown,partFresh;
    final List<List<PurityTotal>> purityTotals;
    final double value,cost;
    final boolean known,fresh;
    private PortfolioMetrics(Insights1127.Basis[] basis,double[] prices,double[] parts,double[] grossGrams,boolean[] held,boolean[] partKnown,boolean[] partFresh,double value,double cost,boolean known,boolean fresh,List<List<PurityTotal>> purityTotals){
        this.basis=basis;this.prices=prices;this.parts=parts;this.grossGrams=grossGrams;this.held=held;this.partKnown=partKnown;this.partFresh=partFresh;this.value=value;this.cost=cost;this.known=known;this.fresh=fresh;this.purityTotals=purityTotals;
    }
    /** A distinct recorded fineness, not rounded into a conventional karat category. */
    static final class PurityTotal {
        final double purity,grams,value;
        final boolean known,fresh;
        final int count;
        PurityTotal(double purity,PurityAccumulator a){
            this.purity=purity>0?purity:Double.NaN;this.count=a.count;
            double g=a.grams.doubleValue(),v=a.value.doubleValue();
            this.grams=a.weightKnown&&Double.isFinite(g)?g:Double.NaN;
            this.known=a.known&&Double.isFinite(v);this.fresh=this.known&&a.fresh;
            this.value=this.known?v:Double.NaN;
        }
    }
    private static final class PurityAccumulator {
        BigDecimal grams=BigDecimal.ZERO,value=BigDecimal.ZERO;
        boolean weightKnown=true,known=true,fresh=true;
        int count;
    }
    static BigDecimal goldCarats(double purity){return MoneyMath.decimal(purity).multiply(BigDecimal.valueOf(24)).movePointLeft(3).stripTrailingZeros();}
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
        Insights1127.Basis[] basis=new Insights1127.Basis[4];
        Arrays.setAll(basis,i->new Insights1127.Basis());
        boolean[] held=new boolean[4],partKnown=new boolean[4],partFresh=new boolean[4],weightKnown=new boolean[4];
        java.util.Arrays.fill(partKnown,true);java.util.Arrays.fill(partFresh,true);java.util.Arrays.fill(weightKnown,true);
        List<NavigableMap<Double,PurityAccumulator>> groups=new ArrayList<>(4);
        for(int m=0;m<4;m++)groups.add(new TreeMap<>(Comparator.reverseOrder()));
        for(int i=0;i<rows.length();i++){
            JSONObject x=rows.optJSONObject(i);if(x==null){known=false;fresh=false;continue;}int m=x.optInt("m",-1);
            double c=x.optDouble("cost");if(Double.isFinite(c))cost=cost.add(MoneyMath.decimal(c));else{known=false;fresh=false;}
            if(m<0||m>=marks.length||m>=held.length){known=false;fresh=false;continue;}
            held[m]=true;basis[m].add(x);
            double g=x.optDouble("g"),p=x.optDouble("p");
            boolean validPurity=QuoteEngine.positive(p)&&p<=1000;
            PurityAccumulator group=groups.get(m).computeIfAbsent(validPurity?p:-1d,key->new PurityAccumulator());group.count++;
            if(QuoteEngine.positive(g)){BigDecimal weight=MoneyMath.decimal(g);grams[m]=grams[m].add(weight);group.grams=group.grams.add(weight);}else{weightKnown[m]=false;group.weightKnown=false;}
            if(!QuoteEngine.positive(g)||!validPurity||!QuoteEngine.positive(marks[m])){
                known=false;fresh=false;partKnown[m]=false;partFresh[m]=false;group.known=false;group.fresh=false;continue;
            }
            try{
                java.math.BigDecimal price=MoneyMath.mark(marks[m],g,p);
                if(!Double.isFinite(price.doubleValue()))throw new ArithmeticException();
                value=value.add(price);totals[m]=totals[m].add(price);group.value=group.value.add(price);
                if(!current[m]){fresh=false;partFresh[m]=false;group.fresh=false;}
            }catch(RuntimeException e){known=false;fresh=false;partKnown[m]=false;partFresh[m]=false;group.known=false;group.fresh=false;}
        }
        for(int i=0;i<parts.length;i++){
            parts[i]=totals[i].doubleValue();grossGrams[i]=grams[i].doubleValue();
            if(!weightKnown[i]||!Double.isFinite(grossGrams[i]))grossGrams[i]=Double.NaN;
            if(!Double.isFinite(parts[i])){partKnown[i]=false;partFresh[i]=false;known=false;fresh=false;}
            if(!held[i]){partKnown[i]=false;partFresh[i]=false;}
        }
        if(!Double.isFinite(value.doubleValue())||!Double.isFinite(cost.doubleValue())){known=false;fresh=false;}
        List<List<PurityTotal>> breakdown=new ArrayList<>(4);
        for(NavigableMap<Double,PurityAccumulator> metal:groups){List<PurityTotal> entries=new ArrayList<>(metal.size());for(Map.Entry<Double,PurityAccumulator> entry:metal.entrySet())entries.add(new PurityTotal(entry.getKey(),entry.getValue()));breakdown.add(Collections.unmodifiableList(entries));}
        return new PortfolioMetrics(basis,marks.clone(),parts,grossGrams,held,partKnown,partFresh,value.doubleValue(),cost.doubleValue(),known,fresh,Collections.unmodifiableList(breakdown));
    }
    double sharePercent(int metal){
        return known&&value>0&&partKnown[metal]?100*(parts[metal]/value):Double.NaN;
    }
}
