from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 96; versionName '10.7-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
anchor="for(int r=0;r<4;r++){LinearLayout pair="
assert anchor in t
t=t.replace(anchor,"diamond107(parent,at);"+anchor,1)
a=t.rfind("}")
t=t[:a]+'''
 void diamond107(LinearLayout parent,int at){
 LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setPadding(dp(16),dp(14),dp(16),dp(18));tile.setBackground(frame84(0xFF171717,0xFF65543A,20));
 parent.addView(tile,Math.min(at,parent.getChildCount()),new LinearLayout.LayoutParams(-1,-2));
 label33(tile,tr36("Diamante","Diamonds"),20,0xFFE8D6B5);
 label33(tile,"1 ct · Round · G · VS1 · Excellent",12,0xFFAAAAAA);
 label33(tile,"— "+currency+"/ct",20,0xFFE8D6B5);
 LinearLayout actions=new LinearLayout(this);tile.addView(actions);
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);tile.addView(panel);
 String[] names={tr36("Cotații zilnice","Daily quotes"),tr36("Calculator","Calculator"),tr36("Istoric","History")};
 for(int i=0;i<3;i++){final int mode=i;Button b=new Button(this);b.setText(names[i]);historyButton90(b,false);actions.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->{panel.removeAllViews();label33(panel,names[mode],18,0xFFE8D6B5);if(mode!=1){label33(panel,tr36("Date verificate indisponibile","Verified data unavailable"),14,0xFFAAAAAA);return;}
 String[][] choices={{"OpenFacet","CaratAtlas","Caratlytics"},{"Natural","Lab-grown"},{"Round","Princess","Oval","Emerald","Cushion","Pear","Marquise","Heart"},{"D","E","F","G","H","I","J","K","L","M"},{"FL","IF","VVS1","VVS2","VS1","VS2","SI1","SI2","I1"},{"Excellent","Very Good","Good","Fair","Poor"},{"RON","EUR","USD"}};
 String[] fields={"Sursă","Tip","Formă","Culoare","Claritate","Tăietură","Monedă"};
 for(int j=0;j<choices.length;j++){label33(panel,fields[j],13,0xFFE8D6B5);android.widget.Spinner sp=new android.widget.Spinner(this);android.widget.ArrayAdapter<String> ad=new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,choices[j]);sp.setAdapter(ad);panel.addView(sp);if(j==3)sp.setSelection(3);if(j==4)sp.setSelection(4);}
 label33(panel,"Carate (ct)",14,0xFFE8D6B5);android.widget.EditText weight=new android.widget.EditText(this);weight.setInputType(8194);weight.setText("1");panel.addView(weight);TextView result=label33(panel,"",15,0xFFE8D6B5);Button calc=new Button(this);calc.setText(tr36("Calculează","Calculate"));panel.addView(calc);calc.setOnClickListener(w->{try{double ct=Double.parseDouble(weight.getText().toString().replace(',','.'));if(!Double.isFinite(ct)||ct<=0)throw new IllegalArgumentException();result.setText(String.format(java.util.Locale.getDefault(),"%.3f g · %s",ct*0.2,tr36("Preț indisponibil","Price unavailable")));}catch(Exception e){result.setText(tr36("Greutate invalidă","Invalid weight"));}});});}
 }
'''+t[a:]
s.write_text(t)
