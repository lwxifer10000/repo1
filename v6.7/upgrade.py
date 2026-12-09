from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 58; versionName '6.7-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
anchor='label33(c,"CaratAtlas · CC BY 4.0 · https://caratatlas.com/api",13,0xFFEAC875);'
assert anchor in t
t=t.replace(anchor,'''String[] links={"https://metalpriceapi.com","https://gold-api.com","https://metals.dev","https://www.goldapi.io","https://finance.yahoo.com","https://frankfurter.dev","https://caratatlas.com/api"};for(String url:links){TextView link=label33(c,url+(url.contains("caratatlas")?" - CC BY 4.0":""),13,0xFFEAC875);link.setPadding(dp(4),dp(8),dp(4),dp(8));link.setOnClickListener(v->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)));}catch(Exception e){android.widget.Toast.makeText(this,url,android.widget.Toast.LENGTH_LONG).show();}});}''')
s.write_text(t)
