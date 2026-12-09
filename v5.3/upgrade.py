from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 44; versionName '5.3-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
# Hide footer after actual quotes layout is attached, including later redraws.
t=t.replace('void show33(int tab){','void show33(int tab){if(tab==0&&home33!=null)home33.post(()->clean47(home33));')
t=t.replace('void clean47(android.view.View v){','void clean47(android.view.View v){')
t=t.replace('text.contains("GPL-3.0-only")','text.contains("GPL-3.0-only")||text.contains("Sursa selectată")||text.contains("Selected source")||text.contains("Frecvența datelor")||text.contains("Data frequency")')
# Currency picker uses explicit plain buttons, independent of shared dialog selection state.
old='new ThemedBuilder(this).setTitle(tr36("Monedă","Currency")).setItems(new String[]{"RON","EUR","USD"},(d,i)->{alertUnit47[0]=new String[]{"RON","EUR","USD"}[i];unit47.setText(alertUnit47[0]+" ▾");firstHint50(c,alertUnit47[0]);}).show()'
new='currency53(c,unit47,alertUnit47)'
assert old in t,"Currency picker anchor missing"
t=t.replace(old,new)
t=t.replace('    int miniPeriod=7;',r''' void currency53(LinearLayout form,Button selected,String[] unit){LinearLayout choices=new LinearLayout(this);choices.setOrientation(1);choices.setPadding(dp(20),dp(12),dp(20),dp(16));AlertDialog dialog=new ThemedBuilder(this).setTitle(tr36("Monedă","Currency")).setView(choices).create();for(String code:new String[]{"RON","EUR","USD"}){button33(choices,code,()->{unit[0]=code;selected.setText(code+" ▾");firstHint50(form,code);dialog.dismiss();});}dialog.show();}
    int miniPeriod=7;''')
s.write_text(t)
