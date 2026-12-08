from pathlib import Path
import re
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 10; versionName '1.9'","versionCode 11; versionName '2.0'")
s=j/"Spot.java"
edit(s,'styleButtons(page);','''styleButtons(page);
 for(int k=page.getChildCount()-1;k>=0;k--){android.view.View child=page.getChildAt(k);if(child instanceof TextView){String label=((TextView)child).getText().toString().trim();if(label.equals("Istoric")||label.startsWith("Sursa selectată · verificare spot")||label.startsWith("Frecvența datelor")||label.startsWith("Metal Prices · GPL"))page.removeViewAt(k);}}
 flash.postDelayed(new Runnable(){int index=0;public void run(){if(isFinishing()||isDestroyed())return;flash.setTextColor(rows[index%4].getCurrentTextColor());index++;flash.postDelayed(this,1000);}},1000);''')
h=j/"History.java"
edit(h,'hideMetalSelectors(p);','''hideMetalSelectors(p);
 p.post(()->hideMetalSelectors(p));''')
t=h.read_text()
t=re.sub(r'if\(label\.matches\("[^"]+"\)\)v\.setVisibility', 'if(label.matches("(?iu).*(aur|argint|paladiu|platină|platina|gold|silver|palladium|platinum|GC=F|SI=F|PA=F|PL=F).*"))v.setVisibility',t)
h.write_text(t)
edit(h,'fx.setOnClickListener(v->new AlertDialog.Builder(a).setTitle("Monedă grafic").setItems(new String[]{"USD","EUR","RON"},(d,i)->{currency=new String[]{"USD","EUR","RON"}[i];fx.setText(currency+" ▾");if(selected>=0)load(selected);}).show());','''fx.setOnClickListener(v->{
 android.app.Dialog dialog=new android.app.Dialog(a);LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);panel.setPadding(a.dp(20),a.dp(20),a.dp(20),a.dp(20));
 android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF08090B);bg.setCornerRadius(a.dp(24));bg.setStroke(a.dp(1),0xFFEAC875);panel.setBackground(bg);
 TextView title=new TextView(a);title.setText("Monedă grafic");title.setTextColor(0xFFEAC875);title.setTextSize(22);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);panel.addView(title);
 for(String unit:new String[]{"USD","EUR","RON"}){Button option=new Button(a);option.setText((currency.equals(unit)?"✓  ":"")+unit);panel.addView(option);option.setOnClickListener(w->{currency=unit;fx.setText(unit+" ▾");dialog.dismiss();if(selected>=0)load(selected);});}
 a.styleButtons(panel);dialog.setContentView(panel);dialog.show();dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));dialog.getWindow().setLayout((int)(a.getResources().getDisplayMetrics().widthPixels*.86),-2);
 });''')
# Hide selector regardless of initial label, by its known futures ticker after load.
edit(h,'cursor=-1;zoom=1;center=1;updateStats();String label=prefix+','cursor=-1;zoom=1;center=1;updateStats();String label=prefix+')
res=p/"src/main/res/drawable"
res.mkdir(parents=True,exist_ok=True)
(res/"metal_prices_icon.xml").write_text("""<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
<path android:fillColor="#101217" android:pathData="M18,4 H90 Q104,4 104,18 V90 Q104,104 90,104 H18 Q4,104 4,90 V18 Q4,4 18,4"/>
<path android:strokeColor="#EAC875" android:strokeWidth="2" android:fillColor="#00000000" android:pathData="M18,9 H90 Q99,9 99,18 V90 Q99,99 90,99 H18 Q9,99 9,90 V18 Q9,9 18,9"/>
<path android:fillColor="#B88A35" android:pathData="M18,70 L24,55 H40 L46,70 Z"/><path android:fillColor="#F4D783" android:pathData="M24,55 H40 L36,61 H21 Z"/>
<path android:fillColor="#A6ADB8" android:pathData="M48,70 L54,55 H70 L76,70 Z"/><path android:fillColor="#E4E8EF" android:pathData="M54,55 H70 L66,61 H51 Z"/>
<path android:fillColor="#8193A5" android:pathData="M32,88 L38,73 H54 L60,88 Z"/><path android:fillColor="#B9CAD9" android:pathData="M38,73 H54 L50,79 H35 Z"/>
<path android:fillColor="#B8C6C9" android:pathData="M62,88 L68,73 H84 L90,88 Z"/><path android:fillColor="#E6F0F0" android:pathData="M68,73 H84 L80,79 H65 Z"/>
<path android:strokeColor="#F4D783" android:strokeWidth="4" android:strokeLineCap="round" android:strokeLineJoin="round" android:fillColor="#00000000" android:pathData="M22,45 L39,32 L52,40 L78,19 M66,19 H78 V31"/>
</vector>""")
manifest=p/"src/main/AndroidManifest.xml"
t=manifest.read_text()
t=re.sub(r'android:icon="[^"]+"','android:icon="@drawable/metal_prices_icon"',t)
t=re.sub(r'android:roundIcon="[^"]+"','android:roundIcon="@drawable/metal_prices_icon"',t)
if 'android:icon=' not in t:t=t.replace('<application','<application android:icon="@drawable/metal_prices_icon"',1)
manifest.write_text(t)
