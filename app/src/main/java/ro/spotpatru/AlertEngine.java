package ro.spotpatru;

import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.*;

/** One alert evaluator shared by foreground and JobService; uses only fresh source data. */
final class AlertEngine {
    static final String CHANNEL="prices33";
    static final String[] NAMES={"Au","Ag","Pd","Pt"};
    static double target(JSONObject x,SharedPreferences p){return target(x,QuoteEngine.snapshot(p));}
    static double target(JSONObject x,QuoteEngine.Snapshot snap){
        double v=x.optDouble("v");String unit=x.optString("unit47","RON");
        return x.optBoolean("native50")||"RON".equals(unit)?v:v*QuoteEngine.ronFx(snap,unit);
    }
    static boolean targetFresh(JSONObject x,QuoteEngine.Snapshot snap,long at){
        String unit=x.optString("unit47","RON");
        return x.optBoolean("native50")||"RON".equals(unit)||snap.fxFresh("RON",at)&&snap.fxFresh(unit,at);
    }
    static boolean hit(boolean above,double price,double target){return QuoteEngine.positive(price)&&QuoteEngine.positive(target)&&(above?price>=target:price<=target);}
    static boolean notificationsAvailable(Context context){
        if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)return false;
        NotificationManager nm=context.getSystemService(NotificationManager.class);if(nm==null||!nm.areNotificationsEnabled())return false;
        NotificationChannel channel=nm.getNotificationChannel(CHANNEL);return channel==null||channel.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static void evaluate(Context context,SharedPreferences p){
        Ledger ledger=Ledger.get(context);
        synchronized(ledger){
            if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
            NotificationManager nm=context.getSystemService(NotificationManager.class);if(nm==null||!nm.areNotificationsEnabled())return;
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Metal Prices",NotificationManager.IMPORTANCE_DEFAULT));
            NotificationChannel channel=nm.getNotificationChannel(CHANNEL);if(channel==null||channel.getImportance()==NotificationManager.IMPORTANCE_NONE)return;
            QuoteEngine.Snapshot snap=QuoteEngine.snapshot(p);long at=QuoteEngine.now();JSONArray alerts=ledger.visible("alerts33");boolean changed=false;boolean romanian="ro".equals(context.getSharedPreferences("language39",0).getString("lang","ro"));
            p.edit().putLong("lastChecked1128",at).apply();
            // One durable intent batch before any notifications; never rewrite the whole ledger per hit.
            java.util.ArrayList<Pending> pending=new java.util.ArrayList<>();
            for(int i=0;i<alerts.length();i++){JSONObject x=alerts.optJSONObject(i);if(x==null||!x.optBoolean("on"))continue;
                int m=x.optInt("m",-1);if(m<0||m>=QuoteEngine.METALS.length)continue;
                String unit=x.optString("unit47","RON");if(!java.util.Arrays.asList(QuoteEngine.UNITS).contains(unit)||!targetFresh(x,snap,at))continue;
                double q=QuoteEngine.price(p,snap,QuoteEngine.METALS[m],unit,true,at),threshold=Policy1129.target(x,snap,p,at);
                if(!QuoteEngine.positive(q)||!QuoteEngine.positive(threshold))continue;
                boolean met=hit(x.optBoolean("above"),q,threshold),fired=x.optBoolean("fired");
                try{
                    long sent=x.optLong("sent1128",0);
                    int pause=p.getInt("cooldown1128",0),repeat=x.optInt("repeat1129",p.getInt("repeat1128",0));
                    if(met&&fired&&repeat>0&&sent<=0){x.put("sent1128",at);changed=true;continue;}
                    boolean allowed=pause<=0||sent<=0||sent>at||at-sent>=pause*60000L;
                    if(met&&Policy1129.quiet(p.getInt("quietStart1129",-1),p.getInt("quietEnd1129",-1),java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).getHour()))continue;
                    if(met&&allowed&&(!fired||Insights1128.repeat(fired,sent,at,repeat))){boolean recovery=x.optBoolean("pending1112");String key=x.getString("id119");if(!recovery){x.put("pending1112",true);changed=true;}pending.add(new Pending(x,key,m,unit,q,recovery));}
                    else if(!met&&Policy1129.rearm(x.optBoolean("above"),q,threshold,x.optDouble("band1129",0))&&(fired||x.optBoolean("pending1112"))){x.put("fired",false);x.remove("pending1112");changed=true;}
                }catch(JSONException e){android.util.Log.w("MetalPrices","Invalid alert record");}
            }
            if(changed){JSONArray batch=new JSONArray();for(int i=0;i<alerts.length();i++)batch.put(alerts.optJSONObject(i));ledger.write("alerts33",batch);}
            if(pending.isEmpty())return;
            java.util.HashSet<String> active=new java.util.HashSet<>();
            if(pending.stream().anyMatch(x->x.recovery))for(android.service.notification.StatusBarNotification n:nm.getActiveNotifications())active.add(n.getTag()+":"+n.getId());
            boolean delivered=false;JSONArray events=new JSONArray();
            for(Pending item:pending){if(Thread.currentThread().isInterrupted())break;try{
                String tag="price:"+item.key;int id=item.key.hashCode();
                if(!item.recovery||!active.contains(tag+":"+id)){
                    String title=NAMES[item.m]+" · "+(romanian?"Prag atins":"Target reached");
                    Intent intent=new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).setData(android.net.Uri.parse("metal-prices:alert/"+item.key));
                    PendingIntent pi=PendingIntent.getActivity(context,id,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                    nm.notify(tag,id,new Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(Insights1128.precise(item.quote,romanian?java.util.Locale.forLanguageTag("ro-RO"):java.util.Locale.ENGLISH)+" "+item.unit+"/g").setContentIntent(pi).setVisibility(p.getBoolean("secret1129",false)?Notification.VISIBILITY_SECRET:Notification.VISIBILITY_PRIVATE).setOnlyAlertOnce(item.recovery).setAutoCancel(true).build());
                    events.put(new JSONObject().put("m",item.m).put("at",at).put("price",item.quote).put("unit",item.unit).put("threshold",Policy1129.target(item.row,snap,p,at)).put("source",snap.sourceAt(item.m)));
                }
                item.row.put("sent1128",at).put("fired",true);item.row.remove("pending1112");delivered=true;
            }catch(Exception e){p.edit().putLong("alertFailure1129",at).apply();android.util.Log.w("MetalPrices","Alert unavailable");}}
            if(delivered){ledger.write("alerts33",alerts);Observations1128.append(p,events);}
        }
    }
    private static final class Pending{
        final JSONObject row;final String key,unit;final int m;final double quote;final boolean recovery;
        Pending(JSONObject row,String key,int m,String unit,double quote,boolean recovery){this.row=row;this.key=key;this.m=m;this.unit=unit;this.quote=quote;this.recovery=recovery;}
    }
}
