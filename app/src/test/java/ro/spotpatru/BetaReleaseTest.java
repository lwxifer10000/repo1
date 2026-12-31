package ro.spotpatru;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class BetaReleaseTest {
    JSONObject release(String tag, boolean pre, boolean draft, boolean apk) throws Exception {
        JSONArray assets=new JSONArray();
        if(apk)assets.put(new JSONObject().put("name","Metal-Prices-"+tag.replaceFirst("^v", "").replaceFirst("-beta$", "")+".apk").put("size",100));
        return new JSONObject().put("tag_name",tag).put("prerelease",pre).put("draft",draft).put("assets",assets);
    }
    @Test public void sameVersionIsNotAnUpdate() {
        assertEquals(0,BetaRelease.parse("v11.9-beta").compare(BetaRelease.parse("11.9-beta")));
        assertEquals(0,BetaRelease.parse("v11.10-beta").compare(BetaRelease.parse("11.10-beta")));
    }
    @Test public void comparesNumericComponents() {
        assertTrue(BetaRelease.parse("v11.10-beta").compare(BetaRelease.parse("11.9-beta"))>0);
        assertTrue(BetaRelease.parse("v12.0-beta").compare(BetaRelease.parse("11.99-beta"))>0);
        assertTrue(BetaRelease.parse("v11.9.1-beta").compare(BetaRelease.parse("11.9-beta"))>0);
        assertTrue(BetaRelease.parse("v11.9-beta.2").compare(BetaRelease.parse("11.9-beta.1"))>0);
    }
    @Test public void filtersNonBetaDraftsAndMissingApks() throws Exception {
        JSONArray rows=new JSONArray().put(release("v99.0",false,false,true)).put(release("v99.0-beta",true,true,true))
             .put(release("v90.0-beta",true,false,false)).put(release("v88.0-preview",true,false,true))
             .put(release("v11.8-beta",true,false,true)).put(release("v11.10-beta",true,false,true)).put(release("v11.9-beta",true,false,true));
        assertEquals("v11.10-beta",BetaRelease.best(rows).tag);
        assertNull(BetaRelease.best(new JSONArray().put(release("v99.0",false,false,true))));
    }
    @Test public void refusesMismatchedAssetVersion() throws Exception {
        JSONObject wrong=release("v99.0-beta",true,false,false);
        wrong.getJSONArray("assets").put(new JSONObject().put("name","Metal-Prices-11.9.apk").put("size",100));
        JSONArray rows=new JSONArray().put(wrong).put(release("v11.10-beta",true,false,true));
        assertEquals("v11.10-beta",BetaRelease.best(rows).tag);
        assertTrue(BetaRelease.parse("v11.10-beta.2").matchesApk("Metal-Prices-11.10-beta.2.apk"));
        assertFalse(BetaRelease.parse("v11.10-beta.2").matchesApk("Metal-Prices-11.10.apk"));
    }
    @Test public void rejectsMalformedTags() {for(String value:new String[]{"v11.9-stable","v11.9-beta/../evil","v1234567890.0-beta","v11.-9-beta","v11.9-beta-evil",""})assertNull(value,BetaRelease.parse(value));}
}
