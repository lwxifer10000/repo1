// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.util.concurrent.*;
import java.util.Arrays;

public final class Backup1128 extends JobService {
    static final int JOB=4828;
    static final String CONFIG="backupFolder1128";
    static final long DAY=86400000L;
    private static final Object LOCK=new Object();
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private Future<?> running;
    private volatile int generation;
    static void verified(SharedPreferences p){
        p.edit().putLong("backupVerified1128",QuoteEngine.now()).apply();
    }
    static void verifyLedger(Context c)throws Exception{
        Ledger l=Ledger.get(c);
        synchronized(l){
            android.database.sqlite.SQLiteDatabase db=l.getReadableDatabase();
            if(!db.isDatabaseIntegrityOk())throw new java.io.IOException();
            try(android.database.Cursor cur=db.rawQuery("SELECT name FROM state",null)){
                while(cur.moveToNext()){
                    String name=cur.getString(0);
                    String raw=Ledger.open(name,l.raw(db,name));
                    if(Ledger.RESTORE_SETTINGS.equals(name))new org.json.JSONObject(raw);
                    else new org.json.JSONArray(raw);
                }
            }
        }
    }
    static boolean schedule(Context c){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(js==null)return false;
        if(js.getPendingJob(JOB)!=null)return true;
        JobInfo info=new JobInfo.Builder(JOB,new ComponentName(c,Backup1128.class))
            .setPersisted(true).setRequiresBatteryNotLow(true).setRequiresStorageNotLow(true).setPeriodic(DAY).build();
        return js.schedule(info)==JobScheduler.RESULT_SUCCESS;
    }
    private static final int ACCESS=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    private static int held(Context c,Uri folder){
        for(UriPermission permission:c.getContentResolver().getPersistedUriPermissions()){
            if(folder.equals(permission.getUri()))return (permission.isReadPermission()?Intent.FLAG_GRANT_READ_URI_PERMISSION:0)
                |(permission.isWritePermission()?Intent.FLAG_GRANT_WRITE_URI_PERMISSION:0);
        }
        return 0;
    }
    private static void release(Context c,Uri folder,int flags){
        if(flags==0)return;
        try{c.getContentResolver().releasePersistableUriPermission(folder,flags&ACCESS);}
        catch(SecurityException ignored){/* Already revoked by the storage provider. */}
    }
    static void disable(Context c,SharedPreferences p){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(js!=null)js.cancel(JOB);
        synchronized(LOCK){
            String sealed=p.getString(CONFIG,"");
            int acquired=p.getInt("backupAccess1128",0);
            p.edit().remove(CONFIG).remove("backupAccess1128").remove("autoFailed1128").remove("autoDate1128").apply();
            if(!sealed.isEmpty()&&acquired!=0){
                try{release(c,Uri.parse(Ledger.open(CONFIG,sealed).split("\n",2)[0]),acquired);}
                catch(Exception e){android.util.Log.w("MetalPrices","Check stored folder permissions");}
            }
        }
    }
    static void configure(Context c,SharedPreferences p,Uri folder,char[] password)throws Exception{
        if(password.length<12||!DocumentsContract.isTreeUri(folder))throw new java.io.IOException();
        synchronized(LOCK){
            if(p.contains(CONFIG))throw new java.io.IOException("Already configured");
            String sealed=Ledger.seal(CONFIG,folder.toString()+"\n"+new String(password));
            int acquired=ACCESS&~held(c,folder);
            c.getContentResolver().takePersistableUriPermission(folder,ACCESS);
            try{
                if(held(c,folder)!=ACCESS)throw new java.io.IOException("No persistent folder access");
                write(c,p,folder,password);
                if(!schedule(c))throw new java.io.IOException();
                p.edit().putString(CONFIG,sealed).putInt("backupAccess1128",acquired)
                    .putLong("autoDate1128",QuoteEngine.now()).remove("autoFailed1128").apply();
            }catch(Exception e){release(c,folder,acquired);throw e;}
        }
    }
    static String export(Context c,SharedPreferences p,Uri file,char[] password)throws Exception{
        String sha=ExtendedBackup1122.write(c,p,file,password);
        verified(p);return sha;
    }
    private static void write(Context c,SharedPreferences p,Uri folder,char[] password)throws Exception{
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(folder,DocumentsContract.getTreeDocumentId(folder));
        Uri file=DocumentsContract.createDocument(c.getContentResolver(),parent,"application/octet-stream",
                "Metal-Prices-"+java.time.LocalDate.now()+"-"+QuoteEngine.now()+".mpbackup");
        if(file==null)throw new java.io.IOException();
        try{
            String sha=export(c,p,file,password);
            try{retain(c,p,folder,file,sha);}catch(Exception ignored){android.util.Log.w("MetalPrices","Retention deferred");}
        }catch(Exception e){
            try{DocumentsContract.deleteDocument(c.getContentResolver(),file);}catch(Exception ignored){}
            throw e;
        }
    }
    static String digest(Context c,Uri uri)throws Exception{
        java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
        try(java.io.InputStream in=c.getContentResolver().openInputStream(uri)){
            byte[] buf=new byte[32768];int n;
            while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedException();md.update(buf,0,n);}
        }
        return android.util.Base64.encodeToString(md.digest(),android.util.Base64.NO_WRAP);
    }
    static void retain(Context c,SharedPreferences p,Uri folder,Uri file,String hash)throws Exception{
        final String key="owned1129";long now=QuoteEngine.now();
        String sealed=p.getString(key,"");
        org.json.JSONArray list=sealed.isEmpty()?new org.json.JSONArray():new org.json.JSONArray(Ledger.open(key,sealed));
        org.json.JSONArray kept=new org.json.JSONArray();
        if(hash==null||hash.isEmpty())return;
        int days=p.getInt("retain1129",0);
        for(int i=0;i<list.length();i++){
            org.json.JSONObject row=list.getJSONObject(i);
            Uri old=Uri.parse(row.getString("uri"));
            if(file.equals(old))continue;
            if((days==7||days==14||days==30)&&now-row.getLong("at")>=days*DAY&&folder.toString().equals(row.getString("folder"))){
                try{if(row.getString("sha").equals(digest(c,old))&&p.getInt("retain1129",0)==days&&DocumentsContract.deleteDocument(c.getContentResolver(),old))continue;}
                catch(java.io.FileNotFoundException gone){continue;}catch(Exception ignored){}
            }
            kept.put(row);
        }
        while(kept.length()>=120)kept.remove(0);
        kept.put(new org.json.JSONObject().put("uri",file.toString()).put("folder",folder.toString()).put("sha",hash).put("at",now));
        p.edit().putString(key,Ledger.seal(key,kept.toString())).apply();
    }
    @Override public boolean onStartJob(JobParameters params){
        int id=++generation;
        running=executor.submit(()->{
            SharedPreferences p=getSharedPreferences("quotes",0);
            char[] password=null;
            try{
                synchronized(LOCK){
                    String raw=p.getString(CONFIG,"");
                    long age=QuoteEngine.now()-p.getLong("autoDate1128",0);
                    if(raw.isEmpty()||id!=generation||age>=0&&age<DAY*3/4)return;
                    String[] parts=Ledger.open(CONFIG,raw).split("\n",2);
                    password=parts[1].toCharArray();
                    Ledger.get(this).recoverSettings(p);
                    write(this,p,Uri.parse(parts[0]),password);
                    if(id==generation)p.edit().putLong("autoDate1128",QuoteEngine.now()).remove("autoFailed1128").apply();
                }
            }catch(Exception e){if(id==generation)p.edit().putBoolean("autoFailed1128",true).apply();}
            finally{if(password!=null)Arrays.fill(password,'\0');if(id==generation)jobFinished(params,false);}
        });
        return true;
    }
    @Override public boolean onStopJob(JobParameters p){generation++;if(running!=null)running.cancel(true);return false;}
    @Override public void onDestroy(){generation++;executor.shutdownNow();super.onDestroy();}
}
