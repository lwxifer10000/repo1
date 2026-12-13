from pathlib import Path
import re
s=Path("SpotPatru/app/src/main/java/ro/spotpatru/Spot.java")
t=s.read_text()
# Replace the shared purchase/alert spinner adapter, preserving selection indices.
pattern=r'\b(\w+)\.setAdapter\(new (?:android\.widget\.)?ArrayAdapter<String>\(this,android\.R\.layout\.simple_spinner_dropdown_item,metals\)\);'
t,n=re.subn(pattern,r'\1.setAdapter(metalAdapter114());',t)
assert n, "Metal spinner adapter not found"
a=t.rfind('}')
t=t[:a]+'''
 android.widget.ArrayAdapter<String> metalAdapter114(){
 String[] names={tr36("Aur","Gold"),tr36("Argint","Silver"),tr36("Paladiu","Palladium"),tr36("Platină","Platinum")};
 return new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names){
 android.view.View item114(int position){
 LinearLayout row=new LinearLayout(Spot.this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(6),dp(10),dp(6));row.setBackground(frame84(0xFF171717,0xFF39332A,12));
 ImageView icon=new ImageView(Spot.this);icon.setImageDrawable(badge77(position));row.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));
 TextView label=new TextView(Spot.this);label.setText(getItem(position));label.setTextColor(0xFFE8D6B5);label.setTextSize(15);label.setPadding(dp(12),0,0,0);row.addView(label,new LinearLayout.LayoutParams(-1,-2));return row;
 }
 @Override public android.view.View getView(int position,android.view.View convert,android.view.ViewGroup parent){return item114(position);}
 @Override public android.view.View getDropDownView(int position,android.view.View convert,android.view.ViewGroup parent){return item114(position);}
 };
 }
'''+t[a:]
s.write_text(t)
