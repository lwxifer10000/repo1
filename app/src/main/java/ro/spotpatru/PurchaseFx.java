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
    /** Fetch at most one range per calendar year represented in the import, including weekend grace. */
    static StarsCsv1122.Fx batch(java.util.Set<LocalDate> dates,String unit)throws Exception{
        if("RON".equals(unit))return (day,u)->new JSONObject().put("rate",1).put("date",day.toString());
        if(!"USD".equals(unit)&&!"EUR".equals(unit))throw new IllegalArgumentException("Invalid unit");
        java.util.Map<Integer,java.util.List<LocalDate>> years=new java.util.TreeMap<>();
        for(LocalDate day:dates)years.computeIfAbsent(day.getYear(),y->new java.util.ArrayList<>()).add(day);
        java.util.Map<LocalDate,JSONObject> result=new java.util.HashMap<>();
        for(java.util.List<LocalDate> days:years.values()){
            LocalDate from=java.util.Collections.min(days).minusDays(7),to=java.util.Collections.max(days);
            JSONObject root=Quotes.get("https://api.frankfurter.dev/v1/"+from+".."+to+"?base=RON&symbols="+unit).getJSONObject("rates");
            java.util.NavigableMap<LocalDate,Double> published=new java.util.TreeMap<>();
            java.util.Iterator<String> it=root.keys();while(it.hasNext()){String k=it.next();LocalDate day=LocalDate.parse(k);double r=root.getJSONObject(k).optDouble(unit);if(QuoteEngine.positive(r)&&!day.isBefore(from)&&!day.isAfter(to))published.put(day,r);}
            for(LocalDate day:days){java.util.Map.Entry<LocalDate,Double> rate=published.floorEntry(day);if(rate==null||rate.getKey().isBefore(day.minusDays(7)))throw new java.io.IOException("No matching historical rate");result.put(day,new JSONObject().put("rate",rate.getValue()).put("date",rate.getKey().toString()));}
        }
        return (day,u)->{JSONObject rate=result.get(day);if(!unit.equals(u)||rate==null)throw new java.io.IOException("FX unavailable");return rate;};
    }
}
