package ro.spotpatru;

import android.util.JsonReader;
import android.util.JsonToken;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import org.json.*;

/** Strict, bounded stream parser, without a second archive-sized UTF-8 string. */
final class ArchiveReader {
    static JSONObject read(InputStream source,int limit)throws Exception {
        if(source==null)throw new IOException("Missing archive");
        try(JsonReader in=new JsonReader(new InputStreamReader(new FilterInputStream(source){
            long count;
            void add(int n)throws IOException{if(n>0&&(count+=n)>limit)throw new IOException("Archive limit");}
            @Override public int read()throws IOException{int b=super.read();add(b<0?0:1);return b;}
            @Override public int read(byte[] b,int off,int len)throws IOException{int n=super.read(b,off,len);add(n);return n;}
        },StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)))){
            Object root=value(in,0,new int[]{0},false);
            if(!(root instanceof JSONObject)||in.peek()!=JsonToken.END_DOCUMENT)throw new IOException("Invalid archive");
            return (JSONObject)root;
        }
    }
    private static Object value(JsonReader in,int depth,int[] nodes,boolean attachments)throws Exception{
        if(++nodes[0]>3000000)throw new IOException("Archive structure limit");
        if(depth>64)throw new IOException("Archive nesting limit");
        switch(in.peek()){
            case BEGIN_OBJECT: JSONObject object=new JSONObject();in.beginObject();while(in.hasNext()){if(object.length()>=(attachments?200000:256))throw new IOException("Object field limit");String key=in.nextName();if(object.has(key))throw new IOException("Duplicate field");object.put(key,value(in,depth+1,nodes,depth==0&&key.equals("attachments")));}in.endObject();return object;
            case BEGIN_ARRAY: JSONArray array=new JSONArray();in.beginArray();while(in.hasNext()){if(array.length()>=200000)throw new IOException("Array limit");array.put(value(in,depth+1,nodes,false));}in.endArray();return array;
            case STRING:return in.nextString();
            case NUMBER: String number=in.nextString();try{long n=Long.parseLong(number);if(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE)return (int)n;return n;}catch(NumberFormatException e){double d=Double.parseDouble(number);if(!Double.isFinite(d))throw new IOException("Invalid number");return d;}
            case BOOLEAN:return in.nextBoolean();
            case NULL:in.nextNull();return JSONObject.NULL;
            default:throw new IOException("Invalid JSON");
        }
    }
}
