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
            try{SharedPreferences p=getSharedPreferences("quotes",0);Ledger.get(this).recoverSettings(p);if(!p.getBoolean("bg47",false))return;
                QuoteEngine.migrate(p);
                String[] keys=new String[QuoteEngine.SOURCE_COUNT];for(int i=0;i<keys.length;i++)keys[i]=KeyVault.read(p,i);
                RefreshCoordinator.Result result=RefreshCoordinator.refresh(p,Math.max(0,Math.min(QuoteEngine.SOURCE_COUNT-1,p.getInt("provider",0))),keys,p.getBoolean("auto44",true),p.getInt("interval47",60),false,true);
                if(run==generation&&!Thread.currentThread().isInterrupted()&&p.getBoolean("bg47",false)){
                    if(result.state==RefreshCoordinator.State.COMPLETE||result.state==RefreshCoordinator.State.PARTIAL||result.state==RefreshCoordinator.State.CACHED)
                        PortfolioHistory.record(getApplicationContext(),p,QuoteEngine.now());
                    Observations1128.record(p);AlertEngine.evaluate(this,p);
                }
            }catch(InterruptedException e){Thread.currentThread().interrupt();}catch(Exception e){retry=true;android.util.Log.w("MetalPrices","Background refresh failed",e);}
            finally{if(run==generation)jobFinished(params,retry);}
        });return true;
    }
    @Override public boolean onStopJob(JobParameters params){generation++;if(task!=null)task.cancel(true);return true;}
    @Override public void onDestroy(){generation++;worker.shutdownNow();super.onDestroy();}
}
