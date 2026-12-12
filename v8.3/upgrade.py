from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 72; versionName '8.3-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
# Hide legacy calculator containers while preserving existing refresh references.
a=t.index(' void collapseCalc62(')
b=t.index('card.setTag("calc62:"+key);',a)
t=t[:b]+t[b:].replace('card.setTag("calc62:"+key);','card.setTag("calc62:"+key);card.setVisibility(android.view.View.GONE);',1)
# Build per-metal calculator once; refresh only its result.
t=t.replace('if(d==null)return;d.removeAllViews();','if(d==null)return;if(calcResult83[m]!=null){calculate83(m);return;}d.removeAllViews();')
anchor='button33(d,tr36("Istoric","History"),()->showMetalHistory(m));'
assert anchor in t
t=t.replace(anchor,anchor+'''
 label33(d,tr36("Calculator","Calculator"),17,0xFFE8D6B5);
 LinearLayout line83=new LinearLayout(this);line83.setGravity(android.view.Gravity.CENTER_VERTICAL);d.addView(line83);
 EditText weight83=new EditText(this);weight83.setSingleLine(true);weight83.setInputType(8194);weight83.setTextSize(16);weight83.setHint(tr36("Greutate (g)","Weight (g)"));line83.addView(weight83,new LinearLayout.LayoutParams(0,-2,1));calcWeight83[m]=weight83;
 Spinner purity83=new Spinner(this);String[] options83=java.util.Arrays.copyOfRange(purityNames32[m],1,purityNames32[m].length);ArrayAdapter<String> adapter83=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,options83);adapter83.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);purity83.setAdapter(adapter83);line83.addView(purity83,new LinearLayout.LayoutParams(dp(110),-2));calcPurity83[m]=purity83;
 calcResult83[m]=label33(d,"—",24,0xFFE8D6B5);
 weight83.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){calculate83(m);}public void afterTextChanged(android.text.Editable e){}});
 purity83.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> a,android.view.View v,int pos,long id){calculate83(m);}public void onNothingSelected(android.widget.AdapterView<?> a){}});calculate83(m);
''')
a=t.rfind('}')
t=t[:a]+'''
 EditText[] calcWeight83=new EditText[4];Spinner[] calcPurity83=new Spinner[4];TextView[] calcResult83=new TextView[4];
 void calculate83(int m){if(calcResult83[m]==null)return;try{double w=Double.parseDouble(calcWeight83[m].getText().toString().replace(',','.'));int k=calcPurity83[m].getSelectedItemPosition()+1;double q=new org.json.JSONObject(cached44(currency)).getJSONObject("rates").getDouble(currency+codes[m])/31.1034768;double value=w*q*purityValues32[m][k]/1000;calcResult83[m].setText(w>=0&&q>0&&Double.isFinite(value)?String.format(java.util.Locale.getDefault(),"%.2f %s",value,currency):"—");}catch(Exception e){calcResult83[m].setText("—");}}
'''+t[a:]
s.write_text(t)
