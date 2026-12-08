from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 21; versionName '3.0'","versionCode 22; versionName '3.1'"))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace('card.setMinHeight(dp(164))','card.setMinHeight(dp(190))').replace('view.setMinHeight(dp(164))','view.setMinHeight(dp(190))').replace('dp(100)));spark','dp(115)));spark')
t=t.replace('parent.addView(ratio30,at+2,new LinearLayout.LayoutParams(-1,-2));updateRatio30();','')
t=t.replace('if(metal==0)updateRatio30();','')
t=t.replace('flash.setText("M E T A L   P R I C E S");flash.setTextSize(17);','flash.setText("METAL PRICES");flash.setLetterSpacing(.15f);flash.setTextSize(20);')
a=t.index(' flash.postDelayed(new Runnable()')
b=t.index('}},1000);',a)+len('}},1000);')
t=t[:a]+' flash.setTextColor(0xFFEAC875);'+t[b:]
t=t.replace('p.setColor(0xFFFFD477);android.graphics.Path path=', 'p.setColor(0xFFFFD477);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);android.graphics.Path path=')
t=t.replace('v.setScaleX(mirror?-1f:1f);','v.setScaleX(1f);')
t=t.replace('source.setText("Sursă: "+providers[provider]+" ▾")','source.setText(providers[provider]+" ▾")').replace('source.setText("Sursă: "+providers[i]+" ▾")','source.setText(providers[i]+" ▾")')
needle='int at=parent.indexOfChild(rows[0]);'
t=t.replace(needle,'''Button currency31=null;
 for(int k=0;k<parent.getChildCount();k++){android.view.View child=parent.getChildAt(k);if(child instanceof Button&&child!=source){String label=((Button)child).getText().toString();if(label.contains(currency)&&!label.contains("API")){currency31=(Button)child;break;}}}
 if(currency31!=null&&source.getParent()==parent){
 int index=parent.indexOfChild(currency31);parent.removeView(currency31);parent.removeView(source);
 LinearLayout selectors31=new LinearLayout(this);parent.addView(selectors31,Math.min(index,parent.getChildCount()));
 for(Button choice:new Button[]{currency31,source}){LinearLayout.LayoutParams lp31=new LinearLayout.LayoutParams(0,dp(52),choice==source?2:1);lp31.setMargins(dp(4),dp(4),dp(4),dp(4));selectors31.addView(choice,lp31);android.graphics.drawable.GradientDrawable bg31=new android.graphics.drawable.GradientDrawable();bg31.setColor(0xFF090A0B);bg31.setCornerRadius(dp(28));bg31.setStroke(dp(1),0xFF48494D);choice.setBackground(bg31);choice.setTextColor(0xFFFFFFFF);choice.setTextSize(16);choice.setPadding(dp(8),0,dp(8),0);}
 LinearLayout status31=new LinearLayout(this);status31.setGravity(android.view.Gravity.CENTER_VERTICAL);parent.addView(status31,parent.indexOfChild(selectors31)+1);
 TextView state31=new TextView(this);state31.setTextSize(12);status31.addView(state31,new LinearLayout.LayoutParams(0,dp(42),1));state31.setGravity(android.view.Gravity.CENTER_VERTICAL);
 TextView time31=new TextView(this);time31.setTextSize(12);time31.setTextColor(0xFFAAAAAA);status31.addView(time31);
 Button refresh31=new Button(this);refresh31.setText("⟳");refresh31.setTextColor(0xFFEAC875);refresh31.setTextSize(23);refresh31.setPadding(0,0,0,0);refresh31.setBackgroundColor(Color.TRANSPARENT);status31.addView(refresh31,new LinearLayout.LayoutParams(dp(42),dp(42)));refresh31.setContentDescription("Actualizează cotațiile");refresh31.setOnClickListener(v->reset());
 status31.post(new Runnable(){public void run(){if(isFinishing()||isDestroyed())return;String id31="fresh31:"+provider+":"+currency;long ok=prefs.getLong(id31,0);boolean failed=prefs.getBoolean(id31+":failed",false);boolean fresh=ok>0&&!failed&&System.currentTimeMillis()-ok<7200000;state31.setText(fresh?"● Conectat":ok>0?"● Cotații salvate":"● În așteptare");state31.setTextColor(fresh?0xFF46E58D:0xFFEAC875);time31.setText(ok>0?"Actualizat la "+new java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(new java.util.Date(ok)):"Neactualizat");status31.postDelayed(this,1000);}});
 }
 int at=parent.indexOfChild(rows[0]);''')
t=t.replace('recordWeekly(source,base,result);','recordWeekly(source,base,result);prefs.edit().putLong("fresh31:"+source+":"+base,System.currentTimeMillis()).putBoolean("fresh31:"+source+":"+base+":failed",false).apply();')
t=t.replace('msg="Sursa "+providers[source]+" indisponibilă.', 'prefs.edit().putBoolean("fresh31:"+source+":"+base+":failed",true).apply();msg="Sursa "+providers[source]+" indisponibilă.')
s.write_text(t)
