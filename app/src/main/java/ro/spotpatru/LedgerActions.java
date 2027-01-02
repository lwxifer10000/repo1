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
    static final class ImportPlan{
        final int addedHoldings,addedSales,duplicates,updated,closed;
        ImportPlan(int a,int b,int c,int u,int d){addedHoldings=a;addedSales=b;duplicates=c;updated=u;closed=d;}
    }
    static ImportPlan importPlan(Ledger ledger,StarsCsv1122.Result incoming,boolean commit)throws Exception{return importPlan(ledger,incoming,commit,null);}
    static ImportPlan importPlan(Ledger ledger,StarsCsv1122.Result incoming,boolean commit,ImportPlan expected)throws Exception{
        synchronized(ledger){
            Ledger.CollectionSnapshot h=ledger.collectionSnapshot("hold33"),s=ledger.collectionSnapshot("sales38");
            StarsMerge1123.Plan plan=StarsMerge1123.plan(h.visible,s.visible,incoming);
            Ledger.checkGrowth("hold33",h.all.length(),h.all.length()+plan.addedHoldings-plan.closed);
            Ledger.checkGrowth("sales38",s.all.length(),s.all.length()+plan.addedSales);
            if(expected!=null&&(plan.addedHoldings!=expected.addedHoldings||plan.addedSales!=expected.addedSales||plan.duplicates!=expected.duplicates||plan.updated!=expected.updated||plan.closed!=expected.closed))throw new IOException("Import preview changed");
            if(commit&&(plan.addedHoldings+plan.addedSales+plan.updated+plan.closed>0)){
                ledger.pairPrepared(h,plan.holdings,s,plan.sales,true);PortfolioHistory.recordMutation(ledger);
            }
            return new ImportPlan(plan.addedHoldings,plan.addedSales,plan.duplicates,plan.updated,plan.closed);
        }
    }
    static void appendHoldings(Ledger ledger,JSONArray incoming)throws Exception{synchronized(ledger){Ledger.CollectionSnapshot snapshot=ledger.collectionSnapshot("hold33");JSONArray rows=snapshot.visible;for(int i=0;i<incoming.length();i++)rows.put(incoming.getJSONObject(i));ledger.writePrepared(snapshot,rows,true);PortfolioHistory.recordMutation(ledger);}}
    static void remember1130(JSONObject old,JSONObject next)throws JSONException{
        JSONArray history=old.optJSONArray("changes1130");if(history==null)history=new JSONArray();
        JSONObject previous=new JSONObject();
        for(String key:new String[]{"m","name","maker","date","shop","serial","cost","g","p","product1129","costOriginal61","costUnit61"})
            if(old.has(key))previous.put(key,old.get(key));
        previous.put("changed",QuoteEngine.now());history.put(previous);
        next.put("changes1130",history);
    }
    static void edit(Ledger ledger,String name,String id,JSONObject next)throws Exception{
        synchronized(ledger){
            Ledger.CollectionSnapshot snapshot=ledger.collectionSnapshot(name);JSONArray rows=snapshot.visible;
            if(id.isEmpty())rows.put(next);
            else{int index=find(rows,id);JSONObject old=rows.getJSONObject(index);if("hold33".equals(name))remember1130(old,next);
                for(String k:new String[]{"id119","photo45","invoice45"})if(old.has(k))next.put(k,old.get(k));
                java.util.Iterator<String> keys=old.keys();while(keys.hasNext()){String k=keys.next();if(k.startsWith("stars")&&(k.endsWith("1122")||k.endsWith("1123")))next.put(k,old.get(k));}
                rows.put(index,next);}
            ledger.writePrepared(snapshot,rows,"hold33".equals(name));if("hold33".equals(name))PortfolioHistory.recordMutation(ledger);
        }
    }
    static void delete(Ledger ledger,String name,String id)throws Exception{
        synchronized(ledger){Ledger.CollectionSnapshot snapshot=ledger.collectionSnapshot(name);JSONArray rows=snapshot.visible;rows.remove(find(rows,id));ledger.writePrepared(snapshot,rows,"hold33".equals(name));if("hold33".equals(name))PortfolioHistory.recordMutation(ledger);}
    }
    static void toggle(Ledger ledger,String id,boolean enabled)throws Exception{
        synchronized(ledger){JSONArray rows=ledger.visible("alerts33");JSONObject row=rows.getJSONObject(find(rows,id));row.put("on",enabled).put("fired",false);row.remove("pending1112");ledger.write("alerts33",rows);}
    }
    static void sell(Ledger ledger,String id,double grams,double money,String unit,double fx,long at)throws Exception{
        synchronized(ledger){Ledger.CollectionSnapshot h=ledger.collectionSnapshot("hold33"),s=ledger.collectionSnapshot("sales38");JSONArray holdings=h.visible,sales=s.visible;int index=find(holdings,id);
            JSONObject old=holdings.getJSONObject(index);double all=old.getDouble("g");
            if(!QuoteEngine.positive(grams)||grams>all||!QuoteEngine.positive(fx)||!Double.isFinite(money)||money<0)throw new IOException("Invalid sale");
            double originalCost=old.getDouble("cost"),soldCost=MoneyMath.portion(originalCost,grams,all);
            JSONObject sold=new JSONObject(old.toString());if(!old.optString("stars1122").isEmpty())sold.put("starsLocalSale1123",true);
            sold.put("id119",java.util.UUID.randomUUID().toString()).put("g",grams).put("cost",soldCost).put("sale",MoneyMath.divide(money,fx)).put("saleOriginal119",money).put("saleUnit119",unit).put("saleFx119",fx).put("sold",at);
            if(old.has("costOriginal61"))sold.put("costOriginal61",MoneyMath.portion(old.getDouble("costOriginal61"),grams,all));
            if(grams==all)holdings.remove(index);
            else{remember1130(old,old);old.put("g",MoneyMath.subtract(all,grams)).put("cost",MoneyMath.subtract(originalCost,soldCost));
                if(old.has("costOriginal61"))old.put("costOriginal61",MoneyMath.subtract(old.getDouble("costOriginal61"),sold.getDouble("costOriginal61")));}
            sales.put(sold);ledger.pairPrepared(h,holdings,s,sales,true);PortfolioHistory.recordMutation(ledger);
        }
    }
}
