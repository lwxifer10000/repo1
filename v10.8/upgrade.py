from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 97; versionName '10.8-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index(" void diamond107(")
t=t[:a]+'''
 void diamond107(LinearLayout parent,int at){
 LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setPadding(dp(16),dp(14),dp(16),dp(18));tile.setBackground(frame84(0xFF151515,0xFF65543A,20));
 LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.setMargins(dp(2),dp(8),dp(2),dp(8));parent.addView(tile,Math.min(at,parent.getChildCount()),outer);
 LinearLayout head=new LinearLayout(this);head.setGravity(android.view.Gravity.CENTER_VERTICAL);tile.addView(head);
 TextView gem=label33(head,"◇",34,0xFFE8D6B5);gem.setGravity(17);gem.setBackground(frame84(0xFF29251F,0xFF65543A,12));gem.setLayoutParams(new LinearLayout.LayoutParams(dp(46),dp(46)));
 LinearLayout name=new LinearLayout(this);name.setOrientation(1);name.setPadding(dp(10),0,0,0);head.addView(name,new LinearLayout.LayoutParams(0,-2,1));label33(name,tr36("Diamante","Diamonds"),18,0xFFE8D6B5);label33(name,"Natural · 1 ct",12,0xFFAAAAAA);
 label33(head,"— "+currency+"/ct",18,0xFFE8D6B5);TextView arrow=label33(head,"⌄",20,0xFFE8D6B5);
 LinearLayout detail=new LinearLayout(this);detail.setOrientation(1);tile.addView(detail);detail.setVisibility(android.view.View.GONE);head.setOnClickListener(v->{boolean open=detail.getVisibility()!=android.view.View.VISIBLE;detail.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);arrow.setText(open?"⌃":"⌄");});
 label33(detail,tr36("Evoluția prețului · 7 zile","Price trend · 7 days"),13,0xFFAAAAAA);
 android.view.View chart=new android.view.View(this){android.graphics.Paint paint=new android.graphics.Paint(3);protected void onDraw(android.graphics.Canvas c){super.onDraw(c);paint.setColor(0xFF39332A);paint.setStrokeWidth(1);for(int i=1;i<5;i++)c.drawLine(dp(8),getHeight()*i/5f,getWidth()-dp(8),getHeight()*i/5f,paint);paint.setColor(0xFFAAAAAA);paint.setTextSize(dp(12));paint.setTextAlign(android.graphics.Paint.Align.CENTER);c.drawText(tr36("Cotații indisponibile","Quotes unavailable"),getWidth()/2f,getHeight()/2f,paint);}};detail.addView(chart,new LinearLayout.LayoutParams(-1,dp(150)));
 label33(detail,tr36("Caracteristici de referință","Reference profile"),17,0xFFE8D6B5);label33(detail,"Natural · Round · G · VS1 · Excellent",13,0xFFAAAAAA);
 for(String w:new String[]{"0.25","0.50","1","2","5"}){LinearLayout line=new LinearLayout(this);detail.addView(line);TextView key=label33(line,w+" ct",14,0xFFAAAAAA);key.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));label33(line,"— "+currency,15,0xFFE8D6B5);}
 LinearLayout actions=new LinearLayout(this);detail.addView(actions);LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);detail.addView(panel);
 String[] names={tr36("Cotații zilnice","Daily quotes"),tr36("Calculator","Calculator"),tr36("Istoric","History")};
 for(int i=0;i<3;i++){final int mode=i;Button b=new Button(this);b.setText(names[i]);historyButton90(b,false);b.setBackground(frame84(0xFF211B12,0xFF65543A,18));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(70),1);bp.setMargins(dp(2),dp(8),dp(2),dp(8));actions.addView(b,bp);b.setOnClickListener(v->{panel.removeAllViews();label33(panel,names[mode],19,0xFFE8D6B5);if(mode!=1){label33(panel,tr36("Date verificate indisponibile","Verified data unavailable"),14,0xFFAAAAAA);return;}diamondCalc108(panel);});}
 }
 void diamondCalc108(LinearLayout panel){
 String[][] choices={{"CaratAtlas","OpenFacet","Caratlytics"},{"Natural","Lab-grown"},{"Round","Princess","Oval","Emerald","Cushion","Pear","Marquise","Heart"},{"D","E","F","G","H","I","J","K","L","M"},{"FL","IF","VVS1","VVS2","VS1","VS2","SI1","SI2","I1"},{"Excellent","Very Good","Good","Fair","Poor"},{"RON","EUR","USD"}};
 String[] fields={"Sursa cotației","Tip","Formă","Culoare","Claritate","Tăietură","Monedă"};android.widget.Spinner[] sp=new android.widget.Spinner[7];
 for(int j=0;j<7;j++){label33(panel,fields[j],13,0xFFE8D6B5);sp[j]=new android.widget.Spinner(this);android.widget.ArrayAdapter<String> ad=new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,choices[j]);sp[j].setAdapter(ad);sp[j].setBackground(frame84(0xFF211B12,0xFF65543A,12));panel.addView(sp[j],new LinearLayout.LayoutParams(-1,dp(48)));if(j==3)sp[j].setSelection(3);if(j==4)sp[j].setSelection(4);if(j==6)sp[j].setSelection(currency.equals("EUR")?1:currency.equals("USD")?2:0);}
 label33(panel,"Greutate (ct)",14,0xFFE8D6B5);android.widget.EditText weight=new android.widget.EditText(this);weight.setInputType(8194);weight.setTextColor(0xFFE8D6B5);weight.setBackground(frame84(0xFF211B12,0xFF65543A,12));weight.setPadding(dp(12),0,dp(12),0);weight.setText("1");panel.addView(weight,new LinearLayout.LayoutParams(-1,dp(48)));
 LinearLayout result=new LinearLayout(this);result.setOrientation(1);result.setPadding(dp(12),dp(12),dp(12),dp(12));result.setBackground(frame84(0xFF211B12,0xFF65543A,16));panel.addView(result);label33(result,tr36("Valoarea estimată","Estimated value"),14,0xFFAAAAAA);TextView total=label33(result,"— "+currency,25,0xFFE8D6B5);TextView per=label33(result,"— /ct · — /g",14,0xFFE8D6B5);TextView grams=label33(result,"0.200 g",15,0xFFE8D6B5);
 Runnable update=()->{try{double ct=Double.parseDouble(weight.getText().toString().replace(',','.'));if(!Double.isFinite(ct)||ct<=0)throw new IllegalArgumentException();grams.setText(String.format(java.util.Locale.getDefault(),"%.3f g",ct*.2));}catch(Exception e){grams.setText("— g");}};weight.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){update.run();}public void afterTextChanged(android.text.Editable e){}});
 Button calc=new Button(this);calc.setText(tr36("Calculează valoarea","Calculate value"));calc.setTextColor(0xFF211B12);calc.setBackground(frame84(0xFFD8C19A,0xFF65543A,16));panel.addView(calc,new LinearLayout.LayoutParams(-1,dp(52)));calc.setOnClickListener(v->{update.run();String cur=sp[6].getSelectedItem().toString();total.setText("— "+cur);per.setText("— "+cur+"/ct · — "+cur+"/g");android.widget.Toast.makeText(this,tr36("Sursa nu furnizează încă date verificate","Verified source data unavailable"),0).show();});
 }
}
'''
s.write_text(t)
