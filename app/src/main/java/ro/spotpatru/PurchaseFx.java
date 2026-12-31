package ro.spotpatru;
import org.json.*;
import java.time.LocalDate;
final class PurchaseFx {
    static JSONObject fetch(String date,String unit)throws Exception{
        if("RON".equals(unit))return new JSONObject().put("rate",1).put("date",date);
        if(!"USD".equals(unit)&&!"EUR".equals(unit))throw new IllegalArgumentException("Invalid unit");
        LocalDate day=LocalDate.parse(date);if(day.isAfter(LocalDate.now()))throw new IllegalArgumentException("Future date");
        JSONObject root=Quotes.get("https://api.frankfurter.dev/v1/"+day+"?base=RON&symbols="+unit);
        double rate=root.getJSONObject("rates").getDouble(unit);String sourceDate=root.getString("date");
        LocalDate published=LocalDate.parse(sourceDate);if(!QuoteEngine.positive(rate)||published.isAfter(day)||published.isBefore(day.minusDays(7)))throw new java.io.IOException("No matching exchange rate");
        return new JSONObject().put("rate",rate).put("date",sourceDate);
    }
}
