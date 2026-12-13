from pathlib import Path
import re
p=Path("SpotPatru/app")
g=p/"build.gradle"
g.write_text(re.sub(r"versionCode\s+\d+;\s*versionName\s+'[^']+'","versionCode 103; versionName '11.4-beta'",g.read_text()))
s=p/"src/main/java/ro/spotpatru/Spot.java"
t=s.read_text()
anchor="c.addView(fields[z]);"
assert anchor in t
t=t.replace(anchor,anchor+"if(fields[z]==date37)purchaseCalendar114(date37);",1)
a=t.rfind('}')
t=t[:a]+'''
 void purchaseCalendar114(EditText field){
 if(field.getText().toString().trim().isEmpty())field.setText(java.time.LocalDate.now().toString());
 field.setFocusable(false);field.setClickable(true);field.setCursorVisible(false);
 field.setCompoundDrawablesWithIntrinsicBounds(0,0,android.R.drawable.ic_menu_my_calendar,0);
 field.setOnClickListener(v->{
 java.time.LocalDate date=java.time.LocalDate.now();
 try{date=java.time.LocalDate.parse(field.getText().toString());}catch(Exception ignored){try{date=java.time.LocalDate.parse(field.getText().toString(),java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));}catch(Exception ignored2){}}
 android.app.DatePickerDialog dialog=new android.app.DatePickerDialog(this,(picker,y,m,d)->field.setText(java.time.LocalDate.of(y,m+1,d).toString()),date.getYear(),date.getMonthValue()-1,date.getDayOfMonth());
 dialog.getDatePicker().setMaxDate(System.currentTimeMillis());dialog.show();
 });
 }
'''+t[a:]
s.write_text(t)
