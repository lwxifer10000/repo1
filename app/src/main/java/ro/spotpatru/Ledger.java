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
    static final String RESTORE_SETTINGS="restore-settings-1112";
    static final String ALIAS="metal-prices-ledger-119";
    static Ledger instance;
    final SharedPreferences legacy;
    // Bounded process-only serialized cache. Every caller receives a detached JSONArray.
    private final java.util.LinkedHashMap<String,String> cache=new java.util.LinkedHashMap<>(8,0.75f,true);
    private final Object cacheLock=new Object();
    private boolean cacheEnabled;
    void setCacheEnabled(boolean enabled){synchronized(cacheLock){cacheEnabled=enabled;if(!enabled)cache.clear();}}
    private void remember(String name,String value){synchronized(cacheLock){if(!cacheEnabled)return;cache.remove(name);if(value.length()<=524288)cache.put(name,value);while(cache.size()>4)cache.remove(cache.keySet().iterator().next());}}
    private String cached(String name){synchronized(cacheLock){return cacheEnabled?cache.get(name):null;}}
    private void invalidate(String... names){synchronized(cacheLock){if(names.length==0)cache.clear();else for(String name:names)cache.remove(name);}}
    int cachedCollectionsForTest(){synchronized(cacheLock){return cache.size();}}
    void clearCache(){setCacheEnabled(false);}
    @Override public synchronized void close(){clearCache();super.close();}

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
    // CursorWindow has a per-row size limit. Read authenticated ciphertext in bounded ASCII slices,
    // preserving the existing schema, key, and envelope even for very large legacy collections.
    String raw(SQLiteDatabase db,String name){
        final int chunk=256*1024;int length;
        try(Cursor cur=db.rawQuery("SELECT length(payload), substr(payload,1,?) FROM state WHERE name=?",new String[]{String.valueOf(chunk),name})){
            if(!cur.moveToFirst())return null;length=cur.getInt(0);String first=cur.getString(1);
            if(length<=chunk)return first;
            StringBuilder result=new StringBuilder(length);result.append(first);
            while(result.length()<length){
                try(Cursor part=db.rawQuery("SELECT substr(payload,?,?) FROM state WHERE name=?",new String[]{String.valueOf(result.length()+1),String.valueOf(chunk),name})){
                    if(!part.moveToFirst())throw new SQLiteException("Ledger row missing");
                    String next=part.getString(0);if(next==null||next.isEmpty())throw new SQLiteException("Ledger row truncated");result.append(next);
                }
            }
            if(result.length()!=length)throw new SQLiteException("Ledger length mismatch");
            return result.toString();
        }
    }
    void put(SQLiteDatabase db,String name,JSONArray a)throws Exception{ContentValues v=new ContentValues();v.put("name",name);v.put("payload",seal(name,normalize(a).toString()));if(db.insertWithOnConflict("state",null,v,SQLiteDatabase.CONFLICT_REPLACE)==-1)throw new SQLiteException("Ledger insert failed");}
    // commit() is intentional: migration must confirm durable storage before clearing legacy data.
    synchronized JSONArray read(String name){
        try{String saved=cached(name);if(saved!=null&&!legacy.contains(name))return new JSONArray(saved);SQLiteDatabase db=getWritableDatabase();String encrypted=raw(db,name);
            if(encrypted!=null){String decoded=open(name,encrypted);JSONArray result=new JSONArray(decoded);if(legacy.contains(name))clearLegacy(name);remember(name,decoded);return result;}
            JSONArray incoming=normalize(new JSONArray(legacy.getString(name,"[]")));put(db,name,incoming);if(legacy.contains(name))clearLegacy(name);remember(name,incoming.toString());return incoming;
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
    JSONArray preserve(String name,JSONArray next){return preserve(read(name),next);}
    JSONArray preserve(JSONArray original,JSONArray next){for(int i=0;i<original.length();i++){JSONObject x=original.optJSONObject(i);if(x!=null&&x.optInt("m",-1)==4)next.put(x);}return next;}
    static int recordLimit(String collection){return "history37".equals(collection)?200000:100000;}
    static void checkGrowth(String collection,int oldCount,int nextCount)throws java.io.IOException{
        if(nextCount>oldCount&&nextCount>recordLimit(collection))throw new java.io.IOException("Record limit: "+collection);
    }
    synchronized void write(String name,JSONArray a){try{JSONArray original=read(name);int oldCount=original.length();JSONArray next=preserve(original,a);checkGrowth(name,oldCount,next.length());put(getWritableDatabase(),name,next);remember(name,next.toString());}catch(Exception e){throw new IllegalStateException("Ledger write failed",e);}}
    synchronized void pair(String first,JSONArray a,String second,JSONArray b){SQLiteDatabase db=getWritableDatabase();JSONArray beforeA=read(first),beforeB=read(second);JSONArray aa=preserve(beforeA,a),bb=preserve(beforeB,b);db.beginTransaction();try{checkGrowth(first,beforeA.length(),aa.length());checkGrowth(second,beforeB.length(),bb.length());put(db,first,aa);put(db,second,bb);db.setTransactionSuccessful();}catch(Exception e){throw new IllegalStateException("Ledger write failed",e);}finally{db.endTransaction();invalidate(first,second);}}
    synchronized JSONObject backup()throws JSONException{JSONObject root=new JSONObject().put("schema",2);for(String collection:COLLECTIONS)root.put(collection,read(collection));return root;}
    synchronized void restore(JSONObject root)throws Exception{
        restore(root,null);
    }
    // A settings journal is encrypted and committed in the SAME transaction as restored records.
    synchronized void restore(JSONObject root,JSONObject settings)throws Exception{
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{
            for(String collection:COLLECTIONS)if(root.has(collection))put(db,collection,root.getJSONArray(collection));
            if(settings!=null){ContentValues v=new ContentValues();v.put("name",RESTORE_SETTINGS);v.put("payload",seal(RESTORE_SETTINGS,settings.toString()));
                if(db.insertWithOnConflict("state",null,v,SQLiteDatabase.CONFLICT_REPLACE)==-1)throw new SQLiteException("Restore journal write failed");}
            db.setTransactionSuccessful();
        }finally{db.endTransaction();invalidate();}
    }
    synchronized void recoverSettings(SharedPreferences prefs)throws Exception{
        SQLiteDatabase db=getWritableDatabase();String encrypted=raw(db,RESTORE_SETTINGS);if(encrypted==null)return;
        JSONObject settings=new JSONObject(open(RESTORE_SETTINGS,encrypted));
        PortableBackup.applySettings(prefs,settings); // durable before deleting journal; replay is idempotent.
        db.delete("state","name=?",new String[]{RESTORE_SETTINGS});
    }
    synchronized void migrate(){try{recoverSettings(legacy);}catch(Exception e){throw new IllegalStateException("Restore settings recovery pending",e);}for(String collection:COLLECTIONS)read(collection);}
    synchronized java.util.Set<String> attachmentUris()throws JSONException{
        java.util.Set<String> references=new java.util.HashSet<>();
        for(String name:new String[]{"hold33","sales38"}){JSONArray rows=read(name);for(int i=0;i<rows.length();i++){JSONObject x=rows.getJSONObject(i);
            for(String field:new String[]{"photo45","invoice45"}){String uri=x.optString(field);if(!uri.isEmpty())references.add(uri);}}}
        return references;
    }
    static boolean sensitive(String name){for(String c:COLLECTIONS)if(c.equals(name))return true;return false;}
}
