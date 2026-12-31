package ro.spotpatru;

import org.json.*;
import java.io.IOException;
import java.util.concurrent.*;

/** Durable queued mutations are independent of Activity recreation. All lookups use stable IDs. */
final class LedgerActions {
    static final ExecutorService WRITES=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"metal-ledger-writes");t.setDaemon(true);return t;});
    interface Change { void run() throws Exception; }
    static int find(JSONArray rows,String id)throws Exception{
        for(int i=0;i<rows.length();i++)if(id.equals(rows.getJSONObject(i).optString("id119")))return i;
        throw new IOException("Record removed");
    }
    static JSONArray[] reportSnapshot(Ledger ledger){synchronized(ledger){return new JSONArray[]{ledger.visible("hold33"),ledger.visible("sales38")};}}
    static void appendHoldings(Ledger ledger,JSONArray incoming)throws Exception{synchronized(ledger){JSONArray rows=ledger.visible("hold33");for(int i=0;i<incoming.length();i++)rows.put(incoming.getJSONObject(i));ledger.write("hold33",rows);}}
    static void edit(Ledger ledger,String name,String id,JSONObject next)throws Exception{
        synchronized(ledger){
            JSONArray rows=ledger.visible(name);
            if(id.isEmpty())rows.put(next);
            else{int index=find(rows,id);JSONObject old=rows.getJSONObject(index);
                for(String k:new String[]{"id119","photo45","invoice45"})if(old.has(k))next.put(k,old.get(k));
                rows.put(index,next);}
            ledger.write(name,rows);
        }
    }
    static void delete(Ledger ledger,String name,String id)throws Exception{
        synchronized(ledger){JSONArray rows=ledger.visible(name);rows.remove(find(rows,id));ledger.write(name,rows);}
    }
    static void toggle(Ledger ledger,String id,boolean enabled)throws Exception{
        synchronized(ledger){JSONArray rows=ledger.visible("alerts33");JSONObject row=rows.getJSONObject(find(rows,id));row.put("on",enabled).put("fired",false);row.remove("pending1112");ledger.write("alerts33",rows);}
    }
    static void sell(Ledger ledger,String id,double grams,double money,String unit,double fx,long at)throws Exception{
        synchronized(ledger){JSONArray holdings=ledger.visible("hold33"),sales=ledger.visible("sales38");int index=find(holdings,id);
            JSONObject old=holdings.getJSONObject(index);double all=old.getDouble("g");
            if(!QuoteEngine.positive(grams)||grams>all||!QuoteEngine.positive(fx)||!Double.isFinite(money)||money<0)throw new IOException("Invalid sale");
            double originalCost=old.getDouble("cost"),soldCost=MoneyMath.portion(originalCost,grams,all);
            JSONObject sold=new JSONObject(old.toString());
            sold.put("id119",java.util.UUID.randomUUID().toString()).put("g",grams).put("cost",soldCost).put("sale",MoneyMath.divide(money,fx)).put("saleOriginal119",money).put("saleUnit119",unit).put("saleFx119",fx).put("sold",at);
            if(old.has("costOriginal61"))sold.put("costOriginal61",MoneyMath.portion(old.getDouble("costOriginal61"),grams,all));
            if(grams==all)holdings.remove(index);
            else{old.put("g",MoneyMath.subtract(all,grams)).put("cost",MoneyMath.subtract(originalCost,soldCost));
                if(old.has("costOriginal61"))old.put("costOriginal61",MoneyMath.subtract(old.getDouble("costOriginal61"),sold.getDouble("costOriginal61")));}
            sales.put(sold);ledger.pair("hold33",holdings,"sales38",sales);
        }
    }
}
