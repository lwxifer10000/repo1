from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 40; versionName '4.9'",g.read_text()))
j=p/"src/main/java/ro/spotpatru"
s=j/"Spot.java"
t=s.read_text()
# Keep purity selection, remove redundant pure label from calculator metal names.
t=t.replace('+" Pur"','').replace('+" pur"','').replace('+" Pure"','').replace('+" pure"','')
t=t.replace('tr36("Pur","Pure")','""')
# Shared modern controls.
t=t.replace('b.setText(text);b.setAllCaps(false);','b.setText(icon49(text));b.setAllCaps(false);')
t=t.replace('b.setText(text+"  ›");','b.setText(icon49(text)+"  ›");')
t=t.replace('modern46(c);AlertDialog d=','modern46(c);AlertDialog d=')
t=t.replace('modern46(c);pickers47(c);','modern46(c);pickers47(c);')
t=t.replace('if(v instanceof EditText||v instanceof android.widget.Spinner){','if(v instanceof EditText||v instanceof android.widget.Spinner){')
t=t.replace('v.setPadding(dp(12),dp(12),dp(12),dp(12));if(v instanceof EditText)','v.setPadding(dp(14),dp(12),dp(14),dp(12));if(v.getLayoutParams() instanceof LinearLayout.LayoutParams){LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams();lp.setMargins(dp(4),dp(6),dp(4),dp(6));v.setLayoutParams(lp);}if(v instanceof EditText)')
t=t.replace('void modern46(android.view.View v){','void modern46(android.view.View v){if(v instanceof android.widget.Switch){android.widget.Switch sw=(android.widget.Switch)v;sw.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFFEAC875));sw.setTrackTintList(android.content.res.ColorStateList.valueOf(0xFF655334));sw.setPadding(dp(8),dp(10),dp(8),dp(10));}')
t=t.replace('sources.addView(auto);','sources.addView(auto);modern46(auto);').replace('sec.addView(lock);','sec.addView(lock);modern46(lock);').replace('sec.addView(privacy);','sec.addView(privacy);modern46(privacy);').replace('c.addView(bg);bg.setOnCheckedChangeListener','c.addView(bg);modern46(bg);bg.setOnCheckedChangeListener')
# Refresh active views after successful cache update, not only portfolio.
t=t.replace('if(tab33==1)show33(1);','if(tab33==1||tab33==2)show33(tab33);')
t=t.replace('if(isFinishing()||isDestroyed()||!hasWindowFocus()){timer47.postDelayed(this,60000);return;}','if(isFinishing()||isDestroyed())return;if(!hasWindowFocus()){timer47.postDelayed(this,60000);return;}')
t=t.replace('timer47.postDelayed(tick47,prefs.getInt("interval47",60)*60000L);','timer47.postDelayed(tick47,Math.max(1000L,prefs.getInt("interval47",60)*60000L-(System.currentTimeMillis()-prefs.getLong("last44:time:"+currency,0))));')
t=t.replace('    int miniPeriod=7;',r''' String icon49(String text){if(text.startsWith("+"))return "＋ "+text.substring(1).trim();String k=text.toLowerCase(java.util.Locale.ROOT);String prefix=k.matches(".*(șterge|delete).*")?"×":k.matches(".*(editează|edit).*")?"✎":k.matches(".*(backup|salvează|save).*")?"▣":k.matches(".*(restaur|restore).*")?"↶":k.matches(".*(import).*")?"↓":k.matches(".*(export|raport|report).*")?"↑":k.matches(".*(vânzare|sale).*")?"⇄":k.matches(".*(alertă|alert).*")?"♧":"";return prefix.isEmpty()||text.startsWith(prefix)?text:prefix+"  "+text;}
    int miniPeriod=7;''')
s.write_text(t)
# Translate remaining exact UI literals without changing storage keys, protocol strings or file formats.
translations={
"Adaugă achiziție":"Add purchase","Alertă nouă":"New alert","Salvează":"Save","Anulează":"Cancel","Verifică valorile":"Check the values","Denumire produs":"Product name","Producător":"Manufacturer","Serie":"Serial number","Data achiziției":"Purchase date","Magazin":"Store","Greutate (g)":"Weight (g)","Puritate ‰":"Purity ‰","Cost total RON":"Total cost (RON)","Prag RON/g":"Threshold (RON/g)","Peste prag (oprit = sub prag)":"Above threshold (off = below threshold)","Evoluția portofoliului":"Portfolio performance","Istoricul se formează la actualizarea cotațiilor.":"History is recorded when quotes are refreshed.","Auriu: valoare · Gri: capital investit":"Gold: value · Grey: invested capital","Înregistrează vânzare":"Record sale","Încasare netă RON":"Net proceeds (RON)","Vinde întreaga poziție":"Sell entire holding","Confirmă":"Confirm","Valoare invalidă":"Invalid value","Istoric vânzări":"Sales history","Încasare: ":"Proceeds: "," · Profit: ":" · Profit: ","Profit realizat: ":"Realized profit: ","Export eșuat":"Export failed","Variație față de momentul creării (%)":"Change since creation (%)","Profit portofoliu (RON)":"Portfolio profit (RON)","Prag":"Threshold","Creștere (oprit = scădere)":"Increase (off = decrease)","Prag sau cotație invalidă":"Invalid threshold or quote","Alerte procentuale și profit":"Percentage and profit alerts","Metal Prices · Prag atins":"Metal Prices · Threshold reached","Prag atins":"Threshold reached","Actualizează cotațiile":"Refresh quotes","● Conectat":"● Connected","● Cotații salvate":"● Saved quotes","● În așteptare":"● Waiting","Actualizat la ":"Updated at ","Neactualizat":"Not updated","Cantitatea în grame":"Quantity in grams","Configurează cheia sursei":"Configure source API key","Sursă cotații":"Quote source","Sursă: ":"Source: ","Indisponibil":"Unavailable","Portofoliul meu":"My portfolio","Valoare totală actuală":"Current total value","Capital investit: ":"Invested capital: ","Profit / pierdere: ":"Profit / loss: ","Achiziție: ":"Purchase: ","Valoare: ":"Value: ","Șterge":"Delete","Editează":"Edit","+ Adaugă metal":"+ Add metal","+ Adaugă alertă":"+ Add alert","+ Alertă procentuală / profit":"+ Percentage / profit alert","Alerte de preț":"Price alerts","Preț actual: ":"Current price: ","Activă":"Active","Peste ":"Above ","Sub ":"Below ","Verificare la actualizarea cotațiilor în aplicație.":"Checked when quotes are refreshed in the app.","Aur":"Gold","Argint":"Silver","Paladiu":"Palladium","Platină":"Platinum","Cotații":"Quotes","Portofoliu":"Portfolio","Alerte":"Alerts","Setări":"Settings","Pur":"Pure","Metal":"Metal","Calculator":"Calculator","Istoric":"History","Astăzi":"Today","Minim":"Minimum","Maxim":"Maximum","Închide":"Close","Selectează metalul":"Select metal","Monedă":"Currency","Raport anual PDF":"Annual PDF report","Date și backup":"Data and backup","Securitate":"Security","Limba aplicației":"App language"}
import json
for f in [s,j/"History.java"]:
 text=f.read_text()
 # Skip existing bilingual expressions and constant/static declarations.
 pattern=re.compile(r'"(?:\\.|[^"\\])*"')
 lines=[]
 for line in text.splitlines(True):
  def replace(m):
   raw=m.group()
   try: val=json.loads(raw)
   except Exception:return raw
   if val not in translations or translations[val]==val:return raw
   before=line[:m.start()]
   after=line[m.end():]
   if re.search(r'(?:tr36\(|\?|:)\s*$',before) or re.match(r'\s*,\s*"'+re.escape(translations[val])+r'"',after):return raw
   if 'static final' in before or re.search(r'\bcase\s*$',before):return raw
   return '(java.util.Locale.getDefault().getLanguage().equals("ro")?'+raw+':'+json.dumps(translations[val],ensure_ascii=False)+')'
  lines.append(pattern.sub(replace,line))
 f.write_text(''.join(lines))
