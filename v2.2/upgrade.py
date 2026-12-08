from pathlib import Path
import re
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 12; versionName '2.1'","versionCode 13; versionName '2.2'")
s=j/"Spot.java"
t=s.read_text()
t=re.sub(r',\s*"GBP"\s*,\s*"CAD"\s*,\s*"AUD"', '',t)
t=t.replace('Introdu o greutate validă','')
# Use the same custom panel for list dialogs, retaining the original callbacks.
t=t.replace('new ThemedBuilder(this).setTitle("Sursă cotații").setItems(providers,','new ThemedBuilder(this).setTitle("Sursă cotații").setItems(providers,')
s.write_text(t)
edit(s,'ThemedBuilder(android.content.Context context){super(context);}','''String panelTitle="";CharSequence[] choices;android.content.DialogInterface.OnClickListener choiceListener;
 ThemedBuilder(android.content.Context context){super(context);}
 @Override public AlertDialog.Builder setTitle(CharSequence title){panelTitle=title.toString();return super.setTitle(title);}
 @Override public AlertDialog.Builder setItems(CharSequence[] items,android.content.DialogInterface.OnClickListener listener){choices=items;choiceListener=listener;return super.setItems(items,listener);}''')
edit(s,'@Override public AlertDialog show(){AlertDialog dialog=super.show();decorateDialog(dialog);return dialog;}','''@Override public AlertDialog show(){
 if(choices==null){AlertDialog dialog=super.show();decorateDialog(dialog);return dialog;}
 LinearLayout panel=new LinearLayout(Spot.this);panel.setOrientation(1);panel.setPadding(dp(20),dp(20),dp(20),dp(20));
 TextView title=new TextView(Spot.this);title.setText(panelTitle);title.setTextSize(22);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);title.setTextColor(0xFFEAC875);panel.addView(title);
 AlertDialog dialog=new AlertDialog.Builder(Spot.this).setView(panel).create();
 for(int i=0;i<choices.length;i++){final int index=i;Button option=new Button(Spot.this);String name=choices[i].toString();option.setText((name.equals(currency)||name.equals(providers[provider])?"✓  ":"")+name);panel.addView(option);option.setOnClickListener(v->{dialog.dismiss();choiceListener.onClick(dialog,index);});}
 styleButtons(panel);dialog.show();decorateDialog(dialog);return dialog;
 }''')
edit(s,'e.setPadding(dp(12),dp(12),dp(12),dp(12));','''e.setPadding(dp(16),dp(16),dp(16),dp(16));if(e.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams){android.view.ViewGroup.MarginLayoutParams lp=(android.view.ViewGroup.MarginLayoutParams)e.getLayoutParams();lp.setMargins(dp(20),dp(16),dp(20),dp(16));e.setLayoutParams(lp);}''')
# Store successful quote observations locally, scoped by provider, currency and metal.
edit(s,'    void setMetalText(TextView view,String value){','''    void recordWeekly(int source,String base,String raw){
 try{org.json.JSONObject rates=new org.json.JSONObject(raw).getJSONObject("rates");long now=System.currentTimeMillis();long day=now/86400000L;
 for(String code:codes){double price=rates.optDouble(base+code,Double.NaN);if(!Double.isFinite(price)||price<=0)continue;String prefix="week:"+source+":"+base+":"+code+":";
 prefs.edit().putString(prefix+day,Double.toString(price)).apply();
 for(long old=day-30;old<day-14;old++)prefs.edit().remove(prefix+old).apply();
 }}catch(Exception ignored){}
 }
 String weekly(int metal){
 long day=System.currentTimeMillis()/86400000L;String prefix="week:"+provider+":"+currency+":"+codes[metal]+":";
 try{String current=prefs.getString(prefix+day,null),previous=prefs.getString(prefix+(day-7),null);if(current==null||previous==null)return "· Date insuficiente (7 zile)";
 double change=(Double.parseDouble(current)/Double.parseDouble(previous)-1)*100;
 return (Math.abs(change)<0.000001?"=":change>0?"↑":"↓")+" "+String.format(java.util.Locale.ROOT,"%+.2f%%",change)+" · 7 zile";
 }catch(Exception e){return "· Date insuficiente (7 zile)";}
 }
    void setMetalText(TextView view,String value){''')
edit(s,'view.setText(span);','''int metal=-1;for(int i=0;i<rows.length;i++)if(rows[i]==view)metal=i;
 if(metal<0){view.setText(span);return;}
 String trend=weekly(metal);android.text.SpannableStringBuilder full=new android.text.SpannableStringBuilder(span);int start=full.length();full.append("\\n").append(trend);
 full.setSpan(new android.text.style.ForegroundColorSpan(trend.startsWith("↑")?0xFF36C778:trend.startsWith("↓")?0xFFE05252:0xFF999999),start,full.length(),33);
 full.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),start,full.length(),33);view.setText(full);''')
t=s.read_text()
# Record only newly fetched data at the successful cache write, not cached display data.
t=t.replace('prefs.edit().putString("p"+source+base,result)', 'prefs.edit().putString("p"+source+base,result)')
# Insert before the cache write statement without changing its conditional scope.
t=re.sub(r'(prefs\.edit\(\)\.putString\("p"\+source\+base,result\)\.apply\(\);)',r'{\1recordWeekly(source,base,result);}',t)
s.write_text(t)
