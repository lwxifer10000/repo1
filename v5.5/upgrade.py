from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 46; versionName '5.5-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
assert 'void show33(int tab){' in t
t=t.replace('void show33(int tab){','void show33(int tab){if(tab==0&&home33!=null)home33.post(()->gems55(home33));')
a=t.rfind('}')
t=t[:a]+r'''
 String[] gemsNames55(){return new String[]{tr36("Diamant","Diamond"),tr36("Rubin","Ruby"),tr36("Smarald","Emerald"),tr36("Safir","Sapphire"),tr36("Alexandrit","Alexandrite"),tr36("Cupru","Copper")};}
 void gems55(android.view.View root){
 if(root.findViewWithTag("gems55")!=null)return;
 LinearLayout target=null;
 if(root instanceof android.widget.ScrollView){android.view.View child=((android.widget.ScrollView)root).getChildAt(0);if(child instanceof LinearLayout)target=(LinearLayout)child;}
 if(target==null&&root instanceof LinearLayout)target=(LinearLayout)root;
 if(target==null)return;
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setTag("gems55");panel.setPadding(dp(12),dp(12),dp(12),dp(12));
 android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF101010);bg.setCornerRadius(dp(18));bg.setStroke(dp(1),0xFFEAC875);panel.setBackground(bg);
 LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(10),dp(8),dp(10),dp(12));target.addView(panel,lp);
 LinearLayout body=new LinearLayout(this);body.setOrientation(1);
 button33(panel,tr36("◇ Pietre prețioase și cupru","◇ Gemstones and copper"),()->{boolean open=body.getVisibility()!=android.view.View.VISIBLE;body.setVisibility(open?android.view.View.VISIBLE:android.view.View.GONE);prefs.edit().putBoolean("gems55open",open).apply();});
 panel.addView(body);body.setVisibility(prefs.getBoolean("gems55open",true)?android.view.View.VISIBLE:android.view.View.GONE);
 int[] colors={0xFFD5E9FF,0xFFE62B4F,0xFF1CB77C,0xFF4267EA,0xFF8C64B9,0xFFB87333};
 String[] names=gemsNames55();
 for(int i=0;i<names.length;i++){final int k=i;Button b=button33(body,(i==5?"Cu":"◆")+"  "+names[i]+"  ·  "+tr36("Calculator","Calculator"),()->gemCalc55(k));b.setTextColor(colors[i]);}
 }
 void gemCalc55(int k){
 LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(16),dp(8),dp(16),dp(8));
 String[] units={"RON","EUR","USD"};android.widget.Spinner unit=new android.widget.Spinner(this);unit.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"lei · RON","€ · EUR","$ · USD"}));c.addView(unit);
 android.widget.EditText weight=new android.widget.EditText(this),price=new android.widget.EditText(this);for(android.widget.EditText e:new android.widget.EditText[]{weight,price}){e.setInputType(8194);c.addView(e);}
 weight.setHint(k==5?tr36("Greutate în grame","Weight in grams"):tr36("Greutate în carate","Weight in carats"));price.setHint(k==5?tr36("Preț pe gram","Price per gram"):tr36("Preț per carat","Price per carat"));
 weight.setText(prefs.getString("gem55w"+k,""));price.setText(prefs.getString("gem55p"+k,""));unit.setSelection(prefs.getInt("gem55u"+k,0));
 if(k!=5){android.widget.Spinner origin=new android.widget.Spinner(this);origin.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{tr36("Naturală","Natural"),tr36("Laborator","Lab-grown")}));c.addView(origin);origin.setSelection(prefs.getInt("gem55origin"+k,0));origin.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int i,long id){prefs.edit().putInt("gem55origin"+k,i).apply();}});
 android.widget.EditText details=new android.widget.EditText(this);details.setHint(tr36("Culoare, claritate, tăietură, certificat","Color, clarity, cut, certificate"));details.setText(prefs.getString("gem55details"+k,""));c.addView(details);details.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int n,int f){}public void onTextChanged(CharSequence s,int a,int b,int n){prefs.edit().putString("gem55details"+k,s.toString()).apply();}public void afterTextChanged(android.text.Editable e){}});}
 TextView result=new TextView(this);result.setTextColor(0xFFEAC875);result.setTextSize(22);c.addView(result);
 Runnable calc=()->{try{double w=Double.parseDouble(weight.getText().toString().replace(',','.')),v=Double.parseDouble(price.getText().toString().replace(',','.'));if(w<0||v<0||!Double.isFinite(w*v))throw new IllegalArgumentException();result.setText(String.format(java.util.Locale.getDefault(),"%.2f %s",w*v,units[unit.getSelectedItemPosition()]));prefs.edit().putString("gem55w"+k,weight.getText().toString()).putString("gem55p"+k,price.getText().toString()).putInt("gem55u"+k,unit.getSelectedItemPosition()).apply();}catch(Exception e){result.setText("—");}};
 button33(c,tr36("Calculează și salvează","Calculate and save"),calc);calc.run();
 TextView note=new TextView(this);note.setText(tr36("Estimare manuală, nu cotație spot.","Manual estimate, not a spot quote."));c.addView(note);
 android.widget.ScrollView scroll=new android.widget.ScrollView(this);scroll.addView(c);new ThemedBuilder(this).setTitle(gemsNames55()[k]).setView(scroll).setPositiveButton(tr36("Închide","Close"),null).show();
 }
'''+t[a:]
s.write_text(t)
