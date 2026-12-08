from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 6; versionName '1.5'","versionCode 7; versionName '1.6'")
edit(j/"Spot.java","bg.setCornerRadius(dp(24));","bg.setCornerRadius(dp(24));bg.setStroke(dp(1),0xFFEAC875);")
h=j/"History.java"
edit(h,"int period=0, cursor=-1;","int period=0, cursor=-1; double zoom=1, center=1; float dragX; boolean moved; android.view.ScaleGestureDetector scale;")
edit(h,"period=m;cursor=-1;","period=m;cursor=-1;zoom=1;center=1;")
edit(h,'stats=a.text("",14);','''LinearLayout controls=new LinearLayout(a);p.addView(controls);
 for(String label:new String[]{"−","+","Reset zoom"}){Button button=new Button(a);button.setText(label);controls.addView(button,new LinearLayout.LayoutParams(0,-2,1));button.setOnClickListener(v->{if(label.equals("Reset zoom")){zoom=1;center=1;}else changeZoom(label.equals("+")?1.5:1/1.5,0.5);updateStats();invalidate();});}
 scale=new android.view.ScaleGestureDetector(a,new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener(){public boolean onScale(android.view.ScaleGestureDetector detector){float d=getResources().getDisplayMetrics().density;changeZoom(detector.getScaleFactor(),Math.max(0,Math.min(1,(detector.getFocusX()/d-62)/Math.max(1,getWidth()/d-78))));moved=true;updateStats();invalidate();return true;}});
 stats=a.text("",14);''')
edit(h,"cursor=-1;updateStats();String label=prefix+","cursor=-1;zoom=1;center=1;updateStats();String label=prefix+")
edit(h,"NavigableMap<Integer,Double> shown(){if(values.isEmpty()||period==0)return values;return values.tailMap(values.lastKey()-period+1,true);}","""NavigableMap<Integer,Double> base(){if(values.isEmpty()||period==0)return values;return values.tailMap(values.lastKey()-period+1,true);}
    double widthFraction(){NavigableMap<Integer,Double> m=base();return m.size()<2?1:Math.min(1,Math.max(1/zoom,2.0/Math.max(2,m.lastKey()-m.firstKey())));}
    void clamp(){double half=widthFraction()/2;center=Math.max(half,Math.min(1-half,center));}
    void changeZoom(double factor,double focus){clamp();double old=widthFraction(),anchor=center+(focus-.5)*old;zoom=Math.max(1,Math.min(64,zoom*factor));center=anchor-(focus-.5)*widthFraction();clamp();cursor=-1;}
    NavigableMap<Integer,Double> shown(){NavigableMap<Integer,Double> m=base();if(m.size()<2||zoom<=1)return m;clamp();double half=widthFraction()/2;int start=m.firstKey(),span=m.lastKey()-start;int lo=start+(int)Math.floor((center-half)*span),hi=start+(int)Math.ceil((center+half)*span);NavigableMap<Integer,Double> sub=m.subMap(lo,true,hi,true);return sub.isEmpty()?m:sub;}""")
edit(h,"int action=e.getActionMasked();if(action==0||action==2){","""int action=e.getActionMasked();scale.onTouchEvent(e);
 if(action==0){dragX=e.getX();moved=false;}
 if(action==android.view.MotionEvent.ACTION_POINTER_DOWN||action==android.view.MotionEvent.ACTION_POINTER_UP||scale.isInProgress()){moved=true;dragX=e.getX();getParent().requestDisallowInterceptTouchEvent(true);return true;}
 if(action==2&&zoom>1&&(moved||Math.abs(e.getX()-dragX)>host.dp(5))){center-=(e.getX()-dragX)/Math.max(1,getWidth()-host.dp(78))*widthFraction();dragX=e.getX();moved=true;clamp();cursor=-1;updateStats();invalidate();return true;}
 if(action==0||action==2){""")
h.write_text(h.read_text().replace('Atinge graficul pentru detalii','Atinge sau mărește graficul'))
