from pathlib import Path
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(g.read_text().replace("versionCode 31; versionName '4.0'","versionCode 32; versionName '4.1'"))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
a=t.index(" Button button33(")
b=t.index("\n",a)
t=t[:a]+''' Button button33(LinearLayout p,String text,Runnable action){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(15);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(16),dp(8),dp(16),dp(8));b.setElevation(0);b.setStateListAnimator(null);boolean primary=text.startsWith("+");boolean settings=tab33==3;int gold=0xFFEAC875;android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(primary?gold:settings?0xFF121315:0xFF24211B);bg.setCornerRadius(dp(14));if(!primary&&!settings)bg.setStroke(dp(1),0xFF655334);b.setTextColor(primary?0xFF17130C:gold);b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33EAC875),bg,null));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(3),0,dp(3));p.addView(b,lp);if(settings){b.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);b.setText(text+"  ›");}b.setOnClickListener(v->action.run());return b;}'''+t[b:]
t=t.replace('bg.setStroke(dp(1),color);c.setBackground(bg);','bg.setStroke(dp(1),tab33==3?0xFF252629:color);c.setBackground(bg);')
t=t.replace('button33(lang,"Română",()->language39("ro"));button33(lang,"English",()->language39("en"));','''LinearLayout choices=new LinearLayout(this);choices.setOrientation(0);lang.addView(choices);Button ro=button33(choices,"Română",()->language39("ro"));Button en=button33(choices,"English",()->language39("en"));ro.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));en.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));ro.setGravity(android.view.Gravity.CENTER);en.setGravity(android.view.Gravity.CENTER);ro.setText("Română");en.setText("English");(java.util.Locale.getDefault().getLanguage().equals("ro")?ro:en).setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF40351F));''')
t=t.replace('Metal Prices 4.0 · GPL-3.0','Metal Prices 4.1 · GPL-3.0')
t=t.replace('nav33.setElevation(0);','nav33.setElevation(0);nav33.setOutlineProvider(null);shell33.setBackgroundColor(Color.BLACK);')
s.write_text(t)
