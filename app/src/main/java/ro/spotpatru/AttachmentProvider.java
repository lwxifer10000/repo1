package ro.spotpatru;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.Base64;
import java.util.UUID;

/** Grants temporary read-only access to authenticated encrypted attachments. */
public class AttachmentProvider extends ContentProvider {
    static final String DIR="attachments119",META="attachments119",AAD="attachment119:";
    @Override public boolean onCreate(){return true;}
    private static final byte[] BINARY_MAGIC={0,'M','P','3'};
    private static byte[] aad(String id){return (AAD+id+":binary3").getBytes(java.nio.charset.StandardCharsets.UTF_8);}
    static String safeMime(String mime){if(mime!=null)mime=mime.split(";",2)[0].trim();return mime!=null&&mime.length()<=127&&mime.matches("[A-Za-z0-9!#$&^_.+-]+/[A-Za-z0-9!#$&^_.+-]+")?mime:"application/octet-stream";}
    static String store(Context c,byte[] bytes,String mime)throws Exception{
        if(bytes.length>PortableBackup.MAX_BYTES)throw new IOException("Attachment too large");
        File dir=new File(c.getFilesDir(),DIR);if(!dir.exists()&&!dir.mkdirs())throw new IOException("Attachment storage");
        String id=UUID.randomUUID().toString();File file=new File(dir,id);
        javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");cipher.init(javax.crypto.Cipher.ENCRYPT_MODE,Ledger.key());cipher.updateAAD(aad(id));
        byte[] iv=cipher.getIV();if(iv.length!=12)throw new IOException("Unexpected IV");
        try(FileOutputStream out=new FileOutputStream(file)){
            out.write(BINARY_MAGIC);out.write(iv);
            for(int offset=0;offset<bytes.length;offset+=65536){byte[] block=cipher.update(bytes,offset,Math.min(65536,bytes.length-offset));if(block!=null)out.write(block);}
            out.write(cipher.doFinal());out.getFD().sync();
        }catch(Exception e){file.delete();throw e;}
        if(!c.getSharedPreferences(META,0).edit().putString(id,safeMime(mime)).putLong(id+":size",bytes.length).commit()){file.delete();throw new IOException("Attachment metadata");}
        return "content://"+c.getPackageName()+".attachments119/"+id;
    }
    private static byte[] readBinary(java.io.DataInputStream in,File file,String id,long expected)throws Exception{
        if(file.length()!=BINARY_MAGIC.length+12+expected+16)throw new IOException("Attachment length mismatch");
        byte[] iv=new byte[12],encrypted=new byte[(int)expected+16];in.readFully(iv);in.readFully(encrypted);
        if(in.read()!=-1)throw new IOException("Attachment trailing data");
        try{javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");cipher.init(javax.crypto.Cipher.DECRYPT_MODE,Ledger.key(),new javax.crypto.spec.GCMParameterSpec(128,iv));cipher.updateAAD(aad(id));return cipher.doFinal(encrypted);}finally{java.util.Arrays.fill(encrypted,(byte)0);}
    }
    static void discardStaged(Context c,String uri){
        Uri parsed=Uri.parse(uri);String id=parsed.getLastPathSegment();
        if(!"content".equals(parsed.getScheme())||!(c.getPackageName()+".attachments119").equals(parsed.getAuthority())||parsed.getPathSegments().size()!=1||id==null||!id.matches("[0-9a-f-]{36}"))return;
        new File(new File(c.getFilesDir(),DIR),id).delete();
        c.getSharedPreferences(META,0).edit().remove(id).remove(id+":size").apply();
    }
    static final long ORPHAN_GRACE=7*24*QuoteEngine.HOUR;
    static void sweep(Context c,long now){
        File[] files=new File(c.getFilesDir(),DIR).listFiles();if(files==null)return;
        java.util.List<File> candidates=new java.util.ArrayList<>();
        for(File f:files)if(f.getName().matches("[0-9a-f-]{36}")&&f.isFile()&&f.lastModified()>0&&now-f.lastModified()>=ORPHAN_GRACE)candidates.add(f);
        if(candidates.isEmpty())return;
        Ledger ledger=Ledger.get(c);synchronized(ledger){try{
            java.util.Set<String> references=ledger.attachmentUris();
            for(File f:candidates){String uri="content://"+c.getPackageName()+".attachments119/"+f.getName();
                if(!references.contains(uri)&&!isPinned(uri))discardStaged(c,uri);
            }
        }catch(Exception e){android.util.Log.w("MetalPrices","Attachment cleanup deferred");}}
    }
    private static final java.util.Map<String,Integer> pins=new java.util.HashMap<>();
    static synchronized void pin(java.util.Set<String> uris){for(String uri:uris)pins.merge(uri,1,Integer::sum);}
    static synchronized void unpin(java.util.Set<String> uris){for(String uri:uris){Integer n=pins.get(uri);if(n==null||n<=1)pins.remove(uri);else pins.put(uri,n-1);}}
    private static synchronized boolean isPinned(String uri){return pins.containsKey(uri);}
    File file(Uri uri)throws FileNotFoundException{String id=uri.getLastPathSegment();if(!owned(getContext(),uri)||uri.getPathSegments().size()!=1||id==null||!id.matches("[0-9a-f-]{36}"))throw new FileNotFoundException();File f=new File(new File(getContext().getFilesDir(),DIR),id);if(!f.isFile())throw new FileNotFoundException();return f;}
    static boolean owned(Context c,Uri uri){return "content".equals(uri.getScheme())&&(c.getPackageName()+".attachments119").equals(uri.getAuthority());}
    static void verifyForView(Context c,Uri uri)throws Exception{
        if(owned(c,uri)){byte[] bytes=readVerified(c,uri,PortableBackup.MAX_BYTES);try{if(bytes.length==0)throw new IOException("Empty attachment");}finally{java.util.Arrays.fill(bytes,(byte)0);}}
        else{ // Older external references are opened in-place, not copied into a bounded portable backup.
            try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null||in.read()==-1)throw new IOException("External document unavailable");}
        }
    }
    // An authenticated direct read must fail, not turn corruption into a successful empty backup.
    static byte[] readVerified(Context c,Uri uri,int max)throws Exception{
        if(max<0)throw new IOException("Attachment limit");
        if(!owned(c,uri)){
            long expected=-1;
            try(Cursor meta=c.getContentResolver().query(uri,new String[]{OpenableColumns.SIZE},null,null,null)){
                if(meta!=null&&meta.moveToFirst()&&!meta.isNull(0))expected=meta.getLong(0);
            }catch(RuntimeException ignored){}
            if(expected>max)throw new IOException("Attachment limit");
            byte[] data=PortableBackup.read(c.getContentResolver().openInputStream(uri),max);
            if(expected>=0&&data.length!=expected){java.util.Arrays.fill(data,(byte)0);throw new IOException("Attachment size mismatch");}return data;
        }
        String id=uri.getLastPathSegment();
        if(id==null||!id.matches("[0-9a-f-]{36}")||uri.getPathSegments().size()!=1)throw new IOException("Invalid attachment reference");
        long expected=c.getSharedPreferences(META,0).getLong(id+":size",-1);
        if(expected<0||expected>max)throw new IOException("Missing attachment metadata or size limit");
        File file=new File(new File(c.getFilesDir(),DIR),id);
        byte[] plain;
        try(java.io.DataInputStream in=new java.io.DataInputStream(new java.io.BufferedInputStream(new FileInputStream(file)))){
            in.mark(BINARY_MAGIC.length);byte[] magic=new byte[BINARY_MAGIC.length];in.readFully(magic);
            if(java.util.Arrays.equals(magic,BINARY_MAGIC))plain=readBinary(in,file,id,expected);
            else{in.reset();String raw=new String(PortableBackup.read(in,48*1024*1024),java.nio.charset.StandardCharsets.UTF_8);plain=Base64.getDecoder().decode(Ledger.open(AAD+id,raw));}
        }
        if(plain.length!=expected){java.util.Arrays.fill(plain,(byte)0);throw new IOException("Attachment size mismatch");}
        return plain;
    }
    private static final java.util.concurrent.ThreadPoolExecutor READERS=new java.util.concurrent.ThreadPoolExecutor(2,2,30,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.ArrayBlockingQueue<>(8));
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException();file(uri);
        try{ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createReliablePipe();try{
            READERS.execute(()->{byte[] plain=null;try{plain=readVerified(getContext(),uri,PortableBackup.MAX_BYTES);FileOutputStream out=new FileOutputStream(pipe[1].getFileDescriptor());out.write(plain);out.flush();pipe[1].close();}catch(Exception e){try{pipe[1].closeWithError("Attachment unavailable");}catch(IOException ignored){}}finally{if(plain!=null)java.util.Arrays.fill(plain,(byte)0);}});
            return pipe[0];
        }catch(RuntimeException e){pipe[0].close();pipe[1].close();throw e;}}catch(Exception e){throw new FileNotFoundException("Attachment unavailable");}
    }
    @Override public String getType(Uri uri){return safeMime(getContext().getSharedPreferences(META,0).getString(uri.getLastPathSegment(),"application/octet-stream"));}
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(columns);try{File f=file(uri);Object[] row=new Object[columns.length];for(int i=0;i<columns.length;i++)row[i]=OpenableColumns.DISPLAY_NAME.equals(columns[i])?f.getName():OpenableColumns.SIZE.equals(columns[i])?getContext().getSharedPreferences(META,0).getLong(f.getName()+":size",0):null;c.addRow(row);}catch(Exception ignored){}return c;}
    @Override public Uri insert(Uri uri,ContentValues value){throw new UnsupportedOperationException();}
    @Override public int update(Uri uri,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri uri,String s,String[] a){throw new UnsupportedOperationException();}
}
