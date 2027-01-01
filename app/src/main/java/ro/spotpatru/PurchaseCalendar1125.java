// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** Read-only, detached monthly totals for the current holdings, including undated legacy rows. */
final class PurchaseCalendar1125 {
    private PurchaseCalendar1125(){}
    static String month(String raw){
        String date=raw.trim();
        try{
            // Older imports may retain only the month or a time suffix.
            if(date.length()==7)return YearMonth.parse(date).toString();
            if(date.length()==10||date.length()>10&&(date.charAt(10)=='T'||date.charAt(10)==' '))
                return YearMonth.from(LocalDate.parse(date.substring(0,10))).toString();
        }catch(DateTimeParseException ignored){}
        return "";
    }
    static String[] rows(JSONArray holdings,String unit,double rate,Locale locale,String unknown,String unavailable)throws InterruptedException{
        TreeMap<String,BigDecimal> totals=new TreeMap<>();
        for(int i=0;i<holdings.length();i++){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            JSONObject row=holdings.optJSONObject(i);
            if(row==null||row.optInt("m",-1)==4)continue;
            double cost=row.optDouble("cost");
            if(!Double.isFinite(cost)||cost<0)throw new IllegalArgumentException("Invalid acquisition cost");
            totals.merge(month(row.optString("date","")),MoneyMath.decimal(cost),BigDecimal::add);
        }
        BigDecimal undated=totals.remove("");
        ArrayList<String> result=new ArrayList<>(totals.size()+1);
        for(Map.Entry<String,BigDecimal> month:totals.entrySet()){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            result.add(month.getKey()+" · "+amount(month.getValue(),unit,rate,locale,unavailable));
        }
        if(undated!=null)result.add(unknown+" · "+amount(undated,unit,rate,locale,unavailable));
        return result.toArray(new String[0]);
    }
    private static String amount(BigDecimal cost,String unit,double rate,Locale locale,String unavailable){
        if(!Double.isFinite(rate)||rate<=0)return unavailable+" "+unit;
        return String.format(locale,"%,.2f %s",cost.multiply(BigDecimal.valueOf(rate),MoneyMath.MC),unit);
    }
}
