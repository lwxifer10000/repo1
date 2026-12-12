from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 79; versionName '9.0-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
a=t.index("void currency53(");b=t.index("String currencyLabel54(",a)
t=t[:a]+'''void currency53(LinearLayout form,Button selected,String[] unit){String[] codes90={"RON","EUR","USD"};String[] names90={currencyLabel54("RON"),currencyLabel54("EUR"),currencyLabel54("USD")};choose90(tr36("Monedă","Currency"),names90,java.util.Arrays.asList(codes90).indexOf(unit[0]),k->{unit[0]=codes90[k];selected.setText(currencyLabel54(unit[0]));firstHint50(form,unit[0]);});}
 '''+t[b:]
a=t.index("void pickers47(");b=t.index("String icon49(",a)
part=t[a:b].replace('new ThemedBuilder(this).setItems(names,(d,k)->{sp.setSelection(k);b.setText(names[k]+" ▾");}).show();','choose90(tr36("Selectează","Select"),names,sp.getSelectedItemPosition(),k->{sp.setSelection(k);b.setText(names[k]);});').replace('+" ▾"','')
t=t[:a]+part+t[b:]
t=t.replace('pick86.setText(options83[0])','pick86.setText(clean90(options83[0]))').replace('pick86.setText(options[k])','pick86.setText(clean90(options[k]))')
t=t.replace('option.setText(options[i]+"   ·   "','option.setText(clean90(options[i])+"   ·   "')
# Explicit current selection for settings interval and language where known.
t=t.replace('new ThemedBuilder(this).setTitle(tr36("Interval actualizare","Refresh interval")).setItems(new String[]{"15 min","30 min","60 min"},(d,i)->','new ThemedBuilder(this).selected90(java.util.Arrays.asList(15,30,60).indexOf(prefs.getInt("interval47",60))).setTitle(tr36("Interval actualizare","Refresh interval")).setItems(new String[]{"15 min","30 min","60 min"},(d,i)->')
t=t.replace('String panelTitle="";CharSequence[] choices;','int selection90=-1;ThemedBuilder selected90(int i){selection90=i;return this;} String panelTitle="";CharSequence[] choices;')
t=t.replace('name.equals(currency)||name.equals(providers[provider])','(selection90>=0?index==selection90:name.equals(currency)||name.equals(providers[provider]))')
a=t.rfind("}")
t=t[:a]+'''
 String clean90(String text){return text.replace("▾","").replace("⌄","").replace("▼","").trim();}
 void choose90(String title,String[] names,int selected,java.util.function.IntConsumer callback){LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(10),dp(8),dp(10),dp(8));label33(panel,title,16,0xFFE8D6B5);ScrollView scroll=new ScrollView(this);panel.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(360),dp(36)*names.length)));LinearLayout list=new LinearLayout(this);list.setOrientation(1);scroll.addView(list);AlertDialog dialog=new AlertDialog.Builder(this).setView(panel).create();for(int i=0;i<names.length;i++){final int k=i;Button b=new Button(this);b.setText(clean90(names[i])+(i==selected?"   ✓":""));compactOption88(list,b,i==selected);b.setOnClickListener(v->{dialog.dismiss();callback.accept(k);});}dialog.show();decorateDialog(dialog);compactWidth89(dialog);}
 void historyButton90(Button b,boolean selected){b.setAllCaps(false);b.setTextSize(13);b.setTextColor(selected?0xFF17130C:0xFFE8D6B5);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(5),0,dp(5),0);b.setElevation(0);b.setStateListAnimator(null);b.setBackground(frame84(selected?0xFFC6A575:0xFF171717,selected?0xFFE8D6B5:0xFF39332A,10));}
'''+t[a:]
s.write_text(t)
s=p/"src/main/java/ro/spotpatru/History.java";t=s.read_text()
a=t.index("fx.setOnClickListener(v->{");b=t.index("});caption=",a)
t=t[:a]+'''fx.setOnClickListener(v->{String[] units={"USD","EUR","RON"};a.choose90(a.tr36("Monedă","Currency"),units,java.util.Arrays.asList(units).indexOf(currency),k->{currency=units[k];fx.setText(currency);if(selected>=0)load(selected);});'''+t[b:]
t=t.replace('fx.setText("RON ▾")','fx.setText("RON")')
t=t.replace('a.dp(300)','a.dp(420)').replace('0xFF171A20','0xFF101010').replace('0xFF343842','0xFF39332A').replace('0xFFFFD477','0xFFE8D6B5').replace('0x55FFD477','0x55C6A575').replace('0x00FFD477','0x00C6A575')
t=t.replace('frame.setStroke(a.dp(1),0xFFEAC875)','frame.setStroke(a.dp(1),0xFF39332A)')
t=t.replace('periods.addView(button,new LinearLayout.LayoutParams(0,-2,1));','LinearLayout.LayoutParams lp90=new LinearLayout.LayoutParams(0,a.dp(38),1);lp90.setMargins(a.dp(2),0,a.dp(2),0);periods.addView(button,lp90);a.historyButton90(button,period==m);')
t=t.replace('period=m;cursor=-1;','period=m;for(int z=0;z<periods.getChildCount();z++)a.historyButton90((Button)periods.getChildAt(z),months[z]==m);cursor=-1;')
t=t.replace('controls.addView(button,new LinearLayout.LayoutParams(0,-2,1));','LinearLayout.LayoutParams lp90=new LinearLayout.LayoutParams(0,a.dp(36),1);lp90.setMargins(a.dp(2),a.dp(4),a.dp(2),a.dp(4));controls.addView(button,lp90);a.historyButton90(button,false);')
t=t.replace('p.post(()->hideMetalSelectors(p));','p.post(()->{hideMetalSelectors(p);for(int z=0;z<periods.getChildCount();z++)a.historyButton90((Button)periods.getChildAt(z),months[z]==period);for(int z=0;z<controls.getChildCount();z++)a.historyButton90((Button)controls.getChildAt(z),false);a.historyButton90(fx,false);});')
t=t.replace('c.drawLine(l,y,r,y,paint);','paint.setPathEffect(new DashPathEffect(new float[]{3,5},0));c.drawLine(l,y,r,y,paint);paint.setPathEffect(null);')
t=t.replace('stats=a.text("",14);','stats=a.text("",14);stats.setBackground(a.frame84(0xFF171717,0xFF39332A,12));stats.setPadding(a.dp(12),a.dp(10),a.dp(12),a.dp(10));')
s.write_text(t)
