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
        if(password.length==0)return payload.toString();
        byte[] salt=new byte[16],iv=new byte[12];SecureRandom rng=new SecureRandom();rng.nextBytes(salt);rng.nextBytes(iv);
        byte[] key=derive(password,salt);try{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));cipher.updateAAD(MAGIC.getBytes(StandardCharsets.UTF_8));Base64.Encoder b=Base64.getEncoder();return new JSONObject().put("format",MAGIC).put("salt",b.encodeToString(salt)).put("iv",b.encodeToString(iv)).put("payload",b.encodeToString(cipher.doFinal(payload.toString().getBytes(StandardCharsets.UTF_8)))).toString();}finally{java.util.Arrays.fill(key,(byte)0);}
    }
    static JSONObject decode(JSONObject input,char[] password)throws Exception{
        if(!MAGIC.equals(input.optString("format")))return input;
        if(password.length==0)throw new IllegalArgumentException("Password required");
        Base64.Decoder b=Base64.getDecoder();byte[] salt=b.decode(input.getString("salt")),iv=b.decode(input.getString("iv"));if(salt.length!=16||iv.length!=12)throw new IllegalArgumentException("Invalid envelope");
        byte[] key=derive(password,salt);try{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));cipher.updateAAD(MAGIC.getBytes(StandardCharsets.UTF_8));return new JSONObject(new String(cipher.doFinal(b.decode(input.getString("payload"))),StandardCharsets.UTF_8));}finally{java.util.Arrays.fill(key,(byte)0);}
    }
}
