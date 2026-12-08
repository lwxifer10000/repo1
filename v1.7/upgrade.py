from pathlib import Path
p=Path("SpotPatru/app")
j=p/"src/main/java/ro/spotpatru"
def edit(path,a,b):
 s=path.read_text()
 assert a in s,a
 path.write_text(s.replace(a,b))
edit(p/"build.gradle","versionCode 7; versionName '1.6'","versionCode 8; versionName '1.7'")
s=j/"Spot.java"
edit(s,'page.addView(auth);','page.addView(auth, page.indexOfChild(source)+1);')
edit(s,'text("Calculator · metal (grame)",16);','')
edit(s,'grams.setText("1");','grams.setHint("Cantitatea în grame");grams.setText("");grams.setBackgroundColor(Color.TRANSPARENT);grams.setPadding(dp(16),dp(16),dp(16),dp(16));')
edit(s,'root.addView(calculator);','LinearLayout.LayoutParams calcParams=new LinearLayout.LayoutParams(-1,-2);calcParams.setMargins(dp(4),dp(8),dp(4),dp(8));root.addView(calculator,calcParams);')
edit(s,'text("Istoric futures",26)','text("Istoric",26)')
edit(s,'Din 2000  /  USD, EUR, RON pe gram  /  Lunar','Istoric disponibil · USD, EUR, RON pe gram · Lunar')
edit(s,'rows[i].setText(metals[i]+','setMetalText(rows[i],metals[i]+')
edit(s,'    void styleButtons(android.view.View v){','''    void setMetalText(TextView view,String value){
 android.text.SpannableString span=new android.text.SpannableString(value);
 int end=value.indexOf("\\n");if(end<0)end=value.length();
 span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),0,end,33);
 if(end<value.length())span.setSpan(new android.text.style.ForegroundColorSpan(0xFFB94A4A),end+1,value.length(),33);
 view.setText(span);
 }
    void styleButtons(android.view.View v){''')
edit(s,'if(v instanceof Button){Button b=(Button)v;','if(v instanceof Button){Button b=(Button)v;if(b.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams){android.view.ViewGroup.MarginLayoutParams lp=(android.view.ViewGroup.MarginLayoutParams)b.getLayoutParams();lp.setMargins(dp(4),dp(4),dp(4),dp(4));b.setLayoutParams(lp);}')
h=j/"History.java"
edit(h,'period1=946684800','period1=0')
edit(h,'(date.getYear()-2000)*12','(date.getYear()-1970)*12')
edit(h,'(dt.getYear()-2000)*12','(dt.getYear()-1970)*12')
edit(h,'2000-01-01..','1970-01-01..')
edit(h,'2000+m/12','1970+m/12')
edit(h,'monthly-futures','monthly-futures-v17')
