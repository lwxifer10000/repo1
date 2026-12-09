from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 65; versionName '7.4-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java";t=s.read_text()
for url in ["https://integrate.api.nvidia.com/v1/models","https://docs.api.nvidia.com/","https://raw.githubusercontent.com/lwxifer10000/repo1/main/data/gemfields.json"]:
 t=t.replace(',"'+url+'"','')
anchor='colour.setSelection(3);clarity.setSelection(5);'
assert anchor in t
t=t.replace(anchor,anchor+'''
 TextView nvDiamond74=label33(diamond,"",14,0xFFDCE9F5);
 button33(diamond,tr36("Estimare NVIDIA AI","NVIDIA AI estimate"),()->nv74(0,weight,nvDiamond74," GIA diamond colour "+colour.getSelectedItem()+", clarity "+clarity.getSelectedItem()+", shape "+shape.getSelectedItem()+"."));
 ''',1)
anchor='void nv70(int n,EditText weight,TextView result){'
assert anchor in t
t=t.replace(anchor,anchor+'nv74(n,weight,result,"");}\n void nv74(int n,EditText weight,TextView result,String attributes){',1)
t=t.replace('+" carats in "+currency+". State assumptions','+" carats in "+currency+"."+attributes+" State assumptions',1)
# Remove obsolete encrypted credentials from superseded integrations, not NVIDIA.
anchor='void nvSettings70(){'
assert anchor in t
t=t.replace(anchor,anchor+'''
 prefs.edit().remove("ebayId70").remove("ebaySecret70").apply();
 ''',1)
# Remove unreachable legacy no-op code only when exact match is present.
t=t.replace('void hideCopperSelector60(android.view.View v){}','')
s.write_text(t)
