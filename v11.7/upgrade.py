from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 106; versionName '11.7-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index(" void metalChoices115(")
b=t.index(" String menuCurrency116",a)
t=t[:a]+'''
 void metalChoices115(LinearLayout panel,AlertDialog dialog,CharSequence[] choices,android.content.DialogInterface.OnClickListener listener){
 if(panel.getChildCount()>0&&panel.getChildAt(0) instanceof TextView){TextView title=(TextView)panel.getChildAt(0);title.setText(tr36("Selectează metalul","Select metal"));title.setGravity(android.view.Gravity.CENTER);title.setCompoundDrawables(null,badge77(Math.max(0,selectedMetal117)),null,null);title.setCompoundDrawablePadding(dp(6));}
 for(int i=0;i<choices.length;i++){final int k=i;int metal=metalIndex115(choices[i].toString());boolean selected=metal==selectedMetal117;LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(10),0,dp(10),0);row.setBackground(frame84(selected?0xFF30291D:0xFF202020,selected?0xFFC5AA76:0xFF343434,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(42));lp.setMargins(0,dp(3),0,dp(3));panel.addView(row,lp);ImageView icon=new ImageView(this);icon.setImageDrawable(badge77(metal));row.addView(icon,new LinearLayout.LayoutParams(dp(28),dp(28)));TextView label=new TextView(this);label.setText(choices[i]);label.setTextColor(0xFFE8D6B5);label.setTextSize(14);label.setPadding(dp(9),0,0,0);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));TextView tick=new TextView(this);tick.setText(selected?"✓":"○");tick.setTextColor(0xFFE8D6B5);tick.setGravity(android.view.Gravity.CENTER);row.addView(tick,new LinearLayout.LayoutParams(dp(24),-2));row.setOnClickListener(v->{selectedMetal117=metal;dialog.dismiss();listener.onClick(dialog,k);});}
 panel.post(()->{if(dialog.getWindow()!=null)dialog.getWindow().setLayout(Math.min(dp(310),(int)(getResources().getDisplayMetrics().widthPixels*.88)),-2);});
 }
 int selectedMetal117=0;
'''+t[b:]
t=t.replace('if(metalMenu115(choices)){metalChoices115(panel,dialog,choices,choiceListener);}', 'if(metalMenu115(choices)){metalChoices115(panel,dialog,choices,choiceListener);}')
# Capture current visible metal on touch without replacing existing click handler.
t=t.replace('uniform116(b);badge116(b);','uniform116(b);badge116(b);if(metalIndex115(name)>=0)b.setOnTouchListener((v,event)->{selectedMetal117=metalIndex115(b.getText().toString().trim());return false;});')
# Center purchase dialog title, retain original title and actions.
t=t.replace('void compactForm115(android.view.View root){','void compactForm115(android.view.View root){if(root instanceof TextView&&!(root instanceof Button)&&!(root instanceof EditText)){TextView title=(TextView)root;String name=title.getText().toString();if(name.equals(tr36("Adaugă achiziție","Add purchase"))||name.equals(tr36("Editează achiziția","Edit purchase"))){title.setGravity(android.view.Gravity.CENTER);title.setCompoundDrawables(null,icon84(false),null,null);title.setCompoundDrawablePadding(dp(5));}}')
# Run after the existing portfolio styling, preserving all listeners and values.
t=t.replace('stylePortfolio113(extra33);','stylePortfolio113(extra33);if(tab33==1&&extra33!=null)portfolio117(extra33);')
a=t.rfind('}')
t=t[:a]+'''
 void portfolio117(LinearLayout root){
 for(int i=0;i<root.getChildCount();i++){android.view.View v=root.getChildAt(i);if(v instanceof LinearLayout)portfolioCard117((LinearLayout)v);else if(v instanceof TextView&&!(v instanceof Button)){TextView label=(TextView)v;if(label.getText().toString().equals(tr36("Portofoliul meu","My portfolio"))){label.setGravity(android.view.Gravity.CENTER);label.setTextColor(0xFFE8D6B5);label.setTextSize(19);label.setCompoundDrawables(null,icon84(false),null,null);}}}
 }
 void portfolioCard117(LinearLayout card){
 if(card.getOrientation()!=1)return;
 java.util.ArrayList<TextView> metrics=new java.util.ArrayList<>();Button edit=null,delete=null;
 for(int i=0;i<card.getChildCount();i++){android.view.View child=card.getChildAt(i);if(child instanceof Button){Button b=(Button)child;String n=b.getText().toString().toLowerCase(java.util.Locale.ROOT);if(n.contains("editeaz")||n.contains("edit"))edit=b;if(n.contains("șterge")||n.contains("delete"))delete=b;int metal=metalIndex115(n.replace("▲","").replace("▼","").replace("▴","").replace("▾","").trim());if(metal>=0){android.graphics.drawable.Drawable d=badge77(metal);d.setBounds(0,0,dp(28),dp(28));b.setCompoundDrawables(d,null,null,null);b.setCompoundDrawablePadding(dp(8));}b.setMinimumHeight(dp(40));b.setMinHeight(dp(40));}
 else if(child instanceof TextView){TextView v=(TextView)child;String n=v.getText().toString();v.setPadding(dp(5),dp(4),dp(5),dp(4));if(n.startsWith(tr36("Achiziție:","Purchase:"))||n.startsWith(tr36("Prag rentabilitate:","Break-even:"))||n.startsWith(tr36("Valoare:","Value:"))||n.startsWith(tr36("Profit / pierdere:","Profit / loss:"))||n.startsWith(tr36("Capital investit:","Invested capital:")))metrics.add(v);if(n.startsWith(tr36("Profit / pierdere:","Profit / loss:")))v.setTextColor(n.contains("-")||n.contains("−")?0xFFE56B75:0xFF66C99A);if(n.equals(tr36("Valoare totală actuală","Current total value")))v.setGravity(android.view.Gravity.CENTER);}
 }
 if(metrics.size()>=2){int at=card.indexOfChild(metrics.get(0));for(TextView v:metrics)card.removeView(v);for(int i=0;i<metrics.size();i+=2){LinearLayout row=new LinearLayout(this);card.addView(row,at++,new LinearLayout.LayoutParams(-1,-2));for(int j=i;j<Math.min(i+2,metrics.size());j++){TextView v=metrics.get(j);v.setTextSize(13);v.setPadding(dp(9),dp(9),dp(9),dp(9));v.setBackground(frame84(0xFF191919,0xFF39332A,10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(2),dp(3),dp(2),dp(3));row.addView(v,lp);}}}
 if(edit!=null&&delete!=null){int at=Math.min(card.indexOfChild(edit),card.indexOfChild(delete));card.removeView(edit);card.removeView(delete);LinearLayout row=new LinearLayout(this);card.addView(row,at,new LinearLayout.LayoutParams(-1,-2));for(Button b:new Button[]{edit,delete}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(42),1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(b,lp);}delete.setTextColor(0xFFD97979);}
 }
'''+t[a:]
s.write_text(t)
