from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 88; versionName '9.9-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a='b95.setMaxLines(2);'
assert a in t
t=t.replace(a,'''b95.setMaxLines(2);b95.setAllCaps(false);b95.setSingleLine(false);b95.setMaxLines(2);b95.setIncludeFontPadding(false);b95.setMinHeight(0);b95.setMinimumHeight(0);b95.setPadding(dp(4),dp(8),dp(4),dp(8));b95.setCompoundDrawablePadding(dp(5));b95.setTextSize(11);b95.setAutoSizeTextTypeUniformWithConfiguration(9,11,1,android.util.TypedValue.COMPLEX_UNIT_SP);b95.setElevation(0);b95.setStateListAnimator(null);b95.setBackgroundTintList(null);b95.setBackground(frame84(0xFF211B12,0xFF65543A,12));final Button stable99=b95;stable99.post(()->{stable99.setBackgroundTintList(null);stable99.setBackground(frame84(0xFF211B12,0xFF65543A,12));stable99.setPadding(dp(4),dp(8),dp(4),dp(8));stable99.setMinimumWidth(0);stable99.setMinWidth(0);stable99.setMinimumHeight(0);stable99.setMinHeight(0);stable99.setAllCaps(false);stable99.setTextColor(0xFFE8D6B5);stable99.setElevation(0);stable99.setStateListAnimator(null);});''')
t=t.replace('dp(70),1','dp(78),1')
t=t.replace('actionSpace98.setMargins(0,dp(12),0,dp(12))','actionSpace98.setMargins(dp(2),dp(12),dp(2),dp(12))')
s.write_text(t)
