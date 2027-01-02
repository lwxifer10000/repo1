// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

// Constructed dynamically with a host and an external readout, never inflated.
@android.annotation.SuppressLint("ViewConstructor")
final class Plot1129 extends View{
    final TreeMap<Long,Double> values=new TreeMap<>();
    final java.util.List<TreeMap<Long,Double>> comparison=new ArrayList<>();
    final int[] colors={0xffE9C580,0xffDCE4F3,0xff79DBC8,0xffC6A7FE};
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Spot ui;final TextView label;
    String suffix="";
    long cursor,gap;
    double lo,hi;
    Plot1129(Spot s,LinearLayout box){
        super(s);ui=s;setTag("plot1129");box.addView(this,-1,s.dp(180));
        label=s.label33(box,"",15,0xFFE8D6B5);label.setFontFeatureSettings("tnum");
        setFocusable(true);setClickable(true);
    }
    void render(String unit,long maxGap){
        suffix=unit;gap=maxGap;
        if(values.isEmpty()){label.setText(ui.tr36("Nicio observație locală","No local observations"));invalidate();return;}
        lo=Collections.min(values.values());hi=Collections.max(values.values());
        for(TreeMap<Long,Double> line:comparison)if(!line.isEmpty()){
            lo=Math.min(lo,Collections.min(line.values()));hi=Math.max(hi,Collections.max(line.values()));
        }
        select(values.lastKey());
    }
    void select(long at){
        cursor=at;String desc=ui.apiDate1124(at)+"  ·  "+Insights1128.precise(values.get(at),Locale.getDefault())+suffix;
        if(!comparison.isEmpty()){
            StringBuilder details=new StringBuilder(ui.apiDate1124(at));
            for(int i=0;i<comparison.size();i++){
                Double v=comparison.get(i).get(at);
                details.append("\n").append(Spot.codes[i]).append("  ").append(v==null?"—":String.format(Locale.getDefault(),"%+.2f%%",v));
            }
            desc=details.toString();
        }
        label.setText(desc);setContentDescription(desc);invalidate();
    }
    float x(long time){return 12+(getWidth()-24)*(float)(time-values.firstKey())/Math.max(1,values.lastKey()-values.firstKey());}
    float y(double value){return hi==lo?getHeight()/2f:12+(getHeight()-24)*(float)((hi-value)/(hi-lo));}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);if(values.isEmpty())return;
        paint.setStrokeWidth(ui.dp(1));paint.setColor(0xff413A30);
        for(int i=1;i<=3;i++)c.drawLine(0,i*getHeight()/4f,getWidth(),i*getHeight()/4f,paint);
        if(comparison.isEmpty())line(c,values,colors[0]);
        else for(int i=0;i<comparison.size();i++)line(c,comparison.get(i),colors[i]);
        paint.setColor(Color.WHITE);paint.setStrokeWidth(ui.dp(1));float at=x(cursor);
        c.drawLine(at,0,at,getHeight(),paint);
        if(comparison.isEmpty())c.drawCircle(at,y(values.get(cursor)),ui.dp(4),paint);
    }
    void line(Canvas c,TreeMap<Long,Double> values,int color){
        paint.setColor(color);paint.setStrokeWidth(ui.dp(2));long prev=0;float px=0,py=0;
        for(Map.Entry<Long,Double> p:values.entrySet()){
            float a=x(p.getKey()),b=y(p.getValue());
            if(prev!=0&&p.getKey()-prev<=gap)c.drawLine(px,py,a,b,paint);
            c.drawCircle(a,b,ui.dp(2),paint);prev=p.getKey();px=a;py=b;
        }

    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(values.isEmpty())return false;
        int action=e.getActionMasked();
        getParent().requestDisallowInterceptTouchEvent(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE);
        long t=values.firstKey()+Math.round((values.lastKey()-values.firstKey())*(double)(e.getX()-12)/Math.max(1,getWidth()-24));
        Long l=values.floorKey(t),r=values.ceilingKey(t);
        select(l==null?r:r==null||t-l<=r-t?l:r);if(action==MotionEvent.ACTION_UP)performClick();return true;
    }
    @Override public boolean onKeyDown(int code,KeyEvent e){
        Long next=code==KeyEvent.KEYCODE_DPAD_LEFT?values.lowerKey(cursor):code==KeyEvent.KEYCODE_DPAD_RIGHT?values.higherKey(cursor):null;
        if(next==null)return super.onKeyDown(code,e);select(next);return true;
    }
}
