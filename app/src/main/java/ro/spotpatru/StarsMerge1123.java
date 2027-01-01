package ro.spotpatru;

import java.io.IOException;
import java.util.*;
import org.json.*;

/** Source-aware merge. Only source-proven sales can reduce an untouched open lot.
 * An absent purchase in an unrelated CSV is never deleted. Local changes win or conflict.
 * Older 11.22 fingerprints are checked against the exact former remaining quantity. */
final class StarsMerge1123 {
    static final class Plan {
        final JSONArray holdings,sales;
        int addedHoldings,addedSales,duplicates,updated,closed;
        Plan(JSONArray h,JSONArray s){holdings=h;sales=s;}
    }
    static JSONObject copy(JSONObject x)throws Exception{return new JSONObject(x.toString());}
    static IOException conflict(){return new IOException("Conflicting Stars-Stacks records; no data written");}
    static boolean near(double a,double b){return Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a-b)<=Math.max(1e-8,Math.max(Math.abs(a),Math.abs(b))*1e-10);}
    static boolean moneyNear(double a,double b){return near(a,b)||Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a-b)<=0.005;}
    static boolean matches(JSONObject old,JSONObject incoming,String legacy)throws Exception{
        String stable=old.optString("starsStable1123");
        return old.optString("costUnit61").equals(incoming.optString("costUnit61"))&&
            (!stable.isEmpty()?stable.equals(incoming.optString("starsStable1123")):
              old.optString("starsFingerprint1122").equals(incoming.optString("starsFingerprint1122"))||old.optString("starsFingerprint1122").equals(legacy));
    }
    static JSONArray shallow(JSONArray rows)throws Exception{JSONArray result=new JSONArray();for(int i=0;i<rows.length();i++)result.put(rows.getJSONObject(i));return result;}
    static Plan plan(JSONArray holdings,JSONArray sales,StarsCsv1122.Result incoming)throws Exception{
        JSONArray h=shallow(holdings),s=shallow(sales);Plan plan=new Plan(h,s);
        if(incoming.source==null||incoming.source.legacy||incoming.source.fullNative)return append(plan,incoming);
        Map<String,JSONObject> open=new HashMap<>(),sold=new HashMap<>();Set<String> localSales=new HashSet<>();Map<String,Integer> saleIndex=new HashMap<>();
        for(int i=0;i<h.length();i++){JSONObject x=h.getJSONObject(i);String k=x.optString("stars1122");if(!k.isEmpty()&&open.put(k,x)!=null)throw conflict();}
        for(int i=0;i<s.length();i++){JSONObject x=s.getJSONObject(i);String k=x.optString("stars1122");if(k.startsWith("purchase:"))localSales.add(k);else if(!k.isEmpty()){if(sold.put(k,x)!=null)throw conflict();saleIndex.put(k,i);}}
        Map<Long,List<JSONObject>> byPurchase=new HashMap<>();
        for(int i=0;i<incoming.sales.length();i++){JSONObject x=incoming.sales.getJSONObject(i);byPurchase.computeIfAbsent(x.getLong("starsPurchaseId1123"),k->new ArrayList<>()).add(x);}
        Map<String,JSONObject> replacements=new HashMap<>();Set<String> removals=new HashSet<>();
        for(Map.Entry<String,JSONObject> entry:incoming.purchaseRows.entrySet()){
            String key=entry.getKey();long id=Long.parseLong(key.substring(9));JSONObject next=entry.getValue(),prior=open.get(key);
            Map<String,String> source=incoming.source.purchases.get(id);
            List<JSONObject> allocations=byPurchase.getOrDefault(id,Collections.emptyList());long remaining=next.getLong("starsRemaining1123"),newQty=0;double newBasis=0;int oldAlloc=0;
            for(JSONObject allocation:allocations){if(sold.containsKey(allocation.getString("stars1122")))oldAlloc++;else{newQty=Math.addExact(newQty,allocation.getLong("starsQuantity1123"));newBasis=MoneyMath.finite(MoneyMath.decimal(newBasis).add(MoneyMath.decimal(allocation.getDouble("costOriginal61"))));}}
            if(localSales.contains(key)){
                // Local sale and source sale cannot both consume the same original lot.
                if(newQty>0||prior==null||!prior.optString("starsFingerprint1122").equals(next.optString("starsFingerprint1122")))throw conflict();
            }
            long previous=Math.addExact(remaining,newQty);
            if(previous>StarsCsv1122.quantity(source,"quantity"))throw conflict();
            // The previous fingerprint includes quantity_remaining; new stable fingerprint excludes only that field.
            String legacy=StarsCsv1122.fingerprint(StarsCsv1122.withRemaining(source,previous));
            double historicRate=next.getDouble("costFx61");String historicDate=next.optString("costFxDate119");boolean manual=next.optBoolean("costFxManual1122");
            if(prior!=null){
                if(!matches(prior,next,legacy))throw conflict();
                if(newQty>0){
                    if(localSales.contains(key)||prior.optLong("starsRemaining1123",previous)!=previous)throw conflict();
                    double expected=MoneyMath.finite(MoneyMath.decimal(next.getDouble("costOriginal61")).add(MoneyMath.decimal(newBasis)));
                    historicRate=prior.getDouble("costFx61");historicDate=prior.optString("costFxDate119");manual=prior.optBoolean("costFxManual1122");
                    if(!near(prior.getDouble("g"),MoneyMath.multiply(StarsCsv1122.grams(source),previous))||
                        !near(prior.getDouble("p"),next.getDouble("p"))||prior.getInt("m")!=next.getInt("m")||
                        !prior.optString("date").equals(next.optString("date"))||!moneyNear(prior.getDouble("costOriginal61"),expected)||
                        !moneyNear(prior.getDouble("cost"),MoneyMath.divide(expected,historicRate)))throw conflict();
                    if(remaining==0){removals.add(key);plan.closed++;}
                    else{
                        JSONObject updated=copy(prior);
                        updated.put("g",next.getDouble("g")).put("costOriginal61",next.getDouble("costOriginal61")).put("cost",MoneyMath.divide(next.getDouble("costOriginal61"),historicRate))
                            .put("starsRemaining1123",remaining).put("starsStable1123",next.getString("starsStable1123")).put("starsFingerprint1122",next.getString("starsFingerprint1122"));
                        replacements.put(key,updated);plan.updated++;
                    }
                }else{
                    // A change with no new sale is not an allowed quantity or source revision.
                    if(!prior.optString("starsFingerprint1122").equals(next.optString("starsFingerprint1122")))throw conflict();
                    plan.duplicates++;
                }
            }else if(oldAlloc>0){
                // If a former active holding was removed locally, do not resurrect it or add a new sale.
                if(remaining>0||newQty>0)throw conflict();
            }else if(remaining>0){
                h.put(copy(next));plan.addedHoldings++;
            }
            for(JSONObject a:allocations){
                String akey=a.getString("stars1122");JSONObject old=sold.get(akey);
                if(old!=null){
                    Map<String,String> row=incoming.source.allocations.get(Long.parseLong(akey.substring(11)));
                    Map<String,String> sale=incoming.source.sales.get(StarsCsv1122.id(row,"allocation_sale_id"));
                    String oldFingerprint=StarsCsv1122.fingerprint(StarsCsv1122.withRemaining(source,previous),sale,row);
                    if(!matches(old,a,oldFingerprint))throw conflict();
                    // Promote the legacy fingerprint without modifying the financial record; permits subsequent exports.
                    if(!old.has("starsStable1123")){JSONObject promoted=copy(old).put("starsStable1123",a.getString("starsStable1123")).put("starsPurchaseId1123",id).put("starsQuantity1123",a.getLong("starsQuantity1123"));s.put(saleIndex.get(akey),promoted);}
                    plan.duplicates++;continue;
                }
                JSONObject add=copy(a);
                if(prior!=null){
                    add.put("cost",MoneyMath.divide(add.getDouble("costOriginal61"),historicRate)).put("costFx61",historicRate).put("costFxDate119",historicDate).put("costFxManual1122",manual);
                    for(String field:new String[]{"photo45","invoice45"})if(prior.has(field))add.put(field,prior.get(field));
                }
                s.put(add);plan.addedSales++;
            }
        }
        // Older imported sales whose purchase metadata is now known may not vanish from a changed source export.
        for(JSONObject old:sold.values()){
            long id=old.optLong("starsPurchaseId1123",-1);
            if(id>0&&incoming.purchaseRows.containsKey("purchase:"+id)&&incoming.source.allocations.get(Long.parseLong(old.getString("stars1122").substring(11)))==null)throw conflict();
        }
        JSONArray result=new JSONArray();for(int i=0;i<h.length();i++){JSONObject x=h.getJSONObject(i);String k=x.optString("stars1122");if(!removals.contains(k))result.put(replacements.getOrDefault(k,x));}
        Plan finalPlan=new Plan(result,s);finalPlan.addedHoldings=plan.addedHoldings;finalPlan.addedSales=plan.addedSales;finalPlan.duplicates=plan.duplicates;finalPlan.updated=plan.updated;finalPlan.closed=plan.closed;return finalPlan;
    }
    private static Plan append(Plan plan,StarsCsv1122.Result incoming)throws Exception{
        Map<String,JSONObject> seen=new HashMap<>(),ids=new HashMap<>();Set<String> preexistingSources=new HashSet<>();
        for(JSONArray group:new JSONArray[]{plan.holdings,plan.sales})for(int i=0;i<group.length();i++){JSONObject x=group.getJSONObject(i);String k=x.optString("stars1122"),id=x.optString("id119");if(!k.isEmpty()){seen.put(k,x);preexistingSources.add(k);}if(!id.isEmpty())ids.put(id,x);}
        for(int g=0;g<2;g++){
            JSONArray source=g==0?incoming.holdings:incoming.sales,target=g==0?plan.holdings:plan.sales;
            for(int i=0;i<source.length();i++){
                JSONObject x=source.getJSONObject(i);String key=x.optString("stars1122"),id=x.optString("id119");JSONObject prior=key.isEmpty()?null:seen.get(key);
                if(incoming.source!=null&&incoming.source.fullNative){
                    JSONObject byId=ids.get(id);if(byId!=null){if(!CsvFull1123.same(byId,x))throw conflict();plan.duplicates++;continue;}
                    if(prior!=null&&!(g==1&&key.startsWith("purchase:")&&!preexistingSources.contains(key)))throw conflict();
                }else if(prior!=null){if(!prior.optString("starsFingerprint1122").equals(x.optString("starsFingerprint1122"))||!prior.optString("costUnit61").equals(x.optString("costUnit61")))throw conflict();plan.duplicates++;continue;}
                target.put(copy(x));if(!key.isEmpty())seen.put(key,x);if(!id.isEmpty())ids.put(id,x);if(g==0)plan.addedHoldings++;else plan.addedSales++;
            }
        }return plan;
    }
}
