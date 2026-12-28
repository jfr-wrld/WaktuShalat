package id.waktu.lokal;

import android.app.WallpaperManager;
import android.content.*;
import android.graphics.*;
import android.os.*;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class AutoBlur {
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 private static final Handler main=new Handler(Looper.getMainLooper());
 private static final int HOME=WallpaperManager.FLAG_SYSTEM;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("glass",0);}
 static boolean enabled(Context c){return prefs(c).getBoolean("auto",false);}
 static boolean granted(){return Environment.isExternalStorageManager();}
 static File cache(Context c){return new File(c.getFilesDir(),"home-blur.png");}
 static void clear(Context c){
  cache(c).delete();
  prefs(c).edit().remove("wallId").apply();
 }
 static void enable(Context c,boolean on){
  prefs(c).edit().putBoolean("auto",on).apply();
  if(!on)clear(c);
 }
 static String status(Context c){
  if(!enabled(c))return "Auto Wallpaper Blur nonaktif";
  if(!granted())return "Auto Wallpaper Blur perlu izin akses semua file.";
  return cache(c).exists()?"Auto Wallpaper Blur aktif":"Wallpaper belum terbaca. Gunakan wallpaper statis.";
 }
 static void refresh(Context context,Runnable done){
  Context c=context.getApplicationContext();
  worker.execute(()->{
   try{sync(c);}
   catch(IOException|RuntimeException ex){clear(c);}
   finally{main.post(done);}
  });
 }
 private static void sync(Context c)throws IOException{
  if(!enabled(c)||!granted()){clear(c);return;}
  WallpaperManager wm=c.getSystemService(WallpaperManager.class);
  int id=wm.getWallpaperId(HOME);
  boolean live=wm.getWallpaperInfo()!=null;
  WallpaperPolicy.Action action=WallpaperPolicy.decide(enabled(c),granted(),live,id,prefs(c).getInt("wallId",-1),cache(c).isFile());
  if(action==WallpaperPolicy.Action.CACHED)return;
  clear(c);
  if(action!=WallpaperPolicy.Action.READ)return;
  // Only the Android home wallpaper descriptor is used. No shared storage paths.
  try(ParcelFileDescriptor fd=wm.getWallpaperFile(HOME)){
   if(fd==null)return;
   BitmapFactory.Options options=new BitmapFactory.Options();
   options.inJustDecodeBounds=true;
   BitmapFactory.decodeFileDescriptor(fd.getFileDescriptor(),null,options);
   int side=Math.max(options.outWidth,options.outHeight);
   if(side<=0)return;
   options.inJustDecodeBounds=false;
   options.inSampleSize=1;
   while(side/options.inSampleSize>1536)options.inSampleSize*=2;
   Bitmap image=BitmapFactory.decodeFileDescriptor(fd.getFileDescriptor(),null,options);
   if(image==null)return;
   try{
    if(!enabled(c)||!granted())return;
    Backdrop.store(image,cache(c));
    if(!enabled(c)||!granted()||wm.getWallpaperId(HOME)!=id){clear(c);return;}
    prefs(c).edit().putInt("wallId",id).apply();
   }finally{image.recycle();}
  }
 }
}
