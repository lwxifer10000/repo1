package ro.spotpatru;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Complete financial CSV, with readable columns and lossless non-document metadata.
 * Legacy four-column CSV remains separately available. No file URIs or document bytes are exported. */
final class CsvFull1123 {
    static final List<String> HEADER_COLUMNS=Arrays.asList("metal_prices_record_type","id","metal","grams","purity","cost_RON","purchase_date","name","shop","sale_RON","sold_epoch_ms","details_json");
    static JSONObject sanitized(JSONObject row)throws Exception{
        JSONObject copy=new JSONObject(row.toString());copy.remove("photo45");copy.remove("invoice45");return copy;
    }
    static String safeCell(String raw){
        // Prevent spreadsheet formula evaluation in free-form text fields. Actual text is retained in JSON.
        return raw.matches("(?s)^\\s*[=+@-].*")||!raw.isEmpty()&&"\t\r".indexOf(raw.charAt(0))>=0?"'"+raw:raw;
    }
    static String quote(String value){return "\""+value.replace("\"","\"\"")+"\"";}
    static void write(JSONArray holdings,JSONArray sales,OutputStream output)throws Exception{
        if(output==null)throw new IOException("Missing output");
        if((long)holdings.length()+sales.length()>CsvPortfolio.MAX_ROWS)throw new IOException("CSV record limit");
        try(Writer out=new BufferedWriter(new OutputStreamWriter(new FilterOutputStream(output){long count;void check(int n)throws IOException{if((count+=n)>PortableBackup.MAX_ARCHIVE_BYTES)throw new IOException("CSV size limit");}@Override public void write(int v)throws IOException{check(1);out.write(v);}@Override public void write(byte[] b,int off,int len)throws IOException{check(len);out.write(b,off,len);}},StandardCharsets.UTF_8))){
            out.write(String.join(",",HEADER_COLUMNS));out.write("\r\n");
            for(int g=0;g<2;g++){JSONArray rows=g==0?holdings:sales;
                for(int i=0;i<rows.length();i++){JSONObject x=sanitized(rows.getJSONObject(i));String json=x.toString();
                    String[] cells={g==0?"holding":"sale",safeCell(x.getString("id119")),QuoteEngine.METALS[x.getInt("m")],String.valueOf(x.getDouble("g")),String.valueOf(x.getDouble("p")),String.valueOf(x.getDouble("cost")),safeCell(x.optString("date")),safeCell(x.optString("name")),safeCell(x.optString("shop")),g==0?"":String.valueOf(x.getDouble("sale")),g==0?"":String.valueOf(x.getLong("sold")),json};
                    StringJoiner line=new StringJoiner(",");for(String cell:cells)line.add(quote(cell));
                    String value=line.toString();if(value.length()+2>StarsCsv1122.MAX_RECORD_CHARS||json.getBytes(StandardCharsets.UTF_8).length>StarsCsv1122.MAX_RECORD_CHARS)throw new IOException("CSV record too large");out.write(value);out.write("\r\n");
                }
            }
        }
    }
    static void readRow(Map<String,String> fields,JSONArray holdings,JSONArray sales)throws Exception{
        String type=fields.get("metal_prices_record_type");
        if(!"holding".equals(type)&&!"sale".equals(type))throw new IOException("Unknown financial record");
        JSONObject x=ArchiveReader.read(new ByteArrayInputStream(fields.get("details_json").getBytes(StandardCharsets.UTF_8)),StarsCsv1122.MAX_RECORD_CHARS);
        if(x.has("photo45")||x.has("invoice45"))throw new IOException("CSV cannot contain document references");
        String id=x.getString("id119");
        if(id.isEmpty()||id.length()>128||!safeCell(id).equals(fields.get("id"))||!QuoteEngine.METALS[x.getInt("m")].equals(fields.get("metal"))||
          Double.compare(x.getDouble("g"),Double.parseDouble(fields.get("grams")))!=0||Double.compare(x.getDouble("p"),Double.parseDouble(fields.get("purity")))!=0||Double.compare(x.getDouble("cost"),Double.parseDouble(fields.get("cost_RON")))!=0)throw new IOException("CSV columns disagree with financial record");
        if("sale".equals(type)){
            if(Double.compare(x.getDouble("sale"),Double.parseDouble(fields.get("sale_RON")))!=0||x.getLong("sold")!=Long.parseLong(fields.get("sold_epoch_ms")))throw new IOException("CSV sale columns disagree");
            sales.put(x);
        }else holdings.put(x);
    }
    static void validate(JSONArray holdings,JSONArray sales)throws Exception{
        Set<String> ids=new HashSet<>();
        for(JSONArray group:new JSONArray[]{holdings,sales})for(int i=0;i<group.length();i++){JSONObject x=group.getJSONObject(i);if(!ids.add(x.getString("id119")))throw new IOException("Duplicate record ID");}
        PortableBackup.validate(new JSONObject().put("schema",2).put("hold33",holdings).put("sales38",sales).put("alerts33",new JSONArray()));
    }
    static boolean same(JSONObject a,JSONObject b)throws Exception{return canonical(sanitized(a)).equals(canonical(sanitized(b)));}
    static String canonical(Object v)throws Exception{
        if(v instanceof JSONObject){JSONObject x=(JSONObject)v;TreeMap<String,Object> sorted=new TreeMap<>();Iterator<String> it=x.keys();while(it.hasNext()){String k=it.next();sorted.put(k,x.get(k));}StringJoiner out=new StringJoiner(",","{","}");for(Map.Entry<String,Object> e:sorted.entrySet())out.add(JSONObject.quote(e.getKey())+":"+canonical(e.getValue()));return out.toString();}
        if(v instanceof JSONArray){JSONArray a=(JSONArray)v;StringJoiner out=new StringJoiner(",","[","]");for(int i=0;i<a.length();i++)out.add(canonical(a.get(i)));return out.toString();}
        if(v instanceof Number)return new java.math.BigDecimal(v.toString()).stripTrailingZeros().toPlainString();
        return v==JSONObject.NULL?"null":v instanceof String?JSONObject.quote((String)v):String.valueOf(v);
    }
}
