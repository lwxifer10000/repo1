package ro.spotpatru;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Selects only published Beta APKs; compares the installed package version, not a hard-coded release. */
final class BetaRelease {
    private static final Pattern TAG = Pattern.compile("v?(\\d{1,9})\\.(\\d{1,9})(?:\\.(\\d{1,9}))?-beta(?:[.-](\\d{1,9}))?");
    final String tag;
    final long[] version;
    private BetaRelease(String tag, long[] version) { this.tag=tag; this.version=version; }
    static BetaRelease parse(String value) {
        if(value==null) return null;
        Matcher m=TAG.matcher(value);
        if(!m.matches()) return null;
        long[] parts=new long[4];
        for(int i=0;i<parts.length;i++) if(m.group(i+1)!=null) parts[i]=Long.parseLong(m.group(i+1));
        return new BetaRelease(value,parts);
    }
    boolean matchesApk(String name) {
        // A release may not advertise an older APK under a newer tag.
        String versionText=tag.replaceFirst("^v", "");
        String core=versionText.substring(0, versionText.indexOf("-beta"));
        if(versionText.endsWith("-beta")) return name.equals("Metal-Prices-"+core+".apk") || name.equals("Metal-Prices-"+versionText+".apk");
        return name.equals("Metal-Prices-"+versionText+".apk");
    }
    int compare(BetaRelease other) {
        for(int i=0;i<version.length;i++) if(version[i]!=other.version[i]) return Long.compare(version[i],other.version[i]);
        return 0;
    }
    static BetaRelease best(JSONArray list) {
        BetaRelease best=null;
        for(int i=0;i<list.length();i++) {
            JSONObject row=list.optJSONObject(i);
            if(row==null||row.optBoolean("draft",true)||!row.optBoolean("prerelease",false)) continue;
            BetaRelease candidate=parse(row.optString("tag_name",""));
            JSONArray assets=row.optJSONArray("assets");
            if(candidate==null||assets==null) continue;
            boolean apk=false;
            for(int j=0;j<assets.length();j++) {
                JSONObject asset=assets.optJSONObject(j);
                if(asset!=null&&candidate.matchesApk(asset.optString("name",""))&&asset.optLong("size",0)>0) { apk=true; break; }
            }
            if(apk&&(best==null||candidate.compare(best)>0)) best=candidate;
        }
        return best;
    }
}
