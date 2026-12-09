from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 53; versionName '6.2-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace('gems58(parent);parent.post','collapseCalc62(calculator,heading32,"metals");gems58(parent);parent.post')
t=t.replace('gemHeading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);','gemHeading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);')
a=t.index(' void gems58(');b=t.index(' void hideCopperSelector60',a)
part=t[a:b]
part=part.replace(' modern46(c);',''' modern46(c);
 collapseCalc62(c,gemHeading,"gems");
 android.view.View metal=parent.findViewWithTag("calc62:metals");
 if(metal!=null&&metal.getParent()==parent&&c.getParent()==parent){android.view.ViewGroup.LayoutParams lp=c.getLayoutParams();parent.removeView(c);parent.addView(c,parent.indexOfChild(metal)+1,lp);}
''')
t=t[:a]+part+t[b:]
a=t.index(' void openGem61(');b=t.index('\n',a)
t=t[:a]+''' void openGem61(String url){
 android.webkit.WebView web=new android.webkit.WebView(this);
 web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
 web.setWebViewClient(new android.webkit.WebViewClient(){
 @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView view,android.webkit.WebResourceRequest request){return !"https".equalsIgnoreCase(request.getUrl().getScheme());}
 });
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.addView(web,new LinearLayout.LayoutParams(-1,dp(520)));
 AlertDialog dialog=new ThemedBuilder(this).setTitle(tr36("Sursă pietre prețioase","Gemstone source")).setView(panel).setPositiveButton(tr36("Închide","Close"),null).create();
 dialog.setOnDismissListener(d->{web.stopLoading();panel.removeView(web);web.destroy();});dialog.show();web.loadUrl(url);
 }
 void collapseCalc62(LinearLayout card,TextView heading,String key){
 card.setTag("calc62:"+key);
 String title=heading.getText().toString();
 Runnable update=()->{boolean open=prefs.getBoolean("calc62:"+key,true);heading.setText(title+(open?"  ▴":"  ▾"));for(int i=0;i<card.getChildCount();i++){android.view.View child=card.getChildAt(i);if(child!=heading)child.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);}};
 heading.setOnClickListener(v->{prefs.edit().putBoolean("calc62:"+key,!prefs.getBoolean("calc62:"+key,true)).apply();update.run();});update.run();
 }
'''+t[b:]
# Keep nested gemstone detail visibility intact: collapse a single body container instead.
a=t.index(' void collapseCalc62(');b=t.index('\n }',a)+3
t=t[:a]+''' void collapseCalc62(LinearLayout card,TextView heading,String key){
 card.setTag("calc62:"+key);
 LinearLayout body=new LinearLayout(this);body.setOrientation(1);
 for(int i=0;i<card.getChildCount();){android.view.View child=card.getChildAt(i);if(child==heading){i++;continue;}android.view.ViewGroup.LayoutParams lp=child.getLayoutParams();card.removeViewAt(i);body.addView(child,lp);}
 card.addView(body,new LinearLayout.LayoutParams(-1,-2));
 String title=heading.getText().toString();
 Runnable update=()->{boolean open=prefs.getBoolean("calc62:"+key,true);heading.setText(title+(open?"  ▴":"  ▾"));body.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);};
 heading.setOnClickListener(v->{prefs.edit().putBoolean("calc62:"+key,!prefs.getBoolean("calc62:"+key,true)).apply();update.run();});update.run();
 }'''+t[b:]
s.write_text(t)
