from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 104; versionName '11.5-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
# Actual visible custom menu, not just the hidden spinner.
anchor="if(sourceMenu110||currencyMenu110){"
assert anchor in t
t=t.replace(anchor,"if(metalMenu115(choices)){metalChoices115(panel,dialog,choices,choiceListener);}else "+anchor,1)
# Compact all form controls in the shared dialog decoration.
m=re.search(r'void\s+decorateDialog\s*\(\s*AlertDialog\s+(\w+)\s*\)\s*\{',t)
if m:
 pos=m.end()
 t=t[:pos]+"final AlertDialog compact115="+m.group(1)+";if(compact115.getWindow()!=null)compact115.getWindow().getDecorView().post(()->compactForm115(compact115.getWindow().getDecorView()));"+t[pos:]
t=t.replace("new android.app.DatePickerDialog(this,(picker,y,m,d)->","new android.app.DatePickerDialog(new android.view.ContextThemeWrapper(this,R.style.PurchaseCalendar115),(picker,y,m,d)->")
a=t.rfind('}')
t=t[:a]+'''
 int metalIndex115(String name){String n=name.trim().toLowerCase(java.util.Locale.ROOT);String[][] names={{"aur","gold"},{"argint","silver"},{"paladiu","palladium"},{"platină","platinum"}};for(int i=0;i<4;i++)for(String x:names[i])if(n.equals(x))return i;return -1;}
 boolean metalMenu115(CharSequence[] choices){if(choices.length!=4)return false;for(CharSequence x:choices)if(metalIndex115(x.toString())<0)return false;return true;}
 void metalChoices115(LinearLayout panel,AlertDialog dialog,CharSequence[] choices,android.content.DialogInterface.OnClickListener listener){
 for(int i=0;i<choices.length;i++){final int k=i;int metal=metalIndex115(choices[i].toString());Button b=new Button(this);b.setText(new String[]{tr36("Aur","Gold"),tr36("Argint","Silver"),tr36("Paladiu","Palladium"),tr36("Platină","Platinum")}[metal]);compactOption88(panel,b,false);android.graphics.drawable.Drawable badge=badge77(metal);badge.setBounds(0,0,dp(26),dp(26));b.setCompoundDrawables(badge,null,null,null);b.setCompoundDrawablePadding(dp(9));b.setOnClickListener(v->{dialog.dismiss();listener.onClick(dialog,k);});}
 }
 void compactForm115(android.view.View root){
 if(root instanceof EditText){EditText e=(EditText)root;e.setTextSize(14);e.setMinHeight(dp(44));e.setMinimumHeight(dp(44));e.setPadding(dp(12),dp(7),dp(12),dp(7));e.setBackground(frame84(0xFF101010,0xFF514534,10));android.view.ViewGroup.LayoutParams lp=e.getLayoutParams();if(lp instanceof android.view.ViewGroup.MarginLayoutParams){android.view.ViewGroup.MarginLayoutParams m=(android.view.ViewGroup.MarginLayoutParams)lp;m.topMargin=dp(3);m.bottomMargin=dp(3);m.height=-2;e.setLayoutParams(m);}}
 else if(root instanceof Button){Button b=(Button)root;String name=b.getText().toString().trim();int metal=metalIndex115(name);String code=name.contains("RON")?"RON":name.contains("EUR")?"EUR":name.contains("USD")?"USD":"";if(metal>=0||!code.isEmpty()){b.setTextColor(0xFFE8D6B5);b.setTextSize(14);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setPadding(dp(12),dp(4),dp(12),dp(4));b.setBackground(frame84(0xFF191919,0xFF514534,12));android.graphics.drawable.Drawable d=metal>=0?badge77(metal):icon84(false);d.setBounds(0,0,dp(26),dp(26));b.setCompoundDrawables(d,null,null,null);b.setCompoundDrawablePadding(dp(8));}}
 else if(root instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)root;for(int i=0;i<group.getChildCount();i++)compactForm115(group.getChildAt(i));}
 }
'''+t[a:]
s.write_text(t)
res=p/"src/main/res/values/purchase_calendar115.xml"
res.parent.mkdir(parents=True, exist_ok=True)
res.write_text("""<resources><style name="PurchaseCalendar115" parent="android:style/Theme.Material.Dialog.Alert"><item name="android:colorAccent">#C6A575</item><item name="android:colorBackground">#141518</item><item name="android:colorPrimary">#211C14</item><item name="android:textColorPrimary">#E8D6B5</item></style></resources>""")
