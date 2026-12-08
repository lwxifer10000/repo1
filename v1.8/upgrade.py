from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 8; versionName '1.7'","versionCode 9; versionName '1.8'")
s=j/"Spot.java"
edit(s,'History history=History.attach(this,page);','')
edit(s,'history.load(metal);history.requestRectangleOnScreen(new android.graphics.Rect(0,0,history.getWidth(),dp(280)),false);','showMetalHistory(metal);')
edit(s,'    void setMetalText(TextView view,String value){','''    void showMetalHistory(int metal){
 android.app.Dialog dialog=new android.app.Dialog(this);
 android.widget.ScrollView scroll=new android.widget.ScrollView(this);
 LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(12),dp(12),dp(12),dp(12));content.setBackgroundColor(Color.BLACK);scroll.addView(content);
 LinearLayout previous=page;
 try{page=content;Button close=new Button(this);close.setText("Înapoi");content.addView(close);close.setOnClickListener(v->dialog.dismiss());History history=History.attach(this,content);history.load(metal);styleButtons(content);}finally{page=previous;}
 dialog.setContentView(scroll);dialog.show();dialog.getWindow().setLayout(-1,-1);
 }
    void setMetalText(TextView view,String value){''')
edit(s,'if(end<value.length())span.setSpan(new android.text.style.ForegroundColorSpan(0xFFB94A4A),end+1,value.length(),33);','''if(end<value.length()){
 int metalColor=view.getCurrentTextColor();
 span.setSpan(new android.text.style.ForegroundColorSpan(metalColor),end+1,value.length(),33);
 java.util.regex.Matcher numbers=java.util.regex.Pattern.compile("[0-9][0-9.,\\\\s]*").matcher(value);
 while(numbers.find())if(numbers.start()>end)span.setSpan(new android.text.style.ForegroundColorSpan(0xFFB94A4A),numbers.start(),numbers.end(),33);
 }''')
# Hide redundant provider label, retaining failure and freshness information.
t=s.read_text().replace('msg="Sursă: "+providers[source];','msg="";')
s.write_text(t)
h=j/"History.java"
t=h.read_text()
# Keep the selected metal fixed inside its dedicated dialog by hiding the metal selector row.
import re
# Existing constructor creates metal buttons; hide only buttons whose labels match metal names.
edit(h,'stats=a.text("",14);','''stats=a.text("",14);
 hideMetalSelectors(p);''')
edit(h,'    double widthFraction(){','''    void hideMetalSelectors(android.view.View v){
 if(v instanceof Button){String label=((Button)v).getText().toString().trim();if(label.matches("(?i)^(aur|argint|paladiu|platină|platina|gold|silver|palladium|platinum)(\\\\s.*)?$"))v.setVisibility(android.view.View.GONE);}
 if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)hideMetalSelectors(g.getChildAt(i));}
 }
    double widthFraction(){''')
