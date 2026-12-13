from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
t=g.read_text()
t,n=re.subn(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 94; versionName '10.5-beta'",t)
assert n==1
g.write_text(t)
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index("LinearLayout weightRow102=")
b=t.index("boolean[] lock102=",a)
part=t[a:b]
part=part.replace("weightField104(weightRow102,tr36", "weightField104(weightRow102,tr36",1)
anchor='weightField104(weightRow102,tr36("Uncii troy (oz)","Troy ounces (oz)"),oz102);'
assert anchor in part
part=part.replace(anchor,anchor+'weight83.setHint(tr36("Greutate (g)","Weight (g)"));oz102.setHint(tr36("Greutate (oz)","Weight (oz)"));')
t=t[:a]+part+t[b:]
a=t.index(" void dailyRows92(")
b=t.index("\n",a+1)
part=t[a:b]
anchor='price.setText(String.format(java.util.Locale.getDefault(),"%.2f",e.getValue()));'
assert anchor in part
part=part.replace(anchor,'String symbol="RON".equals(currency)?"lei":"EUR".equals(currency)?"€":"USD".equals(currency)?"$":java.util.Currency.getInstance(currency).getSymbol();price.setText(String.format(java.util.Locale.getDefault(),"%.2f",e.getValue())+" "+currency+" ("+symbol+")");price.setSingleLine(true);price.setTextSize(15);')
part=part.replace("price.setTextSize(18);","")
t=t[:a]+part+t[b:]
s.write_text(t)
