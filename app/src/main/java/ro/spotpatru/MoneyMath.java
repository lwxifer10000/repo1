package ro.spotpatru;

import java.math.BigDecimal;
import java.math.MathContext;

/** Decimal intermediate arithmetic; persisted values stay compatible with existing numeric fields. */
final class MoneyMath {
    static final MathContext MC=MathContext.DECIMAL128;
    static BigDecimal decimal(double value){return BigDecimal.valueOf(value);}
    static double finite(BigDecimal value){double d=value.doubleValue();if(!Double.isFinite(d))throw new ArithmeticException("Amount outside range");return d;}
    static double divide(double amount,double rate){return finite(decimal(amount).divide(decimal(rate),MC));}
    static double multiply(double amount,double rate){return finite(decimal(amount).multiply(decimal(rate),MC));}
    static double subtract(double amount,double part){return finite(decimal(amount).subtract(decimal(part),MC));}
    static double portion(double amount,double sold,double total){return finite(decimal(amount).multiply(decimal(sold),MC).divide(decimal(total),MC));}
    static BigDecimal mark(double price,double grams,double purity){return decimal(price).multiply(decimal(grams),MC).multiply(decimal(purity),MC).movePointLeft(3);}
    static double realized(org.json.JSONArray sales){BigDecimal total=BigDecimal.ZERO;for(int i=0;i<sales.length();i++){org.json.JSONObject x=sales.optJSONObject(i);total=total.add(decimal(x.optDouble("sale")).subtract(decimal(x.optDouble("cost")),MC),MC);}return finite(total);}
}
