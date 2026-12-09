from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 47; versionName '5.6-beta'",g.read_text()))
j=p/"src/main/java/ro/spotpatru"
for f in [j/"Spot.java",j/"History.java",j/"Quotes.java"]:
 t=f.read_text()
 t=t.replace('"XAU","XAG","XPD","XPT"','"XAU","XAG","XPD","XPT","XCU"')
 t=t.replace('"Aur","Argint","Paladiu","Platină"','"Aur","Argint","Paladiu","Platină","Cupru"').replace('"Gold","Silver","Palladium","Platinum"','"Gold","Silver","Palladium","Platinum","Copper"')
 t=t.replace('metalName54(2),metalName54(3)}','metalName54(2),metalName54(3),metalName54(4)}')
 if f.name=="Spot.java":
  t=re.sub(r'(new\s+TextView\s*)\[4\]',r'\1[5]',t)
  t=t.replace('{"","999","950","900","850"}}','{"","999","950","900","850"},{"","999","995","990"}}').replace('{"Pur","999","950","900","850"}}','{"Pur","999","950","900","850"},{"","999","995","990"}}').replace('{1000,999,950,900,850}}','{1000,999,950,900,850},{1000,999,995,990}}')
  # Expand metal loops only, leaving navigation and provider loops intact.
  t=re.sub(r'for\s*\(int\s+(\w+)\s*=\s*0;\s*\1<4;\s*\1\+\+\)(\s*\{)?',lambda m:m.group(0).replace('<4','<5') if re.search(r'rows\[|codes\[|metals\[|metalName54\(|labels32\[|quote33\(',t[m.end():m.end()+350]) and not re.search(r'nav33|providers\[',t[m.end():m.end()+180]) else m.group(0),t)
  t=t.replace('m>=4','m>=5').replace('m<0||m>3','m<0||m>4')
  t=t.replace('tr36("Alexandrit","Alexandrite"),tr36("Cupru","Copper")','tr36("Alexandrit","Alexandrite")').replace('Pietre prețioase și cupru','Pietre prețioase').replace('Gemstones and copper','Gemstones')
  # Extend four-entry metal palette arrays while preserving existing colors.
  t=re.sub(r'(\b(?:int\s*\[\]\s*(?:colors|colors32|tints|metalColors)|int\s+(?:colors|tints)\s*\[\])\s*=\s*(?:new int\[\]\s*)?\{)(0x[0-9A-Fa-f]+(?:\s*,\s*0x[0-9A-Fa-f]+){3})(\})',r'\1\2,0xFFEAC875\3',t)
 if f.name=="Quotes.java":
  # Do not let unsupported XCU requests break existing fallback quotes.
  t=t.replace('for(String metal:Spot.codes){','for(String metal:Spot.codes){if("XCU".equals(metal))continue;')
  # Copper is deliberately not converted from an unverified provider unit.
 f.write_text(t)
