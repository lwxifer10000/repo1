package ro.spotpatru;

import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

/** A single refresh lane per process, shared by the foreground and JobService. */
final class RefreshCoordinator {
    enum State { COMPLETE, PARTIAL, STALE, UNAVAILABLE, CACHED }
    enum Reason { NONE, OFFLINE, PROVIDERS, FX_ONLY }
    static final class Result {
        final State state;
        final long delay; final Reason reason;
        Result(State state,long delay){this(state,delay,Reason.NONE);}
        Result(State state,long delay,Reason reason){this.state=state;this.delay=delay;this.reason=reason;}
    }
    interface Clock { long millis(); }
    interface Loader { JSONObject load(Quotes.Budget budget) throws Exception; }
    // All callers wait behind one fair lock and recheck due-ness AFTER acquiring it.
    private final ReentrantLock lane=new ReentrantLock(true);
    private final ThreadPoolExecutor network=new ThreadPoolExecutor(1,1,30,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1),r->{Thread t=new Thread(r,"metal-quotes");t.setDaemon(true);return t;});
    private final Clock clock;
    private String config="";
    private long completed=-1, fxAttempt=-1;
    private int failures;
    private State last=State.CACHED; private Reason lastReason=Reason.NONE;
    static final long MANUAL_COOLDOWN=10_000, MAX_REQUEST=90_000;
    private static final RefreshCoordinator INSTANCE=new RefreshCoordinator(()->android.os.SystemClock.elapsedRealtime());
    RefreshCoordinator(Clock clock){this.clock=clock;network.allowCoreThreadTimeOut(true);}
    static long interval(int minutes){return Math.max(15,Math.min(60,minutes))*60_000L;}
    static long delay(int failures,int minutes){return failures==0?interval(minutes):Math.min(interval(minutes),120_000L << Math.min(5,Math.max(0,failures-1)));}
    // Hash only in memory to distinguish settings/credential changes. No credentials in preferences or logs.
    static String configuration(int provider,String[] keys,boolean fallback){
        try{java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");d.update((byte)provider);d.update((byte)(fallback?1:0));for(String key:keys){byte[] data=(key==null?"":key).getBytes(java.nio.charset.StandardCharsets.UTF_8);d.update(java.nio.ByteBuffer.allocate(4).putInt(data.length).array());d.update(data);Arrays.fill(data,(byte)0);}return java.util.Base64.getEncoder().encodeToString(d.digest());}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    static Result refresh(SharedPreferences p,int provider,String[] keys,boolean fallback,int minutes,boolean force,boolean online)throws Exception{
        // A refresh begun with outdated UI credentials must not publish after configuration changes.
        long[] revisions=new long[QuoteEngine.SOURCE_COUNT];
        synchronized(ProviderBackoff.class){
            for(int i=0;i<QuoteEngine.SOURCE_COUNT;i++){revisions[i]=ProviderBackoff.revision(p,i);if(!java.util.Objects.equals(keys[i]==null?"":keys[i],KeyVault.read(p,i)))return new Result(State.CACHED,1000);}
        }
        java.util.function.BooleanSupplier valid=()->{
            if(Math.max(0,Math.min(QuoteEngine.SOURCE_COUNT-1,p.getInt("provider",0)))!=provider||p.getBoolean("auto44",true)!=fallback)return false;
            for(int i=0;i<QuoteEngine.SOURCE_COUNT;i++)if(ProviderBackoff.revision(p,i)!=revisions[i])return false;return true;
        };
        return INSTANCE.run(p,configuration(provider,keys,fallback),minutes,force,online,budget->QuoteEngine.refresh(provider,keys,fallback,p,budget,revisions),valid);
    }
    Result run(SharedPreferences p,String requested,int minutes,boolean force,boolean online,Loader loader)throws Exception{
        return run(p,requested,minutes,force,online,loader,()->true);
    }
    Result run(SharedPreferences p,String requested,int minutes,boolean force,boolean online,Loader loader,java.util.function.BooleanSupplier valid)throws Exception{
        long arrived=clock.millis();lane.lockInterruptibly();
        try{
            if(!valid.getAsBoolean())return new Result(State.CACHED,1000);
            long now=clock.millis();boolean same=requested.equals(config);
            if(!online){
                if(!same){config=requested;failures=0;}
                if(lastReason!=Reason.OFFLINE||!same||completed<0||now-completed>=delay(failures,minutes)){failures=Math.min(6,failures+1);completed=now;}
                last=State.UNAVAILABLE;lastReason=Reason.OFFLINE;return new Result(last,Math.max(1000,delay(failures,minutes)-Math.max(0,now-completed)),lastReason);
            }
            if(same&&completed>=0){long age=Math.max(0,now-completed),wait=delay(failures,minutes)-age;
                // A validated network return should recover promptly in background as well as foreground.
                // Provider-specific backoff remains enforced independently by QuoteEngine.
                boolean reconnect=lastReason==Reason.OFFLINE;
                if(!reconnect&&(completed>=arrived||age<MANUAL_COOLDOWN||(!force&&wait>0)))return new Result(last,Math.max(1000,wait),lastReason);
            }
            if(!force&&(!same&&completed<0||same&&failures==0)&&!QuoteEngine.needs(p,minutes)&&!QuoteEngine.fxDue(p,QuoteEngine.now()))return new Result(State.CACHED,Math.max(1000,QuoteEngine.dueIn(p,minutes,QuoteEngine.now())));
            if(!same){config=requested;failures=0;}
            JSONObject incoming=null;boolean attemptedFx=QuoteEngine.fxDue(p,QuoteEngine.now());
            try{incoming=bounded(loader,MAX_REQUEST);synchronized(ProviderBackoff.class){if(!valid.getAsBoolean())return new Result(State.CACHED,1000);QuoteEngine.merge(p,incoming);}}
            catch(InterruptedException e){throw e;}
            catch(Exception e){/* preserve last valid snapshot; no provider URLs or secrets in diagnostics */}
            if(!valid.getAsBoolean())return new Result(State.CACHED,1000);
            last=QuoteEngine.classify(incoming,QuoteEngine.now());lastReason=last!=State.UNAVAILABLE?Reason.NONE:incoming!=null&&QuoteEngine.validFx(incoming.optJSONObject("fx"),QuoteEngine.now())?Reason.FX_ONLY:Reason.PROVIDERS;
            if(attemptedFx)fxAttempt=clock.millis();
            failures=(last==State.COMPLETE||last==State.STALE)?0:Math.min(6,failures+1);completed=clock.millis();
            return new Result(last,delay(failures,minutes),lastReason);
        }finally{lane.unlock();}
    }
    static long probe1124(SharedPreferences p,int[] sources,boolean online)throws Exception{return INSTANCE.probeSources1124(p,sources,online);}
    private String priorProbe="";
    private long priorProbeTime=-1;
    private long probeSources1124(SharedPreferences p,int[] sources,boolean online)throws Exception{
        if(!online)throw new IOException("Network unavailable");
        lane.lockInterruptibly();try{
            long[] revisions=new long[QuoteEngine.SOURCE_COUNT];String[] keys=new String[QuoteEngine.SOURCE_COUNT];
            synchronized(ProviderBackoff.class){for(int i=0;i<keys.length;i++){revisions[i]=ProviderBackoff.revision(p,i);keys[i]=KeyVault.read(p,i);}}
            String signature=java.util.Arrays.toString(sources)+java.util.Arrays.toString(revisions);
            long now=clock.millis();
            if(signature.equals(priorProbe)&&priorProbeTime>=0&&now>=priorProbeTime&&now-priorProbeTime<MANUAL_COOLDOWN)return (MANUAL_COOLDOWN-now+priorProbeTime+999)/1000;
            JSONObject incoming=bounded(budget->QuoteEngine.probe1124(p,sources,keys,budget,revisions),sources.length==1?55_000:MAX_REQUEST);
            // Merge only diagnostic data; no changes to portfolio/alert price snapshot.
            synchronized(ProviderBackoff.class){QuoteEngine.merge(p,incoming);priorProbe=signature;priorProbeTime=clock.millis();}
            JSONObject checks=QuoteEngine.obj(incoming,ProviderDiagnostics1124.UPDATES);
            for(int i:sources){JSONObject check=checks.optJSONObject(String.valueOf(i));if(check!=null&&!ProviderDiagnostics1124.SKIPPED.equals(check.optString("state")))return 0;}
            return -1;
        }finally{lane.unlock();}
    }
    static boolean refreshFx(SharedPreferences p)throws Exception{return INSTANCE.fxOnly(p);}
    boolean fxOnly(SharedPreferences p)throws Exception{
        lane.lockInterruptibly();try{
            if(!QuoteEngine.fxDue(p,QuoteEngine.now()))return false;
            long now=clock.millis();if(fxAttempt>=0&&now-fxAttempt<120_000)return false;fxAttempt=now;
            JSONObject fx=bounded(budget->QuoteEngine.coordinatedFx(p,budget),20_000);
            QuoteEngine.merge(p,new JSONObject().put("fx",fx));return true;
        }finally{lane.unlock();}
    }
    JSONObject bounded(Loader loader,long millis)throws Exception{
        Quotes.Budget budget=new Quotes.Budget(Math.max(1,millis-1000));Future<JSONObject> f;
        try{f=network.submit(()->loader.load(budget));}catch(RejectedExecutionException e){throw new IOException("Previous connection still closing");}
        try{return f.get(millis,TimeUnit.MILLISECONDS);}
        catch(TimeoutException e){budget.cancel();f.cancel(true);network.purge();JSONObject partial=budget.partial();if(partial!=null)return partial;throw new IOException("Refresh deadline reached");}
        catch(InterruptedException e){budget.cancel();f.cancel(true);network.purge();throw e;}
        catch(ExecutionException e){throw new IOException("Refresh unavailable");}
    }
    void closeForTest(){network.shutdownNow();}
}
