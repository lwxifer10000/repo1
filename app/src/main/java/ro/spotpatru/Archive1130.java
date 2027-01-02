// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import android.content.SharedPreferences;
import org.json.*;
import java.io.IOException;

final class Archive1130 {
    static final String OFFERS="offers1130", DATA="extras1130";
    static final int ALL=7;
    static JSONObject select(JSONObject root,int mask)throws Exception{
        if((mask&ALL)==0)throw new IOException("No collection selected");
        if((mask&1)==0)for(String key:new String[]{"hold33","sales38","history37",Ledger.EVENTS1123,"attachments","documents1122"})root.remove(key);
        if((mask&2)==0){root.remove("alerts33");root.remove("alerts38");}
        if((mask&4)==0)root.remove("settings");
        return root;
    }
    static JSONArray offers(SharedPreferences p)throws Exception{
        String raw=p.getString(OFFERS,"");
        return raw.isEmpty()?new JSONArray():new JSONArray(Ledger.open(OFFERS,raw));
    }
    static synchronized void store(SharedPreferences p,JSONObject row,boolean remove)throws Exception{
        JSONArray list=offers(p);
        for(int i=list.length()-1;i>=0;i--)if(row.getString("id").equals(list.getJSONObject(i).optString("id")))list.remove(i);
        if(!remove)list.put(row);
        if(list.length()>200)throw new IOException("Offer limit");
        if(!p.edit().putString(OFFERS,Ledger.seal(OFFERS,list.toString())).commit())throw new IOException();
    }
    static void export(SharedPreferences p,JSONObject settings)throws Exception{
        JSONObject extra=new JSONObject();
        synchronized(Observations1128.class){
            if(p.getBoolean("archiveSpot1130",false))for(String code:QuoteEngine.METALS)for(String unit:QuoteEngine.UNITS){
                String key=Observations1128.name(code,unit);
                if(p.contains(key))extra.put(key,p.getString(key,"{}"));
            }
        }
        if(p.getBoolean("archiveSent1130",false))extra.put("sent",Observations1128.history(p));
        if(p.contains(OFFERS))extra.put(OFFERS,offers(p));
        for(String code:QuoteEngine.METALS){
            String key="assumptions1130:"+code;
            if(p.contains(key))extra.put(key,new JSONObject(Ledger.open(key,p.getString(key,""))));
        }
        if(extra.length()>0)settings.put(DATA,extra);
    }
    static void transfer(JSONObject settings,SharedPreferences.Editor edit)throws IOException{
        if(settings==null||!settings.has(DATA))return;
        try{
            JSONObject extra=settings.getJSONObject(DATA);
            for(String code:QuoteEngine.METALS){
                String option="assumptions1130:"+code;
                if(extra.has(option)&&edit!=null)edit.putString(option,Ledger.seal(option,extra.getJSONObject(option).toString()));
                if(extra.has(option))extra.getJSONObject(option);
                for(String unit:QuoteEngine.UNITS){
                    String key=Observations1128.name(code,unit);
                    if(!extra.has(key))continue;
                    JSONObject days=new JSONObject(extra.getString(key));
                    if(days.length()>367)throw new IOException();
                    long last=0;
                    for(java.util.Iterator<String> it=days.keys();it.hasNext();){
                        String name=it.next();JSONObject d=days.getJSONObject(name);long at=d.getLong("at");
                        if(at<=0||at>QuoteEngine.now()+300000||Math.abs(Long.parseLong(name)-Observations1128.day(at))>1)throw new IOException();
                        for(String field:new String[]{"first","last","low","high"})if(!QuoteEngine.positive(d.getDouble(field)))throw new IOException();
                        JSONArray ticks=d.optJSONArray("ticks");
                        if(ticks!=null&&ticks.length()>96)throw new IOException();
                        last=Math.max(last,at);
                    }
                    if(edit!=null)edit.putString(key,days.toString()).putLong(key+":last",last);
                }
            }
            if(extra.has("sent")){
                JSONArray rows=extra.getJSONArray("sent");if(rows.length()>100)throw new IOException();
                for(int i=0;i<rows.length();i++){
                    JSONObject r=rows.getJSONObject(i);
                    if(r.getInt("m")<0||r.getInt("m")>3||r.getLong("at")<=0||!QuoteEngine.positive(r.getDouble("price"))||!java.util.Arrays.asList(QuoteEngine.UNITS).contains(r.getString("unit")))throw new IOException();
                }
                if(edit!=null)edit.putString(Observations1128.HISTORY,Ledger.seal(Observations1128.HISTORY,rows.toString()));
            }
            if(extra.has(OFFERS)){
                JSONArray rows=extra.getJSONArray(OFFERS);if(rows.length()>200)throw new IOException();
                for(int i=0;i<rows.length();i++)rows.getJSONObject(i).getString("id");
                if(edit!=null)edit.putString(OFFERS,Ledger.seal(OFFERS,rows.toString()));
            }
        }catch(Exception e){throw new IOException("Invalid supplementary data",e);}
    }
}
