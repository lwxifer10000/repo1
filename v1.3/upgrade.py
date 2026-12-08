from pathlib import Path
p=Path("SpotPatru/app")
def edit(path, pairs):
    s=path.read_text()
    for a,b in pairs:
        assert a in s,a
        s=s.replace(a,b)
    path.write_text(s)
edit(p/"build.gradle",[("versionCode 3; versionName '1.2'","versionCode 4; versionName '1.3'")])
j=p/"src/main/java/ro/spotpatru"
edit(j/"Spot.java",[
("interval=30000L","interval=3600000L"),
('key.isEmpty()?"Cronometru oprit · fără cheie":',''),
('key.isEmpty()?"Introdu cheia MetalpriceAPI.":',''),
('text("M E T A L   P R I C E S",13).setTextColor(0xFFEAC875);','TextView flash=text("⚡  M E T A L   P R I C E S",18);flash.setTextColor(0xFFEAC875);flash.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);'),
('text("Greutate de metal pur (grame)",16);','LinearLayout root=page; LinearLayout calculator=new LinearLayout(this);calculator.setOrientation(1);android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setColor(0xFF101214);frame.setCornerRadius(dp(16));frame.setStroke(dp(1),0xFFEAC875);calculator.setBackground(frame);root.addView(calculator);page=calculator;text("Calculator · metal pur (grame)",16);'),
('page.addView(grams);countdown','page.addView(grams);page=root;countdown'),
('USD pe uncie troy','USD, EUR, RON pe uncie troy'),
('MetalpriceAPI · verificare spot la 30 s','MetalpriceAPI / Gold API · verificare spot la 60 min'),
('if(key.isEmpty()){draw("Introdu cheia pentru actualizare.");return;}',''),
('try{conn=(HttpsURLConnection)','try{if(token.isEmpty())throw new IOException();conn=(HttpsURLConnection)'),
('msg="Ultima verificare: "','msg="MetalpriceAPI · Ultima verificare: "'),
('msg="Actualizare nereușită. Verifică internetul, cheia și limita abonamentului. Cotațiile salvate nu sunt noi.";','try{raw=Quotes.fallback(base);msg="Sursă: Gold API · verifică ora cotației.";}catch(Exception ignored){msg="Actualizare nereușită. Cotațiile salvate nu sunt noi.";}')
])
(j/"Quotes.java").write_text("""// SPDX-License-Identifier: GPL-3.0-only
package ro.spotpatru;
import org.json.*;
import java.net.URL;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
final class Quotes {
 static JSONObject get(String url)throws Exception { HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();try{c.setConnectTimeout(10000);c.setReadTimeout(10000);c.setInstanceFollowRedirects(false);try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String l;while((l=r.readLine())!=null)b.append(l);return new JSONObject(b.toString());}}finally{c.disconnect();}}
 static String fallback(String base)throws Exception {double fx=1;if(!base.equals("USD"))fx=get("https://api.frankfurter.dev/v1/latest?base=USD&symbols="+base).getJSONObject("rates").getDouble(base);JSONObject rates=new JSONObject();for(String metal:Spot.codes){try{JSONObject q=get("https://api.gold-api.com/price/"+metal);double p=q.getDouble("price")*fx;if(p>0&&Double.isFinite(p))rates.put(base+metal,p);}catch(Exception ignored){}}if(rates.length()==0)throw new IOException();return new JSONObject().put("rates",rates).put("base",base).toString();}
}
""")
edit(j/"History.java",[
("int generation;","int generation; int selected=-1; String currency=\"USD\";"),
('caption=a.text(','Button fx=new Button(a);fx.setText("USD ▾");p.addView(fx);fx.setOnClickListener(v->new AlertDialog.Builder(a).setTitle("Monedă grafic").setItems(new String[]{"USD","EUR","RON"},(d,i)->{currency=new String[]{"USD","EUR","RON"}[i];fx.setText(currency+" ▾");if(selected>=0)load(selected);}).show());caption=a.text('),
('void load(int i){final int','void load(int i){selected=i;final String unit=currency;final int'),
('final TreeMap<Integer,Double> series=data;','if(data!=null&&!unit.equals("USD")){try{JSONObject fx=Quotes.get("https://api.frankfurter.dev/v1/2000-01-01.."+LocalDate.now()+"?base=USD&symbols="+unit).getJSONObject("rates");TreeMap<Integer,Double> monthly=new TreeMap<>();TreeMap<Integer,String> dates=new TreeMap<>();Iterator<String> keys=fx.keys();while(keys.hasNext()){String k=keys.next();LocalDate dt=LocalDate.parse(k);int m=(dt.getYear()-2000)*12+dt.getMonthValue()-1;if(!dates.containsKey(m)||k.compareTo(dates.get(m))>0){dates.put(m,k);monthly.put(m,fx.getJSONObject(k).getDouble(unit));}}TreeMap<Integer,Double> converted=new TreeMap<>();for(Map.Entry<Integer,Double> e:data.entrySet())if(monthly.containsKey(e.getKey()))converted.put(e.getKey(),e.getValue()*monthly.get(e.getKey()));data=converted.size()>1?converted:null;}catch(Exception e){data=null;}}final TreeMap<Integer,Double> series=data;'),
('futures · USD/oz t','futures · "+unit+"/oz t'),
('+" USD/oz t.','+" "+unit+"/oz t.')
])
