from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 90; versionName '10.1-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index('daily92.setOnClickListener(v->')
b=t.index('dailyPanels92[m]=dailyPanel92;',a)+len('dailyPanels92[m]=dailyPanel92;')
t=t[:a]+'''daily92.setOnClickListener(v->showDaily101(m));dailyPanels92[m]=null;d.removeView(dailyPanel92);'''+t[b:]
a=t.rfind('}')
t=t[:a]+'''
 void showDaily101(int m){
 android.app.Dialog dialog=new android.app.Dialog(this);
 android.widget.ScrollView scroll=new android.widget.ScrollView(this);
 LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(16),dp(16),dp(16),dp(16));content.setBackground(frame84(0xFF101010,0xFF65543A,20));
 scroll.setFillViewport(true);scroll.addView(content,new android.widget.ScrollView.LayoutParams(-1,-2));
 LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);content.addView(header,new LinearLayout.LayoutParams(-1,-2));
 Button back=new Button(this);back.setText(tr36("Înapoi","Back"));historyButton90(back,false);back.setCompoundDrawables(backIcon92(),null,null,null);header.addView(back,new LinearLayout.LayoutParams(-2,dp(44)));back.setOnClickListener(v->dialog.dismiss());
 android.view.View space=new android.view.View(this);header.addView(space,new LinearLayout.LayoutParams(0,1,1));label33(header,currency+"/g",14,0xFFE8D6B5);
 label33(content,metalName54(m),22,0xFFE8D6B5);
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(8),dp(12),dp(8),dp(12));content.addView(panel,new LinearLayout.LayoutParams(-1,-2));dailyRows92(panel,m);
 if(panel.getChildCount()>0){android.view.View h=panel.getChildAt(0);h.setOnClickListener(null);if(h instanceof LinearLayout){LinearLayout row=(LinearLayout)h;for(int i=row.getChildCount()-1;i>=0;i--){android.view.View child=row.getChildAt(i);if(!(child instanceof TextView)&&!(child instanceof LinearLayout))row.removeViewAt(i);}}}
 dialog.setContentView(scroll);dialog.show();if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setLayout(-1,-1);}
 }
'''+t[a:]
s.write_text(t)
