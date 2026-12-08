from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 22; versionName '3.1'","versionCode 23; versionName '3.2'"))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
t=t.replace('v.setScaleX(1f);','v.setScaleX(mirror?-1f:1f);')
t=t.replace('flash.setTextColor(0xFFEAC875);\n }','''flash.postDelayed(new Runnable(){int index=0;public void run(){if(isFinishing()||isDestroyed())return;flash.setTextColor(rows[index++%4].getCurrentTextColor());flash.setAlpha(.45f);flash.animate().alpha(1f).setDuration(350).start();flash.postDelayed(this,1000);}},1000);
 }''')
t=t.replace('p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawPath(path,p);p.setStyle(android.graphics.Paint.Style.FILL);','''android.graphics.Path area=new android.graphics.Path(path);area.lineTo(r,dp(42));area.lineTo(l,dp(42));area.close();int tint=card.getCurrentTextColor();p.setStyle(android.graphics.Paint.Style.FILL);p.setShader(new android.graphics.LinearGradient(0,dp(5),0,dp(42),(tint&0xFFFFFF)|0x66000000,tint&0xFFFFFF,android.graphics.Shader.TileMode.CLAMP));c.drawPath(area,p);p.setShader(null);p.setColor(tint);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawPath(path,p);p.setStyle(android.graphics.Paint.Style.FILL);''')
t=t.replace('int at=parent.indexOfChild(rows[0]);','''if(calculator.getParent()==parent){parent.removeView(calculator);parent.addView(calculator,parent.indexOfChild(rows[0]),calcParams);}
 calculator.setPadding(dp(16),dp(16),dp(16),dp(16));
 calculator.removeAllViews();
 TextView heading32=new TextView(this);heading32.setText("▤  Calculator");heading32.setTextSize(23);heading32.setTextColor(0xFFEAC875);heading32.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);calculator.addView(heading32);
 TextView hint32=new TextView(this);hint32.setText("Metal · Greutate în grame");hint32.setTextColor(0xFFAAAAAA);hint32.setTextSize(15);hint32.setPadding(0,dp(18),0,dp(12));calculator.addView(hint32);
 if(grams.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)grams.getParent()).removeView(grams);
 android.graphics.drawable.GradientDrawable input32=new android.graphics.drawable.GradientDrawable();input32.setColor(0xFF121315);input32.setCornerRadius(dp(28));input32.setStroke(dp(1),0xFF48494D);grams.setBackground(input32);calculator.addView(grams,new LinearLayout.LayoutParams(-1,dp(54)));
 for(int i=0;i<4;i++){final int metal32=i;LinearLayout line32=new LinearLayout(this);line32.setGravity(android.view.Gravity.CENTER_VERTICAL);calculator.addView(line32,new LinearLayout.LayoutParams(-1,dp(48)));
 TextView label32=new TextView(this);label32.setTextColor(rows[i].getCurrentTextColor());label32.setTextSize(16);line32.addView(label32,new LinearLayout.LayoutParams(0,-2,1));labels32[i]=label32;
 TextView value32=new TextView(this);value32.setTextColor(rows[i].getCurrentTextColor());value32.setTextSize(18);value32.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);line32.addView(value32);values32[i]=value32;
 line32.setOnClickListener(v->purityDialog32(metal32));}
 grams.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){updateCalc32();}public void afterTextChanged(android.text.Editable e){}});
 calculator.post(new Runnable(){public void run(){if(isFinishing()||isDestroyed())return;updateCalc32();calculator.postDelayed(this,1000);}});
 int at=parent.indexOfChild(rows[0]);''')
t=t.replace('    int miniPeriod=7;','''    final TextView[] labels32=new TextView[4],values32=new TextView[4];
 final String[][] purityNames32={{"Pur","24K","22K","18K","14K","9K"},{"Pur","999","925","800"},{"Pur","999","950","500"},{"Pur","999","950","900","850"}};
 final double[][] purityValues32={{1000,999.9,916.7,750,585,375},{1000,999,925,800},{1000,999,950,500},{1000,999,950,900,850}};
 void purityDialog32(int i){new ThemedBuilder(this).setTitle("Puritate · "+metals[i]).setItems(purityNames32[i],(d,k)->{prefs.edit().putInt("purity32:"+i,k).apply();updateCalc32();}).show();}
 void updateCalc32(){
 double weight=0;try{weight=Double.parseDouble(grams.getText().toString().replace(',','.'));if(!Double.isFinite(weight)||weight<0)weight=0;}catch(Exception ignored){}
 org.json.JSONObject rates=null;try{rates=new org.json.JSONObject(prefs.getString("p"+provider+currency,"{}")).getJSONObject("rates");}catch(Exception ignored){}
 java.text.NumberFormat fmt=java.text.NumberFormat.getNumberInstance(new java.util.Locale("ro","RO"));fmt.setMinimumFractionDigits(2);fmt.setMaximumFractionDigits(2);
 for(int i=0;i<4;i++){if(labels32[i]==null)continue;int k=Math.max(0,Math.min(purityNames32[i].length-1,prefs.getInt("purity32:"+i,0)));labels32[i].setText(metals[i]+(k==0?"":" · "+purityNames32[i][k])+" ▾");double q=rates==null?Double.NaN:rates.optDouble(currency+codes[i],Double.NaN);values32[i].setText(q>0&&Double.isFinite(q)?fmt.format(q/31.1034768*weight*purityValues32[i][k]/1000)+" "+currency:"—");}
 }
    int miniPeriod=7;''')
# Keep original auth listener, but expose it only inside provider dialog.
t=t.replace('page.addView(auth, page.indexOfChild(source)+1);','page.addView(auth, page.indexOfChild(source)+1);auth.setVisibility(android.view.View.GONE);')
import re
t=re.sub(r'source\.setOnClickListener\(v->new (?:ThemedBuilder|AlertDialog\.Builder)\(this\)\.setTitle\("Sursă cotații"\).*?\.show\(\)\);', 'source.setOnClickListener(v->new ThemedBuilder(this).setTitle("Sursă cotații").setItems(providers,(d,i)->{provider=i;prefs.edit().putInt("provider",i).apply();source.setText(providers[i]+" ▾");if(i==1)reset();else new ThemedBuilder(this).setTitle(providers[i]).setItems(new String[]{"Configurează cheia API","Folosește cheia existentă"},(dd,k)->{if(k==0)auth.performClick();else reset();}).show();}).show());',t,count=1)
# source listener references auth after declaration, move it after original setup
m=re.search(r'source\.setOnClickListener\(v->new ThemedBuilder\(this\)\.setTitle\("Sursă cotații"\).*?\.show\(\)\);',t)
if m:
 listener=m.group();t=t[:m.start()]+t[m.end():];t=t.replace('styleButtons(page);',listener+'styleButtons(page);',1)
t=t.replace('styleButtons(page);','''styleButtons(page);
 countdown.setVisibility(android.view.View.GONE);
 ''',1)
# Hide static footer text after the last metal pair, retain status elsewhere.
needle='spark.setOnClickListener(v->showMetalHistory(metal));}}'
t=t.replace(needle,needle+'''
 for(int k=parent.getChildCount()-1;k>=at+2;k--){android.view.View child=parent.getChildAt(k);if(child instanceof TextView && !(child instanceof Button))child.setVisibility(android.view.View.GONE);}
 TextView footer32=new TextView(this);footer32.setText("Metal Prices · GPL-3.0");footer32.setTextColor(0xFF888888);footer32.setGravity(android.view.Gravity.CENTER);footer32.setPadding(0,dp(16),0,dp(16));parent.addView(footer32);
 ''')
s.write_text(t)
