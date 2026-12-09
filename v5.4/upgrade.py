from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 45; versionName '5.4-beta'",g.read_text()))
j=p/"src/main/java/ro/spotpatru"
for f in [j/"Spot.java",j/"History.java"]:
 t=f.read_text()
 t=re.sub(r'(\b(?:String\s*\[\s*\]\s*metals|String\s+metals\s*\[\s*\])\s*=\s*)(?:new\s+String\s*\[\s*\]\s*)?\{[^{};]*\}',r'\1new String[]{metalName54(0),metalName54(1),metalName54(2),metalName54(3)}',t)
 t=re.sub(r'\bmetals\s*\[([^\[\]]+)\]',r'metalName54(\1)',t)
 a=t.rfind('}')
 t=t[:a]+''' static String metalName54(int i){String[] names=java.util.Locale.getDefault().getLanguage().equals("ro")?new String[]{"Aur","Argint","Paladiu","Platină"}:new String[]{"Gold","Silver","Palladium","Platinum"};return i>=0&&i<names.length?names[i]:"";}
 '''+t[a:]
 if f.name=="Spot.java":
  t=t.replace('button33(choices,code,','button33(choices,currencyLabel54(code),').replace('selected.setText(code+" ▾")','selected.setText(currencyLabel54(code)+" ▾")').replace('unit47.setText(alertUnit47[0]+" ▾")','unit47.setText(currencyLabel54(alertUnit47[0])+" ▾")').replace('button33(c,alertUnit47[0]+" ▾"','button33(c,currencyLabel54(alertUnit47[0])+" ▾"').replace('n,unit):"—"','n,currencyLabel54(unit)):"—"')
  a=t.index('void settings39()'); b=t.index('{',a);depth=1;i=b+1
  while depth:
   if t[i]=='{':depth+=1
   if t[i]=='}':depth-=1
   i+=1
  t=t[:i-1]+'button33(extra33,tr36("ⓘ Despre aplicație","ⓘ About"),()->about54());'+t[i-1:]
  t=t.replace('    int miniPeriod=7;',r''' String currencyLabel54(String code){return code.equals("EUR")?"€ · EUR":code.equals("USD")?"$ · USD":code.equals("RON")?"lei · RON":code;}
 void about54(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(20),dp(20),dp(20),dp(20));TextView msg=new TextView(this);msg.setText("Made with ❤️ and always FOSS.");msg.setTextColor(0xFFEAC875);msg.setTextSize(18);msg.setGravity(android.view.Gravity.CENTER);msg.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD_ITALIC);msg.setPadding(dp(16),dp(24),dp(16),dp(24));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xFF171717);bg.setCornerRadius(dp(18));bg.setStroke(dp(1),0xFFEAC875);msg.setBackground(bg);c.addView(msg,new LinearLayout.LayoutParams(-1,-2));new ThemedBuilder(this).setTitle(tr36("Despre aplicație","About")).setView(c).setPositiveButton(tr36("Închide","Close"),null).show();}
    int miniPeriod=7;''')
 f.write_text(t)
