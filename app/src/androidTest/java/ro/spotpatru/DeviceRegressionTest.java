package ro.spotpatru;

import android.app.job.JobScheduler;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Executes only on the separately installed validation package. All fixtures are synthetic. */
@RunWith(AndroidJUnit4.class)
public class DeviceRegressionTest {
    Context context;
    SharedPreferences prefs;
    Ledger ledger;
    @Before public void setup() throws Exception {
        context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue("Never run destructive fixtures on production",context.getPackageName().endsWith(".validation"));
        if(Ledger.instance!=null){Ledger.instance.close();Ledger.instance=null;}
        context.deleteDatabase("metal-ledger.db");
        prefs=context.getSharedPreferences("quotes",0);
        assertTrue(prefs.edit().clear().commit());
        assertTrue(context.getSharedPreferences("attachments119",0).edit().clear().commit());
        java.io.File dir=new java.io.File(context.getFilesDir(),AttachmentProvider.DIR);
        java.io.File[] files=dir.listFiles();if(files!=null)for(java.io.File f:files)f.delete();
        ledger=Ledger.get(context);
    }
    @After public void close() {
        if(ledger!=null){ledger.close();Ledger.instance=null;}
    }
    JSONObject holding(int m) throws Exception {
        return new JSONObject().put("m",m).put("g",10).put("p",999).put("cost",1250).put("name","synthetic-fixture");
    }
    @Test public void livePublicHttpsWorksOnDevice() throws Exception {
        // Real Android TLS stack; only public endpoints, never user credentials or portfolio data.
        JSONObject gold=Quotes.get("https://api.gold-api.com/price/XAU");
        assertTrue("Gold API returned a positive quote",QuoteEngine.positive(gold.optDouble("price")));
        assertTrue("Quote has a source timestamp",QuoteEngine.parseTime(gold.opt("updatedAt"))>0);
        JSONObject fx=Quotes.get("https://api.frankfurter.dev/v1/latest?base=USD&symbols=RON,EUR").getJSONObject("rates");
        assertTrue(QuoteEngine.positive(fx.optDouble("RON")));
        assertTrue(QuoteEngine.positive(fx.optDouble("EUR")));
    }
    @Test public void actualAndroidKeystoreAndLegacyMigration() throws Exception {
        JSONArray legacy=new JSONArray().put(holding(0)).put(holding(4));
        assertTrue(prefs.edit().putString("hold33",legacy.toString()).commit());
        ledger.migrate();
        assertFalse(prefs.contains("hold33"));
        assertEquals(2,ledger.read("hold33").length());
        assertEquals(1,ledger.visible("hold33").length());
        String id=ledger.visible("hold33").getJSONObject(0).getString("id119");
        String raw=ledger.raw(ledger.getReadableDatabase(),"hold33");
        assertFalse(raw.contains("synthetic-fixture"));
        ledger.close();
        assertEquals(id,ledger.visible("hold33").getJSONObject(0).getString("id119"));
        ledger.write("hold33",new JSONArray().put(holding(1)));
        assertEquals(2,ledger.read("hold33").length());
        assertEquals(4,ledger.read("hold33").getJSONObject(1).getInt("m"));
    }
    @Test public void failedMigrationPreservesLegacy() throws Exception {
        String legacy=new JSONArray().put(holding(0)).toString();
        assertTrue(prefs.edit().putString("hold33",legacy).commit());
        SQLiteDatabase db=ledger.getWritableDatabase();
        db.execSQL("CREATE TRIGGER reject_fixture BEFORE INSERT ON state BEGIN SELECT RAISE(FAIL,'fixture failure'); END");
        try{ledger.read("hold33");fail("Expected durable write failure");}catch(IllegalStateException expected){}
        assertEquals(legacy,prefs.getString("hold33",""));
        db.execSQL("DROP TRIGGER reject_fixture");
        assertEquals(1,ledger.read("hold33").length());
        assertFalse(prefs.contains("hold33"));
    }
    @Test public void keysAndAuthenticatedCipher() throws Exception {
        assertTrue(KeyVault.save(prefs,0,"synthetic-api-secret"));
        assertFalse(prefs.getString(KeyVault.name(0),"").contains("synthetic-api-secret"));
        assertEquals("synthetic-api-secret",KeyVault.read(prefs,0));
        assertEquals("",KeyVault.read(prefs,1));
        String raw=Ledger.seal("fixture","content");
        assertEquals("content",Ledger.open("fixture",raw));
        try{Ledger.open("wrong-context",raw);fail("AAD mismatch");}catch(javax.crypto.AEADBadTagException expected){}
        assertTrue(KeyVault.save(prefs,0,""));assertEquals("",KeyVault.read(prefs,0));
    }
    @Test public void portableBackupRestoresAttachmentAndData() throws Exception {
        byte[] image={1,2,3,4,5};
        String uri=AttachmentProvider.store(context,image,"image/png");
        assertArrayEquals(image,PortableBackup.read(context.getContentResolver().openInputStream(Uri.parse(uri)),100));
        ledger.write("hold33",new JSONArray().put(holding(0).put("photo45",uri)));
        JSONObject backup=PortableBackup.create(context,prefs);
        String protectedData=BackupCodec.encode(backup,"fixture-password".toCharArray());
        assertFalse(protectedData.contains("synthetic-fixture"));
        ledger.write("hold33",new JSONArray());
        JSONObject decoded=BackupCodec.decode(new JSONObject(protectedData),"fixture-password".toCharArray());
        PortableBackup.restore(context,prefs,decoded);
        JSONObject restored=ledger.visible("hold33").getJSONObject(0);
        assertEquals("synthetic-fixture",restored.getString("name"));
        assertArrayEquals(image,PortableBackup.read(context.getContentResolver().openInputStream(Uri.parse(restored.getString("photo45"))),100));
        assertNotEquals(uri,restored.getString("photo45"));
    }
    @Test public void invalidRestoreDoesNotOverwriteLedger() throws Exception {
        ledger.write("hold33",new JSONArray().put(holding(0)));
        JSONObject bad=new JSONObject().put("schema",2).put("hold33",new JSONArray().put(holding(1).put("g",-10))).put("alerts33",new JSONArray());
        try{PortableBackup.restore(context,prefs,bad);fail("Invalid backup");}catch(JSONException expected){}
        assertEquals(0,ledger.visible("hold33").getJSONObject(0).getInt("m"));
    }
    private static boolean hasText(android.view.View view,String... values){
        if(view instanceof android.widget.TextView)for(String val:values)if(val.replace('\u00a0',' ').contentEquals(((android.widget.TextView)view).getText().toString().replace('\u00a0',' ')))return true;
        if(view instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)view;for(int n=0;n<group.getChildCount();n++)if(hasText(group.getChildAt(n),values))return true;}
        return false;
    }
    private void waitReady(android.app.Instrumentation i,Spot screen)throws Exception{
        for(int n=0;n<150;n++){java.util.concurrent.atomic.AtomicBoolean ready=new java.util.concurrent.atomic.AtomicBoolean();i.runOnMainSync(()->ready.set(screen.nav33!=null));if(ready.get())return;android.os.SystemClock.sleep(100);}
        fail("UI initialization timed out");
    }
    @Test public void appScreenAndScheduler() throws Exception {
        // Cached fixtures avoid any need for a live API or user credentials.
        long now=QuoteEngine.now();
        JSONObject metals=new JSONObject();
        for(String code:QuoteEngine.METALS)metals.put(code,new JSONObject().put("source",1).put("market",now).put("fetched",now).put("usd",1000));
        QuoteEngine.merge(prefs,new JSONObject().put("metals",metals).put("fx",new JSONObject().put("RON",4.5).put("EUR",.9).put("market",now).put("fetched",now)));
        prefs.edit().putBoolean("bg47",true).putInt("interval47",30).putBoolean("privacy38",true).apply();
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{});
        android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
        Intent launch=new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Spot screen=(Spot)i.startActivitySync(launch);waitReady(i,screen);i.waitForIdleSync();
        try{
            assertNotNull(screen.findViewById(android.R.id.content));
            if(android.os.Build.VERSION.SDK_INT>=35){
                assertEquals(37,context.getApplicationInfo().targetSdkVersion);
                i.runOnMainSync(()->{
                    android.view.View root=screen.findViewById(android.R.id.content);
                    android.view.WindowInsets insets=screen.getWindow().getDecorView().getRootWindowInsets();
                    assertNotNull(insets);
                    android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
                    assertTrue("Header must avoid system bars",root.getPaddingTop()>=bars.top);
                    assertTrue("Navigation must avoid system bars",root.getPaddingBottom()>=bars.bottom);
                    assertTrue("Left cutout",root.getPaddingLeft()>=bars.left);
                    assertTrue("Right cutout",root.getPaddingRight()>=bars.right);
                    assertNotNull(screen.nav33);
                    android.graphics.Rect r=new android.graphics.Rect();assertTrue(screen.nav33.getGlobalVisibleRect(r));
                    android.graphics.Rect content=new android.graphics.Rect();assertTrue(root.getGlobalVisibleRect(content));
                    assertTrue("Navigation cannot overlap bottom system controls",r.bottom<=content.bottom-root.getPaddingBottom());
                });
            }
            assertTrue((screen.getWindow().getAttributes().flags & android.view.WindowManager.LayoutParams.FLAG_SECURE)!=0);
            i.runOnMainSync(()->screen.show33(1));
            boolean rendered=false;for(int n=0;n<100;n++){java.util.concurrent.atomic.AtomicBoolean loaded=new java.util.concurrent.atomic.AtomicBoolean();i.runOnMainSync(()->loaded.set(hasText(screen.extra33,"Portofoliul meu","My portfolio")));if(loaded.get()){rendered=true;break;}android.os.SystemClock.sleep(100);}
            assertTrue("Asynchronous portfolio must render",rendered);
            i.runOnMainSync(()->{screen.show33(2);screen.show33(3);screen.show33(0);});
            i.waitForIdleSync();
            JobScheduler scheduler=context.getSystemService(JobScheduler.class);
            assertTrue("Persisted background job expected",scheduler.getAllPendingJobs().stream().anyMatch(j->j.getService().getClassName().equals(Refresh47.class.getName())&&j.isPersisted()));
            assertEquals(1,scheduler.getAllPendingJobs().stream().filter(j->j.getService().getClassName().equals(Refresh47.class.getName())).count());
            assertEquals(30*60000L,scheduler.getPendingJob(4701).getIntervalMillis());
            assertTrue(i.getUiAutomation().performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME));
            for(int n=0;n<40&&screen.visible;n++){android.os.SystemClock.sleep(100);i.waitForIdleSync();}
            assertFalse("Foreground polling must stop when the app is backgrounded",screen.visible);
            if(android.os.Build.VERSION.SDK_INT>=29){
                assertFalse(screen.handler.hasCallbacks(screen.tick));
                assertFalse(screen.handler.hasCallbacks(screen.clock));
                assertFalse(screen.midnight113.hasCallbacks(screen.midnightTask113));
            }
            assertNotNull("Persisted job remains available in the background",scheduler.getPendingJob(4701));
        }finally{i.runOnMainSync(screen::finish);i.waitForIdleSync();context.getSystemService(JobScheduler.class).cancelAll();}
    }
    void setQuotes(double usd,long market)throws Exception {setQuotes(usd,market,QuoteEngine.now());}
    void setQuotes(double usd,long market,long now)throws Exception {
        JSONObject metals=new JSONObject();
        for(String code:QuoteEngine.METALS)metals.put(code,new JSONObject().put("source",1).put("market",market).put("fetched",now).put("usd",usd));
        QuoteEngine.merge(prefs,new JSONObject().put("metals",metals).put("fx",new JSONObject().put("RON",4.5).put("EUR",.9).put("market",now).put("fetched",now)));
    }
    @Test public void notificationRequiresFreshPriceAndDoesNotRepeat() throws Exception {
        android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
        if(android.os.Build.VERSION.SDK_INT>=33)i.getUiAutomation().grantRuntimePermission(context.getPackageName(),"android.permission.POST_NOTIFICATIONS");
        android.app.NotificationManager nm=context.getSystemService(android.app.NotificationManager.class);
        nm.cancelAll();
        assertTrue("Notification permissions expected",nm.areNotificationsEnabled());
        JSONObject alert=new JSONObject().put("m",0).put("v",50).put("unit47","USD").put("native50",true).put("on",true).put("above",true);
        ledger.write("alerts33",new JSONArray().put(alert));
        setQuotes(3100,QuoteEngine.now()-3*QuoteEngine.HOUR);
        AlertEngine.evaluate(context,prefs);
        assertFalse(ledger.visible("alerts33").getJSONObject(0).optBoolean("fired"));
        assertEquals(0,nm.getActiveNotifications().length);
        setQuotes(3100,QuoteEngine.now());
        AlertEngine.evaluate(context,prefs);
        assertTrue(ledger.visible("alerts33").getJSONObject(0).optBoolean("fired"));
        for(int n=0;n<20&&nm.getActiveNotifications().length<1;n++)android.os.SystemClock.sleep(100);
        assertEquals(1,nm.getActiveNotifications().length);
        int noticeId=nm.getActiveNotifications()[0].getId();
        AlertEngine.evaluate(context,prefs);
        assertEquals(1,nm.getActiveNotifications().length);
        assertEquals(noticeId,nm.getActiveNotifications()[0].getId());
        setQuotes(100,QuoteEngine.now()+1000);
        AlertEngine.evaluate(context,prefs);
        assertFalse(ledger.visible("alerts33").getJSONObject(0).optBoolean("fired"));
        nm.cancelAll();
    }
    @Test public void authenticationFailsClosedWithoutSystemCredential() throws Exception {
        android.app.KeyguardManager km=context.getSystemService(android.app.KeyguardManager.class);
        org.junit.Assume.assumeFalse("Fresh emulator without configured system credential",km.isDeviceSecure());
        android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)i.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        waitReady(i,screen);i.waitForIdleSync();
        java.util.concurrent.atomic.AtomicBoolean ok=new java.util.concurrent.atomic.AtomicBoolean(),denied=new java.util.concurrent.atomic.AtomicBoolean();
        try{
            i.runOnMainSync(()->screen.authenticate40(()->ok.set(true),()->denied.set(true)));
            assertFalse(ok.get());assertTrue(denied.get());
            i.runOnMainSync(()->{prefs.edit().putBoolean("lock40",true).apply();screen.gate40();assertNotNull(screen.shield40);});
            for(int n=0;n<30&&!screen.isFinishing();n++)android.os.SystemClock.sleep(100);
            assertTrue("Locked app must not open when OS credential is unavailable",screen.isFinishing());
        }finally{i.runOnMainSync(screen::finish);i.waitForIdleSync();prefs.edit().remove("lock40").apply();}
    }
    @Test public void acceptsOriginal118BackupAfterFreshInstall() throws Exception {
        JSONObject old=new JSONObject().put("holdings",new JSONArray().put(holding(0)))
                .put("alerts",new JSONArray().put(new JSONObject().put("m",0).put("v",100).put("on",true).put("fired",true)));
        assertEquals(0,ledger.visible("hold33").length());
        PortableBackup.restore(context,prefs,BackupCodec.decode(old,new char[0]));
        assertEquals("synthetic-fixture",ledger.visible("hold33").getJSONObject(0).getString("name"));
        assertEquals(1,ledger.visible("alerts33").length());
        assertFalse(ledger.visible("alerts33").getJSONObject(0).getBoolean("fired"));
    }
    @Test public void restoresFullLegacyRecoveryAfterFreshInstall() throws Exception {
        byte[] image={10,20,30,40};
        JSONObject root=new JSONObject().put("schema",2)
                .put("hold33",new JSONArray().put(holding(0).put("photo45","backup119:fixture")))
                .put("alerts33",new JSONArray().put(new JSONObject().put("m",0).put("v",100).put("fired",true)))
                .put("sales38",new JSONArray().put(holding(1).put("sale",1800).put("sold",1700000000000L)))
                .put("history37",new JSONArray().put(new JSONObject().put("time",1700000000000L).put("value",1400).put("cost",1250)))
                .put("alerts38",new JSONArray().put(new JSONObject().put("kind",1).put("v",10)))
                .put("settings",new JSONObject().put("currency","EUR").put("interval47",30))
                .put("attachments",new JSONObject().put("fixture",new JSONObject().put("mime","image/png").put("data",java.util.Base64.getEncoder().encodeToString(image))));
        PortableBackup.restore(context,prefs,root);
        for(String key:Ledger.COLLECTIONS)assertEquals(key,1,ledger.read(key).length());
        String uri=ledger.visible("hold33").getJSONObject(0).getString("photo45");
        assertArrayEquals(image,PortableBackup.read(context.getContentResolver().openInputStream(Uri.parse(uri)),100));
        assertEquals("EUR",prefs.getString("currency",""));
        assertEquals(30,prefs.getInt("interval47",0));
        assertFalse(ledger.visible("alerts33").getJSONObject(0).getBoolean("fired"));
    }
    @Test public void largeLedgerRoundTripAndDetachedViews()throws Exception{
        JSONArray data=new JSONArray();for(int n=0;n<5000;n++)data.put(holding(n%4).put("name","fixture-"+n));
        data.put(holding(4));ledger.restore(new JSONObject().put("hold33",data));
        JSONArray first=ledger.visible("hold33");assertEquals(5000,first.length());String id=first.getJSONObject(4999).getString("id119");
        first.getJSONObject(4999).put("name","uncommitted");assertEquals("fixture-4999",ledger.visible("hold33").getJSONObject(4999).getString("name"));
        first.remove(0);ledger.write("hold33",first);ledger.clearCache();assertEquals(5000,ledger.read("hold33").length());assertEquals(id,ledger.visible("hold33").getJSONObject(4998).getString("id119"));
    }
    @Test public void verifiedBackupRejectsCorruptReadBack()throws Exception{
        byte[] expected={4,5,6};PortableBackup.verifyBytes(expected,expected.clone());
        try{PortableBackup.verifyBytes(expected,new byte[]{4,5,7});fail("Corrupt export accepted");}catch(java.io.IOException ok){}
    }
    @Test public void interruptedRestoreSettingsReplayed()throws Exception{
        prefs.edit().putString("currency","RON").commit();
        ledger.restore(new JSONObject().put("hold33",new JSONArray().put(holding(0))),new JSONObject().put("currency","EUR").put("interval47",30));
        assertEquals("RON",prefs.getString("currency",""));
        ledger.close();
        ledger.migrate();assertEquals("EUR",prefs.getString("currency",""));assertEquals(30,prefs.getInt("interval47",0));assertEquals(1,ledger.visible("hold33").length());
        assertNull(ledger.raw(ledger.getReadableDatabase(),Ledger.RESTORE_SETTINGS));
        prefs.edit().putString("currency","USD").commit();ledger.migrate();assertEquals("USD",prefs.getString("currency",""));
    }
    @Test public void orphanSweepKeepsReferencesAndFreshFiles()throws Exception{
        String kept=AttachmentProvider.store(context,new byte[]{1},"image/png");
        String orphan=AttachmentProvider.store(context,new byte[]{2},"image/png");
        String staged=AttachmentProvider.store(context,new byte[]{3},"image/png");
        java.io.File dir=new java.io.File(context.getFilesDir(),AttachmentProvider.DIR);
        java.io.File old=new java.io.File(dir,Uri.parse(orphan).getLastPathSegment());
        java.io.File referenced=new java.io.File(dir,Uri.parse(kept).getLastPathSegment());
        long now=QuoteEngine.now();
        assertTrue(old.setLastModified(now-AttachmentProvider.ORPHAN_GRACE-60000));
        assertTrue(referenced.setLastModified(now-AttachmentProvider.ORPHAN_GRACE-60000));
        ledger.write("hold33",new JSONArray().put(holding(0).put("photo45",kept)));
        AttachmentProvider.sweep(context,now);assertFalse(old.exists());assertTrue(referenced.exists());
        assertTrue(new java.io.File(dir,Uri.parse(staged).getLastPathSegment()).exists());
    }
    @Test public void largePortfolioViewModelUsesAllHoldings()throws Exception{
        JSONArray data=new JSONArray();for(int n=0;n<5000;n++)data.put(holding(n%4));
        ledger.restore(new JSONObject().put("hold33",data));
        setQuotes(3100,QuoteEngine.now());long before=android.os.SystemClock.elapsedRealtime();
        PortfolioViewData model=PortfolioViewData.load(ledger,prefs,"RON");long elapsed=android.os.SystemClock.elapsedRealtime()-before;
        assertEquals(5000,model.holdings.length());assertEquals(6250000,model.metrics.cost,0.01);assertTrue(model.metrics.known);
        android.util.Log.i("MetalPrices","5000-record detached portfolio preparation ms="+elapsed);
    }
    @Test public void pausedCacheDoesNotRepopulate()throws Exception{
        ledger.setCacheEnabled(true);ledger.read("hold33");ledger.clearCache();ledger.read("hold33");
        assertEquals(0,ledger.cachedCollectionsForTest());
    }
    @Test public void pendingAlertRecoveryDoesNotPostDuplicate()throws Exception{
        android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
        if(android.os.Build.VERSION.SDK_INT>=33)i.getUiAutomation().grantRuntimePermission(context.getPackageName(),"android.permission.POST_NOTIFICATIONS");
        android.app.NotificationManager nm=context.getSystemService(android.app.NotificationManager.class);nm.cancelAll();
        JSONObject alert=new JSONObject().put("m",0).put("v",50).put("unit47","USD").put("native50",true).put("on",true).put("above",true);
        ledger.write("alerts33",new JSONArray().put(alert));setQuotes(3100,QuoteEngine.now());AlertEngine.evaluate(context,prefs);
        for(int n=0;n<20&&nm.getActiveNotifications().length<1;n++)android.os.SystemClock.sleep(100);
        assertEquals(1,nm.getActiveNotifications().length);
        String tag=nm.getActiveNotifications()[0].getTag();assertNotNull(tag);
        JSONArray pending=ledger.visible("alerts33");pending.getJSONObject(0).put("fired",false).put("pending1112",true);ledger.write("alerts33",pending);
        ledger.close();AlertEngine.evaluate(context,prefs);
        assertEquals(1,nm.getActiveNotifications().length);assertEquals(tag,nm.getActiveNotifications()[0].getTag());
        JSONArray sent=Observations1128.history(prefs);
        assertEquals(1,sent.length());assertEquals(50,sent.getJSONObject(0).getDouble("threshold"),0);
        assertTrue(sent.getJSONObject(0).has("source"));
        assertTrue(ledger.visible("alerts33").getJSONObject(0).optBoolean("fired"));assertFalse(ledger.visible("alerts33").getJSONObject(0).optBoolean("pending1112"));
        nm.cancelAll();
    }
    @Test public void oversizedEncryptedLedgerSurvivesReopenAndBackup()throws Exception{
        JSONArray rows=new JSONArray();String details=new String(new char[190]).replace('\0','x');
        for(int i=0;i<12000;i++)rows.put(holding(i%4).put("name","large-"+i).put("serial",details));
        ledger.restore(new JSONObject().put("hold33",rows).put("alerts33",new JSONArray()));
        assertTrue(ledger.raw(ledger.getReadableDatabase(),"hold33").length()>2*1024*1024);
        String id=ledger.visible("hold33").getJSONObject(11999).getString("id119");ledger.close();
        JSONArray reopened=ledger.visible("hold33");assertEquals(12000,reopened.length());assertEquals(id,reopened.getJSONObject(11999).getString("id119"));
        JSONObject archive=PortableBackup.create(context,prefs);PortableBackup.restore(context,prefs,archive);
        assertEquals(id,ledger.visible("hold33").getJSONObject(11999).getString("id119"));
    }
    @Test public void deduplicatedOwnedAttachmentsAndCorruptionRejected()throws Exception{
        String uri=AttachmentProvider.store(context,new byte[]{1,2,3},"image/png");
        ledger.write("hold33",new JSONArray().put(holding(0).put("photo45",uri).put("invoice45",uri)).put(holding(1).put("photo45",uri)));
        JSONObject archive=PortableBackup.create(context,prefs);assertEquals(1,archive.getJSONObject("attachments").length());
        PortableBackup.restore(context,prefs,archive);JSONArray restored=ledger.visible("hold33");
        assertEquals(restored.getJSONObject(0).getString("photo45"),restored.getJSONObject(1).getString("photo45"));
        String path=Uri.parse(restored.getJSONObject(0).getString("photo45")).getLastPathSegment();
        java.io.File file=new java.io.File(new java.io.File(context.getFilesDir(),AttachmentProvider.DIR),path);
        try(java.io.RandomAccessFile raw=new java.io.RandomAccessFile(file,"rw")){raw.setLength(1);}
        try{PortableBackup.create(context,prefs);fail("Corrupt owned attachment accepted");}catch(Exception expected){}
        assertEquals(2,ledger.visible("hold33").length());
    }
    @Test public void providerCooldownSurvivesNewInstanceAndCredentialChange()throws Exception{
        assertTrue(KeyVault.save(prefs,1,"fixture-key"));ProviderBackoff a=new ProviderBackoff();long mono=1000,wall=1000000,rev=a.prepare(prefs,1,mono,wall);
        a.failed(prefs,1,rev,mono,wall,new Quotes.HttpError(429,3600000));
        ProviderBackoff b=new ProviderBackoff();b.prepare(prefs,1,2000,wall+1000);assertFalse(b.allowed(1,2000));assertTrue(b.allowed(1,3601000));
        b.prepare(prefs,2,2000,wall+1000);assertTrue(b.allowed(2,2000));
        // Clock rollback is bounded by the initial cooldown.
        ProviderBackoff c=new ProviderBackoff();c.prepare(prefs,1,2000,wall-50000);assertTrue(c.allowed(1,3602000));
        assertTrue(KeyVault.save(prefs,1,"replacement"));b.prepare(prefs,1,2000,wall+1000);assertTrue(b.allowed(1,2000));
        a.failed(prefs,1,rev,3000,wall+2000,new Quotes.HttpError(429,3600000));
        ProviderBackoff d=new ProviderBackoff();d.prepare(prefs,1,3000,wall+2000);assertTrue(d.allowed(1,3000));
    }
    @Test public void partialSaleConservesCostAndKeepsStableHoldingId()throws Exception{
        ledger.write("hold33",new JSONArray().put(holding(0).put("g",.3).put("cost",300.1).put("costOriginal61",60.1)));
        String id=ledger.visible("hold33").getJSONObject(0).getString("id119");
        LedgerActions.sell(ledger,id,.1,120,"RON",1,QuoteEngine.now());
        JSONObject left=ledger.visible("hold33").getJSONObject(0),sale=ledger.visible("sales38").getJSONObject(0);
        assertEquals(id,left.getString("id119"));assertEquals(.2,left.getDouble("g"),0);assertEquals(300.1,left.getDouble("cost")+sale.getDouble("cost"),1e-10);
        assertEquals(60.1,left.getDouble("costOriginal61")+sale.getDouble("costOriginal61"),1e-10);
        try{LedgerActions.sell(ledger,id,.3,100,"RON",1,QuoteEngine.now());fail("Oversale accepted");}catch(java.io.IOException expected){}
        assertEquals(1,ledger.visible("sales38").length());
    }
    @Test public void historySharesWriterAndRejectsClockRollback()throws Exception{
        ledger.write("hold33",new JSONArray().put(holding(0)));long now=1700000000000L;setQuotes(3100,now,now);
        assertTrue(PortfolioHistory.record(context,prefs,now));assertTrue(PortfolioHistory.record(context,prefs,now+1000));
        assertFalse(PortfolioHistory.record(context,prefs,now));assertEquals(1,ledger.visible("history37").length());
        assertEquals(now+1000,ledger.visible("history37").getJSONObject(0).getLong("time"));
    }
    @Test public void streamingBackupWritesAndVerifiesRealDestination()throws Exception{
        byte[] image=new byte[512*1024];new java.util.Random(37).nextBytes(image);
        String uri=AttachmentProvider.store(context,image,"image/png");
        ledger.write("hold33",new JSONArray().put(holding(0).put("photo45",uri)));
        JSONObject archive=PortableBackup.create(context,prefs);java.io.File output=new java.io.File(context.getCacheDir(),"fixture-1113.json");
        char[] password="fixture-only".toCharArray();
        try{
            String goalKey="goal1128:XPT";
            prefs.edit().putString(goalKey,Ledger.seal(goalKey,"88.5")).commit();
            PortableBackup.writeVerified(context,Uri.fromFile(output),archive,new char[0]);
            JSONObject plain=new JSONObject(new String(PortableBackup.read(new java.io.FileInputStream(output),PortableBackup.MAX_ARCHIVE_BYTES),java.nio.charset.StandardCharsets.UTF_8));
            assertFalse(plain.getJSONObject("settings").has("goals1129"));
            PortableBackup.writeVerified(context,Uri.fromFile(output),archive,password);
            prefs.edit().remove(goalKey).commit();
            JSONObject root=BackupCodec.decode(new JSONObject(new String(PortableBackup.read(new java.io.FileInputStream(output),PortableBackup.MAX_ARCHIVE_BYTES),java.nio.charset.StandardCharsets.UTF_8)),password);
            PortableBackup.restore(context,prefs,root);
            assertEquals("88.5",Ledger.open("goal1128:XPT",prefs.getString("goal1128:XPT","")));
            assertArrayEquals(image,AttachmentProvider.readVerified(context,Uri.parse(ledger.visible("hold33").getJSONObject(0).getString("photo45")),image.length));
        }finally{output.delete();java.util.Arrays.fill(password,'\0');}
    }

    @Test public void archiveParserStrictAndAuthenticated()throws Exception{
        JSONObject root=PortableBackup.create(context,prefs);char[] pw="fixture-password".toCharArray();
        byte[] encrypted=BackupCodec.encode(root,pw).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        JSONObject envelope=ArchiveReader.read(new java.io.ByteArrayInputStream(encrypted),encrypted.length);
        JSONObject decoded=BackupCodec.decode(envelope,pw,plain->ArchiveReader.read(new java.io.ByteArrayInputStream(plain),PortableBackup.MAX_ARCHIVE_BYTES));
        assertEquals(2,decoded.getInt("schema"));
        try{BackupCodec.decode(envelope,"wrong".toCharArray(),plain->ArchiveReader.read(new java.io.ByteArrayInputStream(plain),PortableBackup.MAX_ARCHIVE_BYTES));fail("Wrong password");}catch(javax.crypto.AEADBadTagException expected){}
        for(String json:new String[]{"{\"a\":1,\"a\":2}","{} {}","["+"[".repeat(65)+"0"+"]".repeat(66)}){
            try{ArchiveReader.read(new java.io.ByteArrayInputStream(json.getBytes(java.nio.charset.StandardCharsets.UTF_8)),1024);fail("Invalid archive");}catch(Exception expected){}
        }
        try{ArchiveReader.read(new java.io.ByteArrayInputStream(encrypted),10);fail("Limit");}catch(java.io.IOException expected){}
    }
    @Test public void partialRestoreRequiresConsentAndPreservesAbsentData()throws Exception{
        ledger.write("hold33",new JSONArray().put(holding(0)));
        ledger.write("sales38",new JSONArray().put(holding(1).put("sale",123).put("sold",1700000000000L)));
        JSONObject partial=new JSONObject().put("holdings",new JSONArray().put(holding(2))).put("alerts",new JSONArray());
        try{PortableBackup.restore(context,prefs,partial);fail("Implicit partial restore");}catch(java.io.IOException expected){}
        assertEquals(0,ledger.visible("hold33").getJSONObject(0).getInt("m"));
        PortableBackup.restore(context,prefs,partial,true);
        assertEquals(2,ledger.visible("hold33").getJSONObject(0).getInt("m"));
        assertEquals(1,ledger.visible("sales38").length());
    }
    @Test public void corruptAttachmentReportsPipeError()throws Exception{
        String ref=AttachmentProvider.store(context,new byte[]{1,2,3},"image/png");Uri uri=Uri.parse(ref);
        java.io.File file=new java.io.File(new java.io.File(context.getFilesDir(),AttachmentProvider.DIR),uri.getLastPathSegment());
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){out.write(0);}
        try(android.os.ParcelFileDescriptor fd=context.getContentResolver().openFileDescriptor(uri,"r")){
            assertNotNull(fd);
            java.io.FileInputStream input=new java.io.FileInputStream(fd.getFileDescriptor());
            assertEquals(-1,input.read());
            try{fd.checkError();fail("Corrupt attachment reported as success");}catch(java.io.IOException expected){}
        }
    }

    @Test public void largeCsvActuallyPersistsAndReadsThroughEncryptedLedger()throws Exception{
        StringBuilder csv=new StringBuilder(CsvPortfolio.HEADER).append('\n');for(int i=0;i<12001;i++)csv.append("XAU,1.1,999,1250.25\n");
        JSONArray imported=CsvPortfolio.parse(new java.io.ByteArrayInputStream(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)),QuoteEngine.METALS);
        LedgerActions.appendHoldings(ledger,imported);ledger.clearCache();JSONArray rows=ledger.visible("hold33");assertEquals(12001,rows.length());assertEquals(1250.25,rows.getJSONObject(12000).getDouble("cost"),0);
        assertNotEquals(rows.getJSONObject(0).getString("id119"),rows.getJSONObject(12000).getString("id119"));
    }

    @Test public void existingExternalDocumentStillOpensAboveBackupLimit()throws Exception{
        java.io.File file=new java.io.File(context.getCacheDir(),"legacy-view-fixture.pdf");
        try{try(java.io.RandomAccessFile out=new java.io.RandomAccessFile(file,"rw")){out.setLength(PortableBackup.MAX_BYTES+4096L);out.seek(0);out.write(37);}
            AttachmentProvider.verifyForView(context,Uri.fromFile(file));
        }finally{file.delete();}
    }

    private static long pss1115(){android.os.Debug.MemoryInfo info=new android.os.Debug.MemoryInfo();android.os.Debug.getMemoryInfo(info);return info.getTotalPss();}
    @Test public void oldLocalAttachmentFormatRemainsReadable()throws Exception{
        String id=java.util.UUID.randomUUID().toString();byte[] old={12,34,56,78};
        java.io.File dir=new java.io.File(context.getFilesDir(),AttachmentProvider.DIR);assertTrue(dir.isDirectory()||dir.mkdirs());
        String encrypted=Ledger.seal(AttachmentProvider.AAD+id,java.util.Base64.getEncoder().encodeToString(old));
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(dir,id))){out.write(encrypted.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
        assertTrue(context.getSharedPreferences(AttachmentProvider.META,0).edit().putString(id,"image/png").putLong(id+":size",old.length).commit());
        Uri uri=Uri.parse("content://"+context.getPackageName()+".attachments119/"+id);assertArrayEquals(old,AttachmentProvider.readVerified(context,uri,100));
        ledger.write("hold33",new JSONArray().put(holding(0).put("photo45",uri.toString())));JSONObject backup=PortableBackup.create(context,prefs);PortableBackup.restore(context,prefs,backup);
        assertArrayEquals(old,AttachmentProvider.readVerified(context,Uri.parse(ledger.visible("hold33").getJSONObject(0).getString("photo45")),100));
    }
    @Test public void largeEncryptedBackupAtAttachmentBudgetRoundTrips()throws Exception{
        long started=android.os.SystemClock.elapsedRealtime(),pssBefore=pss1115();
        String[] digest=new String[2];JSONArray records=new JSONArray();
        for(int i=0;i<2;i++){byte[] data=new byte[PortableBackup.MAX_BYTES/2];new java.util.Random(1115+i).nextBytes(data);digest[i]=PortableBackup.digest(data);
            String ref=AttachmentProvider.store(context,data,"application/pdf");java.util.Arrays.fill(data,(byte)0);records.put(holding(i).put("invoice45",ref));}
        ledger.write("hold33",records);
        java.io.File file=new java.io.File(context.getCacheDir(),"large-encrypted-fixture.json");char[] pw="large-synthetic-only".toCharArray();
        try{
            PortableBackup.writeVerified(context,Uri.fromFile(file),PortableBackup.create(context,prefs),pw);
            assertTrue(file.length()>32L*1024*1024);assertTrue(file.length()<=PortableBackup.MAX_ARCHIVE_BYTES);
            assertTrue(StreamingEnvelope.canonical(new java.io.FileInputStream(file)));
            JSONObject decoded=StreamingEnvelope.read(new java.io.FileInputStream(file),PortableBackup.MAX_ARCHIVE_BYTES,pw,plain->ArchiveReader.read(new java.io.ByteArrayInputStream(plain),PortableBackup.MAX_ARCHIVE_BYTES));
            PortableBackup.restore(context,prefs,decoded);
            JSONArray restored=ledger.visible("hold33");assertEquals(2,restored.length());
            for(int i=0;i<2;i++){byte[] bytes=AttachmentProvider.readVerified(context,Uri.parse(restored.getJSONObject(i).getString("invoice45")),PortableBackup.MAX_BYTES);assertEquals(digest[i],PortableBackup.digest(bytes));java.util.Arrays.fill(bytes,(byte)0);}
            android.util.Log.i("MetalPerf","backup_24MiB elapsed_ms="+(android.os.SystemClock.elapsedRealtime()-started)+" pss_before_kib="+pssBefore+" pss_after_kib="+pss1115()+" archive_bytes="+file.length());
        }finally{file.delete();java.util.Arrays.fill(pw,'\0');}
    }
    @Test public void batchAlertsPreserveHiddenLegacyRowsAndRecover()throws Exception{
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();if(android.os.Build.VERSION.SDK_INT>=33)inst.getUiAutomation().grantRuntimePermission(context.getPackageName(),"android.permission.POST_NOTIFICATIONS");
        android.app.NotificationManager nm=context.getSystemService(android.app.NotificationManager.class);nm.cancelAll();JSONArray rows=new JSONArray();
        for(int i=0;i<6;i++)rows.put(new JSONObject().put("m",i%4).put("v",1).put("unit47","USD").put("native50",true).put("on",true).put("above",true));
        rows.put(new JSONObject().put("m",4).put("v",100).put("on",false));ledger.restore(new JSONObject().put("alerts33",rows));setQuotes(3100,QuoteEngine.now());
        AlertEngine.evaluate(context,prefs);JSONArray all=ledger.read("alerts33");assertEquals(7,all.length());
        for(int i=0;i<6;i++){assertTrue(all.getJSONObject(i).optBoolean("fired"));assertFalse(all.getJSONObject(i).optBoolean("pending1112"));}
        AlertEngine.evaluate(context,prefs);assertEquals(7,ledger.read("alerts33").length());nm.cancelAll();
    }
    @Test public void accessibilityNavigationAndStateOnConfiguredDisplay()throws Exception{
        setQuotes(3100,QuoteEngine.now());android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitReady(inst,screen);inst.waitForIdleSync();
        try{inst.runOnMainSync(()->{
            android.view.View nav=screen.nav33;assertNotNull(nav);assertTrue(nav.isShown());assertEquals(4,screen.nav33.getChildCount());
            for(int i=0;i<4;i++){android.view.View item=screen.nav33.getChildAt(i);assertTrue(item.isFocusable());assertTrue(item.isClickable());assertNotNull(item.getContentDescription());assertTrue(item.getHeight()>=screen.dp(48));}
            assertEquals(0,screen.tab33);assertNotNull(screen.chartViews119[0].getContentDescription());
            screen.show33(2);assertTrue(screen.nav33.getChildAt(2).isSelected());screen.show33(3);assertTrue(screen.nav33.getChildAt(3).isSelected());screen.show33(0);
        });}finally{inst.runOnMainSync(screen::finish);inst.waitForIdleSync();}
    }
    @Test public void portfolioMetalTotalsRenderAllHoldingsAndSwitchCurrencies() throws Exception {
        JSONArray fixtures=new JSONArray();
        for(int n=0;n<36;n++)fixtures.put(holding(0).put("g",2).put("p",500));
        for(int m=1;m<4;m++)fixtures.put(holding(m).put("p",1000));
        ledger.restore(new JSONObject().put("hold33",fixtures));
        prefs.edit().putString("portfolio42","RON").putBoolean("bg47",false).putBoolean("auto44",false).commit();
        setQuotes(31.1034768,QuoteEngine.now());
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            waitReady(inst,screen);inst.waitForIdleSync();
            inst.runOnMainSync(()->screen.show33(1));
            String[] units={"RON","EUR","USD"};double[] rates={1,.2,1.0/4.5};
            for(int step=0;step<units.length;step++){
                final String unit=units[step];
                final double rate=rates[step];
                if(step!=0)inst.runOnMainSync(()->{
                    android.view.View button=screen.extra33.findViewWithTag("portfolio-currency-"+unit);
                    assertNotNull(button);assertTrue(button.performClick());
                });
                String expected=String.format(java.util.Locale.getDefault(),"%,.2f %s",162*rate,unit);
                boolean done=false;
                for(int n=0;n<150;n++){
                    java.util.concurrent.atomic.AtomicBoolean loaded=new java.util.concurrent.atomic.AtomicBoolean();
                    inst.runOnMainSync(()->{
                        android.view.View gold=screen.extra33.findViewWithTag("portfolio-metal-total-XAU");
                        loaded.set(gold!=null&&hasText(gold,expected));
                    });
                    if(loaded.get()){done=true;break;}android.os.SystemClock.sleep(100);
                }
                assertTrue("Gold total must include entries beyond the first page in "+unit,done);
                inst.runOnMainSync(()->{
                    android.view.View summary=screen.extra33.findViewWithTag("portfolio-summary-1116");
                    assertNotNull(summary);
                    android.view.View section=summary.findViewWithTag("portfolio-metal-totals-1116");
                    assertNotNull(section);
                    for(int m=0;m<Spot.codes.length;m++){
                        android.widget.ImageView badge=section.findViewWithTag("portfolio-metal-badge-1120-"+Spot.codes[m]);
                        assertNotNull(badge);assertEquals(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO,badge.getImportantForAccessibility());
                        assertMetalIcon1120(screen,m,badge.getDrawable());
                    }
                    assertTrue(summary.findViewWithTag("portfolio-currency-"+unit).isSelected());
                    android.view.View gold=section.findViewWithTag("portfolio-metal-total-XAU");
                    assertTrue(hasText(gold,Spot.grossWeight1116(72,java.util.Locale.getDefault())));
                    assertTrue(hasText(gold,String.format(java.util.Locale.getDefault(),"%.2f%%",162.0/297*100)));
                    for(int m=1;m<4;m++){
                        android.view.View metal=section.findViewWithTag("portfolio-metal-total-"+QuoteEngine.METALS[m]);
                        assertNotNull(metal);assertTrue(hasText(metal,String.format(java.util.Locale.getDefault(),"%,.2f %s",45*rate,unit)));
                        assertTrue(hasText(metal,Spot.grossWeight1116(10,java.util.Locale.getDefault())));
                    }
                    assertTrue(hasText(summary,String.format(java.util.Locale.getDefault(),"%,.2f %s",297*rate,unit)));
                    assertTrue(hasText(summary,String.format(java.util.Locale.getDefault(),"%,.2f %s",39*1250*rate,unit)));
                    assertTrue("Row remains inside scrollable summary",gold.getWidth()<=summary.getWidth());
                    assertTrue("Accessible row describes its total",gold.getContentDescription().toString().contains(expected));
                });
            }
            assertEquals(39,ledger.visible("hold33").length());
        }finally{inst.runOnMainSync(screen::finish);inst.waitForIdleSync();context.getSystemService(JobScheduler.class).cancelAll();}
    }
    @Test public void futuristicPortfolioChartsUseRealHistoryAndInteractiveMetals()throws Exception{
        long now=QuoteEngine.now(),day=86400000L;
        JSONArray holdings=new JSONArray().put(holding(0).put("g",20).put("p",1000))
          .put(holding(1).put("g",4).put("p",1000)).put(holding(3).put("g",1).put("p",1000));
        JSONArray history=new JSONArray();
        for(int n=0;n<40;n++)history.put(new JSONObject().put("time",now-(39-n)*day).put("value",5000+n*120).put("cost",3500+n*25));
        ledger.restore(new JSONObject().put("hold33",holdings).put("history37",history));
        prefs.edit().putString("portfolio42","RON").putBoolean("bg47",false).putBoolean("auto44",false).commit();
        setQuotes(3100,now);
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            waitReady(inst,screen);inst.waitForIdleSync();inst.runOnMainSync(()->screen.show33(1));
            waitCharts1117(inst,screen,"RON");
            boolean requireMotion="true".equals(InstrumentationRegistry.getArguments().getString("expect_animation"));
            boolean requireSaver="true".equals(InstrumentationRegistry.getArguments().getString("expect_power_saver"));
            java.util.concurrent.atomic.AtomicReference<PortfolioCharts.HistoryView> motionChart=new java.util.concurrent.atomic.AtomicReference<>();
            inst.runOnMainSync(()->{
                PortfolioCharts.HistoryView chart=(PortfolioCharts.HistoryView)screen.extra33.findViewWithTag("portfolio-history-1117");
                android.widget.ScrollView scroll=(android.widget.ScrollView)screen.extra33.getParent();
                int[] chartLocation=new int[2],scrollLocation=new int[2];chart.getLocationOnScreen(chartLocation);scroll.getLocationOnScreen(scrollLocation);
                scroll.scrollTo(0,Math.max(0,scroll.getScrollY()+chartLocation[1]-scrollLocation[1]-screen.dp(12)));
                android.graphics.Rect visible=new android.graphics.Rect();assertTrue("Chart exposed for animation QA",chart.getGlobalVisibleRect(visible));
                chart.replay();motionChart.set(chart);
                if(requireMotion){assertTrue("System motion enabled",android.animation.ValueAnimator.areAnimatorsEnabled());assertTrue("Visible chart must start finite animation",chart.isAnimatingForTest());}
                if(requireSaver){assertTrue(context.getSystemService(android.os.PowerManager.class).isPowerSaveMode());assertFalse("Power saver must suppress animation",chart.isAnimatingForTest());}
                if(!android.animation.ValueAnimator.areAnimatorsEnabled())assertFalse("System motion disabled",chart.isAnimatingForTest());
            });
            if(requireMotion){android.os.SystemClock.sleep(1700);inst.runOnMainSync(()->{assertFalse("Entrance must finish, not loop indefinitely",motionChart.get().isAnimatingForTest());assertEquals(1f,motionChart.get().progress,0);});}
            PortfolioViewData model=PortfolioViewData.load(ledger,prefs,"RON");
            java.util.concurrent.atomic.AtomicReference<android.graphics.Bitmap> screenshot=new java.util.concurrent.atomic.AtomicReference<>();
            inst.runOnMainSync(()->{
                PortfolioCharts.HistoryView chart=(PortfolioCharts.HistoryView)screen.extra33.findViewWithTag("portfolio-history-1117");
                PortfolioCharts.DonutView donut=(PortfolioCharts.DonutView)screen.extra33.findViewWithTag("portfolio-donut-1117");
                android.widget.Button period=(android.widget.Button)screen.extra33.findViewWithTag("portfolio-history-period-1117");
                assertTrue(chart.pointCount()>=30&&chart.pointCount()<=32);
                assertEquals(0,donut.selectedMetal());assertTrue(screen.extra33.findViewWithTag("portfolio-metal-total-XAU").isSelected());
                assertNotNull(period);assertEquals(screen.historyRangeLabels1117()[1],period.getText().toString());
                assertTrue(chart.getWidth()>0&&chart.getHeight()>0&&donut.getWidth()>0&&donut.ringRadius()>0);
                chart.finishMotion();donut.finishMotion();
                // Exact historical observation through actual touch events, never interpolation.
                tapChart1117(chart,chart.pointX(0),chart.pointY(0));
                assertEquals(0,chart.selectedIndex());assertEquals(model.historyRanges[1].times[0],chart.selectedTime());
                android.widget.TextView detail=(android.widget.TextView)screen.extra33.findViewWithTag("portfolio-history-detail-1117");
                assertTrue(detail.getText().toString().contains(PortfolioCharts.money(model.historyRanges[1].values[0],1,"RON")));
                chart.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null);assertEquals(1,chart.selectedIndex());
                screen.selectHistoryRange1117(3,period,chart,model);assertEquals(model.historyGraph.times.length,chart.pointCount());
                screen.selectHistoryRange1117(0,period,chart,model);assertEquals(model.historyRanges[0].times.length,chart.pointCount());
                screen.selectHistoryRange1117(1,period,chart,model);
                android.view.View silver=screen.extra33.findViewWithTag("portfolio-metal-total-XAG");assertTrue(silver.performClick());assertEquals(1,donut.selectedMetal());assertTrue(silver.isSelected());
                assertTrue(silver.performClick()); // Close the purity accordion; the chart selection is unchanged.
                // Tap a real segment in the donut's top-right quadrant (gold holds 80%).
                tapChart1117(donut,donut.centerX()+donut.ringRadius(),donut.centerY());assertEquals(0,donut.selectedMetal());
                donut.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null);assertEquals(1,donut.selectedMetal());
                donut.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null);assertEquals(3,donut.selectedMetal());
                assertNull(screen.extra33.findViewWithTag("portfolio-metal-total-XPD"));
                assertTrue(screen.extra33.findViewWithTag("portfolio-metal-total-XPT").isSelected());
                // Reduced motion and invisible-state behavior, and a real view-tree render for visual QA.
                chart.setMotionAllowed(false);chart.replay();assertFalse(chart.isAnimatingForTest());assertEquals(1f,chart.progress,0);
                donut.setMotionAllowed(false);donut.replay();assertFalse(donut.isAnimatingForTest());assertEquals(1f,donut.progress,0);
                android.view.View summary=screen.extra33.findViewWithTag("portfolio-summary-1116");
                android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(summary.getWidth(),summary.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                summary.draw(new android.graphics.Canvas(image));assertTrue("Donut labels must not overlap even with nonlinear font scaling",donut.centerLabelsFitForTest());screenshot.set(image);
                screen.extra33.findViewWithTag("portfolio-currency-EUR").performClick();
            });
            android.graphics.Bitmap image=screenshot.get();assertNotNull(image);
            try(java.io.OutputStream out=context.openFileOutput("portfolio-futuristic.png",Context.MODE_PRIVATE)){assertTrue(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out));}finally{image.recycle();}
            waitCharts1117(inst,screen,"EUR");
            inst.runOnMainSync(()->{
                PortfolioCharts.DonutView donut=(PortfolioCharts.DonutView)screen.extra33.findViewWithTag("portfolio-donut-1117");assertEquals(3,donut.selectedMetal());
                PortfolioCharts.HistoryView chart=(PortfolioCharts.HistoryView)screen.extra33.findViewWithTag("portfolio-history-1117");assertEquals("EUR",chart.displayUnit());
                chart.finishMotion();donut.finishMotion();screen.show33(0);assertFalse(chart.isAnimatingForTest());assertFalse(donut.isAnimatingForTest());
            });
            assertEquals(3,ledger.visible("hold33").length());assertTrue(ledger.visible("history37").length()>=40);
        }finally{inst.runOnMainSync(screen::finish);inst.waitForIdleSync();context.getSystemService(JobScheduler.class).cancelAll();}
    }
    @Test public void metalTapShowsExactPurityValuesAndPagesInSelectedCurrency()throws Exception{
        JSONArray fixtures=new JSONArray();long now=QuoteEngine.now();
        for(int i=0;i<36;i++)fixtures.put(holding(0).put("g",2).put("p",585));
        fixtures.put(holding(0).put("g",5).put("p",750));fixtures.put(holding(0).put("g",1).put("p",999.9));
        fixtures.put(holding(1).put("g",38).put("p",900));fixtures.put(holding(1).put("g",15).put("p",925));
        for(int i=0;i<12;i++)fixtures.put(holding(1).put("g",1).put("p",960+i));
        fixtures.put(holding(2).put("g",2).put("p",950));fixtures.put(holding(3).put("g",3).put("p",999.5));
        ledger.restore(new JSONObject().put("hold33",fixtures));
        prefs.edit().putString("portfolio42","RON").putBoolean("bg47",false).putBoolean("auto44",false).commit();
        setQuotes(31.1034768,now);
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            waitReady(inst,screen);inst.runOnMainSync(()->screen.show33(1));
            waitPanel1118(inst,screen,0,"portfolio-metal-total-XAU");
            inst.runOnMainSync(()->{
                android.view.View gold=screen.extra33.findViewWithTag("portfolio-metal-total-XAU");
                android.view.ViewGroup panel=screen.extra33.findViewWithTag("portfolio-purity-details-1119-XAU");
                assertEquals(android.view.View.GONE,panel.getVisibility());assertEquals(0,panel.getChildCount());
                assertTrue(gold.performClick());assertEquals(android.view.View.VISIBLE,panel.getVisibility());
                assertPurity1119(screen,"XAU",585,72,189.54,"RON");assertPurity1119(screen,"XAU",750,5,16.875,"RON");assertPurity1119(screen,"XAU",999.9,1,4.49955,"RON");
                assertTrue(hasText(panel,screen.purityLabel1119(0,585)));assertTrue(hasText(panel,screen.purityLabel1119(0,999.9)));
                assertEquals(0,((PortfolioCharts.DonutView)screen.extra33.findViewWithTag("portfolio-donut-1117")).selectedMetal());
            });
            inst.waitForIdleSync();java.util.concurrent.atomic.AtomicReference<android.graphics.Bitmap> shot=new java.util.concurrent.atomic.AtomicReference<>();
            inst.runOnMainSync(()->{
                screen.stopPortfolioMotion1117();android.view.View summary=screen.extra33.findViewWithTag("portfolio-summary-1116");
                for(String purity:new String[]{"585","750","999.9"}){
                    android.view.ViewGroup group=screen.extra33.findViewWithTag("portfolio-purity-1119-XAU-"+purity);
                    android.widget.ImageView badge=group.findViewWithTag("portfolio-purity-badge-1121");
                    assertEquals(screen.dp(26),badge.getWidth());assertEquals(screen.dp(26),badge.getHeight());
                    assertTrue("Badge remains inside group",badge.getLeft()>=0&&badge.getRight()<=group.getWidth());
                    assertTrue("Badge and labels do not overlap",badge.getRight()<=group.getChildAt(1).getLeft());
                }
                android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(summary.getWidth(),summary.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);summary.draw(new android.graphics.Canvas(image));shot.set(image);
                assertTrue(screen.extra33.findViewWithTag("portfolio-metal-total-XAG").performClick());
                assertEquals(android.view.View.GONE,screen.extra33.findViewWithTag("portfolio-purity-details-1119-XAU").getVisibility());
                assertEquals(1,((PortfolioCharts.DonutView)screen.extra33.findViewWithTag("portfolio-donut-1117")).selectedMetal());
                assertNull(screen.extra33.findViewWithTag("portfolio-purity-1119-XAG-900"));
                for(int purity=960;purity<972;purity++){
                    android.view.View group=screen.extra33.findViewWithTag("portfolio-purity-1119-XAG-"+purity);
                    assertNotNull(group);assertPurityBadge1121(screen,1,group);
                }
                assertTrue(screen.extra33.findViewWithTag("portfolio-purity-next-1119").performClick());
                assertPurity1119(screen,"XAG",925,15,62.4375,"RON");assertPurity1119(screen,"XAG",900,38,153.9,"RON");
                assertTrue(screen.extra33.findViewWithTag("portfolio-currency-EUR").performClick());
            });
            savePortfolioShot1118(shot.get(),"portfolio-purity-breakdown.png");
            for(int n=0;n<150;n++){
                java.util.concurrent.atomic.AtomicBoolean ready=new java.util.concurrent.atomic.AtomicBoolean();
                inst.runOnMainSync(()->{android.view.View v=screen.extra33.findViewWithTag("portfolio-purity-1119-XAG-900");ready.set(v!=null&&hasText(v,String.format(java.util.Locale.getDefault(),"%,.2f EUR",30.78)));});
                if(ready.get())break;android.os.SystemClock.sleep(100);
            }
            inst.runOnMainSync(()->{
                assertEquals(1,screen.expandedMetal1119);assertEquals(1,screen.purityPage1119);assertPurity1119(screen,"XAG",900,38,30.78,"EUR");
                assertTrue(screen.extra33.findViewWithTag("portfolio-metal-total-XPD").performClick());assertPurity1119(screen,"XPD",950,2,1.71,"EUR");
                assertTrue(screen.extra33.findViewWithTag("portfolio-metal-total-XPT").performClick());assertPurity1119(screen,"XPT",999.5,3,2.69865,"EUR");
                assertTrue(screen.extra33.findViewWithTag("portfolio-metal-total-XPT").performClick());assertEquals(-1,screen.expandedMetal1119);
                assertEquals(android.view.View.GONE,screen.extra33.findViewWithTag("portfolio-purity-details-1119-XPT").getVisibility());
            });
            assertEquals(54,ledger.visible("hold33").length());
        }finally{inst.runOnMainSync(screen::finish);inst.waitForIdleSync();context.getSystemService(JobScheduler.class).cancelAll();}
    }
    @Test public void quotePurityUsesOriginalMetalIconsAndKeepsCalculatorWorking()throws Exception{
        long now=QuoteEngine.now();setQuotes(31.1034768,now);
        SharedPreferences.Editor settings=prefs.edit().putBoolean("bg47",false).putBoolean("auto44",false);
        for(int m=0;m<Spot.codes.length;m++)settings.putBoolean("open58:"+m,true).putBoolean("calcOpen93:"+m,true);
        assertTrue(settings.commit());
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        java.util.concurrent.atomic.AtomicReference<android.app.AlertDialog> active=new java.util.concurrent.atomic.AtomicReference<>();
        try{
            waitReady(inst,screen);inst.waitForIdleSync();
            for(int m=0;m<Spot.codes.length;m++){
                final int metal=m;String code=Spot.codes[metal];String[] options=java.util.Arrays.copyOfRange(screen.purityNames32[metal],1,screen.purityNames32[metal].length);
                inst.runOnMainSync(()->{
                    android.widget.Button pick=screen.details81[metal].findViewWithTag("quote-purity-picker-1120-"+code);
                    assertNotNull(pick);assertTrue(pick.isShown());assertTrue(pick.hasOnClickListeners());
                    assertMetalIcon1120(screen,metal,pick.getCompoundDrawablesRelative()[0]);
                    assertEquals(options[0],pick.getText().toString());
                    screen.calcWeight83[metal].setText("10");
                    active.set(screen.purity86(metal,screen.calcPurity83[metal],pick,options));
                    android.view.View decor=active.get().getWindow().getDecorView();
                    android.widget.TextView heading=decor.findViewWithTag("quote-purity-heading-1120-"+code);
                    assertNotNull(heading);assertMetalIcon1120(screen,metal,heading.getCompoundDrawables()[1]);
                    for(int i=0;i<options.length;i++){
                        android.widget.LinearLayout option=decor.findViewWithTag("quote-purity-option-1120-"+code+"-"+i);
                        assertNotNull(option);assertEquals(i==0,option.isSelected());
                        assertTrue(hasText(option,options[i]));
                        assertMetalIcon1120(screen,metal,((android.widget.ImageView)option.getChildAt(0)).getDrawable());
                    }
                });
                inst.waitForIdleSync();
                java.util.concurrent.atomic.AtomicReference<android.graphics.Bitmap> shot=new java.util.concurrent.atomic.AtomicReference<>();
                inst.runOnMainSync(()->{
                    android.view.View decor=active.get().getWindow().getDecorView();
                    if(metal<2){
                        assertTrue(decor.getWidth()>0&&decor.getHeight()>0);
                        android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(decor.getWidth(),decor.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                        decor.draw(new android.graphics.Canvas(image));shot.set(image);
                    }
                    android.view.View last=decor.findViewWithTag("quote-purity-option-1120-"+code+"-"+(options.length-1));
                    assertTrue(last.performClick());assertFalse(active.get().isShowing());active.set(null);
                });
                if(shot.get()!=null)savePortfolioShot1118(shot.get(),"quote-purity-icons-"+code+".png");
                inst.waitForIdleSync();
                inst.runOnMainSync(()->{
                    android.widget.Button pick=screen.details81[metal].findViewWithTag("quote-purity-picker-1120-"+code);
                    assertEquals(options[options.length-1],pick.getText().toString());
                    assertEquals(options.length-1,screen.calcPurity83[metal].getSelectedItemPosition());
                    assertMetalIcon1120(screen,metal,pick.getCompoundDrawablesRelative()[0]);
                    double rate="EUR".equals(screen.currency)?.9:"USD".equals(screen.currency)?1:4.5;
                    String expected=String.format(java.util.Locale.getDefault(),"%.2f %s",10*rate*screen.purityValues32[metal][options.length]/1000,screen.currency);
                    assertEquals(expected,screen.calcResult83[metal].getText().toString());
                });
            }
        }finally{inst.runOnMainSync(()->{if(active.get()!=null)active.get().dismiss();screen.finish();});inst.waitForIdleSync();context.getSystemService(JobScheduler.class).cancelAll();}
    }
    private static void assertMetalIcon1120(Spot screen,int metal,android.graphics.drawable.Drawable actual){
        assertNotNull("Missing metal badge "+Spot.codes[metal],actual);
        android.graphics.Bitmap rendered=drawBadge1120(actual),expected=drawBadge1120(screen.badge77(metal));
        android.graphics.Bitmap other=drawBadge1120(screen.badge77((metal+1)%Spot.codes.length));
        try{assertTrue("Must reuse exact original badge for "+Spot.codes[metal],rendered.sameAs(expected));assertFalse("Metal badges must remain distinct",rendered.sameAs(other));}
        finally{rendered.recycle();expected.recycle();other.recycle();}
    }
    private static android.graphics.Bitmap drawBadge1120(android.graphics.drawable.Drawable drawable){
        android.graphics.Rect saved=new android.graphics.Rect(drawable.getBounds());
        android.graphics.Bitmap bmp=android.graphics.Bitmap.createBitmap(90,90,android.graphics.Bitmap.Config.ARGB_8888);
        try{drawable.setBounds(0,0,90,90);drawable.draw(new android.graphics.Canvas(bmp));}finally{drawable.setBounds(saved);}
        return bmp;
    }
    private void assertPurity1119(Spot screen,String metal,double purity,double grams,double amount,String unit){
        String key=MoneyMath.decimal(purity).stripTrailingZeros().toPlainString();android.view.View group=screen.extra33.findViewWithTag("portfolio-purity-1119-"+metal+"-"+key);
        assertNotNull("Fineness group "+metal+" "+key,group);assertTrue(hasText(group,Spot.grossWeight1116(grams,java.util.Locale.getDefault())));
        int index=java.util.Arrays.asList(Spot.codes).indexOf(metal);assertTrue(index>=0);
        assertTrue(hasText(group,screen.purityLabel1119(index,purity)));assertPurityBadge1121(screen,index,group);
        assertTrue("Expected amount for "+key+" "+unit,hasText(group,String.format(java.util.Locale.getDefault(),"%,.2f %s",amount,unit)));
    }
    private static void assertPurityBadge1121(Spot screen,int metal,android.view.View group){
        android.widget.ImageView badge=group.findViewWithTag("portfolio-purity-badge-1121");
        assertNotNull("Missing fineness-row badge for "+Spot.codes[metal],badge);
        assertEquals(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO,badge.getImportantForAccessibility());
        assertMetalIcon1120(screen,metal,badge.getDrawable());
    }
    @Test public void groupedPortfolioKeepsFiftyThreeHoldingsAndTheirActions() throws Exception{
        JSONArray fixtures=new JSONArray();long now=QuoteEngine.now();
        for(int n=0;n<53;n++)fixtures.put(holding(n%4).put("name",String.format(java.util.Locale.ROOT,"Fixture %02d",n+1)).put("date","2026-01-02"));
        ledger.restore(new JSONObject().put("hold33",fixtures));
        JSONArray original=ledger.visible("hold33");
        String firstId=original.getJSONObject(0).getString("id119"),lastId=original.getJSONObject(52).getString("id119");
        LedgerActions.sell(ledger,firstId,2,300,"RON",1,now);
        prefs.edit().putString("portfolio42","RON").putBoolean("bg47",false).putBoolean("auto44",false).commit();
        setQuotes(3100,now);
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            waitReady(inst,screen);inst.runOnMainSync(()->screen.show33(1));
            waitPanel1118(inst,screen,0,"portfolio-holdings-card-1118");
            java.util.concurrent.atomic.AtomicReference<android.graphics.Bitmap> overview=new java.util.concurrent.atomic.AtomicReference<>();
            inst.runOnMainSync(()->{
                android.view.View group=screen.extra33.findViewWithTag("portfolio-holdings-card-1118");
                assertTrue(hasText(group,screen.countPortfolio1118(53,false)));
                assertTrue(hasText(screen.extra33.findViewWithTag("portfolio-sales-card-1118"),screen.countPortfolio1118(1,true)));
                assertNotNull(screen.extra33.findViewWithTag("portfolio-summary-1116"));
                assertNull("Overview must not create even one individual holding",screen.extra33.findViewWithTag("portfolio-holding-1118:"+firstId));
                assertNull(screen.extra33.findViewWithTag("portfolio-holdings-list-1118"));
                assertNull(screen.extra33.findViewWithTag("portfolio-sale-1118:0"));
                ((android.widget.ScrollView)screen.extra33.getParent()).fullScroll(android.view.View.FOCUS_DOWN);screen.stopPortfolioMotion1117();
                android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(screen.extra33.getWidth(),screen.extra33.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                screen.extra33.draw(new android.graphics.Canvas(image));overview.set(image);
                assertTrue(group.findViewWithTag("portfolio-open-holdings-1118").performClick());
            });
            savePortfolioShot1118(overview.get(),"portfolio-grouped-overview.png");
            waitPanel1118(inst,screen,Spot.HOLDINGS_1118,"portfolio-holdings-list-1118");
            java.util.concurrent.atomic.AtomicReference<android.graphics.Bitmap> compact=new java.util.concurrent.atomic.AtomicReference<>();
            inst.runOnMainSync(()->{
                assertNull(screen.extra33.findViewWithTag("portfolio-summary-1116"));
                android.view.ViewGroup items=(android.view.ViewGroup)screen.extra33.findViewWithTag("portfolio-holdings-list-1118");
                assertEquals(35,items.getChildCount());
                assertNull(screen.extra33.findViewWithTag("portfolio-holding-1118:"+lastId));
                android.view.View row=screen.extra33.findViewWithTag("portfolio-holding-1118:"+firstId);
                android.view.View body=row.findViewWithTag("portfolio-holding-details-1118"),toggle=row.findViewWithTag("portfolio-holding-toggle-1118");
                assertEquals(android.view.View.GONE,body.getVisibility());assertEquals(0,((android.view.ViewGroup)body).getChildCount());
                assertTrue(hasText(row,screen.getString(R.string.portfolio_holding_quantity_1118,Spot.grossWeight1116(8,java.util.Locale.getDefault()),"999")));
                android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(screen.shell33.getWidth(),screen.shell33.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                screen.shell33.draw(new android.graphics.Canvas(image));compact.set(image);
                assertTrue(toggle.performClick());assertEquals(android.view.View.VISIBLE,body.getVisibility());
                for(String action:new String[]{"sell","edit","delete"})assertTrue(row.findViewWithTag("portfolio-holding-"+action+"-1118").isClickable());
                assertTrue(toggle.performClick());assertEquals(android.view.View.GONE,body.getVisibility());
                assertTrue(screen.extra33.findViewWithTag("portfolio-next-page-1118").performClick());
            });
            savePortfolioShot1118(compact.get(),"portfolio-grouped-holdings.png");
            waitPanel1118(inst,screen,Spot.HOLDINGS_1118,"portfolio-holdings-list-1118");
            inst.runOnMainSync(()->{
                android.view.ViewGroup items=(android.view.ViewGroup)screen.extra33.findViewWithTag("portfolio-holdings-list-1118");assertEquals(18,items.getChildCount());assertEquals(1,screen.holdingPage1111);
                android.view.View row=screen.extra33.findViewWithTag("portfolio-holding-1118:"+lastId);assertNotNull(row);
                assertNull(screen.extra33.findViewWithTag("portfolio-holding-1118:"+firstId));assertFalse(screen.extra33.findViewWithTag("portfolio-next-page-1118").isEnabled());
                assertTrue(row.findViewWithTag("portfolio-holding-toggle-1118").performClick());
                assertTrue(row.findViewWithTag("portfolio-holding-edit-1118").performClick());
            });
            // The real edit form remains reachable in the grouped page; cancel without changing the ledger.
            clickDialogText1118(inst,screen.tr36("Anulează","Cancel"));
            inst.waitForIdleSync();
            inst.runOnMainSync(()->{
                android.view.View row=screen.extra33.findViewWithTag("portfolio-holding-1118:"+lastId);assertNotNull(row);
                assertTrue(row.findViewWithTag("portfolio-holding-sell-1118").performClick());
            });
            clickDialogText1118(inst,screen.tr36("Anulează","Cancel"));
            inst.waitForIdleSync();
            inst.runOnMainSync(()->{
                android.view.View row=screen.extra33.findViewWithTag("portfolio-holding-1118:"+lastId);assertNotNull(row);
                assertTrue(row.findViewWithTag("portfolio-holding-delete-1118").performClick());
            });
            clickDialogText1118(inst,screen.tr36("Șterge","Delete"));
            for(int i=0;i<100&&ledger.visible("hold33").length()!=52;i++)android.os.SystemClock.sleep(100);
            assertEquals(52,ledger.visible("hold33").length());
            waitPanel1118(inst,screen,Spot.HOLDINGS_1118,"portfolio-holdings-list-1118");
            // Refresh stays on the dedicated page and uses the updated ledger, not the old snapshot.
            for(int n=0;n<100;n++){
                java.util.concurrent.atomic.AtomicBoolean ready=new java.util.concurrent.atomic.AtomicBoolean();
                inst.runOnMainSync(()->{android.view.ViewGroup list=(android.view.ViewGroup)screen.extra33.findViewWithTag("portfolio-holdings-list-1118");ready.set(list!=null&&list.getChildCount()==17);});
                if(ready.get())break;android.os.SystemClock.sleep(100);
            }
            inst.runOnMainSync(()->{
                assertEquals(17,((android.view.ViewGroup)screen.extra33.findViewWithTag("portfolio-holdings-list-1118")).getChildCount());
                assertNull(screen.extra33.findViewWithTag("portfolio-holding-1118:"+lastId));
                assertTrue(screen.extra33.findViewWithTag("portfolio-back-1118").performClick());
            });
            waitPanel1118(inst,screen,0,"portfolio-holdings-card-1118");
            inst.runOnMainSync(()->{
                assertTrue(hasText(screen.extra33.findViewWithTag("portfolio-holdings-card-1118"),screen.countPortfolio1118(52,false)));
                assertTrue(screen.extra33.findViewWithTag("portfolio-open-sales-1118").performClick());
            });
            waitPanel1118(inst,screen,Spot.SALES_1118,"portfolio-sale-1118:0");
            inst.runOnMainSync(()->{assertNull(screen.extra33.findViewWithTag("portfolio-holdings-list-1118"));assertNotNull(screen.extra33.findViewWithTag("portfolio-sale-1118:0"));});
            inst.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            waitPanel1118(inst,screen,0,"portfolio-holdings-card-1118");
            assertEquals(1,ledger.visible("sales38").length());
        }finally{inst.runOnMainSync(screen::finish);inst.waitForIdleSync();context.getSystemService(JobScheduler.class).cancelAll();}
    }
    private void waitPanel1118(android.app.Instrumentation inst,Spot screen,int panel,String tag)throws Exception{
        for(int n=0;n<150;n++){
            java.util.concurrent.atomic.AtomicBoolean loaded=new java.util.concurrent.atomic.AtomicBoolean();
            inst.runOnMainSync(()->{if(screen.extra33!=null&&screen.portfolioPanel1118==panel&&screen.renderedPortfolioPanel1118==panel){android.view.View v=screen.extra33.findViewWithTag(tag);loaded.set(v!=null&&v.getWidth()>0);}});
            if(loaded.get()){inst.waitForIdleSync();return;}android.os.SystemClock.sleep(100);
        }fail("Portfolio panel did not render: "+tag);
    }
    private void clickDialogText1118(android.app.Instrumentation inst,String text)throws Exception{
        for(int i=0;i<75;i++){
            android.view.accessibility.AccessibilityNodeInfo root=inst.getUiAutomation().getRootInActiveWindow();
            if(root!=null){for(android.view.accessibility.AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText(text)){
                if(node.getText()!=null&&text.equalsIgnoreCase(node.getText().toString())&&node.isClickable()&&node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)){inst.waitForIdleSync();return;}
            }}
            android.os.SystemClock.sleep(100);
        }fail("Dialog action not found: "+text);
    }
    private void savePortfolioShot1118(android.graphics.Bitmap bitmap,String filename)throws Exception{
        assertNotNull(bitmap);try(java.io.OutputStream out=context.openFileOutput(filename,Context.MODE_PRIVATE)){assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out));}finally{bitmap.recycle();}
    }
    private void waitCharts1117(android.app.Instrumentation inst,Spot screen,String unit)throws Exception{
        for(int n=0;n<150;n++){
            java.util.concurrent.atomic.AtomicBoolean loaded=new java.util.concurrent.atomic.AtomicBoolean();
            inst.runOnMainSync(()->{
                if(screen.extra33==null)return;android.view.View v=screen.extra33.findViewWithTag("portfolio-history-1117");
                loaded.set(v instanceof PortfolioCharts.HistoryView&&unit.equals(((PortfolioCharts.HistoryView)v).displayUnit())&&v.getWidth()>0&&screen.extra33.findViewWithTag("portfolio-donut-1117")!=null);
            });
            if(loaded.get()){inst.waitForIdleSync();return;}android.os.SystemClock.sleep(100);
        }fail("Portfolio charts did not render in "+unit);
    }
    private static void tapChart1117(android.view.View view,float x,float y){
        long at=android.os.SystemClock.uptimeMillis();android.view.MotionEvent d=android.view.MotionEvent.obtain(at,at,android.view.MotionEvent.ACTION_DOWN,x,y,0);
        android.view.MotionEvent u=android.view.MotionEvent.obtain(at,at+30,android.view.MotionEvent.ACTION_UP,x,y,0);
        try{assertTrue(view.onTouchEvent(d));assertTrue(view.onTouchEvent(u));}finally{d.recycle();u.recycle();}
    }

    @Test public void extendedBackupRestoresBeyondJsonAttachmentBudgetAndRejectsTamper()throws Exception{
        byte[] bytes=new byte[13*1024*1024];String[] digests=new String[2];JSONArray holdings=new JSONArray();
        for(int i=0;i<2;i++){new java.util.Random(1122+i).nextBytes(bytes);digests[i]=PortableBackup.digest(bytes);String ref=AttachmentProvider.store(context,bytes,"image/png");holdings.put(holding(i).put("photo45",ref));}
        java.util.Arrays.fill(bytes,(byte)0);ledger.write("hold33",holdings);
        java.io.File file=new java.io.File(context.getCacheDir(),"extended-fixture.mpbackup");Uri uri=Uri.fromFile(file);char[] password="test-extended-only".toCharArray();
        try{
            try{PortableBackup.create(context,prefs);fail("JSON unexpectedly accepted >24 MiB");}catch(java.io.IOException expected){}
            ExtendedBackup1122.write(context,prefs,uri,password);
            assertTrue(ExtendedBackup1122.matches(new java.io.FileInputStream(file)));assertTrue(file.length()>24*1024*1024);
            ExtendedBackup1122.Preview preview=ExtendedBackup1122.preview(context,uri,password);assertEquals(2,preview.docs.length());
            try{ExtendedBackup1122.preview(context,uri,"wrong-password".toCharArray());fail("Wrong password accepted");}catch(Exception expected){}
            ledger.write("hold33",new JSONArray().put(holding(2)));
            // Corrupt authenticated end marker. Original ledger must not change.
            int original;try(java.io.RandomAccessFile f=new java.io.RandomAccessFile(file,"rw")){f.seek(f.length()-1);original=f.read();f.seek(f.length()-1);f.write(original^1);}
            try{ExtendedBackup1122.restore(context,prefs,uri,password,preview.fingerprint);fail("Corrupt extended backup accepted");}catch(Exception expected){}
            assertEquals(1,ledger.visible("hold33").length());assertEquals(2,ledger.visible("hold33").getJSONObject(0).getInt("m"));
            try(java.io.RandomAccessFile f=new java.io.RandomAccessFile(file,"rw")){f.seek(f.length()-1);f.write(original);}
            ExtendedBackup1122.restore(context,prefs,uri,password,preview.fingerprint);
            JSONArray restored=ledger.visible("hold33");assertEquals(2,restored.length());
            for(int i=0;i<2;i++){byte[] verified=AttachmentProvider.readVerified(context,Uri.parse(restored.getJSONObject(i).getString("photo45")),PortableBackup.MAX_BYTES);assertEquals(digests[i],PortableBackup.digest(verified));java.util.Arrays.fill(verified,(byte)0);}
        }finally{file.delete();java.util.Arrays.fill(password,'\0');}
    }
    @Test public void starsAtomicAppendDuplicateAndConflict()throws Exception{
        StarsCsv1122.Result incoming=new StarsCsv1122.Result("EUR");
        incoming.holdings.put(holding(1).put("stars1122","purchase:1").put("starsFingerprint1122","fixture-H").put("costUnit61","EUR"));
        incoming.sales.put(holding(1).put("sale",2500).put("sold",QuoteEngine.now()).put("stars1122","allocation:1").put("starsFingerprint1122","fixture-S").put("costUnit61","EUR"));
        LedgerActions.ImportPlan preview=LedgerActions.importPlan(ledger,incoming,false);assertEquals(1,preview.addedHoldings);assertEquals(1,preview.addedSales);assertEquals(0,ledger.visible("hold33").length());
        LedgerActions.importPlan(ledger,incoming,true);
        assertEquals(1,ledger.visible("hold33").length());assertEquals(1,ledger.visible("sales38").length());
        assertEquals(2,LedgerActions.importPlan(ledger,incoming,true).duplicates);
        incoming.holdings.getJSONObject(0).put("starsFingerprint1122","different");
        try{LedgerActions.importPlan(ledger,incoming,true);fail("Conflicting record accepted");}catch(java.io.IOException expected){}
        assertEquals(1,ledger.visible("hold33").length());assertEquals(1,ledger.visible("sales38").length());
    }
    @Test public void portfolioLiquidationRecordsZeroAndDetailScopesHistory()throws Exception{
        long now=QuoteEngine.now();setQuotes(31.1034768,now);ledger.write("hold33",new JSONArray().put(holding(0)));
        assertTrue(PortfolioHistory.record(context,prefs,now));
        String id=ledger.visible("hold33").getJSONObject(0).getString("id119");double grams=ledger.visible("hold33").getJSONObject(0).getDouble("g");
        android.os.SystemClock.sleep(10);LedgerActions.sell(ledger,id,grams,20,"RON",1,QuoteEngine.now());
        JSONArray history=ledger.visible("history37");assertTrue(history.length()>=2);assertEquals(0,history.getJSONObject(history.length()-1).getDouble("value"),0);assertEquals(0,history.getJSONObject(history.length()-1).getDouble("cost"),0);
        PortfolioViewData detail=PortfolioViewData.load(ledger,prefs,"RON",2,0,"");assertEquals(1,detail.sales.length());assertEquals(0,detail.holdings.length());assertEquals(0,detail.historyGraph.times.length);
    }
    @Test public void fullCsvRoundTripAndIdempotentImport()throws Exception{
        String ref=AttachmentProvider.store(context,new byte[]{1,2,3},"image/png");
        ledger.write("hold33",new JSONArray().put(holding(0).put("name","=example, \nmultiline").put("date","2025-03-03").put("photo45",ref)));
        ledger.write("sales38",new JSONArray().put(holding(1).put("sale",1500).put("sold",QuoteEngine.now()).put("date","2025-04-04")));
        JSONArray[] records=LedgerActions.reportSnapshot(ledger);
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();CsvFull1123.write(records[0],records[1],out);
        String csv=out.toString("UTF-8");assertFalse(csv.contains(ref));assertTrue(csv.contains("'=example"));
        StarsCsv1122.Document doc=StarsCsv1122.parse(new java.io.ByteArrayInputStream(out.toByteArray()));assertTrue(doc.fullNative);
        StarsCsv1122.Result incoming=StarsCsv1122.convert(doc,"RON",(day,u)->{throw new AssertionError();});
        assertEquals(2,LedgerActions.importPlan(ledger,incoming,false).duplicates);
        ledger.write("hold33",new JSONArray());ledger.write("sales38",new JSONArray());
        LedgerActions.importPlan(ledger,incoming,true);
        assertEquals(1,ledger.visible("hold33").length());assertEquals(1,ledger.visible("sales38").length());
        assertEquals("=example, \nmultiline",ledger.visible("hold33").getJSONObject(0).getString("name"));assertEquals(2,LedgerActions.importPlan(ledger,incoming,true).duplicates);
    }
    @Test public void offlineTransactionEventsAreDurableAndPortable()throws Exception{
        LedgerActions.edit(ledger,"hold33","",holding(0));
        JSONArray events=ledger.read(Ledger.EVENTS1123);assertEquals(1,events.length());JSONObject event=events.getJSONObject(0);
        assertEquals(1250,event.getDouble("cost"),0);assertFalse(event.has("value"));assertFalse(event.getBoolean("valuationKnown"));
        assertEquals(0,ledger.visible("history37").length());
        assertEquals(1,PortfolioViewData.load(ledger,prefs,"RON").offlineEvents.length());
        assertEquals(0,PortfolioViewData.load(ledger,prefs,"RON",1,-1,"").offlineEvents.length());
        JSONObject backup=PortableBackup.create(context,prefs);ledger.write(Ledger.EVENTS1123,new JSONArray());PortableBackup.restore(context,prefs,backup);
        assertEquals(1,ledger.read(Ledger.EVENTS1123).length());
        // A failure in the offline-event insert must also roll back the holding change.
        SQLiteDatabase db=ledger.getWritableDatabase();db.execSQL("CREATE TRIGGER reject_event BEFORE INSERT ON state WHEN NEW.name='offlineEvents1123' BEGIN SELECT RAISE(FAIL,'fixture failure'); END");
        try{LedgerActions.edit(ledger,"hold33","",holding(1));fail("Non-atomic offline mutation");}catch(IllegalStateException expected){}finally{db.execSQL("DROP TRIGGER reject_event");}
        assertEquals(1,ledger.visible("hold33").length());assertEquals(1,ledger.read(Ledger.EVENTS1123).length());
    }
    @Test public void extendedBackupAtExact256MiBAndOverLimit()throws Exception{
        final int mib=1024*1024;JSONArray holdings=new JSONArray();java.util.List<String> refs=new java.util.ArrayList<>(),digests=new java.util.ArrayList<>();
        char[] password="test-256MiB-boundary".toCharArray();java.io.File file=new java.io.File(context.getCacheDir(),"extended-256-fixture.mpbackup");Uri uri=Uri.fromFile(file);
        try{
            int total=0;for(int n=0;total<ExtendedBackup1122.MAX_TOTAL;n++){
                int length=Math.min(24*mib,ExtendedBackup1122.MAX_TOTAL-total);byte[] bytes=new byte[length];new java.util.Random(112300+n).nextBytes(bytes);
                digests.add(PortableBackup.digest(bytes));String ref=AttachmentProvider.store(context,bytes,"application/octet-stream");refs.add(ref);java.util.Arrays.fill(bytes,(byte)0);
                holdings.put(holding(n%4).put("photo45",ref));total+=length;
            }
            assertEquals(256*mib,total);ledger.write("hold33",holdings);
            String extra=AttachmentProvider.store(context,new byte[]{1},"application/octet-stream");holdings.put(holding(0).put("photo45",extra));ledger.write("hold33",holdings);
            try(java.io.FileOutputStream sentinel=new java.io.FileOutputStream(file)){sentinel.write(42);}
            try{ExtendedBackup1122.write(context,prefs,uri,password);fail("Over-limit archive accepted");}catch(java.io.IOException expected){}
            assertEquals(1,file.length());try(java.io.FileInputStream input=new java.io.FileInputStream(file)){assertEquals(42,input.read());}
            holdings.remove(holdings.length()-1);ledger.write("hold33",holdings);AttachmentProvider.discardStaged(context,extra);
            ExtendedBackup1122.write(context,prefs,uri,password);
            assertTrue(file.length()>256L*mib);ExtendedBackup1122.Preview preview=ExtendedBackup1122.preview(context,uri,password);assertEquals(refs.size(),preview.docs.length());
            ledger.write("hold33",new JSONArray());for(String ref:refs)AttachmentProvider.discardStaged(context,ref);
            ExtendedBackup1122.restore(context,prefs,uri,password,preview.fingerprint);
            JSONArray restored=ledger.visible("hold33");assertEquals(refs.size(),restored.length());
            for(int i=0;i<restored.length();i++){byte[] data=AttachmentProvider.readVerified(context,Uri.parse(restored.getJSONObject(i).getString("photo45")),PortableBackup.MAX_BYTES);assertEquals(digests.get(i),PortableBackup.digest(data));java.util.Arrays.fill(data,(byte)0);}
        }finally{file.delete();java.util.Arrays.fill(password,'\0');}
    }
    @Test public void dailyReferenceSourceIsThrottled()throws Exception{
        long now=QuoteEngine.now();assertTrue(QuoteEngine.reserveDaily1123(prefs,now));assertFalse(QuoteEngine.reserveDaily1123(prefs,now+QuoteEngine.HOUR));assertTrue(QuoteEngine.reserveDaily1123(prefs,now+24*QuoteEngine.HOUR));
    }
    @Test public void apiDiagnosticCredentialRevisionAndProbePreservePrice()throws Exception{
        long now=QuoteEngine.now();
        JSONObject active=new JSONObject();for(String code:QuoteEngine.METALS)active.put(code,new JSONObject().put("source",1).put("usd",1000).put("market",now).put("fetched",now));
        QuoteEngine.merge(prefs,new JSONObject().put("metals",active));
        assertTrue(KeyVault.save(prefs,0,"synthetic-diagnostic-key"));long rev=ProviderBackoff.revision(prefs,0);
        JSONObject observed=new JSONObject().put("XAU",new JSONObject().put("source",0).put("usd",1200).put("market",now).put("fetched",now));
        JSONObject response=ProviderDiagnostics1124.outcome(rev,now,true,200,observed,"NONE").put("probe",true);
        QuoteEngine.merge(prefs,new JSONObject().put(ProviderDiagnostics1124.UPDATES,new JSONObject().put("0",response)));
        JSONObject root=QuoteEngine.read(prefs);assertEquals("VALID",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.attempt(root,0,rev)));assertEquals(1000,QuoteEngine.entry(prefs,"XAU").getDouble("usd"),0);
        assertEquals(1200,ProviderDiagnostics1124.quote(root,0,"XAU").getDouble("usd"),0);assertFalse(root.toString().contains("synthetic-diagnostic-key"));
        assertTrue(KeyVault.save(prefs,0,"different-synthetic-key"));assertEquals("UNVERIFIED",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.attempt(QuoteEngine.read(prefs),0,ProviderBackoff.revision(prefs,0))));
        // In-flight observation made with the previous credential cannot restore its validation.
        QuoteEngine.merge(prefs,new JSONObject().put(ProviderDiagnostics1124.UPDATES,new JSONObject().put("0",response)));
        assertEquals("UNVERIFIED",ProviderDiagnostics1124.keyState(0,true,ProviderDiagnostics1124.attempt(QuoteEngine.read(prefs),0,ProviderBackoff.revision(prefs,0))));
        assertFalse(PortableBackup.create(context,prefs).toString().contains("synthetic"));
        assertTrue(KeyVault.save(prefs,0,""));RefreshCoordinator.probe1124(prefs,new int[]{0},true);
        assertEquals("KEY",ProviderDiagnostics1124.decision(QuoteEngine.read(prefs),0,ProviderBackoff.revision(prefs,0)).getString("reason"));
        assertEquals(1000,QuoteEngine.entry(prefs,"XAU").getDouble("usd"),0);

    }
    @Test public void apiDiagnosticCardAndComparisonRender()throws Exception{
        long now=QuoteEngine.now();JSONObject active=new JSONObject(),selected=new JSONObject();
        for(String code:QuoteEngine.METALS){
            active.put(code,new JSONObject().put("source",1).put("usd",1000).put("market",now).put("fetched",now));
            selected.put(code,new JSONObject().put("source",0).put("usd",1001).put("market",now-1000).put("fetched",now));
        }
        // Public source at launch; the credentialed fixture is displayed locally, never sent to a provider.
        prefs.edit().putInt("provider",1).putBoolean("auto44",false).apply();
        QuoteEngine.merge(prefs,new JSONObject().put("metals",active).put("fx",new JSONObject().put("RON",4.5).put("EUR",.9).put("market",now).put("fetched",now)));
        QuoteEngine.merge(prefs,new JSONObject().put(ProviderDiagnostics1124.UPDATES,new JSONObject().put("0",ProviderDiagnostics1124.outcome(0,now,true,123,selected,"NONE"))));
        android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Spot screen=(Spot)inst.startActivitySync(new Intent(context,Spot.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            waitReady(inst,screen);inst.runOnMainSync(()->{screen.provider=0;screen.keys[0]="synthetic-not-persisted";screen.show33(3);});inst.waitForIdleSync();
            java.util.concurrent.atomic.AtomicReference<android.graphics.Bitmap> shot=new java.util.concurrent.atomic.AtomicReference<>();
            inst.runOnMainSync(()->{
                android.view.View panel=screen.extra33.findViewWithTag("api-diagnostic-1124");assertNotNull(panel);assertTrue(hasText(panel,"Diagnostic API","API diagnostics"));
                assertTrue(hasText(panel,"Validă","Valid"));assertTrue(hasText(panel,"123 ms"));
                for(String code:QuoteEngine.METALS){android.widget.TextView source=panel.findViewWithTag("api-effective-1124-"+code);assertNotNull(source);assertEquals("Gold API",source.getText().toString());}
                assertTrue(hasText(panel,"Cotația sursei selectate este mai veche","Selected quote is older"));assertTrue(hasText(panel,"Recepționat","Received"));
                assertNotNull(panel.findViewWithTag("api-test-1124"));assertNotNull(panel.findViewWithTag("api-compare-1124"));
                android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(panel.getWidth(),panel.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);panel.draw(new android.graphics.Canvas(image));shot.set(image);
                screen.showApiComparison1124(0);assertNotNull(screen.apiComparison1124);assertTrue(screen.apiComparison1124.isShowing());
                assertTrue(hasText(screen.apiComparison1124.getWindow().getDecorView(),"MetalpriceAPI · Selectată","MetalpriceAPI · Selected"));
                screen.apiComparison1124.dismiss();
                screen.keys[0]="";screen.renderApiDiagnostics1124();
                assertTrue(hasText(panel,"Lipsește","Missing"));screen.provider=1; // keep the actual persisted source unchanged
            });
            savePortfolioShot1118(shot.get(),"api-diagnostic-1124.png");
        }finally{inst.runOnMainSync(screen::finish);inst.waitForIdleSync();}
    }
    @Test public void verifiedBackupAndSchedule1128()throws Exception{
        android.app.job.JobScheduler scheduler=context.getSystemService(android.app.job.JobScheduler.class);
        Backup1128.disable(context,prefs);
        java.io.File file=new java.io.File(context.getCacheDir(),"scheduled1128.mpbackup");
        char[] password="test-1128-long-password".toCharArray();
        try{
            assertTrue(Backup1128.schedule(context));
            android.app.job.JobInfo info=scheduler.getPendingJob(Backup1128.JOB);
            assertNotNull(info);assertTrue(info.isPersisted());assertEquals(Backup1128.DAY,info.getIntervalMillis());
            assertTrue(info.isRequireBatteryNotLow());assertTrue(info.isRequireStorageNotLow());
            ledger.write("hold33",new JSONArray().put(holding(0)));
            Uri uri=Uri.fromFile(file);
            Backup1128.export(context,prefs,uri,password);
            assertTrue(prefs.getLong("backupVerified1128",0)>0);
            assertEquals(1,ExtendedBackup1122.preview(context,uri,password).root.getJSONArray("hold33").length());
            Backup1128.verifyLedger(context);
        }finally{
            Backup1128.disable(context,prefs);java.util.Arrays.fill(password,(char)0);
            if(file.exists())assertTrue(file.delete());
        }
        assertNull(scheduler.getPendingJob(Backup1128.JOB));assertFalse(prefs.contains(Backup1128.CONFIG));
    }
    @Test public void repeatPauseAndNotificationHistory1128()throws Exception{
        if(android.os.Build.VERSION.SDK_INT>=33)InstrumentationRegistry.getInstrumentation().getUiAutomation()
            .grantRuntimePermission(context.getPackageName(),"android.permission.POST_NOTIFICATIONS");
        android.app.NotificationManager nm=context.getSystemService(android.app.NotificationManager.class);
        nm.cancelAll();
        try{
            long now=QuoteEngine.now();
            setQuotes(3100,now);
            JSONObject alert=new JSONObject().put("m",0).put("v",50).put("unit47","USD").put("native50",true)
                .put("on",true).put("above",true).put("fired",true).put("sent1128",now-20*60000L);
            ledger.write("alerts33",new JSONArray().put(alert));
            prefs.edit().putInt("repeat1128",15).putInt("cooldown1128",30).apply();
            AlertEngine.evaluate(context,prefs);assertEquals(0,Observations1128.history(prefs).length());
            prefs.edit().putInt("cooldown1128",15).apply();
            AlertEngine.evaluate(context,prefs);AlertEngine.evaluate(context,prefs);
            assertEquals(1,Observations1128.history(prefs).length());
            assertTrue(ledger.visible("alerts33").getJSONObject(0).getLong("sent1128")>=now);
            Observations1128.record(prefs);Observations1128.record(prefs);
            JSONObject days=new JSONObject(prefs.getString(Observations1128.name("XAU","USD"),"{}"));
            assertEquals(1,days.getJSONObject(String.valueOf(Observations1128.day(now))).getInt("n"));
        }finally{nm.cancelAll();}
    }

    private void seedScale1130(int count)throws Exception{
        JSONArray rows=new JSONArray();
        for(int i=0;i<count;i++)rows.put(new JSONObject().put("id119","lot"+i).put("m",i%4).put("g",1).put("p",750).put("cost",50));
        ledger.restore(new JSONObject().put("hold33",rows));
    }
    private void readScale1130(int count){
        ledger.close();
        long start=android.os.SystemClock.elapsedRealtime();
        JSONArray rows=ledger.visible("hold33");
        assertEquals(count,rows.length());
        PortfolioMetrics metrics=PortfolioMetrics.compute(rows,new double[]{100,100,100,100},new boolean[]{true,true,true,true});
        assertEquals(count*75d,metrics.value,0);
        assertEquals(count*50d,metrics.cost,0);
        android.util.Log.i("MetalPerf",count+" encrypted lots read and valued in "+(android.os.SystemClock.elapsedRealtime()-start)+" ms");
    }
    @Test public void scaleEncrypted1130()throws Exception{
        for(int count:new int[]{50000,100000}){seedScale1130(count);readScale1130(count);}
    }
}
