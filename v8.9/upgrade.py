from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 78; versionName '8.9-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
a=t.index("String v=String.format",t.index("void chart86("));b=t.index("for(int k=0;k<4;k++)",a)
t=t[:a]+t[b:]
a=t.index("if(choices==null)",t.index("class ThemedBuilder"));b=t.index("dialog.show();decorateDialog(dialog);return dialog;",a+len("if(choices==null)"))
# Keep ordinary dialogs unchanged; compact the custom choice branch only.
a=t.index("LinearLayout panel=",a);b=t.index("dialog.show();decorateDialog(dialog);return dialog;",a)
part=t[a:b].replace("dp(14),dp(12),dp(14),dp(12)","dp(10),dp(8),dp(10),dp(8)").replace("title.setTextSize(18)","title.setTextSize(16)")
t=t[:a]+part+t[b:].replace("dialog.show();decorateDialog(dialog);return dialog;","dialog.show();decorateDialog(dialog);compactWidth89(dialog);return dialog;",1)
a=t.index("void purity86(");b=t.index("int start86(",a)
part=t[a:b].replace("dp(14),dp(12),dp(14),dp(12)","dp(10),dp(8),dp(10),dp(8)").replace("18,0xFFE8D6B5","16,0xFFE8D6B5").replace("dp(44)*options.length","dp(36)*options.length").replace("dp(40)","dp(32)").replace("decorateDialog(dialog);","decorateDialog(dialog);compactWidth89(dialog);")
t=t[:a]+part+t[b:]
a=t.index("void compactOption88(");b=t.index("android.graphics.drawable.Drawable historyIcon88(",a)
t=t[:a]+t[a:b].replace("dp(40)","dp(32)")+t[b:]
t=t.replace("history85.setBackground(frame84(0xFF211C14,0xFF65543A,12))","history85.setBackground(frame84(0xFF211B12,0xFFA88B58,24))").replace("history85.setCompoundDrawables(historyIcon88(),null,null,null)","history85.setCompoundDrawables(historyIcon89(),null,null,null)")
a=t.rfind("}")
t=t[:a]+'''
 void compactWidth89(AlertDialog dialog){if(dialog.getWindow()!=null)dialog.getWindow().setLayout(Math.min(dp(280),(int)(getResources().getDisplayMetrics().widthPixels*.78)),-2);}
 android.graphics.drawable.Drawable historyIcon89(){android.graphics.drawable.Drawable d=new android.graphics.drawable.Drawable(){android.graphics.Paint p=new android.graphics.Paint(3);public void draw(android.graphics.Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/28f,getBounds().height()/24f);p.setColor(0xFFD9BE85);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);c.drawLine(3,19,3,5,p);c.drawLine(3,19,21,19,p);android.graphics.Path line=new android.graphics.Path();line.moveTo(6,15);line.lineTo(10,10);line.lineTo(14,13);line.lineTo(20,5);c.drawPath(line,p);p.setColor(0xFF65543A);c.drawLine(26,4,26,20,p);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}};d.setBounds(0,0,dp(28),dp(24));return d;}
'''+t[a:]
s.write_text(t)
