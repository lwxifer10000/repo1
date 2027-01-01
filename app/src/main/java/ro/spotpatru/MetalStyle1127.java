// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

/** Static, density-independent artwork. No recurring animation or bitmap cache. */
final class MetalStyle1127 {
    static final int GOLD=0xFFD4AF70, PAPER=0xFFF5F5F5, UP=0xFF42D69A, DOWN=0xFFFF647C;
    private static final int[] FACE={0xFF302617,0xFF272B30,0xFF2C2632,0xFF1E2934};
    private static final int[] EDGE={0xFF58462B,0xFF41484F,0xFF4E4356,0xFF364D61};
    private MetalStyle1127(){}
    static GradientDrawable surface(int metal,int radius,int border){
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{FACE[metal],0xFF151515,0xFF101010});
        bg.setCornerRadius(radius);bg.setStroke(border,EDGE[metal]);return bg;
    }
    static void capsule(TextView text,int accent,int px){
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(0x16000000|(accent&0xFFFFFF));
        shape.setStroke(Math.max(1,px/2),0x48000000|(accent&0xFFFFFF));
        shape.setCornerRadius(px*22f);
        text.setBackground(shape);text.setTextColor(accent);text.setFontFeatureSettings("tnum");
        text.setPadding(px*9,px*3,px*9,px*3);
    }
    static final class Balance extends Drawable {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mask=new Path();
        private final RectF rect=new RectF();
        private final float density;
        private LinearGradient surface;
        Balance(float density){this.density=density;}
        @Override protected void onBoundsChange(Rect b){
            rect.set(b);rect.inset(density/2,density/2);
            mask.reset();mask.addRoundRect(rect,21*density,21*density,Path.Direction.CW);
            surface=new LinearGradient(0,0,b.width(),b.height(),
                new int[]{0xFF392E1D,0xFF211E19,0xFF131313,0xFF292319},new float[]{0,.39f,.75f,1},Shader.TileMode.CLAMP);
        }
        @Override public void draw(Canvas canvas){
            canvas.save();canvas.clipPath(mask);p.setStyle(Paint.Style.FILL);p.setShader(surface);canvas.drawRect(rect,p);
            p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f*density);p.setColor(0x18E2BE7F);
            for(int i=0;i<8;i++)canvas.drawCircle(rect.right+18*density,rect.top-18*density,(58+9*i)*density,p);
            canvas.restore();p.setStrokeWidth(density);p.setColor(0xFF655334);canvas.drawPath(mask,p);
        }
        @Override public void setAlpha(int a){p.setAlpha(a);}
        @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static Drawable icon(String key,int size){
        switch(key){
            case "settings-sources":case "settings-language":case "settings-security":case "settings-appearance":
            case "settings-data":case "analysis1127":case "tools":case "scenario":case "diagnostics":
            case "inventory":case "calendar":case "statistics":case "sale":break;
            default:return null;
        }
        Drawable d=new Drawable(){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            final Path path=new Path();
            @Override public void draw(Canvas c){
                Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);
                p.setStyle(Paint.Style.STROKE);p.setColor(0xFFE6C68D);p.setStrokeWidth(1.65f);
                p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);path.reset();
                switch(key){
                    case "settings-sources":
                        c.drawOval(4,3,20,9,p);c.drawLine(4,6,4,18,p);c.drawLine(20,6,20,18,p);
                        c.drawArc(4,9,20,15,0,180,false,p);c.drawArc(4,15,20,21,0,180,false,p);break;
                    case "settings-language":
                        c.drawCircle(12,12,9,p);c.drawOval(8,3,16,21,p);c.drawLine(3,12,21,12,p);break;
                    case "settings-security":
                        path.moveTo(12,2);path.lineTo(20,5);path.lineTo(20,11);path.quadTo(20,18,12,22);
                        path.quadTo(4,18,4,11);path.lineTo(4,5);path.close();path.moveTo(8,12);path.lineTo(11,15);path.lineTo(16,9);break;
                    case "settings-appearance":
                        c.drawCircle(12,12,4,p);
                        for(int i=0;i<8;i++){c.drawLine(12,2,12,5,p);c.rotate(45,12,12);}break;
                    case "settings-data":
                        c.drawRoundRect(3,4,21,9,1,1,p);c.drawRoundRect(5,9,19,20,1,1,p);c.drawLine(10,13,14,13,p);break;
                    case "analysis1127":
                        c.drawRoundRect(5,2,19,22,2,2,p);c.drawLine(8,7,16,7,p);
                        for(int i=9;i<=15;i+=3)for(int k=12;k<=17;k+=5)c.drawPoint(i,k,p);break;
                    case "tools":
                        for(int x=3;x<=13;x+=10)for(int y=3;y<=13;y+=10)c.drawRoundRect(x,y,x+7,y+7,2,2,p);break;
                    case "inventory":
                        path.moveTo(3,7);path.lineTo(12,3);path.lineTo(21,7);path.lineTo(21,17);path.lineTo(12,21);path.lineTo(3,17);path.close();
                        path.moveTo(3,7);path.lineTo(12,11);path.lineTo(21,7);path.moveTo(12,11);path.lineTo(12,21);break;
                    case "calendar":
                        c.drawRoundRect(3,5,21,21,3,3,p);c.drawLine(3,10,21,10,p);c.drawLine(8,3,8,7,p);c.drawLine(16,3,16,7,p);c.drawPoint(9,15,p);break;
                    case "statistics":
                        c.drawLine(4,20,20,20,p);c.drawLine(6,15,6,11,p);c.drawLine(12,15,12,4,p);c.drawLine(18,15,18,8,p);break;
                    case "sale":
                        path.moveTo(3,4);path.lineTo(12,4);path.lineTo(21,13);path.lineTo(13,21);path.lineTo(3,11);path.close();c.drawCircle(8,8,1,p);break;
                    case "scenario":
                        path.moveTo(3,18);path.lineTo(9,11);path.lineTo(14,14);path.lineTo(21,5);path.lineTo(15,5);path.moveTo(21,5);path.lineTo(21,11);break;
                    case "diagnostics":
                        path.moveTo(2,12);path.lineTo(7,12);path.lineTo(10,4);path.lineTo(14,20);path.lineTo(17,12);path.lineTo(22,12);break;
                }
                c.drawPath(path,p);c.restore();
            }
            @Override public void setAlpha(int alpha){p.setAlpha(alpha);}
            @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);}
            @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        };
        d.setBounds(0,0,size,size);return d;
    }
    static void decorate(TextView label,String key,int size){
        Drawable icon=icon(key,size);
        if(icon==null)return;
        label.setCompoundDrawables(icon,null,label.getCompoundDrawables()[2],null);
        label.setCompoundDrawablePadding(size/2);
    }
}
