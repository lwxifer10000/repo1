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
    static String store(Context c,byte[] bytes,String mime)throws Exception{
        if(bytes.length>PortableBackup.MAX_BYTES)throw new IOException("Attachment too large");
        File dir=new File(c.getFilesDir(),DIR);if(!dir.exists()&&!dir.mkdirs())throw new IOException("Attachment storage");
        String id=UUID.randomUUID().toString(),cipher=Ledger.seal(AAD+id,Base64.getEncoder().encodeToString(bytes));
        File file=new File(dir,id);try(FileOutputStream out=new FileOutputStream(file)){out.write(cipher.getBytes(java.nio.charset.StandardCharsets.UTF_8));out.getFD().sync();}catch(IOException e){file.delete();throw e;}
        if(!c.getSharedPreferences(META,0).edit().putString(id,mime==null?"application/octet-stream":mime).putLong(id+":size",bytes.length).commit()){file.delete();throw new IOException("Attachment metadata");}
        return "content://"+c.getPackageName()+".attachments119/"+id;
    }
    static void discardStaged(Context c,String uri){
        Uri parsed=Uri.parse(uri);String id=parsed.getLastPathSegment();
        if(!"content".equals(parsed.getScheme())||!(c.getPackageName()+".attachments119").equals(parsed.getAuthority())||parsed.getPathSegments().size()!=1||id==null||!id.matches("[0-9a-f-]{36}"))return;
        new File(new File(c.getFilesDir(),DIR),id).delete();
        c.getSharedPreferences(META,0).edit().remove(id).remove(id+":size").apply();
    }
    static final long ORPHAN_GRACE=7*24*QuoteEngine.HOUR;
    static void sweep(Context c,long now){
        Ledger ledger=Ledger.get(c);synchronized(ledger){try{
            java.util.Set<String> references=ledger.attachmentUris();
            File[] files=new File(c.getFilesDir(),DIR).listFiles();if(files==null)return;
            for(File f:files){String id=f.getName();if(!id.matches("[0-9a-f-]{36}")||!f.isFile()||f.lastModified()<=0||now-f.lastModified()<ORPHAN_GRACE)continue;
                String uri="content://"+c.getPackageName()+".attachments119/"+id;
                if(!references.contains(uri))discardStaged(c,uri);
            }
        }catch(Exception e){android.util.Log.w("MetalPrices","Attachment cleanup deferred");}}
    }
    File file(Uri uri)throws FileNotFoundException{String id=uri.getLastPathSegment();if(id==null||!id.matches("[0-9a-f-]{36}"))throw new FileNotFoundException();File f=new File(new File(getContext().getFilesDir(),DIR),id);if(!f.isFile())throw new FileNotFoundException();return f;}
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException();File file=file(uri);String id=uri.getLastPathSegment();
        // Pipe delivers plaintext only to an authorized caller, never as a public file.
        return openPipeHelper(uri,getType(uri),null,file,(output,u,type,opts,encrypted)->{
            try(OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(output)){String raw=new String(PortableBackup.read(new FileInputStream(encrypted),48*1024*1024),java.nio.charset.StandardCharsets.UTF_8);byte[] plain=Base64.getDecoder().decode(Ledger.open(AAD+id,raw));try{out.write(plain);}finally{java.util.Arrays.fill(plain,(byte)0);}}catch(Exception e){android.util.Log.w("MetalPrices","Attachment unavailable",e);}
        });
    }
    @Override public String getType(Uri uri){return getContext().getSharedPreferences(META,0).getString(uri.getLastPathSegment(),"application/octet-stream");}
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(columns);try{File f=file(uri);Object[] row=new Object[columns.length];for(int i=0;i<columns.length;i++)row[i]=OpenableColumns.DISPLAY_NAME.equals(columns[i])?f.getName():OpenableColumns.SIZE.equals(columns[i])?getContext().getSharedPreferences(META,0).getLong(f.getName()+":size",0):null;c.addRow(row);}catch(Exception ignored){}return c;}
    @Override public Uri insert(Uri uri,ContentValues value){throw new UnsupportedOperationException();}
    @Override public int update(Uri uri,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri uri,String s,String[] a){throw new UnsupportedOperationException();}
}
