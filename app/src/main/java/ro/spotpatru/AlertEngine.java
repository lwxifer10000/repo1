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
            for(int i=0;i<alerts.length();i++){JSONObject x=alerts.optJSONObject(i);if(x==null||!x.optBoolean("on"))continue;
                int m=x.optInt("m",-1);if(m<0||m>=QuoteEngine.METALS.length)continue;
                String unit=x.optString("unit47","RON");if(!java.util.Arrays.asList(QuoteEngine.UNITS).contains(unit))continue;
                if(!targetFresh(x,snap,at))continue;
                double q=QuoteEngine.price(p,snap,QuoteEngine.METALS[m],unit,true,at),threshold=target(x,snap);
                if(!QuoteEngine.positive(q)||!QuoteEngine.positive(threshold))continue;
                boolean met=hit(x.optBoolean("above"),q,threshold),fired=x.optBoolean("fired");
                try{
                    if(met&&!fired){String key=x.getString("id119"),tag="price:"+key;int id=key.hashCode();
                        // Durable pending state before side effects: on restart re-use the same notification identity.
                        boolean recovery=x.optBoolean("pending1112");if(!recovery){x.put("pending1112",true);ledger.write("alerts33",new JSONArray(alerts.toString()));}
                        boolean active=false;if(recovery)for(android.service.notification.StatusBarNotification n:nm.getActiveNotifications())
                            if(id==n.getId()&&tag.equals(n.getTag())){active=true;break;}
                        if(!active){String title=NAMES[m]+" · "+(romanian?"Prag atins":"Target reached");
                            Intent intent=new Intent(context,Spot.class).setData(android.net.Uri.parse("metal-prices:alert/"+key));
                            PendingIntent pi=PendingIntent.getActivity(context,id,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                            nm.notify(tag,id,new Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(String.format(romanian?java.util.Locale.forLanguageTag("ro-RO"):java.util.Locale.ENGLISH,"%.2f %s/g",q,unit)).setContentIntent(pi).setVisibility(Notification.VISIBILITY_PRIVATE).setOnlyAlertOnce(recovery).setAutoCancel(true).build());
                        }
                        x.put("fired",true);x.remove("pending1112");changed=true;}
                    else if(!met&&(fired||x.optBoolean("pending1112"))){x.put("fired",false);x.remove("pending1112");changed=true;}
                }catch(Exception e){android.util.Log.w("MetalPrices","Alert unavailable",e);}
            }
            if(changed)ledger.write("alerts33",alerts);
        }
    }
}
