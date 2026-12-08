from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 24; versionName '3.3'","versionCode 25; versionName '3.4'"))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
start=t.index(' nav33=new LinearLayout(this);')
end=t.index(' show33(0);',start)
t=t[:start]+''' nav33=new LinearLayout(this);nav33.setGravity(android.view.Gravity.CENTER);nav33.setPadding(dp(6),dp(6),dp(6),dp(6));
 android.graphics.drawable.GradientDrawable bar=new android.graphics.drawable.GradientDrawable();bar.setColor(0xFF15171A);bar.setCornerRadius(dp(26));bar.setStroke(dp(1),0xFF353535);nav33.setBackground(bar);
 LinearLayout.LayoutParams navParams=new LinearLayout.LayoutParams(-1,dp(82));navParams.setMargins(dp(10),dp(6),dp(10),dp(10));shell33.addView(nav33,navParams);
 for(int i=0;i<3;i++){final int k=i;LinearLayout item=new LinearLayout(this);item.setOrientation(1);item.setGravity(android.view.Gravity.CENTER);nav33.addView(item,new LinearLayout.LayoutParams(0,-1,1));
 android.view.View icon=new android.view.View(this){protected void onDraw(android.graphics.Canvas c){super.onDraw(c);android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(tab33==k?0xFFEAC875:0xFF96999F);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);c.save();c.translate(getWidth()/2f-dp(12),getHeight()/2f-dp(12));c.scale(dp(24)/24f,dp(24)/24f);p.setStrokeWidth(1.7f);android.graphics.Path path=new android.graphics.Path();if(k==0){path.moveTo(3,19);path.lineTo(3,5);path.moveTo(3,19);path.lineTo(21,19);path.moveTo(6,15);path.lineTo(11,10);path.lineTo(15,13);path.lineTo(21,5);c.drawPath(path,p);}else if(k==1){c.drawRoundRect(3,5,21,20,3,3,p);c.drawRoundRect(14,10,22,15,2,2,p);c.drawPoint(17,12.5f,p);}else{path.moveTo(4,17);path.lineTo(6,14);path.lineTo(6,9);path.cubicTo(6,1,18,1,18,9);path.lineTo(18,14);path.lineTo(20,17);path.close();c.drawPath(path,p);c.drawArc(10,18,14,22,0,180,false,p);}c.restore();}};
 item.addView(icon,new LinearLayout.LayoutParams(dp(64),dp(36)));TextView label=new TextView(this);label.setText(new String[]{"Cotații","Portofoliu","Alerte"}[i]);label.setTextSize(12);label.setGravity(android.view.Gravity.CENTER);item.addView(label,new LinearLayout.LayoutParams(-1,-2));item.setOnClickListener(v->show33(k));}
'''+t[end:]
start=t.index(' tab33=tab;for(int i=0;i<4;i++)')
end=t.index('\n if(shell33.getChildCount()',start)
t=t[:start]+''' tab33=tab;for(int i=0;i<3;i++){LinearLayout item=(LinearLayout)nav33.getChildAt(i);android.view.View icon=item.getChildAt(0);TextView label=(TextView)item.getChildAt(1);label.setTextColor(i==tab?0xFFEAC875:0xFF96999F);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(i==tab?0xFF40351F:android.graphics.Color.TRANSPARENT);bg.setCornerRadius(dp(22));icon.setBackground(bg);icon.invalidate();}
'''+t[end:]
s.write_text(t)
