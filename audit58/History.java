// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.URL;
import java.time.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;

final class History extends View {
    static final String[] symbols={"GC","SI","PA","PL"};
    final Spot host; final SharedPreferences cache; final Paint paint=new Paint(1);
    final TextView caption; final Button picker; TreeMap<Integer,Double> values=new TreeMap<>();
    int period=0, cursor=-1; double zoom=1, center=1; float dragX; boolean moved; android.view.ScaleGestureDetector scale; final TextView stats; int generation; int selected=-1; String currency="RON";
    static History attach(Spot a, LinearLayout p){return new History(a,p);}
    History(Spot a,LinearLayout p){
        super(a);host=a;cache=a.getSharedPreferences("monthly-futures-v17",0);
        picker=new Button(a);picker.setText("Alege metalul pentru grafic");p.addView(picker);
        Button fx=new Button(a);fx.setText("RON ▾");p.addView(fx);fx.setOnClickListener(v->{
 android.app.Dialog dialog=new android.app.Dialog(a);LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);panel.setPadding(a.dp(20),a.dp(20),a.dp(20),a.dp(20));
 android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF08090B);bg.setCornerRadius(a.dp(24));bg.setStroke(a.dp(1),0xFFEAC875);panel.setBackground(bg);
 TextView title=new TextView(a);title.setText((java.util.Locale.getDefault().getLanguage().equals("ro")?"Monedă grafic":"Currency grafic"));title.setTextColor(0xFFEAC875);title.setTextSize(22);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);panel.addView(title);
 for(String unit:new String[]{"USD","EUR","RON"}){Button option=new Button(a);option.setText((currency.equals(unit)?"✓  ":"")+unit);panel.addView(option);option.setOnClickListener(w->{currency=unit;fx.setText(unit+" ▾");dialog.dismiss();if(selected>=0)load(selected);});}
 a.styleButtons(panel);dialog.setContentView(panel);dialog.show();dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));dialog.getWindow().setLayout((int)(a.getResources().getDisplayMetrics().widthPixels*.86),-2);
 });caption=a.text("Închideri lunare Yahoo Finance · separate de prețurile spot. Ultima lună poate fi incompletă.",14);
        LinearLayout periods=new LinearLayout(a);p.addView(periods);
 String[] labels={"1 an","5 ani","10 ani","Tot"};int[] months={12,60,120,0};
 for(int k=0;k<labels.length;k++){final int m=months[k];Button button=new Button(a);button.setText(labels[k]);periods.addView(button,new LinearLayout.LayoutParams(0,-2,1));button.setOnClickListener(v->{period=m;cursor=-1;zoom=1;center=1;updateStats();invalidate();});}
 LinearLayout controls=new LinearLayout(a);p.addView(controls);
 for(String label:new String[]{"−","+","Reset zoom"}){Button button=new Button(a);button.setText(label);controls.addView(button,new LinearLayout.LayoutParams(0,-2,1));button.setOnClickListener(v->{if(label.equals("Reset zoom")){zoom=1;center=1;}else changeZoom(label.equals("+")?1.5:1/1.5,0.5);updateStats();invalidate();});}
 scale=new android.view.ScaleGestureDetector(a,new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener(){public boolean onScale(android.view.ScaleGestureDetector detector){float d=getResources().getDisplayMetrics().density;changeZoom(detector.getScaleFactor(),Math.max(0,Math.min(1,(detector.getFocusX()/d-62)/Math.max(1,getWidth()/d-78))));moved=true;updateStats();invalidate();return true;}});
 stats=a.text("",14);
 hideMetalSelectors(p);
 p.post(()->hideMetalSelectors(p));
 for(int i=p.getChildCount()-1;i>=0;i--){android.view.View child=p.getChildAt(i);if(child instanceof LinearLayout){LinearLayout group=(LinearLayout)child;boolean any=false;for(int k=0;k<group.getChildCount();k++)if(group.getChildAt(k).getVisibility()!=android.view.View.GONE)any=true;if(!any)group.setVisibility(android.view.View.GONE);}}
 android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setColor(0xFF171A20);frame.setCornerRadius(a.dp(20));frame.setStroke(a.dp(1),0xFFEAC875);
 LinearLayout chartFrame=new LinearLayout(a);chartFrame.setOrientation(1);chartFrame.setPadding(a.dp(2),a.dp(2),a.dp(2),a.dp(2));chartFrame.setBackground(frame);
 LinearLayout.LayoutParams chartParams=new LinearLayout.LayoutParams(-1,-2);chartParams.setMargins(a.dp(4),a.dp(8),a.dp(4),a.dp(8));p.addView(chartFrame,chartParams);chartFrame.addView(this,new LinearLayout.LayoutParams(-1,a.dp(300)));setVisibility(GONE);
        picker.setOnClickListener(v->new AlertDialog.Builder(a).setTitle("Grafic futures").setItems(Spot.metals,(d,i)->load(i)).show());
    }
    static TreeMap<Integer,Double> parse(String json)throws Exception{
        JSONObject r=new JSONObject(json).getJSONObject("chart").getJSONArray("result").getJSONObject(0);
        if(!"USD".equals(r.getJSONObject("meta").optString("currency")))throw new IOException();
        JSONArray t=r.getJSONArray("timestamp"),v=r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");TreeMap<Integer,Double> points=new TreeMap<>();
        for(int i=0;i<Math.min(t.length(),v.length());i++){double n=v.optDouble(i);if(!Double.isFinite(n)||n<=0)continue;LocalDate date=Instant.ofEpochSecond(t.getLong(i)).atZone(ZoneOffset.UTC).toLocalDate();int month=(date.getYear()-1970)*12+date.getMonthValue()-1;if(month>=0)points.put(month,n);}
        if(points.size()<2)throw new IOException();return points;
    }
    static String download(String symbol)throws Exception{
        String url="https://query1.finance.yahoo.com/v8/finance/chart/"+symbol+"%3DF?range=max&interval=1mo";
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();try{c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","Mozilla/5.0 (Android; Metal Prices)");try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String line;while((line=in.readLine())!=null)b.append(line);return b.toString();}}finally{c.disconnect();}
    }
    void load(int i){selected=i;final String unit=currency;final int id=++generation;String s=symbols[i];picker.setText(Spot.metalName54(i)+" · "+s+"=F  ▾");caption.setText("Se încarcă istoricul…");setVisibility(GONE);
        new Thread(()->{TreeMap<Integer,Double> data=null;String note="";long now=System.currentTimeMillis();try{if(now-cache.getLong(s+"-at",0)>=86400000L){String raw=download(s);data=parse(raw);cache.edit().putString(s,raw).putLong(s+"-at",now).apply();}}catch(Exception e){note=(java.util.Locale.getDefault().getLanguage().equals("ro")?"Actualizare indisponibilă. ":"Refresh indisponibilă. ");}
            if(data==null){try{data=parse(cache.getString(s,""));note+="Date salvate. ";}catch(Exception ignored){}}
            if(data!=null&&!unit.equals("USD")){try{JSONObject fx=Quotes.get("https://api.frankfurter.dev/v1/1970-01-01.."+LocalDate.now()+"?base=USD&symbols="+unit).getJSONObject("rates");TreeMap<Integer,Double> monthly=new TreeMap<>();TreeMap<Integer,String> dates=new TreeMap<>();Iterator<String> keys=fx.keys();while(keys.hasNext()){String k=keys.next();LocalDate dt=LocalDate.parse(k);int m=(dt.getYear()-1970)*12+dt.getMonthValue()-1;if(!dates.containsKey(m)||k.compareTo(dates.get(m))>0){dates.put(m,k);monthly.put(m,fx.getJSONObject(k).getDouble(unit));}}TreeMap<Integer,Double> converted=new TreeMap<>();for(Map.Entry<Integer,Double> e:data.entrySet())if(monthly.containsKey(e.getKey()))converted.put(e.getKey(),e.getValue()*monthly.get(e.getKey()));data=converted.size()>1?converted:null;}catch(Exception e){data=null;}}final TreeMap<Integer,Double> series=data;final String prefix=note;host.runOnUiThread(()->{if(host.isDestroyed()||generation!=id)return;if(series==null){caption.setText("Istoricul nu este disponibil. Selectează din nou metalul pentru a reîncerca.");return;}
                values=new TreeMap<>();for(Map.Entry<Integer,Double> point:series.entrySet())values.put(point.getKey(),point.getValue()/31.1034768);cursor=-1;zoom=1;center=1;updateStats();String label=prefix+"Yahoo Finance · futures · "+unit+"/g\n"+month(values.firstKey())+" – "+month(values.lastKey())+"  ·  "+values.size()+" luni cu date\nUltima valoare: "+String.format(new Locale("ro","RO"),"%.2f",values.lastEntry().getValue())+" "+unit+"/g. Ultima lună poate fi incompletă.";caption.setText(label);setContentDescription(Spot.metalName54(i)+". "+label);setVisibility(VISIBLE);invalidate();});}).start();
    }
    static String month(int m){return String.format(Locale.ROOT,"%02d/%d",m%12+1,1970+m/12);}

    NavigableMap<Integer,Double> base(){if(values.isEmpty()||period==0)return values;return values.tailMap(values.lastKey()-period+1,true);}
    void hideMetalSelectors(android.view.View v){
 if(v instanceof Button){String label=((Button)v).getText().toString().trim();if(label.matches("(?iu).*(aur|argint|paladiu|platină|platina|gold|silver|palladium|platinum|GC=F|SI=F|PA=F|PL=F).*"))v.setVisibility(android.view.View.GONE);}
 if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)hideMetalSelectors(g.getChildAt(i));}
 }
    double widthFraction(){NavigableMap<Integer,Double> m=base();return m.size()<2?1:Math.min(1,Math.max(1/zoom,2.0/Math.max(2,m.lastKey()-m.firstKey())));}
    void clamp(){double half=widthFraction()/2;center=Math.max(half,Math.min(1-half,center));}
    void changeZoom(double factor,double focus){clamp();double old=widthFraction(),anchor=center+(focus-.5)*old;zoom=Math.max(1,Math.min(64,zoom*factor));center=anchor-(focus-.5)*widthFraction();clamp();cursor=-1;}
    NavigableMap<Integer,Double> shown(){NavigableMap<Integer,Double> m=base();if(m.size()<2||zoom<=1)return m;clamp();double half=widthFraction()/2;int start=m.firstKey(),span=m.lastKey()-start;int lo=start+(int)Math.floor((center-half)*span),hi=start+(int)Math.ceil((center+half)*span);NavigableMap<Integer,Double> sub=m.subMap(lo,true,hi,true);return sub.isEmpty()?m:sub;}
    String price(double v){return String.format(new Locale("ro","RO"),"%.2f",v);}
    void updateStats(){NavigableMap<Integer,Double> m=shown();if(m.isEmpty()){stats.setText("");return;}double first=m.firstEntry().getValue(),last=m.lastEntry().getValue();stats.setText("Min: "+price(Collections.min(m.values()))+"   Max: "+price(Collections.max(m.values()))+" "+currency+"/g  ·  "+String.format(Locale.ROOT,"%+.1f%%",(last/first-1)*100));}
    @Override public boolean onTouchEvent(android.view.MotionEvent e){NavigableMap<Integer,Double> m=shown();if(m.isEmpty())return false;int action=e.getActionMasked();scale.onTouchEvent(e);
 if(action==0){dragX=e.getX();moved=false;}
 if(action==android.view.MotionEvent.ACTION_POINTER_DOWN||action==android.view.MotionEvent.ACTION_POINTER_UP||scale.isInProgress()){moved=true;dragX=e.getX();getParent().requestDisallowInterceptTouchEvent(true);return true;}
 if(action==2&&zoom>1&&(moved||Math.abs(e.getX()-dragX)>host.dp(5))){center-=(e.getX()-dragX)/Math.max(1,getWidth()-host.dp(78))*widthFraction();dragX=e.getX();moved=true;clamp();cursor=-1;updateStats();invalidate();return true;}
 if(action==0||action==2){getParent().requestDisallowInterceptTouchEvent(true);float d=getResources().getDisplayMetrics().density;float x=e.getX()/d;int key=m.firstKey()+Math.round(Math.max(0,Math.min(1,(x-62)/Math.max(1,getWidth()/d-78)))*(m.lastKey()-m.firstKey()));Integer lo=m.floorKey(key),hi=m.ceilingKey(key);cursor=lo==null?hi:hi==null?lo:key-lo<=hi-key?lo:hi;invalidate();return true;}if(action==1||action==3){getParent().requestDisallowInterceptTouchEvent(false);if(action==1)performClick();return true;}return true;}
    @Override public boolean performClick(){super.performClick();return true;}
    protected void onDraw(Canvas c){super.onDraw(c);NavigableMap<Integer,Double> m=shown();if(m.isEmpty())return;float d=getResources().getDisplayMetrics().density;c.save();c.scale(d,d);float w=getWidth()/d,h=getHeight()/d,l=62,r=w-16,t=48,b=h-34;double min=Collections.min(m.values()),max=Collections.max(m.values()),pad=Math.max((max-min)*.08,max*.005);min=Math.max(0,min-pad);max+=pad;int start=m.firstKey(),span=Math.max(1,m.lastKey()-start);paint.setStyle(Paint.Style.FILL);paint.setColor(0xFF171A20);c.drawRoundRect(0,0,w,h,20,20,paint);paint.setTextSize(11);
    for(int i=0;i<=4;i++){float y=b-(b-t)*i/4;paint.setColor(0xFF343842);paint.setStrokeWidth(1);c.drawLine(l,y,r,y,paint);paint.setColor(0xFFB7BEC2);c.drawText(price(min+(max-min)*i/4),4,y+4,paint);}
    Path line=new Path();boolean first=true;float firstX=0,lastX=0;for(Map.Entry<Integer,Double> p:m.entrySet()){float x=l+(r-l)*(p.getKey()-start)/span,y=b-(float)((p.getValue()-min)/(max-min))*(b-t);if(first){line.moveTo(x,y);firstX=x;first=false;}else line.lineTo(x,y);lastX=x;}
    Path area=new Path(line);area.lineTo(lastX,b);area.lineTo(firstX,b);area.close();paint.setShader(new LinearGradient(0,t,0,b,0x55FFD477,0x00FFD477,Shader.TileMode.CLAMP));c.drawPath(area,paint);paint.setShader(null);paint.setColor(0xFFFFD477);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.4f);paint.setStrokeJoin(Paint.Join.ROUND);c.drawPath(line,paint);paint.setStyle(Paint.Style.FILL);paint.setTextSize(11);paint.setColor(0xFFB7BEC2);c.drawText(month(start),l,b+19,paint);String end=month(m.lastKey());c.drawText(end,r-paint.measureText(end),b+19,paint);
    if(m.containsKey(cursor)){double val=m.get(cursor);float x=l+(r-l)*(cursor-start)/span,y=b-(float)((val-min)/(max-min))*(b-t);paint.setColor(0xFFCBD9E3);paint.setStrokeWidth(1);c.drawLine(x,t,x,b,paint);paint.setColor(0xFFFFD477);c.drawCircle(x,y,5,paint);paint.setTextSize(13);String label=month(cursor)+"  ·  "+price(val)+" "+currency+"/g";c.drawText(label,12,26,paint);}else{paint.setColor(0xFFFFD477);paint.setTextSize(13);c.drawText("Atinge sau mărește graficul",12,26,paint);}c.restore();}
 static String metalName54(int i){String[] names=java.util.Locale.getDefault().getLanguage().equals("ro")?new String[]{"Aur","Argint","Paladiu","Platină"}:new String[]{"Gold","Silver","Palladium","Platinum"};return i>=0&&i<names.length?names[i]:"";}
 }
