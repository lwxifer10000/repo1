package ro.spotpatru;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Switch;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import static org.junit.Assert.*;

/** UI regression and action audit of 11.25; destructive only in .validation. */
@RunWith(AndroidJUnit4.class)
public class FunctionalAudit1125Test {
    private Instrumentation inst;
    private Context context;
    private SharedPreferences prefs, language;
    private Ledger ledger;
    private Spot screen;
    private String previousLanguage;
    private JobScheduler scheduler;
    @Before public void setup() throws Exception {
        inst=InstrumentationRegistry.getInstrumentation();
        context=inst.getTargetContext();
        assertTrue("Validation package only",context.getPackageName().endsWith(".validation"));
        language=context.getSharedPreferences("language39",0);
        previousLanguage=language.getString("lang","ro");
        assertTrue(language.edit().putString("lang","en").commit());
        if(Ledger.instance!=null){Ledger.instance.close();Ledger.instance=null;}
        context.deleteDatabase("metal-ledger.db");
        prefs=context.getSharedPreferences("quotes",0);
        assertTrue(prefs.edit().clear().putInt("provider",1).putBoolean("auto44",false)
                .putBoolean("bg47",false).putString("currency","RON").putString("portfolio42","RON").commit());
        scheduler=context.getSystemService(JobScheduler.class);
        scheduler.cancelAll();
        ledger=Ledger.get(context);
        long now=QuoteEngine.now();
        JSONObject metals=new JSONObject();
        for(String code:QuoteEngine.METALS)metals.put(code,new JSONObject().put("source",1).put("usd",31.1034768).put("market",now).put("fetched",now));
        QuoteEngine.merge(prefs,new JSONObject().put("metals",metals).put("fx",new JSONObject().put("RON",4.5).put("EUR",.9).put("market",now).put("fetched",now)));
        ledger.restore(new JSONObject().put("hold33",new JSONArray().put(new JSONObject().put("m",0).put("g",10).put("p",900).put("cost",30).put("name","AUDIT synthetic holding").put("date","2026-12-01"))));
    }
    @After public void cleanup(){
        if(inst!=null) {
            inst.runOnMainSync(()->{
                for(Activity a:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED))
                    if(a instanceof Spot)a.finish();
            });
            inst.waitForIdleSync();
        }
        if(scheduler!=null)scheduler.cancelAll();
        if(prefs!=null)prefs.edit().remove("lock40").remove("privacy38").putBoolean("bg47",false).apply();
        if(language!=null)language.edit().putString("lang",previousLanguage).commit();
        if(ledger!=null){ledger.close();Ledger.instance=null;}
    }
    private void waitFor(String description,BooleanSupplier condition) {
        long end=SystemClock.elapsedRealtime()+(description.startsWith("diagnostic")?70000:20000);
        while(SystemClock.elapsedRealtime()<end){if(condition.getAsBoolean())return;SystemClock.sleep(100);}
        fail("Timeout: "+description);
    }
    private boolean ui(BooleanSupplier condition){
        AtomicBoolean result=new AtomicBoolean();
        inst.runOnMainSync(()->result.set(condition.getAsBoolean()));return result.get();
    }
    private void main(Runnable action){inst.runOnMainSync(action);inst.waitForIdleSync();}
    private void launch(){
        screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        waitFor("screen ready",()->ui(()->screen.nav33!=null&&screen.visible));
    }
    private void reopen(){
        main(screen::finish);
        waitFor("old activity destroyed",()->ui(()->screen.isDestroyed()));
        launch();
    }
    private void awaitActivityFocus(){waitFor("activity window focus",()->ui(()->screen.hasWindowFocus()));}
    private void nav(int tab){
        awaitActivityFocus();
        main(()->assertTrue(screen.nav33.getChildAt(tab).performClick()));
        waitFor("tab "+tab,()->ui(()->screen.tab33==tab&&screen.nav33.getChildAt(tab).isSelected()));
    }
    private static View find(View view,String label,boolean action){
        if(view instanceof TextView && view.isShown()){
            String t=normalize(((TextView)view).getText()).replaceFirst("\\s*›$","").trim();
            if((t.equalsIgnoreCase(label)||t.endsWith(" "+label)||(action&&label.equalsIgnoreCase(String.valueOf(view.getContentDescription()))))&&(!action||view.isClickable()))return view;
        }
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int n=0;n<group.getChildCount();n++){View match=find(group.getChildAt(n),label,action);if(match!=null)return match;}}
        return null;
    }
    private View root(){return screen.findViewById(android.R.id.content);}
    private void openSection(String key){
        waitFor("section "+key,()->ui(()->screen.extra33!=null&&screen.extra33.findViewWithTag("section-toggle-1126:"+key)!=null));
        main(()->{View toggle=screen.extra33.findViewWithTag("section-toggle-1126:"+key);View body=screen.extra33.findViewWithTag("section-body-1126:"+key);if(body.getVisibility()!=View.VISIBLE)assertTrue(toggle.performClick());assertEquals(View.VISIBLE,body.getVisibility());});
    }
    private void button(String text){
        if(java.util.Arrays.asList("Inventory","Calendar","Statistics","Sale","Price scenarios","Inventar","Statistici","Vânzare","Scenarii de preț").contains(text))openSection("tools");
        if(text.equals("Română")||text.equals("English"))openSection("settings-language");
        if(java.util.Arrays.asList("Local backup","Extended encrypted backup","Restore data","Import CSV","Export CSV","Full CSV export","Export PDF","Annual PDF report").contains(text))openSection("settings-data");
        waitFor("button "+text,()->ui(()->screen.hasWindowFocus()&&find(root(),text,true)!=null));
        main(()->{View v=find(root(),text,true);assertNotNull(text,v);assertTrue(text,v.isEnabled());assertTrue(text,v.performClick());});
    }
    private void switchTo(String text,boolean state){
        if(text.equals("Block screenshots")||text.equals("Biometric or PIN authentication"))openSection("settings-security");
        awaitActivityFocus();
        main(()->{View v=find(root(),text,true);assertTrue(text,v instanceof Switch);Switch s=(Switch)v;if(s.isChecked()!=state)s.performClick();assertEquals(text,state,s.isChecked());});
    }
    private static String normalize(CharSequence text){
        return text==null?"":text.toString().trim().replaceFirst("^[✓✔☑]\\s*","").replaceFirst("\\s*[✓✔☑]$","").trim();
    }
    private boolean accessible(String text,boolean click,boolean partial){
        AccessibilityNodeInfo root=inst.getUiAutomation().getRootInActiveWindow();if(root==null)return false;
        for(AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText(text)){
            String t=normalize(node.getText());
            if(!(partial?t.contains(text):t.equalsIgnoreCase(text)))continue;
            if(!click)return true;
            for(AccessibilityNodeInfo v=node;v!=null;v=v.getParent())
                if(v.isEnabled()&&v.isClickable()&&v.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;
        }
        return false;
    }
    private void dialog(String text){waitFor("dialog action "+text,()->accessible(text,true,false));inst.waitForIdleSync();}
    private void expectDialog(String text){waitFor("dialog text "+text,()->accessible(text,false,true));}
    private boolean editFirst(AccessibilityNodeInfo n,String value){
        if(n==null)return false;
        if(n.isEditable()){
            Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);
            if(n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args))return true;
        }
        for(int i=0;i<n.getChildCount();i++)if(editFirst(n.getChild(i),value))return true;
        return false;
    }
    private void enter(String text){waitFor("editable dialog field",()->editFirst(inst.getUiAutomation().getRootInActiveWindow(),text));inst.waitForIdleSync();}
    private void back(){
        waitFor("dialog window focus",()->ui(()->!screen.hasWindowFocus()));
        inst.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);inst.waitForIdleSync();
        awaitActivityFocus();
    }
    private void interval(int minutes){
        awaitActivityFocus();
        main(()->{int old=prefs.getInt("interval47",60);View v=find(root(),old+" min ▾",true);if(v==null)v=find(root(),old+" min",true);assertNotNull("Interval selector",v);assertTrue(v.performClick());});
        dialog(minutes+" min");
        assertEquals(minutes,prefs.getInt("interval47",-1));
    }
    private void verifyJob(boolean enabled,int minutes){
        JobInfo job=scheduler.getPendingJob(4701);
        if(!enabled)assertNull("Job must be cancelled",job);
        else{assertNotNull("Job must exist",job);assertEquals(minutes*60000L,job.getIntervalMillis());assertTrue(job.isPersisted());assertEquals(1,scheduler.getAllPendingJobs().stream().filter(j->j.getId()==4701).count());}
    }
    @Test public void allTwelveRefreshSettingsCombinationsAndReopen(){
        launch();nav(3);
        for(int minutes:new int[]{15,30,60}){
            interval(minutes);
            for(boolean fallback:new boolean[]{false,true}){
                switchTo("Automatic source fallback",fallback);
                for(boolean bg:new boolean[]{false,true}){
                    switchTo("Background refresh and alerts",bg);
                    assertEquals(fallback,prefs.getBoolean("auto44",!fallback));
                    assertEquals(bg,prefs.getBoolean("bg47",!bg));
                    verifyJob(bg,minutes);
                }
            }
        }
        switchTo("Block screenshots",true);
        assertTrue(ui(()->(screen.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0));
        reopen();nav(3);
        verifyJob(true,60);
        assertTrue(ui(()->((Switch)find(root(),"Automatic source fallback",true)).isChecked()&&((Switch)find(root(),"Background refresh and alerts",true)).isChecked()&&((Switch)find(root(),"Block screenshots",true)).isChecked()));
        switchTo("Block screenshots",false);
        assertFalse(ui(()->(screen.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0));
        switchTo("Background refresh and alerts",false);verifyJob(false,60);
        switchTo("Automatic source fallback",false);
        reopen();nav(3);verifyJob(false,60);
        assertFalse(ui(()->((Switch)find(root(),"Automatic source fallback",true)).isChecked()||((Switch)find(root(),"Block screenshots",true)).isChecked()));
    }
    private Spot resumedSpot(){
        AtomicReference<Spot> current=new AtomicReference<>();
        inst.runOnMainSync(()->{for(Activity a:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED))if(a instanceof Spot)current.set((Spot)a);});
        return current.get();
    }
    private void language(String label,String code,String title){
        Spot previous=screen;button(label);
        waitFor("recreated activity in "+code,()->{
            Spot current=resumedSpot();if(current==null||current==previous)return false;
            if(!ui(()->current.nav33!=null))return false;
            screen=current;return true;
        });
        nav(3);
        assertEquals(code,language.getString("lang",""));
        assertTrue(ui(()->find(root(),title,false)!=null));
        assertEquals(code,screen.getResources().getConfiguration().getLocales().get(0).getLanguage());
    }
    @Test public void languageRoundTripAndSecuritySwitchWithoutPin(){
        launch();nav(3);language("Română","ro","Setări");language("English","en","Settings");
        android.app.KeyguardManager km=context.getSystemService(android.app.KeyguardManager.class);
        assertFalse("Expected unconfigured CI emulator",km.isDeviceSecure());
        openSection("settings-security");main(()->{Switch lock=(Switch)find(root(),"Biometric or PIN authentication",true);assertNotNull(lock);assertFalse(lock.isChecked());lock.performClick();assertFalse("Refuse app lock without a device credential",lock.isChecked());});
        assertFalse(prefs.getBoolean("lock40",false));
        reopen();nav(3);assertTrue(ui(()->find(root(),"Settings",false)!=null));
    }
    @Test public void sevenSourceChoicesThreeQuoteCurrenciesAndApiButtons(){
        launch();nav(0);
        for(String currency:new String[]{"EUR","USD","RON"}){
            String old=prefs.getString("currency","RON");button(old);dialog(currency);
            assertEquals(currency,prefs.getString("currency",""));
            assertEquals(currency,screen.currency);
        }
        // Every source selector is exercised. No real API credentials are used.
        for(int source=0;source<Spot.providers.length;source++){
            final int selected=source;
            awaitActivityFocus();main(()->assertTrue(screen.source44.performClick()));
            dialog(Spot.providers[source]);
            if(source==0||source==2||source==3)dialog("Use existing key");
            assertEquals(source,prefs.getInt("provider",-1));
            assertTrue(ui(()->screen.provider==selected&&screen.source44.getText().toString().equals(Spot.providers[selected])));
        }
        // Choose source requiring an absent key to exercise probe without consuming a private quota.
        awaitActivityFocus();main(()->assertTrue(screen.source44.performClick()));dialog(Spot.providers[0]);dialog("Configure API key");
        expectDialog("API key (secure storage)");dialog("Apply");
        assertEquals("",KeyVault.read(prefs,0));
        nav(3);
        main(()->assertTrue(screen.extra33.findViewWithTag("api-test-1124").performClick()));
        waitFor("diagnostic missing-key result",()->ui(()->!screen.apiBusy1124));
        assertTrue(ui(()->find(screen.extra33,"Missing",false)!=null));
        for(String metal:new String[]{"Gold","Silver","Palladium","Platinum"}){
            awaitActivityFocus();main(()->assertTrue(screen.extra33.findViewWithTag("api-compare-1124").performClick()));
            dialog(metal);
            waitFor("comparison modal",()->ui(()->screen.apiComparison1124!=null&&screen.apiComparison1124.isShowing()));
            main(()->screen.apiComparison1124.dismiss());
        }
        reopen();assertEquals(0,screen.provider);assertEquals("RON",screen.currency);
    }
    @Test public void optionalApiKeyRemovalAndSettingsAbout()throws Exception{
        // Synthetic key belongs to a nonselected provider while fallback is disabled; never sent.
        assertTrue(KeyVault.save(prefs,4,"audit-key-not-for-network"));
        launch();nav(3);button("Optional GoldPrice.dev key");expectDialog("GoldPrice.dev");
        dialog("Save");assertEquals("",KeyVault.read(prefs,4));
        button("About");expectDialog("Metal Prices");expectDialog(context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName);dialog("Close");
        reopen();nav(3);assertEquals("",KeyVault.read(prefs,4));
    }
    private void picker(String action,String mime,String label){
        IntentFilter filter=new IntentFilter(action);filter.addCategory(Intent.CATEGORY_OPENABLE);
        try{filter.addDataType(mime);}catch(IntentFilter.MalformedMimeTypeException e){throw new AssertionError(e);}
        Instrumentation.ActivityMonitor monitor=inst.addMonitor(filter,new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null),true);
        try{button(label);if(label.equals("Full CSV export"))dialog("Continue");waitFor("picker "+label,()->monitor.getHits()==1);}finally{inst.removeMonitor(monitor);}
    }
    @Test public void everyDataManagementButtonOpensCorrectPicker(){
        launch();nav(3);
        picker(Intent.ACTION_CREATE_DOCUMENT,"application/json","Local backup");
        picker(Intent.ACTION_CREATE_DOCUMENT,"application/octet-stream","Extended encrypted backup");
        picker(Intent.ACTION_OPEN_DOCUMENT,"*/*","Restore data");
        picker(Intent.ACTION_OPEN_DOCUMENT,"text/*","Import CSV");
        picker(Intent.ACTION_CREATE_DOCUMENT,"text/csv","Export CSV");
        picker(Intent.ACTION_CREATE_DOCUMENT,"text/csv","Full CSV export");
        picker(Intent.ACTION_CREATE_DOCUMENT,"application/pdf","Export PDF");
        IntentFilter filter=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
        filter.addCategory(Intent.CATEGORY_OPENABLE);
        try{filter.addDataType("application/pdf");}catch(Exception e){throw new AssertionError(e);}
        Instrumentation.ActivityMonitor monitor=inst.addMonitor(filter,new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null),true);
        try{button("Annual PDF report");expectDialog("Report year");enter("2026");dialog("PDF");waitFor("annual PDF picker",()->monitor.getHits()==1);}finally{inst.removeMonitor(monitor);}
        assertEquals(1,ledger.visible("hold33").length());
    }
    private void checkPdf(File file)throws Exception{
        waitFor("PDF output "+file.getName(),()->file.isFile()&&file.length()>100);
        for(int n=0;n<50;n++){
            try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer pdf=new PdfRenderer(fd)){
                assertTrue(pdf.getPageCount()>0);return;
            }catch(java.io.IOException|IllegalArgumentException ex){SystemClock.sleep(100);}
        }fail("Unreadable PDF");
    }
    @Test public void realPdfAndAnnualReportFilesAreReadable()throws Exception{
        launch();
        File summary=new File(context.getCacheDir(),"audit-portfolio.pdf"),annual=new File(context.getCacheDir(),"audit-annual.pdf");
        summary.delete();annual.delete();
        try{
            main(()->screen.onActivityResult(381,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(summary))));checkPdf(summary);
            main(()->{screen.year45=2026;screen.onActivityResult(454,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(annual)));});checkPdf(annual);
        }finally{summary.delete();annual.delete();}
    }
    @Test public void actualCsvExportFilesContainFixture()throws Exception{
        launch();
        File legacy=new File(context.getCacheDir(),"audit-portfolio.csv"),full=new File(context.getCacheDir(),"audit-full.csv");
        legacy.delete();full.delete();
        try{
            main(()->screen.onActivityResult(361,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(legacy))));
            main(()->screen.onActivityResult(365,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(full))));
            for(File f:new File[]{legacy,full}){
                waitFor("CSV written "+f.getName(),()->{
                    try{return f.isFile()&&new String(java.nio.file.Files.readAllBytes(f.toPath()),java.nio.charset.StandardCharsets.UTF_8).contains(f.equals(legacy)?"XAU,10.0,900.0,30.0":"AUDIT synthetic holding");}catch(java.io.IOException ex){return false;}
                });
                assertTrue(f.length()>30);
            }
        }finally{legacy.delete();full.delete();}
    }
    @Test public void alertCreateEditToggleDeleteViaUi()throws Exception{
        inst.getUiAutomation().grantRuntimePermission(context.getPackageName(),"android.permission.POST_NOTIFICATIONS");
        launch();nav(2);button("Add alert");expectDialog("New alert");
        waitFor("alert currency selector",()->accessible("lei · RON",true,true));
        waitFor("switch alert currency to EUR",()->accessible("€ · EUR",true,true));
        enter("99999");dialog("Save");
        waitFor("alert inserted",()->ledger.visible("alerts33").length()==1);
        String id=ledger.visible("alerts33").getJSONObject(0).getString("id119");
        assertEquals(99999,ledger.visible("alerts33").getJSONObject(0).getDouble("v"),0);
        assertEquals("EUR",ledger.visible("alerts33").getJSONObject(0).getString("unit47"));
        button("Edit");enter("99998");dialog("Save");
        waitFor("alert edited",()->ledger.visible("alerts33").optJSONObject(0).optDouble("v")==99998);
        assertEquals(id,ledger.visible("alerts33").getJSONObject(0).getString("id119"));
        assertEquals("EUR",ledger.visible("alerts33").getJSONObject(0).getString("unit47"));
        waitFor("alert active switch",()->ui(()->find(root(),"Active",true)!=null));
        switchTo("Active",false);waitFor("alert disabled",()->!ledger.visible("alerts33").optJSONObject(0).optBoolean("on"));
        switchTo("Active",true);waitFor("alert reenabled",()->ledger.visible("alerts33").optJSONObject(0).optBoolean("on"));
        button("Delete");dialog("Cancel");assertEquals(1,ledger.visible("alerts33").length());
        button("Delete");dialog("Delete");waitFor("alert deleted",()->ledger.visible("alerts33").length()==0);
    }
    @Test public void portfolioToolsHideAndRestoreAndQuoteExpansion(){
        launch();nav(0);
        for(int metal=0;metal<4;metal++){
            final int m=metal;boolean before=prefs.getBoolean("open58:"+m,m==0);
            main(()->assertTrue(screen.header1115[m].performClick()));
            assertEquals(!before,prefs.getBoolean("open58:"+m,before));
            assertTrue(ui(()->screen.details81[m].isShown()!=before));
        }
        nav(1);button("Inventory");expectDialog("AUDIT synthetic holding");back();
        button("Calendar");expectDialog("Purchase calendar");expectDialog("2026-12");expectDialog("30.00 RON");dialog("OK");
        button("Statistics");expectDialog("Average cost/g");dialog("OK");
        button("Sale");expectDialog("Sale simulation");enter("5");dialog("Calculate");expectDialog("Estimated result");dialog("OK");
        button("Price scenarios");expectDialog("Scenario");enter("10");dialog("Calculate");expectDialog("Estimated result");dialog("OK");
        button("Hide portfolio");assertTrue(prefs.getBoolean("hide45",false));
        reopen();nav(1);assertTrue(ui(()->find(root(),"Portfolio hidden",false)!=null));
        button("Show portfolio");assertFalse(prefs.getBoolean("hide45",true));
        assertEquals(1,ledger.visible("hold33").length());
    }

    @Test public void calendarRepeatedNavigationCurrenciesAndLanguages()throws Exception{
        JSONArray fixture=ledger.visible("hold33");
        fixture.put(new JSONObject().put("m",1).put("g",1).put("p",999).put("cost",.1).put("date","2026-12-02"));
        fixture.put(new JSONObject().put("m",2).put("g",1).put("p",999).put("cost",.2).put("date","2026-12-03"));
        fixture.put(new JSONObject().put("m",3).put("g",1).put("p",999).put("cost",12).put("date","2025-11-01"));
        fixture.put(new JSONObject().put("m",0).put("g",1).put("p",999).put("cost",4).put("date",""));
        ledger.write("hold33",fixture);
        launch();nav(1);
        for(int i=0;i<6;i++){
            button("Inventory");expectDialog("Inventory");expectDialog("AUDIT synthetic holding");back();
            button("Calendar");expectDialog("Purchase calendar");expectDialog("2026-12 · 30.30 RON");expectDialog("2025-11 · 12.00 RON");
            dialog("OK");awaitActivityFocus();
        }
        // Currency changes are performed through the real portfolio buttons.
        for(String unit:new String[]{"EUR","USD","RON"}){
            waitFor("portfolio currency "+unit,()->ui(()->screen.extra33.findViewWithTag("portfolio-currency-"+unit)!=null&&screen.hasWindowFocus()));
            main(()->assertTrue(screen.extra33.findViewWithTag("portfolio-currency-"+unit).performClick()));
            assertEquals(unit,prefs.getString("portfolio42",""));
            button("Calendar");expectDialog("Purchase calendar");expectDialog("2026-12");
            waitFor("monthly currency "+unit,()->accessible(unit,false,true));dialog("OK");awaitActivityFocus();
        }
        nav(3);language("Română","ro","Setări");nav(1);
        for(int i=0;i<4;i++){
            button("Inventar");expectDialog("AUDIT synthetic holding");back();
            button("Calendar");expectDialog("Calendarul achizițiilor");expectDialog("2026-12 · 30,30 RON");dialog("OK");awaitActivityFocus();
        }
        assertEquals(5,ledger.visible("hold33").length());
    }
    @Test public void pendingToolsCannotReopenAfterDismissOrNavigation()throws Exception{
        launch();nav(1);
        java.util.concurrent.CountDownLatch release=new java.util.concurrent.CountDownLatch(1);
        screen.portfolioToolWorker1125.execute(()->{try{release.await(30,java.util.concurrent.TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
        try{
            button("Inventory");expectDialog("Loading");back();
            button("Calendar");expectDialog("Loading");
            main(()->screen.show33(1)); // ordinary live quote redraw must preserve the open modal.
            assertTrue(ui(()->screen.portfolioToolDialog1125!=null&&screen.portfolioToolDialog1125.isShowing()));
        }finally{release.countDown();}
        expectDialog("2026-12 · 30.00 RON");dialog("OK");awaitActivityFocus();
        java.util.concurrent.CountDownLatch release2=new java.util.concurrent.CountDownLatch(1);
        screen.portfolioToolWorker1125.execute(()->{try{release2.await(30,java.util.concurrent.TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
        try{
            button("Inventory");expectDialog("Loading");main(()->screen.show33(3));
            awaitActivityFocus();
            assertTrue(ui(()->screen.portfolioToolDialog1125==null&&screen.tab33==3));
        }finally{release2.countDown();}
        nav(1);button("Calendar");expectDialog("2026-12");dialog("OK");awaitActivityFocus();
        assertNull(screen.portfolioToolDialog1125);
    }
    @Test public void inventoryScrollableAndAttachmentActionsAndEmptyCalendar()throws Exception{
        JSONArray fixture=new JSONArray();
        for(int i=0;i<75;i++)fixture.put(new JSONObject().put("m",i%4).put("g",1).put("p",999).put("cost",1).put("name","Synthetic item "+i).put("date","2026-12-01"));
        ledger.write("hold33",fixture);
        launch();nav(1);button("Inventory");expectDialog("Synthetic item 0");
        waitFor("virtualized inventory",()->ui(()->{
            android.widget.ListView list=(android.widget.ListView)screen.portfolioToolDialog1125.getWindow().getDecorView().findViewWithTag("portfolio-tool-list-1125");
            return list!=null&&list.getAdapter()!=null&&list.getAdapter().getCount()==75&&list.getChildCount()<75;
        }));
        main(()->((android.widget.ListView)screen.portfolioToolDialog1125.getWindow().getDecorView().findViewWithTag("portfolio-tool-list-1125")).setSelection(74));
        expectDialog("Synthetic item 74");
        waitFor("select final inventory row",()->accessible("Synthetic item 74",true,true));
        expectDialog("Attach photo");expectDialog("Attach invoice");expectDialog("Open photo");expectDialog("Open invoice");
        assertEquals(ledger.visible("hold33").getJSONObject(74).getString("id119"),screen.attachmentHolding119);
        back();
        button("Calendar");expectDialog("2026-12 · 75.00 RON");dialog("OK");awaitActivityFocus();
        ledger.write("hold33",new JSONArray());button("Calendar");expectDialog("Purchase calendar");expectDialog("—");dialog("OK");awaitActivityFocus();
        button("Inventory");expectDialog("Empty inventory");dialog("OK");awaitActivityFocus();
    }

    private void visualShot1126(String name)throws Exception{
        awaitActivityFocus();inst.waitForIdleSync();
        // Wait for the rendered frame rather than capturing the prior display buffer.
        java.util.concurrent.CountDownLatch frame=new java.util.concurrent.CountDownLatch(1);
        inst.runOnMainSync(()->{
            View decor=screen.getWindow().getDecorView();
            if(android.os.Build.VERSION.SDK_INT>=29&&decor.isHardwareAccelerated())
                decor.getViewTreeObserver().registerFrameCommitCallback(frame::countDown);
            else decor.postOnAnimation(()->decor.postOnAnimation(frame::countDown));
            decor.invalidate();
        });
        assertTrue("Visual frame committed",frame.await(8,java.util.concurrent.TimeUnit.SECONDS));
        SystemClock.sleep(150);
        android.graphics.Bitmap image=inst.getUiAutomation().takeScreenshot();
        assertNotNull("Actual emulator screenshot",image);
        try(java.io.OutputStream out=context.openFileOutput("visual-1126-"+name+".png",Context.MODE_PRIVATE)){
            assertTrue(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out));
        }finally{image.recycle();}
    }
    private void scrollTo1126(View target){
        assertNotNull(target);String tag=String.valueOf(target.getTag());
        waitFor("visual target measured "+tag,()->ui(()->{View v=screen.extra33.findViewWithTag(tag);return v!=null&&v.getWidth()>0&&v.getHeight()>0;}));
        main(()->{
            View v=screen.extra33.findViewWithTag(tag);
            android.graphics.Rect rect=new android.graphics.Rect(0,0,v.getWidth(),Math.min(v.getHeight(),screen.dp(180)));
            screen.extra33.offsetDescendantRectToMyCoords(v,rect);
            android.widget.ScrollView scroll=(android.widget.ScrollView)screen.extra33.getParent();
            scroll.scrollTo(0,Math.max(0,rect.top));
        });
        waitFor("visual target visible "+tag,()->ui(()->{View v=screen.extra33.findViewWithTag(tag);return v!=null&&v.getGlobalVisibleRect(new android.graphics.Rect());}));
    }
    @Test public void visualLayoutAndControls1126()throws Exception{
        // All displayed values are synthetic, never from the user's real portfolio or private API keys.
        JSONArray holdings=new JSONArray(),alerts=new JSONArray();
        for(int m=0;m<4;m++){
            holdings.put(new JSONObject().put("m",m).put("g",10+m).put("p",m==0?999.9:925).put("cost",22+m).put("name","Test "+Spot.codes[m]).put("date","2026-12-01"));
            alerts.put(new JSONObject().put("m",m).put("v",12+m).put("above",true).put("on",m%2==0).put("native50",true).put("unit47","RON"));
        }
        ledger.write("hold33",holdings);ledger.write("alerts33",alerts);
        language.edit().putString("lang","ro").commit();
        launch();nav(0);waitFor("navigation laid out",()->ui(()->screen.nav33.getWidth()>0&&((TextView)((android.widget.LinearLayout)screen.nav33.getChildAt(1)).getChildAt(1)).getLayout()!=null));
        main(()->{
            for(int i=0;i<4;i++){
                View source=screen.home33.findViewWithTag("quote-status-1126-"+Spot.codes[i]);
                assertNotNull(source);assertTrue("Quote source has full card width",source.getLayoutParams().width==-1);
                android.widget.LinearLayout item=(android.widget.LinearLayout)screen.nav33.getChildAt(i);
                TextView label=(TextView)item.getChildAt(1);
                assertNotNull(label.getLayout());
                assertEquals("Navigation stays on one line: "+label.getText(),1,label.getLayout().getLineCount());
                assertTrue("Navigation text fits",label.getLayout().getLineWidth(0)<=label.getWidth()+1);
                assertTrue("Accessible navigation target",item.getWidth()>=screen.dp(48));
                assertEquals("Consistent icon alignment",screen.nav33.getChildAt(0).getTop()+((android.view.ViewGroup)screen.nav33.getChildAt(0)).getChildAt(0).getTop(),item.getTop()+item.getChildAt(0).getTop());
                int last=label.getLayout().getLineCount()-1;
                assertTrue(last>=0);assertEquals("Full navigation label",label.getText().length(),label.getLayout().getLineEnd(last));
                assertEquals(0,label.getLayout().getEllipsisCount(last));
                assertTrue("Navigation label fully inside item",label.getBottom()<=item.getHeight());
            }
        });
        visualShot1126("quotes");
        main(()->{
            for(int i=0;i<4;i++){
                TextView toggle=screen.sourceSummary1127[i];
                assertTrue(toggle.length()>0);
                assertTrue(toggle.getHeight()>=screen.dp(48));
                assertEquals(View.GONE,screen.quoteStatus119[i].getVisibility());
                assertTrue(toggle.performClick());
                assertEquals(View.VISIBLE,screen.quoteStatus119[i].getVisibility());
                assertTrue(toggle.isSelected());
            }
        });
        visualShot1126("source");
        main(()->{
            for(int i=0;i<4;i++){
                assertTrue(screen.sourceSummary1127[i].performClick());
                assertEquals(View.GONE,screen.quoteStatus119[i].getVisibility());
            }
        });
        int brandHeight=screen.dp(88);
        nav(1);waitFor("visual portfolio",()->ui(()->{View v=screen.extra33.findViewWithTag("portfolio-summary-1116");return v!=null&&v.getWidth()>0&&v.getHeight()>0;}));
        main(()->{
            TextView total=screen.extra33.findViewWithTag("portfolio-value-1117");
            assertEquals(android.view.Gravity.CENTER_HORIZONTAL,total.getGravity()&android.view.Gravity.HORIZONTAL_GRAVITY_MASK);
            View brand=screen.shell33.findViewWithTag("brand43");assertTrue(brand.getLayoutParams().height<brandHeight);
            View summary=screen.extra33.findViewWithTag("portfolio-summary-1116"),tools=screen.extra33.findViewWithTag("section-body-1126:tools");
            assertEquals(View.GONE,tools.getVisibility());assertTrue(screen.extra33.indexOfChild(summary)<screen.extra33.indexOfChild((View)tools.getParent()));
            View hide=screen.extra33.findViewWithTag("portfolio-hide-1126");assertNotNull(hide.getContentDescription());assertTrue(hide.getHeight()>=screen.dp(48));
            android.widget.LinearLayout tiles=screen.extra33.findViewWithTag("portfolio-metrics-1126");assertEquals(screen.adaptive1126()?android.widget.LinearLayout.VERTICAL:android.widget.LinearLayout.HORIZONTAL,tiles.getOrientation());
            assertEquals("999,9",screen.exact1126(999.9));assertEquals("999,9\u00a0‰ · 23,9976\u00a0K",screen.purityLabel1119(0,999.9));
            assertEquals("123,45\u00a0RON",screen.units1126("123,45 RON"));
        });
        visualShot1126("portfolio");
        main(()->assertTrue(screen.extra33.findViewWithTag("portfolio-metal-total-XAU").performClick()));
        AtomicReference<View> group=new AtomicReference<>();main(()->group.set(screen.extra33.findViewWithTag("portfolio-purity-details-1119-XAU")));scrollTo1126(group.get());visualShot1126("purity");
        openSection("tools");main(()->assertTrue(screen.extra33.findViewWithTag("section-body-1126:tools").isShown()));
        main(()->assertTrue(screen.extra33.findViewWithTag("portfolio-open-holdings-1118").performClick()));
        waitFor("visual holdings",()->ui(()->{View v=screen.extra33.findViewWithTag("portfolio-holdings-list-1118");return v!=null&&v.getWidth()>0;}));visualShot1126("holdings");
        nav(2);waitFor("visual alerts",()->ui(()->{View v=screen.extra33.findViewWithTag("alert-metal-1126-XAU");return v!=null&&v.getWidth()>0;}));
        main(()->{
            View add=screen.extra33.findViewWithTag("alert-add-1126"),metal=screen.extra33.findViewWithTag("alert-metal-1126-XAU");
            View alertList=(View)((View)metal.getParent()).getParent();assertTrue(screen.extra33.indexOfChild(add)<screen.extra33.indexOfChild(alertList));
            for(String code:Spot.codes){android.widget.Button button=screen.extra33.findViewWithTag("alert-metal-1126-"+code);assertNotNull(button.getCompoundDrawables()[0]);}
        });
        AtomicReference<View> firstAlert=new AtomicReference<>();main(()->firstAlert.set(screen.extra33.findViewWithTag("alert-card-1126-0")));
        if(!ui(()->firstAlert.get().getGlobalVisibleRect(new android.graphics.Rect())))scrollTo1126(firstAlert.get());
        visualShot1126("alerts");
        nav(3);
        main(()->{
            assertEquals(View.GONE,screen.extra33.findViewWithTag("section-body-1126:settings-data").getVisibility());
            assertEquals(View.GONE,screen.extra33.findViewWithTag("section-body-1126:settings-security").getVisibility());
            assertNotNull(screen.extra33.findViewWithTag("api-test-1124"));
            for(String code:Spot.codes)assertEquals(View.GONE,screen.extra33.findViewWithTag("section-body-1126:api-metal-"+code).getVisibility());
            for(String key:new String[]{"sources","language","security","appearance","data"}){
                TextView category=screen.extra33.findViewWithTag("section-toggle-1126:settings-"+key);
                assertNotNull(category.getCompoundDrawables()[0]);
            }
        });visualShot1126("settings");
        AtomicReference<View> api=new AtomicReference<>();main(()->api.set(screen.extra33.findViewWithTag("api-diagnostic-1124")));scrollTo1126(api.get());visualShot1126("api");
        openSection("settings-appearance");switchTo("Feedback haptic",false);assertFalse(prefs.getBoolean("haptic1126",true));
        openSection("settings-security");main(()->{
            Switch privacy=(Switch)find(root(),"Blochează capturile de ecran",true);assertNotNull(privacy);
            android.content.res.ColorStateList tint=privacy.getThumbTintList();assertNotEquals(tint.getColorForState(new int[]{android.R.attr.state_checked,android.R.attr.state_enabled},0),tint.getColorForState(new int[]{android.R.attr.state_enabled},0));
        });
        nav(1);waitFor("persisted tools",()->ui(()->screen.extra33.findViewWithTag("section-body-1126:tools")!=null));assertTrue(ui(()->screen.extra33.findViewWithTag("section-body-1126:tools").getVisibility()==View.VISIBLE));
        nav(3);assertTrue(ui(()->screen.extra33.findViewWithTag("section-body-1126:settings-appearance").getVisibility()==View.VISIBLE));
    }
    @Test public void alertNotificationOpensCorrectPage1127()throws Exception{
        JSONArray rows=new JSONArray();
        for(int i=0;i<=Spot.PAGE1111;i++)rows.put(new JSONObject().put("id119","test-"+i).put("m",0).put("v",9000+i).put("unit47","RON").put("native50",true).put("on",false));
        ledger.write("alerts33",rows);
        String id=ledger.visible("alerts33").getJSONObject(Spot.PAGE1111).getString("id119");
        screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).setData(android.net.Uri.parse("metal-prices:alert/"+id)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        waitFor("correct alert",()->ui(()->screen.tab33==2&&screen.alertPage1114==1&&screen.extra33.findViewWithTag("alert-card-1126-"+Spot.PAGE1111)!=null));
        main(()->screen.onNewIntent(new Intent(context,Spot.class).setData(android.net.Uri.parse("metal-prices:alert/missing"))));
        waitFor("missing alert",()->ui(()->find(screen.extra33,"This alert no longer exists.",false)!=null));
    }
    @Test public void salePreviewIsReadOnly1127()throws Exception{
        launch();nav(1);openSection("analysis1127");
        main(()->assertTrue(screen.extra33.findViewWithTag("simulate-1127-XAU").performClick()));
        main(()->{
            View dialog=screen.portfolioToolDialog1125.getWindow().getDecorView();
            ((TextView)dialog.findViewWithTag("bid-1127")).setText("10,50");
            TextView fee=dialog.findViewWithTag("fee-1127"),result=dialog.findViewWithTag("net-1127");
            fee.setText("10");assertTrue(result.getText().toString().contains("85.05"));
            ((TextView)dialog.findViewWithTag("grams1128")).setText("2");
            ((TextView)dialog.findViewWithTag("fixed1128")).setText("1");
            assertTrue(result.getText().toString().contains("17.90"));
            fee.setText("100");assertTrue(result.getText().toString().contains("below 100"));
            screen.portfolioToolDialog1125.dismiss();
        });
        assertEquals(0,ledger.visible("sales38").length());assertEquals(10,ledger.visible("hold33").getJSONObject(0).getDouble("g"),0);
    }
    @Test public void damagedBackupAndKeySeparation1127()throws Exception{
        assertTrue(KeyVault.save(prefs,0,"synthetic-private-key-1127"));
        String sealed=prefs.getString(KeyVault.name(0),"");
        assertFalse(sealed.isEmpty());assertFalse(sealed.contains("synthetic-private-key-1127"));
        prefs.edit().putString(KeyVault.name(2),sealed).commit();assertEquals("",KeyVault.read(prefs,2));
        JSONObject backup=PortableBackup.create(context,prefs);
        assertFalse(backup.toString().contains("synthetic-private-key-1127"));
        JSONObject archive=new JSONObject(BackupCodec.encode(backup,"test-password".toCharArray()));
        String payload=archive.getString("payload");
        for(String bad:new String[]{payload.substring(0,payload.length()/2),""}){
            archive.put("payload",bad);
            try{BackupCodec.decode(archive,"test-password".toCharArray());fail("Accepted incomplete backup");}
            catch(Exception expected){assertEquals(1,ledger.visible("hold33").length());}
        }
        assertEquals("synthetic-private-key-1127",KeyVault.read(prefs,0));
    }
    @Test public void alertDistanceAndUnverifiedTarget1127()throws Exception{
        JSONObject record=new JSONObject().put("unit47","RON").put("native50",true).put("id119","test");
        launch();
        main(()->{
            android.widget.LinearLayout box=new android.widget.LinearLayout(screen);
            screen.alertProgress1127(box,0,record,4.5,9,true,MetalStyle1127.GOLD);
            android.widget.ProgressBar bar=box.findViewWithTag("alert-progress-test");
            assertEquals(500,bar.getProgress());
            assertTrue(bar.getContentDescription().toString().contains("100.00%"));
            box.removeAllViews();
            screen.alertProgress1127(box,0,record,4.5,5,false,MetalStyle1127.GOLD);
            bar=box.findViewWithTag("alert-progress-test");
            assertEquals(1000,bar.getProgress());
            assertEquals("Target reached",bar.getContentDescription().toString());
            String saved=prefs.getString(QuoteEngine.CACHE,"{}");
            try{
                prefs.edit().putString(QuoteEngine.CACHE,"{}").apply();
                box.removeAllViews();
                screen.alertProgress1127(box,0,record,4.5,5,false,MetalStyle1127.GOLD);
                bar=box.findViewWithTag("alert-progress-test");
                assertTrue(bar.getContentDescription().toString().contains("Target unverified"));
                box.removeAllViews();
                screen.alertProgress1127(box,0,record,Double.NaN,5,false,MetalStyle1127.GOLD);
                assertNull(box.findViewWithTag("alert-progress-test"));
            }finally{prefs.edit().putString(QuoteEngine.CACHE,saved).apply();}
        });
    }
    @Test public void currenciesAndMissingFx1127()throws Exception{
        launch();nav(3);
        main(()->{
            String old=screen.currency;
            for(String unit:QuoteEngine.UNITS){
                screen.currency=unit;screen.renderApiDiagnostics1124();
                TextView label=screen.apiPanel1124.findViewWithTag("display-price-1127-XAU");
                assertNotNull(label);assertTrue(label.getText().toString().contains(unit+"/g"));
            }
            String saved=prefs.getString(QuoteEngine.CACHE,"{}");
            JSONObject noFx=QuoteEngine.read(prefs);noFx.remove("fx");
            prefs.edit().putString(QuoteEngine.CACHE,noFx.toString()).apply();
            try{
                screen.currency="EUR";screen.renderApiDiagnostics1124();
                assertNotNull(screen.apiPanel1124.findViewWithTag("fallback-1127"));
                TextView label=screen.apiPanel1124.findViewWithTag("display-price-1127-XAU");
                assertTrue(label.getText().toString().contains("USD/g"));
            }finally{prefs.edit().putString(QuoteEngine.CACHE,saved).apply();screen.currency=old;}
        });
    }
    @Test public void overviewReleasesRowsWithoutChangingExports1127(){
        PortfolioViewData full=PortfolioViewData.load(ledger,prefs,"RON");
        PortfolioViewData light=full.overview();
        assertEquals(1,full.holdings.length());assertEquals(1,light.holdingCount);
        assertEquals(0,light.holdings.length());assertEquals(0,light.sales.length());
        assertSame(full.metrics,light.metrics);assertSame(full.historyRanges,light.historyRanges);
    }
    @Test public void encryptedTenThousand1128()throws Exception{
        JSONArray rows=new JSONArray();
        for(int i=0;i<10000;i++)rows.put(new JSONObject().put("m",i%4).put("g",1).put("p",900).put("cost",2).put("date","2025-01-01"));
        ledger.write("hold33",rows);
        long start=android.os.SystemClock.elapsedRealtime();
        PortfolioViewData data=PortfolioViewData.load(ledger,prefs,"RON").overview();
        assertEquals(10000,data.holdingCount);assertEquals(0,data.holdings.length());
        assertEquals(20000,data.metrics.cost,0);assertEquals(2250,data.metrics.basis[0].grams(),0);
        android.util.Log.i("MetalPerf","10000 rows ms="+(android.os.SystemClock.elapsedRealtime()-start));
        Backup1128.verifyLedger(context);
    }
    @Test public void restoreJournal1128()throws Exception{
        JSONObject backup=ledger.backup();
        ledger.restore(backup,new JSONObject().put("currency","EUR"));
        ledger.close();Ledger.instance=null;ledger=Ledger.get(context);
        ledger.recoverSettings(prefs);ledger.recoverSettings(prefs);
        assertEquals("EUR",prefs.getString("currency",""));
        assertEquals(1,ledger.visible("hold33").length());
        Backup1128.verifyLedger(context);
    }
    @Test public void alertOrdering1128()throws Exception{
        JSONArray rows=new JSONArray();
        for(int value:new int[]{90,5})rows.put(new JSONObject().put("m",0).put("above",true).put("v",value).put("native50",true).put("unit47","RON"));
        prefs.edit().putBoolean("nearest1128",true).apply();
        assertEquals(5,Observations1128.ordered(rows,prefs).getJSONObject(0).getInt("v"));
        assertEquals(90,rows.getJSONObject(0).getInt("v"));
        Observations1128.append(prefs,rows);
        assertFalse(prefs.getString(Observations1128.HISTORY,"").contains("native50"));
        assertEquals(2,Observations1128.history(prefs).length());
    }
    @Test public void expandCalculatorOnDemand1128(){
        launch();nav(0);
        main(()->{
            assertNotNull(screen.calcWeight83[0]);
            for(int m=1;m<4;m++){
                assertNull(screen.calcWeight83[m]);
                assertTrue(screen.header1115[m].performClick());
                assertNotNull(screen.calcWeight83[m]);
                screen.calcWeight83[m].setText("12");
                assertTrue(screen.header1115[m].performClick());
                assertTrue(screen.header1115[m].performClick());
                assertEquals("12",screen.calcWeight83[m].getText().toString());
            }
        });
    }

    private String shell1128(String command)throws Exception{
        try(java.io.InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(inst.getUiAutomation().executeShellCommand(command));
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
            return out.toString("UTF-8").trim();
        }
    }
    private java.util.List<Uri> archives1128(Uri tree)throws Exception{
        java.util.ArrayList<Uri> files=new java.util.ArrayList<>();
        String id=android.provider.DocumentsContract.getTreeDocumentId(tree);
        Uri children=android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(tree,id);
        try(android.database.Cursor cursor=context.getContentResolver().query(children,new String[]{"document_id","_display_name"},null,null,null)){
            assertNotNull(cursor);
            while(cursor.moveToNext())if(cursor.getString(1).endsWith(".mpbackup"))
                files.add(android.provider.DocumentsContract.buildDocumentUriUsingTree(tree,cursor.getString(0)));
        }
        return files;
    }
    @Test public void systemFolderDailyBackup1128()throws Exception{
        // Only in the isolated validation package on disposable Android emulators.
        org.junit.Assume.assumeTrue(context.getPackageName().endsWith(".validation")&&("1".equals(shell1128("getprop ro.kernel.qemu"))||"1".equals(shell1128("getprop ro.boot.qemu"))));
        String dir="MPTest"+SystemClock.elapsedRealtime();
        String path="/sdcard/Documents/"+dir;
        assertEquals("",shell1128("mkdir -p "+path));
        String authority="com.android.externalstorage.documents",id="primary:Documents/"+dir;
        Uri document=android.provider.DocumentsContract.buildDocumentUri(authority,id);
        Uri tree=android.provider.DocumentsContract.buildTreeDocumentUri(authority,id);
        char[] password="isolated-test-only-1128".toCharArray();
        try{
            launch();awaitActivityFocus();
            main(()->screen.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,document)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),529));
            waitFor("specific emulator folder "+dir,()->accessible(dir,false,false));
            dialog("Use this folder");
            dialog("Allow");
            awaitActivityFocus();
            Backup1128.configure(context,prefs,tree,password);
            assertEquals(1,archives1128(tree).size());
            assertTrue(context.getContentResolver().getPersistedUriPermissions().stream().anyMatch(x->tree.equals(x.getUri())&&x.isWritePermission()&&x.isReadPermission()));
            assertFalse(prefs.getString(Backup1128.CONFIG,"").contains(dir));
            assertTrue(prefs.edit().putLong("autoDate1128",0L).commit());
            assertTrue(shell1128("cmd jobscheduler run -f "+context.getPackageName()+" "+Backup1128.JOB).contains("Running job"));
            waitFor("scheduled archive verified",()->prefs.getLong("autoDate1128",0)>0||prefs.getBoolean("autoFailed1128",false));
            assertFalse(prefs.getBoolean("autoFailed1128",false));
            java.util.List<Uri> files=archives1128(tree);assertEquals(2,files.size());
            for(Uri file:files){
                ExtendedBackup1122.Preview read=ExtendedBackup1122.preview(context,file,password);
                assertEquals("AUDIT synthetic holding",read.root.getJSONArray("hold33").getJSONObject(0).getString("name"));
            }
            // Exercise the retention policy only inside this disposable validation tree.
            String registry="owned1129";
            JSONArray owned=new JSONArray(Ledger.open(registry,prefs.getString(registry,"")));
            assertEquals(2,owned.length());
            Uri old=Uri.parse(owned.getJSONObject(0).getString("uri"));
            Uri latest=Uri.parse(owned.getJSONObject(1).getString("uri"));
            String hash=owned.getJSONObject(0).getString("sha");
            owned.getJSONObject(0).put("at",QuoteEngine.now()-8*Backup1128.DAY).put("sha","changed");
            prefs.edit().putInt("retain1129",7).putString(registry,Ledger.seal(registry,owned.toString())).commit();
            Backup1128.retain(context,prefs,tree,latest,Backup1128.digest(context,latest));
            assertEquals(2,archives1128(tree).size());
            owned.getJSONObject(0).put("sha",hash);
            prefs.edit().putString(registry,Ledger.seal(registry,owned.toString())).commit();
            Backup1128.retain(context,prefs,tree,latest,Backup1128.digest(context,latest));
            assertEquals(1,archives1128(tree).size());
            assertFalse(archives1128(tree).contains(old));
            assertTrue(android.provider.DocumentsContract.deleteDocument(context.getContentResolver(),latest));
        }finally{
            Backup1128.disable(context,prefs);
            java.util.Arrays.fill(password,(char)0);
            shell1128("rmdir "+path);
        }
        assertFalse(context.getContentResolver().getPersistedUriPermissions().stream().anyMatch(x->tree.equals(x.getUri())));
        assertNull(scheduler.getPendingJob(Backup1128.JOB));
    }

    @Test public void goalsAndSettings1129()throws Exception{
        String key="goal1128:XAU";
        prefs.edit().putString(key,Ledger.seal(key,"25.5")).commit();
        JSONObject settings=new JSONObject().put("idle1128",10).put("repeat1128",60).put("quietStart1129",22);
        PortableBackup.goals1129(prefs,settings);
        prefs.edit().remove(key).commit();
        ledger.restore(ledger.backup(),settings);ledger.recoverSettings(prefs);
        assertEquals("25.5",Ledger.open(key,prefs.getString(key,"")));
        assertEquals(60,prefs.getInt("repeat1128",0));assertEquals(10,prefs.getInt("idle1128",0));
        assertEquals(22,prefs.getInt("quietStart1129",0));
    }
    @Test public void englishControls1129()throws Exception{
        launch();nav(1);openSection("study1129");
        main(()->assertNotNull(screen.extra33.findViewWithTag("offers1129")));
        visualShot1126("study-en");
        nav(2);openSection("alertTools1128");visualShot1126("alerts-en");
        nav(3);main(()->{
            View before=screen.extra33.findViewWithTag("api-test-1124");assertNotNull(before);
            screen.ages1128();assertSame(before,screen.extra33.findViewWithTag("api-test-1124"));
        });
    }
}
