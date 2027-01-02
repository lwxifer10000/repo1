package ro.spotpatru;

import android.content.SharedPreferences;

/** Per-provider cooldown, monotonic and credential/configuration scoped. Never stores tokens. */
final class ProviderBackoff {
    private final long[] until=new long[QuoteEngine.SOURCE_COUNT+1]; // eight metals providers and FX
    private final int[] failures=new int[QuoteEngine.SOURCE_COUNT+1];
    private final String[] config=new String[QuoteEngine.SOURCE_COUNT+1];
    synchronized void configuration(int provider,String value){
        if(!value.equals(config[provider])){config[provider]=value;until[provider]=0;failures[provider]=0;}
    }
    synchronized boolean allowed(int provider,long now){return now>=until[provider];}
    synchronized void failed(int provider,long now,Exception error){
        long delay=Math.min(30*60_000L,60_000L << Math.min(5,failures[provider]));
        failures[provider]=Math.min(32,failures[provider]+1);
        if(error instanceof Quotes.HttpError){Quotes.HttpError http=(Quotes.HttpError)error;
            if(http.status==401||http.status==403)delay=Math.max(delay,60*60_000L);
            if(http.status==429)delay=Math.max(delay,15*60_000L);
            delay=Math.max(delay,http.retryAfter);
        }
        until[provider]=Math.max(until[provider],now+Math.min(MAX_DELAY,delay));
    }
    synchronized void succeeded(int provider){until[provider]=0;failures[provider]=0;}
    static final long MAX_DELAY=7*24*60*60_000L;
    static String prefix(int provider){return "retry1113:"+(provider==QuoteEngine.FX_SOURCE?6:provider>=6?provider+1:provider)+":";}
    static String revisionName(int provider){return prefix(provider)+"revision";}
    static long revision(SharedPreferences p,int provider){return p.getLong(revisionName(provider),0);}
    // Credential revision is an opaque counter, never a token or hash on disk.
    static void reset(SharedPreferences.Editor editor,int provider,long revision){
        String k=prefix(provider);editor.putLong(revisionName(provider),revision).remove(k+"until").remove(k+"delay").remove(k+"failures");
    }
    private final long[] revisions=new long[QuoteEngine.SOURCE_COUNT+1];
    {java.util.Arrays.fill(revisions,-1);}
    private final SharedPreferences[] stores=new SharedPreferences[QuoteEngine.SOURCE_COUNT+1];
    synchronized long prepare(SharedPreferences p,int provider,long mono,long wall){
        synchronized(ProviderBackoff.class){
            long rev=revision(p,provider);String k=prefix(provider);
            if(stores[provider]!=p||revisions[provider]!=rev){
                stores[provider]=p;revisions[provider]=rev;
                long duration=Math.max(0,Math.min(MAX_DELAY,p.getLong(k+"delay",0)));
                long remaining=Math.max(0,Math.min(duration,p.getLong(k+"until",0)-wall));
                until[provider]=mono+remaining;failures[provider]=Math.max(0,Math.min(32,p.getInt(k+"failures",0)));
            }
            return rev;
        }
    }
    @android.annotation.SuppressLint("ApplySharedPref")
    synchronized void failed(SharedPreferences p,int provider,long rev,long mono,long wall,Exception error){
        synchronized(ProviderBackoff.class){
            if(revision(p,provider)!=rev||revisions[provider]!=rev)return;
            failed(provider,mono,error);
            long remaining=Math.max(0,Math.min(MAX_DELAY,until[provider]-mono));until[provider]=mono+remaining;
            String k=prefix(provider);p.edit().putLong(k+"until",wall+remaining).putLong(k+"delay",remaining).putInt(k+"failures",Math.min(failures[provider],32)).commit();
        }
    }
    @android.annotation.SuppressLint("ApplySharedPref")
    synchronized void succeeded(SharedPreferences p,int provider,long rev){
        synchronized(ProviderBackoff.class){
            if(revision(p,provider)!=rev||revisions[provider]!=rev)return;
            succeeded(provider);String k=prefix(provider);
            if(p.contains(k+"until"))p.edit().remove(k+"until").remove(k+"delay").remove(k+"failures").commit();
        }
    }
}
