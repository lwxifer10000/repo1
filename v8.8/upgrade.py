from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 77; versionName '8.8-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
t=t.replace("%+.2f%% · 7S","%+.2f%%")
t=t.replace('history85.setText(tr36("Istoric  ›","History  ›"));','history85.setText(tr36("Istoric","History"));history85.setCompoundDrawables(historyIcon88(),null,null,null);')
a=t.index("if(choices==null)",t.index("class ThemedBuilder"))
b=t.index("styleButtons(panel);dialog.show();decorateDialog(dialog);return dialog;",a)
part=t[a:b]
part=part.replace("panel.setPadding(dp(20),dp(20),dp(20),dp(20))","panel.setPadding(dp(14),dp(12),dp(14),dp(12))").replace("title.setTextSize(22)","title.setTextSize(18)")
part=part.replace("panel.addView(option);","compactOption88(panel,option,name.equals(currency)||name.equals(providers[provider]));")
t=t[:a]+part+t[b:].replace("styleButtons(panel);dialog.show();decorateDialog(dialog);return dialog;","dialog.show();decorateDialog(dialog);return dialog;",1)
a=t.index("void purity86(");b=t.index("int start86(",a)
part=t[a:b].replace("dp(18),dp(18),dp(18),dp(18)","dp(14),dp(12),dp(14),dp(12)").replace("22,0xFFE8D6B5","18,0xFFE8D6B5").replace("dp(56)*options.length","dp(44)*options.length").replace("dp(48)","dp(40)").replace("dp(4),0,dp(4)","dp(2),0,dp(2)").replace("list.addView(option,lp);","list.addView(option,lp);option.setTextSize(13);option.setMinHeight(0);option.setMinimumHeight(0);option.setPadding(dp(10),0,dp(10),0);")
t=t[:a]+part+t[b:]
a=t.rfind("}")
t=t[:a]+'''
 void compactOption88(LinearLayout panel,Button b,boolean selected){b.setAllCaps(false);b.setTextSize(13);b.setTextColor(0xFFE8D6B5);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(10),0,dp(10),0);b.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);b.setElevation(0);b.setStateListAnimator(null);b.setBackground(frame84(selected?0xFF292319:0xFF191919,selected?0xFFA88B58:0xFF302A20,9));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(40));lp.setMargins(0,dp(2),0,dp(2));panel.addView(b,lp);}
 android.graphics.drawable.Drawable historyIcon88(){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/28f,getBounds().height()/28f);p.setColor(0xFF393020);c.drawRoundRect(0,0,28,28,6,6,p);android.graphics.drawable.Drawable icon=icon85(false);icon.setBounds(4,4,24,24);icon.draw(c);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(26),dp(26));return d;}
'''+t[a:]
s.write_text(t)
