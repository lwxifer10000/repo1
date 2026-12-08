from pathlib import Path
import re
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 11; versionName '2.0'","versionCode 12; versionName '2.1'")
s=j/"Spot.java"
edit(s,'scroll.addView(content);','''android.graphics.drawable.GradientDrawable outer=new android.graphics.drawable.GradientDrawable();outer.setColor(0xFF08090B);outer.setCornerRadius(dp(28));outer.setStroke(dp(1),rows[metal].getCurrentTextColor());content.setBackground(outer);
 android.widget.FrameLayout shell=new android.widget.FrameLayout(this);shell.setPadding(dp(8),dp(8),dp(8),dp(8));shell.setBackgroundColor(Color.BLACK);shell.addView(content,new android.widget.FrameLayout.LayoutParams(-1,-2));scroll.addView(shell);''')
edit(s,'dialog.getWindow().setLayout(-1,-1);','dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));dialog.getWindow().setLayout(-1,-1);')
edit(s,'new AlertDialog.Builder(this)','new ThemedBuilder(this)')
edit(s,'    void showMetalHistory(int metal){','''    class ThemedBuilder extends AlertDialog.Builder {
 ThemedBuilder(android.content.Context context){super(context);}
 @Override public AlertDialog show(){AlertDialog dialog=super.show();decorateDialog(dialog);return dialog;}
 }
 void decorateDialog(AlertDialog dialog){
 android.view.Window window=dialog.getWindow();if(window==null)return;
 android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF101217);bg.setCornerRadius(dp(26));bg.setStroke(dp(1),0xFFEAC875);
 window.setBackgroundDrawable(bg);
 window.setLayout((int)(getResources().getDisplayMetrics().widthPixels*.90),-2);
 android.view.View decor=window.getDecorView();decor.setClipToOutline(true);
 tintDialog(decor);
 android.widget.ListView list=dialog.getListView();if(list!=null){list.setBackgroundColor(Color.TRANSPARENT);list.setDivider(new android.graphics.drawable.ColorDrawable(0xFF30343B));list.setDividerHeight(dp(1));list.setOnHierarchyChangeListener(new android.view.ViewGroup.OnHierarchyChangeListener(){public void onChildViewAdded(android.view.View parent,android.view.View child){tintDialog(child);}public void onChildViewRemoved(android.view.View parent,android.view.View child){}});}
 for(int which:new int[]{-1,-2,-3}){Button b=dialog.getButton(which);if(b!=null)styleButtons(b);}
 }
 void tintDialog(android.view.View v){
 if(v instanceof EditText){EditText e=(EditText)v;e.setTextColor(0xFFF4E5BC);e.setHintTextColor(0xFF999999);android.graphics.drawable.GradientDrawable input=new android.graphics.drawable.GradientDrawable();input.setColor(0xFF08090B);input.setCornerRadius(dp(14));input.setStroke(dp(1),0xFFEAC875);e.setBackground(input);e.setPadding(dp(12),dp(12),dp(12),dp(12));}
 else if(v instanceof TextView){((TextView)v).setTextColor(0xFFF4D783);}
 if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)tintDialog(g.getChildAt(i));}
 }
    void showMetalHistory(int metal){''')
# Builders that call create().show() also get the themed window.
t=s.read_text().replace('new android.app.AlertDialog.Builder(this)','new ThemedBuilder(this)')
s.write_text(t)
