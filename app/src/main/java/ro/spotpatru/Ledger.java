package ro.spotpatru;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import android.security.keystore.*;
import android.util.Base64;
import org.json.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.security.KeyStore;
import java.nio.charset.StandardCharsets;

/** Encrypted, versioned ledger. Original preferences are removed only after successful migration. */
final class Ledger extends SQLiteOpenHelper {
    static final String[] COLLECTIONS={"hold33","alerts33","sales38","history37","alerts38"};
    static final String ALIAS="metal-prices-ledger-119";
    static Ledger instance;
    final SharedPreferences legacy;
    static synchronized Ledger get(Context c){if(instance==null)instance=new Ledger(c.getApplicationContext());return instance;}
    private Ledger(Context c){super(c,"metal-ledger.db",null,1);legacy=c.getSharedPreferences("quotes",0);}
    @Override public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE state (name TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)");}
    @Override public void onUpgrade(SQLiteDatabase db,int old,int n){throw new IllegalStateException("Unsupported ledger upgrade");}
    static synchronized javax.crypto.SecretKey key()throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(!ks.containsAlias(ALIAS)){KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());gen.generateKey();}
        return (javax.crypto.SecretKey)ks.getKey(ALIAS,null);
    }
    static String seal(String name,String raw)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(c.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(c.doFinal(raw.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
    }
    static String open(String name,String raw)throws Exception{
        String[] parts=raw.split(":",2);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));c.updateAAD(name.getBytes(StandardCharsets.UTF_8));return new String(c.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);
    }
    static JSONArray normalize(JSONArray data)throws JSONException {
        java.util.HashSet<String> ids=new java.util.HashSet<>();
        for(int i=0;i<data.length();i++){JSONObject x=data.optJSONObject(i);if(x==null)throw new JSONException("Invalid record");String id=x.optString("id119");if(id.isEmpty()||!ids.add(id)){id=java.util.UUID.randomUUID().toString();x.put("id119",id);ids.add(id);}}
        return data;
    }
    String raw(SQLiteDatabase db,String name){try(Cursor cur=db.query("state",new String[]{"payload"},"name=?",new String[]{name},null,null,null)){return cur.moveToFirst()?cur.getString(0):null;}}
    void put(SQLiteDatabase db,String name,JSONArray a)throws Exception{ContentValues v=new ContentValues();v.put("name",name);v.put("payload",seal(name,normalize(a).toString()));if(db.insertWithOnConflict("state",null,v,SQLiteDatabase.CONFLICT_REPLACE)==-1)throw new SQLiteException("Ledger insert failed");}
    // commit() is intentional: migration must confirm durable storage before clearing legacy data.
    synchronized JSONArray read(String name){
        try{SQLiteDatabase db=getWritableDatabase();String encrypted=raw(db,name);
            if(encrypted!=null){JSONArray result=new JSONArray(open(name,encrypted));if(legacy.contains(name))clearLegacy(name);return result;}
            JSONArray incoming=normalize(new JSONArray(legacy.getString(name,"[]")));put(db,name,incoming);if(legacy.contains(name))clearLegacy(name);return incoming;
        }catch(Exception e){throw new IllegalStateException("Ledger unavailable; original data not overwritten",e);}
    }
    @android.annotation.SuppressLint("ApplySharedPref")
    private void clearLegacy(String name){
        // SQLite is already durable. A failed preference cleanup is retried on a later read if the legacy value remains (including after restart).
        if(!legacy.edit().remove(name).commit()){
            android.util.Log.w("MetalPrices","Legacy migration cleanup failed");
        }
    }
    synchronized JSONArray visible(String name){JSONArray all=read(name),v=new JSONArray();for(int i=0;i<all.length();i++){JSONObject x=all.optJSONObject(i);if(x!=null&&x.optInt("m",-1)!=4)v.put(x);}return v;}
    JSONArray preserve(String name,JSONArray next){JSONArray original=read(name);for(int i=0;i<original.length();i++){JSONObject x=original.optJSONObject(i);if(x!=null&&x.optInt("m",-1)==4)next.put(x);}return next;}
    synchronized void write(String name,JSONArray a){try{put(getWritableDatabase(),name,preserve(name,a));}catch(Exception e){throw new IllegalStateException("Ledger write failed",e);}}
    synchronized void pair(String first,JSONArray a,String second,JSONArray b){SQLiteDatabase db=getWritableDatabase();JSONArray aa=preserve(first,a),bb=preserve(second,b);db.beginTransaction();try{put(db,first,aa);put(db,second,bb);db.setTransactionSuccessful();}catch(Exception e){throw new IllegalStateException("Ledger write failed",e);}finally{db.endTransaction();}}
    synchronized JSONObject backup()throws JSONException{JSONObject root=new JSONObject().put("schema",2);for(String collection:COLLECTIONS)root.put(collection,read(collection));return root;}
    synchronized void restore(JSONObject root)throws Exception{
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{for(String collection:COLLECTIONS)if(root.has(collection))put(db,collection,root.getJSONArray(collection));db.setTransactionSuccessful();}finally{db.endTransaction();}
    }
    synchronized void migrate(){for(String collection:COLLECTIONS)read(collection);}
    static boolean sensitive(String name){for(String c:COLLECTIONS)if(c.equals(name))return true;return false;}
}
