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
    static final String EVENTS1123="offlineEvents1123";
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
    String raw(SQLiteDatabase db,String name){return raw(db,name,"state");}
    private String raw(SQLiteDatabase db,String name,String table){
        final int chunk=256*1024;int length;
        try(Cursor cur=db.rawQuery("SELECT length(payload), substr(payload,1,?) FROM "+table+" WHERE name=?",new String[]{String.valueOf(chunk),name})){
            if(!cur.moveToFirst())return null;length=cur.getInt(0);String first=cur.getString(1);
            if(length<=chunk)return first;
            StringBuilder result=new StringBuilder(length);result.append(first);
            while(result.length()<length){
                try(Cursor part=db.rawQuery("SELECT substr(payload,?,?) FROM "+table+" WHERE name=?",new String[]{String.valueOf(result.length()+1),String.valueOf(chunk),name})){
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
    static int recordLimit(String collection){return "history37".equals(collection)||EVENTS1123.equals(collection)?200000:100000;}
    static void checkGrowth(String collection,int oldCount,int nextCount)throws java.io.IOException{
        if(nextCount>oldCount&&nextCount>recordLimit(collection))throw new java.io.IOException("Record limit: "+collection);
    }
    /** A single authenticated collection read per mutation, performed under the ledger monitor. */
    static final class CollectionSnapshot{
        final String name;final JSONArray all,visible;
        CollectionSnapshot(String name,JSONArray all){this.name=name;this.all=all;visible=new JSONArray();for(int i=0;i<all.length();i++){JSONObject x=all.optJSONObject(i);if(x!=null&&x.optInt("m",-1)!=4)visible.put(x);}}
    }
    synchronized CollectionSnapshot collectionSnapshot(String name){return new CollectionSnapshot(name,read(name));}
    synchronized void write(String name,JSONArray a){writePrepared(collectionSnapshot(name),a,false);}
    // One encrypted rollback point. SQL copies opaque ciphertext in the same transaction.
    private static final String LOTS1130="('hold33','sales38','history37','offlineEvents1123')";
    private void checkpoint1130(SQLiteDatabase db){
        db.execSQL("CREATE TABLE IF NOT EXISTS rollback1130 (name TEXT PRIMARY KEY, payload TEXT NOT NULL)");
        db.execSQL("DELETE FROM rollback1130");
        db.execSQL("INSERT INTO rollback1130 SELECT name,payload FROM state WHERE name IN "+LOTS1130);
    }
    synchronized void undo1130()throws Exception{
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
        try{
            try(Cursor c=db.rawQuery("SELECT name FROM rollback1130 WHERE name='hold33'",null)){
                if(!c.moveToFirst())throw new java.io.IOException("No previous purchase state");
            }
            db.execSQL("DELETE FROM state WHERE name IN "+LOTS1130);
            db.execSQL("INSERT INTO state SELECT name,payload FROM rollback1130 WHERE name IN "+LOTS1130);
            invalidate();
            for(String key:new String[]{"hold33","sales38","history37",EVENTS1123})read(key);
            db.execSQL("DELETE FROM rollback1130");db.setTransactionSuccessful();
        }finally{db.endTransaction();invalidate();}
    }
    synchronized void writePrepared(CollectionSnapshot before,JSONArray a,boolean mutation){
        SQLiteDatabase db=getWritableDatabase();JSONArray next=preserve(before.all,a);
        try{
            checkGrowth(before.name,before.all.length(),next.length());
            if(mutation&&"hold33".equals(before.name)){db.beginTransaction();try{checkpoint1130(db);put(db,before.name,next);recordOfflineEvent1123(db,a);db.setTransactionSuccessful();}finally{db.endTransaction();invalidate(before.name,EVENTS1123);}}
            else{put(db,before.name,next);remember(before.name,next.toString());}
        }catch(Exception e){throw new IllegalStateException("Ledger write failed",e);}
    }
    synchronized void pair(String first,JSONArray a,String second,JSONArray b){pairPrepared(collectionSnapshot(first),a,collectionSnapshot(second),b,false);}
    synchronized void pairPrepared(CollectionSnapshot first,JSONArray a,CollectionSnapshot second,JSONArray b,boolean mutation){
        SQLiteDatabase db=getWritableDatabase();JSONArray aa=preserve(first.all,a),bb=preserve(second.all,b);db.beginTransaction();
        try{checkGrowth(first.name,first.all.length(),aa.length());checkGrowth(second.name,second.all.length(),bb.length());if(mutation&&"hold33".equals(first.name))checkpoint1130(db);put(db,first.name,aa);put(db,second.name,bb);
            if(mutation&&"hold33".equals(first.name))recordOfflineEvent1123(db,a);
            db.setTransactionSuccessful();
        }catch(Exception e){throw new IllegalStateException("Ledger write failed",e);}finally{db.endTransaction();invalidate(first.name,second.name,EVENTS1123);}
    }
    /** Cost-only event is durable in the same transaction when a fresh mark cannot be computed.
     * Do not fabricate a zero market value or retroactively value an offline transaction. */
    private void recordOfflineEvent1123(SQLiteDatabase db,JSONArray holdings)throws Exception{
        JSONArray visible=new CollectionSnapshot("hold33",holdings).visible;
        QuoteEngine.Snapshot snap=QuoteEngine.snapshot(legacy);long at=QuoteEngine.now();boolean[] fresh=new boolean[4];
        for(int i=0;i<4;i++)fresh[i]=QuoteEngine.positive(QuoteEngine.price(legacy,snap,QuoteEngine.METALS[i],"RON",true,at));
        boolean missing=false;for(int i=0;i<visible.length();i++){JSONObject x=visible.getJSONObject(i);int m=x.optInt("m",-1);if(m<0||m>=4||!fresh[m]){missing=true;break;}}
        if(!missing)return;
        java.math.BigDecimal cost=java.math.BigDecimal.ZERO;for(int i=0;i<visible.length();i++)cost=cost.add(MoneyMath.decimal(visible.getJSONObject(i).getDouble("cost")));
        JSONArray events=read(EVENTS1123);checkGrowth(EVENTS1123,events.length(),events.length()+1);
        events.put(new JSONObject().put("time",at).put("cost",MoneyMath.finite(cost)).put("positions",visible.length()).put("valuationKnown",false));
        put(db,EVENTS1123,events);invalidate(EVENTS1123);
    }
    synchronized JSONObject backup()throws JSONException{JSONObject root=new JSONObject().put("schema",2);for(String collection:COLLECTIONS)root.put(collection,read(collection));root.put(EVENTS1123,read(EVENTS1123));return root;}
    synchronized void restore(JSONObject root)throws Exception{
        restore(root,null);
    }
    // A settings journal is encrypted and committed in the SAME transaction as restored records.
    synchronized void restore(JSONObject root,JSONObject settings)throws Exception{
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{
            if(root.has("hold33")||root.has("sales38"))db.execSQL("DROP TABLE IF EXISTS rollback1130");
            for(String collection:COLLECTIONS)if(root.has(collection))put(db,collection,root.getJSONArray(collection));
            if(root.has(EVENTS1123))put(db,EVENTS1123,root.getJSONArray(EVENTS1123));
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
        SQLiteDatabase db=getReadableDatabase();
        try(Cursor t=db.rawQuery("SELECT name FROM sqlite_master WHERE name='rollback1130'",null)){
            if(t.moveToFirst())for(String name:new String[]{"hold33","sales38"}){
                String cipher=raw(db,name,"rollback1130");if(cipher==null)continue;
                JSONArray previous=new JSONArray(open(name,cipher));
                for(int i=0;i<previous.length();i++)for(String field:new String[]{"photo45","invoice45"}){
                    String uri=previous.getJSONObject(i).optString(field);if(!uri.isEmpty())references.add(uri);
                }
            }
        }
        return references;
    }
    static boolean sensitive(String name){for(String c:COLLECTIONS)if(c.equals(name))return true;return EVENTS1123.equals(name);}
}
