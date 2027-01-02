package ro.spotpatru;

import android.content.*;
import android.net.Uri;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import org.json.*;

/** Password-only framed portable backup. Manifest and every document are independently
 * authenticated under one fresh derived key, so documents need not be accumulated in memory.
 * The old JSON format remains unchanged and readable. */
final class ExtendedBackup1122 {
    static final byte[] MAGIC="MPBACKUP3\n".getBytes(StandardCharsets.US_ASCII);
    static final int MAX_DOCUMENTS=10000, MAX_TOTAL=256*1024*1024, MAX_MANIFEST=32*1024*1024;
    private static final SecureRandom RNG=new SecureRandom();
    private static final String PREFIX="backup119:";
    static boolean matches(InputStream source)throws IOException{
        if(source==null)throw new IOException("Missing backup");
        try(DataInputStream in=new DataInputStream(source)){byte[] prefix=new byte[MAGIC.length];try{in.readFully(prefix);}catch(EOFException e){return false;}return Arrays.equals(prefix,MAGIC);}
    }
    static final class Snapshot{
        final JSONObject root; final LinkedHashMap<String,String> refs;final Set<String> pinned;
        Snapshot(JSONObject root,LinkedHashMap<String,String> refs,Set<String> pinned){this.root=root;this.refs=refs;this.pinned=pinned;}
    }
    static Snapshot snapshot(Context c,SharedPreferences p)throws Exception{
        Ledger ledger=Ledger.get(c);synchronized(ledger){
            ledger.recoverSettings(p);JSONObject root=ledger.backup();PortableBackup.validate(root);
            JSONObject settings=new JSONObject();Map<String,?> all=p.getAll();for(String k:PortableBackup.SETTINGS)if(all.containsKey(k))settings.put(k,all.get(k));PortableBackup.goals1129(p,settings);root.put("settings",settings);
            LinkedHashMap<String,String> refs=new LinkedHashMap<>();Map<String,String> ids=new HashMap<>();JSONArray docs=new JSONArray();
            for(String collection:new String[]{"hold33","sales38"}){JSONArray rows=root.getJSONArray(collection);for(int i=0;i<rows.length();i++){JSONObject x=rows.getJSONObject(i);
                for(String f:new String[]{"photo45","invoice45"}){String ref=x.optString(f);if(ref.isEmpty())continue;String id=ids.get(ref);
                    if(id==null){if(refs.size()>=MAX_DOCUMENTS)throw new IOException("Too many attachments");id=UUID.randomUUID().toString();ids.put(ref,id);refs.put(id,ref);String mime=AttachmentProvider.safeMime(c.getContentResolver().getType(Uri.parse(ref)));docs.put(new JSONObject().put("id",id).put("mime",mime));}
                    x.put(f,PREFIX+id);
                }
            }}
            root.put("documents1122",docs);PortableBackup.validateStructure1122(root,0,new int[]{0},false);
            Set<String> pinned=new HashSet<>(refs.values());AttachmentProvider.pin(pinned);return new Snapshot(root,refs,pinned);
        }
    }
    static Cipher cipher(int mode,byte[] key,byte[] iv,String tag)throws Exception{
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));cipher.updateAAD(("MetalPrices-Backup-3:"+tag).getBytes(StandardCharsets.UTF_8));return cipher;
    }
    static void frame(DataOutputStream out,byte[] data,byte[] key,String tag)throws Exception{
        byte[] iv=new byte[12];RNG.nextBytes(iv);Cipher enc=cipher(Cipher.ENCRYPT_MODE,key,iv,tag);out.writeInt(data.length);out.write(iv);
        for(int pos=0;pos<data.length;pos+=65536){byte[] part=enc.update(data,pos,Math.min(65536,data.length-pos));if(part!=null)out.write(part);}out.write(enc.doFinal());
    }
    static void manifest(DataOutputStream out,JSONObject root,byte[] key)throws Exception{
        long[] count={0};BackupCodec.writeJson(root,new OutputStream(){
            @Override public void write(int v)throws IOException{if(++count[0]>MAX_MANIFEST)throw new IOException("Manifest too large");}
            @Override public void write(byte[] b,int off,int len)throws IOException{count[0]+=len;if(count[0]>MAX_MANIFEST)throw new IOException("Manifest too large");}
        });
        byte[] iv=new byte[12];RNG.nextBytes(iv);out.writeInt((int)count[0]);out.write(iv);Cipher enc=cipher(Cipher.ENCRYPT_MODE,key,iv,"manifest");
        BackupCodec.writeJson(root,new OutputStream(){
            @Override public void write(int v)throws IOException{write(new byte[]{(byte)v});}
            @Override public void write(byte[] b,int off,int len)throws IOException{byte[] part=enc.update(b,off,len);if(part!=null)out.write(part);}
        });out.write(enc.doFinal());
    }
    static byte[] readFrame(DataInputStream in,byte[] key,String tag,int maximum)throws Exception{
        int len=in.readInt();if(len<0||len>maximum)throw new IOException("Backup frame limit");byte[] iv=new byte[12];in.readFully(iv);
        byte[] encrypted=new byte[len+16];in.readFully(encrypted);
        try{return cipher(Cipher.DECRYPT_MODE,key,iv,tag).doFinal(encrypted);}finally{Arrays.fill(encrypted,(byte)0);}
    }
    static byte[] key(DataInputStream in,char[] password)throws Exception{
        if(password.length==0)throw new IOException("Password required");byte[] magic=new byte[MAGIC.length];in.readFully(magic);if(!Arrays.equals(magic,MAGIC))throw new IOException("Invalid backup");
        byte[] salt=new byte[16];in.readFully(salt);return BackupCodec.derive(password,salt);
    }
    static void preflightTotal1123(Context c,Collection<String> refs)throws Exception{
        long total=0;
        for(String ref:refs){
            Uri uri=Uri.parse(ref);long size=-1;
            if(AttachmentProvider.owned(c,uri)){
                size=c.getSharedPreferences(AttachmentProvider.META,0).getLong(uri.getLastPathSegment()+":size",-1);
                if(size<0)throw new IOException("Missing attachment metadata");
            }else try(android.database.Cursor cursor=c.getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.SIZE},null,null,null)){
                if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0))size=cursor.getLong(0);
            }catch(RuntimeException ignored){}
            if(size>PortableBackup.MAX_BYTES)throw new IOException("Attachment size limit");
            if(size>=0){total+=size;if(total>MAX_TOTAL)throw new IOException("Extended attachment budget exceeded");}
        }
        // Unknown external sizes are still bounded by authenticated reads during staging.
    }
    static String write(Context c,SharedPreferences p,Uri uri,char[] password)throws Exception{
        if(password.length==0)throw new IOException("Password required");Snapshot snapshot=snapshot(c,p);byte[] salt=new byte[16];RNG.nextBytes(salt);byte[] key=null;
        try{
            preflightTotal1123(c,snapshot.refs.values());
            key=BackupCodec.derive(password,salt);
            // Stage only encrypted output in app-private cache, so an unavailable attachment cannot overwrite the destination.
            File tmp=File.createTempFile("metal-extended-", ".tmp",c.getCacheDir());
            try{
                long total=0;try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))){
                    out.write(MAGIC);out.write(salt);manifest(out,snapshot.root,key);
                    for(Map.Entry<String,String> e:snapshot.refs.entrySet()){
                        byte[] bytes=AttachmentProvider.readVerified(c,Uri.parse(e.getValue()),PortableBackup.MAX_BYTES);
                        try{total+=bytes.length;if(total>MAX_TOTAL)throw new IOException("Extended attachment budget exceeded");frame(out,bytes,key,e.getKey());}finally{Arrays.fill(bytes,(byte)0);}
                    }
                    // Authenticate end-of-archive as well as file ordering.
                    frame(out,new byte[0],key,"end");
                }
                DigestInputStream input=new DigestInputStream(new FileInputStream(tmp),MessageDigest.getInstance("SHA-256"));byte[] digest;long written=0;
                try(DigestInputStream in=input;OutputStream out=c.getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException("Backup destination unavailable");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){out.write(b,0,n);written+=n;}out.flush();digest=in.getMessageDigest().digest();
                }
                try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Backup read-back unavailable");MessageDigest check=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];long nbytes=0;int n;while((n=in.read(b))!=-1){nbytes+=n;if(nbytes>written)throw new IOException("Backup length mismatch");check.update(b,0,n);}if(nbytes!=written||!MessageDigest.isEqual(digest,check.digest()))throw new IOException("Backup read-back mismatch");}
                p.edit().putLong("archiveSize1129",written).apply();
                return android.util.Base64.encodeToString(digest,android.util.Base64.NO_WRAP);
            }finally{if(!tmp.delete())tmp.deleteOnExit();}
        }finally{AttachmentProvider.unpin(snapshot.pinned);if(key!=null)Arrays.fill(key,(byte)0);}
    }
    static final class Preview{
        final JSONObject root;final String fingerprint;final JSONArray docs;
        Preview(JSONObject root,String fingerprint,JSONArray docs){this.root=root;this.fingerprint=fingerprint;this.docs=docs;}
    }
    static Preview readManifest(DataInputStream in,byte[] key)throws Exception{
        byte[] bytes=readFrame(in,key,"manifest",MAX_MANIFEST);try{
            JSONObject root=ArchiveReader.read(new ByteArrayInputStream(bytes),MAX_MANIFEST);PortableBackup.validate(root);if(!PortableBackup.missingCollections(root).isEmpty())throw new IOException("Incomplete extended backup");
            JSONArray docs=root.getJSONArray("documents1122");if(docs.length()>MAX_DOCUMENTS)throw new IOException("Document count limit");Set<String> ids=new HashSet<>(),required=new HashSet<>();
            for(int i=0;i<docs.length();i++){JSONObject d=docs.getJSONObject(i);String id=d.getString("id");if(!id.matches("[0-9a-f-]{36}")||!ids.add(id)||!AttachmentProvider.safeMime(d.getString("mime")).equals(d.getString("mime")))throw new IOException("Invalid document manifest");}
            for(String collection:new String[]{"hold33","sales38"}){JSONArray rows=root.getJSONArray(collection);for(int i=0;i<rows.length();i++)for(String f:new String[]{"photo45","invoice45"}){String ref=rows.getJSONObject(i).optString(f);if(ref.isEmpty())continue;if(!ref.startsWith(PREFIX)||!ids.contains(ref.substring(PREFIX.length())))throw new IOException("Invalid document reference");required.add(ref.substring(PREFIX.length()));}}
            if(!ids.equals(required))throw new IOException("Unreferenced document");return new Preview(root,PortableBackup.digest(bytes),docs);
        }finally{Arrays.fill(bytes,(byte)0);}
    }
    static Preview preview(Context c,Uri uri,char[] password)throws Exception{
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(c.getContentResolver().openInputStream(uri)))){byte[] key=key(in,password);try{return readManifest(in,key);}finally{Arrays.fill(key,(byte)0);}}
    }
    static void restore(Context c,SharedPreferences p,Uri uri,char[] password,String expectedFingerprint)throws Exception{
        restore(c,p,uri,password,expectedFingerprint,Archive1130.ALL);
    }
    static void restore(Context c,SharedPreferences p,Uri uri,char[] password,String expectedFingerprint,int mask)throws Exception{
        Map<String,String> mapped=new HashMap<>();boolean committed=false;
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(c.getContentResolver().openInputStream(uri)))){
            byte[] key=key(in,password);
            try{
                Preview preview=readManifest(in,key);if(!MessageDigest.isEqual(preview.fingerprint.getBytes(StandardCharsets.US_ASCII),expectedFingerprint.getBytes(StandardCharsets.US_ASCII)))throw new IOException("Backup changed after preview");
                long total=0;for(int i=0;i<preview.docs.length();i++){JSONObject d=preview.docs.getJSONObject(i);String id=d.getString("id");byte[] bytes=readFrame(in,key,id,PortableBackup.MAX_BYTES);
                    try{total+=bytes.length;if(total>MAX_TOTAL)throw new IOException("Extended attachment budget exceeded");if((mask&1)!=0)mapped.put(id,AttachmentProvider.store(c,bytes,d.getString("mime")));}finally{Arrays.fill(bytes,(byte)0);}}
                byte[] end=readFrame(in,key,"end",0);if(end.length!=0||in.read()!=-1)throw new IOException("Trailing backup data");
                JSONObject root=preview.root;root.remove("documents1122");
                for(String collection:new String[]{"hold33","sales38"}){JSONArray rows=root.getJSONArray(collection);for(int i=0;i<rows.length();i++)for(String f:new String[]{"photo45","invoice45"}){JSONObject row=rows.getJSONObject(i);String ref=row.optString(f);if(ref.startsWith(PREFIX))row.put(f,mapped.get(ref.substring(PREFIX.length())));}}
                Archive1130.select(root,mask);Ledger ledger=Ledger.get(c);synchronized(ledger){ledger.recoverSettings(p);ledger.restore(root,root.optJSONObject("settings"));committed=true;ledger.recoverSettings(p);}
            }finally{Arrays.fill(key,(byte)0);}
        }finally{if(!committed)for(String ref:mapped.values())AttachmentProvider.discardStaged(c,ref);}
        AttachmentProvider.sweep(c,QuoteEngine.now());
    }
}
