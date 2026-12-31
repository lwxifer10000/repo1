package ro.spotpatru;

import java.io.IOException;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Contract fixtures for the documented schemas. No live credentials are needed. */
public class ProviderContractTest {
    @Test public void metalpriceDirectAndInverseRates() throws Exception {
        JSONObject data=Quotes.usd(0,"fixture",(url,header,key)->{
            assertTrue(url.contains("base=USD"));
            assertEquals("X-API-KEY",header);assertEquals("fixture",key);
            return new JSONObject().put("success",true).put("base","USD").put("timestamp",QuoteEngine.now()/1000)
                .put("rates",new JSONObject().put("USDXAU",3000).put("XAG",.025).put("USDXPT",900).put("USDXPD",950));
        });
        assertEquals(4,data.length());assertEquals(3000,data.getJSONObject("XAU").getDouble("usd"),0);
        assertEquals(40,data.getJSONObject("XAG").getDouble("usd"),1e-8);
    }
    @Test public void metalsDevValidatesCurrencyAndUnit() throws Exception {
        JSONObject root=new JSONObject().put("status","success").put("currency","USD").put("unit","toz")
            .put("timestamp",java.time.Instant.now().toString()).put("metals",new JSONObject().put("gold",3000).put("silver",40).put("palladium",950).put("platinum",900));
        JSONObject data=Quotes.usd(2,"fixture key",(url,header,key)->{assertTrue(url.contains("api_key=fixture+key"));assertTrue(url.contains("currency=USD&unit=toz"));return root;});
        assertEquals(4,data.length());
        root.put("unit","g");
        try{Quotes.usd(2,"fixture",(u,h,k)->root);fail("Invalid units must be rejected");}catch(IOException expected){}
        root.put("unit","toz").put("currency","EUR");
        try{Quotes.usd(2,"fixture",(u,h,k)->root);fail("Invalid currency");}catch(IOException expected){}
    }
    @Test public void goldApiIoUsesDocumentedEndpointAndFiltersWrongCurrency() throws Exception {
        JSONObject data=Quotes.usd(3,"fixture",(url,header,key)->{
            assertTrue(url.startsWith("https://www.goldapi.io/api/price/"));assertEquals("x-access-token",header);assertEquals("fixture",key);
            String code=url.split("/")[5];
            return new JSONObject().put("currency",code.equals("XAG")?"EUR":"USD").put("metal",code).put("price",1000).put("timestamp",QuoteEngine.now()/1000);
        });
        assertEquals(3,data.length());assertFalse(data.has("XAG"));
    }
    @Test public void goldApiIoLegacyFallbackOnlyOnMissingEndpoint() throws Exception {
        int[] primary={0},legacy={0};
        JSONObject data=Quotes.usd(3,"fixture",(url,header,key)->{
            if(url.contains("/api/price/")){primary[0]++;throw new Quotes.HttpError(404);}
            legacy[0]++;
            return new JSONObject().put("price",1000).put("timestamp",QuoteEngine.now()/1000);
        });
        assertEquals(4,data.length());assertEquals(4,primary[0]);assertEquals(4,legacy[0]);
        try{Quotes.usd(3,"fixture",(url,header,key)->{assertTrue(url.contains("/api/price/"));throw new Quotes.HttpError(401);});fail("Authentication errors must not become quotes");}catch(IOException expected){}
    }
    @Test public void publicAdaptersRejectStaleAndPreservePartialResults() throws Exception {
        JSONObject q=new JSONObject().put("symbol","XAU").put("quote_currency","USD").put("unit","troy_ounce").put("contract_type","spot").put("is_stale",false).put("price",3000).put("computed_at",java.time.Instant.now().toString());
        JSONObject stale=new JSONObject(q.toString()).put("symbol","XAG").put("is_stale",true);
        JSONObject out=Quotes.usd(4,"",(u,h,k)->new JSONObject().put("symbols",new JSONArray().put(q).put(stale)));
        assertEquals(1,out.length());assertTrue(out.has("XAU"));
        JSONObject daily=Quotes.usd(5,"",(u,h,k)->new JSONObject().put("metals",new JSONObject().put("gold",new JSONObject().put("latest",new JSONObject().put("usd",3000).put("date",java.time.LocalDate.now().toString())))));
        assertEquals(1,daily.length());assertFalse(QuoteEngine.fresh(daily.getJSONObject("XAU"),QuoteEngine.now()));
    }
}
