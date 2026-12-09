from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 42; versionName '5.1-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
# Remove percentage/profit alert entry points and evaluation, retain saved records for compatibility.
t=re.sub(r'button33\(extra33,[^;\n]*?\(\)->editAlert38\(\)\);','',t)
t=t.replace('showAlerts38();','').replace('alerts38();','')
# Use existing portfolio collapse component, with persistent per-alert state.
t=t.replace('alertCard35(c,m,x);','LinearLayout alertBody51=section46(c,"alert51:"+m+":"+x.optDouble("v")+":"+unit50(x)+":"+index,metals[m]+" · "+money50(target50(x),unit50(x))+"/g");c=alertBody51;alertCard35(c,m,x);')
# Avoid reassigning captured local c: use a distinct variable for the outer card.
t=t.replace('LinearLayout c=card33(extra33,rows[m].getCurrentTextColor());LinearLayout alertBody51=section46(c,','LinearLayout alertOuter51=card33(extra33,rows[m].getCurrentTextColor());LinearLayout c=section46(alertOuter51,').replace('+"/g");c=alertBody51;alertCard35','+"/g");alertCard35')
# Keep first purity choice selectable but without the redundant label.
a=t.index('final String[][] purityNames32');b=t.index(';',a)
t=t[:a]+t[a:b].replace('"1000 ‰"','""')+t[b:]
t=t.replace('purity.setText("1000");','purity.setText("");')
# Give purchase purity input a clear hint and matching rounded style.
t=t.replace('purity.setText("");','purity.setText("");purity.setHint(tr36("Puritate (‰)","Purity (‰)"));purity.setMinHeight(dp(54));')
t=t.replace('if(alert)firstHint50(c,alertUnit47[0]);AlertDialog','if(alert)firstHint50(c,alertUnit47[0]);else form51(c);AlertDialog')
t=t.replace('    int miniPeriod=7;',r''' void form51(LinearLayout c){c.setPadding(dp(20),dp(16),dp(20),dp(16));for(int i=0;i<c.getChildCount();i++){android.view.View v=c.getChildAt(i);if(v instanceof EditText){android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF171717);bg.setCornerRadius(dp(16));bg.setStroke(dp(1),0xFF806A40);v.setBackground(bg);v.setPadding(dp(16),dp(14),dp(16),dp(14));v.setMinimumHeight(dp(54));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));v.setLayoutParams(lp);}}}
    int miniPeriod=7;''')
s.write_text(t)
