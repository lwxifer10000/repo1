package ro.spotpatru;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.json.JSONObject;

/** Bounded, streaming reader for the canonical v2 envelope written by all recent releases.
 * Noncanonical/legacy JSON remains supported by BackupCodec.decode.
 * No plaintext reaches a parser before the GCM tag has authenticated. */
final class StreamingEnvelope {
    private static final String PREFIX="{\"format\":\""+BackupCodec.MAGIC+"\",\"salt\":\"";
    static boolean canonical(InputStream source)throws IOException{
        if(source==null)throw new IOException("Missing archive");
        try(InputStream in=source){for(byte b:PREFIX.getBytes(StandardCharsets.US_ASCII))if(in.read()!=(b&255))return false;return true;}
    }
    private static void expect(InputStream in,String expected)throws IOException{for(byte b:expected.getBytes(StandardCharsets.US_ASCII))if(in.read()!=(b&255))throw new IOException("Invalid envelope");}
    private static byte[] token(InputStream in,int max)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();int ch;
        while((ch=in.read())!='"'){if(ch<0||out.size()>=max)throw new IOException("Invalid envelope token");out.write(ch);}
        return Base64.getDecoder().decode(out.toByteArray());
    }
    private static final class SecretBuffer extends ByteArrayOutputStream{
        void wipe(){Arrays.fill(buf,(byte)0);reset();}
    }
    static JSONObject read(InputStream source,int limit,char[] password,BackupCodec.Decoder decoder)throws Exception{
        if(source==null)throw new IOException("Missing archive");
        try(InputStream in=new BufferedInputStream(new FilterInputStream(source){long count;void check(int n)throws IOException{if(n>0&&(count+=n)>limit)throw new IOException("Archive limit");}public int read()throws IOException{int b=super.read();check(b<0?0:1);return b;}public int read(byte[] b,int off,int len)throws IOException{int n=super.read(b,off,len);check(n);return n;}})){
            if(password.length==0)throw new IllegalArgumentException("Password required");
            expect(in,PREFIX);byte[] salt=token(in,24);expect(in,",\"iv\":\"");byte[] iv=token(in,16);expect(in,",\"payload\":\"");
            if(salt.length!=16||iv.length!=12)throw new IOException("Invalid envelope");
            byte[] key=BackupCodec.derive(password,salt),work=new byte[65536],last=null,combined=null;SecretBuffer early=new SecretBuffer();
            try{
                Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));cipher.updateAAD(BackupCodec.MAGIC.getBytes(StandardCharsets.UTF_8));
                InputStream payload=new InputStream(){boolean end;public int read()throws IOException{if(end)return -1;int ch=in.read();if(ch=='"'){end=true;return -1;}if(ch<0)throw new EOFException("Incomplete envelope");if(!(ch>='A'&&ch<='Z'||ch>='a'&&ch<='z'||ch>='0'&&ch<='9'||ch=='+'||ch=='/'||ch=='='))throw new IOException("Invalid base64");return ch;}};
                InputStream decoded=Base64.getDecoder().wrap(payload);int n;
                while((n=decoded.read(work))!=-1){byte[] part=cipher.update(work,0,n);if(part!=null){try{if((long)early.size()+part.length>limit)throw new IOException("Plaintext limit");early.write(part);}finally{Arrays.fill(part,(byte)0);}}}
                if(payload.read()!=-1)throw new IOException("Trailing base64");
                expect(in,"}");int trailing;while((trailing=in.read())!=-1)if(trailing!=' '&&trailing!='\r'&&trailing!='\n'&&trailing!='\t')throw new IOException("Trailing archive data");
                last=cipher.doFinal();if((long)early.size()+last.length>limit)throw new IOException("Plaintext limit");
                if(early.size()==0)return decoder.parse(last);
                early.write(last);combined=early.toByteArray();return decoder.parse(combined);
            }finally{Arrays.fill(key,(byte)0);Arrays.fill(work,(byte)0);if(last!=null)Arrays.fill(last,(byte)0);if(combined!=null)Arrays.fill(combined,(byte)0);early.wipe();}
        }
    }
}
