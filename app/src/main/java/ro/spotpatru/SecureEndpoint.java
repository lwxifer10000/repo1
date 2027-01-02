package ro.spotpatru;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.Set;
import javax.net.ssl.HttpsURLConnection;

/** Enforce exact HTTPS destinations; credentials never follow redirects to a different host. */
final class SecureEndpoint {
    private static final Set<String> HOSTS=new java.util.HashSet<>(java.util.Arrays.asList("api.metalpriceapi.com","api.gold-api.com","api.metals.dev","www.goldapi.io","api.goldprice.dev","ounceprice.com","xaus.com","ouncehawk.com","api.frankfurter.dev","query1.finance.yahoo.com","query2.finance.yahoo.com"));
    static URL url(String raw,String header)throws IOException{
        try{
            URI uri=new URI(raw);String host=uri.getHost();
            if(!"https".equalsIgnoreCase(uri.getScheme())||host==null||!HOSTS.contains(host.toLowerCase(java.util.Locale.ROOT))||uri.getRawUserInfo()!=null||uri.getRawFragment()!=null||(uri.getPort()!=-1&&uri.getPort()!=443))throw new IOException("Disallowed quote destination");
            if(header!=null&&!("X-API-KEY".equalsIgnoreCase(header)&&"api.metalpriceapi.com".equalsIgnoreCase(host)||"x-access-token".equalsIgnoreCase(header)&&"www.goldapi.io".equalsIgnoreCase(host)||"Authorization".equalsIgnoreCase(header)&&"api.goldprice.dev".equalsIgnoreCase(host)))throw new IOException("Disallowed credential destination");
            return uri.toURL();
        }catch(java.net.URISyntaxException|IllegalArgumentException e){throw new IOException("Invalid quote destination");}
    }
    static HttpsURLConnection connect(String raw,String header)throws IOException{
        HttpsURLConnection connection=(HttpsURLConnection)url(raw,header).openConnection();connection.setInstanceFollowRedirects(false);return connection;
    }
}
