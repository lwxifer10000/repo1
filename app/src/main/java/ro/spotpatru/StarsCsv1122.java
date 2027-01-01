package ro.spotpatru;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.*;
import java.time.*;
import java.util.*;
import org.json.*;

/** Independent reader for the Stars-Stacks record_type CSV interchange format.
 *  Purchase costs follow the source line total, not a second addition of optional fees.
 *  All sales are reconciled against their explicit purchase allocations before any writes. */
final class StarsCsv1122 {
    static final int MAX_ROWS=CsvPortfolio.MAX_ROWS, MAX_RECORD_CHARS=65536;
    interface Fx { JSONObject resolve(LocalDate day,String unit)throws Exception; }
    static final class Result {
        final JSONArray holdings=new JSONArray(),sales=new JSONArray();
        final String unit;
        Document source;
        final Map<String,JSONObject> purchaseRows=new LinkedHashMap<>();
        Result(String unit){this.unit=unit;}
    }
    static final class Document {
        final Map<Long,Map<String,String>> purchases=new LinkedHashMap<>(),sales=new LinkedHashMap<>(),allocations=new LinkedHashMap<>();
        boolean legacy, fullNative;
        JSONArray nativeRows, nativeSales;
        Set<LocalDate> dates()throws Exception{
            Set<LocalDate> dates=new TreeSet<>();
            for(Map<String,String> p:purchases.values())dates.add(date(p,"purchase_date"));
            for(Map<String,String> s:sales.values())dates.add(date(s,"sale_date"));
            return dates;
        }
    }
    /** Bounded UTF-8 RFC-style reader: quoted commas, escaped quotes, CRLF and embedded newlines. */
    static final class Reader implements Closeable {
        final PushbackReader in;
        int chars;
        Reader(InputStream source)throws IOException{
            if(source==null)throw new IOException("Missing CSV");
            in=new PushbackReader(new BufferedReader(new InputStreamReader(new FilterInputStream(source){
                long n;void count(int v)throws IOException{if(v>0&&(n+=v)>PortableBackup.MAX_ARCHIVE_BYTES)throw new IOException("CSV size limit");}
                @Override public int read()throws IOException{int b=super.read();count(b<0?0:1);return b;}
                @Override public int read(byte[] b,int off,int len)throws IOException{int k=super.read(b,off,len);count(k);return k;}
            },StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT))),1);
        }
        int next()throws IOException{int c=in.read();if(c>=0&&++chars>MAX_RECORD_CHARS)throw new IOException("CSV record too long");return c;}
        List<String> row()throws IOException{
            chars=0;List<String> fields=new ArrayList<>();StringBuilder b=new StringBuilder();boolean quoted=false,closed=false,seen=false;
            int c;
            while((c=next())!=-1){
                seen=true;
                if(quoted){
                    if(c=='"'){int n=next();if(n=='"')b.append('"');else{quoted=false;closed=true;if(n>=0)in.unread(n);}}
                    else b.append((char)c);
                }else if(c==','||c=='\n'||c=='\r'){
                    fields.add(b.toString());b.setLength(0);closed=false;
                    if(fields.size()>128)throw new IOException("CSV columns limit");
                    if(c!=','){if(c=='\r'){int n=next();if(n>=0&&n!='\n')in.unread(n);}return fields;}
                }else if(c=='"'&&b.length()==0&&!closed)quoted=true;
                else if(c=='"'||closed)throw new IOException("Malformed CSV quoting");
                else b.append((char)c);
            }
            if(quoted)throw new IOException("Unclosed CSV quote");
            if(!seen&&b.length()==0&&fields.isEmpty())return null;
            fields.add(b.toString());return fields;
        }
        @Override public void close()throws IOException{in.close();}
    }
    static Document parse(InputStream input)throws Exception{
        Document d=new Document();
        try(Reader csv=new Reader(input)){
            List<String> header=null,row;int n=0;while((row=csv.row())!=null){
                if(row.size()==1&&row.get(0).trim().isEmpty())continue;
                if(header==null){
                    row.set(0,row.get(0).replace("\uFEFF","").trim());
                    if(row.get(0).startsWith("#"))continue;
                    header=new ArrayList<>();for(String col:row){String k=col.trim();if(k.isEmpty()||header.contains(k))throw new IOException("Invalid CSV header");header.add(k);}
                    d.legacy=header.equals(Arrays.asList("metal","grams","purity","cost_RON"));
                    d.fullNative=header.equals(CsvFull1123.HEADER_COLUMNS);
                    if(d.legacy||d.fullNative){d.nativeRows=new JSONArray();d.nativeSales=new JSONArray();}
                    else if(!header.contains("record_type")||!header.contains("id"))throw new IOException("Unknown CSV format");
                    continue;
                }
                if(++n>MAX_ROWS||row.size()>header.size())throw new IOException("CSV record limit or excess columns");
                Map<String,String> fields=new LinkedHashMap<>();for(int i=0;i<header.size();i++)fields.put(header.get(i),i<row.size()?row.get(i).trim():"");
                if(d.fullNative){CsvFull1123.readRow(fields,d.nativeRows,d.nativeSales);continue;}
                if(d.legacy){
                    int m=metal(req(fields,"metal"));double g=positive(fields,"grams"),p=positive(fields,"purity"),cost=nonnegative(fields,"cost_RON");
                    if(p>1000)throw new IOException("Invalid purity");
                    d.nativeRows.put(new JSONObject().put("m",m).put("g",g).put("p",p).put("cost",cost));continue;
                }
                String type=req(fields,"record_type");long id=id(fields,"id");
                Map<Long,Map<String,String>> map=type.equals("purchase")?d.purchases:type.equals("sale")?d.sales:type.equals("sale_allocation")?d.allocations:null;
                if(map==null||map.put(id,fields)!=null)throw new IOException("Unknown or duplicate CSV record");
            }
            if(header==null)throw new IOException("CSV header missing");
        }
        if(d.fullNative)CsvFull1123.validate(d.nativeRows,d.nativeSales);else if(!d.legacy)validate(d);
        return d;
    }
    static void validate(Document d)throws Exception{
        Map<Long,Long> used=new HashMap<>(),sold=new HashMap<>();
        for(Map.Entry<Long,Map<String,String>> e:d.purchases.entrySet()){
            Map<String,String> p=e.getValue();date(p,"purchase_date");metal(req(p,"metal"));grams(p);
            double purity=positive(p,"purity");if(purity>1)throw new IOException("Stars purity must be a fraction");
            long quantity=quantity(p,"quantity");if(remaining(p)>quantity)throw new IOException("Invalid remaining quantity");purchaseTotal(p);req(p,"product_name");
        }
        for(Map<String,String> s:d.sales.values()){date(s,"sale_date");quantity(s,"quantity_sold");saleTotal(s);req(s,"product_name");}
        for(Map<String,String> a:d.allocations.values()){
            long p=id(a,"allocation_purchase_id"),s=id(a,"allocation_sale_id"),q=quantity(a,"quantity_allocated");
            if(!d.purchases.containsKey(p)||!d.sales.containsKey(s))throw new IOException("Unknown allocation reference");
            Map<String,String> purchase=d.purchases.get(p), sale=d.sales.get(s);
            if(!req(purchase,"product_name").equals(req(sale,"product_name"))||date(sale,"sale_date").isBefore(date(purchase,"purchase_date")))throw new IOException("Mismatched allocation");
            used.merge(p,q,Math::addExact);sold.merge(s,q,Math::addExact);allocationCost(a);
        }
        for(Map.Entry<Long,Map<String,String>> e:d.purchases.entrySet()){
            long q=quantity(e.getValue(),"quantity"),u=used.getOrDefault(e.getKey(),0L);
            if(u>q||q-u!=remaining(e.getValue()))throw new IOException("Purchase quantity does not match sale allocations");
        }
        for(Map.Entry<Long,Map<String,String>> e:d.sales.entrySet()){
            if(sold.getOrDefault(e.getKey(),0L)!=quantity(e.getValue(),"quantity_sold"))throw new IOException("Sale quantity does not match allocations");
        }
    }
    static Result convert(Document d,String unit,Fx lookup)throws Exception{
        if(!Arrays.asList(QuoteEngine.UNITS).contains(unit))throw new IOException("Invalid currency");
        Result result=new Result(d.legacy||d.fullNative?"RON":unit);result.source=d;
        if(d.legacy||d.fullNative){for(int i=0;i<d.nativeRows.length();i++)result.holdings.put(d.nativeRows.getJSONObject(i));if(d.fullNative)for(int i=0;i<d.nativeSales.length();i++)result.sales.put(d.nativeSales.getJSONObject(i));return result;}
        validate(d);
        Map<LocalDate,JSONObject> rates=new HashMap<>();
        Fx fx=(day,u)->{JSONObject x=rates.get(day);if(x==null){x="RON".equals(u)?new JSONObject().put("rate",1).put("date",day.toString()):lookup.resolve(day,u);LocalDate date=LocalDate.parse(x.getString("date"));if(!QuoteEngine.positive(x.getDouble("rate"))||date.isAfter(day)||date.isBefore(day.minusDays(7)))throw new IOException("Missing historical FX");rates.put(day,x);}return x;};
        Map<Long,BigDecimal> allocatedCosts=new HashMap<>();
        Map<Long,List<Map.Entry<Long,Map<String,String>>>> bySale=new LinkedHashMap<>();
        for(Map.Entry<Long,Map<String,String>> e:d.allocations.entrySet()){
            Map<String,String> a=e.getValue();allocatedCosts.merge(id(a,"allocation_purchase_id"),MoneyMath.decimal(allocationCost(a)),BigDecimal::add);
            bySale.computeIfAbsent(id(a,"allocation_sale_id"),k->new ArrayList<>()).add(e);
        }
        for(Map.Entry<Long,Map<String,String>> e:d.purchases.entrySet()){
            Map<String,String> p=e.getValue();long remaining=remaining(p);
            double total=purchaseTotal(p),open=MoneyMath.finite(MoneyMath.decimal(total).subtract(allocatedCosts.getOrDefault(e.getKey(),BigDecimal.ZERO)));
            if(open< -0.0000001||remaining==0&&Math.abs(open)>0.01)throw new IOException("Allocated cost does not reconcile with purchase total");
            if(open<0)open=0;
            JSONObject x=holding(p,remaining,open,unit,fx);
            x.put("stars1122","purchase:"+e.getKey()).put("starsFingerprint1122",fingerprint(p))
              .put("starsStable1123",purchaseStable(p)).put("starsRemaining1123",remaining);
            result.purchaseRows.put("purchase:"+e.getKey(),x);
            if(remaining>0)result.holdings.put(x);
        }
        for(Map.Entry<Long,Map<String,String>> saleEntry:d.sales.entrySet()){
            Map<String,String> sale=saleEntry.getValue();long quantity=quantity(sale,"quantity_sold");double proceeds=saleTotal(sale),allocated=0;
            LocalDate saleDate=date(sale,"sale_date");JSONObject saleFx=fx.resolve(saleDate,unit);
            List<Map.Entry<Long,Map<String,String>>> allocations=bySale.get(saleEntry.getKey());
            double basis=0;for(Map.Entry<Long,Map<String,String>> a:allocations)basis=MoneyMath.finite(MoneyMath.decimal(basis).add(MoneyMath.decimal(allocationCost(a.getValue()))));
            if(!val(sale,"total_cost_basis").isEmpty()&&Math.abs(basis-nonnegative(sale,"total_cost_basis"))>Math.max(0.01,Math.abs(basis)*1e-10))throw new IOException("Sale cost basis does not match allocations");
            for(int i=0;i<allocations.size();i++){
                Map.Entry<Long,Map<String,String>> a=allocations.get(i);Map<String,String> row=a.getValue(),p=d.purchases.get(id(row,"allocation_purchase_id"));
                long q=quantity(row,"quantity_allocated");
                double amount=i==allocations.size()-1?MoneyMath.subtract(proceeds,allocated):MoneyMath.portion(proceeds,q,quantity);allocated=MoneyMath.finite(MoneyMath.decimal(allocated).add(MoneyMath.decimal(amount)));
                JSONObject x=holding(p,q,allocationCost(row),unit,fx);
                x.put("sale",MoneyMath.divide(amount,saleFx.getDouble("rate"))).put("saleOriginal119",amount).put("saleUnit119",unit).put("saleFx119",saleFx.getDouble("rate")).put("saleFxDate1122",saleFx.getString("date")).put("saleFxManual1123",saleFx.optBoolean("manual")).put("sold",saleDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
                x.put("stars1122","allocation:"+a.getKey()).put("starsFingerprint1122",fingerprint(p,sale,row)).put("starsSaleId1122",saleEntry.getKey()).put("starsSaleNotes1122",val(sale,"sale_notes")).put("starsPurchaseId1123",id(row,"allocation_purchase_id")).put("starsQuantity1123",q).put("starsStable1123",allocationStable(p,sale,row));
                result.sales.put(x);
            }
        }
        return result;
    }
    static JSONObject holding(Map<String,String> p,long quantity,double amount,String unit,Fx fx)throws Exception{
        LocalDate day=date(p,"purchase_date");JSONObject rate=fx.resolve(day,unit);double v=rate.getDouble("rate");
        return new JSONObject().put("m",metal(req(p,"metal"))).put("g",MoneyMath.multiply(grams(p),quantity)).put("p",MoneyMath.multiply(positive(p,"purity"),1000))
          .put("cost",MoneyMath.divide(amount,v)).put("costOriginal61",amount).put("costUnit61",unit).put("costFx61",v).put("costFxDate119",rate.getString("date")).put("costFxManual1122",rate.optBoolean("manual"))
          .put("date",day.toString()).put("name",req(p,"product_name")).put("shop",val(p,"seller_name")).put("starsOrder1122",val(p,"order_number")).put("starsNotes1122",val(p,"purchase_notes")).put("starsType1122",val(p,"product_type")).put("starsForm1122",val(p,"product_form")).put("starsPayment1122",val(p,"payment_method"))
          .put("starsFees1122",new JSONObject().put("shipping",val(p,"shipping_cost")).put("tax",val(p,"tax_amount")).put("payment",val(p,"payment_fees")).put("other",val(p,"other_fees")));
    }
    static Map<String,String> withRemaining(Map<String,String> p,long remaining){
        Map<String,String> copy=new LinkedHashMap<>(p);copy.put("quantity_remaining",String.valueOf(remaining));return copy;
    }
    static String purchaseStable(Map<String,String> p)throws Exception{
        Map<String,String> copy=new LinkedHashMap<>(p);copy.remove("quantity_remaining");return fingerprint(copy);
    }
    static String allocationStable(Map<String,String> p,Map<String,String> s,Map<String,String> a)throws Exception{return fingerprint(Collections.singletonMap("purchase",purchaseStable(p)),s,a);}
    @SafeVarargs static String fingerprint(Map<String,String>... maps)throws Exception{
        java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");
        for(Map<String,String> m:maps)for(Map.Entry<String,String> e:new TreeMap<>(m).entrySet()){
            for(String part:new String[]{e.getKey(),e.getValue()}){byte[] bytes=part.getBytes(StandardCharsets.UTF_8);d.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array());d.update(bytes);}
        }return Base64.getEncoder().encodeToString(d.digest());
    }
    static int metal(String code)throws IOException{int m=Arrays.asList(QuoteEngine.METALS).indexOf(code);if(m<0)throw new IOException("Unsupported metal");return m;}
    static double grams(Map<String,String> p)throws Exception{
        double weight=positive(p,"unit_weight");String unit=req(p,"weight_unit");double factor;
        switch(unit){case "G":factor=1;break;case "KG":factor=1000;break;case "OZT":factor=QuoteEngine.OZ;break;case "GRAIN":factor=QuoteEngine.OZ/480;break;default:throw new IOException("Unsupported mass unit");}
        return MoneyMath.multiply(weight,factor);
    }
    static double purchaseTotal(Map<String,String> p)throws Exception{return val(p,"purchase_line_total").isEmpty()?MoneyMath.multiply(nonnegative(p,"unit_purchase_price"),quantity(p,"quantity")):nonnegative(p,"purchase_line_total");}
    static double saleTotal(Map<String,String> s)throws Exception{return val(s,"total_proceeds").isEmpty()?MoneyMath.multiply(nonnegative(s,"sale_price_per_unit"),quantity(s,"quantity_sold")):nonnegative(s,"total_proceeds");}
    static double allocationCost(Map<String,String> a)throws Exception{return val(a,"allocated_cost_basis").isEmpty()?MoneyMath.multiply(nonnegative(a,"unit_cost_basis"),quantity(a,"quantity_allocated")):nonnegative(a,"allocated_cost_basis");}
    static long remaining(Map<String,String> p)throws Exception{return val(p,"quantity_remaining").isEmpty()?quantity(p,"quantity"):nonnegativeLong(p,"quantity_remaining");}
    static long id(Map<String,String> row,String key)throws Exception{long n=Long.parseLong(req(row,key));if(n<=0)throw new IOException("Invalid identifier");return n;}
    static long quantity(Map<String,String> row,String key)throws Exception{long n=nonnegativeLong(row,key);if(n==0||n>1000000)throw new IOException("Invalid quantity");return n;}
    static long nonnegativeLong(Map<String,String> row,String key)throws Exception{long n=Long.parseLong(req(row,key));if(n<0)throw new IOException("Invalid integer");return n;}
    static double nonnegative(Map<String,String> row,String key)throws Exception{double n=Double.parseDouble(req(row,key));if(!Double.isFinite(n)||n<0)throw new IOException("Invalid amount");return n;}
    static double positive(Map<String,String> row,String key)throws Exception{double n=nonnegative(row,key);if(n<=0)throw new IOException("Invalid amount");return n;}
    static LocalDate date(Map<String,String> row,String key)throws Exception{LocalDate d=LocalDate.parse(req(row,key));if(d.isBefore(LocalDate.of(1999,1,1))||d.isAfter(LocalDate.now()))throw new IOException("Date outside available FX history");return d;}
    static String val(Map<String,String> row,String key){return row.getOrDefault(key,"");}
    static String req(Map<String,String> row,String key)throws IOException{String v=val(row,key);if(v.isEmpty())throw new IOException("Missing "+key);return v;}
}
