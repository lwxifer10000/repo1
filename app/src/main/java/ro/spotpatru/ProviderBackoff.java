package ro.spotpatru;

/** Per-provider cooldown, monotonic and credential/configuration scoped. Never stores tokens. */
final class ProviderBackoff {
    private final long[] until=new long[7]; // six metals providers and FX
    private final int[] failures=new int[7];
    private final String[] config=new String[7];
    synchronized void configuration(int provider,String value){
        if(!value.equals(config[provider])){config[provider]=value;until[provider]=0;failures[provider]=0;}
    }
    synchronized boolean allowed(int provider,long now){return now>=until[provider];}
    synchronized void failed(int provider,long now,Exception error){
        long delay=Math.min(30*60_000L,60_000L << Math.min(5,failures[provider]++));
        if(error instanceof Quotes.HttpError){Quotes.HttpError http=(Quotes.HttpError)error;
            if(http.status==401||http.status==403)delay=Math.max(delay,60*60_000L);
            if(http.status==429)delay=Math.max(delay,15*60_000L);
            delay=Math.max(delay,http.retryAfter);
        }
        until[provider]=Math.max(until[provider],now+delay);
    }
    synchronized void succeeded(int provider){until[provider]=0;failures[provider]=0;}
}
