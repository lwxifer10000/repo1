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
    static void disable(Context c,SharedPreferences p){
        p.edit().remove(CONFIG).remove("autoFailed1128").remove("autoDate1128").apply();
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(js!=null)js.cancel(JOB);
    }
    static void configure(Context c,SharedPreferences p,Uri folder,char[] password)throws Exception{
        if(password.length<12)throw new java.io.IOException();
        synchronized(LOCK){
            String sealed=Ledger.seal(CONFIG,folder.toString()+"\n"+new String(password));
            c.getContentResolver().takePersistableUriPermission(folder,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            write(c,p,folder,password);
            if(!schedule(c))throw new java.io.IOException();
            p.edit().putString(CONFIG,sealed).putLong("autoDate1128",QuoteEngine.now()).remove("autoFailed1128").apply();
        }
    }
    static void export(Context c,SharedPreferences p,Uri file,char[] password)throws Exception{
        ExtendedBackup1122.write(c,p,file,password);
        verified(p);
    }
    private static void write(Context c,SharedPreferences p,Uri folder,char[] password)throws Exception{
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(folder,DocumentsContract.getTreeDocumentId(folder));
        Uri file=DocumentsContract.createDocument(c.getContentResolver(),parent,"application/octet-stream",
                "Metal-Prices-"+java.time.LocalDate.now()+"-"+QuoteEngine.now()+".mpbackup");
        if(file==null)throw new java.io.IOException();
        try{
            export(c,p,file,password);
        }catch(Exception e){
            try{DocumentsContract.deleteDocument(c.getContentResolver(),file);}catch(Exception ignored){}
            throw e;
        }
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
