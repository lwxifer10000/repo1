package ro.spotpatru;

import android.content.*;
import android.net.Uri;
import org.json.*;
import java.io.*;
import java.util.*;

final class PortableBackup {
    static final int MAX_BYTES=24*1024*1024;
    static final int MAX_ARCHIVE_BYTES=48*1024*1024;
    static final String[] SETTINGS={"currency","provider","auto44","interval47","bg47","portfolio42","privacy38","hide45","repeat1128","cooldown1128","idle1128","quietStart1129","quietEnd1129","secret1129","nearest1128","compact1129","best1129"};
    static byte[] read(InputStream in,int max)throws Exception{try(InputStream src=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){if(src==null)throw new IOException("Missing input");byte[] b=new byte[8192];int n;while((n=src.read(b))!=-1){if(out.size()+n>max)throw new IOException("Backup limit");out.write(b,0,n);}return out.toByteArray();}}
    static void verifyBytes(byte[] expected,byte[] actual)throws Exception{
        java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");
        if(expected.length!=actual.length||!java.security.MessageDigest.isEqual(d.digest(expected),d.digest(actual)))throw new IOException("Backup read-back mismatch");
    }
    static void writeVerified(Context c,Uri uri,JSONObject data,char[] password)throws Exception{
        data=rootCopy1122(data);
        JSONObject options=data.optJSONObject("settings");
        if(options!=null){
            options=new JSONObject(options.toString());options.remove("goals1129");options.remove(Archive1130.DATA);
            if(password!=null&&password.length>0)goals1129(c.getSharedPreferences("quotes",0),options);
            data.put("settings",options);
        }
        validate(rootCopy1122(data));validateStructure1122(data,0,new int[]{0},false);
        java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
        // Preflight length without generating or writing an archive-sized temporary buffer.
        final long[] plain={0};BackupCodec.writeJson(data,new OutputStream(){
            @Override public void write(int b){plain[0]++;}
            @Override public void write(byte[] b,int off,int len){plain[0]+=len;}
        });
        long estimated=password.length==0?plain[0]:4*((plain[0]+16+2)/3)+256;
        if(estimated>MAX_ARCHIVE_BYTES)throw new IOException("Backup archive too large");
        final long[] written={0};
        try(OutputStream out=c.getContentResolver().openOutputStream(uri,"wt")){
            if(out==null)throw new IOException("Backup output unavailable");
            BackupCodec.write(data,password,new OutputStream(){
                @Override public void write(int b)throws IOException{if(++written[0]>MAX_ARCHIVE_BYTES)throw new IOException("Backup limit");out.write(b);digest.update((byte)b);}
                @Override public void write(byte[] b,int off,int len)throws IOException{written[0]+=len;if(written[0]>MAX_ARCHIVE_BYTES)throw new IOException("Backup limit");out.write(b,off,len);digest.update(b,off,len);}
                @Override public void flush()throws IOException{out.flush();}
            });
        }
        byte[] checksum=digest.digest(),buffer=new byte[8192];
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            if(in==null)throw new IOException("Backup read-back unavailable");long count=0;int n;
            while((n=in.read(buffer))!=-1){count+=n;if(count>MAX_ARCHIVE_BYTES)throw new IOException("Backup read-back limit");digest.update(buffer,0,n);}
            if(count!=written[0]||!java.security.MessageDigest.isEqual(checksum,digest.digest()))throw new IOException("Backup read-back mismatch");
            c.getSharedPreferences("quotes",0).edit().putLong("archiveSize1129",count).apply();
        }finally{Arrays.fill(buffer,(byte)0);}
    }
    static JSONObject rootCopy1122(JSONObject data)throws Exception{
        JSONObject copy=new JSONObject();for(java.util.Iterator<String> keys=data.keys();keys.hasNext();){String k=keys.next();Object v=data.get(k);copy.put(k,"alerts33".equals(k)?new JSONArray(v.toString()):v);}return copy;
    }
    static void validateStructure1122(Object value,int depth,int[] nodes,boolean attachments)throws Exception{
        if(++nodes[0]>3000000||depth>64)throw new IOException("Archive structure limit");
        if(value instanceof JSONObject){JSONObject x=(JSONObject)value;if(x.length()>(attachments?200000:256))throw new IOException("Object field limit");
            for(Iterator<String> it=x.keys();it.hasNext();){String k=it.next();validateStructure1122(x.get(k),depth+1,nodes,depth==0&&k.equals("attachments"));}}
        else if(value instanceof JSONArray){JSONArray a=(JSONArray)value;if(a.length()>200000)throw new IOException("Array limit");for(int i=0;i<a.length();i++)validateStructure1122(a.get(i),depth+1,nodes,false);}
    }
    static JSONObject create(Context c,SharedPreferences p)throws Exception{
        Ledger ledger=Ledger.get(c);JSONObject root,settings=new JSONObject(),files=new JSONObject();int size=0;Set<String> pinned=new HashSet<>();
        synchronized(ledger){
            ledger.recoverSettings(p);root=ledger.backup();validate(root);
            Map<String,?> all=p.getAll();for(String k:SETTINGS)if(all.containsKey(k))settings.put(k,all.get(k));root.put("settings",settings);
            for(String name:new String[]{"hold33","sales38"}){JSONArray rows=root.getJSONArray(name);for(int i=0;i<rows.length();i++){JSONObject x=rows.getJSONObject(i);for(String field:new String[]{"photo45","invoice45"}){String uri=x.optString(field);if(!uri.isEmpty())pinned.add(uri);}}}
            AttachmentProvider.pin(pinned);
        }
        try{
        Map<String,String> attachmentIds=new HashMap<>();
        for(String name:new String[]{"hold33","sales38"}){JSONArray records=root.getJSONArray(name);for(int i=0;i<records.length();i++){JSONObject x=records.getJSONObject(i);for(String key:new String[]{"photo45","invoice45"})if(!x.optString(key).isEmpty()){String reference=x.getString(key);String known=attachmentIds.get(reference);if(known!=null){x.put(key,"backup119:"+known);continue;}Uri uri=Uri.parse(reference);String id=UUID.randomUUID().toString();byte[] bytes=AttachmentProvider.readVerified(c,uri,MAX_BYTES-size);try{size+=bytes.length;String mime=c.getContentResolver().getType(uri);files.put(id,new JSONObject().put("mime",mime==null?"application/octet-stream":mime).put("data",Base64.getEncoder().encodeToString(bytes)).put("sha256",digest(bytes)));attachmentIds.put(reference,id);x.put(key,"backup119:"+id);}finally{Arrays.fill(bytes,(byte)0);}}}}
        root.put("attachments",files);return root;
        }finally{AttachmentProvider.unpin(pinned);}
    }
    static String digest(byte[] bytes)throws Exception{return Base64.getEncoder().encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));}
    static void verifyAttachment(JSONObject entry,byte[] data)throws Exception{
        if(entry.has("sha256")&&!java.security.MessageDigest.isEqual(entry.getString("sha256").getBytes(java.nio.charset.StandardCharsets.US_ASCII),digest(data).getBytes(java.nio.charset.StandardCharsets.US_ASCII)))throw new IOException("Attachment checksum mismatch");
    }
    static void goals1129(SharedPreferences p,JSONObject settings)throws Exception{
        JSONObject goals=new JSONObject();
        for(String code:QuoteEngine.METALS){
            String key="goal1128:"+code;
            if(p.contains(key))goals.put(code,Double.parseDouble(Ledger.open(key,p.getString(key,""))));
        }
        settings.put("goals1129",goals);Archive1130.export(p,settings);
    }
    static void validate(JSONObject root)throws Exception{
        JSONObject opt=root.optJSONObject("settings");Archive1130.transfer(opt,null);
        if(opt!=null&&opt.has("goals1129")){
            JSONObject goals=opt.getJSONObject("goals1129");
            for(String code:QuoteEngine.METALS)if(goals.has(code)&&!QuoteEngine.positive(goals.getDouble(code)))throw new IOException("Invalid goal");
        }
        if(root.has("format"))throw new JSONException("Unsupported backup format");
        if(root.has("settings")&&root.optJSONObject("settings")==null)throw new JSONException("Invalid settings");
        if(root.has("holdings")){if(root.has("hold33")||root.has("alerts33"))throw new JSONException("Conflicting backup collections");root.put("hold33",root.getJSONArray("holdings"));root.put("alerts33",root.getJSONArray("alerts"));root.remove("holdings");root.remove("alerts");}
        if(!root.has("hold33")||!root.has("alerts33"))throw new JSONException("Incomplete backup");
        if(root.has("schema")&&root.getInt("schema")!=2)throw new JSONException("Unsupported backup");
        if(root.has(Ledger.EVENTS1123)){
            JSONArray events=root.getJSONArray(Ledger.EVENTS1123);if(events.length()>Ledger.recordLimit(Ledger.EVENTS1123))throw new JSONException("Too many offline events");
            for(int i=0;i<events.length();i++){JSONObject event=events.getJSONObject(i);if(event.optLong("time")<=0||!Double.isFinite(event.optDouble("cost"))||event.optDouble("cost")<0||event.optInt("positions",-1)<0||event.optBoolean("valuationKnown",true))throw new JSONException("Invalid offline event");}
        }
        for(String type:Ledger.COLLECTIONS){JSONArray a=root.optJSONArray(type);if(a==null){if(root.has(type))throw new JSONException("Invalid collection");continue;}if(a.length()>(Ledger.recordLimit(type)))throw new JSONException("Too many records");for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);
            if(type.equals("sales38")&&(!Double.isFinite(x.optDouble("sale"))||x.optDouble("sale")<0||x.optLong("sold")<=0))throw new JSONException("Invalid sale");
            if(type.equals("history37")){if(x.optLong("time")<=0||!Double.isFinite(x.optDouble("value"))||!Double.isFinite(x.optDouble("cost")))throw new JSONException("Invalid history");continue;}
            if(type.equals("alerts38"))continue;int m=x.optInt("m",-1);if(m<0||m>4)throw new JSONException("Invalid metal");
            if(type.equals("alerts33")){if(!QuoteEngine.positive(x.optDouble("v")))throw new JSONException("Invalid target");x.put("fired",false);x.remove("pending1112");x.remove("sent1128");}
            else if(!QuoteEngine.positive(x.optDouble("g"))||!QuoteEngine.positive(x.optDouble("p"))||x.optDouble("p")>1000||!Double.isFinite(x.optDouble("cost"))||x.optDouble("cost")<0)throw new JSONException("Invalid holding");}}
    }
    static boolean safeLegacyReference(String ref){try{java.net.URI uri=new java.net.URI(ref);return "content".equals(uri.getScheme())&&uri.getRawAuthority()!=null&&uri.getRawUserInfo()==null&&uri.getRawFragment()==null;}catch(Exception e){return false;}}
    static java.util.List<String> missingCollections(JSONObject root){java.util.List<String> missing=new ArrayList<>();for(String name:Ledger.COLLECTIONS)if(!root.has(name))missing.add(name);return missing;}
    static void restore(Context c,SharedPreferences p,JSONObject incoming)throws Exception{restore(c,p,incoming,false);}
    static void restore(Context c,SharedPreferences p,JSONObject incoming,boolean preserveMissing)throws Exception{
        JSONObject root=new JSONObject();Iterator<String> fields=incoming.keys();
        while(fields.hasNext()){String key=fields.next();Object value=incoming.get(key);
            // Copy records that are normalized/rewritten; attachment payloads are read-only.
            if(value instanceof JSONArray){JSONArray rows=(JSONArray)value,copy=new JSONArray();for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i),next=new JSONObject();Iterator<String> keys=row.keys();while(keys.hasNext()){String k=keys.next();next.put(k,row.get(k));}copy.put(next);}root.put(key,copy);}else root.put(key,value);
        }
        validate(root);
        JSONObject files=root.optJSONObject("attachments");if(root.has("attachments")&&files==null)throw new JSONException("Invalid attachments");
        if(files==null&&root.optInt("schema")!=2)for(String type:new String[]{"hold33","sales38"}){JSONArray rows=root.optJSONArray(type);if(rows==null)continue;for(int i=0;i<rows.length();i++){JSONObject x=rows.getJSONObject(i);for(String field:new String[]{"photo45","invoice45"}){String ref=x.optString(field);if(!ref.isEmpty()&&!safeLegacyReference(ref))throw new IOException("Invalid legacy document reference");}}}
        Map<String,String> mapped=new HashMap<>();
        boolean committed=false;
        try{
            if(files!=null){
                // Validate all attachment references before writing any file.
                Set<String> referenced=new HashSet<>();
                for(String type:new String[]{"hold33","sales38"}){
                    JSONArray records=root.optJSONArray(type);if(records==null)continue;
                    for(int i=0;i<records.length();i++){
                        JSONObject x=records.getJSONObject(i);
                        for(String key:new String[]{"photo45","invoice45"}){
                            String v=x.optString(key);
                            if(!v.isEmpty()&&(!v.startsWith("backup119:")||!files.has(v.substring(10))))throw new IOException("Missing or invalid attachment reference");if(!v.isEmpty())referenced.add(v.substring(10));
                        }
                    }
                }
                Iterator<String> ids=referenced.iterator();int size=0;
                while(ids.hasNext()){
                    String id=ids.next();JSONObject x=files.getJSONObject(id);String encoded=x.getString("data");if(encoded.length()>4L*((MAX_BYTES-size+2L)/3))throw new IOException("Attachment limit");byte[] bytes=Base64.getDecoder().decode(encoded);
                    try{verifyAttachment(x,bytes);size+=bytes.length;if(size>MAX_BYTES)throw new IOException("Attachment limit");mapped.put(id,AttachmentProvider.store(c,bytes,x.optString("mime","application/octet-stream")));}
                    finally{Arrays.fill(bytes,(byte)0);}
                }
                for(String type:new String[]{"hold33","sales38"}){
                    JSONArray records=root.optJSONArray(type);if(records==null)continue;
                    for(int i=0;i<records.length();i++){
                        JSONObject x=records.getJSONObject(i);
                        for(String key:new String[]{"photo45","invoice45"}){
                            String v=x.optString(key);if(v.startsWith("backup119:"))x.put(key,mapped.get(v.substring(10)));
                        }
                    }
                }
            }else if(root.optInt("schema")==2){
                for(String type:new String[]{"hold33","sales38"}){
                    JSONArray records=root.optJSONArray(type);if(records==null)continue;
                    for(int i=0;i<records.length();i++){JSONObject x=records.getJSONObject(i);if(!x.optString("photo45").isEmpty()||!x.optString("invoice45").isEmpty())throw new IOException("Missing attachment archive");}
                }
            }
            Ledger ledger=Ledger.get(c);synchronized(ledger){
                ledger.recoverSettings(p);
                if(!preserveMissing)for(String name:missingCollections(root))if(ledger.read(name).length()>0)throw new IOException("Partial restore requires explicit consent");
                ledger.restore(root,root.optJSONObject("settings"));committed=true;
                ledger.recoverSettings(p);
            }
        }finally{if(!committed)for(String uri:mapped.values())AttachmentProvider.discardStaged(c,uri);}
        // A delayed sweep only removes old, unreferenced private files, never legacy external documents.
        AttachmentProvider.sweep(c,QuoteEngine.now());
    }
    @android.annotation.SuppressLint("ApplySharedPref")
    static void applySettings(SharedPreferences p,JSONObject settings)throws IOException{
        SharedPreferences.Editor edit=p.edit();
        Archive1130.transfer(settings,edit);JSONObject goals=settings.optJSONObject("goals1129");
        if(goals!=null)for(String code:QuoteEngine.METALS){
            String key="goal1128:"+code;
            try{if(goals.has(code))edit.putString(key,Ledger.seal(key,Double.toString(goals.getDouble(code))));else edit.remove(key);}
            catch(Exception e){throw new IOException("Goal restore pending",e);}
        }
        for(String k:SETTINGS){Object v=settings.opt(k);
            if(v instanceof Integer){
                int n=(Integer)v;
                if((k.equals("repeat1128")||k.equals("cooldown1128"))&&Arrays.asList(0,15,30,60,180,720,1440).contains(n)
                    ||k.equals("idle1128")&&Arrays.asList(0,1,2,5,10,30).contains(n)
                    ||(k.equals("quietStart1129")||k.equals("quietEnd1129"))&&n>=-1&&n<24)edit.putInt(k,n);
            }
            if(v instanceof Boolean&&Arrays.asList("auto44","bg47","privacy38","hide45","nearest1128","secret1129","compact1129","best1129").contains(k))edit.putBoolean(k,(Boolean)v);
            else if(v instanceof Integer&&k.equals("provider"))edit.putInt(k,Math.max(0,Math.min(QuoteEngine.SOURCE_COUNT-1,(Integer)v)));
            else if(v instanceof Integer&&k.equals("interval47")&&Arrays.asList(15,30,60).contains(v))edit.putInt(k,(Integer)v);
            else if(v instanceof String&&(Arrays.asList("currency","portfolio42").contains(k))&&Arrays.asList(QuoteEngine.UNITS).contains(v))edit.putString(k,(String)v);
        }
        if(!edit.commit())throw new IOException("Restore settings pending");
    }
}
