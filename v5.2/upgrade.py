from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 43; versionName '5.2-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
# Keep internal indices and existing saved preferences; hide empty first option.
t=t.replace('.setItems(purityNames32[i],(d,k)->{prefs.edit().putInt("purity32:"+i,k).apply();updateCalc32();})','.setItems(java.util.Arrays.copyOfRange(purityNames32[i],1,purityNames32[i].length),(d,k)->{prefs.edit().putInt("purity32:"+i,k+1).apply();updateCalc32();})')
s.write_text(t)
