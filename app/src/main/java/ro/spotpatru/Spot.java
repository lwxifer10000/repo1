// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.text.InputType;
import android.widget.*;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import org.json.*;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import java.io.*;
import java.util.*;
import java.text.NumberFormat;
import java.text.DateFormat;

public class Spot extends Activity {
    static final String[] codes={"XAU","XAG","XPD","XPT"}, currencies={"RON","EUR","USD"};
    static String[] metalNames119(){return new String[]{metalName54(0),metalName54(1),metalName54(2),metalName54(3)};}
    static final long interval=3600000L;
    EditText grams; TextView countdown; String notice="";
    final Runnable clock=new Runnable(){ public void run(){if(!visible)return; long seconds=Math.max(0,(next-SystemClock.elapsedRealtime()+999)/1000);countdown.setText(busy?"Se verifică prețurile…":String.format(Locale.ROOT,"Următoarea verificare · %02d:%02d",seconds/60,seconds%60));handler.postDelayed(this,250);} }; 
    final Handler handler=new Handler(Looper.getMainLooper());
    final Runnable tick=this::refresh;
    final TextView[] rows=new TextView[4];
    LinearLayout page; TextView status; SharedPreferences prefs;
    String currency, key=""; int provider=0; final String[] keys=new String[QuoteEngine.SOURCE_COUNT]; static final String[] providers={"MetalpriceAPI","Gold API","Metals.Dev","GoldAPI.io","GoldPrice.dev","Ounceprice","XAUS (Au)","OunceHawk"}; boolean visible, busy; long next; int generation;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    TextView text(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setPadding(dp(12),dp(10),dp(12),dp(10));page.addView(v);return v;}
    boolean started1112,resumed1112;
    String alertTarget1127="";
    // Settings remain opt-in. The existing background lock is always immediate.
    final Runnable idle1128=()->{
        if(visible&&this.shield40==null&&prefs.getBoolean("lock40",false)&&prefs.getInt("idle1128",0)>0){
            ensureShield40();closePortfolioTool1125();Ledger.get(this).clearCache();recreate();
        }
    };
    final Runnable hide1130=()->{
        if(visible&&this.tab33==1&&prefs.getInt("hideAfter1130",0)>0){
            closePortfolioTool1125();prefs.edit().putBoolean("hide45",true).apply();recreate();
        }
    };
    void arm1128(){
        handler.removeCallbacks(hide1130);
        if(visible&&prefs!=null&&prefs.getInt("hideAfter1130",0)>0)handler.postDelayed(hide1130,prefs.getInt("hideAfter1130",0)*60000L);
        handler.removeCallbacks(idle1128);
        if(visible&&prefs!=null&&prefs.getBoolean("lock40",false)){
            int minutes=prefs.getInt("idle1128",0);
            if(minutes>0)handler.postDelayed(idle1128,minutes*60000L);
        }
    }
    @Override public void onUserInteraction(){super.onUserInteraction();arm1128();}
    void minutes1128(LinearLayout box,String key,String title,int... choices){
        Button b=button33(box,title,()->{});b.setTag(key);
        String[] names=new String[choices.length];
        for(int i=0;i<names.length;i++)names[i]=choices[i]==0?tr36("Oprit","Off"):choices[i]+" min";
        Runnable update=()->{
            int value=prefs.getInt(key,0);
            b.setText(getString(R.string.interval_1128,title,value==0?names[0]:value+" min"));
        };
        update.run();
        b.setOnClickListener(v->{
            int selected=0;
            for(int i=0;i<choices.length;i++)if(choices[i]==prefs.getInt(key,0))selected=i;
            choose90(title,names,selected,i->{prefs.edit().putInt(key,choices[i]).apply();update.run();arm1128();});
        });
    }
    LinearLayout select1130(String message,JSONObject root,int[] mask){
        LinearLayout form=box1129();label33(form,message,15,API_GRAY1124);
        String[] names={tr36("Portofoliu și documente","Portfolio and documents"),tr36("Alerte","Alerts"),tr36("Setări și date suplimentare","Settings and extra data")};
        for(int i=0;i<3;i++){
            int flag=1<<i;
            if(i==0&&!root.has("hold33")&&!root.has("sales38")&&!root.has("history37")&&!root.has(Ledger.EVENTS1123)||i==1&&!root.has("alerts33")&&!root.has("alerts38")||i==2&&!root.has("settings"))continue;
            CheckBox check=new CheckBox(this);check.setText(names[i]);check.setTextColor(Color.WHITE);check.setChecked(true);
            check.setOnCheckedChangeListener((b,on)->mask[0]=on?mask[0]|flag:mask[0]&~flag);form.addView(check);
        }
        return form;
    }
    void backupTools1128(LinearLayout data,LinearLayout sec){
        toggle1129(data,"archiveSpot1130",tr36("Include istoricul spot în copiile criptate","Include spot history in encrypted backups"));
        toggle1129(data,"archiveSent1130",tr36("Include notificările în copiile criptate","Include notifications in encrypted backups"));
        toggle1129(sec,"confirm1130",tr36("Autentificare la export și ștergere","Authenticate exports and deletion"));
        minutes1128(sec,"hideAfter1130",tr36("Ascunde portofoliul după inactivitate","Hide portfolio after inactivity"),0,1,2,5,10,30);
        choice1129(sec,tr36("Densitatea cardurilor","Card density"),new String[]{tr36("Compact","Compact"),"Standard",tr36("Extins","Expanded")},density1130(),i->{
            prefs.edit().putInt("density1130",i).putBoolean("compact1129",i==0).apply();recreate();
        });
        List<Integer> days=Arrays.asList(0,7,14,30);
        choice1129(data,tr36("Șterge copiile automate verificate după","Delete verified automatic backups after"),new String[]{tr36("Oprit","Off"),"7d","14d","30d"},days.indexOf(prefs.getInt("retain1129",0)),i->prefs.edit().putInt("retain1129",days.get(i)).apply());
        long free=new android.os.StatFs(getFilesDir().getPath()).getAvailableBytes();
        label33(data,tr36("Spațiu intern liber · ","Internal space free · ")+android.text.format.Formatter.formatFileSize(this,free),13,free<104857600L?API_AMBER1124:API_GRAY1124);
        minutes1128(sec,"idle1128",tr36("Blocare după inactivitate în aplicație","In-app idle lock"),0,1,2,5,10,30);
        label33(sec,tr36("Necesită autentificarea activă. Blocarea la ieșire rămâne imediată.",
            "Requires app authentication. Background locking remains immediate."),13,API_GRAY1124);
        button33(data,tr36("Verifică baza de date","Check database integrity"),()->FILE_WORKER1114.execute(()->{
            try{Backup1128.verifyLedger(getApplicationContext());fileToast1114("Baza de date este integră","Database integrity verified");}
            catch(Exception e){fileToast1114("Verificare eșuată. Păstrează copiile anterioare.","Check failed. Keep previous backups.");}
        }));
        for(String operation:new String[]{"import","export","restore"}){
            long date=prefs.getLong(operation+"1129",0);
            if(date>0)label33(data,("restore".equals(operation)?tr36("Restaurare","Restore"):operation.toUpperCase(Locale.ROOT))+" · "+apiDate1124(date),13,API_GRAY1124);
        }
        long size=prefs.getLong("archiveSize1129",0);
        if(size>0)label33(data,tr36("Ultima copie · ","Last archive · ")+android.text.format.Formatter.formatFileSize(this,size),13,API_GRAY1124);
        if(free<Math.max(104857600L,size*2))label33(data,tr36("Spațiu intern redus. Verifică și spațiul din destinația aleasă.","Low internal space. Check the selected destination too."),14,API_AMBER1124);
        long at=prefs.getLong("backupVerified1128",0);
        boolean old=at<=0||QuoteEngine.now()-at>7*Backup1128.DAY;
        label33(data,(at<=0?tr36("Nicio copie verificată","No verified copy"):
            tr36("Ultima copie verificată · ","Last verified backup · ")+apiDate1124(at))+
            (old?tr36("\nRecomandăm o copie nouă.","\nA new backup is recommended."):""),14,old?API_AMBER1124:API_GREEN1124);
        if(prefs.getBoolean("autoFailed1128",false))label33(data,tr36("Backup automat eșuat. Verifică spațiul și accesul la dosar.","Automatic backup failed. Check space and folder access."),14,API_AMBER1124);
        boolean active=prefs.contains(Backup1128.CONFIG);
        button33(data,active?tr36("Oprește backupul automat","Disable automatic backups"):tr36("Configurează backupul zilnic","Set up daily backups"),()->{
            if(active){
                FILE_WORKER1114.execute(()->{
                    Backup1128.disable(getApplicationContext(),prefs);
                    runOnUiThread(()->{if(visible&&!isDestroyed()&&tab33==3)show33(3);});
                });return;
            }
            try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),528);}
            catch(Exception e){toast45(tr36("Selector de dosare indisponibil","Folder picker unavailable"));}
        }).setTag("automatic-1128");
    }
    void setup1128(android.net.Uri folder){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        label33(form,tr36("Copie criptată acum și apoi zilnic, când permite Android. Se păstrează toate copiile. Alege un dosar de încredere. Parola se păstrează criptată pe dispozitiv. Păstreaz-o și separat pentru restaurare.",
            "Encrypted backup now, then daily as Android permits. All copies are retained. Choose a trusted folder. The password is encrypted on this device. Keep it separately for recovery."),15,API_GRAY1124);
        EditText first=backupPasswordField1122(),again=backupPasswordField1122();
        first.setHint(tr36("Minimum 12 caractere","At least 12 characters"));again.setHint(tr36("Repetă parola","Repeat password"));
        form.addView(first);form.addView(again);
        AlertDialog d=new ThemedBuilder(this).setTitle(tr36("Backup zilnic","Daily backup")).setView(scroll37(form))
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,null).show();
        securePassword1114(d);
        d.getButton(-1).setOnClickListener(v->{
            if(first.length()<12||!android.text.TextUtils.equals(first.getText(),again.getText())){
                again.setError(tr36("Introdu aceeași parolă de minimum 12 caractere","Enter matching passwords of at least 12 characters"));return;
            }
            char[] password=passwordChars1114(first);again.setText("");d.dismiss();
            FILE_WORKER1114.execute(()->{
                try{Backup1128.configure(getApplicationContext(),prefs,folder,password);fileToast1114("Copie verificată. Backup zilnic activ.","Verified. Daily backups enabled.");}
                catch(Exception e){fileToast1114("Configurare eșuată. Verifică dosarul și spațiul.","Setup failed. Check the folder and free space.");}
                finally{Arrays.fill(password,'\0');runOnUiThread(()->{if(visible&&!isDestroyed()&&tab33==3)show33(3);});}
            });
        });
    }
    void returns1128(PortfolioViewData data){
        LinearLayout box=section1126(card33(extra33,MetalStyle1127.GOLD),"returns1128",tr36("Randament și obiective","Performance and goals"),false);
        double unrealized=data.metrics.known?data.metrics.value-data.metrics.cost:Double.NaN;
        String unit=portfolio42;
        String[] titles={tr36("Realizat","Realized"),tr36("Nerealizat","Unrealized"),tr36("Total","Combined")};
        double[] values={data.realized,unrealized,data.realized+unrealized};
        for(int i=0;i<3;i++)amount1126(label33(box,titles[i]+" · "+moneyWithRate1116(values[i],data.fx,unit),15,MetalStyle1127.PAPER));
        String rate=Double.isFinite(data.annual)?String.format(Locale.getDefault(),"%+.2f%%",data.annual*100):
            tr36("date incomplete sau fluxuri ambigue","incomplete dates or ambiguous cash flows");
        label33(box,tr36("Randament anualizat în RON","Annualized return in RON")+" · XIRR · "+rate,14,MetalStyle1127.GOLD).setTag("xirr1128");
        if(!data.metrics.fresh)label33(box,tr36("Estimare cu date salvate","Estimate with cached data"),13,API_AMBER1124);
        PortfolioViewData.HistoryGraph graph=data.historyGraph;
        if(graph.costs.length>1){
            int end=graph.costs.length-1;
            label33(box,tr36("Capital de la prima evaluare","Capital since first valuation")+" · "+
                moneyWithRate1116(graph.costs[0],data.fx,unit)+" → "+moneyWithRate1116(graph.costs[end],data.fx,unit),14,API_GRAY1124);
        }
        label33(box,tr36("Poziții deschise · variație față de cost","Open positions · change versus cost"),14,API_GRAY1124);
        for(int i=0;i<codes.length;i++){
            int m=i;Insights1127.Basis basis=data.metrics.basis[m];double grams=basis.grams();
            double change=data.metrics.partKnown[m]?Insights1127.difference(data.metrics.parts[m],basis.capital()):Double.NaN;
            String key="goal1128:"+codes[m];
            String pct=Double.isFinite(change)?String.format(Locale.getDefault()," · %+.2f%%",change):"";
            button33(box,metalName54(m)+" · "+exact1126(grams)+" g"+pct,()->goal1128(key,m)).setTag(key);
            LinearLayout target=new LinearLayout(this);target.setOrientation(LinearLayout.VERTICAL);box.addView(target);
            String raw=prefs.getString(key,"");
            if(!raw.isEmpty())worker119.execute(()->{
                try{
                    double goal=Double.parseDouble(Ledger.open(key,raw));
                    runOnUiThread(()->{
                        if(!visible||tab33!=1||!target.isAttachedToWindow()||!QuoteEngine.positive(goal))return;
                        String title=tr36("Obiectiv · ","Goal · ")+exact1126(goal)+tr36(" g fine"," fine g");
                        label33(target,title,13,API_GRAY1124);
                        progress1127(target,(int)Math.min(1000,1000*grams/goal),MetalStyle1127.GOLD,title,key+":bar");
                    });
                }catch(Exception e){fileToast1114("Obiectiv indisponibil","Goal unavailable");}
            });
        }
        label33(box,tr36("Apasă un metal pentru a seta un obiectiv local în grame fine.","Tap a metal to set a local goal in fine grams."),13,API_GRAY1124);
    }
    void goal1128(String key,int m){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        EditText field=number1127(form,tr36("Obiectiv în grame fine","Goal in fine grams"),"goal-input1128","");
        AlertDialog dialog=new ThemedBuilder(this).setTitle(metalName54(m)).setView(form).setPositiveButton(android.R.string.ok,null)
            .setNegativeButton(android.R.string.cancel,null).setNeutralButton(tr36("Elimină","Remove"),(d,w)->{prefs.edit().remove(key).apply();show33(1);}).show();
        dialog.getButton(-1).setOnClickListener(v->{
            double value=input1127(field);
            if(!QuoteEngine.positive(value)){field.setError(tr36("Cantitate invalidă","Invalid quantity"));return;}
            dialog.dismiss();
            worker119.execute(()->{try{
                prefs.edit().putString(key,Ledger.seal(key,Double.toString(value))).apply();
                runOnUiThread(()->{if(visible&&tab33==1)show33(1);});
            }catch(Exception e){fileToast1114("Salvare eșuată","Save failed");}});
        });
    }
    String ageOf1128(String code,JSONObject root,long now){
        long market=QuoteEngine.marketTime(QuoteEngine.obj(QuoteEngine.obj(root,"metals"),code));
        return age1127(market,now);
    }
    void loading1128(LinearLayout parent,TextView label){
        label.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if(!motion1126())return;
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(true);
        bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(MetalStyle1127.GOLD));
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bar.setVisibility(View.GONE);parent.addView(bar,new LinearLayout.LayoutParams(-1,dp(4)));
        label.setTag(bar);
        label.postDelayed(()->{if(visible&&label.isShown()&&label.getParent()==parent&&!label.hasOnClickListeners())bar.setVisibility(View.VISIBLE);},180);
        label.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){bar.setVisibility(View.GONE);}
        });
    }
    final ArrayList<Runnable> updateAlerts1128=new ArrayList<>();
    Runnable updateSale1128,updateOverview1128;
    TextView checkTime1128;
    void alertTools1128(LinearLayout parent){
        LinearLayout box=section1126(card33(parent,MetalStyle1127.GOLD),"alertTools1128",tr36("Notificări și istoric","Notifications and history"),false);
        schedule1129(box);
        minutes1128(box,"repeat1128",tr36("Repetă la prag","Repeat while met"),0,15,30,60,180,720,1440);
        minutes1128(box,"cooldown1128",tr36("Pauză minimă per alertă","Minimum pause per alert"),0,15,30,60,180,720,1440);
        label33(box,tr36("Intervalele se aplică tuturor alertelor, la prima verificare eligibilă cu preț actual.","Intervals apply to all alerts at the next eligible check with fresh data."),13,API_GRAY1124);
        android.widget.Switch nearest=new android.widget.Switch(this);
        nearest.setText(tr36("Cele mai apropiate praguri primele","Nearest thresholds first"));
        nearest.setChecked(prefs.getBoolean("nearest1128",false));modern46(nearest);box.addView(nearest);
        nearest.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("nearest1128",on).apply();alertPage1114=0;show33(2);});
        checkTime1128=label33(box,"",13,API_GRAY1124);checkLabel1128();
        PowerManager power=getSystemService(PowerManager.class);
        boolean restricted=Build.VERSION.SDK_INT>=28&&getSystemService(ActivityManager.class).isBackgroundRestricted();
        boolean scheduled=getSystemService(android.app.job.JobScheduler.class).getPendingJob(4701)!=null;
        label33(box,(scheduled?tr36("Verificări programate","Checks scheduled"):tr36("Verificări în fundal oprite","Background checks off"))
            +(restricted?tr36(" · restricții Android"," · Android restrictions"):"")
            +(power.isPowerSaveMode()?tr36(" · economisire activă"," · battery saver"):"")
            +(!power.isIgnoringBatteryOptimizations(getPackageName())?tr36(" · optimizare baterie"," · battery optimization"):""),14,restricted||!scheduled?API_AMBER1124:API_GRAY1124);
        button33(box,tr36("Testează notificarea","Test notification"),this::testNotification1128);
        button33(box,tr36("Ultimele notificări","Recent notifications"),()->worker119.execute(()->{
            try{
                JSONArray events=Observations1128.history(prefs);
                StringBuilder list=new StringBuilder();
                for(int i=0;i<events.length();i++){
                    JSONObject e=events.getJSONObject(i);
                    if(filterMetal1129>=0&&filterMetal1129!=e.optInt("m")||filterDays1129>0&&QuoteEngine.now()-e.optLong("at")>86400000L*filterDays1129)continue;
                    list.append(apiDate1124(e.getLong("at"))).append(" · ").append(codes[e.getInt("m")]).append(" · ")
                        .append(money50(e.getDouble("price"),e.getString("unit"))).append("/g");
                    if(e.has("threshold"))list.append(" → ").append(money50(e.optDouble("threshold"),e.optString("unit"))).append(" · ").append(apiSource1124(e.optInt("source",-1)));
                    list.append("\n");
                }
                runOnUiThread(()->{
                    if(visible&&tab33==2&&shield40==null)new ThemedBuilder(this).setTitle(tr36("Istoric local · maximum 100","Local history · up to 100"))
                        .setMessage(list.length()==0?tr36("Nicio notificare","No notifications"):list.toString()).setPositiveButton(android.R.string.ok,null).show();
                });
            }catch(Exception e){fileToast1114("Istoric indisponibil","History unavailable");}
        }));
    }
    void checkLabel1128(){
        if(checkTime1128==null)return;
        long checked=prefs.getLong("lastChecked1128",0);
        checkTime1128.setText(getString(R.string.last_eval_1128,apiDate1124(checked)));
    }
    @android.annotation.SuppressLint("MissingPermission")
    void testNotification1128(){
        if(!AlertEngine.notificationsAvailable(this)){toast45(tr36("Activează notificările în Android","Enable Android notifications"));return;}
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(AlertEngine.CHANNEL,"Metal Prices",NotificationManager.IMPORTANCE_DEFAULT));
        try{nm.notify("test1128",1128,new Notification.Builder(this,AlertEngine.CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Metal Prices").setContentText(tr36("Notificare de test","Test notification")).setTimeoutAfter(30000).build());}
        catch(SecurityException e){toast45(tr36("Notificări blocate","Notifications blocked"));}
    }
    final TextView[] spotInfo1128=new TextView[4];
    final String[] rawDays1129=new String[4];
    final JSONObject[] days1129=new JSONObject[4];
    JSONObject series1129(int m,String unit){
        String raw=prefs.getString(Observations1128.name(codes[m],unit),"{}");
        if(!raw.equals(rawDays1129[m])){rawDays1129[m]=raw;days1129[m]=QuoteEngine.objJson(raw);}
        return days1129[m];
    }
    String spotText1128(int m,JSONObject root,long now){
        StringBuilder text=new StringBuilder();
        try{
            JSONObject days=series1129(m,currency);
            long day=Observations1128.day(now);double high=0,low=Double.POSITIVE_INFINITY;int count=0;
            for(int i=0;i<30;i++){
                JSONObject d=days.optJSONObject(String.valueOf(day-i));if(d==null)continue;
                high=Math.max(high,d.optDouble("high",0));low=Math.min(low,d.optDouble("low",Double.POSITIVE_INFINITY));count++;
                if(i==0&&d.optInt("n")>=2){
                    double delta=d.getDouble("last")-d.getDouble("first");
                    text.append(tr36("Spot observat azi · min/max ","Observed spot today · low/high "))
                        .append(Insights1128.precise(d.getDouble("low"),Locale.getDefault())).append(" / ").append(money50(d.getDouble("high"),currency)).append("/g")
                        .append("\nΔ ").append(delta>0?"+":"").append(money50(delta,currency)).append("/g")
                        .append(String.format(Locale.getDefault()," · %+.2f%%",Insights1127.difference(d.getDouble("last"),d.getDouble("first"))));
                }
            }
            double q=QuoteEngine.snapshot(prefs).price(codes[m],currency,true,now);
            if(count>=2&&QuoteEngine.positive(q)&&high>0)text.append(tr36("\nFață de maximul observat · ","\nFrom observed high · ")).append(count)
                .append(tr36("/30 zile · ","/30 days · ")).append(money50(q-high,currency)).append("/g");
            if(count>=2&&QuoteEngine.positive(q)&&Double.isFinite(low))text.append(tr36("\nFață de minimul observat · ","\nFrom observed low · ")).append(money50(q-low,currency)).append("/g");
            JSONObject market=QuoteEngine.obj(QuoteEngine.obj(root,"metals"),codes[m]);
            double difference=Insights1127.difference(market.optDouble("usd"),Insights1127.median(root,codes[m],now));
            if(QuoteEngine.fresh(market,now)&&Double.isFinite(difference)&&Math.abs(difference)>=5)
                text.append(tr36("\n⚠ Abatere față de mediană ","\n⚠ Deviation from median ")).append(String.format(Locale.getDefault(),"%+.1f%%",difference));
        }catch(JSONException ignored){return "";}
        return text.toString().trim();
    }
    void ages1128(){
        if(tab33==0){
            JSONObject root=QuoteEngine.read(prefs);updateStatus119();
            for(int m=0;m<codes.length;m++)if(price81[m]!=null)caption1127(m,root);
        }else if(tab33==1){
            if(updateOverview1128!=null)updateOverview1128.run();
            if(updateSale1128!=null)updateSale1128.run();
        }else if(tab33==2){
            for(Runnable update:updateAlerts1128)update.run();
            checkLabel1128();
            if(prefs.getBoolean("nearest1128",false)&&!lastAlerts1129.equals(orderKey1129())&&extra33.getParent() instanceof ScrollView){
                scroll1129=((ScrollView)extra33.getParent()).getScrollY();show33(2);
            }
        }else if(tab33==3&&apiPanel1124!=null){
            if(!lastApi1129.equals(prefs.getString(QuoteEngine.CACHE,"")))renderApiDiagnostics1124();
            else{
                JSONObject root=QuoteEngine.read(prefs);
                for(String code:codes){
                    TextView age=apiPanel1124.findViewWithTag("age1129"+code);
                    if(age!=null)age.setText(ageOf1128(code,root,QuoteEngine.now()));
                }
            }
        }
    }
    void choosePoint1128(int m){
        Trend.Series series=Trend.snapshot(currency+codes[m]);
        int first=start86(series);
        if(first<0){toast45(tr36("Istoric insuficient","Insufficient history"));return;}
        String[] points=new String[series.values.length-first];
        for(int i=first;i<series.values.length;i++){
            boolean gap=i>first&&series.dates[i]-series.dates[i-1]>1;
            points[i-first]=(gap?tr36("Pauză · ","Gap · "):"")+java.time.LocalDate.ofEpochDay(series.dates[i])+" · "+money50(series.values[i]/31.1034768,currency)+"/g";
        }
        choose90(tr36("Sesiuni futures","Futures sessions"),points,-1,index->{
            if(Trend.snapshot(currency+codes[m])!=series)return;
            selectedDate1128[m]=series.dates[first+index];
            chartViews119[m].invalidate();toast45(points[index]);
        });
    }
    final long[] selectedDate1128=new long[4];
    final android.graphics.Paint chartPaint1128=new android.graphics.Paint(3);
    final android.graphics.Path line1128=new android.graphics.Path(),area1128=new android.graphics.Path();
    android.graphics.DashPathEffect dash1128;


    int scroll1129;
    String lastAlerts1129="",lastApi1129="";
    String orderKey1129(){
        long now=QuoteEngine.now();QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);
        StringBuilder key=new StringBuilder().append(Observations1128.day(now));
        for(String code:codes)for(String unit:currencies)key.append('/').append(snap.price(code,unit,true,now));
        return key.toString();
    }
    int filterMetal1129=-1,filterDays1129;
    void toggle1129(LinearLayout parent,String key,String text){
        android.widget.Switch sw=new android.widget.Switch(this);
        sw.setText(text);sw.setTag(key);sw.setMinHeight(dp(48));sw.setChecked(prefs.getBoolean(key,false));
        modern46(sw);parent.addView(sw);
        sw.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(key,on).apply());
    }
    Button choice1129(LinearLayout p,String title,String[] names,int index,java.util.function.IntConsumer action){
        int[] pos={Math.max(0,Math.min(index,names.length-1))};
        Button b=button33(p,title+" · "+names[pos[0]]+" ▾",()->{});
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setSingleLine(false);
        b.setOnClickListener(v->choose90(title,names,pos[0],i->{
            pos[0]=i;b.setText(getString(R.string.dropdown_label,getString(R.string.interval_1128,title,names[i])));action.accept(i);
        }));
        return b;
    }
    String[] productNames1129(){
        return new String[]{tr36("Nespecificat","Unspecified"),tr36("Lingouri","Bars"),tr36("Monede","Coins"),tr36("Bijuterii","Jewellery")};
    }
    class Rule1129{
        int mode,repeat,product;
        EditText band;
        JSONObject previous;
        Rule1129(boolean alert,LinearLayout c,EditText first,JSONObject old){
            previous=old==null?new JSONObject():old;
            product=previous.optInt("product1129",0);
            if(!alert){choice1129(c,tr36("Tip produs","Product type"),productNames1129(),product,i->product=i);return;}
            List<Integer> modes=Arrays.asList(0,1,7,30,90,365);
            mode=previous.optInt("range1129",previous.has("percent1129")?1:0);
            if(mode==1)first.setText(String.valueOf(previous.optDouble("percent1129")));
            Runnable update=()->{first.setVisibility(mode>1?View.GONE:View.VISIBLE);
                first.setHint(mode==1?tr36("Variație (%)","Change (%)"):tr36("Prag /g","Target /g"));};
            choice1129(c,tr36("Prag","Trigger"),new String[]{tr36("Fix","Fixed"),tr36("Variație ±%","Change ±%"),"Min / max · 7d","Min / max · 30d","Min / max · 90d","Min / max · 365d"},modes.indexOf(mode),i->{mode=modes.get(i);first.setText("");update.run();});
            if(mode!=0)update.run();
            label33(c,tr36("Procent față de prețul de la creare. Maximele și minimele folosesc zilele anterioare observate.","Percentage from creation price. Highs and lows use previous observed days."),13,API_GRAY1124);
            band=number1127(c,tr36("Marjă de rearmare (%)","Rearm margin (%)"),"band1129",String.valueOf(previous.optDouble("band1129",0)));
            List<Integer> options=Arrays.asList(-1,0,15,30,60,180,720,1440);
            repeat=previous.optInt("repeat1129",-1);
            choice1129(c,tr36("Repetă","Repeat"),new String[]{tr36("Global","Global"),tr36("Oprit","Off"),"15 min","30 min","1 h","3 h","12 h","24 h"},options.indexOf(repeat),i->repeat=options.get(i));
        }
        boolean save(JSONObject row,EditText first,double value)throws Exception{
            double gap=input1127(band);
            if(!(gap>=0&&gap<100)){band.setError("0 ≤ % < 100");return false;}
            row.put("band1129",gap);if(repeat>=0)row.put("repeat1129",repeat);
            if(mode==0)return true;
            String unit=row.getString("unit47");int m=row.getInt("m");
            if(mode==1){
                double base=previous.optInt("m",-1)==m&&unit.equals(previous.optString("unit47"))&&previous.optDouble("percent1129")==value&&previous.optBoolean("above")==row.optBoolean("above")
                    ?previous.optDouble("base1129"):QuoteEngine.price(prefs,codes[m],unit,true);
                if(!QuoteEngine.positive(base)){first.setError(tr36("Lipsește prețul actual","Fresh quote required"));return false;}
                row.put("base1129",base).put("percent1129",value);
            }else row.put("range1129",mode);
            double target=target50(row);
            if(!QuoteEngine.positive(target)){Toast.makeText(Spot.this,tr36("Prag invalid sau istoric insuficient","Invalid threshold or insufficient history"),Toast.LENGTH_LONG).show();return false;}
            row.put("v",target);return true;
        }
    }
    void schedule1129(LinearLayout box){
        String[] times=new String[25];times[0]=tr36("Oprit","Off");
        for(int i=1;i<=24;i++)times[i]=String.format(Locale.ROOT,"%02d:00",i-1);
        for(String key:new String[]{"quietStart1129","quietEnd1129"})
            choice1129(box,key.startsWith("quietStart")?tr36("Liniște de la","Quiet from"):tr36("Până la","Until"),times,prefs.getInt(key,-1)+1,i->prefs.edit().putInt(key,i-1).apply());
        toggle1129(box,"secret1129",tr36("Ascunde notificările pe ecranul blocat","Hide notifications on lock screen"));
        choice1129(box,tr36("Istoric","History"),new String[]{tr36("Toate","All"),"Au","Ag","Pd","Pt"},filterMetal1129+1,i->filterMetal1129=i-1);
        List<Integer> days=Arrays.asList(0,1,7,30,90);
        choice1129(box,tr36("Perioadă","Period"),new String[]{tr36("Tot","All"),"24 h","7d","30d","90d"},days.indexOf(filterDays1129),i->filterDays1129=days.get(i));
        long error=prefs.getLong("alertFailure1129",0);
        if(error>0)label33(box,tr36("Ultima eroare de notificare · ","Last delivery failure · ")+apiDate1124(error),13,API_AMBER1124);
    }
    void windows1129(LinearLayout parent,JSONObject root,int source,long rev){
        if(source==7)label33(parent,"OunceHawk.com · CC BY 4.0 · USD/oz → /g\nhttps://ouncehawk.com/sheets/",12,API_GRAY1124);
        JSONObject stats=QuoteEngine.obj(ProviderDiagnostics1124.state(root,source),"window1129");
        if(stats.optLong("rev",-1)!=rev)return;
        StringBuilder text=new StringBuilder(tr36("Răspunsuri cu prețuri","Responses with quotes"));
        for(int h:new int[]{24,168,720}){
            long[] sum=Policy1129.stats(stats,h,QuoteEngine.now());
            text.append("\n").append(h==24?"24 h":h/24+"d").append("   ").append(sum[1]).append(" / ").append(sum[0]);
            if(sum[3]>0)text.append("   ·   ").append(sum[2]/sum[3]).append(" ms");
        }
        long now=QuoteEngine.now();
        long calls=Policy1129.requests(stats,now-30L*86400000);
        long week=Policy1129.requests(stats,now-7L*86400000);
        text.append(tr36("\nCereri HTTP · 30z ","\nHTTP requests · 30d ")).append(calls).append(tr36(" · estimare la ritmul ultimelor 7z "," · projected at 7d pace ")).append(Math.round(week*30d/7));
        for(String code:codes){
            JSONObject q=ProviderDiagnostics1124.quote(root,source,code);
            if(!QuoteEngine.fresh(q,now))continue;
            text.append("\n").append(code).append("   ").append(Math.round(Policy1129.score(ProviderDiagnostics1124.state(root,source),q,now))).append("/100");
            for(int j=0;j<providers.length;j++){
                if(j==source)continue;
                JSONObject other=ProviderDiagnostics1124.quote(root,j,code);
                if(QuoteEngine.fresh(other,now)&&Math.abs(QuoteEngine.marketTime(q)-QuoteEngine.marketTime(other))<=900000&&Math.abs(Insights1127.difference(q.optDouble("usd"),other.optDouble("usd")))>=3){
                    text.append(tr36(" · diferență ≥ 3% față de "," · ≥ 3% from ")).append(apiSource1124(j));break;
                }
            }
        }
        JSONObject last=ProviderDiagnostics1124.attempt(root,source,rev);
        if(last.optLong("left1129",-1)>=0&&last.optLong("limit1129")>0&&last.optLong("left1129")<=last.optLong("limit1129")*.1)
            label33(parent,tr36("Atenție · cel mult 10% din limită disponibilă","Warning · 10% of quota or less remains"),14,API_AMBER1124);
        if(last.optLong("left1129",-1)>=0)text.append(tr36("\nCereri rămase ","\nRemaining requests ")).append(last.optLong("left1129"));
        if(last.optLong("limit1129",-1)>=0)text.append(" / ").append(last.optLong("limit1129"));
        amount1126(label33(parent,text.toString(),13,API_GRAY1124));
        if(stats.optInt("fail")>=3)label33(parent,tr36("Eșecuri consecutive · verifică accesul și limita","Repeated failures · check access and quota"),13,API_AMBER1124);
    }
    String diff1129(JSONObject root)throws Exception{
        Ledger ledger=Ledger.get(this);StringBuilder out=new StringBuilder(tr36("Local → copie","Local → backup"));
        String[] names={tr36("Portofoliu","Holdings"),tr36("Alerte","Alerts"),tr36("Vânzări","Sales")};
        int i=0;
        synchronized(ledger){for(String key:new String[]{"hold33","alerts33","sales38"}){
            JSONArray arr=root.optJSONArray(key);
            if(arr!=null)out.append("\n").append(names[i]).append("   ").append(ledger.visible(key).length()).append(" → ").append(arr.length());
            i++;
        }}
        return out.append("\n").toString();
    }


    LinearLayout box1129(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),dp(10),dp(20),dp(16));return box;
    }
    AlertDialog dialog1129(String title,LinearLayout box){
        return track1129(new ThemedBuilder(this).setTitle(title).setView(scroll37(box)).setNegativeButton(android.R.string.cancel,null).show());
    }
    AlertDialog track1129(AlertDialog dialog){
        if(tab33==1){
            portfolioToolDialog1125=dialog;
            dialog.setOnDismissListener(d->{if(portfolioToolDialog1125==dialog)portfolioToolDialog1125=null;});
        }
        return dialog;
    }

    android.graphics.Bitmap image1130;
    void guard1130(Runnable action){
        if(!prefs.getBoolean("confirm1130",false))action.run();
        else authenticate40(()->{if(!isFinishing()&&!isDestroyed()&&shield40==null)action.run();},()->toast45(tr36("Operațiune anulată","Cancelled")));
    }
    void png1130(Plot1129 plot){
        guard1130(()->{
            if(plot.getWidth()==0||plot.values.isEmpty())return;
            int w=plot.getWidth(),h=plot.getHeight();
            image1130=android.graphics.Bitmap.createBitmap(w,h+dp(74),android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas c=new android.graphics.Canvas(image1130);c.drawColor(Color.BLACK);
            plot.draw(c);android.graphics.Paint pen=new android.graphics.Paint(3);pen.setTextSize(dp(12));pen.setColor(MetalStyle1127.GOLD);
            c.drawText("Metal Prices · "+plot.title,8,h+dp(18),pen);
            c.drawText(plot.label.getText().toString().split("\n")[0],8,h+dp(39),pen);
            c.drawText("OunceHawk.com · CC BY 4.0",8,h+dp(59),pen);
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/png").addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_TITLE,"Metal-Prices.png");startActivityForResult(i,530);
        });
    }
    void writeChart1130(int result,Intent data){
        android.graphics.Bitmap image=image1130;image1130=null;
        if(image==null||result!=RESULT_OK||data==null||data.getData()==null)return;
        FILE_WORKER1114.execute(()->{
            try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
                if(out==null||!image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                fileToast1114("Grafic salvat","Chart saved");
            }catch(Exception e){fileToast1114("Export PNG eșuat","PNG export failed");}
            finally{image.recycle();}
        });
    }
    void spot1129(int m){
        LinearLayout box=box1129();
        Plot1129 plot=new Plot1129(this,box);
        TextView info=label33(box,"",14,API_GRAY1124);
        int[] range={30},metal={m},mean={0};
        int[] periods={1,7,30,90,365};
        long today=Observations1128.day(QuoteEngine.now());long[] end={today};
        String unit=currency;
        JSONObject[] maps=new JSONObject[4];
        for(int i=0;i<4;i++)maps[i]=series1129(i,unit);
        String[] names={"Au","Ag","Pd","Pt","Au / Ag",tr36("Comparație %","Compare %"),tr36("Portofoliu TWR %","Portfolio TWR %")};
        Analytics1130[] portfolio={null};
        Runnable draw=()->{
            plot.values.clear();plot.average.clear();plot.comparison.clear();plot.trades.clear();plot.basis=Double.NaN;
            int n=range[0],k=metal[0];Series1130 data=new Series1130(maps,end[0],n);
            plot.title=names[k]+" · "+(k<4?unit+"/g":n+"d");
            StringBuilder desc=new StringBuilder();
            if(k<5){
                plot.values.putAll(k==4?data.ratio:data.lines.get(k));
                if(k==4&&n==1)desc.append(tr36("Perechi la cel mult 5 minute distanță\n","Pairs within 5 minutes\n"));
                if(n>1&&mean[0]>0)plot.average.putAll(Analytics1130.mean(plot.values,mean[0]));
                if(!plot.values.isEmpty()){
                    double low=k==4?Collections.min(plot.values.values()):data.low[k],high=Collections.max(plot.values.values());
                    if(k<4)for(long d=end[0]-n+1;d<=end[0];d++)high=Math.max(high,QuoteEngine.obj(maps[k],Long.toString(d)).optDouble("high",0));
                    desc.append(n==1?tr36("Observații ","Observations "):tr36("Zile observate ","Observed days ")).append(plot.values.size());
                    desc.append("\nMin ").append(Insights1128.precise(low,Locale.getDefault())).append("  ·  Max ").append(Insights1128.precise(high,Locale.getDefault()));
                    desc.append(tr36("\nFață de minim ","\nFrom low ")).append(pct1130(Insights1127.difference(plot.values.lastEntry().getValue(),low)));
                    if(plot.values.size()>1)desc.append("  ·  Δ ").append(pct1130(Insights1127.difference(plot.values.lastEntry().getValue(),plot.values.firstEntry().getValue())));
                }
                if(k<4&&portfolio[0]!=null){
                    Analytics1130 a=portfolio[0];double fx=a.rates[Arrays.asList(currencies).indexOf(unit)];
                    plot.basis=a.metrics.basis[k].average()*fx;
                    if(Double.isFinite(plot.basis))desc.append(tr36("\nMov · cost mediu ","\nPurple · average cost ")).append(money50(plot.basis,unit));
                    plot.trades.putAll(a.byMetal.get(k));
                    desc.append(tr36("\nVerde · achiziții   Roșu · vânzări","\nGreen · purchases   Red · sales"));
                }
                if(n>1&&mean[0]>0)desc.append(plot.average.isEmpty()?tr36("\nZile consecutive insuficiente pentru medie","\nNot enough consecutive days for average"):"\nMA "+mean[0]+"d");
            }else{
                if(k==6&&portfolio[0]!=null){
                    TreeMap<Long,Double> values=new TreeMap<>();
                    for(Map.Entry<Long,Double> entry:portfolio[0].comparison.entrySet()){
                        long d=Observations1128.day(entry.getKey());
                        if(d>end[0]||d<=end[0]-n)continue;
                        values.put(n==1?entry.getKey():java.time.LocalDate.ofEpochDay(d).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),entry.getValue());
                    }
                    data.lines.add(values);
                }
                plot.legend=new String[]{"Au","Ag","Pd","Pt","TWR"};
                if(k==5||data.lines.size()==5&&!data.lines.get(4).isEmpty())plot.comparison.addAll(Series1130.normalize(data.lines,data.tolerance));
                for(int i=0;i<plot.comparison.size();i++){
                    TreeMap<Long,Double> line=plot.comparison.get(i);plot.values.putAll(line);
                    desc.append(plot.legend[i]).append("   ").append(line.size()>1?pct1130(line.lastEntry().getValue()):"—").append("   ·   ").append(line.size()).append(n==1?"\n":"d\n");
                }
                if(plot.values.isEmpty())desc.append(tr36("Fără referință comună","No shared baseline"));
                else desc.append(tr36("Referință comună · ","Shared baseline · ")).append(apiDate1124(plot.values.firstKey()));
            }
            plot.render(k>=4?"":" "+unit+"/g",n==1?10800000L:46*3600000L);
            info.setText(desc);
        };
        choice1129(box,tr36("Serie","Series"),names,m,i->{metal[0]=i;draw.run();});
        choice1129(box,tr36("Perioadă","Range"),new String[]{"1d","7d","30d","90d","365d"},2,i->{range[0]=periods[i];end[0]=today;draw.run();});
        choice1129(box,tr36("Medie mobilă","Moving average"),new String[]{"—","7d","30d","90d"},0,i->{mean[0]=new int[]{0,7,30,90}[i];draw.run();});
        button33(box,tr36("Interval personalizat","Custom date range"),()->{
            LinearLayout form=box1129();EditText start=new EditText(this),finish=new EditText(this);
            start.setText(java.time.LocalDate.ofEpochDay(end[0]-range[0]+1).toString());finish.setText(java.time.LocalDate.ofEpochDay(end[0]).toString());form.addView(start);form.addView(finish);
            AlertDialog dialog=new ThemedBuilder(this).setTitle("YYYY-MM-DD").setView(form).setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null).show();
            dialog.getButton(-1).setOnClickListener(v->{try{
                long a=java.time.LocalDate.parse(start.getText()).toEpochDay(),b=java.time.LocalDate.parse(finish.getText()).toEpochDay();
                if(b>today||a> b||a<today-364)throw new IllegalArgumentException();
                end[0]=b;range[0]=(int)(b-a+1);dialog.dismiss();draw.run();
            }catch(Exception e){start.setError(tr36("Alege din ultimele 365 zile","Choose within the last 365 days"));}});
        });
        draw.run();AlertDialog chart=dialog1129(tr36("Spot local · fără futures","Local spot · excludes futures"),box);
        if(!prefs.getBoolean("hide45",false))button33(box,tr36("Adaugă datele portofoliului","Overlay portfolio data"),()->{
            portfolioWorker1112.execute(()->{try{
                Analytics1130 result=Analytics1130.load(Ledger.get(this),prefs);
                runOnUiThread(()->{if(chart.isShowing()&&visible&&shield40==null&&!prefs.getBoolean("hide45",false)){portfolio[0]=result;draw.run();}});
            }catch(Exception e){fileToast1114("Portofoliu indisponibil","Portfolio unavailable");}});
        });
    }
    String pct1130(double n){return Double.isFinite(n)?String.format(Locale.getDefault(),"%+.2f%%",n):"—";}

    void analysis1129(PortfolioViewData data){
        Finance1129 a=data.analysis;if(a==null)return;
        LinearLayout body=section1126(card33(extra33,MetalStyle1127.GOLD),"study1129",tr36("Randament și simulări","Returns and simulations"),false);
        amount1126(label33(body,Double.isFinite(a.twr)?String.format(Locale.getDefault(),"TWR   %+.2f%%   ·   %s",a.twr,apiDate1124(a.since)):tr36("TWR · sunt necesare evaluări consecutive","TWR · consecutive valuations needed"),15,MetalStyle1127.GOLD));
        if(data.metrics.known){
            StringBuilder scenarios=new StringBuilder(tr36("Scădere spot · valoare / rezultat","Spot drop · value / gain"));
            for(int drop:new int[]{5,10,20,30}){
                double v=data.metrics.value*(100-drop)/100;
                scenarios.append("\n−").append(drop).append("%   ").append(money50(v,"RON")).append(" / ").append(money50(v-data.metrics.cost,"RON"));
            }
            amount1126(label33(body,scenarios.toString(),14,API_GRAY1124));
        }
        button33(body,tr36("Analiza investițiilor","Investment analysis"),this::review1130).setTag("investment1130");
        button33(body,tr36("Oferte favorite","Favourite offers"),()->favourites1130(data.metrics));
        button33(body,tr36("Anulează ultima modificare","Undo last portfolio change"),this::undo1130);
        button33(body,tr36("Compară oferte și simulează achiziția","Compare offers and simulate purchase"),()->offer1129(data.metrics)).setTag("offers1129");
        button33(body,tr36("Alocare și cost mediu","Allocation and average cost"),()->{
            LinearLayout box=box1129();
            String[] types=productNames1129();
            for(int i=0;i<4;i++)group1129(box,types[i],a.kinds[i],data.metrics.cost);
            for(Map.Entry<String,Finance1129.Group> e:a.purities.entrySet())group1129(box,e.getKey(),e.getValue(),data.metrics.cost);
            dialog1129(tr36("Pondere din cost · cost/g fin","Cost share · cost/fine g"),box);
        });
        button33(body,tr36("Profit net · inclusiv vânzări","Net gain · including sales"),()->{
            LinearLayout box=box1129();Plot1129 graph=new Plot1129(this,box);
            PortfolioViewData.HistoryGraph h=data.historyGraph;
            for(int i=0;i<h.times.length;i++)if(Double.isFinite(h.values[i]-h.costs[i]+a.realized[i]))graph.values.put(h.times[i],h.values[i]-h.costs[i]+a.realized[i]);
            graph.render(" RON",Long.MAX_VALUE);dialog1129(tr36("Valoare − cost + profit realizat","Value − cost + realised gain"),box);
        });
        button33(body,tr36("Jurnal tranzacții","Transaction log"),this::journal1129);
    }
    void group1129(LinearLayout box,String title,Finance1129.Group group,double total){
        if(group.count==0)return;
        String share=total>0?String.format(Locale.getDefault(),"   %.2f%%",100*group.cost.doubleValue()/total):"";
        amount1126(label33(box,title+share+"\n"+money50(group.average(),"RON")+"/g   ·   "+money50(group.value,"RON"),15,MetalStyle1127.GOLD));
    }

    EditText text1130(LinearLayout box,String hint,String value){
        EditText field=new EditText(this);field.setSingleLine(true);field.setTextColor(Color.WHITE);
        field.setHint(hint);field.setText(value);field.setMinHeight(dp(48));field.setSaveEnabled(false);box.addView(field);return field;
    }
    void offer1129(PortfolioMetrics metrics){offer1130(metrics,new JSONObject());}
    void offer1130(PortfolioMetrics metrics,JSONObject initial){
        LinearLayout box=box1129();int[] m={Math.max(0,Math.min(3,initial.optInt("m",0)))};
        choice1129(box,tr36("Metal","Metal"),metalNames119(),m[0],i->m[0]=i);
        int[] unit={Math.max(0,Arrays.asList(currencies).indexOf(initial.optString("unit",portfolio42)))};
        choice1129(box,tr36("Monedă","Currency"),currencies,unit[0],i->unit[0]=i);
        EditText shop=text1130(box,tr36("Magazin","Store"),initial.optString("shop"));
        EditText url=text1130(box,tr36("Link produs (opțional)","Product URL (optional)"),initial.optString("url"));
        String[] prompts={tr36("Greutate brută (g)","Gross weight (g)"),tr36("Puritate (‰)","Purity (‰)"),tr36("Preț","Price"),tr36("Transport","Shipping"),tr36("Alte costuri","Other costs"),tr36("Răscumpărare /g fin (0 = necunoscut)","Dealer bid /fine g (0 = unknown)"),tr36("Comision vânzare (%)","Sale fee (%)"),tr36("Pietre și alte materiale (g)","Stones and other materials (g)"),tr36("Discount dorit (%)","Target discount (%)")};
        EditText[] fields=new EditText[prompts.length];
        JSONArray saved=initial.optJSONArray("inputs");
        for(int i=0;i<fields.length;i++)fields[i]=number1127(box,prompts[i],"offer1129-"+i,saved!=null&&saved.length()>i?exact1126(saved.optDouble(i)):i==1?"1000":i<3?"":"0");
        ArrayList<JSONObject> offers=new ArrayList<>();
        int[] sort={0};choice1129(box,tr36("Clasament","Ranking"),new String[]{tr36("Cost /g fin","Cost /fine g"),tr36("Profit net","Net gain")},0,i->sort[0]=i);
        Button calc=button33(box,tr36("Calculează și compară","Calculate and compare"),()->{});
        TextView output=label33(box,"",15,MetalStyle1127.GOLD);output.setFontFeatureSettings("tnum");output.setTag("results1130");
        Button favorite=button33(box,tr36("Salvează la favorite","Save to favourites"),()->{});
        Button transfer=button33(box,tr36("Pregătește achiziția","Prepare purchase"),()->{});
        AlertDialog[] holder={null};
        if(initial.has("id"))button33(box,tr36("Elimină din favorite","Remove favourite"),()->guard1130(()->worker119.execute(()->{
            try{Archive1130.store(prefs,initial,true);runOnUiThread(()->holder[0].dismiss());}catch(Exception e){fileToast1114("Eroare","Error");}
        })));
        for(Button action:new Button[]{calc,favorite,transfer})action.setOnClickListener(v->{
            try{
                double[] n=new double[fields.length];JSONArray inputs=new JSONArray();
                for(int i=0;i<n.length;i++){n[i]=input1127(fields[i]);if(!(n[i]>=0&&Double.isFinite(n[i])))throw new IllegalArgumentException();inputs.put(n[i]);}
                if(n[8]>100)throw new IllegalArgumentException();
                String u=currencies[unit[0]],store=shop.getText().toString().trim(),link=url.getText().toString().trim();
                if(store.length()>160||link.length()>2048)throw new IllegalArgumentException();
                int k=m[0];double held=metrics.basis[k].grams(),weight=MoneyMath.subtract(n[0],n[7]);
                QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);long now=QuoteEngine.now();
                double fx=QuoteEngine.ronFx(snap,u);
                if(!"RON".equals(u)&&(!snap.fxFresh(u,now)||!snap.fxFresh("RON",now)))fx=Double.NaN;
                double spot=snap.price(codes[k],u,true,now);
                Finance1129.Offer o=new Finance1129.Offer(k,weight,n[1],n[2],n[3],n[4],n[5],n[6],spot,held,metrics.basis[k].capital()*fx);
                JSONObject item=new JSONObject().put("m",k).put("shop",store).put("url",link).put("inputs",inputs).put("unit",u).put("cost",o.unit).put("id",initial.optString("id",UUID.randomUUID().toString()));
                if(Double.isFinite(o.profit))item.put("net",o.profit);
                if(action==favorite){
                    worker119.execute(()->{try{Archive1130.store(prefs,item,false);fileToast1114("Ofertă salvată","Offer saved");}catch(Exception e){fileToast1114("Salvare eșuată · maximum 200","Save failed · maximum 200");}});return;
                }
                if(action==transfer){
                    JSONObject row=new JSONObject().put("m",k).put("g",weight).put("p",n[1]).put("costUnit61",u).put("costOriginal61",o.total)
                        .put("shop",store).put("name",link).put("date",java.time.LocalDate.now().toString());
                    holder[0].dismiss();edit36Row(false,row);return;
                }
                for(int i=offers.size()-1;i>=0;i--){
                    JSONObject prior=offers.get(i);
                    if(prior.optInt("m")==k&&prior.optString("unit").equals(u)&&prior.optString("shop").equals(store)&&prior.optString("url").equals(link)&&prior.optString("inputs").equals(inputs.toString()))offers.remove(i);
                }
                if(offers.size()>=50)offers.remove(0);offers.add(item);
                StringBuilder out=new StringBuilder(codes[k]+"   "+Insights1128.precise(o.fine,Locale.getDefault())+" g   ·   "+money50(o.total,u));
                out.append("\nSpot   ").append(money50(o.spotValue,u)).append(Double.isFinite(o.premium)?"   "+pct1130(o.premium):"");
                double maximum=Analytics1130.maximum(spot,o.fine,n[8],n[3],n[4]);
                out.append(tr36("\nPreț maxim înainte de taxe   ","\nMax price before costs   ")).append(maximum<0?tr36("Imposibil","Unattainable"):money50(maximum,u));
                out.append(tr36("\nÎncasare netă / rezultat   ","\nNet proceeds / gain   ")).append(money50(o.net,u)).append(" / ").append(money50(o.profit,u));
                out.append(tr36("\nPrag rentabilitate   ","\nBreak-even   ")).append(money50(o.breakEven,u)).append("/g");
                out.append(tr36("\nCost mediu nou   ","\nNew average cost   ")).append(money50(o.average,u)).append("/g");
                if(n[5]>0)out.append(tr36("\nDeținere curentă la dealer   ","\nCurrent holding at dealer bid   ")).append(money50(held*n[5]*(1-n[6]/100),u));
                out.append(tr36("\nOferte în sesiune · ","\nSession offers · ")).append(u);
                ArrayList<JSONObject> sorted=new ArrayList<>(offers);sorted.sort(Comparator.comparingDouble(a->sort[0]==0?a.optDouble("cost"):-a.optDouble("net")));
                for(JSONObject a:sorted)if(a.optInt("m")==k&&u.equals(a.optString("unit")))out.append("\n#").append(offers.indexOf(a)+1).append(" ").append(a.optString("shop")).append("   ").append(money50(a.optDouble("cost"),u)).append("/g   ·   ").append(money50(a.optDouble("net"),u));
                output.setText(out);
            }catch(Exception e){output.setText(tr36("Verifică valorile, puritatea, greutatea și comisionul.","Check inputs, purity, weight and fee."));}
        });
        holder[0]=dialog1129(tr36("Simulare achiziție","Purchase simulation"),box);
    }
    void favourites1130(PortfolioMetrics metrics){
        worker119.execute(()->{try{
            JSONArray list=Archive1130.offers(prefs);String[] labels=new String[list.length()];
            for(int i=0;i<labels.length;i++){
                JSONObject r=list.getJSONObject(i);
                labels[i]=codes[r.getInt("m")]+"  "+r.optString("shop")+"  "+money50(r.optDouble("cost"),r.optString("unit"))+"/g";
            }
            runOnUiThread(()->{
                if(!visible||tab33!=1||shield40!=null||prefs.getBoolean("hide45",false))return;
                if(labels.length==0){toast45(tr36("Nicio ofertă salvată","No saved offers"));return;}
                track1129(new ThemedBuilder(this).setTitle(tr36("Oferte favorite","Favourite offers")).setItems(labels,(d,i)->offer1130(metrics,list.optJSONObject(i))).show());
            });
        }catch(Exception e){fileToast1114("Oferte indisponibile","Offers unavailable");}});
    }


    void review1130(){
        long view=portfolioGeneration1112;
        portfolioWorker1112.execute(()->{
            try{
                Analytics1130 a=Analytics1130.load(Ledger.get(this),prefs);
                runOnUiThread(()->{
                    if(!visible||view!=portfolioGeneration1112||shield40!=null||tab33!=1||prefs.getBoolean("hide45",false)||portfolioToolDialog1125!=null)return;
                    LinearLayout box=box1129();
                    label33(box,tr36("Profit ajustat pentru achiziții și vânzări","Profit adjusted for purchases and sales"),17,MetalStyle1127.GOLD);
                    for(int i=0;i<4;i++)amount1126(label33(box,Analytics1130.PERIODS[i]+"d   ·   "+money50(a.profit[i],"RON"),15,Color.WHITE));
                    label33(box,tr36("— indică o evaluare lipsă la începutul perioadei sau o tranzacție fără preț.","— indicates a missing opening valuation or an unpriced trade."),13,API_GRAY1124);
                    button33(box,tr36("Capital investit și valoare","Capital and market value"),()->{
                        LinearLayout panel=box1129();Plot1129 chart=new Plot1129(this,panel);
                        chart.values.putAll(a.valuation);chart.comparison.add(a.valuation);chart.comparison.add(a.capital);
                        chart.legend=new String[]{tr36("Valoare","Value"),tr36("Capital","Capital")};chart.title=tr36("Valoare și capital · RON","Value and capital · RON");
                        chart.render(" RON",Long.MAX_VALUE);
                        new ThemedBuilder(this).setTitle(chart.title).setView(scroll37(panel)).setPositiveButton(android.R.string.ok,null).show();
                    });
                    TextView total=amount1126(label33(box,"",18,MetalStyle1127.GOLD));
                    TextView[] labels=new TextView[4];
                    Runnable refresh=()->{
                        double sum=0;
                        for(int m=0;m<4;m++){
                            JSONObject x=a.settings[m];Insights1127.Basis basis=a.metrics.basis[m];
                            double spread=x.optDouble("spread",0),fee=x.optDouble("fee",0);
                            double bid=a.metrics.prices[m]*(1-spread/100);
                            double net=a.metrics.held[m]?basis.net(bid,fee):0;
                            sum+=net;
                            String unit=x.optString("unit","RON");int index=Arrays.asList(currencies).indexOf(unit);
                            double goal=x.optDouble("goal",0);
                            String line="TWR  "+pct1130(a.returnsByMetal[m])+"   ·   XIRR  "+pct1130(a.annual[m]*100)
                                +tr36("\nLichidare estimată   ","\nEstimated liquidation   ")+money50(net,"RON")
                                +tr36("\nPrag net   ","\nNet break-even   ")+money50(Analytics1130.minimum(basis.capital(),basis.grams(),fee,spread),"RON")+"/g"
                                +tr36("\nDiscount / comision   ","\nDiscount / fee   ")+exact1126(spread)+"% / "+exact1126(fee)+"%";
                            if(goal>0&&index>=0)line+=tr36("\nObiectiv   ","\nGoal   ")+money50(goal,unit)+"   "+pct1130(net*a.rates[index]*100/goal);
                            labels[m].setText(line);
                        }
                        total.setText(tr36("Lichidare totală estimată   ","Estimated total liquidation   ")+money50(sum,"RON")
                                +(a.metrics.fresh?"":tr36("\nVerifică vechimea cotațiilor","\nCheck quote age")));
                    };
                    for(int m=0;m<4;m++){
                        int k=m;button33(box,metalName54(m)+"   ⚙",()->assumptions1130(a,k,refresh));
                        labels[m]=amount1126(label33(box,"",14,Color.WHITE));
                    }
                    refresh.run();
                    label33(box,tr36("Top 10 · rezultat pe lot","Top 10 · gain per lot"),18,MetalStyle1127.GOLD);
                    int n=1;
                    for(JSONObject row:a.top)amount1126(label33(box,(n++)+".  "+codes[row.optInt("m")]+"  "+row.optString("name")+"  "+row.optString("date")+"\n"+money50(Analytics1130.gain(row,a.metrics),"RON"),15,Color.WHITE));
                    dialog1129(tr36("Analiza investițiilor","Investment analysis"),box);
                });
            }catch(Exception e){fileToast1114("Analiză indisponibilă","Analysis unavailable");}
        });
    }
    void assumptions1130(Analytics1130 a,int m,Runnable refresh){
        JSONObject old=a.settings[m];LinearLayout form=box1129();
        EditText spread=number1127(form,tr36("Discount dealer față de spot (%)","Dealer discount to spot (%)"),"spread1130",exact1126(old.optDouble("spread",0)));
        EditText fee=number1127(form,tr36("Comision de vânzare (%)","Sale fee (%)"),"fee1130",exact1126(old.optDouble("fee",0)));
        EditText goal=number1127(form,tr36("Obiectiv net (0 dezactivează)","Net goal (0 disables)"),"goal1130",exact1126(old.optDouble("goal",0)));
        int[] unit={Math.max(0,Arrays.asList(currencies).indexOf(old.optString("unit","RON")))};
        choice1129(form,tr36("Monedă","Currency"),currencies,unit[0],i->unit[0]=i);
        AlertDialog d=new ThemedBuilder(this).setTitle(metalName54(m)).setView(scroll37(form)).setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null).show();
        d.getButton(-1).setOnClickListener(v->{
            double s=input1127(spread),f=input1127(fee),g=input1127(goal);
            if(!(s>=0&&s<100&&f>=0&&f<100&&g>=0&&Double.isFinite(g))){toast45(tr36("Valori invalide","Invalid values"));return;}
            String key="assumptions1130:"+codes[m],currencyCode=currencies[unit[0]];v.setEnabled(false);
            worker119.execute(()->{try{
                JSONObject x=new JSONObject().put("spread",s).put("fee",f).put("unit",currencyCode).put("goal",g);
                prefs.edit().putString(key,Ledger.seal(key,x.toString())).apply();
                runOnUiThread(()->{if(d.isShowing()){a.settings[m]=x;refresh.run();d.dismiss();}});
            }catch(Exception e){runOnUiThread(()->v.setEnabled(true));fileToast1114("Salvare eșuată","Save failed");}});
        });
    }
    void history1130(JSONObject row){
        JSONArray changes=row.optJSONArray("changes1130");if(changes==null)return;
        ArrayList<String> entries=new ArrayList<>();
        for(int i=changes.length()-1;i>=0;i--){
            JSONObject old=changes.optJSONObject(i);if(old==null)continue;
            entries.add(apiDate1124(old.optLong("changed"))+"   ·   "+old.optString("name")+"\n"+old.optString("g")+" g   ·   "+old.optString("p")+"‰   ·   "+money50(old.optDouble("cost"),"RON")
                +"\n"+old.optString("date")+"   "+old.optString("shop")+"   "+old.optString("maker")+"   "+old.optString("serial"));
        }
        track1129(new ThemedBuilder(this).setTitle(tr36("Valori înainte de modificare","Previous values")).setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,entries),null).setNegativeButton(android.R.string.cancel,null).show());
    }
    void undo1130(){
        guard1130(()->new ThemedBuilder(this).setTitle(tr36("Anulezi ultima modificare a portofoliului?","Undo the last portfolio change?"))
          .setMessage(tr36("Se revine la deținerile, vânzările și istoricul de dinaintea operațiunii. Această revenire nu poate fi anulată.","Restore holdings, sales and history from before that change. This rollback cannot be reversed."))
          .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->commit1113(()->Ledger.get(this).undo1130(),()->show33(1),()->toast45(tr36("Nu există o versiune disponibilă","No rollback available")))).show());
    }

    void journal1129(){
        long view=portfolioGeneration1112;
        worker119.execute(()->{
            try{
                ArrayList<String> entries=new ArrayList<>();
                for(JSONArray group:LedgerActions.reportSnapshot(Ledger.get(this)))for(int i=0;i<group.length();i++){
                    JSONObject r=group.getJSONObject(i);int k=r.optInt("m",-1);if(k<0||k>=4)continue;
                    String metal="   "+codes[k]+"   ";
                    entries.add(r.optString("date","—")+metal+tr36("Cumpărare ","Purchase ")+money50(r.optDouble("cost"),"RON"));
                    if(r.optLong("sold")>0)entries.add(java.time.LocalDate.ofEpochDay(Observations1128.day(r.optLong("sold")))+metal+tr36("Vânzare ","Sale ")+money50(r.optDouble("sale"),"RON"));
                }
                entries.sort(Collections.reverseOrder());
                runOnUiThread(()->{
                    if(!visible||tab33!=1||shield40!=null||prefs.getBoolean("hide45",false))return;
                    if(view==portfolioGeneration1112&&portfolioToolDialog1125==null)track1129(new ThemedBuilder(this).setTitle(tr36("Jurnal · loturi","Journal · lots")).setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,entries),null).setNegativeButton(android.R.string.cancel,null).show());
                });
            }catch(Exception e){fileToast1114("Jurnal indisponibil","Journal unavailable");}
        });
    }


    void readAlert1127(Intent intent){
        if(intent==null||intent.getData()==null)return;
        String link=intent.getDataString(), prefix="metal-prices:alert/";
        if(link.startsWith(prefix)&&link.length()<=prefix.length()+128)
            alertTarget1127=link.substring(prefix.length());
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        readAlert1127(intent);
        routeAlert1127();
    }
    boolean routeAlert1127(){
        if(alertTarget1127.isEmpty()||!visible||nav33==null||shield40!=null||isFinishing()||isDestroyed())return false;
        show33(2);
        return true;
    }
    void focusAlert1127(LinearLayout card,Button heading,LinearLayout content){
        if(content.getVisibility()!=View.VISIBLE){
            content.setVisibility(View.VISIBLE);heading.setSelected(true);
            heading.setCompoundDrawables(heading.getCompoundDrawables()[0],null,chevron118(true),null);
            if(Build.VERSION.SDK_INT>=30)heading.setStateDescription(getString(R.string.portfolio_expanded_1118));
        }
        card.post(()->{
            if(!card.isAttachedToWindow()||shield40!=null||tab33!=2)return;
            android.graphics.Rect r=new android.graphics.Rect(0,0,heading.getWidth(),heading.getHeight());
            heading.requestRectangleOnScreen(r,true);
            heading.requestFocus();
            card.setBackground(frame84(0xFF211E18,0xFFE8D6B5,14));
        });
    }

    void analysis1127(PortfolioViewData data){
        if(data.holdingCount==0)return;
        LinearLayout box=section1126(card33(extra33,0xFFE8D6B5),"analysis1127",
                tr36("Cost mediu și simulare de vânzare","Average cost and sale simulator"),false);
        label33(box,tr36("Toate deținerile deschise, pe gram de metal fin. Simularea nu înregistrează o vânzare.",
                "All open positions, per fine gram. Simulating does not record a sale."),13,0xFFBBBBBB);
        for(int i=0;i<codes.length;i++){
            if(!data.metrics.held[i])continue;
            final int m=i;
            Insights1127.Basis basis=data.metrics.basis[m];
            String avg=moneyWithRate1116(basis.average(),data.fx,portfolio42);
            Button button=button33(box,metalName54(m)+" · "+avg+tr36("/g fin","/fine g"),()->salePreview1127(data,m));
            button.setTag("simulate-1127-"+codes[m]);
            button.setCompoundDrawables(metalBadge1120(m,28),null,null,null);
            button.setCompoundDrawablePadding(dp(8));
            button.setEnabled(QuoteEngine.positive(data.fx)&&Double.isFinite(basis.average()));
        }
        if(!QuoteEngine.positive(data.fx))label33(box,tr36("Curs indisponibil. Selectează RON.","FX unavailable. Select RON."),14,API_AMBER1124);
    }
    EditText number1127(LinearLayout box,String prompt,String tag,String initial){
        label33(box,prompt,13,0xFFE8D6B5);
        EditText field=new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        field.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789.,"));
        field.setRawInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        field.setSingleLine(true);field.setMinHeight(dp(48));field.setTextColor(Color.WHITE);
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(20)});
        field.setTag(tag);field.setContentDescription(prompt);field.setText(initial);
        field.setSelectAllOnFocus(true);field.setFontFeatureSettings("tnum");box.addView(field);
        return field;
    }
    double input1127(EditText field){
        try{return Double.parseDouble(field.getText().toString().trim().replace(',','.'));}
        catch(NumberFormatException e){return Double.NaN;}
    }
    void salePreview1127(PortfolioViewData data,int m){
        if(!visible||tab33!=1||shield40!=null||prefs.getBoolean("hide45",false)||portfolioToolDialog1125!=null)return;
        Insights1127.Basis basis=data.metrics.basis[m];
        String unit=portfolio42;
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(8),dp(18),dp(12));
        double fx=basis.fxEffect(data.currencyFx), pnl=data.metrics.parts[m]-basis.capital();
        double mark=data.metrics.prices[m]*data.fx;
        amount1126(label33(box,exact1126(basis.grams())+tr36(" g fine · cost "," fine g · cost ")+moneyWithRate1116(basis.capital(),data.fx,unit),15,Color.WHITE));
        if(!data.metrics.partFresh[m]||!QuoteEngine.snapshot(prefs).fxFresh(unit,QuoteEngine.now()))label33(box,tr36("Cotație sau curs vechi ori indisponibil.","Quote or FX stale or unavailable."),13,API_AMBER1124);
        if(data.metrics.partKnown[m]&&Double.isFinite(fx)){
            amount1126(label33(box,tr36("La cotația de referință\nEfect valutar: ","At reference price\nFX effect: ")+moneyWithRate1116(fx,data.fx,unit)
                +tr36("\nEfect metal: ","\nMetal effect: ")+moneyWithRate1116(pnl-fx,data.fx,unit),15,0xFFE8D6B5));
            label33(box,tr36("Efectul valutar recalculează costul inițial în RON la cursul curent al monedei de achiziție. Restul include variația metalului și primele plătite.",
                "FX revalues the original purchase currency into RON at the current rate. The remainder includes metal price changes and purchase premiums."),12,0xFFBBBBBB);
        }else label33(box,tr36("Date insuficiente pentru separarea efectului valutar.","Insufficient data for FX attribution."),13,API_AMBER1124);
        EditText bid=number1127(box,tr36("Preț de răscumpărare · ","Buyback price · ")+unit+tr36("/g fin","/fine g"),"bid-1127",QuoteEngine.positive(mark)?java.math.BigDecimal.valueOf(mark).setScale(6,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.',java.text.DecimalFormatSymbols.getInstance().getDecimalSeparator()):"");
        EditText fee=number1127(box,tr36("Comision (%)","Fee (%)"),"fee-1127","0");
        EditText quantity=number1127(box,tr36("Cantitate · g fine","Quantity · fine g"),"grams1128",java.math.BigDecimal.valueOf(basis.grams()).stripTrailingZeros().toPlainString());
        EditText fixedFee=number1127(box,tr36("Comision fix · ","Fixed fee · ")+unit,"fixed1128","0");
        Button latest=button33(box,"",()->{});latest.setVisibility(View.GONE);
        double[] reference={mark};
        updateSale1128=()->{
            double value=QuoteEngine.price(prefs,codes[m],unit,true);
            boolean valid=QuoteEngine.positive(value);
            latest.setEnabled(valid);
            latest.setVisibility(valid&&Double.compare(value,reference[0])==0?View.GONE:View.VISIBLE);
            latest.setText(valid?tr36("Folosește prețul actual · ","Use latest price · ")+money50(value,unit):tr36("Preț actual indisponibil","Current price unavailable"));
        };
        latest.setOnClickListener(v->{
            double value=QuoteEngine.price(prefs,codes[m],unit,true);
            if(!QuoteEngine.positive(value))return;
            reference[0]=value;bid.setText(java.math.BigDecimal.valueOf(value).setScale(6,java.math.RoundingMode.HALF_UP).toPlainString());
            latest.setVisibility(View.GONE);
        });
        TextView result=label33(box,"",16,Color.WHITE);result.setTag("net-1127");result.setFontFeatureSettings("tnum");
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Runnable compute=()->{
            result.setBackground(null);result.setPadding(dp(10),dp(10),dp(10),dp(10));result.setTextColor(API_AMBER1124);
            double price=input1127(bid),percent=input1127(fee),grams=input1127(quantity),fixed=input1127(fixedFee);
            if(!QuoteEngine.positive(grams)||grams>basis.grams()||!Double.isFinite(fixed)||fixed<0){
                result.setText(tr36("Verifică gramele disponibile și comisionul fix.","Check available grams and fixed fee."));return;
            }
            double net=Insights1128.net(grams,price,percent,fixed);
            if(!Double.isFinite(net)){
                result.setTextColor(API_AMBER1124);
                result.setText(!QuoteEngine.positive(price)?tr36("Introdu un preț pozitiv.","Enter a positive price."):tr36("Comisionul trebuie să fie între 0 și sub 100%.","Fee must be at least 0 and below 100%."));return;
            }
            double gain;
            try{gain=Insights1128.profit(grams,basis.grams(),MoneyMath.multiply(basis.capital(),data.fx),net);}
            catch(ArithmeticException ex){result.setText(tr36("Valoare prea mare.","Value out of range."));return;}
            int accent=gain>=0?MetalStyle1127.UP:MetalStyle1127.DOWN;
            result.setTextColor(accent);result.setBackground(frame84(0xFF101010,accent,18));
            result.setText(units1126(tr36("Încasare netă: ","Net proceeds: ")+moneyWithRate1116(net,1,unit)
                +tr36("\nProfit / pierdere: ","\nProfit / loss: ")+moneyWithRate1116(gain,1,unit)
                +tr36("\nPrag de rentabilitate: ","\nBreak-even bid: ")+moneyWithRate1116((basis.average()*data.fx+fixed/grams)/(1-percent/100),1,unit)+tr36("/g fin","/fine g")));
        };
        android.text.TextWatcher watcher=new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable e){compute.run();}
        };
        updateSale1128.run();
        bid.addTextChangedListener(watcher);fee.addTextChangedListener(watcher);compute.run();
        quantity.addTextChangedListener(watcher);fixedFee.addTextChangedListener(watcher);
        label33(box,tr36("Cost mediu proporțional, înainte de taxe. Prețul inițial este orientativ. Cursul este fixat la deschidere.","Proportional average cost before taxes. Initial bid is indicative. FX is fixed at opening."),12,0xFFBBBBBB);
        AlertDialog dialog=new ThemedBuilder(this).setTitle(tr36("Simulare · ","Simulation · ")+metalName54(m)).setView(scroll37(box)).setNegativeButton(tr36("Închide","Close"),null).create();
        portfolioToolDialog1125=dialog;
        dialog.setOnDismissListener(d->{if(portfolioToolDialog1125==dialog){portfolioToolDialog1125=null;updateSale1128=null;}});
        dialog.show();decorateDialog(dialog);
    }
    String age1127(long timestamp,long now){
        if(timestamp<=0||timestamp>now+300000)return tr36("oră necunoscută","unknown time");
        long seconds=Math.max(0,now-timestamp)/1000;
        return seconds<60?seconds+" s":seconds<3600?seconds/60+" min":
                (seconds>=86400?seconds/86400+tr36(" z "," d "):"")+(seconds/3600)%24+" h "+seconds/60%60+" min";
    }
    void stats1127(LinearLayout parent,JSONObject root,int source,long rev){
        windows1129(parent,root,source,rev);
        JSONObject stats=ProviderDiagnostics1124.state(root,source).optJSONObject("stats1127");
        if(stats==null||stats.optLong("revision",-1)!=rev||stats.optLong("count")<1)return;
        long count=stats.optLong("count"),usable=stats.optLong("usable"),timed=stats.optLong("timed");
        String text=tr36("Verificări locale cu date: ","Local checks with data: ")+usable+"/"+count
                +String.format(Locale.getDefault()," (%.1f%%)",100.0*usable/count);
        if(timed>0)text+=tr36(" · medie "," · mean ")+Math.round((double)stats.optLong("ms")/timed)+" ms";
        label33(parent,text,12,API_GRAY1124).setTag("stats-1127-"+source);
        progress1127(parent,(int)Math.round(1000d*usable/count),usable==count?MetalStyle1127.UP:API_AMBER1124,text,"api-success-"+source);
    }
    void fxNote1127(LinearLayout parent,QuoteEngine.Snapshot snap,String unit){
        if(!currency.equals(unit))label33(parent,tr36("Curs indisponibil pentru ","Missing exchange rate for ")+currency+
                tr36(". Prețurile de aici sunt în USD.",". Prices here are in USD."),13,API_AMBER1124).setTag("fallback-1127");
        else if(!"USD".equals(unit))label33(parent,QuoteEngine.fxStatus1122(prefs,unit,"ro".equals(Locale.getDefault().getLanguage())),12,
                snap.fxFresh(unit,QuoteEngine.now())?API_GRAY1124:API_AMBER1124);
    }
    void comparison1127(LinearLayout item,JSONObject q,JSONObject active,double median,long now){
        if(!QuoteEngine.fresh(q,now))return;
        double price=q.optDouble("usd");
        if(QuoteEngine.fresh(active,now)&&q.optInt("source")!=active.optInt("source")){
            double delta=Insights1127.difference(price,active.optDouble("usd"));
            if(Double.isFinite(delta))label33(item,tr36("Față de sursa activă: ","Against active source: ")+String.format(Locale.getDefault(),"%+.2f%%",delta),13,API_GRAY1124);
        }
        double deviation=Insights1127.difference(price,median);
        if(Double.isFinite(deviation)&&Math.abs(deviation)>=5)
            label33(item,tr36("Verifică prețul · abatere față de mediană ","Check price · deviation from median ")+String.format(Locale.getDefault(),"%+.2f%%",deviation),13,API_AMBER1124);
    }
    JSONObject renderRoot1127;
    final Trend.Series[] renderedSeries1127=new Trend.Series[4];
    final String[] renderedCurrency1127=new String[4];
    final Runnable ageTick1127=new Runnable(){
        @Override public void run(){
            if(!visible||isDestroyed()||isFinishing())return;
            if(shield40==null){
                ages1128();
            }
            handler.postDelayed(this,60000);
        }
    };
    void scheduleAges1127(){
        handler.removeCallbacks(ageTick1127);
        if(visible)handler.postDelayed(ageTick1127,60000);
    }
    final Button[] sourceSummary1127=new Button[4];
    final double[] lastPrice1127={Double.NaN,Double.NaN,Double.NaN,Double.NaN};
    final String[] priceCurrency1127=new String[4];
    final android.animation.ValueAnimator[] priceMotion1127=new android.animation.ValueAnimator[4];
    void stopPriceMotion1127(){
        for(int i=0;i<codes.length;i++){
            if(priceMotion1127[i]!=null){priceMotion1127[i].cancel();priceMotion1127[i]=null;}
            if(price81[i]!=null)price81[i].setTextColor(rows[i].getCurrentTextColor());
        }
    }
    void priceLabel1127(int m){
        TextView label=price81[m];
        double previous=lastPrice1127[m], price=QuoteEngine.price(prefs,codes[m],currency,false);
        boolean comparable=currency.equals(priceCurrency1127[m])&&QuoteEngine.positive(previous)&&QuoteEngine.positive(price);
        priceCurrency1127[m]=currency;lastPrice1127[m]=price;
        String text=units1126(QuoteEngine.positive(price)?Insights1128.precise(price,Locale.getDefault())+" "+currency+"/g":"—");
        if(text.contentEquals(label.getText()))return;
        if(priceMotion1127[m]!=null)priceMotion1127[m].cancel();
        int neutral=rows[m].getCurrentTextColor();
        label.setTextColor(neutral);label.setText(text);
        if(!comparable||price==previous||!visible||!label.isShown()||!motion1126()||shield40!=null)return;
        android.animation.ValueAnimator flash=android.animation.ValueAnimator.ofArgb(price>previous?MetalStyle1127.UP:MetalStyle1127.DOWN,neutral);
        priceMotion1127[m]=flash;
        flash.setDuration(250);flash.addUpdateListener(a->label.setTextColor((Integer)a.getAnimatedValue()));flash.start();
    }
    void unfold1127(View body,boolean open){
        body.animate().cancel();body.setAlpha(1);body.setTranslationY(0);
        body.setVisibility(open?View.VISIBLE:View.GONE);
        if(open&&body.isShown()&&motion1126()){
            body.setAlpha(.45f);body.setTranslationY(-dp(4));
            body.animate().alpha(1).translationY(0).setDuration(200).start();
        }
    }
    void quoteDisclosure1127(LinearLayout tile,int index,int m,TextView details){
        Button toggle=new Button(this);
        toggle.setTag("quote-source-toggle-"+codes[m]);sourceSummary1127[m]=toggle;
        toggle.setTextSize(13);toggle.setAllCaps(false);toggle.setTextColor(0xFFCBC5BB);
        toggle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);toggle.setBackground(frame84(0x16111111,0x00000000,12));
        toggle.setMinimumHeight(dp(48));toggle.setMinHeight(dp(48));toggle.setPadding(dp(4),0,dp(6),0);
        toggle.setCompoundDrawablePadding(dp(8));
        tile.addView(toggle,index,new LinearLayout.LayoutParams(-1,-2));
        String key="quoteSourceOpen1127:"+m;
        boolean open=prefs.getBoolean(key,false);
        details.setVisibility(open?View.VISIBLE:View.GONE);
        updateDisclosure1127(toggle,open);
        toggle.setOnClickListener(v->{
            boolean next=details.getVisibility()!=View.VISIBLE;haptic1126(v);
            updateDisclosure1127(toggle,next);unfold1127(details,next);
            prefs.edit().putBoolean(key,next).apply();
        });
    }
    void updateDisclosure1127(Button toggle,boolean open){
        toggle.setSelected(open);toggle.setCompoundDrawables(null,null,chevron118(open),null);
        if(Build.VERSION.SDK_INT>=30)toggle.setStateDescription(getString(open?R.string.portfolio_expanded_1118:R.string.portfolio_collapsed_1118));
    }
    void sourceLine1127(int m,JSONObject root,long stamp){
        Button toggle=sourceSummary1127[m];if(toggle==null)return;
        JSONObject quote=QuoteEngine.obj(QuoteEngine.obj(root,"metals"),codes[m]);
        int index=quote.optInt("source",-1);long now=QuoteEngine.now();
        boolean fx=QuoteEngine.snapshot(prefs).fxFresh(currency,now);
        boolean daily=index==QuoteEngine.DAILY_SOURCE, fresh=QuoteEngine.fresh(quote,now);
        String state=daily?(Insights1127.dailyOld(stamp,now)?tr36("Zilnic · vechi","Daily · old"):tr36("Zilnic","Daily")):
                fresh?tr36("Actual","Fresh"):tr36("Salvat / vechi","Cached / stale");
        String text=QuoteEngine.positive(quote.optDouble("usd"))?apiSource1124(index)+" · "+state+" · "+age1127(stamp,now):
                QuoteEngine.positive(lastPrice1127[m])?tr36("Date migrate · sursă necunoscută","Migrated · unknown source"):tr36("Cotație indisponibilă","Quote unavailable");
        if(quote.optInt("delayMinutes1123")>0)text+=tr36(" · întârziere "," · delay ")+quote.optInt("delayMinutes1123")+" min";
        if(!fx)text+=tr36(" · verifică cursul"," · check FX");
        if(index>=0&&index!=provider&&fresh)text+=quote.optBoolean("ranked1129")?tr36(" · selecție automată după calitate"," · automatic quality selection"):tr36(" · sursă de rezervă"," · fallback");
        if(!text.contentEquals(toggle.getText()))toggle.setText(text);
        TextView info=spotInfo1128[m];
        if(info!=null){
            String detail=spotText1128(m,root,now);
            if(m==0&&next>SystemClock.elapsedRealtime()){
                long due=now+Math.max(0,next-SystemClock.elapsedRealtime());
                detail+=(detail.isEmpty()?"":"\n")+tr36("Următoarea verificare estimată · ","Next check expected · ")+java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(new Date(due));
            }
            if(!detail.contentEquals(info.getText()))info.setText(detail);
            info.setVisibility(detail.isEmpty()?View.GONE:View.VISIBLE);
        }
        toggle.setTextColor(fresh&&fx?0xFFBDBDBD:API_AMBER1124);
    }
    void progress1127(LinearLayout parent,int progress,int color,String description,String tag){
        android.widget.ProgressBar bar=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        android.graphics.drawable.GradientDrawable track=frame84(0xFF343434,0x00000000,6);
        android.graphics.drawable.ClipDrawable fill=new android.graphics.drawable.ClipDrawable(
                frame84(color,0x00000000,6),Gravity.START,android.graphics.drawable.ClipDrawable.HORIZONTAL);
        android.graphics.drawable.LayerDrawable layers=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{track,fill});
        layers.setId(0,android.R.id.background);layers.setId(1,android.R.id.progress);
        bar.setProgressDrawable(layers);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF343434));
        bar.setPadding(0,0,0,0);bar.setMax(1000);bar.setProgress(Math.min(1000,Math.max(0,progress)));
        bar.setTag(tag);bar.setContentDescription(description);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(6));lp.setMargins(dp(6),dp(6),dp(6),dp(6));parent.addView(bar,lp);
    }
    void alertProgress1127(LinearLayout c,int m,JSONObject record,double q,double target,boolean above,int color){
        if(!QuoteEngine.positive(q)||!QuoteEngine.positive(target)){
            label33(c,tr36("Progres indisponibil","Progress unavailable"),13,API_AMBER1124);return;
        }
        long now=QuoteEngine.now();QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);
        boolean current=AlertEngine.targetFresh(record,snap,now)&&QuoteEngine.positive(snap.price(codes[m],unit50(record),true,now));
        boolean hit=AlertEngine.hit(above,q,target);
        int level=hit?1000:Math.min(999,(int)Math.round(1000*(above?q/target:target/q)));
        double remaining=Math.abs(target-q)/q*100;
        String gap=money50(Math.abs(q-target),unit50(record))+tr36("/g până la prag","/g to target");
        if(Double.isFinite(remaining))gap+=" · "+Insights1128.precise(remaining,Locale.getDefault())+"%";
        String note=hit?(current?tr36("Prag atins","Target reached"):tr36("Prag neverificat","Target unverified")):gap;
        if(!current)note=tr36("Date salvate · ","Cached data · ")+note;
        int tint=!current?API_AMBER1124:hit?MetalStyle1127.UP:color;
        progress1127(c,level,tint,note,"alert-progress-"+record.optString("id119"));
        TextView detail=label33(c,note,13,tint);detail.setPadding(dp(6),dp(2),dp(6),dp(4));detail.setFontFeatureSettings("tnum");
    }
    public void onCreate(Bundle b){super.onCreate(b);if(b==null)readAlert1127(getIntent());else alertTarget1127=b.getString("alertTarget1127","");prefs=getSharedPreferences("quotes",MODE_PRIVATE);if(b!=null){portfolioFilterMetal1122=Math.max(-1,Math.min(3,b.getInt("portfolioFilterMetal1122",-1)));portfolioSearch1122=b.getString("portfolioSearch1122","");attachmentHolding119=b.getString("attachment1114","");year45=b.getInt("year1114",year45);restoreTab1114=Math.max(0,Math.min(3,b.getInt("tab1114",0)));holdingPage1111=Math.max(0,b.getInt("holdingPage1114"));salesPage1111=Math.max(0,b.getInt("salesPage1114"));alertPage1114=Math.max(0,b.getInt("alertPage1114"));historyRange1117=Math.max(0,Math.min(3,b.getInt("historyRange1117",1)));selectedMetal1117=b.getInt("selectedMetal1117",-1);expandedMetal1119=Math.max(-1,Math.min(3,b.getInt("expandedMetal1119",-1)));purityPage1119=Math.max(0,b.getInt("purityPage1119"));portfolioPanel1118=restoreTab1114==1?Math.max(0,Math.min(2,b.getInt("portfolioPanel1118"))):0;portfolioOverviewScroll1118=Math.max(0,b.getInt("portfolioOverviewScroll1118"));portfolioDetailScroll1118=Math.max(0,b.getInt("portfolioDetailScroll1118"));}
        privacy38();TextView loading=new TextView(this);loading.setText(tr36("Se încarcă…","Loading…"));loading.setTextColor(0xFFE8D6B5);loading.setGravity(android.view.Gravity.CENTER);loading.setBackgroundColor(Color.BLACK);setContentView(loading);
        worker119.execute(()->{
            try{Ledger.get(this).migrate();QuoteEngine.migrate(prefs);
                String initialUnit=prefs.getString("currency","RON");
                for(String code:codes)Trend.load(prefs,initialUnit+code);
                QuoteEngine.snapshot(prefs);
                for(int i=0;i<keys.length;i++)keys[i]=KeyVault.read(prefs,i);}
            catch(Exception e){android.util.Log.e("MetalPrices","Migration unavailable",e);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Metal Prices").setMessage(tr36("Datele nu pot fi deblocate. Datele originale nu au fost șterse.","Data could not be unlocked. Original data was not deleted.")).setPositiveButton("OK",(d,w)->finish()).setOnCancelListener(d->finish()).show();});return;}
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;initialize1112();if(started1112){privacy38();schedule47();gate40();}if(resumed1112)resumeReady1112();else if(prefs.getBoolean("lock40",false))ensureShield40();});
            cleanup119();AttachmentProvider.sweep(getApplicationContext(),QuoteEngine.now());
        });
    }
    private void initialize1112(){
        currency=prefs.getString("currency","RON");provider=Math.max(0,Math.min(QuoteEngine.SOURCE_COUNT-1,prefs.getInt("provider",0)));ScrollView scroll=new ScrollView(this){float y,x;boolean armed;public boolean dispatchTouchEvent(android.view.MotionEvent e){int a=e.getActionMasked();if(a==android.view.MotionEvent.ACTION_DOWN){armed=!canScrollVertically(-1);y=e.getY();x=e.getX();}if(a==android.view.MotionEvent.ACTION_CANCEL||a==android.view.MotionEvent.ACTION_POINTER_DOWN)armed=false;if(a==android.view.MotionEvent.ACTION_UP && armed && !canScrollVertically(-1) && e.getY()-y>dp(76) && e.getY()-y>2*Math.abs(e.getX()-x)){armed=false;android.view.MotionEvent cancel=android.view.MotionEvent.obtain(e);cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();if(!busy){reset();}Toast.makeText(Spot.this,tr36("Se verifică prețurile spot…","Checking spot prices…"),Toast.LENGTH_SHORT).show();return true;}return super.dispatchTouchEvent(e);}};page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(12),dp(16),dp(12),dp(16));scroll.setBackgroundColor(Color.BLACK);getWindow().setStatusBarColor(Color.BLACK);getWindow().setNavigationBarColor(Color.BLACK);scroll.addView(page);setContentView(scroll);SafeInsets.install(getWindow(),findViewById(android.R.id.content));
        TextView flash=text("⚡  M E T A L   P R I C E S",18);flash.setTextColor(0xFFE8D6B5);flash.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);Button c=new Button(this);page.addView(c);c.setText(currency);c.setOnClickListener(v->new ThemedBuilder(this).setTitle((java.util.Locale.getDefault().getLanguage().equals("ro")?"Monedă":"Currency")).setItems(currencies,(d,i)->{currency=currencies[i];prefs.edit().putString("currency",currency).apply();c.setText(currency);draw(notice);refreshHistory113();}).show());
        Button source=new Button(this);source44=source;source.setText(providers[provider]);page.addView(source);LinearLayout root=page; LinearLayout calculator=new LinearLayout(this);calculator.setOrientation(LinearLayout.VERTICAL);android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setColor(0xFF100E0B);frame.setCornerRadius(dp(16));frame.setStroke(dp(1),0xFFE8D6B5);calculator.setBackground(frame);LinearLayout.LayoutParams calcParams=new LinearLayout.LayoutParams(-1,-2);calcParams.setMargins(dp(4),dp(8),dp(4),dp(8));root.addView(calculator,calcParams);page=calculator;grams=new EditText(this);grams.setSingleLine(true);grams.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789,."));grams.setRawInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);grams.setHint((java.util.Locale.getDefault().getLanguage().equals("ro")?"Cantitatea în grame":"Weight in grams"));grams.setText("");grams.setBackgroundColor(Color.TRANSPARENT);grams.setPadding(dp(16),dp(16),dp(16),dp(16));grams.setSelectAllOnFocus(true);page.addView(grams);page=root;countdown=text("",16);countdown.setTextColor(0xFFFFCF66);
        for(int i=0;i<4;i++){rows[i]=text("",22);rows[i].setTextColor(Color.WHITE);android.graphics.drawable.GradientDrawable panel=new android.graphics.drawable.GradientDrawable();panel.setColor(0xFF171A20);panel.setCornerRadius(dp(24));int[] accents={0xFFE8D6B5,0xFFCBD9E3,0xFFB4DBCB,0xFFCABDE3};panel.setStroke(dp(1),0xFF343638);rows[i].setBackground(panel);rows[i].setLineSpacing(dp(2),1f);rows[i].setTextColor(accents[i]);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(4),dp(8),dp(4),dp(8));rows[i].setLayoutParams(lp);}status=text("",14);Button auth=new Button(this);page.addView(auth, page.indexOfChild(source)+1);auth.setVisibility(android.view.View.GONE);auth.setText((java.util.Locale.getDefault().getLanguage().equals("ro")?"Configurează cheia sursei":"Configure source key"));auth.setOnClickListener(v->{EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);e.setSaveEnabled(false);e.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);AlertDialog keyDialog=new ThemedBuilder(this).setTitle(tr36("Cheie API (stocare securizată)","API key (secure storage)")).setView(e).setPositiveButton(tr36("Aplică","Apply"),(d,w)->{String entered=e.getText().toString().trim();e.setText("");if(KeyVault.save(prefs,provider,entered)){keys[provider]=entered;reset();}else toast45(tr36("Cheia nu a putut fi salvată","Key storage failed"));}).setNegativeButton((java.util.Locale.getDefault().getLanguage().equals("ro")?"Anulează":"Cancel"),null).show();securePassword1114(keyDialog);});
        text((java.util.Locale.getDefault().getLanguage().equals("ro")?"Istoric":"History"),26).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);for(int i=0;i<4;i++){final int metal=i;rows[i].setClickable(true);rows[i].setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF),null,new android.graphics.drawable.ColorDrawable(Color.WHITE)));rows[i].setOnClickListener(v->{showMetalHistory(metal);});}source.setOnClickListener(v->new ThemedBuilder(this).setTitle((java.util.Locale.getDefault().getLanguage().equals("ro")?"Sursă cotații":"Quote source")).setItems(providers,(d,i)->{provider=i;prefs.edit().putInt("provider",i).apply();source.setText(providers[i]);if(i==1||i>=4)reset();else new ThemedBuilder(this).setTitle(providers[i]).setItems(new String[]{(java.util.Locale.getDefault().getLanguage().equals("ro")?"Configurează cheia API":"Configure API key"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Folosește cheia existentă":"Use existing key")},(dd,k)->{if(k==0)auth.performClick();else reset();}).show();}).show());styleButtons(page);
 countdown.setVisibility(android.view.View.GONE);
 if(rows[0]!=null&&rows[0].getParent() instanceof LinearLayout){
 LinearLayout parent=(LinearLayout)rows[0].getParent();Button currency31=null;
 for(int k=0;k<parent.getChildCount();k++){android.view.View child=parent.getChildAt(k);if(child instanceof Button&&child!=source){String label=((Button)child).getText().toString();if(label.contains(currency)&&!label.contains("API")){currency31=(Button)child;break;}}}
 if(currency31!=null&&source.getParent()==parent){
 int index=parent.indexOfChild(currency31);parent.removeView(currency31);parent.removeView(source);
 LinearLayout selectors31=new LinearLayout(this);parent.addView(selectors31,Math.min(index,parent.getChildCount()));
 selectors31.setBackground(frame84(0xFF101010,0xFF39332A,18));selectors31.setGravity(android.view.Gravity.CENTER_VERTICAL);selectors31.setPadding(dp(6),0,dp(6),0);
 boolean selectorStack=adaptive1126();selectors31.setOrientation(selectorStack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
 for(Button choice:new Button[]{currency31,source}){
  LinearLayout.LayoutParams lp31=new LinearLayout.LayoutParams(selectorStack?-1:0,-2,selectorStack?0:1);lp31.setMargins(dp(3),dp(3),dp(3),dp(3));selectors31.addView(choice,lp31);
  choice.setSingleLine(false);choice.setAllCaps(false);choice.setTextSize(13);choice.setMinWidth(0);choice.setMinimumWidth(0);choice.setMinHeight(dp(48));choice.setMinimumHeight(dp(48));choice.setPadding(dp(8),dp(5),dp(8),dp(5));choice.setGravity(Gravity.CENTER);choice.setCompoundDrawables(icon84(choice==source),null,null,null);choice.setCompoundDrawablePadding(dp(6));actionStyle1126(choice,false,false,true);
 }

 LinearLayout status31=new LinearLayout(this);status31.setGravity(android.view.Gravity.CENTER_VERTICAL);parent.addView(status31,parent.indexOfChild(selectors31)+1);
 TextView state31=new TextView(this);stateStatus119=state31;state31.setTextSize(12);status31.addView(state31,new LinearLayout.LayoutParams(0,-2,1));state31.setGravity(android.view.Gravity.CENTER_VERTICAL);
 TextView time31=new TextView(this);timeStatus119=time31;time31.setTextSize(12);time31.setTextColor(0xFFAAAAAA);status31.addView(time31);
 Button refresh31=new Button(this);refresh31.setText("↻");refresh31.setTextColor(0xFFE8D6B5);refresh31.setTextSize(23);refresh31.setPadding(0,0,0,0);refresh31.setBackgroundColor(Color.TRANSPARENT);status31.addView(refresh31,new LinearLayout.LayoutParams(dp(48),dp(48)));refresh31.setContentDescription((java.util.Locale.getDefault().getLanguage().equals("ro")?"Actualizează cotațiile":"Refresh quotes"));refresh31.setOnClickListener(v->reset());
 }
 if(calculator.getParent()==parent){parent.removeView(calculator);parent.addView(calculator,parent.indexOfChild(rows[0]),calcParams);}
 calculator.setPadding(dp(16),dp(16),dp(16),dp(16));
 calculator.removeAllViews();
 TextView heading32=new TextView(this);heading32.setText(tr36("Calculator metale prețioase","Precious metals calculator"));heading32.setCompoundDrawables(icon85(true),null,null,null);heading32.setCompoundDrawablePadding(dp(6));heading32.setTextSize(23);heading32.setTextColor(0xFFE8D6B5);heading32.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);calculator.addView(heading32);
 TextView hint32=new TextView(this);hint32.setText((java.util.Locale.getDefault().getLanguage().equals("ro")?"Metal · Greutate în grame":"Metal · Weight in grams"));hint32.setTextColor(0xFFAAAAAA);hint32.setTextSize(15);hint32.setPadding(0,dp(18),0,dp(12));calculator.addView(hint32);
 if(grams.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)grams.getParent()).removeView(grams);
 android.graphics.drawable.GradientDrawable input32=new android.graphics.drawable.GradientDrawable();input32.setColor(0xFF101010);input32.setCornerRadius(dp(28));input32.setStroke(dp(1),0xFF48494D);grams.setBackground(input32);calculator.addView(grams,new LinearLayout.LayoutParams(-1,dp(54)));
 for(int i=0;i<4;i++){final int metal32=i;LinearLayout line32=new LinearLayout(this);line32.setGravity(android.view.Gravity.CENTER_VERTICAL);calculator.addView(line32,new LinearLayout.LayoutParams(-1,dp(48)));
 TextView label32=new TextView(this);label32.setTextColor(rows[i].getCurrentTextColor());label32.setTextSize(16);line32.addView(label32,new LinearLayout.LayoutParams(0,-2,1));labels32[i]=label32;
 TextView value32=new TextView(this);value32.setTextColor(rows[i].getCurrentTextColor());value32.setTextSize(18);value32.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);line32.addView(value32);values32[i]=value32;
 line32.setOnClickListener(v->purityDialog32(metal32));}
 grams.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){updateCalc32();}public void afterTextChanged(android.text.Editable e){}});
 int at=parent.indexOfChild(rows[0]);
 page.setBackgroundColor(0xFF000000);getWindow().setStatusBarColor(0xFF000000);getWindow().setNavigationBarColor(0xFF000000);
 miniPeriod=7;
 LinearLayout periods30=new LinearLayout(this);parent.addView(periods30,at++,new LinearLayout.LayoutParams(-1,-2));periods30.setVisibility(android.view.View.GONE);
 int[] days30={1,7,30,365};String[] labels30={"24H","7Z","30Z","1A"};
 for(int z=0;z<4;z++){final int day=days30[z];Button option=new Button(this);option.setText(labels30[z]);option.setTextSize(12);option.setPadding(0,0,0,0);periods30.addView(option,new LinearLayout.LayoutParams(0,-2,1));styleButtons(option);option.setAlpha(miniPeriod==day?1f:.55f);option.setOnClickListener(v->{miniPeriod=day;prefs.edit().putInt("miniPeriod",day).apply();for(int x=0;x<4;x++)periods30.getChildAt(x).setAlpha(days30[x]==day?1f:.55f);if(day==1)for(String code:codes)Trend.intraday(currency,code,prefs);});}
 if(miniPeriod==1)for(String code:codes)Trend.intraday(currency,code,prefs);
 ratio30=new TextView(this);ratio30.setTextColor(0xFFE8D6B5);ratio30.setTextSize(16);ratio30.setGravity(android.view.Gravity.CENTER);ratio30.setPadding(dp(12),dp(12),dp(12),dp(12));
 android.graphics.drawable.GradientDrawable ratioBg=new android.graphics.drawable.GradientDrawable();ratioBg.setColor(0xFF15171C);ratioBg.setCornerRadius(dp(18));ratioBg.setStroke(dp(1),0xFF655638);ratio30.setBackground(ratioBg);

 for(TextView card:rows)parent.removeView(card);
 for(int r=0;r<4;r++){LinearLayout pair=new LinearLayout(this);pair.setOrientation(LinearLayout.VERTICAL);parent.addView(pair,at+r,new LinearLayout.LayoutParams(-1,-2));
 for(int k=0;k<1;k++){final int metal=r;TextView card=rows[metal];LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(2),dp(8),dp(2),dp(8));LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);int pad1130=dp(density1130()==0?6:density1130()==2?18:12);tile.setPadding(pad1130,pad1130,pad1130,pad1130);pair.addView(tile,lp);tile.addView(card,new LinearLayout.LayoutParams(-1,-2));card.setTextSize(17);card.setMinHeight(0);
 tile.setBackground(MetalStyle1127.surface(metal,dp(21),dp(1)));card.setBackgroundColor(Color.TRANSPARENT);
 android.view.View spark=new android.view.View(this){
 protected void onDraw(android.graphics.Canvas c){super.onDraw(c);chart86(c,getWidth(),metal,card.getCurrentTextColor());}
 };chartViews119[metal]=spark;tile.addView(spark,new LinearLayout.LayoutParams(-1,dp(244)));spark.setContentDescription(tr36("Deschide istoricul pentru ","Open history for ")+metalName54(metal));spark.setFocusable(true);spark.setOnClickListener(v->showMetalHistory(metal));
 spark.setOnLongClickListener(v->{choosePoint1128(metal);return true;});
 spark.setContentDescription(spark.getContentDescription()+tr36(". Apasă lung pentru sesiuni",". Long press for sessions"));
 LinearLayout head81=new LinearLayout(this);head81.setGravity(android.view.Gravity.CENTER_VERTICAL);head81.setMinimumHeight(dp(64));tile.addView(head81,0,new LinearLayout.LayoutParams(-1,-2));
 TextView symbol81=new TextView(this);symbol81.setBackground(badge77(metal));head81.addView(symbol81,new LinearLayout.LayoutParams(dp(46),dp(46)));
 LinearLayout name81=new LinearLayout(this);name81.setOrientation(LinearLayout.VERTICAL);name81.setPadding(dp(10),0,0,0);head81.addView(name81,new LinearLayout.LayoutParams(0,-2,1));TextView metalTitle=label33(name81,metalName54(metal),18,Color.WHITE);metalTitle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);metalTitle.setPadding(0,dp(4),0,dp(4));head81.setFocusable(true);
 LinearLayout prices81=new LinearLayout(this);prices81.setOrientation(LinearLayout.VERTICAL);prices81.setGravity(android.view.Gravity.END);boolean quoteStack=adaptive1126()||getResources().getConfiguration().screenWidthDp<380||getResources().getConfiguration().fontScale>1.1f;if(quoteStack){tile.addView(prices81,1,new LinearLayout.LayoutParams(-1,-2));}else head81.addView(prices81,new LinearLayout.LayoutParams(-2,-2));price81[metal]=label33(prices81,"—",25,card.getCurrentTextColor());price81[metal].setFontFeatureSettings("tnum");price81[metal].setPadding(dp(4),dp(3),dp(4),dp(2));price81[metal].setGravity(quoteStack?Gravity.START:Gravity.END);prices81.setGravity(quoteStack?Gravity.START:Gravity.END);change81[metal]=label33(prices81,"—",12,0xFFAAAAAA);change81[metal].setPadding(dp(4),0,dp(4),dp(4));price81[metal].setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));
 TextView quoteSource=new TextView(this);quoteSource.setText(codes[metal]);quoteSource.setTextColor(0xFFAAAAAA);quoteSource.setTextSize(12);quoteSource.setPadding(dp(3),dp(3),dp(3),dp(7));quoteSource.setAutoLinkMask(android.text.util.Linkify.WEB_URLS);quoteSource.setTag("quote-status-1126-"+codes[metal]);quoteStatus119[metal]=quoteSource;tile.addView(quoteSource,quoteStack?2:1,new LinearLayout.LayoutParams(-1,-2));quoteDisclosure1127(tile,quoteStack?2:1,metal,quoteSource);
 TextView spotInfo=new TextView(this);spotInfo.setTextSize(13);spotInfo.setTextColor(0xFFDDD2C1);
 spotInfo.setFontFeatureSettings("tnum");spotInfo.setPadding(dp(6),0,dp(6),dp(6));spotInfo1128[metal]=spotInfo;
 tile.addView(spotInfo,quoteStack?4:3,new LinearLayout.LayoutParams(-1,-2));
 android.view.View arrow81=new android.view.View(this);LinearLayout.LayoutParams arrowParams91=new LinearLayout.LayoutParams(dp(30),dp(30));arrowParams91.setMargins(dp(8),0,0,0);head81.addView(arrow81,arrowParams91);arrow81.setBackground(chevron91(metal));
 LinearLayout detail81=new LinearLayout(this);detail81.setOrientation(LinearLayout.VERTICAL);tile.addView(detail81,new LinearLayout.LayoutParams(-1,-2));details81[metal]=detail81;
 Runnable state58=()->{boolean open=prefs.getBoolean("open58:"+metal,metal==0);card.setVisibility(android.view.View.GONE);spark.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);detail81.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);if(arrow81.isLaidOut()&&motion1126())arrow81.animate().rotation(open?180f:0f).setDuration(200).start();else{arrow81.animate().cancel();arrow81.setRotation(open?180f:0f);}if(visible)update81(metal);};
 head81.setContentDescription(tr36("Detalii pentru ","Details for ")+metalName54(metal));header1115[metal]=head81;head81.setOnClickListener(v->{haptic1126(v);prefs.edit().putBoolean("open58:"+metal,!prefs.getBoolean("open58:"+metal,metal==0)).apply();state58.run();});if(quoteStack)prices81.setOnClickListener(v->head81.performClick());state58.run();
 }}
 collapseCalc62(calculator,heading32,"metals");

 for(int k=parent.getChildCount()-1;k>=at+4;k--){android.view.View child=parent.getChildAt(k);if(child instanceof TextView && !(child instanceof Button))child.setVisibility(android.view.View.GONE);}
 TextView footer32=new TextView(this);footer32.setText(R.string.license_footer);footer32.setTextColor(0xFF888888);footer32.setGravity(android.view.Gravity.CENTER);footer32.setPadding(0,dp(16),0,dp(16));parent.post(()->install33(parent));

 
 }
 for(int k=page.getChildCount()-1;k>=0;k--){android.view.View child=page.getChildAt(k);if(child instanceof TextView){String label=((TextView)child).getText().toString().trim();if(label.equals((java.util.Locale.getDefault().getLanguage().equals("ro")?"Istoric":"History"))||label.startsWith("Sursa selectată · verificare spot")||label.startsWith("Frecvența datelor")||label.startsWith("Metal Prices · GPL"))page.removeViewAt(k);}}
 flash.setText(R.string.wordmark);flash.setLetterSpacing(.15f);flash.setTextSize(20);flash.setGravity(android.view.Gravity.CENTER);flash.setSingleLine(true);
 if(flash.getParent() instanceof LinearLayout){LinearLayout parent=(LinearLayout)flash.getParent();int pos=parent.indexOfChild(flash);parent.removeView(flash);header35(parent);android.view.View shared=parent.getChildAt(parent.getChildCount()-1);parent.removeView(shared);parent.addView(shared,pos,new LinearLayout.LayoutParams(-1,-2));}text("Sursa selectată · verificare spot la 60 min în prim-plan. Frecvența datelor depinde de abonament.\nMetal Prices · GPL-3.0-only",14);
        grams.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){} public void onTextChanged(CharSequence s,int start,int before,int count){draw(notice);} public void afterTextChanged(android.text.Editable s){} });
    }
    class ThemedBuilder extends AlertDialog.Builder {
 int selection90=-1;ThemedBuilder selected90(int i){selection90=i;return this;} String panelTitle="";CharSequence[] choices;android.content.DialogInterface.OnClickListener choiceListener;
 ThemedBuilder(android.content.Context context){super(context);}
 @Override public AlertDialog create(){AlertDialog d=super.create();secure119(d);return d;}
 @Override public AlertDialog.Builder setTitle(CharSequence title){panelTitle=title.toString();return super.setTitle(title);}
 @Override public AlertDialog.Builder setItems(CharSequence[] items,android.content.DialogInterface.OnClickListener listener){choices=items;choiceListener=listener;return super.setItems(items,listener);}
 @Override public AlertDialog show(){
 if(choices==null||choices.length>50){AlertDialog dialog=super.show();decorateDialog(dialog);return dialog;}
 LinearLayout panel=new LinearLayout(Spot.this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(10),dp(8),dp(10),dp(8));
 TextView title=new TextView(Spot.this);title.setText(panelTitle);title.setTextSize(16);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);title.setTextColor(0xFFE8D6B5);panel.addView(title);
 ScrollView choiceScroll=new ScrollView(Spot.this);choiceScroll.addView(panel);choiceScroll.setVerticalScrollBarEnabled(true);AlertDialog dialog=new AlertDialog.Builder(Spot.this).setView(choiceScroll).create();
 boolean sourceMenu110=java.util.Arrays.equals(choices,providers);
 boolean currencyMenu110=choices.length==3&&java.util.Arrays.asList(choices).containsAll(java.util.Arrays.asList("RON","EUR","USD"));
 if(metalMenu115(choices)){metalChoices115(panel,dialog,choices,choiceListener);}else if(sourceMenu110||currencyMenu110){choices110(panel,dialog,choices,choiceListener,sourceMenu110);}else{for(int i=0;i<choices.length;i++){final int index=i;Button option=new Button(Spot.this);String name=choices[i].toString();option.setText((selection90>=0?index==selection90:name.equals(currency)||name.equals(providers[provider]))?getString(R.string.checked_prefix,name):name);compactOption88(panel,option,(selection90>=0?index==selection90:name.equals(currency)||name.equals(providers[provider])));option.setOnClickListener(v->{dialog.dismiss();choiceListener.onClick(dialog,index);});}
 }
 secure119(dialog);dialog.show();decorateDialog(dialog);compactWidth89(dialog);return dialog;
 }
 }
 void decorateDialog(AlertDialog dialog){secure119(dialog);final AlertDialog compact115=dialog;if(compact115.getWindow()!=null)compact115.getWindow().getDecorView().post(()->compactForm115(compact115.getWindow().getDecorView()));
 android.view.Window window=dialog.getWindow();if(window==null)return;
 android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF101010);bg.setCornerRadius(dp(22));bg.setStroke(dp(1),0xFF55452F);
 window.setBackgroundDrawable(bg);
 window.setLayout((int)(getResources().getDisplayMetrics().widthPixels*.90),-2);
 android.view.View decor=window.getDecorView();decor.setClipToOutline(true);
 tintDialog(decor);
 android.widget.ListView list=dialog.getListView();if(list!=null){list.setBackgroundColor(Color.TRANSPARENT);list.setDivider(new android.graphics.drawable.ColorDrawable(0xFF30343B));list.setDividerHeight(dp(1));list.setOnHierarchyChangeListener(new android.view.ViewGroup.OnHierarchyChangeListener(){public void onChildViewAdded(android.view.View parent,android.view.View child){tintDialog(child);}public void onChildViewRemoved(android.view.View parent,android.view.View child){}});}
 for(int which:new int[]{-1,-2,-3}){Button b=dialog.getButton(which);if(b!=null){styleButtons(b);b.setMinWidth(dp(104));b.setPadding(dp(12),dp(8),dp(12),dp(8));}}
 Button positive=dialog.getButton(-1),negative=dialog.getButton(-2);
 if(positive!=null&&negative!=null&&positive.getParent()==negative.getParent()&&positive.getParent() instanceof LinearLayout){
 boolean stacked=adaptive1126();
 int available=window.getAttributes().width-dp(56);
 int visibleButtons=0,maxLabel=0;
 for(Button b:new Button[]{positive,negative,dialog.getButton(-3)})if(b!=null&&b.getVisibility()==View.VISIBLE){
     visibleButtons++;maxLabel=Math.max(maxLabel,(int)Math.ceil(b.getPaint().measureText(b.getText().toString()))+dp(36));
 }
 if(available>0&&visibleButtons*maxLabel>available)stacked=true;
 LinearLayout bar=(LinearLayout)positive.getParent();bar.removeAllViews();bar.setOrientation(stacked?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);bar.setGravity(android.view.Gravity.CENTER);bar.setPadding(dp(16),dp(12),dp(16),dp(16));
 for(Button b:new Button[]{negative,positive,dialog.getButton(-3)}){if(b==null||b.getVisibility()!=android.view.View.VISIBLE)continue;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(stacked?-1:0,-2,stacked?0:1);lp.setMargins(dp(4),dp(3),dp(4),dp(3));b.setSingleLine(false);b.setMaxLines(3);bar.addView(b,lp);actionStyle1126(b,b==positive&&!isDelete1126(b.getText().toString()),isDelete1126(b.getText().toString()),b!=positive);}
 }
 }
 void tintDialog(android.view.View v){
 if(v instanceof EditText){EditText e=(EditText)v;e.setTextColor(0xFFF4E5BC);e.setHintTextColor(0xFF999999);android.graphics.drawable.GradientDrawable input=new android.graphics.drawable.GradientDrawable();input.setColor(0xFF000000);input.setCornerRadius(dp(14));input.setStroke(dp(1),0xFFE8D6B5);e.setBackground(input);e.setPadding(dp(16),dp(16),dp(16),dp(16));if(e.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams){android.view.ViewGroup.MarginLayoutParams lp=(android.view.ViewGroup.MarginLayoutParams)e.getLayoutParams();lp.setMargins(dp(20),dp(16),dp(20),dp(16));e.setLayoutParams(lp);}}
 else if(v instanceof TextView){TextView t=(TextView)v;if(t.getId()==android.R.id.message)t.setTextColor(0xFFD8D8D8);}
 if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)tintDialog(g.getChildAt(i));}
 }
    void showMetalHistory(int metal){
 android.app.Dialog dialog=new android.app.Dialog(this);
 android.widget.ScrollView scroll=new android.widget.ScrollView(this);
 LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(12),dp(12),dp(12),dp(12));content.setBackgroundColor(Color.BLACK);android.graphics.drawable.GradientDrawable outer=new android.graphics.drawable.GradientDrawable();outer.setColor(0xFF000000);outer.setCornerRadius(dp(28));outer.setStroke(dp(1),rows[metal].getCurrentTextColor());content.setBackground(outer);
 android.widget.FrameLayout shell=new android.widget.FrameLayout(this);shell.setPadding(dp(8),dp(8),dp(8),dp(8));shell.setBackgroundColor(Color.BLACK);shell.addView(content,new android.widget.FrameLayout.LayoutParams(-1,-2));scroll.addView(shell);
 LinearLayout previous=page;
 try{page=content;Button close=new Button(this);close.setText(tr36("‹  Înapoi","‹  Back"));LinearLayout.LayoutParams back91=new LinearLayout.LayoutParams(-2,dp(36));back91.gravity=android.view.Gravity.START;LinearLayout header93=new LinearLayout(this);header93.setTag("historyHeader93");header93.setGravity(android.view.Gravity.CENTER_VERTICAL);content.addView(header93,new LinearLayout.LayoutParams(-1,-2));header93.addView(close,new LinearLayout.LayoutParams(-2,dp(44)));close.setOnClickListener(v->dialog.dismiss());TextView heading=text(metalName54(metal),26);heading.setVisibility(android.view.View.GONE);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);heading.setTextColor(rows[metal].getCurrentTextColor());
 History history=History.attach(this,content);history.load(metal);styleButtons(content);historyButton90(close,false);close.setBackground(frame84(0xFF211B12,0xFF65543A,24));close.setText(tr36("Înapoi","Back"));close.setCompoundDrawables(backIcon92(),null,null,null);close.setCompoundDrawablePadding(dp(7));close.setPadding(dp(7),0,dp(14),0);}finally{page=previous;}
 dialog.setContentView(scroll);secure119(dialog);dialog.show();secure119(dialog);dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));dialog.getWindow().setLayout(-1,-1);SafeInsets.install(dialog.getWindow(),dialog.findViewById(android.R.id.content));
 }
    void recordWeekly(int source,String base,String raw){
 try{org.json.JSONObject rates=new org.json.JSONObject(raw).getJSONObject("rates");long now=System.currentTimeMillis();long day=now/86400000L;
 for(String code:codes){double price=rates.optDouble(base+code,Double.NaN);if(!Double.isFinite(price)||price<=0)continue;String prefix="week:"+source+":"+base+":"+code+":";
 prefs.edit().putString(prefix+day,Double.toString(price)).apply();
 for(long old=day-30;old<day-14;old++)prefs.edit().remove(prefix+old).apply();
 }}catch(Exception ignored){}
 }
 final java.util.concurrent.ConcurrentHashMap<String,String> onlineTrends=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.concurrent.ConcurrentHashMap<String,Long> trendTimes=new java.util.concurrent.ConcurrentHashMap<>();
 static final java.util.Set<String> trendBusy=java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<String,Boolean>());
 String weekly(int metal){
 final int source=provider;final String base=currency, code=codes[metal], token=keys[source]==null?"":keys[source];
 final String id=base+":"+code;
 final String cache="trend26:"+base+":"+code;
 Trend.load(prefs,base+code);String found=onlineTrends.getOrDefault(id,prefs.getString(cache,""));long now=System.currentTimeMillis();long lastSuccess=prefs.getLong(cache+":success1111",0),lastAttempt=trendTimes.getOrDefault(id,0L);
 if(!java.time.Instant.ofEpochMilli(lastSuccess).atZone(java.time.ZoneId.systemDefault()).toLocalDate().equals(java.time.LocalDate.now())&&(lastAttempt==0||now<lastAttempt||now-lastAttempt>=900000)&&!offline45()&&trendBusy.add(id))Trend.dailyWorker.execute(()->{
 String result;
 try{result=Trend.fetch(source,base,code,token);Trend.save(prefs,base+code);prefs.edit().putString(cache,result).putLong(cache+":success1111",System.currentTimeMillis()).apply();}catch(Exception e){String saved=prefs.getString(cache,"");result=saved.isEmpty()?(java.util.Locale.getDefault().getLanguage().equals("ro")?"· Istoric: ":"· History: ")+tr36("indisponibil","unavailable"):saved+tr36(" · salvat"," · cached");}
 onlineTrends.put(id,result);trendTimes.put(id,System.currentTimeMillis());trendBusy.remove(id);
 runOnUiThread(()->{if(!isDestroyed()&&provider==source&&currency.equals(base)&&java.util.Objects.equals(keys[source]==null?"":keys[source],token)){
 TextView row=rows[metal];String value=row.getText().toString();int cut=value.lastIndexOf('\n');if(cut>=0)setMetalText(row,value.substring(0,cut));}});
 });
 return found.isEmpty()?tr36("· Istoric indisponibil / se încarcă","· History unavailable / loading"):found;
 }
 String localTrend(int metal){
 long day=System.currentTimeMillis()/86400000L;String prefix="week:"+provider+":"+currency+":"+codes[metal]+":";
 try{String current=prefs.getString(prefix+day,null),previous=null;int days=3;
 for(;days>=1;days--){previous=prefs.getString(prefix+(day-days),null);if(previous!=null)break;}
 if(current==null||previous==null)return "· Date insuficiente (3 zile)";
 double change=(Double.parseDouble(current)/Double.parseDouble(previous)-1)*100;
 return (Math.abs(change)<0.000001?"=":change>0?"↑":"↓")+" "+String.format(java.util.Locale.ROOT,"%+.2f%%",change)+" · "+days+(days==1?" zi":" zile");
 }catch(Exception e){return "· Date insuficiente (3 zile)";}
 }
    android.widget.ImageView bolt(boolean mirror){
 android.widget.ImageView v=new android.widget.ImageView(this);
 v.setImageDrawable(new android.graphics.drawable.Drawable(){
 public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/32f);android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(0xFFFFD477);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);android.graphics.Path path=new android.graphics.Path();path.moveTo(15,1);path.lineTo(3,18);path.lineTo(11,18);path.lineTo(8,31);path.lineTo(22,12);path.lineTo(13,12);path.close();c.drawPath(path,p);c.restore();}
 public void setAlpha(int a){} public void setColorFilter(android.graphics.ColorFilter f){} public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 });
 v.setScaleX(mirror?-1f:1f);v.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
 android.animation.ObjectAnimator pulse=android.animation.ObjectAnimator.ofFloat(v,"alpha",0.48f,1f);pulse.setDuration(850);pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);pulse.start();
 v.addOnAttachStateChangeListener(new android.view.View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(android.view.View w){if(!pulse.isStarted())pulse.start();}public void onViewDetachedFromWindow(android.view.View w){pulse.cancel();}});
 return v;
 }
    final TextView[] labels32=new TextView[4],values32=new TextView[4];
 final String[][] purityNames32={{"","24K","22K","18K","14K","9K"},{"","999","925","800"},{"","999","950","500"},{"","999","950","900","850"}};
 final double[][] purityValues32={{1000,999.9,916.7,750,585,375},{1000,999,925,800},{1000,999,950,500},{1000,999,950,900,850}};
 void purityDialog32(int i){new ThemedBuilder(this).setTitle((java.util.Locale.getDefault().getLanguage().equals("ro")?"Puritate · ":"Purity · ")+metalName54(i)).setItems(java.util.Arrays.copyOfRange(purityNames32[i],1,purityNames32[i].length),(d,k)->{prefs.edit().putInt("purity32:"+i,k+1).apply();updateCalc32();}).show();}
 void updateCalc32(){
 double weight=0;try{weight=Double.parseDouble(grams.getText().toString().replace(',','.'));if(!Double.isFinite(weight)||weight<0)weight=0;}catch(Exception ignored){}
 org.json.JSONObject rates=null;try{rates=new org.json.JSONObject(cached44(currency)).getJSONObject("rates");}catch(Exception ignored){}
 java.text.NumberFormat fmt=java.text.NumberFormat.getNumberInstance(new java.util.Locale("ro","RO"));fmt.setMinimumFractionDigits(2);fmt.setMaximumFractionDigits(2);
 for(int i=0;i<4;i++){if(labels32[i]==null)continue;int k=Math.max(0,Math.min(purityNames32[i].length-1,prefs.getInt("purity32:"+i,0)));labels32[i].setText(k==0?getString(R.string.dropdown_label,metalName54(i)):getString(R.string.metal_purity_dropdown,metalName54(i),purityNames32[i][k]));double q=rates==null?Double.NaN:rates.optDouble(currency+codes[i],Double.NaN);values32[i].setText(q>0&&Double.isFinite(q)?fmt.format(q/31.1034768*weight*purityValues32[i][k]/1000)+" "+currency:"—");}
 }
    LinearLayout shell33,nav33,extra33; android.view.View home33; int tab33=0;
    // Keep equal tabs when possible. At large font scales let longer labels
    // borrow space from shorter ones before reducing the shared type size.
    private final class NavigationBar1126 extends LinearLayout {
        private final android.text.TextPaint measure = new android.text.TextPaint();
        private final int[] widths = new int[4];

        NavigationBar1126() { super(Spot.this); }

        private TextView labelAt(int index) {
            return (TextView)((LinearLayout)getChildAt(index)).getChildAt(1);
        }

        private int requiredWidth(float size, int minimum) {
            int total = 0;
            for (int i = 0; i < widths.length; i++) {
                TextView label = labelAt(i);
                measure.set(label.getPaint());
                measure.setTextSize(size);
                int text = (int)Math.ceil(android.text.Layout.getDesiredWidth(label.getText(), measure));
                widths[i] = Math.max(minimum, text + dp(6));
                total += widths[i];
            }
            return total;
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int available = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
            if (getChildCount() == 4 && MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY
                    && available >= 4 * dp(48)) {
                float size = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                        12, getResources().getDisplayMetrics());
                float floor = Math.min(size, dp(12));
                int minimum = dp(48);
                while (requiredWidth(size, minimum) > available && size > floor) {
                    size = Math.max(floor, size - Math.max(1, dp(1)));
                }
                boolean equal = true;
                for (int width : widths) if (width > available / 4) equal = false;
                for (int i = 0; i < widths.length; i++) {
                    labelAt(i).setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
                    // The existing equal weights distribute the remaining pixels.
                    getChildAt(i).getLayoutParams().width = equal ? 0 : widths[i];
                }
            }
            super.onMeasure(widthSpec, heightSpec);
        }
    }

 void install33(LinearLayout parent){
 if(shell33!=null)return;
 android.view.ViewGroup content=findViewById(android.R.id.content);
 if(content.getChildCount()==0)return;
 home33=content.getChildAt(0);content.removeView(home33);
 shell33=new LinearLayout(this);shell33.setOrientation(LinearLayout.VERTICAL);shell33.setBackgroundColor(Color.BLACK);content.addView(shell33,new android.view.ViewGroup.LayoutParams(-1,-1));
 android.view.View oldBrand=home33.findViewWithTag("brand43");if(oldBrand!=null&&oldBrand.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)oldBrand.getParent()).removeView(oldBrand);if(oldBrand==null)header35(shell33);else shell33.addView(oldBrand,new LinearLayout.LayoutParams(-1,dp(88)));shell33.addView(home33,new LinearLayout.LayoutParams(-1,0,1));
 nav33=new NavigationBar1126();nav33.setGravity(android.view.Gravity.CENTER);nav33.setPadding(dp(6),dp(4),dp(6),dp(4));
 android.graphics.drawable.GradientDrawable bar=new android.graphics.drawable.GradientDrawable();bar.setColor(0xFF15171A);bar.setCornerRadius(dp(26));bar.setStroke(dp(1),0xFF302A20);nav33.setBackgroundColor(Color.BLACK);nav33.setElevation(0);nav33.setOutlineProvider(null);shell33.setBackgroundColor(Color.BLACK);nav33.setTranslationZ(0);nav33.setStateListAnimator(null);
 nav33.setMinimumHeight(dp(68));LinearLayout.LayoutParams navParams=new LinearLayout.LayoutParams(-1,-2);navParams.setMargins(0,0,0,0);shell33.addView(nav33,navParams);
 for(int i=0;i<4;i++){final int k=i;LinearLayout item=new LinearLayout(this);item.setOrientation(LinearLayout.VERTICAL);item.setGravity(android.view.Gravity.CENTER);item.setMinimumHeight(dp(60));nav33.addView(item,new LinearLayout.LayoutParams(0,-2,1));
 android.view.View icon=new android.view.View(this){final android.graphics.Paint p=new android.graphics.Paint(3);final android.graphics.Path path=new android.graphics.Path();protected void onDraw(android.graphics.Canvas c){super.onDraw(c);p.setColor(tab33==k?0xFFE8D6B5:0xFFB8B8B8);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);c.save();c.translate(getWidth()/2f-dp(12),getHeight()/2f-dp(12));c.scale(dp(24)/24f,dp(24)/24f);p.setStrokeWidth(1.7f);path.reset();if(k==0){path.moveTo(3,19);path.lineTo(3,5);path.moveTo(3,19);path.lineTo(21,19);path.moveTo(6,15);path.lineTo(11,10);path.lineTo(15,13);path.lineTo(21,5);c.drawPath(path,p);}else if(k==1){c.drawRoundRect(3,5,21,20,3,3,p);c.drawRoundRect(14,10,22,15,2,2,p);c.drawPoint(17,12.5f,p);}else if(k==3){c.drawCircle(12,12,7,p);c.drawCircle(12,12,3,p);for(int z=0;z<8;z++){double a=z*Math.PI/4;c.drawLine((float)(12+7*Math.cos(a)),(float)(12+7*Math.sin(a)),(float)(12+10*Math.cos(a)),(float)(12+10*Math.sin(a)),p);}}else{path.moveTo(4,17);path.lineTo(6,14);path.lineTo(6,9);path.cubicTo(6,1,18,1,18,9);path.lineTo(18,14);path.lineTo(20,17);path.close();c.drawPath(path,p);c.drawArc(10,18,14,22,0,180,false,p);}c.restore();}};
 icon.setMinimumWidth(dp(64));item.addView(icon,new LinearLayout.LayoutParams(-2,dp(36)));TextView label=new TextView(this);label.setText(new String[]{(java.util.Locale.getDefault().getLanguage().equals("ro")?"Cotații":"Quotes"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Portofoliu":"Portfolio"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Alerte":"Alerts"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Setări":"Settings")}[i]);label.setTextSize(12);label.setGravity(android.view.Gravity.CENTER);label.setSingleLine(false);label.setMaxLines(3);if(Build.VERSION.SDK_INT>=29)label.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);item.addView(label,new LinearLayout.LayoutParams(-1,-2));item.setFocusable(true);item.setContentDescription(label.getText());label.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);icon.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);item.setOnClickListener(v->{if(k==1&&tab33==1&&portfolioPanel1118!=0)closePortfolioPanel1118();else show33(k);for(int j=0;j<nav33.getChildCount();j++){android.view.View child=nav33.getChildAt(j);if(child instanceof LinearLayout){LinearLayout item77=(LinearLayout)child;item77.getChildAt(0).invalidate();}}});}
 privacy38();watch38(home33);if(!routeAlert1127())show33(restoreTab1114);if(shield40!=null)shield40.bringToFront();
 }
 org.json.JSONArray listRaw72(String id){return Ledger.get(this).read(id);}
 void save33(String id,org.json.JSONArray a){Ledger.get(this).write(id,a);}
 TextView label33(LinearLayout p,String text,int size,int color){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);if(size>=28)v.setTypeface(android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL));v.setPadding(dp(8),dp(8),dp(8),dp(8));p.addView(v);return v;}
 Button button33(LinearLayout p,String text,Runnable action){
  Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(14);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(12),dp(7),dp(12),dp(7));b.setElevation(0);b.setStateListAnimator(null);
  boolean primary=text.startsWith("+"),danger=isDelete1126(text);actionStyle1126(b,primary,danger,tab33==3);android.graphics.drawable.Drawable icon=actionIcon1126(text);if(icon!=null){b.setCompoundDrawables(icon,null,null,null);b.setCompoundDrawablePadding(dp(7));}
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(2),dp(4),dp(2),dp(4));p.addView(b,lp);
  if(tab33==3)b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
  b.setOnClickListener(v->{haptic1126(v);action.run();});return b;
 }
 android.graphics.drawable.Drawable actionIcon1126(String text){
  String t=text.toLowerCase(Locale.ROOT);int type=t.contains("șterge")||t.contains("delete")?1:t.contains("editeaz")||t.contains("edit")?2:t.contains("caută")||t.contains("search")?3:t.contains("calendar")?4:t.contains("inventar")||t.contains("inventory")?5:t.contains("statistic")||t.contains("scenari")?6:t.contains("vânzare")||t.contains("sale")?7:t.contains("backup")||t.contains("restaur")||t.contains("restore")?5:0;
  if(type==0)return null;if(type==4)return calendar102();if(type==5)return icon84(true);
  android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){
   final android.graphics.Paint p=new android.graphics.Paint(3);
   @Override public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(type==1?0xFFF19A9F:0xFFE8D6B5);p.setStrokeWidth(1.7f);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
    switch(type){
     case 1:c.drawLine(4,6,20,6,p);c.drawLine(9,3,15,3,p);c.drawRoundRect(7,6,17,21,2,2,p);c.drawLine(10,10,10,17,p);c.drawLine(14,10,14,17,p);break;
     case 2:c.drawLine(5,19,8,12,p);c.drawLine(8,12,17,3,p);c.drawLine(17,3,21,7,p);c.drawLine(21,7,12,16,p);c.drawLine(12,16,5,19,p);break;
     case 3:c.drawCircle(10,10,6,p);c.drawLine(14.5f,14.5f,21,21,p);break;
     case 6:c.drawLine(3,20,21,20,p);c.drawLine(5,15,5,11,p);c.drawLine(11,15,11,7,p);c.drawLine(17,15,17,3,p);break;
     case 7:c.drawLine(3,8,21,8,p);c.drawLine(17,4,21,8,p);c.drawLine(17,12,21,8,p);c.drawLine(21,16,3,16,p);c.drawLine(7,12,3,16,p);c.drawLine(7,20,3,16,p);break;
     default:break;
    }c.restore();}
   @Override public void setAlpha(int a){p.setAlpha(a);}
   @Override public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}
   @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
  };d.setBounds(0,0,dp(18),dp(18));return d;
 }
 boolean isDelete1126(String text){String l=text.toLowerCase(Locale.ROOT);return l.contains("șterge")||l.contains("delete");}
 boolean adaptive1126(){return getResources().getConfiguration().fontScale>=1.30f||getResources().getConfiguration().screenWidthDp<350;}
 boolean motion1126(){android.os.PowerManager pm=getSystemService(android.os.PowerManager.class);return android.animation.ValueAnimator.areAnimatorsEnabled()&&(pm==null||!pm.isPowerSaveMode());}
 void haptic1126(View v){if(prefs.getBoolean("haptic1126",true))v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);}
 void actionStyle1126(Button b,boolean primary,boolean danger,boolean tertiary){
  int fg=primary?0xFF17130C:danger?0xFFF19A9F:0xFFE8D6B5,fill=primary?MetalStyle1127.GOLD:tertiary?0xFF141414:0xFF191919,edge=primary?MetalStyle1127.GOLD:danger?0xFF6D3C40:tertiary?0xFF302A20:0xFF65543A;
  int[][] states={{-android.R.attr.state_enabled},{}};
  b.setTextColor(new android.content.res.ColorStateList(states,new int[]{0xFF77736D,fg}));
  android.graphics.drawable.StateListDrawable bg=new android.graphics.drawable.StateListDrawable();
  bg.addState(states[0],frame84(0xFF151515,0xFF302D28,12));bg.addState(states[1],frame84(fill,edge,12));
  b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x28EAC875),bg,null));
 }
 void compactAction1126(Button b){b.setTextSize(13);b.setPadding(dp(8),dp(5),dp(8),dp(5));b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));}
 void equalActions1126(LinearLayout row,Button... buttons){
  boolean stack=adaptive1126();row.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
  for(Button b:buttons){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));b.setLayoutParams(lp);}
 }
 String exact1126(double value){NumberFormat f=NumberFormat.getNumberInstance(Locale.getDefault());f.setGroupingUsed(false);f.setMaximumFractionDigits(340);return Double.isFinite(value)?f.format(MoneyMath.decimal(value)):"—";}
 // Keep the numeric value and its unit together; only presentational text is transformed.
 String units1126(String text){return text.replaceAll("(?<=\\d) (?=(?:RON|EUR|USD|‰|K|g)(?:\\b|/|$))"," ");}
 TextView amount1126(TextView v){v.setText(units1126(v.getText().toString()));v.setFontFeatureSettings("tnum");return v;}
 void headerSize1126(){if(shell33==null)return;View v=shell33.findViewWithTag("brand43");if(v==null)return;boolean compact=tab33!=0||getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;int h=dp(compact?52:88);if(v.getLayoutParams().height!=h){v.getLayoutParams().height=h;v.requestLayout();v.invalidate();}}
 int density1130(){return prefs.getInt("density1130",prefs.getBoolean("compact1129",false)?0:1);}
 LinearLayout card33(LinearLayout p,int color){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);if(density1130()==2)c.setPadding(dp(18),dp(18),dp(18),dp(18));else if(density1130()==0)c.setPadding(dp(10),dp(5),dp(10),dp(5));else c.setPadding(dp(14),dp(12),dp(14),dp(12));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF101010);bg.setCornerRadius(dp(20));bg.setStroke(dp(1),0xFF302A20);c.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));p.addView(c,lp);return c;}
 double quote33(int i){return i>=0&&i<codes.length?QuoteEngine.price(prefs,codes[i],"RON",false):Double.NaN;}
 String money33(double x){return Double.isFinite(x)?String.format(java.util.Locale.getDefault(),"%,.2f RON",x):(java.util.Locale.getDefault().getLanguage().equals("ro")?"Indisponibil":"Unavailable");}
 int holdingPage1111=0,salesPage1111=0;
 static final int PAGE1111=35;
 void show33(int tab){
 updateAlerts1128.clear();checkTime1128=null;updateOverview1128=null;
 if(tab!=1||portfolioPanel1118!=0||prefs.getBoolean("hide45",false))closePortfolioTool1125();
 if(tab==1&&tab33==1&&renderedPortfolioPanel1118==portfolioPanel1118){
   if(portfolioPanel1118!=0)portfolioDetailScroll1118=portfolioScroll1118();
   else if(pendingPortfolioScroll1117<0){portfolioOverviewScroll1118=portfolioScroll1118();restorePortfolioOverview1118=true;}
 }
 if(tab!=1){pendingPortfolioScroll1117=-1;portfolioPanel1118=0;portfolioDetailScroll1118=0;portfolioOverviewScroll1118=0;restorePortfolioOverview1118=false;}
 if(tab==1&&prefs.getBoolean("hide45",false)){portfolioPanel1118=0;restorePortfolioOverview1118=false;}
 renderedPortfolioPanel1118=-1;long view=++portfolioGeneration1112;if(portfolioLoad1112!=null)portfolioLoad1112.cancel(true);portfolioWorker1112.purge();if(tab==0&&home33!=null)home33.post(()->clean47(home33));
 nav38(true);tab33=tab;scheduleAges1127();headerSize1126();updatePortfolioBack1118();for(int i=0;i<4;i++){LinearLayout item=(LinearLayout)nav33.getChildAt(i);android.view.View icon=item.getChildAt(0);TextView label=(TextView)item.getChildAt(1);item.setSelected(i==tab);label.setTextColor(i==tab?0xFFE8D6B5:0xFFAAAAAA);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(i==tab?0xFF2C2419:android.graphics.Color.TRANSPARENT);bg.setCornerRadius(dp(24));icon.setBackground(bg);icon.invalidate();if(i==tab&&motion1126()){icon.setScaleX(.92f);icon.setScaleY(.82f);icon.animate().scaleX(1f).scaleY(1f).setDuration(220).start();}}

 if(shell33.getChildCount()>3)shell33.removeViewAt(2);
 home33.setVisibility(tab==0?android.view.View.VISIBLE:android.view.View.GONE);if(tab==0)return;
 android.widget.ScrollView sc=new android.widget.ScrollView(this);shell33.addView(sc,2,new LinearLayout.LayoutParams(-1,0,1));extra33=new LinearLayout(this);extra33.setOrientation(LinearLayout.VERTICAL);extra33.setPadding(dp(12),dp(8),dp(12),dp(12));sc.addView(extra33);watch38(sc);
 if(visible&&motion1126()){extra33.setAlpha(.88f);extra33.animate().alpha(1f).setDuration(190).start();}
 if(tab==3){settings39();return;}
  if(tab==1){portfolio42=prefs.getString("portfolio42","RON");if(prefs.getBoolean("hide45",false)){portfolioTools45();label33(extra33,tr36("Portofoliu ascuns","Portfolio hidden"),20,Color.WHITE);stylePortfolio113(extra33);portfolio117(extra33);return;}
      LinearLayout target=extra33;TextView loading=label33(target,tr36("Se încarcă portofoliul…","Loading portfolio…"),16,0xFFAAAAAA);loading1128(target,loading);String unit=portfolio42;int panel1122=portfolioPanel1118,metal1122=portfolioFilterMetal1122;String query1122=portfolioSearch1122;
      portfolioLoad1112=portfolioWorker1112.submit(()->{try{
          PortfolioViewData loaded=PortfolioViewData.load(Ledger.get(this),prefs,unit,panel1122,metal1122,query1122);
          PortfolioViewData data=panel1122==0?loaded.overview():loaded;
          if(Thread.currentThread().isInterrupted())return;
          runOnUiThread(()->{if(!visible||isFinishing()||isDestroyed()||view!=portfolioGeneration1112||target!=extra33||tab33!=1)return;
              target.removeView(loading);renderPortfolio1112(data);stylePortfolio113(target);portfolio117(target);
              final int offset=pendingPortfolioScroll1117>=0?pendingPortfolioScroll1117:portfolioPanel1118!=0?portfolioDetailScroll1118:restorePortfolioOverview1118?portfolioOverviewScroll1118:0;
              pendingPortfolioScroll1117=-1;restorePortfolioOverview1118=false;
              target.post(()->{if(view==portfolioGeneration1112&&target==extra33&&target.getParent() instanceof ScrollView){((ScrollView)target.getParent()).scrollTo(0,offset);renderedPortfolioPanel1118=portfolioPanel1118;}});});
      }catch(Exception e){runOnUiThread(()->{if(view==portfolioGeneration1112&&target==extra33&&!isDestroyed()){loading.setText(tr36("Portofoliu indisponibil. Reîncearcă.","Portfolio unavailable. Retry."));if(loading.getTag() instanceof ProgressBar)((ProgressBar)loading.getTag()).setVisibility(View.GONE);loading.setOnClickListener(v->show33(1));}});}});
 }else if(tab==2){if(!AlertEngine.notificationsAvailable(this)){label33(extra33,tr36("Notificările sunt dezactivate","Notifications are disabled"),14,0xFFE8D6B5);button33(extra33,tr36("Setări notificări","Notification settings"),()->startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName())));}label33(extra33,(java.util.Locale.getDefault().getLanguage().equals("ro")?"Alerte de preț":"Price alerts"),24,Color.WHITE);button33(extra33,tr36("+ Adaugă alertă","+ Add alert"),()->edit33(true)).setTag("alert-add-1126");LinearLayout target=extra33;LinearLayout alertList=new LinearLayout(this);alertList.setOrientation(LinearLayout.VERTICAL);target.addView(alertList);TextView loading=label33(alertList,tr36("Se încarcă alertele…","Loading alerts…"),14,0xFFAAAAAA);loading1128(alertList,loading);
 lastAlerts1129=orderKey1129();portfolioLoad1112=portfolioWorker1112.submit(()->{try{JSONArray a=Observations1128.ordered(Ledger.get(this).visible("alerts33"),prefs);if(Thread.currentThread().isInterrupted())return;runOnUiThread(()->{if(!visible||isDestroyed()||view!=portfolioGeneration1112||target!=extra33||tab33!=2)return;alertList.removeView(loading);renderAlerts1114(alertList,a);
 int offset=scroll1129;scroll1129=0;if(offset>0)target.post(()->{if(target==extra33&&target.getParent() instanceof ScrollView)((ScrollView)target.getParent()).scrollTo(0,offset);});});}catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&view==portfolioGeneration1112){loading.setText(tr36("Alerte indisponibile. Reîncearcă.","Alerts unavailable. Retry."));if(loading.getTag() instanceof ProgressBar)((ProgressBar)loading.getTag()).setVisibility(View.GONE);loading.setOnClickListener(v->show33(2));}});}});
 alertTools1128(extra33);
 label33(extra33,(java.util.Locale.getDefault().getLanguage().equals("ro")?"Alertele folosesc numai cotații actuale. Activează actualizarea în fundal din Setări.":"Alerts use fresh quotes. Enable background refresh in Settings."),13,0xFFAAAAAA);
 }else{label33(extra33,(java.util.Locale.getDefault().getLanguage().equals("ro")?"Setări":"Settings"),24,Color.WHITE);label33(extra33,"Date locale · Temă AMOLED",16,Color.WHITE);}
  }
  int restoreTab1114=0,alertPage1114=0;
  void renderAlerts1114(LinearLayout parent,JSONArray a){
  int wanted=shield40==null?Insights1127.alertIndex(a,alertTarget1127):-1;
  if(shield40==null&&!alertTarget1127.isEmpty()){
      alertTarget1127="";
      if(wanted>=0)alertPage1114=wanted/PAGE1111;
      else label33(parent,tr36("Alerta nu mai există.","This alert no longer exists."),14,API_AMBER1124);
  }
  alertPage1114=Math.min(alertPage1114,Math.max(0,(a.length()-1)/PAGE1111));
  if(a.length()==0)label33(parent,tr36("Nu ai alerte configurate.","No alerts configured."),14,0xFFAAAAAA);
  if(a.length()>PAGE1111)alertPageControls1114(parent,a.length());
  for(int i=alertPage1114*PAGE1111;i<Math.min(a.length(),(alertPage1114+1)*PAGE1111);i++){
   JSONObject x=a.optJSONObject(i);if(x==null)continue;int m=x.optInt("m");if(m<0||m>=rows.length)continue;
   LinearLayout card=card33(parent,rows[m].getCurrentTextColor());card.setTag("alert-card-1126-"+i);card.setPadding(dp(12),dp(8),dp(12),dp(8));
   String oldKey="alert51:"+m+":"+x.optDouble("v")+":"+unit50(x)+":"+i;
   LinearLayout c=section1126(card,x.has("id119")?"alert51:id:"+x.optString("id119"):oldKey,metalName54(m)+" · "+money50(target50(x),unit50(x))+"/g",prefs.getBoolean("section46:"+oldKey,true));
   Button toggle=(Button)card.getChildAt(0);toggle.setCompoundDrawables(metalBadge1120(m,30),null,chevron118(c.getVisibility()==View.VISIBLE),null);toggle.setCompoundDrawablePadding(dp(8));toggle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);toggle.setTag("alert-metal-1126-"+codes[m]);
   if(i==wanted)focusAlert1127(card,toggle,c);
   if(x.has("percent1129"))label33(c,(x.optBoolean("above")?"+":"−")+exact1126(x.optDouble("percent1129"))+"%  ·  "+money50(x.optDouble("base1129"),unit50(x))+"/g",13,API_GRAY1124);
   if(x.has("range1129"))label33(c,(x.optBoolean("above")?"Max · ":"Min · ")+x.optInt("range1129")+"d",13,API_GRAY1124);
   LinearLayout details=new LinearLayout(this);details.setOrientation(LinearLayout.VERTICAL);c.addView(details);
   TextView age=label33(c,"",12,API_GRAY1124);
   age.setPadding(dp(6),0,dp(6),0);
   double[] old={Double.NaN,Double.NaN,-1};
   Runnable refreshRow=()->{
       double price=quote50(m,unit50(x)),threshold=target50(x);
       QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);long at=QuoteEngine.now();
       String caption=tr36("Vechime cotație · ","Quote age · ")+age1127(snap.marketAt(m),at);
       if(!caption.contentEquals(age.getText()))age.setText(caption);
       double valid=AlertEngine.targetFresh(x,snap,at)&&QuoteEngine.positive(snap.price(codes[m],unit50(x),true,at))?1:0;
       if(old[2]==valid&&Double.compare(old[0],price)==0&&Double.compare(old[1],threshold)==0)return;
       old[0]=price;old[1]=threshold;old[2]=valid;
       toggle.setText(getString(R.string.threshold_1128,metalName54(m),money50(threshold,unit50(x))));
       details.removeAllViews();alertCard35(details,m,x);
   };
   refreshRow.run();updateAlerts1128.add(refreshRow);android.widget.Switch sw=new android.widget.Switch(this);sw.setText(tr36("Activă","Active"));sw.setChecked(x.optBoolean("on"));c.addView(sw);modern46(sw);sw.setOnCheckedChangeListener((b,on)->{if(motion1126()){b.animate().cancel();b.setAlpha(.65f);b.animate().alpha(1).setDuration(180).start();}toggleAlert119(x.optString("id119"),on);});
   LinearLayout actions=new LinearLayout(this);c.addView(actions);Button edit=button33(actions,tr36("Editează","Edit"),()->edit36Row(true,x));Button delete=button33(actions,tr36("Șterge","Delete"),()->delete119("alerts33",x.optString("id119"),2));equalActions1126(actions,edit,delete);
  }
  if(a.length()>PAGE1111)alertPageControls1114(parent,a.length());
 }
 void alertPageControls1114(LinearLayout parent,int count){int pages=(count+PAGE1111-1)/PAGE1111;pagination1126(parent,alertPage1114,pages,count,()->{alertPage1114--;show33(2);},()->{alertPage1114++;show33(2);},"alert-prev-1126","alert-next-1126");}
 long portfolioGeneration1112;
  java.util.concurrent.Future<?> portfolioLoad1112;
  final java.util.concurrent.ThreadPoolExecutor portfolioWorker1112=new java.util.concurrent.ThreadPoolExecutor(1,1,30,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.ArrayBlockingQueue<>(1));
  Double renderFx1112;
  // The overview creates no individual holdings or sales rows. Their dedicated pages
  // retain the same detached ledger model, pagination, currencies and action handlers.
  static final int HOLDINGS_1118=1,SALES_1118=2;
  int portfolioPanel1118=0,renderedPortfolioPanel1118=-1,portfolioOverviewScroll1118=0,portfolioDetailScroll1118=0;
  boolean restorePortfolioOverview1118;
  int portfolioFilterMetal1122=-1;String portfolioSearch1122="";
  private Object portfolioBack1118;
  // Keep API 33-specific types out of the Activity's fields on older Android versions.
  private static final class PortfolioBackApi1118 {
    static Object register(Spot screen,Runnable action){if(Build.VERSION.SDK_INT<33)return null;android.window.OnBackInvokedCallback callback=action::run;screen.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback);return callback;}
    static void unregister(Spot screen,Object callback){if(Build.VERSION.SDK_INT>=33&&callback!=null)screen.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback((android.window.OnBackInvokedCallback)callback);}
  }
  int portfolioScroll1118(){return extra33!=null&&extra33.getParent() instanceof ScrollView?((ScrollView)extra33.getParent()).getScrollY():0;}
  void openPortfolioPanel1118(int panel){
    if(tab33!=1||prefs.getBoolean("hide45",false)||panel<1||panel>2)return;
    if(portfolioPanel1118==0)portfolioOverviewScroll1118=portfolioScroll1118();
    portfolioPanel1118=panel;portfolioFilterMetal1122=-1;portfolioSearch1122="";portfolioDetailScroll1118=0;renderedPortfolioPanel1118=-1;
    pendingPortfolioScroll1117=-1;show33(1);
  }
  void closePortfolioPanel1118(){
    if(portfolioPanel1118==0)return;
    portfolioPanel1118=0;portfolioDetailScroll1118=0;restorePortfolioOverview1118=true;
    pendingPortfolioScroll1117=-1;renderedPortfolioPanel1118=-1;show33(1);
  }
  void updatePortfolioBack1118(){
    if(Build.VERSION.SDK_INT>=33){
      boolean active=tab33==1&&portfolioPanel1118!=0;
      if(active&&portfolioBack1118==null){
        portfolioBack1118=PortfolioBackApi1118.register(this,()->{if(shield40==null)closePortfolioPanel1118();else finish();});
      }else if(!active&&portfolioBack1118!=null){PortfolioBackApi1118.unregister(this,portfolioBack1118);portfolioBack1118=null;}
    }
  }
  // API 33+ uses the native OnBackInvokedDispatcher above. This override only
  // supplies the legacy Back button/gesture fallback for Android 26-32.
  @android.annotation.SuppressLint("GestureBackNavigation")
  @SuppressWarnings("deprecation") @Override public void onBackPressed(){
    if(Build.VERSION.SDK_INT<33&&tab33==1&&portfolioPanel1118!=0&&shield40==null){closePortfolioPanel1118();return;}
    super.onBackPressed();
  }
  String countPortfolio1118(int count,boolean sales){return getResources().getQuantityString(sales?R.plurals.portfolio_sales_count_1118:R.plurals.portfolio_holdings_count_1118,count,count);}
  void portfolioHeading1118(LinearLayout parent,String title,String subtitle){
    TextView header=label33(parent,title,21,0xFFE8D6B5);header.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);header.setPadding(dp(6),dp(7),dp(6),dp(2));
    if(Build.VERSION.SDK_INT>=28)header.setAccessibilityHeading(true);
    TextView caption=label33(parent,subtitle,14,0xFFAAAAAA);caption.setPadding(dp(6),0,dp(6),dp(6));
  }
  void portfolioOverview1118(PortfolioViewData data){
    LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);extra33.addView(heading);
    TextView title=label33(heading,tr36("Portofoliul meu","My portfolio"),20,0xFFE8D6B5);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
    Button hide=button33(heading,tr36("Ascunde portofoliul","Hide portfolio"),()->{prefs.edit().putBoolean("hide45",true).apply();show33(1);});
    hide.setTag("portfolio-hide-1126");hide.setContentDescription(hide.getText());hide.setText("");hide.setCompoundDrawables(eye113(true),null,null,null);hide.setCompoundDrawablePadding(0);hide.setGravity(Gravity.CENTER);hide.setPadding(dp(13),0,dp(13),0);hide.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
    LinearLayout summary=card33(extra33,0xFFE8D6B5);renderPortfolioSummary1116(summary,data);
    portfolioTools45();
    analysis1127(data);
    returns1128(data);
    analysis1129(data);
    if(data.offlineEvents.length()>0){
      LinearLayout offline=card33(extra33,0xFFE8D6B5);LinearLayout body=section46(offline,"offlineEvents1123",tr36("Evenimente fără cotații","Events without quotes")+" · "+data.offlineEvents.length());
      label33(body,tr36("Capital la data tranzacției, fără valoare de piață inventată.","Capital at transaction time, without an invented market value."),13,0xFFAAAAAA);
      button33(body,tr36("Vezi istoricul evenimentelor","View event history"),()->showOfflineEvents1123(data.offlineEvents,0));
    }
    LinearLayout holdings=card33(extra33,0xFFE8D6B5);holdings.setTag("portfolio-holdings-card-1118");
    portfolioHeading1118(holdings,getString(R.string.portfolio_holdings_1118),countPortfolio1118(data.holdingCount,false));
    Button open=button33(holdings,getString(R.string.portfolio_open_holdings_1118),()->openPortfolioPanel1118(HOLDINGS_1118));open.setTag("portfolio-open-holdings-1118");
    button33(holdings,tr36("+ Adaugă metal","+ Add metal"),()->edit33(false)).setTag("portfolio-add-holding-1118");
    LinearLayout sales=card33(extra33,0xFFE8D6B5);sales.setTag("portfolio-sales-card-1118");
    portfolioHeading1118(sales,getString(R.string.portfolio_sales_1118),countPortfolio1118(data.saleCount,true));
    label33(sales,tr36("Profit realizat: ","Realized profit: ")+moneyPortfolio42(data.realized),15,0xFFE8D6B5);
    button33(sales,getString(R.string.portfolio_open_sales_1118),()->openPortfolioPanel1118(SALES_1118)).setTag("portfolio-open-sales-1118");
  }
  void showOfflineEvents1123(JSONArray events,int page){
    int pages=(events.length()+29)/30;StringBuilder b=new StringBuilder();int start=events.length()-1-page*30;
    for(int i=start;i>=Math.max(0,start-29);i--){JSONObject x=events.optJSONObject(i);if(x==null)continue;b.append(java.text.DateFormat.getDateTimeInstance().format(new Date(x.optLong("time")))).append(" · ").append(money33(x.optDouble("cost"))).append('\n');}
    ThemedBuilder builder=new ThemedBuilder(this);builder.setTitle(tr36("Evenimente offline","Offline events")+" · "+(page+1)+"/"+pages).setMessage(b.toString()).setNegativeButton(tr36("Închide","Close"),null);
    if(page+1<pages)builder.setPositiveButton(tr36("Mai vechi","Older"),(d,w)->showOfflineEvents1123(events,page+1));
    if(page>0)builder.setNeutralButton(tr36("Mai noi","Newer"),(d,w)->showOfflineEvents1123(events,page-1));builder.show();
  }
  void portfolioDetail1118(PortfolioViewData data){
    boolean sales=portfolioPanel1118==SALES_1118;
    LinearLayout header=card33(extra33,0xFFE8D6B5);header.setTag("portfolio-detail-header-1118");
    LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);header.addView(top);
    Button back=button33(top,"‹",this::closePortfolioPanel1118);back.setTag("portfolio-back-1118");back.setContentDescription(getString(R.string.portfolio_back_1118));back.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
    LinearLayout heading=new LinearLayout(this);heading.setOrientation(LinearLayout.VERTICAL);top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
    portfolioHeading1118(heading,getString(sales?R.string.portfolio_sales_1118:R.string.portfolio_holdings_1118),countPortfolio1118(sales?data.sales.length():data.holdings.length(),sales));
    LinearLayout actions=new LinearLayout(this);header.addView(actions);Button filter=button33(actions,tr36("Caută / filtrează","Search / filter")+(portfolioFilterMetal1122>=0||!portfolioSearch1122.isEmpty()?"  •":""),this::portfolioFilter1122);filter.setTag("portfolio-filter-1122");
    if(portfolioFilterMetal1122>=0||!portfolioSearch1122.isEmpty()){
      label33(header,(portfolioFilterMetal1122>=0?metalName54(portfolioFilterMetal1122):tr36("Toate metalele","All metals"))+(portfolioSearch1122.isEmpty()?"":" · "+portfolioSearch1122),13,0xFFAAAAAA);
      button33(header,tr36("Resetează filtrul","Clear filter"),()->applyPortfolioFilter1122(-1,""));
    }
    if(sales){actions.setOrientation(LinearLayout.VERTICAL);filter.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));sales38(data.sales,data.realized);return;}
    Button add=button33(actions,tr36("+ Adaugă metal","+ Add metal"),()->edit33(false));add.setTag("portfolio-add-holding-1118");equalActions1126(actions,filter,add);
    JSONArray a=data.holdings;
    if(a.length()==0){label33(extra33,getString(R.string.portfolio_empty_holdings_1118),15,0xFFAAAAAA);return;}
    holdingPage1111=Math.min(holdingPage1111,Math.max(0,(a.length()-1)/PAGE1111));
    if(a.length()>PAGE1111)pageControls1111(extra33,a.length(),false);
    LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);list.setTag("portfolio-holdings-list-1118");extra33.addView(list,new LinearLayout.LayoutParams(-1,-2));
    for(int i=holdingPage1111*PAGE1111;i<Math.min(a.length(),(holdingPage1111+1)*PAGE1111);i++){
      JSONObject x=a.optJSONObject(i);if(x==null)continue;int m=x.optInt("m",-1);if(m<0||m>=rows.length)continue;
      holdingCard1118(list,x,m,data.metrics);
    }
    if(a.length()>PAGE1111)pageControls1111(extra33,a.length(),false);
  }
  void applyPortfolioFilter1122(int metal,String query){portfolioFilterMetal1122=metal;portfolioSearch1122=query.trim();holdingPage1111=0;salesPage1111=0;portfolioDetailScroll1118=0;renderedPortfolioPanel1118=-1;show33(1);}
  void portfolioFilter1122(){
    LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);EditText search=new EditText(this);search.setSingleLine(true);search.setHint(tr36("Denumire, magazin, dată, serie","Name, store, date, serial"));search.setText(portfolioSearch1122);search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});form.addView(search);
    Spinner metals=new Spinner(this);String[] choices={tr36("Toate metalele","All metals"),metalName54(0),metalName54(1),metalName54(2),metalName54(3)};metals.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,choices));metals.setSelection(portfolioFilterMetal1122+1);form.addView(metals);
    new ThemedBuilder(this).setTitle(tr36("Caută și filtrează","Search and filter")).setView(form).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Aplică","Apply"),(d,w)->applyPortfolioFilter1122(metals.getSelectedItemPosition()-1,search.getText().toString())).show();
  }
  void holdingCard1118(LinearLayout parent,JSONObject x,int m,PortfolioMetrics metrics){
    String id=x.optString("id119"),name=x.optString("name"),title=name.isEmpty()?metalName54(m):getString(R.string.portfolio_holding_title_1118,metalName54(m),name);
    LinearLayout card=card33(parent,rows[m].getCurrentTextColor());card.setTag("portfolio-holding-1118:"+id);card.setPadding(dp(12),dp(9),dp(12),dp(9));
    String state="section46:holding1118:"+id;
    boolean expanded=prefs.getBoolean(state,false);
    Button toggle=button33(card,title,()->{});toggle.setTag("portfolio-holding-toggle-1118");toggle.setText(title);toggle.setTextSize(15);toggle.setTextColor(rows[m].getCurrentTextColor());
    toggle.setMaxLines(adaptive1126()?4:3);toggle.setEllipsize(android.text.TextUtils.TruncateAt.END);toggle.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);
    toggle.setBackground(frame84(0xFF101010,0xFF101010,8));toggle.setPadding(dp(4),dp(4),dp(4),dp(4));toggle.setCompoundDrawablePadding(dp(9));
    android.graphics.drawable.Drawable badge=badge77(m);badge.setBounds(0,0,dp(29),dp(29));
    toggle.setCompoundDrawables(badge,null,chevron118(expanded),null);
    toggle.setContentDescription(title);if(Build.VERSION.SDK_INT>=30)toggle.setStateDescription(getString(expanded?R.string.portfolio_expanded_1118:R.string.portfolio_collapsed_1118));
    double pure=x.optDouble("g")*x.optDouble("p")/1000,val=metrics.prices[m]*pure;
    NumberFormat number=NumberFormat.getNumberInstance(Locale.getDefault());number.setMaximumFractionDigits(340);
    TextView quantity=label33(card,getString(R.string.portfolio_holding_quantity_1118,number.format(x.optDouble("g"))+" g",number.format(x.optDouble("p"))),14,0xFFAAAAAA);quantity.setPadding(dp(7),0,dp(7),dp(2));
    TextView value=amount1126(label33(card,tr36("Valoare: ","Value: ")+moneyPortfolio42(val),17,rows[m].getCurrentTextColor()));value.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);value.setPadding(dp(7),dp(2),dp(7),dp(5));
    LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setTag("portfolio-holding-details-1118");card.addView(body);
    // Format details using the same view snapshot even if they are inflated later.
    final String purchase=moneyPortfolio42(x.optDouble("cost")),breakEven=moneyPortfolio42(x.optDouble("cost")/pure);
    final double gain=val-x.optDouble("cost");final String profit=moneyPortfolio42(gain);
    Runnable populate=()->{if(body.getChildCount()==0){holdingDetails1118(body,x,m,id,name,purchase,breakEven,gain,profit);stylePortfolio113(body);}};
    if(expanded)populate.run();
    body.setVisibility(expanded?android.view.View.VISIBLE:android.view.View.GONE);
    toggle.setOnClickListener(v->{boolean next=body.getVisibility()!=android.view.View.VISIBLE;if(next)populate.run();body.setVisibility(next?android.view.View.VISIBLE:android.view.View.GONE);toggle.setCompoundDrawables(badge,null,chevron118(next),null);if(Build.VERSION.SDK_INT>=30)toggle.setStateDescription(getString(next?R.string.portfolio_expanded_1118:R.string.portfolio_collapsed_1118));prefs.edit().putBoolean(state,next).apply();});
  }
  void holdingDetails1118(LinearLayout body,JSONObject x,int m,String id,String name,String purchase,String breakEven,double gain,String profit){
    if(x.optJSONArray("changes1130")!=null)button33(body,tr36("Istoricul modificărilor","Edit history"),()->history1130(x));
    if(!name.isEmpty())label33(body,name,15,rows[m].getCurrentTextColor());
    for(String key:new String[]{"maker","serial","date","shop","starsOrder1122","starsNotes1122"})if(!x.optString(key).isEmpty())label33(body,x.optString(key),14,Color.WHITE);
    if(x.optBoolean("costFxManual1122"))label33(body,tr36("Curs de achiziție introdus manual","Manually entered purchase exchange rate"),12,0xFFAAAAAA);
    label33(body,tr36("Achiziție: ","Purchase: ")+purchase,15,Color.WHITE);
    label33(body,tr36("Prag rentabilitate: ","Break-even: ")+breakEven+"/g",14,Color.WHITE);
    label33(body,tr36("Profit / pierdere: ","Profit / loss: ")+profit,15,!Double.isFinite(gain)?0xFFAAAAAA:gain>=0?0xFF66C99A:0xFFE56B75);
    button33(body,tr36("Înregistrează vânzare","Record sale"),()->sell38Row(x)).setTag("portfolio-holding-sell-1118");
    LinearLayout actions=new LinearLayout(this);body.addView(actions);
    Button edit=button33(actions,tr36("Editează","Edit"),()->edit36Row(false,x));edit.setTag("portfolio-holding-edit-1118");
    Button delete=button33(actions,tr36("Șterge","Delete"),()->delete119("hold33",id,1));delete.setTag("portfolio-holding-delete-1118");equalActions1126(actions,edit,delete);
  }
  void renderPortfolio1112(PortfolioViewData data){renderFx1112=data.fx;try{
    portfolio42=prefs.getString("portfolio42","RON");
    if(portfolioPanel1118==0)portfolioOverview1118(data);else portfolioDetail1118(data);
  }finally{renderFx1112=null;}}

 void edit33(boolean alert){edit36(alert,-1);}
 void edit36(boolean alert,int index){edit36Row(alert,index<0?null:list33(alert?"alerts33":"hold33").optJSONObject(index));}
 void edit36Row(boolean alert,JSONObject editing1111){
 LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(16),dp(12),dp(16),dp(12));android.widget.Spinner m=new android.widget.Spinner(this);m.setAdapter(metalAdapter114());c.addView(m);
 final String editingId1111=editing1111==null?"":editing1111.optString("id119");
 final String[] alertUnit47={alert&&editing1111!=null?unit50(editing1111):"RON"};if(alert){Button unit47=button33(c,currencyLabel54(alertUnit47[0])+" ▾",()->{});unit47.setOnClickListener(v->currency53(c,unit47,alertUnit47));}EditText first=new EditText(this);first.setInputType(8194);first.setHint(alert?(java.util.Locale.getDefault().getLanguage().equals("ro")?"Prag preț/g":"Target price/g"):(java.util.Locale.getDefault().getLanguage().equals("ro")?"Greutate (g)":"Weight (g)"));c.addView(first);
 EditText purity=new EditText(this),cost=new EditText(this);final org.json.JSONObject purchaseOld61=!alert?editing1111:null;final JSONObject[] manualFx1122={null};
 final String[] purchaseUnit61={purchaseOld61!=null?purchaseOld61.optString("costUnit61","RON"):portfolio42};
 if(!alert){Button purchaseCurrency61=button33(c,currencyLabel54(purchaseUnit61[0])+" ▾",()->{});purchaseCurrency61.setOnClickListener(v->{menuCurrency116=purchaseUnit61[0];new ThemedBuilder(this).setTitle(tr36("Moneda achiziției","Purchase currency")).setItems(new String[]{"RON","EUR","USD"},(dialog,k)->{purchaseUnit61[0]=new String[]{"RON","EUR","USD"}[k];purchaseCurrency61.setText(getString(R.string.dropdown_label,currencyLabel54(purchaseUnit61[0])));cost.setHint(tr36("Cost total","Total cost")+" "+purchaseUnit61[0]);}).show();});}
 android.widget.Switch above=new android.widget.Switch(this);above.setText((java.util.Locale.getDefault().getLanguage().equals("ro")?"Peste prag (oprit = sub prag)":"Above threshold (off = below threshold)"));above.setChecked(true);
 if(alert)c.addView(above);else{purity.setInputType(8194);purity.setText("");purity.setHint(tr36("Puritate (‰)","Purity (‰)"));purity.setMinHeight(dp(54));purity.setHint((java.util.Locale.getDefault().getLanguage().equals("ro")?"Puritate ‰":"Purity ‰"));c.addView(purity);cost.setInputType(8194);cost.setHint(tr36("Cost total","Total cost")+" "+purchaseUnit61[0]);c.addView(cost);}
 EditText name37=new EditText(this),maker37=new EditText(this),serial37=new EditText(this),date37=new EditText(this),shop37=new EditText(this);if(!alert){EditText[] fields={name37,maker37,serial37,date37,shop37};String[] hints={(java.util.Locale.getDefault().getLanguage().equals("ro")?"Denumire produs":"Product name"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Producător":"Manufacturer"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Serie":"Serial number"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Data achiziției":"Purchase date"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Magazin":"Store")};String[] keys37={"name","maker","serial","date","shop"};org.json.JSONObject old37=editing1111;for(int z=0;z<fields.length;z++){fields[z].setHint(hints[z]);if(old37!=null)fields[z].setText(old37.optString(keys37[z]));c.addView(fields[z]);if(fields[z]==date37)purchaseCalendar114(date37);}}
 if(editing1111!=null){org.json.JSONObject old=editing1111;if(old!=null){m.setSelection(old.optInt("m"));first.setText(String.valueOf(alert?target50(old):old.optDouble("g")));above.setChecked(old.optBoolean("above"));purity.setText(String.valueOf(old.optDouble("p",1000)));cost.setText(String.valueOf(old.optDouble("costOriginal61",old.optDouble("cost",0))));}}
 form50(c);if(alert)firstHint50(c,alertUnit47[0]);else form51(c);Rule1129 rule=new Rule1129(alert,c,first,editing1111);AlertDialog d=new ThemedBuilder(this).setTitle(alert?(java.util.Locale.getDefault().getLanguage().equals("ro")?"Alertă nouă":"New alert"):(java.util.Locale.getDefault().getLanguage().equals("ro")?"Adaugă achiziție":"Add purchase")).setView(scroll37(c)).setPositiveButton((java.util.Locale.getDefault().getLanguage().equals("ro")?"Salvează":"Save"),null).setNegativeButton((java.util.Locale.getDefault().getLanguage().equals("ro")?"Anulează":"Cancel"),null).show();
 d.getButton(-1).setOnClickListener(v->{try{double f=alert&&rule.mode>1?1:input1127(first);if(!QuoteEngine.positive(f)){first.setError(alert?tr36("Introdu un prag pozitiv.","Enter a positive threshold."):tr36("Introdu o greutate pozitivă.","Enter a positive weight."));first.requestFocus();return;}org.json.JSONObject x=new org.json.JSONObject().put("m",m.getSelectedItemPosition());if(alert){x.put("v",f).put("native50",true).put("unit47",alertUnit47[0]).put("above",above.isChecked()).put("on",editing1111==null||editing1111.optBoolean("on"));if(!rule.save(x,first,f))return;}else{x.put("product1129",rule.product);double pp=input1127(purity),cc=input1127(cost);
 if(!QuoteEngine.positive(pp)||pp>1000){purity.setError(tr36("Puritatea trebuie să fie peste 0 și cel mult 1000‰.","Fineness must be above 0 and at most 1000‰."));purity.requestFocus();return;}
 if(!Double.isFinite(cc)||cc<0){cost.setError(tr36("Introdu un cost cel puțin egal cu zero.","Enter a non-negative cost."));cost.requestFocus();return;}String purchaseDate=date37.getText().toString().trim(),purchaseUnit=purchaseUnit61[0];double rate;String rateDate=purchaseDate;boolean manual=false;
 boolean preserveRate=purchaseOld61!=null&&purchaseUnit.equals(purchaseOld61.optString("costUnit61","RON"))&&purchaseDate.equals(purchaseOld61.optString("date"))&&QuoteEngine.positive(purchaseOld61.optDouble("costFx61"));
 if("RON".equals(purchaseUnit))rate=1;else if(preserveRate){rate=purchaseOld61.optDouble("costFx61");rateDate=purchaseOld61.optString("costFxDate119","legacy");manual=purchaseOld61.optBoolean("costFxManual1122");}else{
 String fxKey=purchaseDate+":"+purchaseUnit;JSONObject historical=manualFx1122[0]!=null&&fxKey.equals(manualFx1122[0].optString("key"))?manualFx1122[0]:purchaseFx119.get(fxKey);
 if(historical==null){d.getButton(-1).setEnabled(false);worker119.execute(()->{try{JSONObject fetched=PurchaseFx.fetch(purchaseDate,purchaseUnit);purchaseFx119.put(fxKey,fetched);runOnUiThread(()->{if(d.isShowing()){d.getButton(-1).setEnabled(true);d.getButton(-1).performClick();}});}catch(Exception ex){runOnUiThread(()->{if(d.isShowing()){d.getButton(-1).setEnabled(true);cost.setError(tr36("Curs istoric indisponibil pentru data aleasă","Historical FX unavailable for selected date"));manualPurchaseFx1122(d,cost,manualFx1122,fxKey,purchaseDate,purchaseUnit);}});}});return;}
 rate=historical.optDouble("rate");rateDate=historical.optString("date");manual=historical.optBoolean("manual");}if(!Double.isFinite(rate)||rate<=0){cost.setError(tr36("Curs valutar indisponibil. Actualizează cotațiile.","Exchange rate unavailable. Refresh quotes."));refreshFx43();return;}double ron=MoneyMath.divide(cc,rate);if(!Double.isFinite(ron))throw new Exception();x.put("g",f).put("p",pp).put("cost",ron).put("costOriginal61",cc).put("costUnit61",purchaseUnit61[0]).put("costFx61",rate).put("costFxDate119",rateDate).put("costFxManual1122",manual);}String collection=alert?"alerts33":"hold33";if(!alert){x.put("name",name37.getText().toString()).put("maker",maker37.getText().toString()).put("serial",serial37.getText().toString()).put("date",date37.getText().toString()).put("shop",shop37.getText().toString());}d.getButton(-1).setEnabled(false);d.getButton(-2).setEnabled(false);d.setCancelable(false);
 Ledger ledger1111=Ledger.get(this);commit1113(()->LedgerActions.edit(ledger1111,collection,editingId1111,x),()->{d.dismiss();if(alert&&!prefs.contains("bg47")){prefs.edit().putBoolean("bg47",true).apply();schedule47();}if(alert&&android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},33);show33(alert?2:1);if(alert)checkAlerts33();},()->{d.getButton(-1).setEnabled(true);d.getButton(-2).setEnabled(true);d.setCancelable(true);first.setError(tr36("Salvare eșuată; datele nu au fost modificate","Save failed; data unchanged"));});}catch(Exception e){first.setError((java.util.Locale.getDefault().getLanguage().equals("ro")?"Verifică valorile":"Check values"));}});
 }
 void manualPurchaseFx1122(AlertDialog purchase,EditText cost,JSONObject[] manual,String key,String date,String unit){
    EditText field=new EditText(this);field.setInputType(8194);field.setHint("RON / 1 "+unit);
    AlertDialog d=new ThemedBuilder(this).setTitle(tr36("Curs istoric indisponibil","Historical FX unavailable")).setMessage(tr36("Introdu doar cursul de la data achiziției, dacă îl cunoști. RON pentru 1 ","Enter the purchase-date rate only if you know it. RON per 1 ")+unit+" · "+date).setView(field).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Folosește cursul","Use rate"),null).show();
    d.getButton(-1).setOnClickListener(v->{try{double value=Double.parseDouble(field.getText().toString().replace(',','.'));if(!QuoteEngine.positive(value)||!QuoteEngine.positive(1/value))throw new IOException();manual[0]=new JSONObject().put("key",key).put("rate",1/value).put("date",date).put("manual",true);d.dismiss();cost.setError(null);if(purchase.isShowing())purchase.getButton(-1).performClick();}catch(Exception e){field.setError(tr36("Curs invalid","Invalid rate"));}});
 }
 void checkAlerts33(){worker119.execute(()->{try{AlertEngine.evaluate(this,prefs);}catch(Exception e){android.util.Log.w("MetalPrices","Alert evaluation",e);}});}
 void header35(LinearLayout parent){android.view.View logo=brand42(false);logo.setTag("brand43");parent.addView(logo,new LinearLayout.LayoutParams(-1,dp(88)));}
 void ensureBrand43(LinearLayout parent){if(parent.findViewWithTag("brand43")==null){android.view.View logo=brand42(false);logo.setTag("brand43");parent.addView(logo,0,new LinearLayout.LayoutParams(-1,dp(88)));}}
 android.view.View brand42(boolean large){return new android.view.View(this){
 final android.graphics.Paint p=new android.graphics.Paint(3);final android.graphics.Path path=new android.graphics.Path();
 final float[] hex={50,4,91,27,91,73,50,96,9,73,9,27}, mark={22,68,31,34,50,53,69,34,78,68,65,68,61,51,50,64,39,51,35,68};
 final android.graphics.Typeface serif=android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL);
 final android.graphics.LinearGradient[] glow=new android.graphics.LinearGradient[33];
 @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);for(int i=0;i<glow.length;i++)glow[i]=new android.graphics.LinearGradient(w/2f-dp(100),0,w/2f+dp(100),0,new int[]{0xFFC6A575,0xFFE8D6B5,0xFFC6A575},new float[]{0,.25f+.5f*i/(glow.length-1),1},android.graphics.Shader.TileMode.CLAMP);}
 void polygon(android.graphics.Canvas c,float[] xy,int color,boolean stroke){path.reset();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);path.close();p.setColor(color);p.setStyle(stroke?android.graphics.Paint.Style.STROKE:android.graphics.Paint.Style.FILL);p.setStrokeWidth(2);c.drawPath(path,p);}
 protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();float phase=large&&motion1126()?(float)(.5+.5*Math.sin(android.os.SystemClock.uptimeMillis()*Math.PI/1500)):.5f;boolean compact=!large&&h<dp(70);float size=dp(large?110:compact?33:42);float x=compact?w/2-dp(82):w/2,y=large?h*.28f:compact?h/2:dp(25);c.save();c.translate(x-size/2,y-size/2);c.scale(size/100,size/100);polygon(c,hex,0xFF14120D,false);polygon(c,hex,0xFFE8D6B5,true);p.setAlpha(100+(int)(155*phase));polygon(c,mark,0xFFE8D6B5,false);c.restore();p.setStyle(android.graphics.Paint.Style.FILL);p.setTypeface(serif);p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(dp(large?27:compact?20:23));float tx=compact?w/2+dp(20):w/2,ty=large?y+size/2+dp(34):compact?h/2-(p.ascent()+p.descent())/2:dp(76);p.setShader(glow[Math.max(0,Math.min(glow.length-1,Math.round(phase*(glow.length-1))))]);c.drawText("Metal Prices",tx,ty,p);p.setShader(null);if(large){p.setColor(0xFFAAAAAA);p.setTextSize(dp(14));p.setTypeface(android.graphics.Typeface.DEFAULT);c.drawText(tr36("Protecție biometrică","Biometric protection"),w/2,ty+dp(34),p);}}
 }; }
 String portfolio42="RON";
 double fx42(String unit){return QuoteEngine.ronFx(prefs,unit);}
 String moneyPortfolio42(double v){if(renderFx1112==null)return money42(v,portfolio42);return moneyWithRate1116(v,renderFx1112,portfolio42);}
 String money42(double v,String unit){double rate=fx42(unit),n=v*rate;if(Double.isFinite(n))n=MoneyMath.multiply(v,rate);return Double.isFinite(n)?String.format(java.util.Locale.getDefault(),"%,.2f %s",n,unit):tr36("Indisponibil","Unavailable")+" "+unit;}
 boolean fxBusy43=false;
 void refreshFx43(){if(offline45()||fxBusy43||!QuoteEngine.fxDue(prefs,QuoteEngine.now()))return;fxBusy43=true;worker119.execute(()->{boolean changed=false;try{changed=RefreshCoordinator.refreshFx(prefs);}catch(InterruptedException e){Thread.currentThread().interrupt();}catch(Exception e){android.util.Log.w("MetalPrices","FX refresh failed");}finally{boolean update=changed;runOnUiThread(()->{fxBusy43=false;if(update&&!isDestroyed()&&visible&&tab33==1)show33(1);});}});}
 void renderPortfolioSummary1116(LinearLayout summary,PortfolioViewData data){
  PortfolioMetrics metrics=data.metrics;double total=metrics.value,cost=metrics.cost;boolean known=metrics.known;
  summary.setTag("portfolio-summary-1116");
  LinearLayout balance=new LinearLayout(this);
  balance.setOrientation(LinearLayout.VERTICAL);balance.setPadding(dp(10),dp(14),dp(10),dp(12));
  balance.setBackground(new MetalStyle1127.Balance(getResources().getDisplayMetrics().density));
  summary.addView(balance,new LinearLayout.LayoutParams(-1,-2));
  currencies1116(balance,data,known?total:Double.NaN);
  TextView title=label33(balance,metrics.fresh?tr36("Valoare totală estimată","Estimated total value"):tr36("Valoare estimată · cotații salvate","Estimated value · cached quotes"),14,0xFFAAAAAA);
  updateOverview1128=()->{
      boolean fresh=metrics.fresh;long at=QuoteEngine.now(),oldest=Long.MAX_VALUE;
      QuoteEngine.Snapshot snap=QuoteEngine.snapshot(prefs);
      for(int m=0;m<4;m++)if(metrics.held[m]){
          if(!QuoteEngine.positive(snap.price(codes[m],portfolio42,true,at)))fresh=false;
          oldest=Math.min(oldest,snap.marketAt(m));
      }
      String caption=fresh?tr36("Valoare totală estimată","Estimated total value"):tr36("Valoare estimată · cotații salvate","Estimated value · cached quotes");
      if(oldest!=Long.MAX_VALUE)caption+=" · "+age1127(oldest,at);
      if(!caption.contentEquals(title.getText()))title.setText(caption);
  };
  updateOverview1128.run();
  title.setPadding(0,dp(10),0,dp(4));
  TextView value=label33(balance,moneyPortfolio42(known?total:Double.NaN),32,0xFFE8D6B5);
  amount1126(value);value.setPadding(0,0,0,dp(10));value.setTag("portfolio-value-1117");
  for(TextView label:new TextView[]{title,value}){
   label.setGravity(Gravity.CENTER);label.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
  }
  value.setFontFeatureSettings("tnum");value.setTextColor(MetalStyle1127.PAPER);
  LinearLayout tiles=new LinearLayout(this);tiles.setOrientation(adaptive1126()?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);tiles.setTag("portfolio-metrics-1126");balance.addView(tiles,new LinearLayout.LayoutParams(-1,-2));
  boolean profitKnown=known&&Double.isFinite(total-cost)&&Double.isFinite(data.fx)&&Double.isFinite((total-cost)*data.fx);
  int profitColor=!profitKnown?0xFFAAAAAA:total>=cost?MetalStyle1127.UP:MetalStyle1127.DOWN;
  portfolioTile1116(tiles,tr36("Capital investit","Invested capital"),moneyPortfolio42(cost),null,Color.WHITE);
  String percent=profitKnown&&cost>0&&Double.isFinite(100*((total-cost)/cost))?String.format(Locale.getDefault(),"%+.2f%%",100*((total-cost)/cost)):null;
  portfolioTile1116(tiles,tr36("Profit / pierdere","Profit / loss"),moneyPortfolio42(profitKnown?total-cost:Double.NaN),percent,profitColor);
  history1117(summary,data);
  PortfolioCharts.DonutView donut=null;
  if(known&&total>0){
   android.view.View divider=new android.view.View(this);divider.setBackgroundColor(0xFF302A20);LinearLayout.LayoutParams div=new LinearLayout.LayoutParams(-1,dp(1));div.setMargins(0,dp(10),0,dp(9));summary.addView(divider,div);
   TextView heading=portfolioText1116(summary,tr36("Distribuția portofoliului","Portfolio allocation"),17,0xFFE8D6B5,true,android.view.Gravity.START);
   if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
   int[] colors=new int[4];for(int k=0;k<4;k++)colors[k]=rows[k].getCurrentTextColor();
   donut=new PortfolioCharts.DonutView(this,metrics.parts,total,data.fx,portfolio42,colors,metalNames119(),selectedMetal1117,m->{selectedMetal1117=m;highlightMetal1117(summary,m);});
   summary.addView(donut,new LinearLayout.LayoutParams(-1,dp(adaptive1126()?210:184)));
  }
  renderMetalTotals1116(summary,metrics,donut,data.fx,portfolio42);
  if(donut!=null)highlightMetal1117(summary,donut.selectedMetal());
  if(known&&total>0){
   LinearLayout allocation=new LinearLayout(this);LinearLayout.LayoutParams barParams=new LinearLayout.LayoutParams(-1,dp(5));barParams.topMargin=dp(8);summary.addView(allocation,barParams);
   allocation.setBackground(frame84(0xFF191919,0xFF191919,3));allocation.setClipToOutline(true);
   for(int m=0;m<4;m++){double part=metrics.parts[m];if(part>0){android.view.View segment=new android.view.View(this);segment.setBackgroundColor(rows[m].getCurrentTextColor());allocation.addView(segment,new LinearLayout.LayoutParams(0,-1,(float)(part/total)));}}
   allocation.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  }
  // Fade the new currency summary in once, while both charts use their own finite vsync reveal.
  if(pendingPortfolioScroll1117>=0&&android.animation.ValueAnimator.areAnimatorsEnabled()){
   android.os.PowerManager pm=getSystemService(android.os.PowerManager.class);
   if(pm!=null&&!pm.isPowerSaveMode()){value.setAlpha(.75f);value.animate().alpha(1).setDuration(180).start();}
  }
 }
 int selectedMetal1117=-1,historyRange1117=1,pendingPortfolioScroll1117=-1;
 void highlightMetal1117(LinearLayout summary,int metal){
  for(int m=0;m<4;m++){android.view.View row=summary.findViewWithTag("portfolio-metal-total-"+codes[m]);if(row==null)continue;boolean chosen=m==metal;row.setSelected(chosen);row.setBackground(frame84(chosen?0xFF211E18:0xFF191919,chosen?rows[m].getCurrentTextColor():0xFF39332A,10));}
 }
 void switchPortfolioCurrency1117(String unit){
  if(unit.equals(portfolio42))return;
  pendingPortfolioScroll1117=extra33!=null&&extra33.getParent() instanceof ScrollView?((ScrollView)extra33.getParent()).getScrollY():0;
  portfolio42=unit;prefs.edit().putString("portfolio42",unit).apply();show33(1);
 }
 void stopPortfolioMotion1117(){
  if(extra33==null)return;
  android.view.View value=extra33.findViewWithTag("portfolio-value-1117");if(value!=null){value.animate().cancel();value.setAlpha(1);}
  for(String tag:new String[]{"portfolio-history-1117","portfolio-donut-1117"}){android.view.View v=extra33.findViewWithTag(tag);if(v instanceof PortfolioCharts.MotionChart)((PortfolioCharts.MotionChart)v).finishMotion();}
 }
 String[] historyRangeLabels1117(){return new String[]{tr36("7 zile","7 days"),tr36("30 zile","30 days"),tr36("90 zile","90 days"),tr36("Tot istoricul","All history")};}
 void history1117(LinearLayout parent,PortfolioViewData data){
  LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);parent.addView(header,new LinearLayout.LayoutParams(-1,-2));
  TextView heading=new TextView(this);heading.setText(tr36("Evoluția portofoliului","Portfolio performance"));heading.setTextColor(0xFFE8D6B5);heading.setTextSize(17);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
  LinearLayout.LayoutParams hlp=new LinearLayout.LayoutParams(0,-2,1);hlp.setMarginEnd(dp(6));header.addView(heading,hlp);
  if(data.historyGraph.times.length==0){portfolioText1116(parent,tr36("Istoricul se formează la actualizarea cotațiilor.","History is recorded when quotes are refreshed."),14,0xFFAAAAAA,false,android.view.Gravity.START);return;}
  String[] periods=historyRangeLabels1117();historyRange1117=Math.max(0,Math.min(periods.length-1,historyRange1117));
  Button range=new Button(this);range.setAllCaps(false);range.setText(periods[historyRange1117]);range.setTextSize(12);range.setTextColor(0xFFE8D6B5);range.setMinWidth(0);range.setMinimumWidth(0);range.setMinHeight(dp(48));range.setMinimumHeight(dp(48));range.setPadding(dp(9),0,dp(9),0);range.setBackground(frame84(0xFF191711,0xFF65543A,12));range.setTag("portfolio-history-period-1117");header.addView(range,new LinearLayout.LayoutParams(-2,-2));
  boolean fxOk=QuoteEngine.positive(data.fx);String historyUnit=fxOk?portfolio42:"RON";double historyFx=fxOk?data.fx:1;
  String info=historyUnit.equals("RON")?tr36("Evaluări istorice · RON","Historical valuations · RON"):tr36("Evaluări istorice · ","Historical valuations · ")+historyUnit+tr36(" · curs valutar actual"," · current FX");
  if(!fxOk)info+=tr36(" · curs indisponibil pentru moneda selectată"," · selected currency FX unavailable");
  portfolioText1116(parent,info,12,0xFFAAAAAA,false,android.view.Gravity.START);
  LinearLayout chartArea=new LinearLayout(this);chartArea.setOrientation(LinearLayout.VERTICAL);parent.addView(chartArea,new LinearLayout.LayoutParams(-1,-2));
  // Keep the text equivalents in the native accessibility tree, independently of Canvas drawing.
  TextView detail=new TextView(this);detail.setTextColor(0xFFE8D6B5);detail.setTextSize(12);detail.setTag("portfolio-history-detail-1117");detail.setPadding(0,dp(6),0,dp(3));
  PortfolioCharts.HistoryView chart=new PortfolioCharts.HistoryView(this,data.historyRanges[historyRange1117],historyFx,historyUnit,(index,date,amount,capital)->{
   if(index<0){detail.setText(tr36("Nu există înregistrări în interval.","No observations in this period."));return;}
   PortfolioViewData.HistoryGraph graph=data.historyRanges[historyRange1117];
   double profit=graph.values[index]-graph.costs[index];
   String delta=index==0?"":tr36(" · variație de la începutul perioadei: "," · change since period start: ")+moneyWithRate1116(profit-(graph.values[0]-graph.costs[0]),historyFx,historyUnit);
   detail.setFontFeatureSettings("tnum");
   detail.setText(getString(R.string.portfolio_profit_1127,getString(R.string.portfolio_history_detail_1117,date,amount,capital),moneyWithRate1116(profit,historyFx,historyUnit),delta));
  });
  int height=(int)Math.ceil(158+Math.max(0,getResources().getConfiguration().fontScale-1)*35);
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(Math.min(245,height)));cp.topMargin=dp(6);chartArea.addView(detail,new LinearLayout.LayoutParams(-1,-2));chartArea.addView(chart,cp);
  LinearLayout legend=new LinearLayout(this);chartArea.addView(legend,new LinearLayout.LayoutParams(-1,-2));
  TextView v=new TextView(this);v.setText(R.string.portfolio_history_value_1117);v.setTextColor(PortfolioCharts.GOLD);v.setTextSize(12);legend.addView(v,new LinearLayout.LayoutParams(0,-2,1));
  TextView inv=new TextView(this);inv.setText(R.string.portfolio_history_capital_1117);inv.setTextColor(0xFFAAAAAA);inv.setTextSize(12);legend.addView(inv,new LinearLayout.LayoutParams(0,-2,1.5f));
  range.setContentDescription(tr36("Interval istoric: ","History range: ")+periods[historyRange1117]);
  range.setOnClickListener(vw->choose90(tr36("Interval istoric","History range"),periods,historyRange1117,k->selectHistoryRange1117(k,range,chart,data)));
 }
 void selectHistoryRange1117(int k,Button range,PortfolioCharts.HistoryView chart,PortfolioViewData data){
  if(k<0||k>=data.historyRanges.length)return;String[] periods=historyRangeLabels1117();historyRange1117=k;range.setText(periods[k]);range.setContentDescription(tr36("Interval istoric: ","History range: ")+periods[k]);chart.setGraph(data.historyRanges[k],true);
 }
 void portfolioTile1116(LinearLayout tiles,String title,String value,String extra,int color){
  LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(dp(10),dp(9),dp(10),dp(9));tile.setBackground(frame84(0xFF191919,0xFF39332A,10));
  boolean stack=tiles.getOrientation()==LinearLayout.VERTICAL;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(stack?-1:0,stack?-2:-1,stack?0:1);lp.setMargins(dp(2),dp(3),dp(2),dp(3));tiles.addView(tile,lp);
  portfolioText1116(tile,title,12,color==Color.WHITE?0xFFAAAAAA:color,false,android.view.Gravity.START);
  TextView amount=amount1126(portfolioText1116(tile,value,15,color,true,android.view.Gravity.START));amount.setPadding(0,dp(6),0,0);
  if(extra!=null){
   TextView gain=portfolioText1116(tile,extra,12,color,false,Gravity.START);
   MetalStyle1127.capsule(gain,color,dp(1));
   gain.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
  }
 }
 TextView portfolioText1116(LinearLayout parent,String text,int size,int color,boolean bold,int gravity){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setGravity(gravity);if(bold)v.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
  parent.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;
 }
 static String grossWeight1116(double grams,Locale locale){
  if(!Double.isFinite(grams)||grams<0)return "—";
  if(grams>0&&grams<0.00005)return "<"+String.format(locale,"%.4f",0.0001)+" g";
  java.text.NumberFormat f=java.text.NumberFormat.getNumberInstance(locale);f.setMaximumFractionDigits(4);return f.format(grams)+" g";
 }
 int expandedMetal1119=-1,purityPage1119=0;
 static final int PURITY_PAGE_1119=12;
 String purityLabel1119(int metal,double purity){
  if(!Double.isFinite(purity))return getString(R.string.portfolio_unknown_purity_1119);
  NumberFormat number=NumberFormat.getNumberInstance(Locale.getDefault());number.setGroupingUsed(false);number.setMaximumFractionDigits(340);
  String exact=number.format(MoneyMath.decimal(purity))+" ‰";
  return metal==0?exact+" · "+number.format(PortfolioMetrics.goldCarats(purity))+" K":exact;
 }
 void renderMetalTotals1116(LinearLayout summary,PortfolioMetrics metrics,PortfolioCharts.DonutView donut,double snapshotFx,String snapshotUnit){
  boolean any=false;for(boolean held:metrics.held)any|=held;if(!any)return;
  android.view.View divider=new android.view.View(this);divider.setBackgroundColor(0xFF302A20);LinearLayout.LayoutParams dividerParams=new LinearLayout.LayoutParams(-1,dp(1));dividerParams.setMargins(0,dp(9),0,dp(9));summary.addView(divider,dividerParams);
  LinearLayout section=new LinearLayout(this);section.setOrientation(LinearLayout.VERTICAL);section.setTag("portfolio-metal-totals-1116");summary.addView(section,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout heading=new LinearLayout(this);heading.setGravity(android.view.Gravity.CENTER_VERTICAL);section.addView(heading,new LinearLayout.LayoutParams(-1,-2));
  TextView h=new TextView(this);h.setText(tr36("Total pe fiecare metal","Total by metal"));h.setTextSize(17);h.setTextColor(0xFFE8D6B5);h.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);if(android.os.Build.VERSION.SDK_INT>=28)h.setAccessibilityHeading(true);heading.addView(h,new LinearLayout.LayoutParams(0,-2,3));
  TextView gross=new TextView(this);gross.setText(tr36("Greutate brută","Gross weight"));gross.setTextSize(11);gross.setTextColor(0xFFAAAAAA);gross.setGravity(android.view.Gravity.END);heading.addView(gross,new LinearLayout.LayoutParams(0,-2,2));
  if(expandedMetal1119>=0&&!metrics.held[expandedMetal1119]){expandedMetal1119=-1;purityPage1119=0;}
  for(int m=0;m<4;m++)if(metrics.held[m]){
   LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setTag("portfolio-metal-total-"+codes[m]);row.setPadding(dp(10),dp(10),dp(10),dp(10));row.setBackground(frame84(0xFF191919,0xFF39332A,10));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(6);section.addView(row,lp);
   int tint=rows[m].getCurrentTextColor();
   ImageView badge=metalBadgeView1120(m,31);badge.setTag("portfolio-metal-badge-1120-"+codes[m]);
   LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(31),dp(31));bp.setMarginEnd(dp(8));row.addView(badge,bp);
   LinearLayout fields=new LinearLayout(this);boolean stack=adaptive1126();fields.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);row.addView(fields,new LinearLayout.LayoutParams(0,-2,1));
   LinearLayout left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);fields.addView(left,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1));
   String name=metalName54(m),weight=grossWeight1116(metrics.grossGrams[m],Locale.getDefault());
   portfolioText1116(left,name,14,tint,true,android.view.Gravity.START);
   portfolioText1116(left,weight,12,0xFFAAAAAA,false,android.view.Gravity.START);
   LinearLayout right=new LinearLayout(this);right.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1.35f);rp.setMarginStart(dp(stack?0:5));fields.addView(right,rp);
   String money=moneyPortfolio42(metrics.partKnown[m]?metrics.parts[m]:Double.NaN);
   amount1126(portfolioText1116(right,money,14,tint,true,stack?Gravity.START:Gravity.END));
   double share=metrics.sharePercent(m);
   String detail=Double.isFinite(share)?String.format(Locale.getDefault(),"%.2f%%",share):tr36("Pondere indisponibilă","Share unavailable");
   if(metrics.partKnown[m]&&!metrics.partFresh[m]&&!metrics.known)detail=tr36("Cotație salvată","Cached quote")+" · "+detail;
   portfolioText1116(right,detail,12,0xFFAAAAAA,false,stack?Gravity.START:Gravity.END);
   row.setContentDescription(name+", "+tr36("greutate brută ","gross weight ")+weight+", "+tr36("valoare estimată ","estimated value ")+money+", "+detail);
   row.setMinimumHeight(dp(48));row.setFocusable(true);row.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES);
   android.widget.ImageView arrow=new android.widget.ImageView(this);arrow.setTag("portfolio-purity-arrow-1119-"+codes[m]);arrow.setImageDrawable(chevron118(false));arrow.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(dp(24),dp(24));ap.setMarginStart(dp(6));row.addView(arrow,ap);
   LinearLayout details=new LinearLayout(this);details.setOrientation(LinearLayout.VERTICAL);details.setTag("portfolio-purity-details-1119-"+codes[m]);details.setPadding(dp(10),dp(6),dp(10),dp(8));details.setBackground(frame84(0xFF131310,0xFF39332A,10));
   LinearLayout.LayoutParams detailParams=new LinearLayout.LayoutParams(-1,-2);detailParams.setMargins(dp(6),dp(3),dp(6),0);section.addView(details,detailParams);details.setVisibility(android.view.View.GONE);
   final int metal=m;row.setOnClickListener(v->{
    expandedMetal1119=expandedMetal1119==metal?-1:metal;purityPage1119=0;
    if(donut!=null&&metrics.partKnown[metal]&&metrics.parts[metal]>0)donut.select(metal,true);
    updatePurityPanels1119(section,metrics,snapshotFx,snapshotUnit);
   });
   left.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);right.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  }
  updatePurityPanels1119(section,metrics,snapshotFx,snapshotUnit);
 }
 void updatePurityPanels1119(LinearLayout section,PortfolioMetrics metrics,double fx,String unit){
  for(int m=0;m<4;m++){
   LinearLayout panel=section.findViewWithTag("portfolio-purity-details-1119-"+codes[m]);if(panel==null)continue;
   android.view.View row=section.findViewWithTag("portfolio-metal-total-"+codes[m]);android.widget.ImageView arrow=section.findViewWithTag("portfolio-purity-arrow-1119-"+codes[m]);
   boolean expanded=expandedMetal1119==m;arrow.setImageDrawable(chevron118(expanded));
   if(Build.VERSION.SDK_INT>=30)row.setStateDescription(getString(expanded?R.string.portfolio_expanded_1118:R.string.portfolio_collapsed_1118));
   panel.setVisibility(expanded?android.view.View.VISIBLE:android.view.View.GONE);
   if(expanded)renderPurityPage1119(panel,metrics.purityTotals.get(m),m,fx,unit);else panel.removeAllViews();
  }
 }
 void renderPurityPage1119(LinearLayout panel,java.util.List<PortfolioMetrics.PurityTotal> entries,int metal,double fx,String unit){
  panel.removeAllViews();int pages=Math.max(1,(entries.size()+PURITY_PAGE_1119-1)/PURITY_PAGE_1119);purityPage1119=Math.max(0,Math.min(pages-1,purityPage1119));
  TextView title=portfolioText1116(panel,getString(R.string.portfolio_purity_breakdown_1119),13,0xFFE8D6B5,true,android.view.Gravity.START);title.setPadding(0,dp(3),0,dp(4));
  if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
  int tint=rows[metal].getCurrentTextColor();
  for(int i=purityPage1119*PURITY_PAGE_1119;i<Math.min(entries.size(),(purityPage1119+1)*PURITY_PAGE_1119);i++){
   PortfolioMetrics.PurityTotal group=entries.get(i);LinearLayout item=new LinearLayout(this);item.setGravity(android.view.Gravity.CENTER_VERTICAL);item.setPadding(dp(3),dp(7),dp(3),dp(7));
   String suffix=Double.isFinite(group.purity)?MoneyMath.decimal(group.purity).stripTrailingZeros().toPlainString():"unknown";
   item.setTag("portfolio-purity-1119-"+codes[metal]+"-"+suffix);panel.addView(item,new LinearLayout.LayoutParams(-1,-2));
   // Reuse the original metal badge for each exact fineness group.
   ImageView badge=metalBadgeView1120(metal,26);badge.setTag("portfolio-purity-badge-1121");
   LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(26),dp(26));bp.setMarginEnd(dp(6));item.addView(badge,bp);
   LinearLayout columns=new LinearLayout(this);boolean stack=adaptive1126()||metal==0;columns.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);item.addView(columns,new LinearLayout.LayoutParams(0,-2,1));
   LinearLayout left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);columns.addView(left,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1.15f));
   portfolioText1116(left,purityLabel1119(metal,group.purity),14,tint,true,android.view.Gravity.START);
   portfolioText1116(left,grossWeight1116(group.grams,Locale.getDefault()),12,0xFFAAAAAA,false,android.view.Gravity.START);
   LinearLayout right=new LinearLayout(this);right.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1);rp.setMarginStart(dp(stack?0:6));columns.addView(right,rp);
   amount1126(portfolioText1116(right,moneyWithRate1116(group.value,fx,unit),14,group.known?tint:0xFFAAAAAA,true,stack?Gravity.START:Gravity.END));
   if(group.known&&!group.fresh)portfolioText1116(right,tr36("Cotație salvată","Cached quote"),11,0xFFAAAAAA,false,android.view.Gravity.END);
   if(i+1<Math.min(entries.size(),(purityPage1119+1)*PURITY_PAGE_1119)){android.view.View line=new android.view.View(this);line.setBackgroundColor(0xFF302A20);panel.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));}
  }
  if(pages>1)pagination1126(panel,purityPage1119,pages,-1,()->{purityPage1119--;renderPurityPage1119(panel,entries,metal,fx,unit);},()->{purityPage1119++;renderPurityPage1119(panel,entries,metal,fx,unit);},"portfolio-purity-prev-1119","portfolio-purity-next-1119");
 }
 void currencies1116(LinearLayout parent,PortfolioViewData data,double total){
  refreshFx43();
  LinearLayout row=new LinearLayout(this);parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
  for(String unit:currencies){
   Button b=button33(row,unit,()->switchPortfolioCurrency1117(unit));
   b.setTag("portfolio-currency-"+unit);b.setSelected(unit.equals(portfolio42));b.setMinWidth(0);b.setMinimumWidth(0);b.setTextSize(13);b.setPadding(dp(3),0,dp(3),0);b.setContentDescription(currencyLabel54(unit));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(2),dp(2),dp(7));b.setLayoutParams(lp);
  }
  LinearLayout other=new LinearLayout(this);parent.addView(other,new LinearLayout.LayoutParams(-1,-2));int count=0;
  for(int n=0;n<currencies.length;n++)if(!currencies[n].equals(portfolio42)){
   String amount=moneyWithRate1116(total,data.currencyFx[n],currencies[n]);
   TextView v=new TextView(this);v.setText(units1126(amount));v.setFontFeatureSettings("tnum");v.setTextSize(12);v.setTextColor(0xFFE8D6B5);v.setGravity(count++==0?android.view.Gravity.START:android.view.Gravity.END);other.addView(v,new LinearLayout.LayoutParams(0,-2,1));
  }
 }
 String moneyWithRate1116(double amount,double rate,String unit){
  if(!Double.isFinite(amount)||!QuoteEngine.positive(rate))return tr36("Indisponibil","Unavailable")+" "+unit;
  try{double converted=MoneyMath.multiply(amount,rate);return (Math.abs(converted)<.01?Insights1128.precise(converted,Locale.getDefault()):String.format(Locale.getDefault(),"%,.2f",converted))+" "+unit;}
  catch(RuntimeException e){return tr36("Indisponibil","Unavailable")+" "+unit;}
 }

 void alertCard35(LinearLayout c,int m,org.json.JSONObject x){
 int color=rows[m].getCurrentTextColor();double q=quote50(m,unit50(x)),target=target50(x);boolean above=x.optBoolean("above");

 label33(c,above?(java.util.Locale.getDefault().getLanguage().equals("ro")?"Alertă de creștere":"Price increase alert"):(java.util.Locale.getDefault().getLanguage().equals("ro")?"Alertă de scădere":"Price decrease alert"),14,0xFFAAAAAA);
 LinearLayout pair=new LinearLayout(this);boolean stack=adaptive1126();pair.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);c.addView(pair);for(int i=0;i<2;i++){LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);pair.addView(cell,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1));label33(cell,i==0?(java.util.Locale.getDefault().getLanguage().equals("ro")?"Preț actual":"Current price"):(java.util.Locale.getDefault().getLanguage().equals("ro")?"Prag stabilit":"Target price"),13,0xFFAAAAAA);label33(cell,money50(i==0?q:target,unit50(x))+"/g",18,i==0?color:Color.WHITE).setFontFeatureSettings("tnum");}
 alertProgress1127(c,m,x,q,target,above,color);
 }
 String tr36(String ro,String en){return java.util.Locale.getDefault().getLanguage().equals("ro")?ro:en;}
 void export36(boolean csv){guard1130(()->exportApproved1130(csv));}
 void exportApproved1130(boolean csv){if(!csv){password119(false);return;}android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);i.setType(csv?"text/csv":"application/json");i.addCategory(android.content.Intent.CATEGORY_OPENABLE);i.putExtra(android.content.Intent.EXTRA_TITLE,csv?"metal-prices.csv":"metal-prices-backup.json");startActivityForResult(i,csv?361:362);}
 void restore36(){android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(android.content.Intent.CATEGORY_OPENABLE);startActivityForResult(i,363);}
 @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(request==530){writeChart1130(result,data);return;}
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        android.net.Uri uri=data.getData();if(request==528){setup1128(uri);return;}if(request==454){writeAnnual45(uri);return;}if(request>=451&&request<=453){result45(request,result,data);return;}if(request==381){writePdf38(uri);return;}
        if(request==365){writeFullCsv1123(uri);return;}if(request==364){confirmExtendedBackup1122(uri);return;}if(request==362){confirmBackup1114(uri);return;}if(request==363){restoreBackup119(uri);return;}if(request!=361)return;
        FILE_WORKER1114.execute(()->{try{JSONArray a=Ledger.get(this).visible("hold33");if(a.length()>CsvPortfolio.MAX_ROWS)throw new IOException("CSV limit");CsvPortfolio.write(a,codes,getContentResolver().openOutputStream(uri,"wt"));prefs.edit().putLong("export1129",QuoteEngine.now()).apply();fileToast1114("Export realizat","Export saved");}catch(Exception e){fileToast1114("Export eșuat","Export failed");}});
    }
 android.widget.ScrollView scroll37(LinearLayout c){android.widget.ScrollView sc=new android.widget.ScrollView(this);sc.addView(c);return sc;}
 void record37(){try{PortfolioHistory.record(getApplicationContext(),prefs,QuoteEngine.now());}catch(Exception e){android.util.Log.w("MetalPrices","Portfolio history deferred");}}

 void watch38(android.view.View v){}
 boolean hidden38=false;
 void nav38(boolean show){if(nav33!=null){hidden38=false;nav33.animate().cancel();nav33.setTranslationY(0);nav33.setVisibility(android.view.View.VISIBLE);}}
 void privacy38(){if(prefs.getBoolean("privacy38",false)||prefs.getBoolean("lock40",false))getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);}
 void remember38(String result){try{org.json.JSONObject rates=new org.json.JSONObject(result).getJSONObject("rates");android.content.SharedPreferences.Editor e=prefs.edit();for(int k=0;k<4;k++){double q=rates.optDouble("RON"+codes[k])/31.1034768;if(Double.isFinite(q)&&q>0)e.putLong("last38:"+k,Double.doubleToLongBits(q));}e.putLong("last38:time",System.currentTimeMillis()).apply();}catch(Exception ignored){}}
 void sell38(int index){sell38Row(list33("hold33").optJSONObject(index));}
 void sell38Row(JSONObject selected){if(selected==null)return;
        String id=selected.optString("id119"),unit=portfolio42;double originalGrams=selected.optDouble("g");
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        EditText quantity=new EditText(this),price=new EditText(this);quantity.setInputType(8194);quantity.setText(String.valueOf(originalGrams));quantity.setHint(tr36("Greutate vândută (g)","Sold weight (g)"));price.setHint(tr36("Încasare netă ","Net proceeds ")+unit);price.setInputType(8194);form.addView(quantity);form.addView(price);
        AlertDialog dialog=new ThemedBuilder(this).setTitle(tr36("Înregistrează vânzare","Record sale")).setView(form).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Confirmă","Confirm"),null).show();
        dialog.getButton(-1).setOnClickListener(v->{try{double grams=Double.parseDouble(quantity.getText().toString().replace(',','.')),money=Double.parseDouble(price.getText().toString().replace(',','.')),fx=fx42(unit);
            if(!QuoteEngine.positive(grams)||!Double.isFinite(money)||money<0||!QuoteEngine.positive(fx)||(!"RON".equals(unit)&&!QuoteEngine.conversionFresh(QuoteEngine.read(prefs),"RON",QuoteEngine.now())))throw new Exception();
            Ledger ledger=Ledger.get(this);dialog.getButton(-1).setEnabled(false);dialog.getButton(-2).setEnabled(false);dialog.setCancelable(false);
            commit1113(()->LedgerActions.sell(ledger,id,grams,money,unit,fx,QuoteEngine.now()),()->{dialog.dismiss();show33(1);},()->{dialog.getButton(-1).setEnabled(true);dialog.getButton(-2).setEnabled(true);dialog.setCancelable(true);price.setError(tr36("Salvare eșuată; verifică datele","Save failed; check values"));});
        }catch(Exception e){price.setError(tr36("Verifică greutatea, suma și cursul valutar","Check weight, amount and FX rate"));refreshFx43();}});
    }
 void changePortfolioPage1118(boolean sales,int delta){if(sales)salesPage1111=Math.max(0,salesPage1111+delta);else holdingPage1111=Math.max(0,holdingPage1111+delta);portfolioDetailScroll1118=0;renderedPortfolioPanel1118=-1;show33(1);}
 void pageControls1111(LinearLayout parent,int count,boolean sales){int page=sales?salesPage1111:holdingPage1111;int pages=(count+PAGE1111-1)/PAGE1111;
    pagination1126(parent,page,pages,count,()->changePortfolioPage1118(sales,-1),()->changePortfolioPage1118(sales,1),"portfolio-previous-page-1118","portfolio-next-page-1118");
 }
 void pagination1126(LinearLayout parent,int page,int pages,int count,Runnable prevAction,Runnable nextAction,String prevTag,String nextTag){
  LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER_VERTICAL);parent.addView(nav);
  Button prev=button33(nav,"‹",prevAction);prev.setContentDescription(tr36("Pagina anterioară","Previous page"));prev.setTag(prevTag);prev.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));prev.setEnabled(page>0);
  TextView info=label33(nav,count<0?getString(R.string.portfolio_purity_page_1119,page+1,pages):tr36("Pagina ","Page ")+(page+1)+" / "+pages+" · "+count,13,0xFFE8D6B5);info.setGravity(Gravity.CENTER);info.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));info.setFontFeatureSettings("tnum");
  Button next=button33(nav,"›",nextAction);next.setContentDescription(tr36("Pagina următoare","Next page"));next.setTag(nextTag);next.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));next.setEnabled(page+1<pages);
 }
 void sales38(JSONArray a,double profit){if(a.length()==0)label33(extra33,getString(R.string.portfolio_empty_sales_1118),15,0xFFAAAAAA);salesPage1111=Math.min(salesPage1111,Math.max(0,(a.length()-1)/PAGE1111));if(a.length()>PAGE1111)pageControls1111(extra33,a.length(),true);for(int k=salesPage1111*PAGE1111;k<Math.min(a.length(),(salesPage1111+1)*PAGE1111);k++){org.json.JSONObject x=a.optJSONObject(k);double gain=MoneyMath.subtract(x.optDouble("sale"),x.optDouble("cost"));LinearLayout c=card33(extra33,0xFFE8D6B5);c.setTag("portfolio-sale-1118:"+k);TextView saleHeading=label33(c,metalName54(x.optInt("m"))+" · "+x.optDouble("g")+" g",17,Color.WHITE);saleHeading.setCompoundDrawables(metalBadge1120(x.optInt("m"),29),null,null,null);saleHeading.setCompoundDrawablePadding(dp(8));label33(c,(java.util.Locale.getDefault().getLanguage().equals("ro")?"Încasare: ":"Proceeds: ")+moneyPortfolio42(x.optDouble("sale"))+" · Profit: "+moneyPortfolio42(gain),15,Color.WHITE);}if(a.length()>PAGE1111)pageControls1111(extra33,a.length(),true);label33(extra33,(java.util.Locale.getDefault().getLanguage().equals("ro")?"Profit realizat: ":"Realized profit: ")+moneyPortfolio42(profit),18,0xFFE8D6B5);}
 void pdf38(){guard1130(this::pdf38Approved);}
 void pdf38Approved(){android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);i.setType("application/pdf");i.putExtra(android.content.Intent.EXTRA_TITLE,"portofoliu.pdf");startActivityForResult(i,381);}
 void writePdf38(android.net.Uri uri){
    final String unit=prefs.getString("portfolio42","RON");
    FILE_WORKER1114.execute(()->{android.graphics.pdf.PdfDocument doc=new android.graphics.pdf.PdfDocument();try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
        if(out==null)throw new IOException();PortfolioViewData data=PortfolioViewData.load(Ledger.get(this),prefs,unit);JSONArray a=data.holdings;PortfolioMetrics metrics=data.metrics;
        android.text.TextPaint paint=new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);paint.setTextSize(11);
        int pageSize=17;
        for(int offset=0;offset<Math.max(1,a.length());offset+=pageSize){android.graphics.pdf.PdfDocument.Page page=doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,offset/pageSize+1).create());android.graphics.Canvas c=page.getCanvas();
            paint.setTextSize(17);c.drawText("Metal Prices · "+tr36("Portofoliu","Portfolio")+" · "+unit,36,36,paint);paint.setTextSize(11);
            c.drawText(tr36("Capital: ","Capital: ")+moneyWithRate1116(metrics.cost,data.fx,unit)+"   "+tr36("Valoare estimată: ","Estimated value: ")+moneyWithRate1116(metrics.known?metrics.value:Double.NaN,data.fx,unit),36,57,paint);
            c.drawText(tr36("Profit / pierdere: ","Profit / loss: ")+moneyWithRate1116(metrics.known?metrics.value-metrics.cost:Double.NaN,data.fx,unit)+"   "+(metrics.fresh?"":tr36("Cotații salvate","Cached quotes")),36,73,paint);
            for(int k=offset;k<Math.min(offset+pageSize,a.length());k++){JSONObject x=a.getJSONObject(k);int m=x.getInt("m");if(m<0||m>=metrics.prices.length)continue;
                double mark=QuoteEngine.positive(metrics.prices[m])?MoneyMath.finite(MoneyMath.mark(metrics.prices[m],x.getDouble("g"),x.getDouble("p"))):Double.NaN,cost=x.getDouble("cost");
                float y=99+(k-offset)*40;
                String name=metalName54(m)+" · "+x.optString("name")+" · "+x.optString("date");
                c.drawText(android.text.TextUtils.ellipsize(name,paint,523,android.text.TextUtils.TruncateAt.END).toString(),36,y,paint);
                c.drawText(x.getDouble("g")+" g · "+purityLabel1119(m,x.getDouble("p"))+"  |  "+tr36("Cost: ","Cost: ")+moneyWithRate1116(cost,data.fx,unit),36,y+13,paint);
                c.drawText(tr36("Valoare: ","Value: ")+moneyWithRate1116(mark,data.fx,unit)+"  |  "+tr36("Profit/pierdere: ","Profit/loss: ")+moneyWithRate1116(mark-cost,data.fx,unit),36,y+26,paint);
            }
            c.drawText(String.valueOf(offset/pageSize+1),540,815,paint);doc.finishPage(page);
        }
        doc.writeTo(out);prefs.edit().putLong("export1129",QuoteEngine.now()).apply();fileToast1114("Export realizat","Export saved");
    }catch(Exception e){fileToast1114("Export eșuat","Export failed");}finally{doc.close();}});
 }


 double profit38(){java.math.BigDecimal total=java.math.BigDecimal.ZERO;JSONArray a=list33("hold33");for(int k=0;k<a.length();k++){JSONObject x=a.optJSONObject(k);double q=quote33(x.optInt("m"));if(!Double.isFinite(q))return Double.NaN;total=total.add(MoneyMath.mark(q,x.optDouble("g"),x.optDouble("p")).subtract(MoneyMath.decimal(x.optDouble("cost")),MoneyMath.MC),MoneyMath.MC);}return MoneyMath.finite(total);}
 void editAlert38(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);android.widget.Spinner kind=new android.widget.Spinner(this),metal=new android.widget.Spinner(this);kind.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{(java.util.Locale.getDefault().getLanguage().equals("ro")?"Variație față de momentul creării (%)":"Change since creation (%)"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Profit portofoliu (RON)":"Portfolio profit (RON)")}));metal.setAdapter(metalAdapter114());c.addView(kind);c.addView(metal);EditText target=new EditText(this);target.setInputType(8194);target.setHint((java.util.Locale.getDefault().getLanguage().equals("ro")?"Prag":"Threshold"));c.addView(target);android.widget.Switch above=new android.widget.Switch(this);above.setText((java.util.Locale.getDefault().getLanguage().equals("ro")?"Creștere (oprit = scădere)":"Increase (off = decrease)"));above.setChecked(true);c.addView(above);form50(c);new ThemedBuilder(this).setTitle((java.util.Locale.getDefault().getLanguage().equals("ro")?"Alertă nouă":"New alert")).setView(c).setNegativeButton((java.util.Locale.getDefault().getLanguage().equals("ro")?"Anulează":"Cancel"),null).setPositiveButton((java.util.Locale.getDefault().getLanguage().equals("ro")?"Salvează":"Save"),(d,w)->{try{double v=Double.parseDouble(target.getText().toString().replace(',','.')),q=quote33(metal.getSelectedItemPosition());if(!Double.isFinite(v)||v<=0||(!Double.isFinite(q)&&kind.getSelectedItemPosition()==0))throw new Exception();org.json.JSONArray a=list33("alerts38");a.put(new org.json.JSONObject().put("kind",kind.getSelectedItemPosition()).put("m",metal.getSelectedItemPosition()).put("base",Double.isFinite(q)?q:0).put("v",v).put("above",above.isChecked()));save33("alerts38",a);if(android.os.Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},38);show33(2);}catch(Exception e){android.widget.Toast.makeText(this,(java.util.Locale.getDefault().getLanguage().equals("ro")?"Prag sau cotație invalidă":"Invalid threshold or quote"),android.widget.Toast.LENGTH_SHORT).show();}}).show();}
 void showAlerts38(){org.json.JSONArray a=list33("alerts38");for(int k=0;k<a.length();k++){final int index=k;org.json.JSONObject x=a.optJSONObject(k);LinearLayout c=card33(extra33,0xFFE8D6B5);label33(c,(x.optInt("kind")==0?metalName54(x.optInt("m"))+" · "+x.optDouble("v")+"%":"Profit · "+money33(x.optDouble("v")))+(x.optBoolean("above")?" ↑":" ↓"),17,Color.WHITE);button33(c,(java.util.Locale.getDefault().getLanguage().equals("ro")?"Șterge":"Delete"),()->{a.remove(index);save33("alerts38",a);show33(2);});}}
 void alerts38(){org.json.JSONArray a=list33("alerts38");for(int k=0;k<a.length();k++){try{org.json.JSONObject x=a.getJSONObject(k);double q=x.optInt("kind")==0?100*(quote33(x.optInt("m"))/x.optDouble("base")-1):profit38();if(!Double.isFinite(q))continue;boolean hit=x.optBoolean("above")?q>=x.optDouble("v"):q<=-x.optDouble("v");if(hit&&!x.optBoolean("fired")){android.app.NotificationManager nm=(android.app.NotificationManager)getSystemService(NOTIFICATION_SERVICE);nm.createNotificationChannel(new android.app.NotificationChannel("prices38",(java.util.Locale.getDefault().getLanguage().equals("ro")?"Alerte procentuale și profit":"Percentage and profit alerts"),android.app.NotificationManager.IMPORTANCE_HIGH));if(android.os.Build.VERSION.SDK_INT<33||checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED){android.app.Notification.Builder b=new android.app.Notification.Builder(this,"prices38");nm.notify(3800+k,b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle((java.util.Locale.getDefault().getLanguage().equals("ro")?"Metal Prices · Prag atins":"Metal Prices · Threshold reached")).setContentText(x.optInt("kind")==0?String.format(java.util.Locale.getDefault(),"%.2f%%",q):money33(q)).setAutoCancel(true).build());x.put("fired",true);}}else if(!hit)x.put("fired",false);}catch(Exception ignored){}}save33("alerts38",a);}
 void settings39(){label33(extra33,tr36("Setări","Settings"),24,Color.WHITE);
 LinearLayout sources=section1126(card33(extra33,0xFFE8D6B5),"settings-sources",tr36("Surse de cotații","Quote sources"),true);android.widget.Switch auto=new android.widget.Switch(this);auto.setText(tr36("Schimbare automată a sursei","Automatic source fallback"));auto.setChecked(prefs.getBoolean("auto44",true));sources.addView(auto);modern46(auto);auto.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("auto44",on).apply());settings47(sources);button33(sources,tr36("Cheie opțională GoldPrice.dev","Optional GoldPrice.dev key"),this::goldPriceKey1123);label33(sources,tr36("Surse automate disponibile:","Available automatic sources:"),14,0xFFE8D6B5);for(int i=0;i<providers.length;i++)label33(sources,providers[i]+" · "+(eligible76(i)?tr36("Disponibilă","Eligible"):tr36("Necesită cheie API","API key required")),13,0xFFE8D6B5);
 apiPanel1124=card33(extra33,0xFFE8D6B5);apiPanel1124.setTag("api-diagnostic-1124");renderApiDiagnostics1124();
 LinearLayout lang=section1126(card33(extra33,0xFFE8D6B5),"settings-language",tr36("Limba aplicației","App language"),false);
 String current=Locale.getDefault().getLanguage();LinearLayout languageRow=new LinearLayout(this);lang.addView(languageRow);
 Button ro=button33(languageRow,"Română",()->language39("ro")),en=button33(languageRow,"English",()->language39("en"));
 ro.setSelected(current.equals("ro"));en.setSelected(current.equals("en"));actionStyle1126(ro,ro.isSelected(),false,false);actionStyle1126(en,en.isSelected(),false,false);equalActions1126(languageRow,ro,en);
 LinearLayout sec=section1126(card33(extra33,0xFFE8D6B5),"settings-security",tr36("Securitate","Security"),false);android.widget.Switch lock=new android.widget.Switch(this);lock.setText(tr36("Autentificare biometrică sau PIN","Biometric or PIN authentication"));lock.setChecked(prefs.getBoolean("lock40",false));sec.addView(lock);modern46(lock);lock.setOnCheckedChangeListener((b,on)->{if(changing40)return;authenticate40(()->{prefs.edit().putBoolean("lock40",on).apply();arm1128();privacy38();if(!on&&shield40!=null){android.view.ViewGroup parent=(android.view.ViewGroup)shield40.getParent();if(parent!=null)parent.removeView(shield40);shield40=null;}},()->{changing40=true;lock.setChecked(!on);changing40=false;});});android.widget.Switch privacy=new android.widget.Switch(this);privacy.setText(tr36("Blochează capturile de ecran","Block screenshots"));privacy.setChecked(prefs.getBoolean("privacy38",false));sec.addView(privacy);modern46(privacy);privacy.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("privacy38",on).apply();privacy38();});
 LinearLayout appearance=section1126(card33(extra33,0xFFE8D6B5),"settings-appearance",tr36("Aspect și feedback","Appearance and feedback"),false);
 android.widget.Switch haptic=new android.widget.Switch(this);haptic.setText(tr36("Feedback haptic","Haptic feedback"));haptic.setChecked(prefs.getBoolean("haptic1126",true));appearance.addView(haptic);modern46(haptic);haptic.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("haptic1126",on).apply());
 LinearLayout data=section1126(card33(extra33,0xFFE8D6B5),"settings-data",tr36("Date și backup","Data and backup"),false);button33(data,tr36("Backup local","Local backup"),()->export36(false));button33(data,tr36("Backup extins criptat","Extended encrypted backup"),this::pickExtendedBackup1122);button33(data,tr36("Restaurare date","Restore data"),()->restore36());button33(data,"Import CSV",()->pick45(451,"text/*"));button33(data,"Export CSV",()->export36(true));button33(data,tr36("Export CSV complet","Full CSV export"),this::pickFullCsv1123);button33(data,"Export PDF",()->pdf38());button33(data,tr36("Raport anual PDF","Annual PDF report"),()->annual45());backupTools1128(data,sec);button33(extra33,tr36("ⓘ Despre aplicație","ⓘ About"),()->about54());}
 // Premium compact API diagnostics: no credentials or raw response payloads are rendered.
 LinearLayout apiPanel1124;boolean apiBusy1124;String apiNote1124="";
 static final int API_GREEN1124=0xFF72D7A7,API_AMBER1124=0xFFEAC875,API_GRAY1124=0xFFAAAAAA;
 String apiDate1124(long when){return when>0?java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.MEDIUM).format(new Date(when)):"—";}
 String apiReason1124(String reason){
    switch(reason){
      case "AUTH":return tr36("Acces respins (401/403)","Access rejected (401/403)");
      case "LIMIT":return tr36("Limită API (429)","API rate limit (429)");
      case "HTTP":return tr36("Eroare HTTP","HTTP error");
      case "NETWORK":return tr36("Rețea sau răspuns nevalid","Network or invalid response");
      case "EMPTY":return tr36("Fără cotații valide","No valid quotes");
      case "KEY":return tr36("Lipsește cheia API","API key missing");
      case "COOLDOWN":return tr36("Pauză între cereri / reîncercare","Request cooldown / retry");
      case "DAILY":return tr36("Referință zilnică deja solicitată","Daily reference already requested");
      case "TIMEOUT":return tr36("Timp de verificare depășit","Check deadline exceeded");
      case "CONFIG":return tr36("Configurare modificată","Configuration changed");
      case "OLDER":return tr36("Cotația sursei selectate este mai veche","Selected quote is older");
      case "NO_METAL":return tr36("Sursa nu a returnat acest metal","Source did not return this metal");
      case "OFFLINE":return tr36("Rețea indisponibilă · date salvate","Offline · cached data");
      case "FALLBACK":return tr36("Sursă de rezervă","Fallback source");
      case "OTHER_SAVED":return tr36("Sursă anterioară · cotație păstrată","Previous source · quote retained");
      case "PROBE_ONLY":return tr36("Test separat · cotația activă nu a fost modificată","Separate test · active quote unchanged");
      case "SAVED":return tr36("Cotație salvată / zilnică","Saved / daily quote");
      case "UNAVAILABLE":return tr36("Cotație indisponibilă","Quote unavailable");
      case "UNVERIFIED":return tr36("Sursă selectată încă neverificată","Selected source not yet checked");
      default:return "";
    }
 }
 String apiSource1124(int i){return i>=0&&i<providers.length?providers[i]:tr36("Necunoscută","Unknown");}
 void apiDivider1124(LinearLayout parent){View line=new View(this);line.setBackgroundColor(0xFF39332A);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.setMargins(0,dp(6),0,dp(6));parent.addView(line,lp);}
 TextView apiChip1124(LinearLayout parent,String text,int color){
    TextView badge=new TextView(this);badge.setText(text);badge.setTextColor(color);badge.setTextSize(12);badge.setGravity(Gravity.CENTER);badge.setPadding(dp(9),dp(6),dp(9),dp(6));
    badge.setBackground(frame84(color==API_GREEN1124?0xFF163328:color==API_AMBER1124?0xFF342A17:0xFF242424,color==API_GREEN1124?0xFF275740:color==API_AMBER1124?0xFF66512C:0xFF414141,12));
    parent.addView(badge,new LinearLayout.LayoutParams(-2,-2));return badge;
 }
 void apiMetric1124(LinearLayout parent,String title,String value,int color){
    LinearLayout row=new LinearLayout(this);boolean stack=adaptive1126();row.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);row.setGravity(stack?Gravity.START:Gravity.CENTER_VERTICAL);row.setPadding(0,dp(3),0,dp(3));parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
    TextView name=new TextView(this);name.setText(title);name.setTextColor(0xFFD8D8D8);name.setTextSize(14);name.setPadding(0,dp(4),dp(7),dp(4));row.addView(name,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1));
    apiChip1124(row,value,color);
 }
 void renderApiDiagnostics1124(){
    LinearLayout panel=apiPanel1124;if(panel==null||tab33!=3||panel.getParent()==null)return;
    lastApi1129=prefs.getString(QuoteEngine.CACHE,"");panel.removeAllViews();TextView title=label33(panel,tr36("Diagnostic API","API diagnostics"),21,0xFFE8D6B5);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);title.setPadding(0,dp(2),0,dp(8));MetalStyle1127.decorate(title,"diagnostics",dp(22));
    JSONObject root=QuoteEngine.read(prefs);long now=QuoteEngine.now(),rev=ProviderBackoff.revision(prefs,provider);boolean online=!offline45();
    JSONObject attempt=ProviderDiagnostics1124.attempt(root,provider,rev),decision=ProviderDiagnostics1124.decision(root,provider,rev);
    String keyState=ProviderDiagnostics1124.keyState(provider,keys[provider]!=null&&!keys[provider].trim().isEmpty(),attempt);
    String keyLabel=keyState.equals("VALID")?tr36("Validă","Valid"):keyState.equals("REJECTED")?tr36("Acces respins","Access rejected"):keyState.equals("MISSING")?tr36("Lipsește","Missing"):keyState.equals("PUBLIC")?tr36("Nu necesită","Not required"):tr36("Neverificată","Unverified");
    apiMetric1124(panel,tr36("Sursă selectată","Selected source"),apiSource1124(provider),API_AMBER1124);
    apiMetric1124(panel,tr36("Cheie API","API key"),keyLabel,keyState.equals("VALID")||keyState.equals("PUBLIC")?API_GREEN1124:API_AMBER1124);
    String state=attempt.optString("state",ProviderDiagnostics1124.NEVER);
    int received=QuoteEngine.obj(attempt,"received").length();boolean recent=attempt.optLong("at")>0&&now-attempt.optLong("at")>=0&&now-attempt.optLong("at")<=15*60_000L;
    String connection=apiBusy1124?tr36("Verificare…","Checking…"):!online?tr36("Offline","Offline"):state.equals(ProviderDiagnostics1124.NEVER)?tr36("Neverificată","Unchecked"):received>0?(recent?tr36("Activă","Active"):tr36("Verificată anterior","Previously checked")):tr36("Indisponibilă","Unavailable");
    apiMetric1124(panel,tr36("Conexiune","Connection"),connection,online&&!apiBusy1124&&received>0&&recent?API_GREEN1124:API_AMBER1124);
    if(attempt.optLong("elapsed",-1)>=0)apiMetric1124(panel,tr36("Timp răspuns (total)","Response time (total)"),attempt.optLong("elapsed")+" ms",API_GRAY1124);
    if(attempt.optLong("at")>0){label33(panel,tr36("Ultima verificare: ","Last check: ")+apiDate1124(attempt.optLong("at"))+" · "+received+"/4",12,API_GRAY1124);}
    String skip=decision.optString("state").equals(ProviderDiagnostics1124.SKIPPED)?apiReason1124(decision.optString("reason")):apiReason1124(attempt.optString("reason"));
    if(!skip.isEmpty())label33(panel,skip,13,API_AMBER1124);
    if(!apiNote1124.isEmpty())label33(panel,apiNote1124,13,API_AMBER1124);
    Button test=button33(panel,apiBusy1124?tr36("Se verifică…","Checking…"):tr36("Testează conexiunea API","Test API connection"),()->runApiProbe1124(new int[]{provider},null));test.setGravity(Gravity.CENTER);actionStyle1126(test,true,false,false);test.setEnabled(!apiBusy1124);test.setTag("api-test-1124");
    Button compare=button33(panel,tr36("Compară cotațiile furnizorilor","Compare provider quotes"),this::chooseApiComparison1124);compare.setTag("api-compare-1124");compare.setEnabled(!apiBusy1124);
    QuoteEngine.Snapshot snapshot=new QuoteEngine.Snapshot(root);
    String displayUnit=QuoteEngine.positive(snapshot.fx(currency))?currency:"USD";
    fxNote1127(panel,snapshot,displayUnit);
    stats1127(panel,root,provider,rev);
    toggle1129(panel,"best1129",tr36("Auto · alege pe metal după vechime, disponibilitate și latență","Auto · choose per metal by age, availability and latency"));
    if(ProviderDiagnostics1124.supportsKey(provider))
        label33(panel,tr36("Cheia autorizează accesul. Aceeași cotație poate rămâne dacă prețul nu s-a schimbat, este salvat sau vine de la altă sursă.",
                "Keys authorize access. An unchanged, cached or fallback quote may stay the same."),12,API_GRAY1124);
    apiDivider1124(panel);
    label33(panel,tr36("Sursa prețului afișat · pe metal","Displayed price source · by metal"),14,0xFFE8D6B5);
    for(int m=0;m<codes.length;m++){
        String code=codes[m];JSONObject active=QuoteEngine.obj(QuoteEngine.obj(root,"metals"),code),selected=ProviderDiagnostics1124.quote(root,provider,code),observed=QuoteEngine.obj(QuoteEngine.obj(attempt,"received"),code);
        boolean actual=QuoteEngine.positive(active.optDouble("usd")),got=QuoteEngine.positive(observed.optDouble("usd")),cached=QuoteEngine.positive(selected.optDouble("usd"));
        String reason=apiReason1124(ProviderDiagnostics1124.mismatch(root,provider,code,rev,prefs.getBoolean("auto44",true),online,now));
        LinearLayout item=card33(panel,0xFFE8D6B5);item.setPadding(dp(9),dp(6),dp(9),dp(6));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);item.addView(row,new LinearLayout.LayoutParams(-1,-2));
        ImageView badge=metalBadgeView1120(m,34);row.addView(badge,new LinearLayout.LayoutParams(dp(34),dp(34)));
        LinearLayout names=new LinearLayout(this);names.setOrientation(LinearLayout.VERTICAL);names.setPadding(dp(8),0,dp(3),0);row.addView(names,new LinearLayout.LayoutParams(0,-2,1));
        TextView metal=label33(names,metalName54(m),15,0xFFE8D6B5);metal.setPadding(0,0,0,dp(2));metal.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        TextView source=label33(names,actual?apiSource1124(active.optInt("source",-1)):tr36("Indisponibil","Unavailable"),13,API_GRAY1124);source.setPadding(0,0,0,0);source.setTag("api-effective-1124-"+code);
        if(actual){TextView age=label33(names,ageOf1128(code,root,now),12,API_GRAY1124);age.setPadding(0,0,0,0);age.setTag("age1129"+code);}
        String receivedLabel=got?tr36("Recepționat","Received"):cached?tr36("Salvat","Cached"):tr36("Fără date","No data");
        boolean same=actual&&cached&&active.optInt("source",-1)==provider&&QuoteEngine.marketTime(active)==QuoteEngine.marketTime(selected);
        LinearLayout status=new LinearLayout(this);status.setOrientation(LinearLayout.VERTICAL);item.addView(status);
        label33(status,tr36("Sursa testată","Tested source"),11,API_GRAY1124).setPadding(dp(3),dp(3),0,0);apiChip1124(status,receivedLabel,got&&same?API_GREEN1124:cached||got?API_AMBER1124:API_GRAY1124);
        if(!reason.isEmpty()){TextView why=label33(item,reason,12,API_AMBER1124);why.setPadding(dp(3),dp(3),dp(3),dp(2));}
        LinearLayout details=section1126(item,"api-metal-"+code,tr36("Detalii cotații","Quote details"),false);
        if(actual)label33(details,tr36("Cotație afișată: ","Displayed quote: ")+apiPrice1124(active,displayUnit,snapshot.fx(displayUnit))+" · "+apiDate1124(QuoteEngine.marketTime(active)),12,API_GRAY1124).setTag("display-price-1127-"+code);
        if(cached)label33(details,tr36("Sursa selectată: ","Selected source: ")+apiPrice1124(selected,displayUnit,snapshot.fx(displayUnit))+" · "+apiDate1124(QuoteEngine.marketTime(selected))+"\n"+tr36("Recepție: ","Received: ")+apiDate1124(selected.optLong("fetched")),12,API_GRAY1124);
        if(!actual&&!cached)label33(details,tr36("Nicio cotație disponibilă","No quotes available"),12,API_GRAY1124);
    }
 }
 String apiPrice1124(JSONObject quote,String unit,double fx){double v=quote.optDouble("usd")*fx/QuoteEngine.OZ;return QuoteEngine.positive(v)?String.format(java.util.Locale.getDefault(),"%,.3f %s/g",v,unit):"—";}
 void chooseApiComparison1124(){
    new ThemedBuilder(this).setTitle(tr36("Compară cotațiile","Compare quotes")).setItems(new String[]{metalName54(0),metalName54(1),metalName54(2),metalName54(3)},(d,m)->showApiComparison1124(m)).show();
 }
 void showApiComparison1124(int metal){
    if(isDestroyed()||isFinishing())return;
    JSONObject root=QuoteEngine.read(prefs);QuoteEngine.Snapshot snap=new QuoteEngine.Snapshot(root);String unit=QuoteEngine.positive(snap.fx(currency))?currency:"USD";double fx=snap.fx(unit);
    LinearLayout all=new LinearLayout(this);all.setOrientation(LinearLayout.VERTICAL);all.setPadding(dp(5),dp(5),dp(5),dp(5));
    label33(all,tr36("Aceeași unitate, aceeași monedă. Datele pot avea ore diferite; referințele zilnice nu sunt spot.","Same unit and currency. Market times may differ; daily references are not spot."),13,API_GRAY1124);
    fxNote1127(all,snap,unit);
    long now=QuoteEngine.now();JSONObject active=QuoteEngine.obj(QuoteEngine.obj(root,"metals"),codes[metal]);
    double median=Insights1127.median(root,codes[metal],now);
    if(!Double.isFinite(median))label33(all,tr36("Sunt necesare cel puțin trei cotații spot actuale pentru a verifica abaterile.","At least three fresh spot quotes are needed to check for outliers."),12,API_GRAY1124);
    else label33(all,tr36("Avertizare la abateri de minimum 5% față de mediana a cel puțin trei cotații spot actuale.","Warnings flag deviations of at least 5% from the median of three or more fresh spot quotes."),12,API_GRAY1124);
    for(int i=0;i<providers.length;i++){
        JSONObject q=ProviderDiagnostics1124.quote(root,i,codes[metal]);LinearLayout item=card33(all,0xFFE8D6B5);
        label33(item,apiSource1124(i)+(active.optInt("source",-1)==i?tr36(" · Activă"," · Active"):"")+(provider==i?tr36(" · Selectată"," · Selected"):""),15,0xFFE8D6B5);
        amount1126(label33(item,apiPrice1124(q,unit,fx),20,Color.WHITE));
        comparison1127(item,q,active,median,now);
        stats1127(item,root,i,ProviderBackoff.revision(prefs,i));
        if(QuoteEngine.positive(q.optDouble("usd"))){String freshness=i==QuoteEngine.DAILY_SOURCE?(Insights1127.dailyOld(QuoteEngine.marketTime(q),now)?tr36("Referință zilnică veche","Old daily reference"):tr36("Referință zilnică","Daily reference")):QuoteEngine.fresh(q,now)?tr36("Spot actual","Current spot"):tr36("Salvat / vechi","Cached / stale");label33(item,freshness+" · "+age1127(QuoteEngine.marketTime(q),now)+" · "+apiDate1124(QuoteEngine.marketTime(q))+"\n"+tr36("Recepție: ","Received: ")+apiDate1124(q.optLong("fetched")),12,API_GRAY1124);}
        final int source=i;Button single=button33(item,tr36("Testează sursa","Test source"),()->askApiProbe1124(new int[]{source},metal));single.setEnabled(!apiBusy1124);
    }
    AlertDialog d=new ThemedBuilder(this).setTitle(tr36("Comparație · ","Comparison · ")+metalName54(metal)).setView(scroll37(all)).setNegativeButton(tr36("Închide","Close"),null).setPositiveButton(tr36("Verifică toate","Check all"),(dialog,w)->{int[] sources=new int[QuoteEngine.SOURCE_COUNT];for(int i=0;i<sources.length;i++)sources[i]=i;askApiProbe1124(sources,metal);}).show();
    // Individual provider testing closes the comparison before confirming; return after completion.
    apiComparison1124=d;d.setOnDismissListener(dialog->{if(apiComparison1124==d)apiComparison1124=null;});
 }
 AlertDialog apiComparison1124;
 void askApiProbe1124(int[] sources,int metal){
    if(apiComparison1124!=null)apiComparison1124.dismiss();
    new ThemedBuilder(this).setTitle(tr36("Verificare API","API check")).setMessage(tr36("Verificarea folosește cereri API și poate consuma cota furnizorului. Se respectă limitele și pauzele. Cotațiile active și alertele nu sunt modificate de comparație.","Checks use API requests and may consume provider quota. Rate limits and cooldowns are respected. Active quotes and alerts are not changed by comparison.")).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Verifică","Check"),(d,w)->runApiProbe1124(sources,()->showApiComparison1124(metal))).show();
 }
 void runApiProbe1124(int[] sources,Runnable finished){
    if(apiBusy1124)return;if(offline45()){apiNote1124=tr36("Rețea indisponibilă. Datele salvate sunt păstrate.","Network unavailable. Saved data retained.");renderApiDiagnostics1124();return;}
    apiBusy1124=true;apiNote1124="";renderApiDiagnostics1124();
    worker119.execute(()->{long status=-2;try{status=RefreshCoordinator.probe1124(prefs,sources,true);}catch(InterruptedException e){Thread.currentThread().interrupt();}catch(Exception ignored){}
        long wait=status;runOnUiThread(()->{apiBusy1124=false;if(isDestroyed()||isFinishing())return;apiNote1124=wait>0?tr36("Reîncearcă peste ","Retry in ")+wait+" s":wait==-1?tr36("Verificare omisă · vezi motivul","Check skipped · see reason"):wait==0?tr36("Verificare terminată · consultă rezultatele","Check finished · see results"):tr36("Verificare indisponibilă · date păstrate","Check unavailable · saved data retained");renderApiDiagnostics1124();if(finished!=null&&tab33==3&&visible)finished.run();});
    });
 }
 void goldPriceKey1123(){
    EditText field=backupPasswordField1122();field.setHint(tr36("Cheie proprie (opțional)","Your own key (optional)"));
    AlertDialog d=new ThemedBuilder(this).setTitle("GoldPrice.dev").setMessage(tr36("Cheia proprie reduce dependența de limita IP. Fără cheie, sursa rămâne disponibilă în regim public. Câmp gol elimină cheia.","Your own key reduces shared-IP quota dependence. Without a key, public access remains available. Leave blank to remove the key.")).setView(field).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Salvează","Save"),(dialog,w)->{String token=field.getText().toString().trim();field.setText("");if(KeyVault.save(prefs,4,token)){keys[4]=token;reset();}else toast45(tr36("Cheia nu a putut fi salvată","Key storage failed"));}).show();securePassword1114(d);
 }
 void language39(String language){getSharedPreferences("language39",0).edit().putString("lang",language).apply();java.util.Locale.setDefault(new java.util.Locale(language));recreate();}
 @Override protected void attachBaseContext(android.content.Context base){String language=base.getSharedPreferences("language39",0).getString("lang","ro");java.util.Locale locale=new java.util.Locale(language);java.util.Locale.setDefault(locale);android.content.res.Configuration config=new android.content.res.Configuration(base.getResources().getConfiguration());config.setLocale(locale);super.attachBaseContext(base.createConfigurationContext(config));}
 boolean changing40=false,authenticating40=false,gateScheduled40=false;
 android.view.View shield40;
 void authenticate40(Runnable ok,Runnable fail){if(authenticating40)return;android.app.KeyguardManager km=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);if(km==null||!km.isDeviceSecure()||android.os.Build.VERSION.SDK_INT<30){android.widget.Toast.makeText(this,tr36("Configurează un PIN de sistem pe Android 11 sau mai nou","Set a device PIN on Android 11 or newer"),android.widget.Toast.LENGTH_LONG).show();fail.run();return;}authenticating40=true;try{new android.hardware.biometrics.BiometricPrompt.Builder(this).setTitle("Metal Prices").setSubtitle(tr36("Confirmă identitatea","Confirm your identity")).setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG|android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL).build().authenticate(new android.os.CancellationSignal(),getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){@Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result){authenticating40=false;ok.run();}@Override public void onAuthenticationError(int code,CharSequence msg){authenticating40=false;fail.run();}});}catch(Exception e){authenticating40=false;fail.run();}}
 void ensureShield40(){
  android.widget.FrameLayout content=findViewById(android.R.id.content);
  if(content==null)return;
  if(shield40==null){shield40=brand42(true);shield40.setBackgroundColor(Color.BLACK);shield40.setClickable(true);shield40.setFocusable(true);content.addView(shield40,new android.widget.FrameLayout.LayoutParams(-1,-1));shield40.setElevation(dp(100));}
  shield40.bringToFront();
 }
 void gate40(){
  if(prefs==null||!prefs.getBoolean("lock40",false)||authenticating40||gateScheduled40||isFinishing()||isDestroyed())return;
  ensureShield40();if(shield40==null)return;
  gateScheduled40=true;
  shield40.postOnAnimation(()->{gateScheduled40=false;if(isFinishing()||isDestroyed()||shield40==null)return;shield40.bringToFront();authenticate40(()->{if(shield40!=null){android.view.ViewGroup parent=(android.view.ViewGroup)shield40.getParent();if(parent!=null)parent.removeView(shield40);shield40=null;arm1128();routeAlert1127();}},()->finish());});
 }
 @Override protected void onStop(){started1112=false;if(page!=null&&prefs!=null&&prefs.getBoolean("lock40",false)&&!authenticating40&&!isFinishing())ensureShield40();super.onStop();}
 @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){super.onRequestPermissionsResult(requestCode,permissions,results);if(requestCode==33&&results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED&&!isFinishing()&&!isDestroyed()&&page!=null)checkAlerts33();}

 @Override protected void onStart(){super.onStart();started1112=true;if(page==null)return;privacy38();schedule47();gate40();}
 Button source44;
 long fallbackTime44=0;int attempts44=0;
 boolean eligible76(int n){return n>=0&&n<providers.length&&(n==1||n>=4||(n<keys.length&&keys[n]!=null&&!keys[n].trim().isEmpty()));}
 void fallback44(int failed,String base){/* selector remains the preferred source */}
 void remember44(String base,String raw){/* legacy cache writes disabled */}
 String cached44(String base){return QuoteEngine.rates(prefs,base);}

 boolean offline45(){android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);if(cm==null)return false;android.net.Network n=cm.getActiveNetwork();return n==null;}
 void toast45(String text){android.widget.Toast.makeText(this,text,android.widget.Toast.LENGTH_LONG).show();}
 void settings45(){}
 void portfolioTools45(){
  LinearLayout c=card33(extra33,0xFFE8D6B5);boolean hidden=prefs.getBoolean("hide45",false);
  if(hidden){button33(c,tr36("Arată portofoliul","Show portfolio"),()->{prefs.edit().putBoolean("hide45",false).apply();show33(1);});return;}
  LinearLayout body=section1126(c,"tools",tr36("Instrumente","Tools"),false);
  row46(body,new String[]{"inventory","calendar"},new String[]{tr36("Inventar","Inventory"),tr36("Calendar","Calendar")},new Runnable[]{this::inventory45,this::calendar45});
  row46(body,new String[]{"statistics","sale"},new String[]{tr36("Statistici","Statistics"),tr36("Vânzare","Sale")},new Runnable[]{this::stats45,()->simulate45(false)});
  MetalStyle1127.decorate(button33(body,tr36("Scenarii de preț","Price scenarios"),()->simulate45(true)),"scenario",dp(20));
 }
 void info45(String title,String message){new ThemedBuilder(this).setTitle(title).setMessage(message).setPositiveButton("OK",null).show();}
 double value45(org.json.JSONObject x){return quote33(x.optInt("m"))*x.optDouble("g")*x.optDouble("p")/1000;}
 void stats45(){org.json.JSONArray a=list33("hold33");StringBuilder b=new StringBuilder();for(int m=0;m<4;m++){double cost=0,val=0,grams=0;for(int i=0;i<a.length();i++){org.json.JSONObject x=a.optJSONObject(i);if(x.optInt("m")!=m)continue;cost+=x.optDouble("cost");val+=value45(x);grams+=x.optDouble("g")*x.optDouble("p")/1000;}if(grams>0)b.append(metalName54(m)).append("\n").append(moneyPortfolio42(val)).append(" | ").append(cost>0&&Double.isFinite(val)?String.format(java.util.Locale.getDefault(),"%+.2f%%",100*(val-cost)/cost):"—").append("\n").append(tr36("Cost mediu/g: ","Average cost/g: ")).append(moneyPortfolio42(cost/grams)).append("\n\n");}info45(tr36("Statistici","Statistics"),b.length()==0?"—":b.toString());}
 void calendar45(){showPortfolioTool1125(false);}
 // Each request owns one already-visible modal. Loading never opens a second window.
 // Unlike the overview refresh, a same-tab redraw must not cancel an open tool.
 AlertDialog portfolioToolDialog1125;
 java.util.concurrent.Future<?> portfolioToolLoad1125;
 final java.util.concurrent.ThreadPoolExecutor portfolioToolWorker1125=new java.util.concurrent.ThreadPoolExecutor(1,1,30,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.ArrayBlockingQueue<>(1));
 void closePortfolioTool1125(){
    AlertDialog old=portfolioToolDialog1125;portfolioToolDialog1125=null;updateSale1128=null;
    if(portfolioToolLoad1125!=null){portfolioToolLoad1125.cancel(true);portfolioToolLoad1125=null;}
    portfolioToolWorker1125.purge();
    if(old!=null&&old.isShowing())old.dismiss();
 }
 boolean currentPortfolioTool1125(AlertDialog dialog){return portfolioToolDialog1125==dialog&&dialog.isShowing()&&visible&&!isFinishing()&&!isDestroyed()&&tab33==1&&portfolioPanel1118==0&&shield40==null&&!prefs.getBoolean("hide45",false);}
 void showPortfolioTool1125(boolean inventory){
    if(!visible||isFinishing()||isDestroyed()||tab33!=1||portfolioPanel1118!=0||shield40!=null||prefs.getBoolean("hide45",false))return;
    if(portfolioToolDialog1125!=null&&portfolioToolDialog1125.isShowing())return;
    closePortfolioTool1125();
    final String unit=portfolio42,unknown=tr36("Dată necunoscută","Unknown date"),unavailable=tr36("Indisponibil","Unavailable");
    final Locale locale=getResources().getConfiguration().getLocales().get(0);
    final String[] metals=metalNames119();
    LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(16),dp(8),dp(16),dp(8));
    TextView state=new TextView(this);state.setText(tr36("Se încarcă…","Loading…"));state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);state.setPadding(dp(8),dp(12),dp(8),dp(12));panel.addView(state);
    ListView list=new ListView(this);list.setTag("portfolio-tool-list-1125");list.setVisibility(View.GONE);list.setDivider(new android.graphics.drawable.ColorDrawable(0xFF30343B));list.setDividerHeight(dp(1));
    panel.addView(list,new LinearLayout.LayoutParams(-1,-2));
    AlertDialog dialog=new ThemedBuilder(this).setTitle(inventory?tr36("Inventar","Inventory"):tr36("Calendarul achizițiilor","Purchase calendar")).setView(panel).setPositiveButton("OK",null).show();
    portfolioToolDialog1125=dialog;
    dialog.setOnDismissListener(d->{if(portfolioToolDialog1125==dialog)closePortfolioTool1125();});
    portfolioToolLoad1125=portfolioToolWorker1125.submit(()->{try{
        JSONArray holdings=Ledger.get(this).visible("hold33");
        final String[] names;
        if(inventory){
            names=new String[holdings.length()];
            for(int i=0;i<names.length;i++){
                if(Thread.currentThread().isInterrupted())return;
                JSONObject x=holdings.getJSONObject(i);int m=x.optInt("m",-1);
                names[i]=(m>=0&&m<metals.length?metals[m]:"")+" · "+x.optString("name")+" · "+x.optDouble("g")+" g";
            }
        }else names=PurchaseCalendar1125.rows(holdings,unit,QuoteEngine.ronFx(prefs,unit),locale,unknown,unavailable);
        if(Thread.currentThread().isInterrupted())return;
        runOnUiThread(()->{
            if(!currentPortfolioTool1125(dialog))return;
            if(names.length==0){state.setText(inventory?tr36("Inventar gol","Empty inventory"):"—");return;}
            state.setVisibility(View.GONE);list.setVisibility(View.VISIBLE);
            list.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,names){
                @Override public View getView(int position,View convertView,android.view.ViewGroup parent){
                    View row=super.getView(position,convertView,parent);tintDialog(row);return row;
                }
                @Override public boolean isEnabled(int position){return inventory;}
                @Override public boolean areAllItemsEnabled(){return inventory;}
            });
            // Let the list virtualize long histories/inventories instead of laying out every row.
            list.getLayoutParams().height=(int)Math.min((long)dp(64)*names.length,Math.max(dp(96),getResources().getDisplayMetrics().heightPixels/2));list.requestLayout();
            if(inventory)list.setOnItemClickListener((parent,row,index,id)->{
                if(!currentPortfolioTool1125(dialog))return;
                JSONObject holding=holdings.optJSONObject(index);if(holding==null)return;
                closePortfolioTool1125();inventoryActions1125(holding,names[index]);
            });
        });
    }catch(InterruptedException e){Thread.currentThread().interrupt();}
    catch(Exception e){runOnUiThread(()->{if(currentPortfolioTool1125(dialog))state.setText(inventory?tr36("Inventar indisponibil. Reîncearcă.","Inventory unavailable. Retry."):tr36("Calendar indisponibil. Reîncearcă.","Calendar unavailable. Retry."));});}});
 }
 void inventoryActions1125(JSONObject holding,String name){
    attachmentHolding119=holding.optString("id119");
    new ThemedBuilder(this).setTitle(name).setItems(new String[]{tr36("Atașează fotografie","Attach photo"),tr36("Atașează factură","Attach invoice"),tr36("Deschide fotografie","Open photo"),tr36("Deschide factură","Open invoice")},(dd,k)->{if(k<2)pick45(452+k,k==0?"image/*":"application/pdf");else viewDocument1114(holding.optString(k==2?"photo45":"invoice45"));}).show();
 }
 void simulate45(boolean scenario){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);EditText field=new EditText(this);field.setInputType(12290);field.setHint(scenario?tr36("Variație preț (%)","Price change (%)"):tr36("Comision vânzare (%)","Sale fee (%)"));field.setText("5");c.addView(field);new ThemedBuilder(this).setTitle(scenario?tr36("Scenariu","Scenario"):tr36("Simulare vânzare","Sale simulation")).setView(c).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Calculează","Calculate"),(d,w)->{try{double pct=Double.parseDouble(field.getText().toString().replace(',','.'));if(!Double.isFinite(pct)||pct< (scenario?-100:0)||(!scenario&&pct>100))throw new Exception();double value=0,cost=0;org.json.JSONArray a=list33("hold33");for(int i=0;i<a.length();i++){org.json.JSONObject x=a.optJSONObject(i);value+=value45(x);cost+=x.optDouble("cost");}double v=value*(1+(scenario?pct:-pct)/100);info45(tr36("Rezultat estimat","Estimated result"),moneyPortfolio42(v)+"\n"+tr36("Profit / pierdere: ","Profit / loss: ")+moneyPortfolio42(v-cost));}catch(Exception e){toast45(tr36("Valoare invalidă","Invalid value"));}}).show();}
 int item45=-1,year45=2026;
 void inventory45(){showPortfolioTool1125(true);}
 void viewDocument1114(String reference){FILE_WORKER1114.execute(()->{try{if(reference.isEmpty())throw new IOException("Missing document");android.net.Uri uri=android.net.Uri.parse(reference);AttachmentProvider.verifyForView(this,uri);runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())try{startActivity(new Intent(Intent.ACTION_VIEW,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){toast45(tr36("Document indisponibil","Document unavailable"));}});}catch(Exception e){fileToast1114("Document deteriorat sau indisponibil","Document corrupt or unavailable");}});}

 void pick45(int request,String type){android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);i.setType(type);i.addCategory(android.content.Intent.CATEGORY_OPENABLE);i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION|android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,request);}
 void result45(int request,int result,Intent data){if(result!=RESULT_OK||data==null||data.getData()==null)return;android.net.Uri uri=data.getData();String id=attachmentHolding119;
 if(request==452||request==453){FILE_WORKER1114.execute(()->{String staged=null;boolean committed=false;try{if(id.isEmpty())throw new IOException("Missing holding");byte[] bytes=PortableBackup.read(getContentResolver().openInputStream(uri),PortableBackup.MAX_BYTES);try{staged=AttachmentProvider.store(this,bytes,getContentResolver().getType(uri));}finally{java.util.Arrays.fill(bytes,(byte)0);}Ledger ledger=Ledger.get(this);synchronized(ledger){JSONArray current=ledger.visible("hold33");int index=LedgerActions.find(current,id);current.getJSONObject(index).put(request==452?"photo45":"invoice45",staged);ledger.write("hold33",current);committed=true;}fileToast1114("Document atașat","Document attached");}catch(Exception e){fileToast1114("Atașare eșuată","Attachment failed");}finally{if(!committed&&staged!=null)AttachmentProvider.discardStaged(this,staged);}});return;}
 FILE_WORKER1114.execute(()->{try{StarsCsv1122.Document document=StarsCsv1122.parse(getContentResolver().openInputStream(uri));runOnUiThread(()->{if(isDestroyed()||isFinishing())return;if(document.legacy||document.fullNative)prepareImport1122(document,"RON");else chooseStarsCurrency1122(document);});}catch(Exception e){fileToast1114("CSV invalid, prea mare sau vânzări necorelate. Datele nu au fost modificate.","Invalid or oversized CSV, or mismatched sales. Data unchanged.");}});}
 void chooseStarsCurrency1122(StarsCsv1122.Document document){
    String[] units={"EUR","RON","USD"};final int[] selected={0};
    new ThemedBuilder(this).setTitle("Stars-Stacks · "+tr36("Moneda originală","Original currency"))
      .setSingleChoiceItems(units,0,(d,k)->selected[0]=k)
      .setNegativeButton(tr36("Anulează","Cancel"),null)
      .setPositiveButton(tr36("Continuă","Continue"),(d,w)->prepareImport1122(document,units[selected[0]])).show();
 }
 void pickFullCsv1123(){guard1130(this::pickFullCsv1123Approved);}
 void pickFullCsv1123Approved(){
    new ThemedBuilder(this).setTitle(tr36("Export CSV complet","Full CSV export")).setMessage(tr36("Include achiziții, vânzări și metadate financiare în clar. Documentele nu sunt incluse; pentru acestea folosește backupul criptat.","Includes plaintext holdings, sales and financial metadata. Documents are not included; use encrypted backup for them.")).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Continuă","Continue"),(d,w)->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("text/csv");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"metal-prices-full.csv");startActivityForResult(i,365);}).show();
 }
 void writeFullCsv1123(android.net.Uri uri){
    FILE_WORKER1114.execute(()->{try{
        JSONArray[] data=LedgerActions.reportSnapshot(Ledger.get(this));
        CsvFull1123.write(data[0],data[1],new OutputStream(){public void write(int v){}public void write(byte[] b,int o,int l){}});
        CsvFull1123.write(data[0],data[1],getContentResolver().openOutputStream(uri,"wt"));prefs.edit().putLong("export1129",QuoteEngine.now()).apply();fileToast1114("Export CSV complet salvat","Full CSV export saved");
    }catch(Exception e){fileToast1114("Export eșuat","Export failed");}});
 }
 void prepareImport1122(StarsCsv1122.Document document,String unit){
    toast45(tr36("Verific fișierul și cursurile istorice…","Checking file and historical exchange rates…"));
    FILE_WORKER1114.execute(()->{try{
        if(document.legacy||document.fullNative){previewImport1123(document,"RON",(day,u)->new JSONObject().put("rate",1).put("date",day.toString()));return;}
        PurchaseFx.Batch batch=PurchaseFx.batchPartial(document.dates(),unit);
        if(batch.missing().isEmpty())previewImport1123(document,unit,batch);
        else runOnUiThread(()->manualImportFx1123(document,batch));
    }catch(Exception e){fileToast1114("Import oprit: curs istoric indisponibil, conflict sau date invalide. Nu s-au modificat datele.","Import stopped: historic FX unavailable, conflict or invalid data. Data unchanged.");}});
 }
 void manualImportFx1123(StarsCsv1122.Document document,PurchaseFx.Batch batch){
    if(isDestroyed()||isFinishing())return;
    List<java.time.LocalDate> missing=batch.missing();
    if(missing.isEmpty()){FILE_WORKER1114.execute(()->{try{previewImport1123(document,batch.unit,batch);}catch(Exception e){fileToast1114("Import oprit. Datele nu au fost modificate.","Import stopped. Data unchanged.");}});return;}
    LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);
    label33(fields,tr36("Introdu cursul istoric exact, RON pentru 1 ","Enter the actual historical rate, RON per 1 ")+batch.unit+" · "+missing.size(),14,0xFFE8D6B5);
    int count=Math.min(8,missing.size());EditText[] inputs=new EditText[count];
    for(int i=0;i<count;i++){label33(fields,missing.get(i).toString(),13,Color.WHITE);inputs[i]=new EditText(this);inputs[i].setInputType(8194);inputs[i].setHint("RON / 1 "+batch.unit);fields.addView(inputs[i]);}
    AlertDialog d=new ThemedBuilder(this).setTitle(tr36("Cursuri istorice lipsă","Missing historical exchange rates")).setView(scroll37(fields)).setNegativeButton(tr36("Anulează importul","Cancel import"),null).setPositiveButton(tr36("Continuă","Continue"),null).show();
    d.getButton(-1).setOnClickListener(v->{double[] rates=new double[count];for(int i=0;i<count;i++){try{rates[i]=Double.parseDouble(inputs[i].getText().toString().replace(',','.'));if(!QuoteEngine.positive(rates[i])||!QuoteEngine.positive(1/rates[i]))throw new IOException();}catch(Exception e){inputs[i].setError(tr36("Curs invalid","Invalid rate"));return;}}
        try{for(int i=0;i<count;i++)batch.manual(missing.get(i),rates[i]);d.dismiss();manualImportFx1123(document,batch);}catch(Exception e){d.dismiss();toast45(tr36("Import anulat","Import cancelled"));}});
 }
 void previewImport1123(StarsCsv1122.Document document,String unit,StarsCsv1122.Fx rates)throws Exception{
    StarsCsv1122.Result result=StarsCsv1122.convert(document,unit,rates);
    LedgerActions.ImportPlan plan=LedgerActions.importPlan(Ledger.get(this),result,false);
    java.math.BigDecimal cost=java.math.BigDecimal.ZERO;for(int i=0;i<result.holdings.length();i++)cost=cost.add(MoneyMath.decimal(result.holdings.getJSONObject(i).getDouble("cost")));
    String amount=moneyWithRate1116(cost.doubleValue(),1,"RON");
    String message=tr36("Monedă sursă: ","Source currency: ")+result.unit+"\n"+tr36("Achiziții active noi: ","New active holdings: ")+plan.addedHoldings+"\n"+tr36("Vânzări noi: ","New sales: ")+plan.addedSales+"\n"+tr36("Poziții reduse: ","Reduced holdings: ")+plan.updated+"\n"+tr36("Poziții închise: ","Closed holdings: ")+plan.closed+"\n"+tr36("Duplicate omise: ","Duplicates skipped: ")+plan.duplicates+"\n"+tr36("Costul tuturor pozițiilor din fișier: ","Cost of all open holdings in file: ")+amount+"\n"+(document.legacy?tr36("CSV-ul propriu vechi nu are identificatori; reimportarea poate dubla pozițiile.","Legacy native CSV has no IDs; re-importing may duplicate positions."):tr36("Pozițiile existente se actualizează doar dacă tranzacțiile sursă sunt reconciliate. Conflictele opresc importul.","Existing holdings are updated only for reconciled source transactions. Conflicts stop import."));
    runOnUiThread(()->{if(isDestroyed()||isFinishing())return;new ThemedBuilder(this).setTitle(tr36("Previzualizare import","Import preview")).setMessage(message).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Importă","Import"),(d,w)->commit1113(()->{LedgerActions.importPlan(Ledger.get(this),result,true,plan);prefs.edit().putLong("import1129",QuoteEngine.now()).apply();},()->{portfolioPanel1118=0;show33(1);toast45(tr36("Import verificat și salvat","Import verified and saved"));},()->toast45(tr36("Conflict sau limită depășită. Date neschimbate.","Conflict or capacity limit. Data unchanged.")))).show();});
 }
 void annual45(){guard1130(this::annual45Approved);}
 void annual45Approved(){year45=java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);EditText y=new EditText(this);y.setInputType(2);y.setText(String.format(java.util.Locale.getDefault(),"%d",year45));new ThemedBuilder(this).setTitle(tr36("An raport","Report year")).setView(y).setPositiveButton("PDF",(d,w)->{try{year45=Integer.parseInt(y.getText().toString());android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);i.setType("application/pdf");i.addCategory(android.content.Intent.CATEGORY_OPENABLE);i.putExtra(android.content.Intent.EXTRA_TITLE,"Metal-Prices-"+year45+".pdf");startActivityForResult(i,454);}catch(Exception e){toast45(tr36("An invalid","Invalid year"));}}).setNegativeButton(tr36("Anulează","Cancel"),null).show();}
 void writeAnnual45(android.net.Uri uri){
        final int year=year45;FILE_WORKER1114.execute(()->{android.graphics.pdf.PdfDocument doc=new android.graphics.pdf.PdfDocument();try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();JSONArray[] snapshot=LedgerActions.reportSnapshot(Ledger.get(this));JSONArray holdings=snapshot[0],sales=snapshot[1];java.util.ArrayList<String> lines=new java.util.ArrayList<>();java.math.BigDecimal acquired=java.math.BigDecimal.ZERO,proceeds=java.math.BigDecimal.ZERO,gain=java.math.BigDecimal.ZERO;
        for(JSONArray group:new JSONArray[]{holdings,sales})for(int i=0;i<group.length();i++){JSONObject x=group.getJSONObject(i);if(x.optString("date").startsWith(String.valueOf(year))){double cost=x.getDouble("cost");acquired=acquired.add(MoneyMath.decimal(cost),MoneyMath.MC);lines.add(tr36("Achiziție","Purchase")+" | "+x.optString("date")+" | "+metalName54(x.optInt("m"))+" | "+x.optDouble("g")+" g | "+money33(cost));}}
        for(int i=0;i<sales.length();i++){JSONObject x=sales.getJSONObject(i);long sold=x.optLong("sold");if(sold<=0||java.time.Instant.ofEpochMilli(sold).atZone(java.time.ZoneId.systemDefault()).getYear()!=year)continue;double sale=x.getDouble("sale"),cost=x.getDouble("cost");proceeds=proceeds.add(MoneyMath.decimal(sale),MoneyMath.MC);gain=gain.add(MoneyMath.decimal(sale).subtract(MoneyMath.decimal(cost),MoneyMath.MC),MoneyMath.MC);lines.add(tr36("Vânzare","Sale")+" | "+metalName54(x.optInt("m"))+" | "+x.optDouble("g")+" g | "+money33(sale)+" | "+money33(MoneyMath.subtract(sale,cost)));}
        lines.add(tr36("Total achiziții: ","Total purchases: ")+money33(MoneyMath.finite(acquired)));lines.add(tr36("Încasări: ","Proceeds: ")+money33(MoneyMath.finite(proceeds)));lines.add(tr36("Profit realizat: ","Realized profit: ")+money33(MoneyMath.finite(gain)));
        for(int offset=0;offset<lines.size();offset+=35){android.graphics.pdf.PdfDocument.Page page=doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,offset/35+1).create());android.graphics.Paint paint=new android.graphics.Paint(3);paint.setTextSize(12);page.getCanvas().drawText("Metal Prices - "+year+" · RON",40,40,paint);for(int k=offset;k<Math.min(offset+35,lines.size());k++)page.getCanvas().drawText(lines.get(k),40,70+(k-offset)*20,paint);doc.finishPage(page);}doc.writeTo(out);prefs.edit().putLong("export1129",QuoteEngine.now()).apply();fileToast1114("Raport salvat","Report saved");}catch(Exception e){fileToast1114("Raport eșuat","Report failed");}finally{doc.close();}});
    }
 void custom45(){boolean[] checked=new boolean[4];for(int i=0;i<4;i++)checked[i]=prefs.getBoolean("show45:"+i,true);new ThemedBuilder(this).setTitle(tr36("Metale vizibile","Visible metals")).setMultiChoiceItems(metalNames119(),checked,(d,i,on)->checked[i]=on).setPositiveButton("OK",(d,w)->{for(int i=0;i<4;i++)prefs.edit().putBoolean("show45:"+i,checked[i]).apply();applyCustom45();}).setNegativeButton(tr36("Anulează","Cancel"),null).show();}
 void applyCustom45(){for(int i=0;i<4;i++)if(rows[i]!=null)rows[i].setVisibility(prefs.getBoolean("show45:"+i,true)?android.view.View.VISIBLE:android.view.View.GONE);}
 void row46(LinearLayout parent,String[] keys,String[] labels,Runnable[] actions){LinearLayout row=new LinearLayout(this);parent.addView(row);Button[] buttons=new Button[labels.length];for(int i=0;i<labels.length;i++){buttons[i]=button33(row,labels[i],actions[i]);compactAction1126(buttons[i]);MetalStyle1127.decorate(buttons[i],keys[i],dp(19));buttons[i].setGravity(Gravity.CENTER);}equalActions1126(row,buttons);}
 LinearLayout section46(LinearLayout parent,String key,String title){return section1126(parent,key,title,true);}
 LinearLayout section1126(LinearLayout parent,String key,String title,boolean defaultOpen){
  boolean open=prefs.getBoolean("section46:"+key,defaultOpen);LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setTag("section-body-1126:"+key);
  Button toggle=button33(parent,title,()->{});MetalStyle1127.decorate(toggle,key,dp(21));toggle.setTag("section-toggle-1126:"+key);toggle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);toggle.setCompoundDrawables(toggle.getCompoundDrawables()[0],null,chevron118(open),null);toggle.setCompoundDrawablePadding(dp(8));parent.addView(body);body.setVisibility(open?View.VISIBLE:View.GONE);toggle.setSelected(open);
  if(Build.VERSION.SDK_INT>=30)toggle.setStateDescription(getString(open?R.string.portfolio_expanded_1118:R.string.portfolio_collapsed_1118));
  toggle.setOnClickListener(v->{boolean next=body.getVisibility()!=View.VISIBLE;haptic1126(v);unfold1127(body,next);android.graphics.drawable.Drawable left=toggle.getCompoundDrawables()[0];toggle.setCompoundDrawables(left,null,chevron118(next),null);toggle.setSelected(next);if(Build.VERSION.SDK_INT>=30)toggle.setStateDescription(getString(next?R.string.portfolio_expanded_1118:R.string.portfolio_collapsed_1118));prefs.edit().putBoolean("section46:"+key,next).apply();});return body;
 }
 void modern46(android.view.View v){if(v instanceof android.widget.Switch){android.widget.Switch sw=(android.widget.Switch)v;int[][] states={{-android.R.attr.state_enabled},{android.R.attr.state_checked},{}};sw.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{0xFF555555,MetalStyle1127.GOLD,0xFFB4B4B4}));sw.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{0xFF292929,0xFF806434,0xFF484848}));sw.setMinHeight(dp(48));sw.setPadding(dp(8),dp(10),dp(8),dp(10));}if(v instanceof EditText||v instanceof android.widget.Spinner){android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF141414);bg.setCornerRadius(dp(12));bg.setStroke(dp(1),0xFF55452F);v.setBackground(bg);v.setPadding(dp(14),dp(12),dp(14),dp(12));if(v.getLayoutParams() instanceof LinearLayout.LayoutParams){LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams();lp.setMargins(dp(4),dp(6),dp(4),dp(6));v.setLayoutParams(lp);}if(v instanceof EditText){((EditText)v).setTextColor(Color.WHITE);((EditText)v).setHintTextColor(0xFFAAAAAA);}}if(v instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)v;for(int i=0;i<group.getChildCount();i++)modern46(group.getChildAt(i));}}
 void refreshLoop47(){if(visible){next=0;handler.removeCallbacks(tick);refresh();}}
 void settings47(LinearLayout c){label33(c,tr36("Interval actualizare","Refresh interval"),16,Color.WHITE);Button interval=button33(c,prefs.getInt("interval47",60)+" min ▾",()->{});interval.setOnClickListener(v->new ThemedBuilder(this).selected90(java.util.Arrays.asList(15,30,60).indexOf(prefs.getInt("interval47",60))).setTitle(tr36("Interval actualizare","Refresh interval")).setItems(new String[]{"15 min","30 min","60 min"},(d,i)->{int n=new int[]{15,30,60}[i];prefs.edit().putInt("interval47",n).apply();interval.setText(getString(R.string.interval_minutes,n));refreshLoop47();schedule47();}).show());android.widget.Switch bg=new android.widget.Switch(this);bg.setText(tr36("Actualizare și alerte în fundal","Background refresh and alerts"));bg.setChecked(prefs.getBoolean("bg47",false));c.addView(bg);modern46(bg);bg.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("bg47",on).apply();schedule47();if(on&&!prefs.getBoolean("bg47",false))bg.setChecked(false);});label33(c,tr36("În fundal se respectă sursa și intervalul ales; Android poate amâna actualizarea.","Background uses selected source and interval; Android may delay refresh."),13,0xFFAAAAAA);}
 android.os.PersistableBundle jobExtras47(){android.os.PersistableBundle b=new android.os.PersistableBundle();b.putString("prefs","quotes");return b;}
 void schedule47(){try{schedule48();}catch(RuntimeException e){prefs.edit().putBoolean("bg47",false).apply();toast45(tr36("Actualizarea în fundal nu este disponibilă","Background refresh unavailable"));}}
 void schedule48(){android.app.job.JobScheduler js=getSystemService(android.app.job.JobScheduler.class);if(js==null)return;if(!prefs.getBoolean("bg47",false)){js.cancel(4701);return;}long period=Math.max(15,prefs.getInt("interval47",60))*60000L;android.app.job.JobInfo old=js.getPendingJob(4701);if(old!=null&&old.getIntervalMillis()==period&&old.isPersisted())return;int result=js.schedule(new android.app.job.JobInfo.Builder(4701,new ComponentName(this,Refresh47.class)).setRequiredNetworkType(android.app.job.JobInfo.NETWORK_TYPE_ANY).setPeriodic(period).setPersisted(true).build());if(result!=android.app.job.JobScheduler.RESULT_SUCCESS)throw new IllegalStateException("Schedule failed");}
 void sync47(String base,String raw){/* unified USD/FX snapshot */}
 void clean47(android.view.View v){if(v instanceof TextView){String text=((TextView)v).getText().toString();if(text.contains("verificare spot")||text.contains("spot check")||text.contains("Frecvența datelor")||text.contains("GPL-3.0-only")||text.contains("Sursa selectată")||text.contains("Selected source")||text.contains("Frecvența datelor")||text.contains("Data frequency"))v.setVisibility(android.view.View.GONE);}if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)clean47(g.getChildAt(i));}}
 void pickers47(LinearLayout c){for(int i=0;i<c.getChildCount();i++){android.view.View v=c.getChildAt(i);if(!(v instanceof android.widget.Spinner))continue;android.widget.Spinner sp=(android.widget.Spinner)v;Button b=new Button(this);b.setAllCaps(false);b.setText(String.valueOf(sp.getSelectedItem()));styleButtons(b);c.addView(b,i);sp.setVisibility(android.view.View.GONE);sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,android.view.View v,int pos,long id){b.setText(String.valueOf(sp.getItemAtPosition(pos)));}});b.setOnClickListener(w->{String[] names=new String[sp.getCount()];for(int k=0;k<names.length;k++)names[k]=String.valueOf(sp.getItemAtPosition(k));choose90(tr36("Selectează","Select"),names,sp.getSelectedItemPosition(),k->{sp.setSelection(k);b.setText(names[k]);});});i++;}}
 String icon49(String text){if(text.startsWith("+"))return "＋ "+text.substring(1).trim();String k=text.toLowerCase(java.util.Locale.ROOT);String prefix=k.matches(".*(șterge|delete).*")?"×":k.matches(".*(editează|edit).*")?"✎":k.matches(".*(backup|salvează|save).*")?"▣":k.matches(".*(restaur|restore).*")?"↶":k.matches(".*(import).*")?"↓":k.matches(".*(export|raport|report).*")?"↑":k.matches(".*(vânzare|sale).*")?"⇄":k.matches(".*(alertă|alert).*")?"♧":"";return prefix.isEmpty()||text.startsWith(prefix)?text:prefix+"  "+text;}
 String unit50(org.json.JSONObject x){if(x==null)return "RON";String u=x.optString("unit47","RON");return u.equals("EUR")||u.equals("USD")?u:"RON";}
 double target50(org.json.JSONObject x){return Policy1129.target(x,QuoteEngine.snapshot(prefs),prefs,QuoteEngine.now());}
 double quote50(int m,String unit){return m>=0&&m<codes.length?QuoteEngine.price(prefs,codes[m],unit,false):Double.NaN;}
 String money50(double n,String unit){return Double.isFinite(n)?Insights1128.precise(n,Locale.getDefault())+" "+currencyLabel54(unit):"—";}
 void firstHint50(LinearLayout c,String unit){for(int i=0;i<c.getChildCount();i++){android.view.View v=c.getChildAt(i);if(v instanceof EditText){((EditText)v).setHint(tr36("Prag ","Target ")+unit+"/g");break;}}}
 void form50(LinearLayout c){c.setPadding(dp(20),dp(12),dp(20),dp(12));modern46(c);pickers47(c);for(int i=0;i<c.getChildCount();i++){android.view.View v=c.getChildAt(i);if(v.getVisibility()==android.view.View.GONE)continue;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));v.setLayoutParams(lp);if(v instanceof Button){v.setMinimumHeight(dp(52));styleButtons((Button)v);}}}
 void form51(LinearLayout c){c.setPadding(dp(20),dp(16),dp(20),dp(16));for(int i=0;i<c.getChildCount();i++){android.view.View v=c.getChildAt(i);if(v instanceof EditText){android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF141414);bg.setCornerRadius(dp(16));bg.setStroke(dp(1),0xFF806A40);v.setBackground(bg);v.setPadding(dp(16),dp(14),dp(16),dp(14));v.setMinimumHeight(dp(54));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));v.setLayoutParams(lp);}}}
 void currency53(LinearLayout form,Button selected,String[] unit){String[] codes90={"RON","EUR","USD"};String[] names90={currencyLabel54("RON"),currencyLabel54("EUR"),currencyLabel54("USD")};choose90(tr36("Monedă","Currency"),names90,java.util.Arrays.asList(codes90).indexOf(unit[0]),k->{unit[0]=codes90[k];selected.setText(currencyLabel54(unit[0]));firstHint50(form,unit[0]);});}
 String currencyLabel54(String code){return code.equals("EUR")?"€ · EUR":code.equals("USD")?"$ · USD":code.equals("RON")?"lei · RON":code;}
 void about54(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(20),dp(20),dp(20),dp(20));TextView msg=new TextView(this);String version="—";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}msg.setText(getString(R.string.about_version,version));msg.setTextColor(0xFFE8D6B5);msg.setTextSize(18);msg.setGravity(android.view.Gravity.CENTER);msg.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD_ITALIC);msg.setPadding(dp(16),dp(24),dp(16),dp(24));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF141414);bg.setCornerRadius(dp(18));bg.setStroke(dp(1),0xFF55452F);msg.setBackground(bg);c.addView(msg,new LinearLayout.LayoutParams(-1,-2));String[] links={"https://metalpriceapi.com","https://gold-api.com","https://metals.dev","https://www.goldapi.io","https://goldprice.dev","https://ounceprice.com","https://finance.yahoo.com","https://frankfurter.dev","https://github.com/lwxifer10000/repo1"};for(String url:links){TextView link=label33(c,url+((url.contains("ounceprice"))?" - CC BY 4.0":""),13,0xFFE8D6B5);link.setPadding(dp(4),dp(8),dp(4),dp(8));link.setOnClickListener(v->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)));}catch(Exception e){android.widget.Toast.makeText(this,url,android.widget.Toast.LENGTH_LONG).show();}});}new ThemedBuilder(this).setTitle(tr36("Despre aplicație","About")).setView(scroll37(c)).setPositiveButton(tr36("Închide","Close"),null).show();}
    int miniPeriod=7;
    TextView ratio30;
    void updateRatio30(){
 if(ratio30==null)return;
 try{org.json.JSONObject rates=new org.json.JSONObject(cached44(currency)).getJSONObject("rates");double a=rates.getDouble(currency+"XAU"),b=rates.getDouble(currency+"XAG");if(!(a>0&&b>0&&Double.isFinite(a/b)))throw new Exception();ratio30.setText(String.format(java.util.Locale.ROOT,"GOLD / SILVER RATIO\n%.2f : 1 · cotații salvate",a/b));}catch(Exception e){ratio30.setText("GOLD / SILVER RATIO\nDate indisponibile");}
 }
   
 String compact80(int m){try{double q=QuoteEngine.price(prefs,codes[m],currency,false);if(Double.isFinite(q)&&q>0)return String.format(java.util.Locale.getDefault(),"%.2f %s/g",q,currency);}catch(Exception ignored){}return "—";}
  android.graphics.drawable.Drawable badge77(final int metal){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){final android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();float l=b.left,top=b.top,r=b.right,bot=b.bottom,w=b.width(),h=b.height();int[] light={0xFFE8D6B5,0xFFDDE1E5,0xFFC5C0CC,0xFFC5D2DF},dark={0xFF96713F,0xFF818992,0xFF777180,0xFF75889D};p.setStyle(android.graphics.Paint.Style.FILL);p.setShader(new android.graphics.LinearGradient(l,top,r,bot,new int[]{light[metal],0xFFFFFFFF,light[metal],dark[metal],light[metal],dark[metal]},new float[]{0,.19f,.29f,.62f,.87f,1},android.graphics.Shader.TileMode.CLAMP));c.drawRoundRect(l,top,r,bot,w*.2f,w*.2f,p);p.setShader(null);p.setColor(0x99FFFFFF);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1);c.drawRoundRect(l+w*.07f,top+h*.07f,r-w*.07f,bot-h*.07f,w*.14f,w*.14f,p);p.setColor(0x18FFFFFF);for(int i=0;i<22;i++){float y=top+h*(.15f+i*.032f);c.drawLine(l+w*.13f,y,r-w*.13f,y,p);}p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(0xFF29251F);p.setTypeface(android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL));p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(w*.43f);c.drawText(new String[]{"Au","Ag","Pd","Pt"}[metal],b.exactCenterX(),top+h*.59f,p);p.setTypeface(android.graphics.Typeface.DEFAULT);p.setTextSize(w*.14f);c.drawText(codes[metal],b.exactCenterX(),top+h*.81f,p);}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(48),dp(48));return d;}
 void setMetalText(TextView view,String value){for(int m=0;m<rows.length;m++)if(rows[m]==view)update81(m);if(view.getParent() instanceof LinearLayout){LinearLayout tile80=(LinearLayout)view.getParent();if(tile80.getChildCount()>0&&tile80.getChildAt(0) instanceof Button){for(int m=0;m<rows.length;m++)if(rows[m]==view&&!prefs.getBoolean("open58:"+m,true))((Button)tile80.getChildAt(0)).setText(getString(R.string.metal_summary_dropdown,metalName54(m),compact80(m)));}}
 android.text.SpannableString span=new android.text.SpannableString(value);
 int end=value.indexOf("\n");if(end<0)end=value.length();
 span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),0,end,33);if(end<value.length()){int stop=value.indexOf("\n",end+1);if(stop<0)stop=value.length();if(stop>end+1){span.setSpan(new android.text.style.RelativeSizeSpan(1.35f),end+1,stop,33);span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),end+1,stop,33);}}
 if(end<value.length()){
 int metalColor=view.getCurrentTextColor();
 span.setSpan(new android.text.style.ForegroundColorSpan(metalColor),end+1,value.length(),33);
 java.util.regex.Matcher numbers=java.util.regex.Pattern.compile("[0-9][0-9.,\\s]*").matcher(value);
 while(numbers.find())if(numbers.start()>end)span.setSpan(new android.text.style.ForegroundColorSpan(0xFFF3F3F3),numbers.start(),numbers.end(),33);
 }
 view.setTypeface(android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL));int metal=-1;for(int i=0;i<rows.length;i++)if(rows[i]==view)metal=i;
 if(metal<0){view.setText(span);return;}
 String trend=weekly(metal);android.text.SpannableStringBuilder full=new android.text.SpannableStringBuilder(span);int start=full.length();full.append("\n").append(trend);
 full.setSpan(new android.text.style.ForegroundColorSpan(view.getCurrentTextColor()),start,full.length(),33);
 if(trend.startsWith("↑")||trend.startsWith("↓")||trend.startsWith("=")){
 final int tint=trend.startsWith("↑")?0xFF46E58D:trend.startsWith("↓")?MetalStyle1127.DOWN:0xFF999999;
 full.setSpan(new android.text.style.ReplacementSpan(){
 public int getSize(android.graphics.Paint p,CharSequence text,int st,int en,android.graphics.Paint.FontMetricsInt fm){return dp(30);}
 public void draw(android.graphics.Canvas c,CharSequence text,int st,int en,float x,int top,int y,int bottom,android.graphics.Paint original){
 android.graphics.Paint p=new android.graphics.Paint(3);float r=dp(10),cx=x+dp(13),cy=y-dp(6);
 p.setColor(tint);p.setAlpha(35+(int)(25*(1+Math.sin(android.os.SystemClock.uptimeMillis()/350.0))));c.drawCircle(cx,cy,r,p);
 p.setAlpha(255);p.setStrokeWidth(dp(2));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);p.setStyle(android.graphics.Paint.Style.STROKE);
 android.graphics.Path path=new android.graphics.Path();float k=dp(5);
 if(trend.startsWith("=")){c.drawLine(cx-k,cy-dp(2),cx+k,cy-dp(2),p);c.drawLine(cx-k,cy+dp(2),cx+k,cy+dp(2),p);}else{
 float d=trend.startsWith("↑")?1:-1;path.moveTo(cx-k,cy+d*k);path.lineTo(cx+k,cy-d*k);path.lineTo(cx,cy-d*k);path.moveTo(cx+k,cy-d*k);path.lineTo(cx+k,cy);c.drawPath(path,p);}
 view.postInvalidateDelayed(100);
 }
 },start+1,start+2,33);
 }
 android.graphics.drawable.GradientDrawable metalFrame=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xFF101010,0xFF101010});
 metalFrame.setCornerRadius(dp(24));metalFrame.setStroke(dp(1),0xFF302A20);if(view.getParent() instanceof LinearLayout && ((LinearLayout)view.getParent()).getChildAt(1)==view){((LinearLayout)view.getParent()).setBackground(metalFrame);view.setBackgroundColor(android.graphics.Color.TRANSPARENT);}else view.setBackground(metalFrame);view.setPadding(dp(16),dp(12),dp(16),dp(12));view.setTextSize(17);view.setMinHeight(dp(130));
 full.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),start,full.length(),33);view.setText(full);
 }
    void styleButtons(android.view.View v){
 if(v instanceof TextView){TextView tv=(TextView)v;int style=tv.getTypeface()==null?android.graphics.Typeface.NORMAL:tv.getTypeface().getStyle();tv.setTypeface(android.graphics.Typeface.create(v instanceof Button?"sans-serif-medium":"sans-serif",style));}if(v instanceof Button){Button b=(Button)v;if(b.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams){android.view.ViewGroup.MarginLayoutParams lp=(android.view.ViewGroup.MarginLayoutParams)b.getLayoutParams();lp.setMargins(dp(4),dp(4),dp(4),dp(4));b.setLayoutParams(lp);}b.setAllCaps(false);b.setMinHeight(dp(48));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF141414);bg.setCornerRadius(dp(24));bg.setStroke(dp(1),0xFF55452F);b.setTextColor(0xFFE8D6B5);b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44F7D077),bg,null));}
 if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)styleButtons(g.getChildAt(i));}
 }
    boolean forceRefresh1111;
    void reset(){generation++;forceRefresh1111=true;next=0;handler.removeCallbacks(tick);refresh();}
    android.net.ConnectivityManager.NetworkCallback network1113;
    boolean unavailable1113;
    boolean validated1113(){android.net.ConnectivityManager manager=getSystemService(android.net.ConnectivityManager.class);if(manager==null)return true;
        android.net.Network active=manager.getActiveNetwork();android.net.NetworkCapabilities caps=active==null?null:manager.getNetworkCapabilities(active);
        return caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);}
    final Runnable recovered1113=()->{if(!visible||isFinishing()||isDestroyed())return;boolean online=validated1113();
        if(!online){unavailable1113=true;return;}if(unavailable1113){unavailable1113=false;reset();}};
    void watchNetwork1113(){if(network1113!=null)return;unavailable1113=!validated1113();android.net.ConnectivityManager manager=getSystemService(android.net.ConnectivityManager.class);if(manager==null)return;
        network1113=new android.net.ConnectivityManager.NetworkCallback(){
            void changed(){handler.removeCallbacks(recovered1113);handler.postDelayed(recovered1113,1000);}
            @Override public void onAvailable(android.net.Network n){changed();}
            @Override public void onLost(android.net.Network n){handler.post(()->{if(!validated1113())unavailable1113=true;});changed();}
            @Override public void onCapabilitiesChanged(android.net.Network n,android.net.NetworkCapabilities caps){changed();}
        };
        try{manager.registerDefaultNetworkCallback(network1113);}catch(RuntimeException e){network1113=null;}
    }
    void stopNetwork1113(){android.net.ConnectivityManager manager=getSystemService(android.net.ConnectivityManager.class);if(manager!=null&&network1113!=null)try{manager.unregisterNetworkCallback(network1113);}catch(RuntimeException ignored){}network1113=null;handler.removeCallbacks(recovered1113);}
    protected void onResume(){super.onResume();resumed1112=true;if(page!=null&&!isFinishing())resumeReady1112();}
    void resumeReady1112(){visible=true;arm1128();scheduleAges1127();watchNetwork1113();Ledger.get(this).setCacheEnabled(!prefs.getBoolean("lock40",false));draw(notice);refreshLoop47();refreshHistory113();if(!routeAlert1127()&&(tab33==1||tab33==2)&&nav33!=null)show33(tab33);}
    protected void onPause(){handler.removeCallbacks(hide1130);handler.removeCallbacks(idle1128);stopPriceMotion1127();handler.removeCallbacks(ageTick1127);closePortfolioTool1125();stopPortfolioMotion1117();pendingPortfolioScroll1117=-1;resumed1112=false;visible=false;stopNetwork1113();portfolioGeneration1112++;if(portfolioLoad1112!=null)portfolioLoad1112.cancel(true);Ledger.get(this).clearCache();handler.removeCallbacks(clock);handler.removeCallbacks(tick);midnight113.removeCallbacks(midnightTask113);super.onPause();}
    void draw(String message){
 status.setOnClickListener(null);
 renderRoot1127=QuoteEngine.read(prefs);try{notice=message;updateStatus119();updateCalc32();double weight;try{weight=Double.parseDouble(grams.getText().toString().replace(',','.'));}catch(NumberFormatException e){weight=Double.NaN;}JSONObject j;try{j=new JSONObject(cached44(currency));}catch(Exception e){j=new JSONObject();}JSONObject r=j.optJSONObject("rates");NumberFormat n=NumberFormat.getNumberInstance(java.util.Locale.getDefault());n.setMaximumFractionDigits(3);for(int i=0;i<4;i++){double p=r==null?Double.NaN:r.optDouble(currency+codes[i]);if(!(p>0)&&r!=null){double inverse=r.optDouble(codes[i]);if(inverse>0)p=1/inverse;}setMetalText(rows[i],metalName54(i)+"  ·  "+codes[i]+"\n"+(p>0&&Double.isFinite(p)?n.format(p/31.1034768)+" "+currency+"/g\n"+(weight>=0 && Double.isFinite(weight*(p/31.1034768))?(java.util.Locale.getDefault().getLanguage().equals("ro")?"Valoare: ":"Value: ")+n.format(weight*(p/31.1034768))+" "+currency:""):(java.util.Locale.getDefault().getLanguage().equals("ro")?"Indisponibil":"Unavailable")));}long ts=j.optLong("timestamp");status.setText(ts>0?getString(R.string.quote_time_status,DateFormat.getDateTimeInstance().format(new Date(ts*1000)),message):message);}finally{renderRoot1127=null;}}
    void refresh(){
        if(!visible||isFinishing()||isDestroyed())return;handler.removeCallbacks(tick);
        if(busy)return;long wait=next-SystemClock.elapsedRealtime();if(wait>0){handler.postDelayed(tick,wait);return;}
        busy=true;updateStatus119();int minutes=prefs.getInt("interval47",60);boolean force=forceRefresh1111;forceRefresh1111=false;
        int selected=provider,g=generation;String[] tokens=keys.clone();boolean auto=prefs.getBoolean("auto44",true);boolean online=!offline45();if(!online)unavailable1113=true;
        worker119.execute(()->{RefreshCoordinator.Result result;
            try{result=RefreshCoordinator.refresh(prefs,selected,tokens,auto,minutes,force,online);}
            catch(InterruptedException e){Thread.currentThread().interrupt();return;}
            catch(Exception e){result=new RefreshCoordinator.Result(RefreshCoordinator.State.UNAVAILABLE,RefreshCoordinator.delay(1,minutes));}
            RefreshCoordinator.Result completed=result;
            if(completed.state==RefreshCoordinator.State.COMPLETE||completed.state==RefreshCoordinator.State.PARTIAL)record37();
            try{Observations1128.record(prefs);AlertEngine.evaluate(this,prefs);}catch(Exception e){android.util.Log.w("MetalPrices","Alert evaluation failed");}
            runOnUiThread(()->{busy=false;if(isDestroyed()||!visible)return;if(g!=generation){next=0;refresh();return;}
                String message;switch(completed.state){case COMPLETE:message=tr36("Verificare terminată","Refresh finished");break;case STALE:message=tr36("Verificare terminată · cotații vechi sau zilnice","Refresh finished · stale or daily quotes");break;case PARTIAL:message=tr36("Cotații incomplete · date salvate","Incomplete quotes · cached data");break;case CACHED:message=tr36("Cotații salvate","Cached quotes");break;default:message=completed.reason==RefreshCoordinator.Reason.OFFLINE?tr36("Cotații salvate · rețea indisponibilă","Cached quotes · network unavailable"):completed.reason==RefreshCoordinator.Reason.FX_ONLY?tr36("Curs valutar actualizat · cotații salvate","FX updated · cached quotes"):tr36("Cotații salvate · surse indisponibile sau limitate","Cached quotes · providers unavailable or limited");}
                next=SystemClock.elapsedRealtime()+completed.delay;draw(message);if(tab33==1){
                    if(updateSale1128!=null)updateSale1128.run();
                    if(completed.state!=RefreshCoordinator.State.CACHED||completed.reason==RefreshCoordinator.Reason.FX_ONLY)show33(1);
                    else if(updateOverview1128!=null)updateOverview1128.run();
                }else if(tab33!=0)ages1128();handler.postDelayed(tick,Math.max(1000,completed.delay));});
        });
    }
 static String metalName54(int i){String[] names=java.util.Locale.getDefault().getLanguage().equals("ro")?new String[]{"Aur","Argint","Paladiu","Platină"}:new String[]{"Gold","Silver","Palladium","Platinum"};return i>=0&&i<names.length?names[i]:"";}

 float swipeX58,swipeY58;boolean swipe58;
 @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){
 int a=e.getActionMasked();
 pull91(e);if(a==android.view.MotionEvent.ACTION_DOWN){swipeX58=e.getX();swipeY58=e.getY();swipe58=shield40==null&&shell33!=null;}
 if(a==android.view.MotionEvent.ACTION_POINTER_DOWN||a==android.view.MotionEvent.ACTION_CANCEL)swipe58=false;
 if(a==android.view.MotionEvent.ACTION_UP&&swipe58&&shield40==null){swipe58=false;float dx=e.getX()-swipeX58,dy=e.getY()-swipeY58;int next=tab33+(dx<0?1:-1);if(Math.abs(dx)>dp(90)&&Math.abs(dx)>2*Math.abs(dy)&&next>=0&&next<4){android.view.MotionEvent cancel=android.view.MotionEvent.obtain(e);cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();show33(next);return true;}}
 return super.dispatchTouchEvent(e);
 }



 void collapseCalc62(LinearLayout card,TextView heading,String key){
 card.setTag("calc62:"+key);card.setVisibility(android.view.View.GONE);
 card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setMinimumHeight(0);
 android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setColor(0xFF100E0B);frame.setCornerRadius(dp(20));frame.setStroke(dp(1),0xFF55452F);card.setBackground(frame);
 LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.setMargins(dp(10),dp(5),dp(10),dp(5));card.setLayoutParams(outer);
 LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
 for(int i=0;i<card.getChildCount();){android.view.View child=card.getChildAt(i);if(child==heading){i++;continue;}android.view.ViewGroup.LayoutParams lp=child.getLayoutParams();card.removeViewAt(i);body.addView(child,lp);}
 card.removeView(heading);
 LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);card.addView(header,new LinearLayout.LayoutParams(-1,dp(56)));

 android.view.View icon=new android.view.View(this){final android.graphics.Paint paint=new android.graphics.Paint(3);final android.graphics.Path path=new android.graphics.Path();final float[] top={10,4,22,4,26,13,6,13},left={5,17,13,17,17,26,1,26},right={20,17,28,17,31,26,16,26};
 void poly(android.graphics.Canvas c,float[] points){path.reset();path.moveTo(points[0],points[1]);for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);path.close();c.drawPath(path,paint);}
 protected void onDraw(android.graphics.Canvas c){c.save();c.scale(getWidth()/32f,getHeight()/32f);paint.setColor(0xFFE8D6B5);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(1.6f);paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
 poly(c,top);poly(c,left);poly(c,right);c.restore();}
 };
 header.addView(icon,new LinearLayout.LayoutParams(dp(26),dp(26)));
 heading.setText(tr36("Calculator metale prețioase","Precious metals calculator"));heading.setTextSize(17);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);heading.setTextColor(0xFFE8D6B5);heading.setGravity(android.view.Gravity.CENTER_VERTICAL);heading.setPadding(dp(8),0,dp(4),0);heading.setMaxLines(2);header.addView(heading,new LinearLayout.LayoutParams(0,-1,1));
 TextView arrow=new TextView(this);arrow.setTextSize(20);arrow.setTextColor(0xFFE8D6B5);arrow.setGravity(android.view.Gravity.CENTER);header.addView(arrow,new LinearLayout.LayoutParams(dp(28),-1));
 card.addView(body,new LinearLayout.LayoutParams(-1,-2));
 Runnable update=()->{boolean open=prefs.getBoolean("calc62:"+key,true);arrow.setText(open?"▴":"▾");body.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);header.setContentDescription(heading.getText()+" · "+(open?tr36("Minimizează","Collapse"):tr36("Extinde","Expand")));};
 header.setOnClickListener(v->{prefs.edit().putBoolean("calc62:"+key,!prefs.getBoolean("calc62:"+key,true)).apply();update.run();});update.run();
 }









 org.json.JSONArray list33(String id){return Ledger.get(this).visible(id);}

 TextView[] price81=new TextView[4],change81=new TextView[4];LinearLayout[] details81=new LinearLayout[4];
 void caption1127(int m,JSONObject root){
 if(quoteStatus119[m]!=null){
 boolean ro="ro".equals(Locale.getDefault().getLanguage());
 String sourceStatus=QuoteEngine.status(prefs,root,codes[m],providers,ro);
 long stamp=QuoteEngine.marketTime(QuoteEngine.obj(QuoteEngine.obj(root,"metals"),codes[m]));sourceLine1127(m,root,stamp);
 if(stamp>0)sourceStatus+=tr36(" · vechime "," · age ")+age1127(stamp,QuoteEngine.now());
 String caption=getString(R.string.quote_fx_status,sourceStatus,QuoteEngine.fxStatus1122(prefs,currency,ro));
 int color=QuoteEngine.snapshot(prefs).fxFresh(currency,QuoteEngine.now())?0xFFBBBBBB:API_AMBER1124;
 if(quoteStatus119[m].getCurrentTextColor()!=color)quoteStatus119[m].setTextColor(color);
 if(!caption.contentEquals(quoteStatus119[m].getText()))quoteStatus119[m].setText(caption);}if(header1115[m]!=null&&quoteStatus119[m]!=null)header1115[m].setContentDescription(metalName54(m)+" · "+price81[m].getText()+" · "+quoteStatus119[m].getText()+" · "+(prefs.getBoolean("open58:"+m,m==0)?tr36("Restrânge detalii","Collapse details"):tr36("Extinde detalii","Expand details")));
 }
 void update81(int m){if(dailyPanels92[m]!=null&&dailyPanels92[m].getVisibility()==android.view.View.VISIBLE)dailyRows92(dailyPanels92[m],m);if(price81[m]==null)return;priceLabel1127(m);caption1127(m,renderRoot1127==null?QuoteEngine.read(prefs):renderRoot1127);
 Trend.Series series=Trend.snapshot(currency+codes[m]);
 if(renderedSeries1127[m]!=series||!currency.equals(renderedCurrency1127[m])){
     renderedSeries1127[m]=series;renderedCurrency1127[m]=currency;
     if(chartViews119[m]!=null)chartViews119[m].invalidate();
     trend86(m);
 }

 LinearLayout d=details81[m];if(d==null||d.getVisibility()!=View.VISIBLE)return;if(calcResult83[m]!=null){calculate83(m);return;}d.removeAllViews();double q=Double.NaN;try{q=QuoteEngine.price(prefs,codes[m],currency,false);}catch(Exception ignored){}

 button33(d,tr36("Grafic spot local","Local spot chart"),()->spot1129(m)).setTag("spot1129-"+m);
 Button history85=button33(d,tr36("Istoric","History"),()->showMetalHistory(m));history85.setCompoundDrawables(icon85(false),null,null,null);history85.setCompoundDrawablePadding(dp(6));history85.setTextSize(13);history85.setAllCaps(false);history85.setMinHeight(0);history85.setMinimumHeight(0);history85.setMinWidth(0);history85.setMinimumWidth(0);history85.setPadding(dp(12),0,dp(12),0);history85.setBackground(frame84(0xFF211B12,0xFFA88B58,24));LinearLayout.LayoutParams h87=new LinearLayout.LayoutParams(-2,dp(36));h87.gravity=android.view.Gravity.END;history85.setLayoutParams(h87);d.removeView(history85);LinearLayout actions92=new LinearLayout(this);actions92.setGravity(android.view.Gravity.END);LinearLayout.LayoutParams actionSpace98=new LinearLayout.LayoutParams(-1,-2);actionSpace98.setMargins(dp(2),dp(12),dp(2),dp(12));d.addView(actions92,actionSpace98);Button daily92=new Button(this);daily92.setText(tr36("Cotații zilnice","Daily quotes"));historyButton90(daily92,false);daily92.setBackground(frame84(0xFF211B12,0xFF65543A,24));daily92.setCompoundDrawables(calendar92(),null,null,null);daily92.setCompoundDrawablePadding(dp(5));LinearLayout.LayoutParams dailyParams92=new LinearLayout.LayoutParams(0,dp(78),1);dailyParams92.setMargins(0,0,dp(8),0);actions92.addView(daily92,dailyParams92);actions92.addView(history85,new LinearLayout.LayoutParams(0,dp(78),1));LinearLayout dailyPanel92=new LinearLayout(this);dailyPanel92.setOrientation(LinearLayout.VERTICAL);dailyPanel92.setPadding(dp(12),dp(12),dp(12),dp(12));dailyPanel92.setBackground(frame84(0xFF101010,0xFF39332A,16));LinearLayout.LayoutParams dailySpace96=new LinearLayout.LayoutParams(-1,-2);dailySpace96.setMargins(dp(2),dp(10),dp(2),dp(10));d.addView(dailyPanel92,dailySpace96);dailyPanel92.setVisibility(android.view.View.GONE);daily92.setOnClickListener(v->showDaily101(m));dailyPanels92[m]=null;d.removeView(dailyPanel92);history85.setText(tr36("Istoric","History"));history85.setCompoundDrawables(historyIcon89(),null,null,null);
 LinearLayout calcHead93=new LinearLayout(this);calcHead93.setGravity(android.view.Gravity.CENTER);d.addView(calcHead93,new LinearLayout.LayoutParams(-1,-2));Button calcToggle93=new Button(this);calcToggle93.setText(tr36("Calculator","Calculator"));historyButton90(calcToggle93,false);calcToggle93.setBackground(frame84(0xFF211B12,0xFF65543A,24));calcToggle93.setCompoundDrawables(icon85(true),null,null,null);calcToggle93.setCompoundDrawablePadding(dp(6));calcHead93.addView(calcToggle93,new LinearLayout.LayoutParams(-2,dp(44)));android.view.View calcArrow93=new android.view.View(this);calcArrow93.setBackground(chevron91(m));LinearLayout calc93=new LinearLayout(this);calc93.setOrientation(LinearLayout.VERTICAL);LinearLayout calcBar94=new LinearLayout(this);calcBar94.setGravity(android.view.Gravity.END);calc93.addView(calcBar94);calcBar94.addView(calcArrow93,new LinearLayout.LayoutParams(dp(32),dp(32)));d.addView(calc93,new LinearLayout.LayoutParams(-1,-2));boolean calcOpen93=prefs.getBoolean("calcOpen93:"+m,false);calc93.setVisibility(calcOpen93?android.view.View.VISIBLE:android.view.View.GONE);calcArrow93.setRotation(calcOpen93?180:0);android.view.View.OnClickListener toggle93=v->{boolean open=calc93.getVisibility()!=android.view.View.VISIBLE;calc93.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);calcArrow93.animate().rotation(open?180:0).setDuration(160).start();prefs.edit().putBoolean("calcOpen93:"+m,open).apply();};calcToggle93.setOnClickListener(toggle93);calcArrow93.setOnClickListener(toggle93);
 LinearLayout line83=new LinearLayout(this);line83.setGravity(android.view.Gravity.CENTER_VERTICAL);calc93.addView(line83);
 EditText weight83=new EditText(this);weight83.setSingleLine(true);weight83.setInputType(8194);weight83.setTextSize(16);weight83.setHint(tr36("Greutate (g)","Weight (g)"));LinearLayout weightBox85=field85(line83,tr36("Greutate · grame","Weight · grams"));weight83.setBackground(frame84(0xFF171717,0xFF39332A,12));weight83.setPadding(dp(12),0,dp(12),0);weightBox85.addView(weight83,new LinearLayout.LayoutParams(-1,dp(48)));calcWeight83[m]=weight83;
 Spinner purity83=new Spinner(this);String[] options83=java.util.Arrays.copyOfRange(purityNames32[m],1,purityNames32[m].length);ArrayAdapter<String> adapter83=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,options83);adapter83.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);purity83.setAdapter(adapter83);LinearLayout purityBox85=field85(line83,tr36("Puritate","Purity"));purity83.setBackground(frame84(0xFF171717,0xFF39332A,12));purity83.setPadding(dp(10),0,dp(10),0);purityBox85.addView(purity83,new LinearLayout.LayoutParams(-1,dp(48)));purity83.setVisibility(android.view.View.GONE);Button pick86=new Button(this);pick86.setAllCaps(false);pick86.setTextSize(13);pick86.setPadding(dp(4),0,dp(4),0);pick86.setMinHeight(0);pick86.setMinimumHeight(0);pick86.setTextColor(0xFFE8D6B5);pick86.setBackground(frame84(0xFF171717,0xFF39332A,12));purityBox85.addView(pick86,new LinearLayout.LayoutParams(-1,-2));pick86.setTag("quote-purity-picker-1120-"+codes[m]);pick86.setText(clean90(options83[0]));stylePurity112(pick86,m,options83[0]);pick86.setOnClickListener(v->purity86(m,purity83,pick86,options83));calcPurity83[m]=purity83;
 LinearLayout result84=new LinearLayout(this);result84.setOrientation(LinearLayout.VERTICAL);result84.setPadding(dp(12),dp(12),dp(12),dp(12));result84.setBackground(frame84(0xFF0A0A0A,0xFF39332A,16));calc93.addView(result84,new LinearLayout.LayoutParams(-1,-2));label33(result84,tr36("VALOARE ESTIMATĂ","ESTIMATED VALUE"),11,0xFFAAAAAA);calcResult83[m]=label33(result84,"—",30,0xFFE8D6B5);calcResult83[m].setGravity(android.view.Gravity.CENTER);calcResult83[m].setTypeface(android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL));calcInfo84[m]=label33(result84,"—",13,0xFFAAAAAA);
 d.removeView(calcHead93);d.removeView(calc93);calcHead93.removeView(calcToggle93);LinearLayout.LayoutParams cp95=new LinearLayout.LayoutParams(0,dp(78),1);cp95.setMargins(0,0,dp(8),0);actions92.addView(calcToggle93,1,cp95);for(int i95=0;i95<actions92.getChildCount();i95++){android.view.View v95=actions92.getChildAt(i95);if(v95 instanceof Button){Button b95=(Button)v95;b95.setTextSize(11);b95.setPadding(dp(2),0,dp(2),0);b95.setMinWidth(0);b95.setMinimumWidth(0);b95.setCompoundDrawablePadding(dp(2));b95.setCompoundDrawables(null,i95==0?calendar92():i95==1?icon85(true):icon85(false),null,null);b95.setBackground(frame84(0xFF211B12,0xFF65543A,14));b95.setTextColor(0xFFE8D6B5);b95.setGravity(android.view.Gravity.CENTER);b95.setMaxLines(2);b95.setAllCaps(false);b95.setSingleLine(false);b95.setMaxLines(2);b95.setIncludeFontPadding(false);b95.setMinHeight(0);b95.setMinimumHeight(0);b95.setPadding(dp(4),dp(8),dp(4),dp(8));b95.setCompoundDrawablePadding(dp(5));b95.setTextSize(11);b95.setAutoSizeTextTypeUniformWithConfiguration(9,11,1,android.util.TypedValue.COMPLEX_UNIT_SP);b95.setElevation(0);b95.setStateListAnimator(null);b95.setBackgroundTintList(null);b95.setBackground(frame84(0xFF211B12,0xFF65543A,12));final Button stable99=b95;stable99.post(()->{stable99.setBackgroundTintList(null);stable99.setBackground(frame84(0xFF211B12,0xFF65543A,12));stable99.setPadding(dp(4),dp(8),dp(4),dp(8));stable99.setMinimumWidth(0);stable99.setMinWidth(0);stable99.setMinimumHeight(0);stable99.setMinHeight(0);stable99.setAllCaps(false);stable99.setTextColor(0xFFE8D6B5);stable99.setElevation(0);stable99.setStateListAnimator(null);});}}calc93.setPadding(dp(12),dp(12),dp(12),dp(12));calc93.setBackground(frame84(0xFF101010,0xFF39332A,16));LinearLayout.LayoutParams calcSpace97=new LinearLayout.LayoutParams(-1,-2);calcSpace97.setMargins(dp(2),dp(10),dp(2),dp(10));actions92.setGravity(android.view.Gravity.CENTER_VERTICAL);actions92.setBaselineAligned(false);actions92.setClipChildren(false);actions92.setClipToPadding(false);actions92.setPadding(dp(2),dp(4),dp(2),dp(4));d.setClipChildren(false);d.setClipToPadding(false);for(int j100=0;j100<actions92.getChildCount();j100++){android.view.View child100=actions92.getChildAt(j100);LinearLayout.LayoutParams lp100=new LinearLayout.LayoutParams(0,dp(72),1);lp100.gravity=android.view.Gravity.CENTER_VERTICAL;lp100.setMargins(0,0,j100==2?0:dp(8),0);child100.setLayoutParams(lp100);child100.setTranslationY(0);if(child100 instanceof Button){Button b100=(Button)child100;b100.post(()->{b100.setTranslationY(0);b100.setGravity(android.view.Gravity.CENTER);b100.setPadding(dp(3),dp(7),dp(3),dp(7));b100.setBackground(new android.graphics.drawable.InsetDrawable(frame84(0xFF211B12,0xFF65543A,12),dp(1)));});}}Button[] old102={daily92,calcToggle93,history85};actions92.removeAllViews();for(int k102=0;k102<3;k102++){final Button original102=old102[k102];LinearLayout item102=new LinearLayout(this);item102.setOrientation(LinearLayout.VERTICAL);item102.setGravity(android.view.Gravity.CENTER);item102.setPadding(dp(3),dp(6),dp(3),dp(6));item102.setBackground(frame84(0xFF211B12,0xFF857354,12));LinearLayout.LayoutParams lp102=new LinearLayout.LayoutParams(0,dp(72),1);lp102.setMargins(0,0,k102==2?0:dp(8),0);actions92.addView(item102,lp102);android.widget.ImageView image102=new android.widget.ImageView(this);image102.setImageDrawable(k102==0?calendar102():icon85(k102==1));item102.addView(image102,new LinearLayout.LayoutParams(dp(22),dp(22)));TextView text102=new TextView(this);text102.setText(original102.getText());text102.setTextColor(0xFFE8D6B5);text102.setGravity(android.view.Gravity.CENTER);text102.setTextSize(11);text102.setMaxLines(2);text102.setIncludeFontPadding(false);LinearLayout.LayoutParams label102=new LinearLayout.LayoutParams(-1,-2);label102.topMargin=dp(6);item102.addView(text102,label102);item102.setContentDescription(original102.getText());item102.setFocusable(true);item102.setOnClickListener(v->original102.performClick());}d.addView(calc93,calcSpace97);
 LinearLayout weightRow102=new LinearLayout(this);weightRow102.setBaselineAligned(false);weightRow102.setGravity(android.view.Gravity.TOP);android.view.ViewGroup oldWeight104=(android.view.ViewGroup)weight83.getParent();oldWeight104.removeView(weight83);android.view.ViewGroup oldRow104=(android.view.ViewGroup)oldWeight104.getParent();oldRow104.removeView(oldWeight104);EditText oz102=new EditText(this);oz102.setInputType(8194);weightField104(weightRow102,tr36("Grame (g)","Grams (g)"),weight83);weightField104(weightRow102,tr36("Uncii troy (oz)","Troy ounces (oz)"),oz102);weight83.setHint(tr36("Greutate (g)","Weight (g)"));oz102.setHint(tr36("Greutate (oz)","Weight (oz)"));calc93.addView(section104(tr36("Calculator","Calculator"),"",icon85(true)),1,new LinearLayout.LayoutParams(-1,-2));calc93.addView(weightRow102,2,new LinearLayout.LayoutParams(-1,-2));TextView conversion102=new TextView(this);conversion102.setText(R.string.ounce_conversion);conversion102.setTextColor(0xFFAAAAAA);conversion102.setTextSize(11);conversion102.setGravity(android.view.Gravity.CENTER);calc93.addView(conversion102,3,new LinearLayout.LayoutParams(-1,-2));boolean[] lock102={false};bindWeight102(weight83,oz102,false,lock102,m);bindWeight102(oz102,weight83,true,lock102,m);
 weight83.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){calculate83(m);}public void afterTextChanged(android.text.Editable e){}});
 purity83.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> a,android.view.View v,int pos,long id){calculate83(m);}public void onNothingSelected(android.widget.AdapterView<?> a){}});calculate83(m);

 }

 EditText[] calcWeight83=new EditText[4];Spinner[] calcPurity83=new Spinner[4];TextView[] calcResult83=new TextView[4];
 void calculate83(int m){if(calcResult83[m]==null)return;try{double w=Double.parseDouble(calcWeight83[m].getText().toString().replace(',','.'));int k=calcPurity83[m].getSelectedItemPosition()+1;double q=QuoteEngine.price(prefs,codes[m],currency,false);double value=w*q*purityValues32[m][k]/1000;if(calcInfo84[m]!=null)calcInfo84[m].setText(String.format(java.util.Locale.getDefault(),"%s: %.3f g   ·   %.2f %s/g",tr36("Metal pur","Pure metal"),w*purityValues32[m][k]/1000,q*purityValues32[m][k]/1000,currency));calcResult83[m].setText(w>=0&&q>0&&Double.isFinite(value)?String.format(java.util.Locale.getDefault(),"%.2f %s",value,currency):"—");}catch(Exception e){calcResult83[m].setText("—");if(calcInfo84[m]!=null)calcInfo84[m].setText("—");}}

 TextView[] calcInfo84=new TextView[4];
 android.graphics.drawable.GradientDrawable frame84(int bg,int stroke,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(bg);d.setStroke(dp(1),stroke);d.setCornerRadius(dp(radius));return d;}
 android.graphics.drawable.Drawable icon84(final boolean database){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFFC6A575);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.6f);if(database){c.drawOval(3,2,21,8,p);c.drawLine(3,5,3,19,p);c.drawLine(21,5,21,19,p);for(int y:new int[]{7,13,16})c.drawArc(3,y,21,y+6,0,180,false,p);}else{c.drawRoundRect(2,5,22,21,3,3,p);c.drawLine(4,5,17,2,p);c.drawRoundRect(15,10,23,16,2,2,p);c.drawCircle(18,13,.6f,p);}c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(20),dp(20));return d;}

 LinearLayout field85(LinearLayout row,String name){LinearLayout field=new LinearLayout(this);field.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(10));row.addView(field,lp);label33(field,name,12,0xFFAAAAAA);return field;}
 android.graphics.drawable.Drawable icon85(final boolean calculator){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFFE8D6B5);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);if(calculator){c.drawRoundRect(5,2,19,22,2,2,p);c.drawLine(8,7,16,7,p);for(int y:new int[]{11,15,19})for(int x:new int[]{9,15})c.drawPoint(x,y,p);}else{c.drawArc(3,3,21,21,205,315,false,p);c.drawLine(3,4,3,10,p);c.drawLine(3,10,9,10,p);c.drawLine(12,7,12,12,p);c.drawLine(12,12,16,14,p);}c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(20),dp(20));return d;}

 AlertDialog purity86(int m,Spinner spinner,Button pick,String[] options){
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(10),dp(10),dp(10),dp(10));
 TextView heading=new TextView(this);heading.setText(tr36("Selectează puritatea","Select purity"));heading.setTextColor(0xFFE8D6B5);heading.setTextSize(16);heading.setGravity(android.view.Gravity.CENTER);heading.setTag("quote-purity-heading-1120-"+codes[m]);heading.setCompoundDrawables(null,metalBadge1120(m,36),null,null);heading.setCompoundDrawablePadding(dp(6));panel.addView(heading);
 TextView sub=new TextView(this);sub.setText(metalName54(m));sub.setGravity(android.view.Gravity.CENTER);sub.setTextColor(0xFFAAAAAA);sub.setTextSize(12);panel.addView(sub);
 ScrollView scroll=new ScrollView(this);panel.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp((adaptive1126()?80:55)*options.length),Math.min(dp(360),Math.max(dp(72),getResources().getDisplayMetrics().heightPixels-dp(adaptive1126()?300:235))))));LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);
 AlertDialog dialog=new AlertDialog.Builder(this).setView(panel).create();
 for(int i=0;i<options.length;i++){final int k=i;boolean selected=i==spinner.getSelectedItemPosition();LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(6),dp(5),dp(6),dp(5));row.setMinimumHeight(dp(50));row.setTag("quote-purity-option-1120-"+codes[m]+"-"+i);row.setSelected(selected);row.setFocusable(true);row.setBackground(frame84(selected?0xFF30291D:0xFF202020,selected?0xFFC6A575:0xFF343434,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(2),0,dp(2));list.addView(row,lp);
 ImageView badge=metalBadgeView1120(m,36);row.addView(badge,new LinearLayout.LayoutParams(dp(36),dp(36)));
 LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);labels.setPadding(dp(7),0,0,0);row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));TextView title=new TextView(this);title.setText(mark112(options[i]));title.setTextColor(0xFFE8D6B5);title.setTextSize(14);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);labels.addView(title);TextView detail=new TextView(this);detail.setText(getString(R.string.permille_label,exact1126(purityValues32[m][i+1])).replace(" ‰"," ‰"));detail.setTextColor(0xFFAAAAAA);detail.setTextSize(11);labels.addView(detail);
 TextView percent=new TextView(this);percent.setText(getString(R.string.percent_label,new java.text.DecimalFormat("0.##").format(purityValues32[m][i+1]/10.0)));percent.setTextColor(0xFFC6A575);percent.setTextSize(12);row.addView(percent);ImageView tick=new ImageView(this);tick.setImageDrawable(tick112(selected));LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(20),dp(20));tl.setMargins(dp(6),0,0,0);row.addView(tick,tl);
 row.setContentDescription(title.getText()+", "+detail.getText()+", "+percent.getText());labels.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);percent.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);tick.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
 row.setOnClickListener(v->{spinner.setSelection(k);stylePurity112(pick,m,options[k]);calculate83(m);dialog.dismiss();});}
 button33(panel,tr36("Închide","Close"),dialog::dismiss);scroll.setVerticalScrollBarEnabled(true);secure119(dialog);dialog.show();decorateDialog(dialog);compactWidth89(dialog);return dialog;
 }
 String mark112(String name){return name.trim().split("[ ·(]")[0];}
 // Use the exact same metal artwork as the quote header and the holdings list.
 android.graphics.drawable.Drawable metalBadge1120(int metal,int sizeDp){
  android.graphics.drawable.Drawable badge=badge77(metal);badge.setBounds(0,0,dp(sizeDp),dp(sizeDp));return badge;
 }
 ImageView metalBadgeView1120(int metal,int sizeDp){
  ImageView badge=new ImageView(this);badge.setImageDrawable(metalBadge1120(metal,sizeDp));badge.setScaleType(ImageView.ScaleType.FIT_CENTER);badge.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);return badge;
 }
 void stylePurity112(Button pick,int m,String name){
  pick.setText(clean90(name));pick.setTextColor(0xFFE8D6B5);
  pick.setGravity(android.view.Gravity.CENTER);pick.setMinWidth(0);pick.setMinimumWidth(0);
  pick.setMinimumHeight(dp(48));pick.setMinHeight(dp(48));pick.setPadding(dp(6),dp(5),dp(6),dp(5));
  pick.setCompoundDrawablePadding(dp(6));pick.setCompoundDrawablesRelative(metalBadge1120(m,30),null,null,null);
  pick.setCompoundDrawableTintList(null);
  pick.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33EAC875),frame84(0xFF171717,0xFF39332A,12),null));
 }
 android.graphics.drawable.Drawable tick112(boolean selected){return new android.graphics.drawable.Drawable(){final android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(selected?0xFFE8D6B5:0xFF625B50);c.drawCircle(12,12,9,p);if(selected){c.drawLine(7,12,10,15,p);c.drawLine(10,15,17,8,p);}c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};}
 int start86(Trend.Series series){if(series==null)return -1;double[] a=series.values;int i=Math.max(0,a.length-7);return a.length-i>=2&&a[i]>0?i:-1;}
 void trend86(int m){if(change81[m]==null)return;Trend.Series series=Trend.snapshot(currency+codes[m]);double[] a=series==null?null:series.values;int i=start86(series);double pct=i<0?Double.NaN:(a[a.length-1]/a[i]-1)*100;change81[m].setText(Double.isFinite(pct)?String.format(java.util.Locale.getDefault(),"%s %+.2f%%",pct>0?"▲":pct<0?"▼":"▬",pct):"—");change81[m].setTextColor(!Double.isFinite(pct)||pct==0?0xFFAAAAAA:pct>0?MetalStyle1127.UP:MetalStyle1127.DOWN);}
 void chart86(android.graphics.Canvas c,int width,int m,int tint){android.graphics.Paint p=chartPaint1128;p.reset();p.setFlags(android.graphics.Paint.ANTI_ALIAS_FLAG|android.graphics.Paint.FILTER_BITMAP_FLAG);p.setTextSize(dp(11));p.setColor(0xFFAAAAAA);float l=dp(4),r=width-dp(55),top=dp(30),bottom=dp(135);String id=currency+codes[m];Trend.Series snap=Trend.snapshot(id);double[] a=snap==null?null:snap.values;long[] dates=snap==null?null:snap.dates;int i=start86(snap);long checked=prefs.getLong("trend26:"+currency+":"+codes[m]+":success1111",0);boolean cached=checked<=0||checked>System.currentTimeMillis()||!java.time.Instant.ofEpochMilli(checked).atZone(java.time.ZoneId.systemDefault()).toLocalDate().equals(java.time.LocalDate.now());c.drawText(cached?tr36("Futures Yahoo · salvate","Yahoo futures · cached"):tr36("Futures Yahoo · ultimele 7 sesiuni","Yahoo futures · last 7 sessions"),l,dp(14),p);if(i<0){c.drawText(tr36("Istoric insuficient","Insufficient history"),l,dp(55),p);return;}double lo=a[i],hi=lo;for(int j=i;j<a.length;j++){lo=Math.min(lo,a[j]);hi=Math.max(hi,a[j]);}double delta=(a[a.length-1]-a[i])/31.1034768,pct=(a[a.length-1]/a[i]-1)*100;int change=pct>0?MetalStyle1127.UP:pct<0?MetalStyle1127.DOWN:0xFFAAAAAA;for(int k=0;k<4;k++){float y=top+(bottom-top)*k/3;p.setColor(0xFF39332A);if(dash1128==null)dash1128=new android.graphics.DashPathEffect(new float[]{dp(3),dp(4)},0);p.setPathEffect(dash1128);c.drawLine(l,y,r,y,p);p.setPathEffect(null);p.setColor(0xFFAAAAAA);p.setTextSize(dp(9));c.drawText(String.format(java.util.Locale.getDefault(),"%.2f",(hi-(hi-lo)*k/3)/31.1034768),r+dp(5),y+dp(3),p);}android.graphics.Path path=line1128;path.rewind();boolean gaps=false;float first=0,last=0,yy=0;for(int j=i;j<a.length;j++){float x=l+(r-l)*(float)(j-i)/(a.length-i-1);float y=top+(bottom-top)*(float)(hi==lo?.5:(hi-a[j])/(hi-lo));if(j==i){path.moveTo(x,y);first=x;}else if(dates[j]-dates[j-1]>1){gaps=true;path.moveTo(x,y);p.setColor(MetalStyle1127.GOLD);c.drawText("⋯",(x+last)/2-dp(4),bottom-dp(3),p);}else path.lineTo(x,y);
 if(dates[j]==selectedDate1128[m]){p.setColor(MetalStyle1127.GOLD);c.drawLine(x,top,x,bottom,p);c.drawCircle(x,y,dp(4),p);}
 last=x;yy=y;}android.graphics.Path area=area1128;area.set(path);area.lineTo(last,bottom);area.lineTo(first,bottom);area.close();p.setShader(new android.graphics.LinearGradient(0,top,0,bottom,new int[]{(tint&0xFFFFFF)|0x52000000,(tint&0xFFFFFF)|0x19000000,tint&0xFFFFFF},new float[]{0,.6f,1},android.graphics.Shader.TileMode.CLAMP));if(!gaps)c.drawPath(area,p);p.setShader(null);p.setColor(tint);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.65f*getResources().getDisplayMetrics().density);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);c.drawPath(path,p);p.setStyle(android.graphics.Paint.Style.FILL);c.drawCircle(last,yy,dp(3),p);p.setTextSize(dp(9));p.setColor(0xFFAAAAAA);for(int k=0;k<a.length-i;k++){String day=java.time.LocalDate.ofEpochDay(dates[i+k]).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"));float x=l+(r-l)*k/(a.length-i-1);c.drawText(day,Math.max(l,x-p.measureText(day)/2),bottom+dp(15),p);}float mid=width/2f;for(int k=0;k<2;k++){float x=k==0?l:mid+dp(3),right=k==0?mid-dp(3):width-dp(4);p.setColor(0xFF171717);c.drawRoundRect(x,dp(162),right,dp(218),dp(10),dp(10),p);p.setColor(0xFF39332A);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(1));c.drawRoundRect(x,dp(162),right,dp(218),dp(10),dp(10),p);p.setStyle(android.graphics.Paint.Style.FILL);p.setTextSize(dp(10));p.setColor(k==0?0xFFFF9299:MetalStyle1127.UP);c.drawText(k==0?tr36("Minim · sesiuni","Low · sessions"):tr36("Maxim · sesiuni","High · sessions"),x+dp(9),dp(177),p);p.setTextSize(dp(18));p.setColor(0xFFE8D6B5);c.drawText(String.format(java.util.Locale.getDefault(),"%.2f",(k==0?lo:hi)/31.1034768),x+dp(9),dp(198),p);p.setTextSize(dp(10));p.setColor(0xFFAAAAAA);c.drawText(currency+"/g",x+dp(9),dp(211),p);}p.setColor(change);p.setTextSize(dp(11));c.drawText(String.format(java.util.Locale.getDefault(),"%+.2f %s/g · %d %s",delta,currency,a.length-i,tr36("sesiuni","sessions")),l,dp(236),p);}

 void compactOption88(LinearLayout panel,Button b,boolean selected){b.setAllCaps(false);b.setTextSize(13);b.setTextColor(0xFFE8D6B5);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(10),dp(6),dp(10),dp(6));b.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);b.setElevation(0);b.setStateListAnimator(null);b.setBackground(frame84(selected?0xFF292319:0xFF191919,selected?0xFFA88B58:0xFF302A20,9));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(2),0,dp(2));panel.addView(b,lp);}
 android.graphics.drawable.Drawable historyIcon88(){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/28f,getBounds().height()/28f);p.setColor(0xFF393020);c.drawRoundRect(0,0,28,28,6,6,p);android.graphics.drawable.Drawable icon=icon85(false);icon.setBounds(4,4,24,24);icon.draw(c);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(26),dp(26));return d;}

 void compactWidth89(AlertDialog dialog){if(dialog.getWindow()!=null)dialog.getWindow().setLayout(Math.min(dp(380),(int)(getResources().getDisplayMetrics().widthPixels*.92)),-2);}
 android.graphics.drawable.Drawable historyIcon89(){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/28f,getBounds().height()/24f);p.setColor(0xFFD9BE85);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);c.drawLine(3,19,3,5,p);c.drawLine(3,19,21,19,p);android.graphics.Path line=new android.graphics.Path();line.moveTo(6,15);line.lineTo(10,10);line.lineTo(14,13);line.lineTo(20,5);c.drawPath(line,p);p.setColor(0xFF65543A);c.drawLine(26,4,26,20,p);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(28),dp(24));return d;}

 String clean90(String text){return text.replace("▾","").replace("⌄","").replace("▼","").trim();}
 void choose90(String title,String[] names,int selected,java.util.function.IntConsumer callback){LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(10),dp(8),dp(10),dp(8));label33(panel,title,16,0xFFE8D6B5);ScrollView scroll=new ScrollView(this);panel.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(360),dp(56)*names.length)));LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);AlertDialog dialog=new AlertDialog.Builder(this).setView(panel).create();for(int i=0;i<names.length;i++){final int k=i;Button b=new Button(this);b.setText(i==selected?getString(R.string.checked_suffix,clean90(names[i])):clean90(names[i]));compactOption88(list,b,i==selected);b.setOnClickListener(v->{dialog.dismiss();callback.accept(k);});}secure119(dialog);dialog.show();decorateDialog(dialog);compactWidth89(dialog);}
 void historyButton90(Button b,boolean selected){b.setAllCaps(false);b.setTextSize(13);b.setTextColor(selected?0xFF17130C:0xFFE8D6B5);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(5),0,dp(5),0);b.setElevation(0);b.setStateListAnimator(null);b.setBackground(frame84(selected?0xFFC6A575:0xFF171717,selected?0xFFE8D6B5:0xFF39332A,10));}

 boolean pullActive91;float pullX91,pullY91;android.widget.ProgressBar pullBar91;
 boolean top91(android.view.View v){if(v instanceof android.widget.ScrollView)return !v.canScrollVertically(-1);if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(g.getChildAt(i).isShown()&&!top91(g.getChildAt(i)))return false;}return true;}
 void pull91(android.view.MotionEvent e){int action=e.getActionMasked();if(action==0){pullActive91=tab33==0&&shield40==null&&home33!=null&&top91(home33)&&!busy;pullX91=e.getX();pullY91=e.getY();}if(action==android.view.MotionEvent.ACTION_POINTER_DOWN||action==3)pullActive91=false;if(action==1&&pullActive91){pullActive91=false;float dy=e.getY()-pullY91,dx=e.getX()-pullX91;if(dy>dp(90)&&dy>2*Math.abs(dx)&&tab33==0&&!busy){reset();if(busy){android.widget.ProgressBar bar=new android.widget.ProgressBar(this);bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(0xFFC6A575));android.view.ViewGroup root=findViewById(android.R.id.content);android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(dp(32),dp(32),android.view.Gravity.TOP|android.view.Gravity.CENTER_HORIZONTAL);lp.topMargin=dp(12);root.addView(bar,lp);bar.postDelayed(new Runnable(){public void run(){if(busy&&!isDestroyed())bar.postDelayed(this,200);else root.removeView(bar);}},200);}}}}
 android.graphics.drawable.Drawable chevron91(int m){return new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();float x=b.exactCenterX(),y=b.exactCenterY(),r=Math.min(b.width(),b.height())/2f-dp(1);int color=new int[]{0xFFD6B77A,0xFFC2C9D0,0xFFA7B9C9,0xFFD0D3CB}[m];p.setStyle(android.graphics.Paint.Style.FILL);p.setColor((color&0xFFFFFF)|0x22000000);c.drawCircle(x,y,r,p);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(color);c.drawCircle(x,y,r,p);p.setStrokeWidth(dp(2));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);android.graphics.Path path=new android.graphics.Path();path.moveTo(x-dp(5),y-dp(2));path.lineTo(x,y+dp(3));path.lineTo(x+dp(5),y-dp(2));c.drawPath(path,p);}public void setAlpha(int a){}public void setColorFilter(android.graphics.ColorFilter f){}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};}

 LinearLayout[] dailyPanels92=new LinearLayout[4];
 android.graphics.drawable.Drawable backIcon92(){return smallIcon92(false);}
 android.graphics.drawable.Drawable calendar92(){return smallIcon92(true);}
 android.graphics.drawable.Drawable smallIcon92(boolean calendar){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFF393020);p.setStyle(android.graphics.Paint.Style.FILL);c.drawCircle(12,12,11,p);p.setColor(0xFFE8D6B5);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);if(calendar){c.drawRoundRect(5,6,19,19,2,2,p);c.drawLine(5,10,19,10,p);c.drawLine(9,4,9,8,p);c.drawLine(15,4,15,8,p);c.drawPoint(9,14,p);c.drawPoint(15,14,p);}else{c.drawLine(6,12,18,12,p);c.drawLine(6,12,11,7,p);c.drawLine(6,12,11,17,p);}c.restore();}public void setAlpha(int a){}public void setColorFilter(android.graphics.ColorFilter f){}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(24),dp(24));return d;}
 void dailyRows92(LinearLayout panel,int m){panel.removeAllViews();LinearLayout title=new LinearLayout(this);title.setOrientation(LinearLayout.VERTICAL);title.setGravity(android.view.Gravity.CENTER);title.setPadding(0,dp(8),0,dp(16));panel.addView(title,new LinearLayout.LayoutParams(-1,-2));android.widget.ImageView icon=new android.widget.ImageView(this);icon.setImageDrawable(calendar102());title.addView(icon,new LinearLayout.LayoutParams(dp(28),dp(28)));TextView heading=new TextView(this);heading.setText(tr36("Cotații zilnice","Daily quotes"));heading.setTextSize(22);heading.setTextColor(0xFFE8D6B5);heading.setGravity(android.view.Gravity.CENTER);title.addView(heading,new LinearLayout.LayoutParams(-1,-2));TextView sub=new TextView(this);sub.setText(getString(R.string.daily_futures_label,currency));sub.setTextColor(0xFFAAAAAA);sub.setTextSize(12);sub.setGravity(android.view.Gravity.CENTER);title.addView(sub,new LinearLayout.LayoutParams(-1,-2));String id=currency+codes[m];Trend.Series snap=Trend.snapshot(id);double[] values=snap==null?null:snap.values;long[] dates=snap==null?null:snap.dates;if(values==null||dates==null||values.length!=dates.length){label33(panel,tr36("Istoric indisponibil","History unavailable"),13,0xFFAAAAAA);return;}java.util.TreeMap<Long,Double> data=new java.util.TreeMap<>();for(int i=0;i<values.length;i++)if(Double.isFinite(values[i])&&values[i]>0)data.put(dates[i],values[i]/31.1034768);int count=0;for(java.util.Map.Entry<Long,Double> e:data.descendingMap().entrySet()){if(count++>=7)break;LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setBaselineAligned(false);row.setPadding(dp(12),dp(8),dp(12),dp(8));row.setBackground(frame84(0xFF191919,0xFF39332A,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(4));panel.addView(row,lp);LinearLayout left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);row.addView(left,new LinearLayout.LayoutParams(0,-2,1));TextView date=new TextView(this);date.setText(java.time.LocalDate.ofEpochDay(e.getKey()).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy",java.util.Locale.getDefault())));date.setTextColor(0xFFE8D6B5);date.setTextSize(14);left.addView(date);java.util.Map.Entry<Long,Double> prev=data.lowerEntry(e.getKey());if(prev!=null){double change=(e.getValue()/prev.getValue()-1)*100;TextView delta=new TextView(this);delta.setText(getString(R.string.signed_change,change>0?"↗ ":change<0?"↘ ":"",change));delta.setTextSize(12);delta.setTextColor(change>0?MetalStyle1127.UP:change<0?MetalStyle1127.DOWN:0xFFAAAAAA);left.addView(delta);}TextView price=new TextView(this);String symbol="RON".equals(currency)?"lei":"EUR".equals(currency)?"€":"USD".equals(currency)?"$":java.util.Currency.getInstance(currency).getSymbol();price.setText(getString(R.string.quote_amount,e.getValue(),currency));price.setSingleLine(true);price.setTextSize(15);price.setTextColor(0xFFE8D6B5);row.addView(price,new LinearLayout.LayoutParams(-2,-2));}if(data.isEmpty())label33(panel,tr36("Istoric indisponibil","History unavailable"),13,0xFFAAAAAA);}

 android.graphics.drawable.Drawable zoomIcon93(int type,boolean selected){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(selected?0xFF17130C:0xFFE8D6B5);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);if(type==2){for(int x:new int[]{4,20})for(int y:new int[]{4,20}){c.drawLine(x,y,x+(x==4?5:-5),y,p);c.drawLine(x,y,x,y+(y==4?5:-5),p);}}else{c.drawCircle(10,10,6,p);c.drawLine(14.5f,14.5f,20,20,p);c.drawLine(7,10,13,10,p);if(type==1)c.drawLine(10,7,10,13,p);}c.restore();}public void setAlpha(int a){}public void setColorFilter(android.graphics.ColorFilter f){}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(18),dp(18));return d;}

 void showDaily101(int m){
 android.app.Dialog dialog=new android.app.Dialog(this);
 android.widget.ScrollView scroll=new android.widget.ScrollView(this);
 LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(16),dp(16),dp(16),dp(16));content.setBackground(frame84(0xFF101010,0xFF65543A,20));
 scroll.setFillViewport(false);scroll.addView(content,new android.widget.ScrollView.LayoutParams(-1,-2));
 LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);content.addView(header,new LinearLayout.LayoutParams(-1,-2));
 Button back=new Button(this);back.setText(tr36("Înapoi","Back"));historyButton90(back,false);back.setCompoundDrawables(backIcon92(),null,null,null);header.addView(back,new LinearLayout.LayoutParams(-2,dp(44)));back.setOnClickListener(v->dialog.dismiss());
 android.view.View space=new android.view.View(this);header.addView(space,new LinearLayout.LayoutParams(0,1,1));

 LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(8),dp(12),dp(8),dp(12));content.addView(panel,new LinearLayout.LayoutParams(-1,-2));dailyRows92(panel,m);

 dialog.setContentView(scroll);secure119(dialog);dialog.show();secure119(dialog);if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(20),dp(520)),-2);}
 }

 void bindWeight102(EditText source,EditText target,boolean fromOz,boolean[] lock,int m){source.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){if(lock[0])return;lock[0]=true;try{java.math.BigDecimal n=new java.math.BigDecimal(s.toString().replace(',','.'));java.math.BigDecimal factor=new java.math.BigDecimal("31.1034768");java.math.BigDecimal result=fromOz?n.multiply(factor):n.divide(factor,10,java.math.RoundingMode.HALF_UP);target.setText(result.stripTrailingZeros().toPlainString());}catch(Exception e){target.setText("");}finally{lock[0]=false;}calculate83(m);}public void afterTextChanged(android.text.Editable e){}});}
 android.graphics.drawable.Drawable calendar102(){return new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFFE8D6B5);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);c.drawRoundRect(3,5,21,21,3,3,p);c.drawLine(7,2,7,8,p);c.drawLine(17,2,17,8,p);c.drawLine(3,11,21,11,p);c.drawPoint(8,15,p);c.drawPoint(16,15,p);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};}

 void weightField104(LinearLayout row,String name,EditText input){LinearLayout field=new LinearLayout(this);field.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(8));row.addView(field,lp);TextView label=new TextView(this);label.setText(name);label.setTextSize(12);label.setTextColor(0xFFAAAAAA);label.setGravity(android.view.Gravity.CENTER);label.setPadding(0,dp(6),0,dp(8));field.addView(label,new LinearLayout.LayoutParams(-1,-2));input.setSingleLine(true);input.setTextSize(15);input.setGravity(android.view.Gravity.CENTER_VERTICAL);input.setPadding(dp(8),0,dp(8),0);input.setBackground(frame84(0xFF171717,0xFF39332A,12));field.addView(input,new LinearLayout.LayoutParams(-1,dp(48)));}
 LinearLayout section104(String name,String subtitle,android.graphics.drawable.Drawable drawable){LinearLayout section=new LinearLayout(this);section.setOrientation(LinearLayout.VERTICAL);section.setGravity(android.view.Gravity.CENTER);section.setPadding(0,dp(8),0,dp(12));android.widget.ImageView image=new android.widget.ImageView(this);image.setImageDrawable(drawable);section.addView(image,new LinearLayout.LayoutParams(dp(28),dp(28)));TextView title=new TextView(this);title.setText(name);title.setTextSize(22);title.setTextColor(0xFFE8D6B5);title.setGravity(android.view.Gravity.CENTER);section.addView(title,new LinearLayout.LayoutParams(-1,-2));if(!subtitle.isEmpty()){TextView sub=new TextView(this);sub.setText(subtitle);sub.setTextSize(12);sub.setTextColor(0xFFAAAAAA);sub.setGravity(android.view.Gravity.CENTER);section.addView(sub,new LinearLayout.LayoutParams(-1,-2));}return section;}

 final int[] health110=new int[providers.length];
 final java.util.ArrayList<android.widget.TextView> dots110=new java.util.ArrayList<>();
 void paint110(android.widget.TextView dot,int state){dot.setTextColor(state==1?0xFF39C77B:state==2?0xFFE05252:state==3?0xFFEAC875:0xFF888888);dot.setContentDescription(state==1?tr36("Funcțională","Working"):state==2?tr36("Indisponibilă","Unavailable"):state==3?tr36("Verificare","Checking"):tr36("Neverificată","Unchecked"));}
 void choices110(LinearLayout panel,AlertDialog dialog,CharSequence[] choices,android.content.DialogInterface.OnClickListener listener,boolean sources){
 if(panel.getChildCount()>0&&panel.getChildAt(0) instanceof TextView){TextView title=(TextView)panel.getChildAt(0);title.setGravity(android.view.Gravity.CENTER);title.setCompoundDrawables(null,icon84(sources),null,null);title.setCompoundDrawablePadding(dp(6));title.setPadding(0,dp(6),0,dp(8));}String selected116=menuCurrency116==null?currency:menuCurrency116;menuCurrency116=null;if(sources)dots110.clear();
 for(int i=0;i<choices.length;i++){final int k=i;String name=choices[i].toString();boolean selected=sources?i==provider:name.equals(selected116);
 LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(9),0,dp(9),0);row.setBackground(frame84(selected?0xFF30291D:0xFF202020,selected?0xFFC5AA76:0xFF343434,12));
 row.setMinimumHeight(dp(48));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(3),0,dp(3));panel.addView(row,lp);
 ImageView icon=new ImageView(this);icon.setImageDrawable(icon84(sources));row.addView(icon,new LinearLayout.LayoutParams(dp(24),dp(24)));
 TextView label=new TextView(this);label.setText(name);label.setTextSize(14);label.setTextColor(0xFFE8D6B5);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
 if(!sources&&!adaptive1126()){TextView sub=new TextView(this);sub.setText(name.equals("RON")?tr36("Leu românesc","Romanian leu"):name.equals("EUR")?"Euro":tr36("Dolar american","US dollar"));sub.setTextSize(10);sub.setTextColor(0xFFAAAAAA);row.addView(sub,new LinearLayout.LayoutParams(-2,-2));}
 if(sources){TextView dot=new TextView(this);dot.setText("●");dot.setTextSize(12);dot.setGravity(android.view.Gravity.CENTER);row.addView(dot,new LinearLayout.LayoutParams(dp(20),-2));dots110.add(dot);paint110(dot,health110[i]);}
 TextView tick=new TextView(this);tick.setGravity(android.view.Gravity.CENTER);tick.setText(selected?"✓":"○");tick.setTextSize(15);tick.setTextColor(selected?0xFFE8D6B5:0xFF625B50);row.addView(tick,new LinearLayout.LayoutParams(dp(22),-2));
 row.setOnClickListener(v->{dialog.dismiss();listener.onClick(dialog,k);});
 }
 if(sources)for(int i=0;i<providers.length;i++){int source=i;boolean fresh=false;for(String code:codes){JSONObject q=QuoteEngine.entry(prefs,code);if(q.optInt("source",-1)==source&&QuoteEngine.fresh(q,QuoteEngine.now()))fresh=true;}paint110(dots110.get(i),fresh?1:0);}
 }
 final android.os.Handler midnight113=new android.os.Handler(android.os.Looper.getMainLooper());
 final Runnable midnightTask113=()->refreshHistory113();
 void refreshHistory113(){
 midnight113.removeCallbacks(midnightTask113);
 if(prefs!=null&&rows!=null&&rows[0]!=null){for(int i=0;i<codes.length;i++)weekly(i);}
 java.time.ZonedDateTime now=java.time.ZonedDateTime.now();
 long delay=java.time.Duration.between(now,now.toLocalDate().plusDays(1).atStartOfDay(now.getZone())).toMillis();
 midnight113.postDelayed(midnightTask113,Math.max(1000,delay));
 }
 void stylePortfolio113(View v){
  if(v instanceof Button){Button b=(Button)v;String tag=String.valueOf(b.getTag());if(tag.equals("portfolio-history-period-1117")||tag.equals("portfolio-holding-toggle-1118")||tag.equals("portfolio-hide-1126"))return;
   if(tag.startsWith("portfolio-currency-")){compactAction1126(b);b.setGravity(Gravity.CENTER);actionStyle1126(b,b.isSelected(),false,false);return;}
   String low=b.getText().toString().toLowerCase(Locale.ROOT);compactAction1126(b);actionStyle1126(b,low.startsWith("+"),isDelete1126(low),false);
   if(low.contains("ascunde")||low.contains("hide")||low.contains("afișează")||low.contains("show")||low.contains("arată")){b.setCompoundDrawables(eye113(low.contains("ascunde")||low.contains("hide")),null,null,null);b.setCompoundDrawablePadding(dp(6));}
  }else if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)stylePortfolio113(g.getChildAt(i));}
 }
 android.graphics.drawable.Drawable eye113(boolean hide){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){final android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFFC6A575);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.7f);android.graphics.Path path=new android.graphics.Path();path.moveTo(2,12);path.quadTo(12,-2,22,12);path.quadTo(12,26,2,12);c.drawPath(path,p);c.drawCircle(12,12,3,p);if(hide)c.drawLine(3,3,21,21,p);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(22),dp(22));return d;}

 void purchaseCalendar114(EditText field){
 if(field.getText().toString().trim().isEmpty())field.setText(java.time.LocalDate.now().toString());
 field.setFocusable(false);field.setClickable(true);field.setCursorVisible(false);
 field.setCompoundDrawablesWithIntrinsicBounds(0,0,android.R.drawable.ic_menu_my_calendar,0);
 field.setOnClickListener(v->{
 java.time.LocalDate date=java.time.LocalDate.now();
 try{date=java.time.LocalDate.parse(field.getText().toString());}catch(Exception ignored){try{date=java.time.LocalDate.parse(field.getText().toString(),java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));}catch(Exception ignored2){}}
 calendar116(field,date);
 });
 }

 android.widget.ArrayAdapter<String> metalAdapter114(){
 String[] names={tr36("Aur","Gold"),tr36("Argint","Silver"),tr36("Paladiu","Palladium"),tr36("Platină","Platinum")};
 return new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names){
 android.view.View item114(int position){
 LinearLayout row=new LinearLayout(Spot.this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(6),dp(10),dp(6));row.setBackground(frame84(0xFF171717,0xFF39332A,12));
 ImageView icon=new ImageView(Spot.this);icon.setImageDrawable(badge77(position));row.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));
 TextView label=new TextView(Spot.this);label.setText(getItem(position));label.setTextColor(0xFFE8D6B5);label.setTextSize(15);label.setPadding(dp(12),0,0,0);row.addView(label,new LinearLayout.LayoutParams(-1,-2));return row;
 }
 @Override public android.view.View getView(int position,android.view.View convert,android.view.ViewGroup parent){return item114(position);}
 @Override public android.view.View getDropDownView(int position,android.view.View convert,android.view.ViewGroup parent){return item114(position);}
 };
 }

 int metalIndex115(String name){String n=name.trim().toLowerCase(java.util.Locale.ROOT);String[][] names={{"aur","gold"},{"argint","silver"},{"paladiu","palladium"},{"platină","platinum"}};for(int i=0;i<4;i++)for(String x:names[i])if(n.equals(x))return i;return -1;}
 boolean metalMenu115(CharSequence[] choices){if(choices.length!=4)return false;for(CharSequence x:choices)if(metalIndex115(x.toString())<0)return false;return true;}

 void metalChoices115(LinearLayout panel,AlertDialog dialog,CharSequence[] choices,android.content.DialogInterface.OnClickListener listener){
 if(panel.getChildCount()>0&&panel.getChildAt(0) instanceof TextView){TextView title=(TextView)panel.getChildAt(0);title.setText(tr36("Selectează metalul","Select metal"));title.setGravity(android.view.Gravity.CENTER);title.setCompoundDrawables(null,badge77(Math.max(0,selectedMetal117)),null,null);title.setCompoundDrawablePadding(dp(6));}
 for(int i=0;i<choices.length;i++){final int k=i;int metal=metalIndex115(choices[i].toString());boolean selected=metal==selectedMetal117;LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(10),0,dp(10),0);row.setBackground(frame84(selected?0xFF30291D:0xFF202020,selected?0xFFC5AA76:0xFF343434,12));row.setMinimumHeight(dp(48));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(3),0,dp(3));panel.addView(row,lp);ImageView icon=new ImageView(this);icon.setImageDrawable(badge77(metal));row.addView(icon,new LinearLayout.LayoutParams(dp(28),dp(28)));TextView label=new TextView(this);label.setText(choices[i]);label.setTextColor(0xFFE8D6B5);label.setTextSize(14);label.setPadding(dp(9),0,0,0);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));TextView tick=new TextView(this);tick.setText(selected?"✓":"○");tick.setTextColor(0xFFE8D6B5);tick.setGravity(android.view.Gravity.CENTER);row.addView(tick,new LinearLayout.LayoutParams(dp(24),-2));row.setOnClickListener(v->{selectedMetal117=metal;dialog.dismiss();listener.onClick(dialog,k);});}
 panel.post(()->{if(dialog.getWindow()!=null)dialog.getWindow().setLayout(Math.min(dp(310),(int)(getResources().getDisplayMetrics().widthPixels*.88)),-2);});
 }
 int selectedMetal117=0;
 String menuCurrency116;
 void compactForm115(android.view.View root){if(root instanceof TextView&&!(root instanceof Button)&&!(root instanceof EditText)){TextView title=(TextView)root;String name=title.getText().toString();if(name.equals(tr36("Adaugă achiziție","Add purchase"))||name.equals(tr36("Editează achiziția","Edit purchase"))){title.setGravity(android.view.Gravity.CENTER);title.setCompoundDrawables(null,icon84(false),null,null);title.setCompoundDrawablePadding(dp(5));}}
 if(root instanceof EditText){EditText e=(EditText)root;e.setTextSize(14);e.setSingleLine(true);uniform116(e);}
 else if(root instanceof Button){Button b=(Button)root;String name=b.getText().toString().trim();if(metalIndex115(name)>=0||name.contains("RON")||name.contains("EUR")||name.contains("USD")){uniform116(b);badge116(b);if(metalIndex115(name)>=0)selectedMetal117=metalIndex115(name);b.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int before,int count){badge116(b);int metal=metalIndex115(s.toString());if(metal>=0)selectedMetal117=metal;}public void afterTextChanged(android.text.Editable e){}});}}
 else if(root instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)root;for(int i=0;i<group.getChildCount();i++)compactForm115(group.getChildAt(i));}
 }
 void uniform116(TextView v){v.setTextSize(14);v.setMinHeight(dp(48));v.setMinimumHeight(dp(48));v.setPadding(dp(12),dp(6),dp(12),dp(6));v.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);v.setBackground(frame84(0xFF171717,0xFF514534,12));android.view.ViewGroup.LayoutParams lp=v.getLayoutParams();if(lp instanceof LinearLayout.LayoutParams){LinearLayout.LayoutParams m=(LinearLayout.LayoutParams)lp;m.width=-1;m.height=-2;m.setMargins(0,dp(3),0,dp(3));v.setLayoutParams(m);}}
 void badge116(Button b){int m=metalIndex115(b.getText().toString().trim());android.graphics.drawable.Drawable d=m>=0?badge77(m):icon84(false);d.setBounds(0,0,dp(25),dp(25));b.setCompoundDrawables(d,null,null,null);b.setCompoundDrawablePadding(dp(9));}
 void calendar116(EditText field,java.time.LocalDate initial){
 final java.time.LocalDate today=java.time.LocalDate.now();final java.time.LocalDate[] selected={initial.isAfter(today)?today:initial};final java.time.YearMonth[] month={java.time.YearMonth.from(selected[0])};
 android.app.Dialog dialog=new android.app.Dialog(this);LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(14),dp(12),dp(14),dp(12));panel.setBackground(frame84(0xFF141518,0xFF65543A,20));dialog.setContentView(panel);
 TextView title=label33(panel,"",20,0xFFE8D6B5);LinearLayout nav=new LinearLayout(this);nav.setGravity(android.view.Gravity.CENTER_VERTICAL);panel.addView(nav);Button prev=new Button(this),next=new Button(this);prev.setText("‹");next.setText("›");TextView caption=new TextView(this);caption.setGravity(android.view.Gravity.CENTER);caption.setTextColor(0xFFE8D6B5);caption.setTextSize(15);nav.addView(prev,new LinearLayout.LayoutParams(dp(42),dp(40)));nav.addView(caption,new LinearLayout.LayoutParams(0,dp(40),1));nav.addView(next,new LinearLayout.LayoutParams(dp(42),dp(40)));LinearLayout days=new LinearLayout(this);days.setOrientation(LinearLayout.VERTICAL);panel.addView(days);
 Runnable render=()->{title.setText(selected[0].format(java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy",java.util.Locale.getDefault())));caption.setText(month[0].format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy",java.util.Locale.getDefault())));days.removeAllViews();LinearLayout weekdays=new LinearLayout(this);days.addView(weekdays);for(String w:tr36("L,Ma,Mi,J,V,S,D","M,Tu,W,Th,F,Sa,Su").split(",")){TextView h=new TextView(this);h.setText(w);h.setTextColor(0xFFAAAAAA);h.setGravity(android.view.Gravity.CENTER);weekdays.addView(h,new LinearLayout.LayoutParams(0,dp(26),1));}int offset=month[0].atDay(1).getDayOfWeek().getValue()-1;for(int row=0;row<6;row++){LinearLayout line=new LinearLayout(this);days.addView(line);for(int col=0;col<7;col++){int n=row*7+col-offset+1;TextView day=new TextView(this);day.setGravity(android.view.Gravity.CENTER);line.addView(day,new LinearLayout.LayoutParams(0,dp(38),1));if(n<1||n>month[0].lengthOfMonth())continue;java.time.LocalDate value=month[0].atDay(n);day.setText(String.format(java.util.Locale.getDefault(),"%d",n));boolean active=value.equals(selected[0]);day.setTextColor(active?0xFF17130C:value.isAfter(today)?0xFF555555:0xFFE8D6B5);if(active)day.setBackground(frame84(0xFFC6A575,0xFFC6A575,18));if(!value.isAfter(today))day.setOnClickListener(v->{selected[0]=value;dialog.dismiss();field.setText(value.toString());});}}next.setEnabled(month[0].isBefore(java.time.YearMonth.from(today)));};
 prev.setOnClickListener(v->{month[0]=month[0].minusMonths(1);render.run();});next.setOnClickListener(v->{month[0]=month[0].plusMonths(1);render.run();});caption.setOnClickListener(v->{android.widget.NumberPicker year=new android.widget.NumberPicker(this);year.setMinValue(1900);year.setMaxValue(today.getYear());year.setValue(month[0].getYear());new AlertDialog.Builder(this).setTitle(tr36("An","Year")).setView(year).setPositiveButton("OK",(d,w)->{month[0]=java.time.YearMonth.of(year.getValue(),month[0].getMonthValue());render.run();}).setNegativeButton(tr36("Anulează","Cancel"),null).show();});button33(panel,tr36("Anulează","Cancel"),()->dialog.dismiss());render.run();secure119(dialog);dialog.show();if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setLayout(Math.min(dp(340),(int)(getResources().getDisplayMetrics().widthPixels*.92)),-2);}
 }

 void portfolio117(LinearLayout root){
 for(int i=0;i<root.getChildCount();i++){android.view.View v=root.getChildAt(i);if(v instanceof LinearLayout)portfolioCard117((LinearLayout)v);else if(v instanceof TextView&&!(v instanceof Button)){TextView label=(TextView)v;if(label.getText().toString().equals(tr36("Portofoliul meu","My portfolio"))){label.setGravity(android.view.Gravity.CENTER);label.setTextColor(0xFFE8D6B5);label.setTextSize(19);label.setCompoundDrawables(null,icon84(false),null,null);}}}
 }
 void portfolioCard117(LinearLayout card){
 if(card.getOrientation()!=LinearLayout.VERTICAL||adaptive1126()||"portfolio-detail-header-1118".equals(card.getTag())||"portfolio-summary-1116".equals(card.getTag())||(card.getTag() instanceof String&&((String)card.getTag()).startsWith("portfolio-holding-1118:")))return;
 java.util.ArrayList<TextView> metrics=new java.util.ArrayList<>();Button edit=null,delete=null;
 for(int i=0;i<card.getChildCount();i++){android.view.View child=card.getChildAt(i);if(child instanceof Button){Button b=(Button)child;String n=b.getText().toString().toLowerCase(java.util.Locale.ROOT);if(n.contains("editeaz")||n.contains("edit"))edit=b;if(n.contains("șterge")||n.contains("delete"))delete=b;int metal=metalIndex115(n.replace("▲","").replace("▼","").replace("▴","").replace("▾","").trim());if(metal>=0){android.graphics.drawable.Drawable d=badge77(metal);d.setBounds(0,0,dp(28),dp(28));b.setCompoundDrawables(d,null,null,null);b.setCompoundDrawablePadding(dp(8));b.setText(n.replace("▲","").replace("▼","").replace("▴","").replace("▾","").trim());b.setText(metalName54(metal));b.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);b.setBackgroundColor(android.graphics.Color.TRANSPARENT);android.graphics.drawable.Drawable arrow=chevron118(n.contains("▲")||n.contains("▴"));b.setCompoundDrawables(d,null,arrow,null);b.setPadding(dp(5),0,dp(5),0);}b.setMinimumHeight(dp(48));b.setMinHeight(dp(48));}
 else if(child instanceof TextView){TextView v=(TextView)child;String n=v.getText().toString();v.setPadding(dp(5),dp(4),dp(5),dp(4));if(n.startsWith(tr36("Achiziție:","Purchase:"))||n.startsWith(tr36("Prag rentabilitate:","Break-even:"))||n.startsWith(tr36("Valoare:","Value:"))||n.startsWith(tr36("Profit / pierdere:","Profit / loss:"))||n.startsWith(tr36("Capital investit:","Invested capital:")))metrics.add(v);if(n.startsWith(tr36("Profit / pierdere:","Profit / loss:")))v.setTextColor(n.contains("-")||n.contains("−")?0xFFE56B75:0xFF66C99A);if(n.equals(tr36("Valoare totală actuală","Current total value")))v.setGravity(android.view.Gravity.CENTER);}
 }
 if(metrics.size()>=2){int at=card.indexOfChild(metrics.get(0));for(TextView v:metrics)card.removeView(v);for(int i=0;i<metrics.size();i+=2){LinearLayout row=new LinearLayout(this);card.addView(row,at++,new LinearLayout.LayoutParams(-1,-2));for(int j=i;j<Math.min(i+2,metrics.size());j++){TextView v=metrics.get(j);v.setTextSize(14);String raw=v.getText().toString();int colon=raw.indexOf(':');if(colon>=0){android.text.SpannableString value=new android.text.SpannableString(raw.substring(0,colon)+"\n"+raw.substring(colon+1).trim());value.setSpan(new android.text.style.RelativeSizeSpan(.78f),0,colon,0);value.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),colon+1,value.length(),0);v.setText(value);}v.setPadding(dp(9),dp(9),dp(9),dp(9));v.setBackground(frame84(0xFF191919,0xFF39332A,10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(2),dp(3),dp(2),dp(3));row.addView(v,lp);}}}
 if(edit!=null&&delete!=null){int at=Math.min(card.indexOfChild(edit),card.indexOfChild(delete));card.removeView(edit);card.removeView(delete);LinearLayout row=new LinearLayout(this);card.addView(row,at,new LinearLayout.LayoutParams(-1,-2));for(Button b:new Button[]{edit,delete}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(b,lp);}delete.setTextColor(0xFFD97979);}
 }

 android.graphics.drawable.Drawable chevron118(final boolean up){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();float x=b.exactCenterX(),y=b.exactCenterY();p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(0xFF24211B);c.drawCircle(x,y,b.width()/2f,p);p.setColor(0xFFD8BD86);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);float k=dp(5);c.drawLine(x-k,y+(up?k/2:-k/2),x,y+(up?-k/2:k/2),p);c.drawLine(x,y+(up?-k/2:k/2),x+k,y+(up?k/2:-k/2),p);}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(30),dp(30));return d;}

    final java.util.concurrent.ExecutorService worker119=java.util.concurrent.Executors.newFixedThreadPool(3);
    final java.util.concurrent.ConcurrentHashMap<String,JSONObject> purchaseFx119=new java.util.concurrent.ConcurrentHashMap<>();
    final android.view.View[] header1115=new android.view.View[4]; final android.view.View[] chartViews119=new android.view.View[4]; final TextView[] quoteStatus119=new TextView[4]; TextView stateStatus119,timeStatus119;
    void updateStatus119(){if(stateStatus119==null)return;int n=0;for(String code:codes)if(QuoteEngine.positive(QuoteEngine.price(prefs,code,currency,true)))n++;stateStatus119.setText(getString(R.string.fresh_count,n));stateStatus119.setTextColor(n==4?0xFF46E58D:0xFFE8D6B5);timeStatus119.setText(busy?tr36("Actualizare…","Refreshing…"):"");stateStatus119.setContentDescription(stateStatus119.getText()+" · "+notice);}
    String attachmentHolding119="";
    static final java.util.concurrent.ExecutorService FILE_WORKER1114=java.util.concurrent.Executors.newSingleThreadExecutor();
    void fileToast1114(String ro,String en){runOnUiThread(()->Toast.makeText(getApplicationContext(),tr36(ro,en),Toast.LENGTH_LONG).show());}
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("alertTarget1127",alertTarget1127);out.putString("attachment1114",attachmentHolding119);out.putInt("year1114",year45);out.putInt("tab1114",initializedTab1114());out.putInt("holdingPage1114",holdingPage1111);out.putInt("salesPage1114",salesPage1111);out.putInt("alertPage1114",alertPage1114);out.putInt("historyRange1117",historyRange1117);out.putInt("selectedMetal1117",selectedMetal1117);out.putInt("expandedMetal1119",expandedMetal1119);out.putInt("purityPage1119",purityPage1119);out.putInt("portfolioPanel1118",portfolioPanel1118);out.putInt("portfolioFilterMetal1122",portfolioFilterMetal1122);out.putString("portfolioSearch1122",portfolioSearch1122);out.putInt("portfolioOverviewScroll1118",portfolioOverviewScroll1118);out.putInt("portfolioDetailScroll1118",portfolioPanel1118!=0&&renderedPortfolioPanel1118==portfolioPanel1118?portfolioScroll1118():portfolioDetailScroll1118);}
    int initializedTab1114(){return nav33==null?restoreTab1114:tab33;}

    void cleanup119(){
        SharedPreferences.Editor edit=prefs.edit();for(String k:prefs.getAll().keySet())if(k.startsWith("diamond59:")||k.startsWith("gemMarket")||k.equals("nvKey")||k.equals("nvModel73")||k.startsWith("or64")||k.startsWith("gemini65")||k.equals("calc62:gems"))edit.remove(k);edit.apply();
        try{java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(ks.containsAlias("metal-nv70"))ks.deleteEntry("metal-nv70");}catch(Exception e){android.util.Log.w("MetalPrices","Legacy key cleanup",e);}
    }
    void secure119(android.app.Dialog d){if(prefs!=null&&(prefs.getBoolean("privacy38",false)||prefs.getBoolean("lock40",false))&&d.getWindow()!=null)d.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);}
    @Override protected void onDestroy(){closePortfolioTool1125();portfolioToolWorker1125.shutdownNow();if(Build.VERSION.SDK_INT>=33&&portfolioBack1118!=null){PortfolioBackApi1118.unregister(this,portfolioBack1118);portfolioBack1118=null;}handler.removeCallbacksAndMessages(null);midnight113.removeCallbacksAndMessages(null);worker119.shutdownNow();portfolioWorker1112.shutdownNow();super.onDestroy();}
    void feedback1130(boolean ok){
        if(prefs.getBoolean("haptic1126",true)&&Build.VERSION.SDK_INT>=30)getWindow().getDecorView().performHapticFeedback(ok?android.view.HapticFeedbackConstants.CONFIRM:android.view.HapticFeedbackConstants.REJECT);
    }
    void commit1113(LedgerActions.Change change,Runnable success,Runnable failure){
        LedgerActions.WRITES.execute(()->{try{change.run();runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()){feedback1130(true);success.run();}});}
            catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()){feedback1130(false);failure.run();}});}});
    }
    void delete119(String name,String id,int tab){guard1130(()->deleteApproved1130(name,id,tab));}
    void deleteApproved1130(String name,String id,int tab){new ThemedBuilder(this).setTitle(tr36("Ștergi această poziție?","Delete this item?")).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Șterge","Delete"),(d,w)->{Ledger ledger=Ledger.get(this);commit1113(()->LedgerActions.delete(ledger,name,id),()->show33(tab),()->toast45(tr36("Ștergere eșuată","Delete failed")));}).show();}
    void toggleAlert119(String id,boolean enabled){Ledger ledger=Ledger.get(this);commit1113(()->LedgerActions.toggle(ledger,id,enabled),()->{if(enabled)checkAlerts33();},()->{toast45(tr36("Salvare eșuată","Save failed"));show33(2);});}
    void password119(boolean restoring){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"metal-prices-backup.json");startActivityForResult(i,362);}
    static char[] passwordChars1114(EditText field){char[] pw=new char[field.length()];field.getText().getChars(0,pw.length,pw,0);field.setText("");return pw;}
    void securePassword1114(AlertDialog d){if(d.getWindow()!=null)d.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);}
    void confirmBackup1114(android.net.Uri uri){EditText field=new EditText(this);field.setInputType(129);field.setSaveEnabled(false);field.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);field.setHint(tr36("Parolă backup","Backup password"));LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);label33(panel,tr36("Alege o parolă pentru a proteja datele financiare.","Choose a password to protect your financial data."),14,Color.WHITE);panel.addView(field);Button plaintext=button33(panel,tr36("Backup necriptat…","Unencrypted backup…"),()->{});AlertDialog dialog=new ThemedBuilder(this).setTitle(tr36("Criptează și salvează","Encrypt and save")).setView(panel).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Salvează criptat","Save encrypted"),null).show();plaintext.setOnClickListener(v->{field.setText("");dialog.dismiss();new ThemedBuilder(this).setTitle(tr36("Confirmă backupul necriptat","Confirm unencrypted backup")).setMessage(tr36("Datele financiare și documentele vor putea fi citite de oricine are fișierul.","Financial data and documents will be readable by anyone with the file.")).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Salvează fără criptare","Save unencrypted"),(dd,ww)->writeBackup119(uri,new char[0],true)).show();});securePassword1114(dialog);dialog.getButton(-1).setOnClickListener(v->{if(field.length()==0){field.setError(tr36("Introdu parola","Enter password"));return;}char[] pw=passwordChars1114(field);dialog.dismiss();writeBackup119(uri,pw,false);});}
    void writeBackup119(android.net.Uri uri,char[] pw,boolean plaintextConfirmed){FILE_WORKER1114.execute(()->{try{BackupCodec.requireConsent(pw,plaintextConfirmed);PortableBackup.writeVerified(getApplicationContext(),uri,PortableBackup.create(getApplicationContext(),prefs),pw);Backup1128.verified(prefs);fileToast1114("Backup salvat și verificat","Backup saved and verified");}catch(Exception e){fileToast1114("Backup JSON neverificat; păstrează copia anterioară. Pentru documente mari folosește backupul extins.","JSON backup not verified; keep the previous copy. For large documents use extended backup.");}finally{java.util.Arrays.fill(pw,'\0');}});}
    void pickExtendedBackup1122(){guard1130(this::pickExtendedBackup1122Approved);}
 void pickExtendedBackup1122Approved(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/octet-stream");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"metal-prices-extended.mpbackup");startActivityForResult(i,364);}
    EditText backupPasswordField1122(){EditText field=new EditText(this);field.setInputType(129);field.setSaveEnabled(false);field.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);field.setHint(tr36("Parolă backup","Backup password"));return field;}
    void confirmExtendedBackup1122(android.net.Uri uri){
        EditText field=backupPasswordField1122();LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);label33(panel,tr36("Format criptat extins: maximum 256 MiB în documente (24 MiB/document). Păstrează parola; versiunile vechi folosesc backupul JSON.","Extended encrypted format: up to 256 MiB of documents (24 MiB each). Keep the password; older versions use JSON backup."),14,Color.WHITE);panel.addView(field);
        AlertDialog d=new ThemedBuilder(this).setTitle(tr36("Backup extins criptat","Extended encrypted backup")).setView(panel).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(tr36("Salvează","Save"),null).show();securePassword1114(d);
        d.getButton(-1).setOnClickListener(v->{if(field.length()==0){field.setError(tr36("Introdu parola","Enter password"));return;}char[] pw=passwordChars1114(field);d.dismiss();
            FILE_WORKER1114.execute(()->{try{ExtendedBackup1122.write(getApplicationContext(),prefs,uri,pw);Backup1128.verified(prefs);fileToast1114("Backup extins salvat și verificat","Extended backup saved and verified");}catch(Exception e){fileToast1114("Backup extins eșuat; păstrează copia anterioară","Extended backup failed; keep the previous copy");}finally{java.util.Arrays.fill(pw,'\0');}});
        });
    }
    void promptExtendedRestore1122(android.net.Uri uri){
        if(isDestroyed()||isFinishing())return;EditText field=backupPasswordField1122();
        AlertDialog d=new ThemedBuilder(this).setTitle(tr36("Parolă backup extins","Extended backup password")).setView(field).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton("OK",null).show();securePassword1114(d);
        d.getButton(-1).setOnClickListener(v->{if(field.length()==0){field.setError(tr36("Introdu parola","Enter password"));return;}char[] pw=passwordChars1114(field);d.dismiss();
            FILE_WORKER1114.execute(()->{try{ExtendedBackup1122.Preview preview=ExtendedBackup1122.preview(getApplicationContext(),uri,pw);String diff=diff1129(preview.root);runOnUiThread(()->{
                if(isDestroyed()||isFinishing()){java.util.Arrays.fill(pw,'\0');return;}
                java.util.concurrent.atomic.AtomicBoolean accepted=new java.util.concurrent.atomic.AtomicBoolean();
                String message=diff+tr36("Achiziții: ","Holdings: ")+preview.root.optJSONArray("hold33").length()+"\n"+tr36("Vânzări: ","Sales: ")+preview.root.optJSONArray("sales38").length()+"\n"+tr36("Documente: ","Documents: ")+preview.docs.length()+"\n"+tr36("Evenimente offline: ","Offline events: ")+(preview.root.has(Ledger.EVENTS1123)?preview.root.optJSONArray(Ledger.EVENTS1123).length():0)+"\n"+tr36("Toate documentele sunt autentificate înainte de înlocuirea datelor.","Every document is authenticated before replacing local data.");
                int[] mask={7};AlertDialog confirm=new ThemedBuilder(this).setTitle(tr36("Înlocuiești datele locale?","Replace local data?")).setView(scroll37(select1130(message,preview.root,mask))).setNegativeButton(tr36("Anulează","Cancel"),null)
                  .setPositiveButton(tr36("Restaurează","Restore"),(dd,w)->{accepted.set(true);FILE_WORKER1114.execute(()->{try{ExtendedBackup1122.restore(getApplicationContext(),prefs,uri,pw,preview.fingerprint,mask[0]);prefs.edit().putLong("restore1129",QuoteEngine.now()).apply();fileToast1114("Restaurare realizată","Restore complete");runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())recreate();});}catch(Exception e){fileToast1114("Restaurare eșuată; verifică fișierul","Restore failed; check file");}finally{java.util.Arrays.fill(pw,'\0');}});}).show();
                confirm.setOnDismissListener(dd->{if(!accepted.get())java.util.Arrays.fill(pw,'\0');});
            });}catch(Exception e){java.util.Arrays.fill(pw,'\0');fileToast1114("Parolă sau backup invalid","Incorrect password or backup");}});
        });
    }
    interface RestoreInput1115 {JSONObject read(char[] password)throws Exception;}
    void restoreBackup119(android.net.Uri uri){FILE_WORKER1114.execute(()->{try{
        if(ExtendedBackup1122.matches(getContentResolver().openInputStream(uri))){runOnUiThread(()->promptExtendedRestore1122(uri));return;}
        if(StreamingEnvelope.canonical(getContentResolver().openInputStream(uri))){
            runOnUiThread(()->promptRestore1115(pw->StreamingEnvelope.read(getContentResolver().openInputStream(uri),PortableBackup.MAX_ARCHIVE_BYTES,pw,plain->ArchiveReader.read(new java.io.ByteArrayInputStream(plain),PortableBackup.MAX_ARCHIVE_BYTES))));return;
        }
        JSONObject input=ArchiveReader.read(getContentResolver().openInputStream(uri),PortableBackup.MAX_ARCHIVE_BYTES);
        if(BackupCodec.MAGIC.equals(input.optString("format")))runOnUiThread(()->promptRestore1115(pw->BackupCodec.decode(input,pw,plain->ArchiveReader.read(new java.io.ByteArrayInputStream(plain),PortableBackup.MAX_ARCHIVE_BYTES))));
        else previewRestore1115(input);
    }catch(Exception e){fileToast1114("Backup invalid","Invalid backup");}});}
    void promptRestore1115(RestoreInput1115 source){if(isDestroyed()||isFinishing())return;EditText field=new EditText(this);field.setInputType(129);field.setSaveEnabled(false);field.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);AlertDialog dialog=new ThemedBuilder(this).setTitle(tr36("Parolă backup","Backup password")).setView(field).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton("OK",null).show();securePassword1114(dialog);dialog.getButton(-1).setOnClickListener(v->{if(field.length()==0){field.setError(tr36("Introdu parola","Enter password"));return;}char[] pw=passwordChars1114(field);dialog.dismiss();FILE_WORKER1114.execute(()->{try{previewRestore1115(source.read(pw));}catch(Exception e){fileToast1114("Parolă sau backup invalid","Incorrect password or backup");}finally{java.util.Arrays.fill(pw,'\0');}});});}
    void previewRestore1115(JSONObject root)throws Exception{PortableBackup.validate(root);java.util.List<String> missing=PortableBackup.missingCollections(root);String[] names={tr36("Portofoliu","Holdings"),tr36("Alerte","Alerts"),tr36("Vânzări","Sales"),tr36("Istoric portofoliu","Portfolio history"),tr36("Alerte vechi","Legacy alerts")};StringBuilder summary=new StringBuilder(diff1129(root));for(int i=0;i<Ledger.COLLECTIONS.length;i++){JSONArray records=root.optJSONArray(Ledger.COLLECTIONS[i]);summary.append(names[i]).append(": ").append(records==null?tr36("absent — se păstrează local","absent — local data retained"):String.valueOf(records.length())).append('\n');}if(root.has(Ledger.EVENTS1123))summary.append(tr36("Evenimente offline: ","Offline events: ")).append(root.optJSONArray(Ledger.EVENTS1123).length()).append('\n');if(!root.has("settings"))summary.append(tr36("Setările locale se păstrează.","Local settings retained."));runOnUiThread(()->{if(isDestroyed()||isFinishing())return;int[] mask={7};new ThemedBuilder(this).setTitle(missing.isEmpty()?tr36("Înlocuiești datele locale?","Replace local data?"):tr36("Backup parțial","Partial backup")).setView(scroll37(select1130(summary.toString(),root,mask))).setNegativeButton(tr36("Anulează","Cancel"),null).setPositiveButton(missing.isEmpty()?tr36("Restaurează","Restore"):tr36("Înlocuiește doar categoriile disponibile","Replace available categories only"),(d,w)->FILE_WORKER1114.execute(()->{try{PortableBackup.restore(getApplicationContext(),prefs,Archive1130.select(root,mask[0]),mask[0]!=7||!missing.isEmpty());prefs.edit().putLong("restore1129",QuoteEngine.now()).apply();fileToast1114("Restaurare realizată","Restore complete");runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())recreate();});}catch(Exception e){fileToast1114("Restaurare eșuată","Restore failed");}})).show();}); }
}
