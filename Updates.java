package id.waktu.lokal;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.net.URL;
import java.util.Arrays;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Updates {
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static final int ID=702;
 static Updates active;
 final Main screen;
 final TextView label;
 final Button action;
 boolean awaiting;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("updates",0);}
 static boolean enabled(Context c){return prefs(c).getBoolean("auto",true);}
 static File file(Context c){return new File(c.getFilesDir(),"update.apk");}
 static PackageInfo current(Context c)throws Exception{
  return c.getPackageManager().getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
 }
 static String installed(Context c){
  try{return current(c).versionName;}catch(Exception e){throw new IllegalStateException(e);}
 }
 static String ready(Context c){
  String version=prefs(c).getString("ready","");
  if(version.isEmpty()||!file(c).exists()||!Release.newer(version,installed(c)))return "";
  return version;
 }
 Updates(Main a,LinearLayout box){
  screen=a;
  Main.note(box,"Versi terpasang "+installed(a),15);
  label=new TextView(a);
  label.setTextColor(SettingsUi.accent(a));
  box.addView(label);
  action=new Button(a);
  SettingsUi.button(action,true);
  action.setOnClickListener(v->{
   if(!ready(a).isEmpty()){install();return;}
   action.setEnabled(false);
   label.setText("Memeriksa GitHub…");
   Context c=a.getApplicationContext();
   worker.submit(()->check(c));
  });
  box.addView(action);
  Switch auto=SettingsUi.toggle(a,"Unduh otomatis");
  auto.setChecked(enabled(a));
  auto.setOnCheckedChangeListener((v,on)->{
   prefs(a).edit().putBoolean("auto",on).apply();
   UpdateJob.configure(a,on);
  });
  box.addView(auto);
  Main.note(box,"Cek setiap ±12 jam melalui Wi-Fi atau data seluler.",14);
  UpdateJob.configure(a,enabled(a));
  if(android.os.Build.VERSION.SDK_INT>=33&&!Widget.allowed(a,android.Manifest.permission.POST_NOTIFICATIONS))
   a.add(box,"Izinkan notifikasi update",()->a.requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},42));
  if(file(a).exists()&&ready(a).isEmpty()&&!prefs(a).getString("ready","").isEmpty()){
   worker.submit(()->{if(ready(a).isEmpty()){file(a).delete();prefs(a).edit().remove("ready").remove("status").apply();}});
  }
 }
 void resume(){
  active=this;
  render();
  String version=ready(screen);
  if(!version.isEmpty()&&(!version.equals(prefs(screen).getString("prompt",""))||
      (awaiting&&screen.getPackageManager().canRequestPackageInstalls())))install();
  awaiting=false;
 }
 void render(){
  String version=ready(screen);
  action.setEnabled(true);
  action.setText(version.isEmpty()?"Check for Update":"Instal v"+version);
  label.setText(version.isEmpty()?prefs(screen).getString("status","GitHub · "+Release.REPO):"v"+version+" siap diinstal.");
 }
 void install(){
  String version=ready(screen);
  if(version.isEmpty())return;
  prefs(screen).edit().putString("prompt",version).apply();
  screen.getSystemService(NotificationManager.class).cancel(ID);
  if(!screen.getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(screen).setTitle("Izinkan instalasi dari Waktu Salat")
    .setMessage("Aktifkan izin instal aplikasi dari sumber ini, lalu kembali untuk melanjutkan.")
    .setNegativeButton("Nanti",null).setPositiveButton("Buka pengaturan",(d,w)->{
     awaiting=true;
     launch(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+screen.getPackageName())));
    }).show();
   return;
  }
  launch(new Intent(Intent.ACTION_VIEW).setDataAndType(ApkProvider.URI,ApkProvider.MIME)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
 }
 void launch(Intent intent){
  try{screen.startActivity(intent);}
  catch(ActivityNotFoundException|SecurityException e){label.setText("Tidak bisa membuka pemasang. Periksa izin instalasi.");}
 }
 static void report(Context c,String message,boolean downloaded){
  prefs(c).edit().putString("status",message).apply();
  c.getMainExecutor().execute(()->{
   if(active!=null){active.render();if(downloaded)active.install();return;}
   if(!downloaded)return;
   NotificationManager manager=c.getSystemService(NotificationManager.class);
   if(!manager.areNotificationsEnabled())return;
   manager.createNotificationChannel(new NotificationChannel("updates","Update aplikasi",NotificationManager.IMPORTANCE_DEFAULT));
   PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
   manager.notify(ID,new Notification.Builder(c,"updates").setSmallIcon(android.R.drawable.stat_sys_download_done)
    .setContentTitle("Waktu Salat v"+ready(c)+" siap diinstal").setContentText("Ketuk untuk membuka pemasang.")
    .setAutoCancel(true).setContentIntent(open).build());
  });
 }
 static void fetch(String address,OutputStream out,long limit)throws IOException{
  URL url=new URL(address);
  for(int i=0;i<5;i++){
   String host=url.getHost();
   if(!"https".equals(url.getProtocol())||!(host.equals("api.github.com")||host.equals("github.com")||
      host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")))throw new IOException();
   HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
   try{
    conn.setConnectTimeout(15000);conn.setReadTimeout(30000);
    conn.setInstanceFollowRedirects(false);
    conn.setRequestProperty("User-Agent","WaktuShalat-Android");
    int response=conn.getResponseCode();
    if(response==404)throw new FileNotFoundException();
    if(response>=300&&response<400){url=new URL(url,conn.getHeaderField("Location"));continue;}
    if(response!=200||conn.getContentLengthLong()>limit)throw new IOException();
    try(InputStream in=conn.getInputStream()){
     byte[] buffer=new byte[32768];
     for(int n;(n=in.read(buffer))!=-1;){
      if(Thread.currentThread().isInterrupted()||(limit-=n)<0)throw new IOException();
      out.write(buffer,0,n);
     }
    }
    return;
   }finally{conn.disconnect();}
  }
  throw new IOException();
 }
 static void check(Context c){
  File temp=new File(c.getFilesDir(),"update-part.apk");
  try{
   if(!ready(c).isEmpty()){report(c,"Siap diinstal.",false);return;}
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   fetch(Release.API,data,1048576);
   JSONObject release=new JSONObject(data.toString("UTF-8"));
   String tag=release.getString("tag_name");
   PackageInfo own=current(c);
   if(!Release.newer(tag,own.versionName)){report(c,"Versi kamu sudah terbaru.",false);return;}
   JSONArray assets=release.getJSONArray("assets");
   for(int i=0;i<assets.length();i++){
    JSONObject asset=assets.getJSONObject(i);
    String url=asset.getString("browser_download_url");
    if(!Release.asset(tag,asset.getString("name"),url))continue;
    String version=Release.version(tag);
    report(c,"Mengunduh v"+version+"…",false);
    try(FileOutputStream out=new FileOutputStream(temp)){fetch(url,out,64L*1024*1024);}
    if(temp.length()!=asset.getLong("size"))throw new IOException();
    PackageInfo apk=c.getPackageManager().getPackageArchiveInfo(temp.getPath(),PackageManager.GET_SIGNING_CERTIFICATES);
    if(apk==null||!own.packageName.equals(apk.packageName)||!version.equals(apk.versionName)
       ||apk.getLongVersionCode()<=own.getLongVersionCode()||apk.signingInfo==null||own.signingInfo==null||
       !Arrays.equals(own.signingInfo.getApkContentsSigners(),apk.signingInfo.getApkContentsSigners())){
     report(c,"APK ditolak. Paket, versi, atau tanda tangan tidak cocok.",false);return;
    }
    if(!temp.renameTo(file(c)))throw new IOException();
    prefs(c).edit().putString("ready",version).apply();
    report(c,"Siap diinstal.",true);return;
   }
   report(c,"Rilis belum menyertakan APK Waktu.",false);
  }catch(FileNotFoundException e){report(c,"Rilis atau APK belum tersedia di GitHub.",false);}
  catch(Exception e){report(c,"Update gagal. Periksa koneksi atau coba lagi nanti.",false);}
  finally{temp.delete();}
 }
}
