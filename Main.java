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
 TextView status,glassStatus;
 CancellationSignal signal;
 void add(LinearLayout box,String text, Runnable action){
  Button b=new Button(this);
  b.setAllCaps(false);
  b.setText(text);
  b.setOnClickListener(view->action.run());
  box.addView(b);
 }
 void note(LinearLayout box,String text,int size){
  TextView v=new TextView(this);
  v.setText(text);
  v.setTextSize(size);
  v.setTextColor(0xff073e40);
  v.setPadding(0,24,0,24);
  box.addView(v);
 }
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  ScrollView scroll=new ScrollView(this);
  scroll.setBackgroundColor(0xfffaf7ef);
  LinearLayout box=new LinearLayout(this);
  box.setOrientation(LinearLayout.VERTICAL);
  int pad=(int)(24*getResources().getDisplayMetrics().density);
  box.setPadding(pad,3*pad,pad,3*pad);
  scroll.addView(box);
  setContentView(scroll);
  note(box,"Waktu Salat",30);
  status=new TextView(this);
  status.setTextSize(17);
  status.setTextColor(0xff12635c);
  box.addView(status);
  picker=new WidgetPicker(this,box);
  needsAlarm=Build.VERSION.SDK_INT>=31&&!getSystemService(AlarmManager.class).canScheduleExactAlarms();
  if(needsAlarm){
   note(box,"Tanpa izin Alarm & pengingat, pergantian waktu salat bisa terlambat saat HP tidur.",14);
   add(box,"Izinkan pergantian tepat waktu",()->{
    try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}
    catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Buka Pengaturan → Akses khusus → Alarm & pengingat",Toast.LENGTH_LONG).show();}
   });
  }
  updates=new Updates(this,box);
  note(box,"Jadwal dihitung di HP. Nama desa dicari lewat layanan Android yang dapat mengirim lokasi ke penyedia layanan. Posisi terakhir dan nama desa disimpan di HP.",16);
  add(box,"Perbarui lokasi",()->{
   if(!Widget.allowed(this,ACCESS_COARSE_LOCATION))requestPermissions(new String[]{ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION},1);
   else locate();
  });
  note(box,"Agar widget mengikuti perjalananmu saat aplikasi ditutup, buka Izin → Lokasi → Izinkan sepanjang waktu. Kamu bisa mencabut izin kapan saja.",16);
  add(box,"Buka pengaturan izin",()->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
  CheckBox motion=new CheckBox(this);
  motion.setText("Animasi langit waktu salat");
  motion.setChecked(AutoBlur.prefs(this).getBoolean("motion",true));
  motion.setOnCheckedChangeListener((button,checked)->{
   AutoBlur.prefs(this).edit().putBoolean("motion",checked).apply();
   picker.render();
   showStatus();
  });
  box.addView(motion);
  glassStatus=new TextView(this);
  glassStatus.setTextSize(18);
  glassStatus.setTextColor(0xff073e40);
  box.addView(glassStatus);
  note(box,"Android memberi akses luas ke penyimpanan. Waktu Salat hanya memakai izin ini untuk membaca wallpaper statis layar utama. Salinan kecil yang sudah buram disimpan di HP.",15);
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
  note(box,"Estimasi • Subuh 20°, Isya 18°, Asar Syafi’i, tambahan 2 menit. Gunakan zona waktu otomatis. Cocokkan dengan jadwal masjid setempat.",14);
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
  status.setText(Widget.draw(this)+"\n"+(Widget.allowed(this,ACCESS_BACKGROUND_LOCATION)?"Izin latar belakang aktif":"Izin latar belakang belum aktif"));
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
