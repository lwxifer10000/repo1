package ro.spotpatru;

import android.app.job.*;
import android.content.*;
import java.util.concurrent.*;

/** Background refresh with the same cache and alert evaluator as the main UI. */
public class Refresh47 extends JobService {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Future<?> task; private volatile int generation;
    @Override public boolean onStartJob(JobParameters params){
        final int run=++generation;
        task=worker.submit(()->{boolean retry=false;
            try{SharedPreferences p=getSharedPreferences("quotes",0);if(!p.getBoolean("bg47",false))return;
                QuoteEngine.migrate(p);
                if(QuoteEngine.needs(p,Math.max(15,p.getInt("interval47",60)))){
                    String[] keys=new String[6];for(int i=0;i<keys.length;i++)keys[i]=KeyVault.read(p,i);
                    org.json.JSONObject q=QuoteEngine.refresh(Math.max(0,Math.min(5,p.getInt("provider",0))),keys,p.getBoolean("auto44",true),p);
                    if(run!=generation||Thread.currentThread().isInterrupted()||!p.getBoolean("bg47",false))return;
                    QuoteEngine.merge(p,q);
                }
                if(run==generation&&!Thread.currentThread().isInterrupted()&&p.getBoolean("bg47",false))AlertEngine.evaluate(this,p);
            }catch(Exception e){retry=true;android.util.Log.w("MetalPrices","Background refresh failed",e);}
            finally{if(run==generation)jobFinished(params,retry);}
        });return true;
    }
    @Override public boolean onStopJob(JobParameters params){generation++;if(task!=null)task.cancel(true);return true;}
    @Override public void onDestroy(){generation++;worker.shutdownNow();super.onDestroy();}
}
