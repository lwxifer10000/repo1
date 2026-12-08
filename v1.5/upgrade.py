from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 5; versionName '1.4'","versionCode 6; versionName '1.5'")
edit(j/"Spot.java",'TextView title=text("Cotații actuale",34);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);','')
edit(j/"Spot.java",'History.attach(this,page);','History history=History.attach(this,page);for(int i=0;i<4;i++){final int metal=i;rows[i].setClickable(true);rows[i].setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF),null,new android.graphics.drawable.ColorDrawable(Color.WHITE)));rows[i].setOnClickListener(v->{history.load(metal);history.requestRectangleOnScreen(new android.graphics.Rect(0,0,history.getWidth(),dp(280)),false);});}styleButtons(page);')
edit(j/"Spot.java",'    void reset(){','''    void styleButtons(android.view.View v){
 if(v instanceof Button){Button b=(Button)v;b.setAllCaps(false);b.setMinHeight(dp(48));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF252832);bg.setCornerRadius(dp(24));b.setTextColor(0xFFF7D077);b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44F7D077),bg,null));}
 if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)styleButtons(g.getChildAt(i));}
 }
    void reset(){''')
h=j/"History.java"
edit(h,'static void attach(Spot a, LinearLayout p){new History(a,p);}','static History attach(Spot a, LinearLayout p){return new History(a,p);}')
edit(h,'int generation;','int period=0, cursor=-1; final TextView stats; int generation;')
edit(h,'p.addView(this,new LinearLayout.LayoutParams(-1,a.dp(210)));','''LinearLayout periods=new LinearLayout(a);p.addView(periods);
 String[] labels={"1 an","5 ani","10 ani","Tot"};int[] months={12,60,120,0};
 for(int k=0;k<labels.length;k++){final int m=months[k];Button button=new Button(a);button.setText(labels[k]);periods.addView(button,new LinearLayout.LayoutParams(0,-2,1));button.setOnClickListener(v->{period=m;cursor=-1;updateStats();invalidate();});}
 stats=a.text("",14);
 p.addView(this,new LinearLayout.LayoutParams(-1,a.dp(300)));''')
edit(h,'String label=prefix+','cursor=-1;updateStats();String label=prefix+')
s=h.read_text()
s=s[:s.index('    protected void onDraw(Canvas c)')]+'''
    NavigableMap<Integer,Double> shown(){if(values.isEmpty()||period==0)return values;return values.tailMap(values.lastKey()-period+1,true);}
    String price(double v){return String.format(new Locale("ro","RO"),"%.2f",v);}
    void updateStats(){NavigableMap<Integer,Double> m=shown();if(m.isEmpty()){stats.setText("");return;}double first=m.firstEntry().getValue(),last=m.lastEntry().getValue();stats.setText("Min: "+price(Collections.min(m.values()))+"   Max: "+price(Collections.max(m.values()))+" "+currency+"/g  ·  "+String.format(Locale.ROOT,"%+.1f%%",(last/first-1)*100));}
    @Override public boolean onTouchEvent(android.view.MotionEvent e){NavigableMap<Integer,Double> m=shown();if(m.isEmpty())return false;int action=e.getActionMasked();if(action==0||action==2){getParent().requestDisallowInterceptTouchEvent(true);float d=getResources().getDisplayMetrics().density;float x=e.getX()/d;int key=m.firstKey()+Math.round(Math.max(0,Math.min(1,(x-62)/Math.max(1,getWidth()/d-78)))*(m.lastKey()-m.firstKey()));Integer lo=m.floorKey(key),hi=m.ceilingKey(key);cursor=lo==null?hi:hi==null?lo:key-lo<=hi-key?lo:hi;invalidate();return true;}if(action==1||action==3){getParent().requestDisallowInterceptTouchEvent(false);if(action==1)performClick();return true;}return true;}
    @Override public boolean performClick(){super.performClick();return true;}
    protected void onDraw(Canvas c){super.onDraw(c);NavigableMap<Integer,Double> m=shown();if(m.isEmpty())return;float d=getResources().getDisplayMetrics().density;c.save();c.scale(d,d);float w=getWidth()/d,h=getHeight()/d,l=62,r=w-16,t=48,b=h-34;double min=Collections.min(m.values()),max=Collections.max(m.values()),pad=Math.max((max-min)*.08,max*.005);min=Math.max(0,min-pad);max+=pad;int start=m.firstKey(),span=Math.max(1,m.lastKey()-start);paint.setStyle(Paint.Style.FILL);paint.setColor(0xFF171A20);c.drawRoundRect(0,0,w,h,20,20,paint);paint.setTextSize(11);
    for(int i=0;i<=4;i++){float y=b-(b-t)*i/4;paint.setColor(0xFF343842);paint.setStrokeWidth(1);c.drawLine(l,y,r,y,paint);paint.setColor(0xFFB7BEC2);c.drawText(price(min+(max-min)*i/4),4,y+4,paint);}
    Path line=new Path();boolean first=true;float firstX=0,lastX=0;for(Map.Entry<Integer,Double> p:m.entrySet()){float x=l+(r-l)*(p.getKey()-start)/span,y=b-(float)((p.getValue()-min)/(max-min))*(b-t);if(first){line.moveTo(x,y);firstX=x;first=false;}else line.lineTo(x,y);lastX=x;}
    Path area=new Path(line);area.lineTo(lastX,b);area.lineTo(firstX,b);area.close();paint.setShader(new LinearGradient(0,t,0,b,0x55FFD477,0x00FFD477,Shader.TileMode.CLAMP));c.drawPath(area,paint);paint.setShader(null);paint.setColor(0xFFFFD477);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.4f);paint.setStrokeJoin(Paint.Join.ROUND);c.drawPath(line,paint);paint.setStyle(Paint.Style.FILL);paint.setTextSize(11);paint.setColor(0xFFB7BEC2);c.drawText(month(start),l,b+19,paint);String end=month(m.lastKey());c.drawText(end,r-paint.measureText(end),b+19,paint);
    if(m.containsKey(cursor)){double val=m.get(cursor);float x=l+(r-l)*(cursor-start)/span,y=b-(float)((val-min)/(max-min))*(b-t);paint.setColor(0xFFCBD9E3);paint.setStrokeWidth(1);c.drawLine(x,t,x,b,paint);paint.setColor(0xFFFFD477);c.drawCircle(x,y,5,paint);paint.setTextSize(13);String label=month(cursor)+"  ·  "+price(val)+" "+currency+"/g";c.drawText(label,12,26,paint);}else{paint.setColor(0xFFFFD477);paint.setTextSize(13);c.drawText("Atinge graficul pentru detalii",12,26,paint);}c.restore();}
}
'''
h.write_text(s)
