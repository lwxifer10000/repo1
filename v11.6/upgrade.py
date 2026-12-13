from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 105; versionName '11.6-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
# Scope the currency checkmark to the actual form selection, not the quotes currency.
t=t.replace('purchaseCurrency61.setOnClickListener(v->new ThemedBuilder(this)', 'purchaseCurrency61.setOnClickListener(v->{menuCurrency116=purchaseUnit61[0];new ThemedBuilder(this)')
t=t.replace('cost.setHint(tr36("Cost total","Total cost")+" "+purchaseUnit61[0]);}).show());','cost.setHint(tr36("Cost total","Total cost")+" "+purchaseUnit61[0]);}).show();});')
t=t.replace('unit47.setOnClickListener(v->new ThemedBuilder(this)','unit47.setOnClickListener(v->{menuCurrency116=alertUnit47[0];new ThemedBuilder(this)')
t=t.replace('unit47.setText(currencyLabel54(alertUnit47[0])+" ▾");}).show());','unit47.setText(currencyLabel54(alertUnit47[0])+" ▾");}).show();});')
# Avoid unmatched edits if alert listener differs in this version.
if 'unit47.setOnClickListener(v->{menuCurrency116' in t and 'unit47.setText(currencyLabel54(alertUnit47[0])+" ▾");}).show();});' not in t:
 t=t.replace('unit47.setOnClickListener(v->{menuCurrency116=alertUnit47[0];new ThemedBuilder(this)','unit47.setOnClickListener(v->new ThemedBuilder(this)')
t=t.replace('if(sources)dots110.clear();','String selected116=menuCurrency116==null?currency:menuCurrency116;menuCurrency116=null;if(sources)dots110.clear();')
t=t.replace('boolean selected=sources?i==provider:name.equals(currency);','boolean selected=sources?i==provider:name.equals(selected116);')
# Replace native calendar invocation in purchase field.
a=t.index(' android.app.DatePickerDialog dialog=',t.index('void purchaseCalendar114('))
b=t.index('dialog.show();',a)+len('dialog.show();')
t=t[:a]+' calendar116(field,date);'+t[b:]
# Use equal field dimensions and update badges whenever the visible button text changes.
t=t.replace('e.setLayoutParams(m);','e.setLayoutParams(m);',1)
a=t.index(' void compactForm115(')
b=t.rfind('}')
t=t[:a]+'''
 String menuCurrency116;
 void compactForm115(android.view.View root){
 if(root instanceof EditText){EditText e=(EditText)root;e.setTextSize(14);e.setSingleLine(true);uniform116(e);}
 else if(root instanceof Button){Button b=(Button)root;String name=b.getText().toString().trim();if(metalIndex115(name)>=0||name.contains("RON")||name.contains("EUR")||name.contains("USD")){uniform116(b);badge116(b);b.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int before,int count){badge116(b);}public void afterTextChanged(android.text.Editable e){}});}}
 else if(root instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)root;for(int i=0;i<group.getChildCount();i++)compactForm115(group.getChildAt(i));}
 }
 void uniform116(TextView v){v.setTextSize(14);v.setMinHeight(0);v.setMinimumHeight(0);v.setPadding(dp(12),0,dp(12),0);v.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);v.setBackground(frame84(0xFF171717,0xFF514534,12));android.view.ViewGroup.LayoutParams lp=v.getLayoutParams();if(lp instanceof LinearLayout.LayoutParams){LinearLayout.LayoutParams m=(LinearLayout.LayoutParams)lp;m.width=-1;m.height=dp(44);m.setMargins(0,dp(3),0,dp(3));v.setLayoutParams(m);}}
 void badge116(Button b){int m=metalIndex115(b.getText().toString().trim());android.graphics.drawable.Drawable d=m>=0?badge77(m):icon84(false);d.setBounds(0,0,dp(25),dp(25));b.setCompoundDrawables(d,null,null,null);b.setCompoundDrawablePadding(dp(9));}
 void calendar116(EditText field,java.time.LocalDate initial){
 final java.time.LocalDate today=java.time.LocalDate.now();final java.time.LocalDate[] selected={initial.isAfter(today)?today:initial};final java.time.YearMonth[] month={java.time.YearMonth.from(selected[0])};
 android.app.Dialog dialog=new android.app.Dialog(this);LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(14),dp(12),dp(14),dp(12));panel.setBackground(frame84(0xFF141518,0xFF65543A,20));dialog.setContentView(panel);
 TextView title=label33(panel,"",20,0xFFE8D6B5);LinearLayout nav=new LinearLayout(this);nav.setGravity(android.view.Gravity.CENTER_VERTICAL);panel.addView(nav);Button prev=new Button(this),next=new Button(this);prev.setText("‹");next.setText("›");TextView caption=new TextView(this);caption.setGravity(android.view.Gravity.CENTER);caption.setTextColor(0xFFE8D6B5);caption.setTextSize(15);nav.addView(prev,new LinearLayout.LayoutParams(dp(42),dp(40)));nav.addView(caption,new LinearLayout.LayoutParams(0,dp(40),1));nav.addView(next,new LinearLayout.LayoutParams(dp(42),dp(40)));LinearLayout days=new LinearLayout(this);days.setOrientation(1);panel.addView(days);
 Runnable render=()->{title.setText(selected[0].format(java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy",java.util.Locale.getDefault())));caption.setText(month[0].format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy",java.util.Locale.getDefault())));days.removeAllViews();LinearLayout weekdays=new LinearLayout(this);days.addView(weekdays);for(String w:tr36("L,Ma,Mi,J,V,S,D","M,Tu,W,Th,F,Sa,Su").split(",")){TextView h=new TextView(this);h.setText(w);h.setTextColor(0xFFAAAAAA);h.setGravity(android.view.Gravity.CENTER);weekdays.addView(h,new LinearLayout.LayoutParams(0,dp(26),1));}int offset=month[0].atDay(1).getDayOfWeek().getValue()-1;for(int row=0;row<6;row++){LinearLayout line=new LinearLayout(this);days.addView(line);for(int col=0;col<7;col++){int n=row*7+col-offset+1;TextView day=new TextView(this);day.setGravity(android.view.Gravity.CENTER);line.addView(day,new LinearLayout.LayoutParams(0,dp(38),1));if(n<1||n>month[0].lengthOfMonth())continue;java.time.LocalDate value=month[0].atDay(n);day.setText(""+n);boolean active=value.equals(selected[0]);day.setTextColor(active?0xFF17130C:value.isAfter(today)?0xFF555555:0xFFE8D6B5);if(active)day.setBackground(frame84(0xFFC6A575,0xFFC6A575,18));if(!value.isAfter(today))day.setOnClickListener(v->{selected[0]=value;dialog.dismiss();field.setText(value.toString());});}}next.setEnabled(month[0].isBefore(java.time.YearMonth.from(today)));};
 prev.setOnClickListener(v->{month[0]=month[0].minusMonths(1);render.run();});next.setOnClickListener(v->{month[0]=month[0].plusMonths(1);render.run();});caption.setOnClickListener(v->{android.widget.NumberPicker year=new android.widget.NumberPicker(this);year.setMinValue(1900);year.setMaxValue(today.getYear());year.setValue(month[0].getYear());new AlertDialog.Builder(this).setTitle(tr36("An","Year")).setView(year).setPositiveButton("OK",(d,w)->{month[0]=java.time.YearMonth.of(year.getValue(),month[0].getMonthValue());render.run();}).setNegativeButton(tr36("Anulează","Cancel"),null).show();});button33(panel,tr36("Anulează","Cancel"),()->dialog.dismiss());render.run();dialog.show();if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setLayout(Math.min(dp(340),(int)(getResources().getDisplayMetrics().widthPixels*.92)),-2);}
 }
'''+t[b:]
s.write_text(t)
