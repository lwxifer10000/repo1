from pathlib import Path
p=Path("SpotPatru/app")
s=p/"src/main/java/ro/spotpatru/Spot.java"
def edit(path,a,b):
 t=path.read_text()
 assert a in t,a
 path.write_text(t.replace(a,b))
edit(p/"build.gradle","versionCode 13; versionName '2.2'","versionCode 14; versionName '2.3'")
edit(s,'prefix+(day-7)','prefix+(day-3)')
edit(s,'7 zile','3 zile')
edit(s,'for(int which:new int[]{-1,-2,-3}){Button b=dialog.getButton(which);if(b!=null)styleButtons(b);}','''for(int which:new int[]{-1,-2,-3}){Button b=dialog.getButton(which);if(b!=null){styleButtons(b);b.setMinWidth(dp(104));b.setPadding(dp(12),dp(8),dp(12),dp(8));}}
 Button positive=dialog.getButton(-1),negative=dialog.getButton(-2);
 if(positive!=null&&negative!=null&&positive.getParent()==negative.getParent()&&positive.getParent() instanceof LinearLayout){
 LinearLayout bar=(LinearLayout)positive.getParent();bar.removeAllViews();bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(android.view.Gravity.CENTER);bar.setPadding(dp(16),dp(12),dp(16),dp(16));
 for(Button b:new Button[]{negative,positive}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));bar.addView(b,lp);}
 }''')
# Compare available observations within the requested three-day window, explicitly labeling actual elapsed days.
edit(s,'String current=prefs.getString(prefix+day,null),previous=prefs.getString(prefix+(day-3),null);if(current==null||previous==null)return "· Date insuficiente (3 zile)";','''String current=prefs.getString(prefix+day,null),previous=null;int days=3;
 for(;days>=1;days--){previous=prefs.getString(prefix+(day-days),null);if(previous!=null)break;}
 if(current==null||previous==null)return "· Date insuficiente (3 zile)";''')
edit(s,'+" · 3 zile";','+" · "+days+(days==1?" zi":" zile");')
