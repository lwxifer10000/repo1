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
    static final class Batch implements StarsCsv1122.Fx{
        final String unit;final java.util.Set<LocalDate> dates;final java.util.Map<LocalDate,JSONObject> result=new java.util.HashMap<>();
        Batch(java.util.Set<LocalDate> dates,String unit){this.dates=new java.util.TreeSet<>(dates);this.unit=unit;}
        java.util.List<LocalDate> missing(){java.util.List<LocalDate> out=new java.util.ArrayList<>();for(LocalDate day:dates)if(!result.containsKey(day))out.add(day);return out;}
        void manual(LocalDate day,double ronPerUnit)throws Exception{
            if(!dates.contains(day)||result.containsKey(day)||!QuoteEngine.positive(ronPerUnit)||!QuoteEngine.positive(1/ronPerUnit))throw new java.io.IOException("Invalid manual FX");
            result.put(day,new JSONObject().put("rate",1/ronPerUnit).put("date",day.toString()).put("manual",true));
        }
        @Override public JSONObject resolve(LocalDate day,String u)throws Exception{
            JSONObject rate=result.get(day);if(!unit.equals(u)||rate==null)throw new java.io.IOException("FX unavailable");return rate;
        }
    }
    /** Bounded batch with a distinct unresolved-date list, never substitute today's rate. */
    static Batch batchPartial(java.util.Set<LocalDate> dates,String unit)throws Exception{
        Batch batch=new Batch(dates,unit);
        if("RON".equals(unit)){for(LocalDate day:dates)batch.result.put(day,new JSONObject().put("rate",1).put("date",day.toString()));return batch;}
        if(!"USD".equals(unit)&&!"EUR".equals(unit))throw new IllegalArgumentException("Invalid unit");
        java.util.Map<Integer,java.util.List<LocalDate>> years=new java.util.TreeMap<>();
        for(LocalDate day:dates)years.computeIfAbsent(day.getYear(),y->new java.util.ArrayList<>()).add(day);
        Quotes.Budget budget=new Quotes.Budget(90000);
        for(java.util.List<LocalDate> days:years.values()){
            if(!budget.available())break;
            try{
                LocalDate from=java.util.Collections.min(days).minusDays(7),to=java.util.Collections.max(days);
                JSONObject root=Quotes.request("https://api.frankfurter.dev/v1/"+from+".."+to+"?base=RON&symbols="+unit,null,"",budget).getJSONObject("rates");
                java.util.NavigableMap<LocalDate,Double> published=new java.util.TreeMap<>();
                java.util.Iterator<String> it=root.keys();while(it.hasNext()){String k=it.next();LocalDate day=LocalDate.parse(k);double r=root.getJSONObject(k).optDouble(unit);if(QuoteEngine.positive(r)&&!day.isBefore(from)&&!day.isAfter(to))published.put(day,r);}
                for(LocalDate day:days){java.util.Map.Entry<LocalDate,Double> rate=published.floorEntry(day);if(rate!=null&&!rate.getKey().isBefore(day.minusDays(7)))batch.result.put(day,new JSONObject().put("rate",rate.getValue()).put("date",rate.getKey().toString()));}
            }catch(Exception e){if(Thread.currentThread().isInterrupted())throw e;}
        }return batch;
    }
    static StarsCsv1122.Fx batch(java.util.Set<LocalDate> dates,String unit)throws Exception{
        Batch batch=batchPartial(dates,unit);if(!batch.missing().isEmpty())throw new java.io.IOException("No matching historical rate");return batch;
    }
}
