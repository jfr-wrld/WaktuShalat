package id.waktu.lokal;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import static android.Manifest.permission.*;

public class Main extends Activity {
 Updates updates;
 WidgetPicker picker;
 boolean needsAlarm;
 TextView status,glassStatus,nextPrayer;
 CancellationSignal signal;
 void add(LinearLayout box,String text, Runnable action){
  Button b=new Button(this);
  SettingsUi.button(b,false);
  b.setText(text);
  b.setOnClickListener(view->action.run());
  box.addView(b);
 }
 static void note(LinearLayout box,String text,int size){
  TextView v=new TextView(box.getContext());
  v.setText(text);
  v.setTextSize(size);
  v.setTextColor(size>=17?SettingsUi.ink(box.getContext()):SettingsUi.muted(box.getContext()));
  int space=SettingsUi.dp(box.getContext(),size>=17?10:6);
  v.setPadding(0,space,0,space);
  v.setLineSpacing(0,1.12f);
  if(size>=17)v.setAccessibilityHeading(true);
  box.addView(v);
 }
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  LinearLayout root=SettingsUi.page(this);
  note(root,"Waktu Salat",29);
  nextPrayer=new TextView(this);
  nextPrayer.setTextSize(16);
  nextPrayer.setTextColor(SettingsUi.accent(this));
  root.addView(nextPrayer);
  picker=new WidgetPicker(this,root);
  Switch motion=SettingsUi.toggle(this,"Animasi langit");
  motion.setChecked(AutoBlur.prefs(this).getBoolean("motion",true));
  motion.setOnCheckedChangeListener((button,checked)->{
   AutoBlur.prefs(this).edit().putBoolean("motion",checked).apply();
   picker.render();
   showStatus();
  });
  root.addView(motion);
  LinearLayout box=SettingsUi.section(root,"Lokasi dan waktu salat",!Widget.allowed(this,ACCESS_COARSE_LOCATION));
  status=new TextView(this);
  status.setTextSize(15);
  status.setTextColor(SettingsUi.ink(this));
  box.addView(status);
  needsAlarm=Build.VERSION.SDK_INT>=31&&!getSystemService(AlarmManager.class).canScheduleExactAlarms();
  if(needsAlarm){
   note(box,"Tanpa izin Alarm & pengingat, pergantian waktu salat bisa terlambat saat HP tidur.",14);
   add(box,"Izinkan pergantian tepat waktu",()->{
    try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}
    catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Buka Pengaturan → Akses khusus → Alarm & pengingat",Toast.LENGTH_LONG).show();}
   });
  }

  note(box,"Jadwal dihitung di HP. Untuk mencari nama desa, Android dapat mengirim koordinat ke penyedia lokasi.",14);
  add(box,"Perbarui lokasi",()->{
   if(!Widget.allowed(this,ACCESS_COARSE_LOCATION))requestPermissions(new String[]{ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION},1);
   else locate();
  });
  note(box,"Agar lokasi ikut berubah saat bepergian, pilih Izin → Lokasi → Izinkan sepanjang waktu.",14);
  add(box,"Buka pengaturan izin",()->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
  note(box,"Estimasi Subuh 20°, Isya 18°, Asar Syafi’i, tambahan 2 menit. Gunakan zona waktu otomatis dan cocokkan dengan jadwal masjid.",13);
  box=SettingsUi.section(root,"Wallpaper dan efek kaca",false);
  glassStatus=new TextView(this);
  glassStatus.setTextSize(15);
  glassStatus.setTextColor(SettingsUi.ink(this));
  box.addView(glassStatus);
  note(box,"Android memberi akses luas ke penyimpanan. Waktu Salat hanya memakai izin ini untuk membaca wallpaper statis layar utama. Salinan kecil yang sudah buram disimpan di HP.",14);
  add(box,"Aktifkan Auto Wallpaper Blur",()->{
   AutoBlur.enable(this,true);
   if(AutoBlur.granted())refreshGlass();else openGlassSettings();
  });
  add(box,"Matikan dan cabut izin",()->{
   AutoBlur.enable(this,false);
   showStatus();
   if(AutoBlur.granted())openGlassSettings();
  });
  add(box,"Pilih gambar manual",()->{
   if(AutoBlur.granted()){
    Toast.makeText(this,"Matikan dan cabut izin otomatis dahulu.",Toast.LENGTH_LONG).show();
    return;
   }
   startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),20);
  });
  note(box,"Geser untuk menyesuaikan letak widget dari atas ke bawah.",14);
  SeekBar offset=new SeekBar(this);
  offset.setContentDescription("Posisi widget dari atas ke bawah");
  offset.setProgress(getSharedPreferences("glass",0).getInt("offset",48));
  box.addView(offset);
  offset.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int progress,boolean fromUser){}
   public void onStartTrackingTouch(SeekBar b){}
   public void onStopTrackingTouch(SeekBar b){
    getSharedPreferences("glass",0).edit().putInt("offset",b.getProgress()).apply();
    showStatus();
   }
  });
  add(box,"Hapus latar buram",()->{AutoBlur.enable(this,false);Backdrop.file(this).delete();showStatus();});
  updates=new Updates(this,SettingsUi.section(root,"Pembaruan aplikasi",!Updates.ready(this).isEmpty()));
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=20||result!=RESULT_OK||data==null||data.getData()==null)return;
  if(!"content".equals(data.getData().getScheme())||AutoBlur.granted())return;
  AutoBlur.enable(this,false);
  new Thread(()->{
   try{
    Backdrop.prepare(this,data.getData());
    runOnUiThread(()->{showStatus();Toast.makeText(this,"Latar widget diperbarui",Toast.LENGTH_SHORT).show();});
   }catch(Exception ex){
    runOnUiThread(()->Toast.makeText(this,"Gambar tidak bisa dibuka",Toast.LENGTH_SHORT).show());
   }
  }).start();
 }
 void openGlassSettings(){
  try{
   startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())));
  }catch(ActivityNotFoundException|SecurityException e){
   try{startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}
   catch(ActivityNotFoundException|SecurityException unavailable){
    Toast.makeText(this,"Buka Pengaturan → Akses khusus → Akses semua file",Toast.LENGTH_LONG).show();
   }
  }
 }
 void refreshGlass(){
  if(!AutoBlur.enabled(this))return;
  if(AutoBlur.granted())glassStatus.setText("Memeriksa wallpaper…");
  AutoBlur.refresh(this,()->{
   if(!isDestroyed())showStatus();else Widget.draw(getApplicationContext());
  });
 }
 @Override public void onResume(){
  super.onResume();
  if(picker.stale()||needsAlarm!=(Build.VERSION.SDK_INT>=31&&!getSystemService(AlarmManager.class).canScheduleExactAlarms())){recreate();return;}
  picker.explain();
  updates.resume();
  Widget.track(this);
  refresh();
  refreshGlass();
  if(Widget.allowed(this,ACCESS_COARSE_LOCATION)&&getSharedPreferences("position",0).getLong("time",0)==0)locate();
 }
 @Override public void onPause(){if(Updates.active==updates)Updates.active=null;super.onPause();}
 void refresh(){
  showStatus();
  if(Lookup.needed(this))Lookup.start(this,()->{if(!isDestroyed())showStatus();else Widget.draw(getApplicationContext());});
 }
 void showStatus(){
  glassStatus.setText(AutoBlur.status(this));
  String[] lines=Widget.draw(this).split("\\n",2);
  nextPrayer.setText(lines[0]);
  status.setText((lines.length>1?lines[1]:"")+"\n"+(Widget.allowed(this,ACCESS_BACKGROUND_LOCATION)?"Izin latar belakang aktif":"Izin latar belakang belum aktif"));
 }
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);
  if(code!=1)return;
  if(Widget.allowed(this,ACCESS_COARSE_LOCATION))locate();
  else status.setText("Izinkan lokasi untuk menghitung jadwal.");
 }
 void locate(){
  LocationManager lm=getSystemService(LocationManager.class);
  if(!lm.isLocationEnabled()){startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));return;}
  if(signal!=null)signal.cancel();
  signal=new CancellationSignal();
  status.setText("Mencari lokasi…");
  boolean fine=Widget.allowed(this,ACCESS_FINE_LOCATION);
  String provider=fine&&lm.isProviderEnabled("gps")?"gps":"network";
  if(!lm.isProviderEnabled(provider)){status.setText("Aktifkan lokasi presisi lalu coba lagi.");return;}
  lm.getCurrentLocation(provider,signal,getMainExecutor(),location->{
   Widget.save(this,location);
   refresh();
   if(location==null)status.append("\nBelum ada posisi baru. Coba lagi di tempat terbuka.");
  });
 }
 @Override public void onDestroy(){if(signal!=null)signal.cancel();super.onDestroy();}
}
