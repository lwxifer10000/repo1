from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 51; versionName '6.0-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index(' void gems58(')
b=t.index(' Spinner colour=',a)
t=t[:a]+''' void gems58(LinearLayout parent){
 LinearLayout c=card33(parent,0xFFEAC875);label33(c,tr36("Calculator pietre prețioase","Gemstone calculator"),23,0xFFEAC875);
 EditText weight=new EditText(this);weight.setInputType(8194);weight.setHint(tr36("Greutate în carate","Weight in carats"));c.addView(weight);
 String[] names={tr36("Diamant","Diamond"),tr36("Rubin","Ruby"),tr36("Smarald","Emerald"),tr36("Safir","Sapphire"),tr36("Alexandrit","Alexandrite")};
 int[] colors={0xFFDCE9F5,0xFFF05B70,0xFF42CF91,0xFF699AFF,0xFFBB8AE8};
 EditText[] prices=new EditText[5];TextView[] totals=new TextView[5];LinearLayout[] details=new LinearLayout[5];
 for(int i=0;i<5;i++){
 final int k=i;LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(10),dp(8),dp(10));c.addView(row);
 TextView name=new TextView(this);name.setText("◇ "+names[i]+" ▾");name.setTextColor(colors[i]);name.setTextSize(17);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
 totals[i]=new TextView(this);totals[i].setText("—");totals[i].setTextColor(colors[i]);totals[i].setTextSize(18);row.addView(totals[i]);
 details[i]=new LinearLayout(this);details[i].setOrientation(1);c.addView(details[i]);details[i].setVisibility(android.view.View.GONE);
 row.setOnClickListener(v->{boolean open=details[k].getVisibility()!=android.view.View.VISIBLE;for(LinearLayout d:details)d.setVisibility(android.view.View.GONE);details[k].setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);});
 prices[i]=new EditText(this);prices[i].setInputType(8194);prices[i].setHint(tr36("Preț manual / carat","Manual price / carat")+" · "+currency);details[i].addView(prices[i]);
 android.view.View line=new android.view.View(this);line.setBackgroundColor(0xFF303030);c.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
 }
 Runnable calc=()->{for(int i=0;i<5;i++){try{double w=Double.parseDouble(weight.getText().toString().replace(',','.')),v=Double.parseDouble(prices[i].getText().toString().replace(',','.'));totals[i].setText(w>=0&&v>=0&&Double.isFinite(w*v)?String.format(java.util.Locale.getDefault(),"%.2f %s",w*v,currency):"—");}catch(Exception e){totals[i].setText("—");}}};
 android.text.TextWatcher watch=new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int d){}public void onTextChanged(CharSequence s,int a,int b,int d){calc.run();}public void afterTextChanged(android.text.Editable e){}};
 weight.addTextChangedListener(watch);for(EditText price:prices)price.addTextChangedListener(watch);
 LinearLayout diamond=details[0];
 label33(diamond,tr36("Diamant natural GIA · CaratAtlas","Natural GIA diamond · CaratAtlas"),14,0xFFDCE9F5);
'''+t[b:]
a=t.index(' Spinner colour=',a);b=t.index(' modern46(c);',a)
part=t[a:b].replace('label33(c,','label33(diamond,').replace('c.addView(selectors[k])','diamond.addView(selectors[k])').replace('button33(c,','button33(diamond,')
t=t[:a]+part+t[b:]
# Hide only the redundant copper futures selector, retaining chart and card collapse.
a=t.rfind('}')
t=t[:a]+'''
 void hideCopperSelector60(android.view.View v){
 if(v instanceof android.widget.Button){String text=((android.widget.Button)v).getText().toString();if(text.contains("HG=F")&&(text.contains("Cupru")||text.contains("Copper")))v.setVisibility(android.view.View.GONE);}
 if(v instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)v;for(int i=0;i<group.getChildCount();i++)hideCopperSelector60(group.getChildAt(i));}
 }
'''+t[a:]
t=t.replace('gems58(parent);','gems58(parent);parent.post(()->hideCopperSelector60(parent));')
s.write_text(t)
