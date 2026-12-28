package id.waktu.lokal;

import android.content.*;
import android.location.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;

final class Lookup {
 private static final ExecutorService worker=Executors.newSingleThreadExecutor();
 private static final Handler main=new Handler(Looper.getMainLooper());
 private static boolean running;
 static boolean needed(Context c){
  SharedPreferences p=c.getSharedPreferences("position",0);
  return !running && p.getLong("time",0)>0 && p.getString("village","").isEmpty()
   && System.currentTimeMillis()-p.getLong("attempt",0)>60000
   && Widget.allowed(c,android.Manifest.permission.ACCESS_COARSE_LOCATION)
   && c.getSystemService(LocationManager.class).isLocationEnabled() && Geocoder.isPresent();
 }
 @SuppressWarnings("deprecation")
 static void start(Context context,Runnable done){
  Context c=context.getApplicationContext();
  SharedPreferences p=c.getSharedPreferences("position",0);
  float lat=p.getFloat("lat",0),lon=p.getFloat("lon",0);
  running=true;
  p.edit().putLong("attempt",System.currentTimeMillis()).apply();
  Future<String> query=worker.submit(()->{
   Geocoder g=new Geocoder(c,Locale.forLanguageTag("id-ID"));
   List<Address> addresses=g.getFromLocation(lat,lon,5);
   if(addresses!=null)for(Address a:addresses){
    String value=Village.choose(a.getSubLocality(),a.getAddressLine(0));
    if(!value.isEmpty())return value;
   }
   return "";
  });
  new Thread(()->{
   String result="";
   try{result=query.get(6,TimeUnit.SECONDS);}
   catch(Exception ignored){query.cancel(true);}
   String name=result;
   main.post(()->{
    running=false;
    if(!name.isEmpty() && Widget.allowed(c,android.Manifest.permission.ACCESS_COARSE_LOCATION)
      && p.getFloat("lat",99)==lat && p.getFloat("lon",999)==lon)
     p.edit().putString("village",name).apply();
    done.run();
   });
  }).start();
 }
}
