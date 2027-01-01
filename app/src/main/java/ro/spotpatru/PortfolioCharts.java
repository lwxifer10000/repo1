package ro.spotpatru;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.Locale;

/** AMOLED charts: hardware Canvas, finite vsync-paced animation, real sampled values only. */
final class PortfolioCharts {
    static final int GOLD=0xFFE8C78B, GOLD_TEXT=0xFFE8D6B5, GREY=0xFF999B9D, GRID=0xFF303236;
    private PortfolioCharts(){}
    static String tr(String ro,String en){return Locale.getDefault().getLanguage().equals("ro")?ro:en;}
    static String money(double ron,double fx,String unit){
        double v=PortfolioChartModel.converted(ron,fx);
        return Double.isFinite(v)?String.format(Locale.getDefault(),"%,.2f %s",v,unit):tr("Indisponibil","Unavailable")+" "+unit;
    }
    static String share(double p){return String.format(Locale.getDefault(),"%.1f%%",100*p);}
    static String date(long at,boolean time){
        DateFormat f=time?DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT):DateFormat.getDateInstance(DateFormat.SHORT);
        return f.format(new Date(at));
    }

    /** Animates only on first exposure / data change and stops immediately offscreen or on pause. */
    abstract static class MotionChart extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        static final Typeface NORMAL=Typeface.create("sans-serif",Typeface.NORMAL),BOLD=Typeface.create("sans-serif",Typeface.BOLD);
        private final PowerManager power;
        private final Rect visibleRect=new Rect();
        private final ViewTreeObserver.OnScrollChangedListener scrollListener=this::updateVisibility;
        private ValueAnimator animator;
        private boolean pending=true,allowMotion=true;
        float progress=1f;
        private long policyCheck;
        MotionChart(Context c){super(c);power=c.getSystemService(PowerManager.class);setFocusable(true);setClickable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
        float dp(float n){return n*getResources().getDisplayMetrics().density;}
        float sp(float n){return android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,n,getResources().getDisplayMetrics());}
        boolean permitted(){return PortfolioChartModel.animationsAllowed(power!=null&&power.isPowerSaveMode(),ValueAnimator.areAnimatorsEnabled(),isAttachedToWindow(),allowMotion&&isShown()&&getWindowVisibility()==VISIBLE);}
        private boolean exposed(){return getWidth()>0&&getHeight()>0&&getGlobalVisibleRect(visibleRect)&&visibleRect.height()>=Math.min(getHeight(),dp(24));}
        private void updateVisibility(){
            if(!isAttachedToWindow())return;
            if(!isShown()||getWindowVisibility()!=VISIBLE||!exposed()){if(animator!=null)finishMotion();return;}
            if(!pending)return;
            pending=false;if(!permitted()){progress=1;invalidate();return;}
            progress=0;policyCheck=SystemClock.uptimeMillis();
            ValueAnimator a=ValueAnimator.ofFloat(0f,1f);animator=a;a.setDuration(1150);a.setInterpolator(new DecelerateInterpolator(1.45f));
            a.addUpdateListener(v->{
                if(animator!=a)return;long now=SystemClock.uptimeMillis();
                if(now-policyCheck>=200){policyCheck=now;if(!permitted()){finishMotion();return;}}
                float next=(float)v.getAnimatedValue();if(Math.abs(next-progress)<.002f)return;progress=next;invalidate();
            });
            a.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator animation){if(animator==a){animator=null;progress=1;invalidate();}}});
            a.start();
        }
        void replay(){finishMotion();pending=true;updateVisibility();}
        void finishMotion(){pending=false;ValueAnimator a=animator;animator=null;if(a!=null){a.removeAllUpdateListeners();a.removeAllListeners();a.cancel();}progress=1;invalidate();}
        void setMotionAllowed(boolean allowed){allowMotion=allowed;if(!allowed)finishMotion();}
        boolean isAnimatingForTest(){return animator!=null;}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();getViewTreeObserver().addOnScrollChangedListener(scrollListener);post(this::updateVisibility);}
        @Override protected void onDetachedFromWindow(){if(getViewTreeObserver().isAlive())getViewTreeObserver().removeOnScrollChangedListener(scrollListener);finishMotion();super.onDetachedFromWindow();}
        @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility!=VISIBLE){if(animator!=null)finishMotion();}else post(this::updateVisibility);}
        @Override public void onVisibilityAggregated(boolean visible){super.onVisibilityAggregated(visible);if(!visible){if(animator!=null)finishMotion();}else post(this::updateVisibility);}
        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){super.onLayout(changed,left,top,right,bottom);if(changed)post(this::updateVisibility);}
        void stroke(int color,float width){paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setColor(color);paint.setStrokeWidth(dp(width));paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);}
        void fill(int color){paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColor(color);}
        void label(Canvas c,String text,float x,float baseline,float size,int color,Paint.Align align,boolean bold,float maxWidth){
            fill(color);paint.setTypeface(bold?BOLD:NORMAL);
            paint.setTextAlign(align);paint.setTextSize(sp(size));float w=paint.measureText(text);
            if(w>maxWidth&&maxWidth>0)paint.setTextSize(paint.getTextSize()*maxWidth/w);
            c.drawText(text,x,baseline,paint);
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }

    interface HistorySelection {void changed(int index,String date,String value,String cost);}
    // These views require a real data model and are instantiated programmatically, never from XML.
    @android.annotation.SuppressLint("ViewConstructor")
    static final class HistoryView extends MotionChart{
        private PortfolioViewData.HistoryGraph graph;
        private final String unit;
        private final double fx;
        private final HistorySelection callback;
        private final Path valuePath=new Path(),costPath=new Path(),area=new Path();
        private final RectF plot=new RectF(),background=new RectF(),tip=new RectF();
        private float[] px=new float[0],py=new float[0];
        private final String[] ticks=new String[5],dates=new String[3];
        private LinearGradient areaGradient;private Picture gridPicture;
        private int selected=-1;
        private boolean activeTouch,horizontalScrub;
        private float downX,downY;
        private final int slop;
        private String selectedMoney="",selectedDate="",selectedCost="";
        HistoryView(Context c,PortfolioViewData.HistoryGraph g,double fx,String unit,HistorySelection cb){
            super(c);this.fx=fx;this.unit=unit;callback=cb;slop=ViewConfiguration.get(c).getScaledTouchSlop();setTag("portfolio-history-1117");setGraph(g,false);
        }
        void setGraph(PortfolioViewData.HistoryGraph g,boolean animate){graph=g;selected=-1;rebuild(getWidth(),getHeight());select(g.times.length-1,false);if(animate)replay();else invalidate();}
        int selectedIndex(){return selected;}
        long selectedTime(){return selected<0?0:graph.times[selected];}
        int pointCount(){return graph.times.length;}
        String displayUnit(){return unit;}
        float pointX(int index){return px[index];}float pointY(int index){return py[index];}
        @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);rebuild(w,h);}
        private void rebuild(int w,int h){
            int count=graph==null?0:graph.times.length;px=new float[count];py=new float[count];valuePath.reset();costPath.reset();area.reset();gridPicture=null;
            background.set(dp(1),dp(1),Math.max(dp(2),w-dp(1)),Math.max(dp(2),h-dp(1)));
            float left=Math.min(w*.26f,Math.max(dp(43),sp(29))),right=Math.max(left+1,w-dp(10));
            float top=Math.max(dp(15),sp(13)),bottom=Math.max(top+1,h-Math.max(dp(28),sp(19)));
            plot.set(left,top,right,bottom);
            if(count==0||w==0||h==0)return;
            double lo=graph.min,hi=graph.max;if(lo==hi&&Double.isFinite(lo)){double pad=Math.max(1,Math.abs(lo)*.05);lo=Math.max(0,lo-pad);double upper=hi+pad;if(Double.isFinite(upper))hi=upper;}
            for(int i=0;i<5;i++){double f=i/4.0,v=lo*(1-f)+hi*f;ticks[i]=compact(PortfolioChartModel.converted(v,fx));}
            dates[0]=date(graph.times[0],false);dates[1]=date(graph.times[PortfolioChartModel.nearest(graph,.5f)],false);dates[2]=date(graph.times[count-1],false);
            for(int i=0;i<count;i++){
                float x=count==1?plot.centerX():plot.left+plot.width()*graph.fraction(i);
                float y=plot.bottom-plot.height()*PortfolioChartModel.normalized(graph.values[i],lo,hi);
                float costY=plot.bottom-plot.height()*PortfolioChartModel.normalized(graph.costs[i],lo,hi);
                px[i]=x;py[i]=y;
                if(i==0){valuePath.moveTo(x,y);costPath.moveTo(x,costY);}
                else{
                    // Horizontal cubic handles stay between actual neighboring samples, without overshoot.
                    float mid=(px[i-1]+x)*.5f;valuePath.cubicTo(mid,py[i-1],mid,y,x,y);costPath.lineTo(x,costY);
                }
            }
            area.set(valuePath);area.lineTo(px[count-1],plot.bottom);area.lineTo(px[0],plot.bottom);area.close();
            areaGradient=new LinearGradient(0,plot.top,0,plot.bottom,0x55E8C78B,0x00E8C78B,Shader.TileMode.CLAMP);
            gridPicture=new Picture();Canvas gridCanvas=gridPicture.beginRecording(w,h);drawGrid1123(gridCanvas);gridPicture.endRecording();
        }
        private static String compact(double v){
            if(!Double.isFinite(v))return "—";
            double a=Math.abs(v);if(a>=1e12)return String.format(Locale.getDefault(),"%.1e",v);
            double divisor=a>=1e9?1e9:a>=1e6?1e6:a>=1e3?1e3:1;
            String suffix=divisor==1e9?"B":divisor==1e6?"M":divisor==1e3?"k":"";
            NumberFormat f=NumberFormat.getNumberInstance(Locale.getDefault());f.setMaximumFractionDigits(2);f.setGroupingUsed(false);return f.format(v/divisor)+suffix;
        }
        void select(int index,boolean user){
            if(graph.times.length==0){setContentDescription(tr("Istoric indisponibil","No history available"));if(callback!=null)callback.changed(-1,"","","");return;}
            int next=Math.max(0,Math.min(graph.times.length-1,index));if(user)finishMotion();if(next==selected)return;selected=next;
            selectedDate=date(graph.times[next],true);selectedMoney=money(graph.values[next],fx,unit);selectedCost=money(graph.costs[next],fx,unit);
            setContentDescription(tr("Grafic portofoliu, ","Portfolio chart, ")+selectedDate+", "+tr("valoare ","value ")+selectedMoney+", "+tr("capital ","capital ")+selectedCost);
            if(callback!=null)callback.changed(next,selectedDate,selectedMoney,selectedCost);
            invalidate();
        }
        private void drawGrid1123(Canvas c){
            for(int i=0;i<5;i++){
                float y=plot.bottom-plot.height()*i/4;stroke(GRID,.65f);c.drawLine(plot.left,y,plot.right,y,paint);
                label(c,ticks[i],plot.left-dp(4),y+sp(3),10,GREY,Paint.Align.RIGHT,false,plot.left-dp(6));
            }
            for(int i=0;i<3;i++){float x=plot.left+plot.width()*i/2;stroke(0xFF232429,.6f);c.drawLine(x,plot.top,x,plot.bottom,paint);}
            if(graph.times.length==1){label(c,dates[0],plot.centerX(),getHeight()-dp(9),10,GREY,Paint.Align.CENTER,false,plot.width());}
            else {
                label(c,dates[0],plot.left,getHeight()-dp(9),10,GREY,Paint.Align.LEFT,false,plot.width()*.48f);
                label(c,dates[2],plot.right,getHeight()-dp(9),10,GREY,Paint.Align.RIGHT,false,plot.width()*.48f);
            }
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);fill(0xFF0C0D10);c.drawRoundRect(background,dp(14),dp(14),paint);stroke(0xFF39342C,1);c.drawRoundRect(background,dp(14),dp(14),paint);
            if(graph.times.length==0||plot.width()<=1||plot.height()<=1)return;
            if(gridPicture!=null)c.drawPicture(gridPicture);else drawGrid1123(c);
            int save=c.save();float reveal=plot.left+plot.width()*progress;c.clipRect(plot.left-dp(6),plot.top-dp(8),Math.min(plot.right+dp(6),reveal+dp(4)),plot.bottom+dp(3));
            fill(GOLD);paint.setShader(areaGradient);c.drawPath(area,paint);paint.setShader(null);
            stroke(GREY,1.15f);c.drawPath(costPath,paint);
            if(progress>=1){stroke(0x12EBC17A,9);c.drawPath(valuePath,paint);}stroke(0x32EBC17A,5);c.drawPath(valuePath,paint);stroke(GOLD,2.1f);c.drawPath(valuePath,paint);
            if(px.length==1){fill(GOLD);c.drawCircle(px[0],py[0],dp(3.2f),paint);}c.restoreToCount(save);
            if(selected<0||selected>=px.length)return;
            int marker=progress<1?PortfolioChartModel.nearest(graph,progress):selected;
            float x=px[marker],y=py[marker];stroke(0x887D673E,1);c.drawLine(x,plot.top,x,plot.bottom,paint);
            float pulse=progress<1?3f*(float)Math.sin(progress*Math.PI):0;
            fill(0x33EBC17A);c.drawCircle(x,y,dp(9+pulse),paint);stroke(0x99EBC17A,1);c.drawCircle(x,y,dp(7+pulse),paint);fill(GOLD_TEXT);c.drawCircle(x,y,dp(3.6f),paint);
            if(progress>=1){
                paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextSize(sp(11));float width=Math.min(plot.width()-dp(4),Math.max(dp(80),paint.measureText(selectedMoney)+dp(16)));
                float left=Math.max(plot.left,Math.min(plot.right-width,x-width/2));float height=Math.max(dp(25),sp(14)+dp(10));float top=Math.max(plot.top,Math.min(plot.bottom-height,y-height-dp(7)));
                tip.set(left,top,left+width,top+height);fill(0xFF1C1914);c.drawRoundRect(tip,dp(7),dp(7),paint);stroke(0xFF967646,1);c.drawRoundRect(tip,dp(7),dp(7),paint);
                label(c,selectedMoney,tip.centerX(),tip.centerY()+sp(3.5f),11,GOLD_TEXT,Paint.Align.CENTER,true,width-dp(12));
            }
        }
        private void scrub(float x){if(graph.times.length>0&&plot.width()>0)select(PortfolioChartModel.nearest(graph,(x-plot.left)/plot.width()),true);}
        @Override public boolean performClick(){return super.performClick();}
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            if(graph.times.length==0)return false;switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();activeTouch=true;horizontalScrub=false;return true;
                case MotionEvent.ACTION_MOVE:if(!activeTouch)return false;if(!horizontalScrub&&Math.abs(e.getX()-downX)>slop&&Math.abs(e.getX()-downX)>Math.abs(e.getY()-downY)){horizontalScrub=true;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);}if(horizontalScrub)scrub(e.getX());return true;
                case MotionEvent.ACTION_UP:if(!activeTouch)return false;activeTouch=false;if(horizontalScrub||Math.hypot(e.getX()-downX,e.getY()-downY)<=slop){scrub(e.getX());performClick();}if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);return true;
                case MotionEvent.ACTION_CANCEL:activeTouch=false;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);return true;
                default:return super.onTouchEvent(e);
            }
        }
        @Override public boolean onKeyDown(int key,KeyEvent e){if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){select(selected+(key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1),true);return true;}return super.onKeyDown(key,e);}
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);if(graph.times.length>1){info.setScrollable(true);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);}}
        @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD||action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){select(selected+(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD?1:-1),true);return true;}return super.performAccessibilityAction(action,args);}
    }

    interface MetalSelection{void changed(int metal);}
    @android.annotation.SuppressLint("ViewConstructor")
    static final class DonutView extends MotionChart{
        private final double[] parts;private final double total,fx;private final String unit;private final int[] colors;private final String[] names;private final MetalSelection callback;
        private final RectF ring=new RectF();private int selected;private float cx,cy,radius;
        private String percent="",name="",amount="",animatedPercent="";private int lastTenths=-1;private float downX,downY;private final int slop;
        private final String[] centerLines=new String[3];
        private Picture dialPicture;private final float[] centerSizes=new float[3],centerAscents=new float[3],centerDescents=new float[3],centerBaselines=new float[3];
        DonutView(Context c,double[] parts,double total,double fx,String unit,int[] colors,String[] names,int preferred,MetalSelection cb){
            super(c);this.parts=parts.clone();this.total=total;this.fx=fx;this.unit=unit;this.colors=colors.clone();this.names=names.clone();callback=cb;slop=ViewConfiguration.get(c).getScaledTouchSlop();setTag("portfolio-donut-1117");
            selected=-1;select(PortfolioChartModel.share(parts,total,preferred)>0?preferred:PortfolioChartModel.largest(parts,total),false);
        }
        int selectedMetal(){return selected;}
        float centerX(){return cx;}float centerY(){return cy;}float ringRadius(){return radius;}
        void select(int m,boolean user){
            if(PortfolioChartModel.share(parts,total,m)<=0)return;if(user)finishMotion();
            if(selected==m)return;selected=m;lastTenths=-1;percent=share(PortfolioChartModel.share(parts,total,m));name=names[m];amount=money(parts[m],fx,unit);
            setContentDescription(tr("Distribuția portofoliului: ","Portfolio allocation: ")+name+", "+percent+", "+amount);
            if(callback!=null)callback.changed(m);invalidate();
        }
        @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);cx=w*.5f;cy=h*.5f;radius=Math.max(0,Math.min(w,h)*.5f-dp(22));ring.set(cx-radius,cy-radius,cx+radius,cy+radius);dialPicture=null;if(w>0&&h>0&&radius>=dp(15)){dialPicture=new Picture();Canvas dial=dialPicture.beginRecording(w,h);drawDial1123(dial);dialPicture.endRecording();}}
        private void drawDial1123(Canvas c){
            stroke(0xFF322C22,1);c.drawCircle(cx,cy,radius+dp(11),paint);stroke(0xFF232326,13);c.drawCircle(cx,cy,radius,paint);stroke(0xFF2E2B25,1);c.drawCircle(cx,cy,radius-dp(13),paint);
            for(int k=0;k<60;k++){double a=Math.toRadians(k*6-90);float ca=(float)Math.cos(a),sa=(float)Math.sin(a),outer=radius+dp(14),inner=outer-dp(k%5==0?4:2);stroke(k%5==0?0xFF6C5839:0xFF34302A,.7f);c.drawLine(cx+inner*ca,cy+inner*sa,cx+outer*ca,cy+outer*sa,paint);}
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);if(radius<dp(15)||selected<0)return;
            if(dialPicture!=null)c.drawPicture(dialPicture);else drawDial1123(c);
            float start=-90,limit=-90+progress*360;
            for(int i=0;i<parts.length;i++){
                float sweep=(float)(360*PortfolioChartModel.share(parts,total,i)),end=start+sweep,visible=Math.min(end,limit)-start;
                if(visible>0){float gap=Math.min(.8f,visible*.2f),arc=Math.max(0,visible-gap);int tint=colors[i],glow=(tint&0xFFFFFF)|(i==selected?0x40000000:0x18000000);
                    stroke(glow,i==selected?22:17);paint.setStrokeCap(Paint.Cap.BUTT);c.drawArc(ring,start+gap/2,arc,false,paint);
                    stroke(tint,i==selected?13:10);paint.setStrokeCap(Paint.Cap.BUTT);c.drawArc(ring,start+gap/2,arc,false,paint);
                    stroke((tint&0xFFFFFF)|0x60000000,1);paint.setStrokeCap(Paint.Cap.BUTT);c.drawArc(ring,start+gap/2,arc,false,paint);}
                start=end;
            }
            if(progress<1){double angle=Math.toRadians(limit);fill(GOLD_TEXT);c.drawCircle(cx+(radius+dp(13))*(float)Math.cos(angle),cy+(radius+dp(13))*(float)Math.sin(angle),dp(2.5f),paint);}
            int tenths=(int)Math.round(1000*PortfolioChartModel.share(parts,total,selected)*progress);if(tenths!=lastTenths){lastTenths=tenths;animatedPercent=share(tenths/1000.0);}String center=progress>=1?percent:animatedPercent;
            centerLines[0]=center;centerLines[1]=name;centerLines[2]=amount;
            layoutCenter();
            for(int i=0;i<3;i++){fill(i==0?GOLD_TEXT:i==1?colors[selected]:GREY);paint.setTypeface(i==2?NORMAL:BOLD);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(centerSizes[i]);c.drawText(centerLines[i],cx,centerBaselines[i],paint);}
        }
        // Position each baseline using the actual scaled font metrics. Android 14+ scales
        // text nonlinearly, so converting fixed sp offsets can otherwise overlap labels.
        private void layoutCenter(){
            float inner=Math.max(1,radius-dp(18)),maxWidth=inner*1.55f,maxHeight=inner*1.15f;
            float gap=Math.min(dp(3),inner*.04f),height=2*gap;
            for(int i=0;i<3;i++){
                paint.setTypeface(i==2?NORMAL:BOLD);paint.setTextSize(sp(i==0?28:i==1?14:11));
                float w=paint.measureText(centerLines[i]);if(w>maxWidth)paint.setTextSize(paint.getTextSize()*maxWidth/w);
                centerSizes[i]=paint.getTextSize();centerAscents[i]=paint.ascent();centerDescents[i]=paint.descent();height+=centerDescents[i]-centerAscents[i];
            }
            float scale=Math.min(1,maxHeight/height);
            float top=cy-height*scale*.5f;
            for(int i=0;i<3;i++){centerSizes[i]*=scale;centerAscents[i]*=scale;centerDescents[i]*=scale;centerBaselines[i]=top-centerAscents[i];top=centerBaselines[i]+centerDescents[i]+gap*scale;}
        }
        boolean centerLabelsFitForTest(){
            for(int i=0;i<3;i++){
                if(centerSizes[i]<=0||centerBaselines[i]+centerAscents[i]<cy-radius||centerBaselines[i]+centerDescents[i]>cy+radius)return false;
                if(i>0&&centerBaselines[i]+centerAscents[i]<centerBaselines[i-1]+centerDescents[i-1])return false;
            }
            return true;
        }
        int metalAt(float x,float y){double d=Math.hypot(x-cx,y-cy);if(radius<=0||Math.abs(d-radius)>dp(22))return -1;return PortfolioChartModel.atAngle(parts,total,Math.toDegrees(Math.atan2(y-cy,x-cx))+90);}
        @Override public boolean performClick(){return super.performClick();}
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();return true;
                case MotionEvent.ACTION_UP:if(Math.hypot(e.getX()-downX,e.getY()-downY)<=slop){int m=metalAt(e.getX(),e.getY());if(m>=0)select(m,true);performClick();}return true;
                case MotionEvent.ACTION_CANCEL:return true;default:return true;}
        }
        private void step(int direction){select(PortfolioChartModel.next(parts,total,selected,direction),true);}
        @Override public boolean onKeyDown(int key,KeyEvent e){if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){step(key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1);return true;}return super.onKeyDown(key,e);}
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.setScrollable(true);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);}
        @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD||action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){step(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD?1:-1);return true;}return super.performAccessibilityAction(action,args);}
    }
}
