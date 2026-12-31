package ro.spotpatru;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import org.json.*;

final class CsvPortfolio {
    static final int MAX_ROWS=100000;
    static final String HEADER="metal,grams,purity,cost_RON";
    static JSONArray parse(InputStream input,String[] codes)throws Exception{
        if(input==null)throw new IOException("Missing CSV");
        try(Reader in=new BufferedReader(new InputStreamReader(new FilterInputStream(input){long count;void add(int n)throws IOException{if(n>0&&(count+=n)>48L*1024*1024)throw new IOException("CSV size limit");}@Override public int read()throws IOException{int b=super.read();add(b<0?0:1);return b;}@Override public int read(byte[] b,int off,int len)throws IOException{int n=super.read(b,off,len);add(n);return n;}},StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)))){
            String line=line(in);if(line==null||!HEADER.equals(line.replace("\uFEFF","").trim()))throw new IOException("Invalid CSV header");
            JSONArray result=new JSONArray();while((line=line(in))!=null){if(line.trim().isEmpty())continue;String[] f=line.split(",",-1);
                if(f.length!=4||result.length()>=MAX_ROWS)throw new IOException("CSV record limit or invalid row");
                int metal=java.util.Arrays.asList(codes).indexOf(f[0].trim());double g=Double.parseDouble(f[1]),p=Double.parseDouble(f[2]),cost=Double.parseDouble(f[3]);
                if(metal<0||!QuoteEngine.positive(g)||!QuoteEngine.positive(p)||p>1000||!Double.isFinite(cost)||cost<0)throw new IOException("Invalid CSV row");
                result.put(new JSONObject().put("m",metal).put("g",g).put("p",p).put("cost",cost));
            }return result;
        }
    }
    private static String line(Reader in)throws IOException{StringBuilder b=new StringBuilder();int c;while((c=in.read())!=-1){if(c=='\n')break;if(b.length()>=512)throw new IOException("CSV line too long");b.append((char)c);}return c==-1&&b.length()==0?null:b.toString();}
    static void write(JSONArray rows,String[] codes,OutputStream output)throws Exception{
        if(output==null)throw new IOException("Missing output");
        if(rows.length()>MAX_ROWS)throw new IOException("CSV record limit");
        try(Writer out=new BufferedWriter(new OutputStreamWriter(output,StandardCharsets.UTF_8))){out.write(HEADER+"\n");for(int i=0;i<rows.length();i++){JSONObject x=rows.getJSONObject(i);out.write(codes[x.getInt("m")]+","+x.getDouble("g")+","+x.getDouble("p")+","+x.getDouble("cost")+"\n");}}
    }
}
