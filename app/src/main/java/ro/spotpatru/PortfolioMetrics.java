package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;

/** One pass over all holdings, with four cached marks from one coherent quote snapshot. */
final class PortfolioMetrics {
    final double[] prices,parts; final double value,cost; final boolean known,fresh;
    private PortfolioMetrics(double[] prices,double[] parts,double value,double cost,boolean known,boolean fresh){this.prices=prices;this.parts=parts;this.value=value;this.cost=cost;this.known=known;this.fresh=fresh;}
    static PortfolioMetrics compute(JSONArray rows,SharedPreferences p){
        QuoteEngine.Snapshot snap=QuoteEngine.snapshot(p);long at=QuoteEngine.now();double[] marks=new double[4];boolean[] current=new boolean[4];
        for(int i=0;i<marks.length;i++){marks[i]=QuoteEngine.price(p,snap,QuoteEngine.METALS[i],"RON",false,at);current[i]=QuoteEngine.positive(QuoteEngine.price(p,snap,QuoteEngine.METALS[i],"RON",true,at));}
        return compute(rows,marks,current);
    }
    static PortfolioMetrics compute(JSONArray rows,double[] marks,boolean[] current){double value=0,cost=0;boolean known=true,fresh=true;double[] parts=new double[4];
        for(int i=0;i<rows.length();i++){JSONObject x=rows.optJSONObject(i);if(x==null){known=false;fresh=false;continue;}int m=x.optInt("m",-1);cost+=x.optDouble("cost");
            if(m<0||m>=marks.length||!QuoteEngine.positive(marks[m])){known=false;fresh=false;continue;}
            double price=marks[m]*x.optDouble("g")*x.optDouble("p")/1000;if(!Double.isFinite(price)){known=false;fresh=false;continue;}value+=price;parts[m]+=price;if(!current[m])fresh=false;
        }return new PortfolioMetrics(marks.clone(),parts,value,cost,known,fresh);
    }
}
