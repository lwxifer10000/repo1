package ro.spotpatru;
import android.content.SharedPreferences;
/** API keys use the same authenticated keystore envelope, separate AAD per provider. */
final class KeyVault {
    static String name(int source){return "api119:"+source;}
    static String read(SharedPreferences p,int source){try{String v=p.getString(name(source),"");return v.isEmpty()?"":Ledger.open(name(source),v);}catch(Exception e){return "";}}
    // The UI reports success only after durable persistence.
    @android.annotation.SuppressLint("ApplySharedPref") // commit result is part of the success contract.
    static boolean save(SharedPreferences p,int source,String key){try{return key.isEmpty()?p.edit().remove(name(source)).commit():p.edit().putString(name(source),Ledger.seal(name(source),key)).commit();}catch(Exception e){return false;}}
}
