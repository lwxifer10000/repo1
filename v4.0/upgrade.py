from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 30; versionName '3.9'","versionCode 31; versionName '4.0'"))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace('void nav38(boolean show){','void nav38(boolean show){if(tab33==3&&!show)return;')
t=t.replace('nav33.setBackground(bar);','nav33.setBackground(bar);nav33.setElevation(0);nav33.setTranslationZ(0);nav33.setStateListAnimator(null);')
t=t.replace('navParams.setMargins(dp(10),dp(6),dp(10),dp(10));','navParams.setMargins(dp(10),0,dp(10),0);')
t=t.replace('if(tab==1){button33(extra33,tr36("Export CSV","Export CSV"),()->export36(true));button33(extra33,tr36("Backup local","Local backup"),()->export36(false));button33(extra33,tr36("Restaurare","Restore"),()->restore36());}','')
a=t.find('if(tab==1){sales38();')
if a>=0:
 b=t.index('if(tab==2)',a)
 t=t[:a]+'if(tab==1)sales38();'+t[b:]
t=t.replace('label33(security,tr36("Securitate","Security"),19,0xFFEAC875);','''label33(security,tr36("Securitate","Security"),19,0xFFEAC875);android.widget.Switch lock=new android.widget.Switch(this);lock.setText(tr36("Autentificare biometrică sau PIN","Biometric or PIN authentication"));lock.setChecked(prefs.getBoolean("lock40",false));security.addView(lock);lock.setOnCheckedChangeListener((b,on)->{if(changing40)return;authenticate40(()->{prefs.edit().putBoolean("lock40",on).apply();},()->{changing40=true;lock.setChecked(!on);changing40=false;});});''')
t=t.replace('Metal Prices 3.9 · GPL-3.0','Metal Prices 4.0 · GPL-3.0')
t=t.replace('    int miniPeriod=7;', ''' boolean changing40=false,authenticating40=false;
 android.view.View shield40;
 void authenticate40(Runnable ok,Runnable fail){if(authenticating40)return;android.app.KeyguardManager km=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);if(km==null||!km.isDeviceSecure()||android.os.Build.VERSION.SDK_INT<30){android.widget.Toast.makeText(this,tr36("Configurează un PIN de sistem pe Android 11 sau mai nou","Set a device PIN on Android 11 or newer"),1).show();fail.run();return;}authenticating40=true;try{new android.hardware.biometrics.BiometricPrompt.Builder(this).setTitle("Metal Prices").setSubtitle(tr36("Confirmă identitatea","Confirm your identity")).setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG|android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL).build().authenticate(new android.os.CancellationSignal(),getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){@Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result){authenticating40=false;ok.run();}@Override public void onAuthenticationError(int code,CharSequence msg){authenticating40=false;fail.run();}});}catch(Exception e){authenticating40=false;fail.run();}}
 void gate40(){if(!getSharedPreferences("lockGate40",0).getBoolean("unused",false)&&prefs!=null&&prefs.getBoolean("lock40",false)&&!authenticating40){android.widget.FrameLayout content=findViewById(android.R.id.content);if(shield40==null){shield40=new android.view.View(this);shield40.setBackgroundColor(Color.BLACK);shield40.setClickable(true);shield40.setFocusable(true);content.addView(shield40,new android.widget.FrameLayout.LayoutParams(-1,-1));}authenticate40(()->{if(shield40!=null){content.removeView(shield40);shield40=null;}},()->finish());}}
 @Override protected void onStart(){super.onStart();gate40();}
    int miniPeriod=7;''')
s.write_text(t)
m=p/"src/main/AndroidManifest.xml"
m.write_text(m.read_text().replace('<application','<uses-permission android:name="android.permission.USE_BIOMETRIC"/>\n<application',1))

t=s.read_text()
a=t.index(' if(flash.getParent() instanceof LinearLayout)')
b=t.index('}},1000);',a)+len('}},1000);')
b=t.index('}',b)+1
t=t[:a]+''' if(flash.getParent() instanceof LinearLayout){LinearLayout parent=(LinearLayout)flash.getParent();int pos=parent.indexOfChild(flash);parent.removeView(flash);header35(parent);android.view.View shared=parent.getChildAt(parent.getChildCount()-1);parent.removeView(shared);parent.addView(shared,pos,new LinearLayout.LayoutParams(-1,-2));}'''+t[b:]
t=t.replace('title.setLetterSpacing(.15f);','title.setLetterSpacing(.15f);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);')
s.write_text(t)
