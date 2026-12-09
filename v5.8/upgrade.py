from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 49; versionName '5.8-beta'",g.read_text()))
j=p/"src/main/java/ro/spotpatru"
s=j/"Spot.java";t=s.read_text()
t=t.replace('"XAU","XAG","XPD","XPT"','"XAU","XAG","XPD","XPT","XCU"').replace('?"Platină":"Platinum")}, currencies','?"Platină":"Platinum"),(java.util.Locale.getDefault().getLanguage().equals("ro")?"Cupru":"Copper")}, currencies')
t=t.replace('"Aur","Argint","Paladiu","Platină"','"Aur","Argint","Paladiu","Platină","Cupru"').replace('"Gold","Silver","Palladium","Platinum"','"Gold","Silver","Palladium","Platinum","Copper"').replace('"Au","Ag","Pd","Pt"','"Au","Ag","Pd","Pt","Cu"')
t=t.replace('new TextView[4]','new TextView[5]').replace('new double[4]','new double[5]').replace('new boolean[4]','new boolean[5]').replace('0xFFCABDE3};','0xFFCABDE3,0xFFB87333};')
t=t.replace('{"","999","950","900","850"}}','{"","999","950","900","850"},{"","999","995","990"}}').replace('{1000,999,950,900,850}}','{1000,999,950,900,850},{1000,999,995,990}}')
t=t.replace('for(int i=0;i<4;i++)','for(int i=0;i<5;i++)').replace('for(int i=0;i<5;i++){final int k=i;LinearLayout item','for(int i=0;i<4;i++){final int k=i;LinearLayout item').replace('tab33=tab;for(int i=0;i<5;i++)','tab33=tab;for(int i=0;i<4;i++)').replace('for(int m=0;m<4;m++)','for(int m=0;m<5;m++)').replace('for(int k=0;k<4;k++)','for(int k=0;k<5;k++)').replace('x.optInt("m")>3','x.optInt("m")>4')
t=t.replace('for(int r=0;r<2;r++)','for(int r=0;r<3;r++)').replace('for(int k=0;k<2;k++){TextView card=rows[r*2+k];','for(int k=0;k<2&&r*2+k<rows.length;k++){TextView card=rows[r*2+k];').replace('new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(4),dp(5)','new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(5)')
needle='spark.setOnClickListener(v->showMetalHistory(metal));}}'
assert needle in t
t=t.replace(needle,'''spark.setOnClickListener(v->showMetalHistory(metal));
 Button head58=new Button(this);head58.setAllCaps(false);head58.setTextColor(card.getCurrentTextColor());head58.setBackgroundColor(Color.TRANSPARENT);head58.setPadding(0,0,0,0);head58.setMinHeight(0);head58.setMinimumHeight(0);tile.addView(head58,0,new LinearLayout.LayoutParams(-1,dp(48)));
 Runnable state58=()->{boolean open=prefs.getBoolean("open58:"+metal,true);card.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);spark.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);head58.setText(metalName54(metal)+(open?"  ▴":"  ▾"));};
 head58.setOnClickListener(v->{prefs.edit().putBoolean("open58:"+metal,!prefs.getBoolean("open58:"+metal,true)).apply();state58.run();});state58.run();
 }}
 gems58(parent);
 ''',1)
t=t.replace('if(tab==0){for(int i=0;i<5;i++)if(rows[i]!=null)rows[i].setVisibility(android.view.View.VISIBLE);}','')
t=t.replace('((LinearLayout)view.getParent()).getChildCount()==2 && ((LinearLayout)view.getParent()).getChildAt(0)==view','((LinearLayout)view.getParent()).getChildCount()==3 && ((LinearLayout)view.getParent()).getChildAt(1)==view')
t=t.replace('final String result=raw, note=msg;','if(raw!=null)raw=Quotes.copper58(raw,base);final String result=raw, note=msg;')
# Remove invalid fifth-metal entries only if malformed; valid existing indices preserved.
t=t.replace('int m=x.optInt("m");LinearLayout','int m=x.optInt("m");if(m<0||m>=rows.length)continue;LinearLayout')
a=t.rfind('}')
t=t[:a]+'''
 float swipeX58,swipeY58;boolean swipe58;
 @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){
 int a=e.getActionMasked();
 if(a==android.view.MotionEvent.ACTION_DOWN){swipeX58=e.getX();swipeY58=e.getY();swipe58=shield40==null&&shell33!=null;}
 if(a==android.view.MotionEvent.ACTION_POINTER_DOWN||a==android.view.MotionEvent.ACTION_CANCEL)swipe58=false;
 if(a==android.view.MotionEvent.ACTION_UP&&swipe58&&shield40==null){swipe58=false;float dx=e.getX()-swipeX58,dy=e.getY()-swipeY58;int next=tab33+(dx<0?1:-1);if(Math.abs(dx)>dp(90)&&Math.abs(dx)>2*Math.abs(dy)&&next>=0&&next<4){android.view.MotionEvent cancel=android.view.MotionEvent.obtain(e);cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();show33(next);return true;}}
 return super.dispatchTouchEvent(e);
 }
 void gems58(LinearLayout parent){
 LinearLayout c=card33(parent,0xFFEAC875);label33(c,tr36("Calculator pietre prețioase","Gemstone calculator"),23,0xFFEAC875);
 EditText weight=new EditText(this);weight.setInputType(8194);weight.setHint(tr36("Greutate în carate","Weight in carats"));c.addView(weight);
 String[] names={tr36("Diamant","Diamond"),tr36("Rubin","Ruby"),tr36("Smarald","Emerald"),tr36("Safir","Sapphire"),tr36("Alexandrit","Alexandrite")};
 EditText[] prices=new EditText[names.length];TextView[] totals=new TextView[names.length];
 for(int i=0;i<names.length;i++){label33(c,names[i],16,0xFFEAC875);prices[i]=new EditText(this);prices[i].setInputType(8194);prices[i].setHint(tr36("Preț pe carat","Price per carat")+" · "+currency);c.addView(prices[i]);totals[i]=label33(c,"—",18,0xFFEAC875);}
 Runnable calc=()->{for(int i=0;i<names.length;i++){try{double w=Double.parseDouble(weight.getText().toString().replace(',','.')),v=Double.parseDouble(prices[i].getText().toString().replace(',','.'));totals[i].setText(w>=0&&v>=0&&Double.isFinite(w*v)?String.format(java.util.Locale.getDefault(),"%.2f %s",w*v,currency):"—");}catch(Exception e){totals[i].setText("—");}}};
 android.text.TextWatcher watch=new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int d){}public void onTextChanged(CharSequence s,int a,int b,int d){calc.run();}public void afterTextChanged(android.text.Editable e){}};
 weight.addTextChangedListener(watch);for(EditText price:prices)price.addTextChangedListener(watch);modern46(c);
 }
'''+t[a:]
s.write_text(t)
s=j/"Quotes.java";t=s.read_text().replace('for(String metal:Spot.codes){','for(String metal:Spot.codes){if("XCU".equals(metal))continue;')
# Metals.Dev explicitly requests troy ounces; only accept copper from that response.
t=t.replace('"gold","silver","palladium","platinum"','"gold","silver","palladium","platinum","copper"').replace('i<4;i++','i<names.length;i++')
# No unverified spot conversion from HG. Preserve copper from explicit unit response.
a=t.rfind('}')
t=t[:a]+'''
 static String copper58(String raw,String base){return raw;}
'''+t[a:]
s.write_text(t)
s=j/"History.java";t=s.read_text().replace('"GC","SI","PA","PL"','"GC","SI","PA","PL","HG"').replace('point.getValue()/31.1034768','point.getValue()/(i==4?453.59237:31.1034768)');s.write_text(t)
s=j/"Trend.java";t=s.read_text().replace(':"PL=F";',':code.equals("XCU")?"HG=F":"PL=F";').replace('values.put(Instant.ofEpochSecond','values.put(Instant.ofEpochSecond').replace('.toLocalDate(),v);','.toLocalDate(),v*(code.equals("XCU")?31.1034768/453.59237:1));').replace('a.add(v*fx);','a.add(v*fx*(code.equals("XCU")?31.1034768/453.59237:1));');s.write_text(t)
