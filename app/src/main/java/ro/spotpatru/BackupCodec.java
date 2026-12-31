package ro.spotpatru;

import java.util.Base64;
import java.security.SecureRandom;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Portable authenticated backup; password is never persisted. */
final class BackupCodec {
    static final int ITERATIONS=600000;
    static final String MAGIC="MetalPrices-Backup-2";
    static byte[] derive(char[] password,byte[] salt)throws Exception{
        PBEKeySpec spec=new PBEKeySpec(password,salt,ITERATIONS,256);try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}finally{spec.clearPassword();}
    }
    static String encode(JSONObject payload,char[] password)throws Exception{
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();write(payload,password,out);return out.toString("UTF-8");
    }
    // Serialize directly to the destination to avoid allocating archive-sized strings/byte arrays.
    // The portable envelope remains bit-for-bit compatible in structure with older readers.
    static void write(JSONObject payload,char[] password,java.io.OutputStream out)throws Exception{
        if(password.length==0){writeJson(payload,out);return;}
        byte[] salt=new byte[16],iv=new byte[12];SecureRandom rng=new SecureRandom();rng.nextBytes(salt);rng.nextBytes(iv);
        byte[] key=derive(password,salt);try{
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));cipher.updateAAD(MAGIC.getBytes(StandardCharsets.UTF_8));
            Base64.Encoder b=Base64.getEncoder();
            String header="{\"format\":\""+MAGIC+"\",\"salt\":\""+b.encodeToString(salt)+"\",\"iv\":\""+b.encodeToString(iv)+"\",\"payload\":\"";
            out.write(header.getBytes(StandardCharsets.UTF_8));
            java.io.OutputStream nonClosing=new java.io.FilterOutputStream(out){
                @Override public void write(byte[] data,int off,int len)throws java.io.IOException{out.write(data,off,len);}
                @Override public void close()throws java.io.IOException{flush();}
            };
            // Explicit doFinal: encryption errors propagate rather than being hidden on close.
            try(java.io.OutputStream encoded=b.wrap(nonClosing)){
                java.io.OutputStream encrypted=new java.io.OutputStream(){
                    @Override public void write(int v)throws java.io.IOException{write(new byte[]{(byte)v});}
                    @Override public void write(byte[] data,int off,int len)throws java.io.IOException{byte[] part=cipher.update(data,off,len);if(part!=null)encoded.write(part);}
                };
                writeJson(payload,encrypted);encoded.write(cipher.doFinal());
            }
            out.write("\"}".getBytes(StandardCharsets.UTF_8));out.flush();
        }finally{java.util.Arrays.fill(key,(byte)0);}
    }
    static void writeJson(JSONObject payload,java.io.OutputStream out)throws Exception{
        java.io.Writer w=new java.io.BufferedWriter(new java.io.OutputStreamWriter(out,StandardCharsets.UTF_8),16384);json(w,payload);w.flush();
    }
    private static void json(java.io.Writer w,Object value)throws Exception{
        if(value==null||value==JSONObject.NULL){w.write("null");return;}
        if(value instanceof JSONObject){JSONObject obj=(JSONObject)value;w.write('{');java.util.Iterator<String> keys=obj.keys();boolean first=true;while(keys.hasNext()){String k=keys.next();if(!first)w.write(',');first=false;quoted(w,k);w.write(':');json(w,obj.get(k));}w.write('}');}
        else if(value instanceof JSONArray){JSONArray a=(JSONArray)value;w.write('[');for(int i=0;i<a.length();i++){if(i>0)w.write(',');json(w,a.get(i));}w.write(']');}
        else if(value instanceof Number)w.write(JSONObject.numberToString((Number)value));
        else if(value instanceof Boolean)w.write(value.toString());
        else quoted(w,value.toString());
    }
    private static void quoted(java.io.Writer w,String str)throws java.io.IOException{
        w.write('"');int start=0;
        for(int i=0;i<str.length();i++){char ch=str.charAt(i);if(ch=='"'||ch=='\\'||ch<32||Character.isSurrogate(ch)){
            while(start<i){int count=Math.min(8192,i-start);w.write(str,start,count);start+=count;}
            if(ch=='"'||ch=='\\'){w.write('\\');w.write(ch);}else{w.write("\\u");for(int shift=12;shift>=0;shift-=4)w.write("0123456789abcdef".charAt((ch>>shift)&15));}
            start=i+1;
        }}
        // Writer.write(String,...) may copy: limit each chunk to a small buffer.
        while(start<str.length()){int count=Math.min(8192,str.length()-start);w.write(str,start,count);start+=count;}w.write('"');
    }
    static void requireConsent(char[] password,boolean plaintextConfirmed){if(password.length==0&&!plaintextConfirmed)throw new IllegalArgumentException("Encryption or explicit plaintext consent required");}
    interface Decoder { JSONObject parse(byte[] plain)throws Exception; }
    static JSONObject decode(JSONObject input,char[] password)throws Exception{return decode(input,password,plain->new JSONObject(new String(plain,StandardCharsets.UTF_8)));}
    static JSONObject decode(JSONObject input,char[] password,Decoder decoder)throws Exception{
        if(!MAGIC.equals(input.optString("format")))return input;
        if(password.length==0)throw new IllegalArgumentException("Password required");
        Base64.Decoder b=Base64.getDecoder();byte[] salt=b.decode(input.getString("salt")),iv=b.decode(input.getString("iv"));if(salt.length!=16||iv.length!=12)throw new IllegalArgumentException("Invalid envelope");
        byte[] key=derive(password,salt);try{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));cipher.updateAAD(MAGIC.getBytes(StandardCharsets.UTF_8));byte[] encrypted=b.decode(input.getString("payload")),plain=null;try{plain=cipher.doFinal(encrypted);return decoder.parse(plain);}finally{java.util.Arrays.fill(encrypted,(byte)0);if(plain!=null)java.util.Arrays.fill(plain,(byte)0);}}finally{java.util.Arrays.fill(key,(byte)0);}
    }
}
