package id.waktu.lokal;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.location.*;
import android.widget.RemoteViews;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import static android.Manifest.permission.*;

public class Widget extends AppWidgetProvider {
 private static long transitionUntil;
 static final int[][] layouts={
  {R.layout.next_only,R.layout.timetable,R.layout.medium,R.layout.card,R.layout.mini},
  {R.layout.light_next_only,R.layout.light_timetable,R.layout.light_medium,R.layout.light_card,R.layout.light_mini},
  {R.layout.dark_next_only,R.layout.dark_timetable,R.layout.dark_medium,R.layout.dark_card,R.layout.dark_mini}
 };
 static final int[][] reloadLayouts={
  {R.layout.reload_next_only,R.layout.reload_timetable,R.layout.reload_medium,R.layout.reload_card,R.layout.reload_mini},
  {R.layout.reload_light_next_only,R.layout.reload_light_timetable,R.layout.reload_light_medium,R.layout.reload_light_card,R.layout.reload_light_mini},
  {R.layout.reload_dark_next_only,R.layout.reload_dark_timetable,R.layout.reload_dark_medium,R.layout.reload_dark_card,R.layout.reload_dark_mini}
 };
 static int theme(Context c){
  int value=AutoBlur.prefs(c).getInt("appearance",0);
  return value>=0&&value<layouts.length?value:0;
 }
 static final int[] ids={R.id.p0,R.id.p1,R.id.p2,R.id.p3,R.id.p4};
 static final int[] cells={R.id.c0,R.id.c1,R.id.c2,R.id.c3,R.id.c4};
 static final int[] stills={R.drawable.still0,R.drawable.still1,R.drawable.still2,R.drawable.still3,R.drawable.still4};
 static final int[] exits={R.drawable.exit_sky0,R.drawable.exit_sky1,R.drawable.exit_sky2,R.drawable.exit_sky3,R.drawable.exit_sky4};
 static final int[][] glyphs={
  {R.drawable.glyph0,R.drawable.glyph1,R.drawable.glyph2,R.drawable.glyph3,R.drawable.glyph4},
  {R.drawable.light_glyph0,R.drawable.light_glyph1,R.drawable.light_glyph2,R.drawable.light_glyph3,R.drawable.light_glyph4}
 };
 static final int[] symbols={R.id.symbol0,R.id.symbol1,R.id.symbol2,R.id.symbol3,R.id.symbol4};
 static final int[] tiny={R.id.skyTiny0,R.id.skyTiny1,R.id.skyTiny2,R.id.skyTiny3,R.id.skyTiny4};
 static final int[] smallSky={R.layout.play_small_0,R.layout.play_small_1,R.layout.play_small_2,R.layout.play_small_3,R.layout.play_small_4};
 static final int[] wideSky={R.layout.play_wide_0,R.layout.play_wide_1,R.layout.play_wide_2,R.layout.play_wide_3,R.layout.play_wide_4};
 static int skyLayout(int mode,int phase){
  return (mode==SizePolicy.FULL||mode==SizePolicy.MINI?wideSky:smallSky)[phase];
 }
 static void sky(Context c,RemoteViews views,int slot,int mode,int phase){
  views.removeAllViews(slot);
  if(phase>=0)views.addView(slot,new RemoteViews(c.getPackageName(),skyLayout(mode,phase)));
 }
 static final String[] names={"Subuh","Zuhur","Asar","Magrib","Isya"};
 static boolean allowed(Context c,String p){return c.checkSelfPermission(p)==0;}
 // Indices match SizePolicy. Keep Widget.class for installations made before 1.8.2.
 static final Class<?>[] providers={NextWidget.class,TimesWidget.class,MediumWidget.class,FullWidget.class,MiniWidget.class};
 static ComponentName provider(Context c,int mode){
  return new ComponentName(c,mode<0?Widget.class:providers[mode]);
 }
 static java.util.Map<Integer,Integer> installed(Context c){
  java.util.Map<Integer,Integer> result=new java.util.HashMap<>();
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  for(int mode=-1;mode<providers.length;mode++){
   for(int id:manager.getAppWidgetIds(provider(c,mode)))result.put(id,mode);
  }
  return result;
 }
 static int resolve(Context c,int id,int provider){
  android.os.Bundle opts=AppWidgetManager.getInstance(c).getAppWidgetOptions(id);
  int width=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
  int height=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
  int selected=c.getSharedPreferences("displayed",0).getInt(id+"/selected",-1);
  if(provider<0&&selected<0&&height>0&&height<104)
   selected=AutoBlur.prefs(c).getInt("style",SizePolicy.NEXT);
  return SizePolicy.resolve(provider,selected,width,height);
 }
 static boolean hasWidgets(Context c){
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  for(int i=0;i<=providers.length;i++){
   if(manager.getAppWidgetIds(provider(c,i==providers.length?-1:i)).length>0)return true;
  }
  return false;
 }
 static void track(Context c){
  LocationManager lm=c.getSystemService(LocationManager.class);
  PendingIntent pi=PendingIntent.getBroadcast(c,1,new Intent(c,Widget.class).setAction("id.waktu.MOVE"),
    android.os.Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0);
  try{
   lm.removeUpdates(pi);
   if(!hasWidgets(c)||!allowed(c,ACCESS_BACKGROUND_LOCATION)||!allowed(c,ACCESS_COARSE_LOCATION))return;
   for(String provider:lm.getAllProviders()){
    if(provider.equals("passive")||provider.equals("network")||
       (provider.equals("gps")&&allowed(c,ACCESS_FINE_LOCATION)&&!lm.isProviderEnabled("network")))
     lm.requestLocationUpdates(provider,900000L,300f,pi);
   }
  }catch(SecurityException ignored){}
 }
 static void save(Context c,Location l){
  SharedPreferences p=c.getSharedPreferences("position",0);
  if(l==null||l.getTime()<=p.getLong("time",0))return;
  float lat=Math.round(l.getLatitude()*1000)/1000f,lon=Math.round(l.getLongitude()*1000)/1000f;
  SharedPreferences.Editor edit=p.edit();
  if(lat!=p.getFloat("lat",99)||lon!=p.getFloat("lon",999))edit.remove("village").remove("attempt");
  edit.putLong("time",l.getTime()).putFloat("lat",lat).putFloat("lon",lon).apply();
 }
 static String clock(int m){return String.format(Locale.ROOT,"%02d:%02d",m/60,m%60);}
 static String hijri(LocalDate date){
  String[] months={"Muharam","Safar","Rabiulawal","Rabiulakhir","Jumadilawal","Jumadilakhir","Rajab","Syakban","Ramadan","Syawal","Zulkaidah","Zulhijah"};
  try{
   java.time.chrono.HijrahDate h=java.time.chrono.HijrahDate.from(date);
   return h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)+" "+months[h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)-1]+" "+h.get(java.time.temporal.ChronoField.YEAR)+" H";
  }catch(DateTimeException ex){return date.toString();}
 }
 static String draw(Context c){return draw(c,AppWidgetManager.INVALID_APPWIDGET_ID);}
 static String draw(Context c,int onlyId){
  SharedPreferences p=c.getSharedPreferences("position",0);
  LocationManager lm=c.getSystemService(LocationManager.class);
  if(!allowed(c,ACCESS_COARSE_LOCATION))p.edit().clear().apply();
  else if(lm.isLocationEnabled()){
   for(String provider:lm.getProviders(true)){
    try{save(c,lm.getLastKnownLocation(provider));}catch(SecurityException ignored){}
   }
  }
  long timerBase=-1;
  long stamp=p.getLong("time",0);
  ZonedDateTime now=ZonedDateTime.now();
  LocalDate date=now.toLocalDate();
  int minute=now.getHour()*60+now.getMinute();
  float lat=p.getFloat("lat",0),lon=p.getFloat("lon",0);
  int[] times=stamp==0?null:Solar.times(date,now.getZone(),lat,lon);
  String title=stamp==0?"Ketuk untuk atur lokasi":"Jadwal tidak tersedia";
  String info="Aktifkan lokasi HP";
  if(stamp!=0){
   String update=Instant.ofEpochMilli(stamp).atZone(now.getZone()).format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
   info=(!lm.isLocationEnabled()?"Lokasi mati":System.currentTimeMillis()-stamp>86400000?"Lokasi lama":"Lokasi")+" · "+update+" · "+now.getZone().getId();
  }
  String subtitle=stamp==0?"Atur lokasi":"Cek lokasi";
  String calendar="Ketuk untuk mulai";
  String heading=stamp==0?"Atur lokasi":"Cek jadwal";
  String hour="--:--";
  int phase=-1;

  if(times!=null){
   subtitle=!lm.isLocationEnabled()?"Lokasi mati":System.currentTimeMillis()-stamp>=86400000?"Lokasi lama":p.getString("village","Desa belum diketahui");
   calendar=hijri(minute>=times[3]?date.plusDays(1):date);
   int next=Solar.next(times,minute);
   int[] tomorrow=Solar.times(date.plusDays(1),now.getZone(),lat,lon);
   title=next<5?names[next]+"   "+clock(times[next]):tomorrow==null?"Isya telah masuk":"Subuh besok   "+clock(tomorrow[0]);
   if(next<5||tomorrow!=null){
    phase=next%5;
    heading=next==5?"Subuh besok":names[phase];
    hour=clock(next==5?tomorrow[0]:times[next]);
    ZonedDateTime target=(next<5?date:date.plusDays(1)).atStartOfDay(now.getZone()).plusMinutes(next<5?times[next]:tomorrow[0]);
    timerBase=android.os.SystemClock.elapsedRealtime()+Duration.between(now,target).toMillis();
   }
  }
  AppWidgetManager manager=AppWidgetManager.getInstance(c);

  java.util.Map<Integer,Integer> active=installed(c);
  int theme=theme(c);
  SharedPreferences history=c.getSharedPreferences("displayed",0);
  boolean motion=AutoBlur.prefs(c).getBoolean("motion",true)&&android.animation.ValueAnimator.areAnimatorsEnabled();
  int highlight=times!=null&&minute<times[4]?phase:-1;
  for(java.util.Map.Entry<Integer,Integer> entry:active.entrySet()){
   int widget=entry.getKey();
   if(onlyId!=AppWidgetManager.INVALID_APPWIDGET_ID&&widget!=onlyId)continue;
   int mode=resolve(c,widget,entry.getValue());
   boolean mini=mode==SizePolicy.MINI;
   String key=widget+"/";
   int layout=(history.getBoolean(key+"reload",false)?reloadLayouts:layouts)[theme][mode];
   boolean sameLayout=history.getInt(key+"layout",0)==layout;
   PhaseChange change=new PhaseChange(history.getInt(key+"phase",-1),phase,
     history.getInt(key+"highlight",-1),highlight,
     motion&&sameLayout&&history.getBoolean(key+"motion",false));
   RemoteViews v=new RemoteViews(c.getPackageName(),layout);
   // Center a compact choice until the user resizes the launcher slot.
   if(android.os.Build.VERSION.SDK_INT>=31){
    android.os.Bundle bounds=manager.getAppWidgetOptions(widget);
    int h=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
    int w=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
    int dp=android.util.TypedValue.COMPLEX_UNIT_DIP;
    v.setViewLayoutHeight(R.id.card,h>SizePolicy.height(mode)+36?SizePolicy.height(mode):-1,h>SizePolicy.height(mode)+36?dp:android.util.TypedValue.COMPLEX_UNIT_PX);
    v.setViewLayoutWidth(R.id.card,mini&&w>=220?164:-1,mini&&w>=220?dp:android.util.TypedValue.COMPLEX_UNIT_PX);
   }
   Backdrop.apply(c,v,mode);
   if(!mini&&mode!=SizePolicy.NEXT){
    boolean light=theme==1||(theme==0&&(c.getResources().getConfiguration().uiMode&
      android.content.res.Configuration.UI_MODE_NIGHT_MASK)!=android.content.res.Configuration.UI_MODE_NIGHT_YES);
    for(int i=0;i<5;i++){
     // Keep an independent bitmap above the animated layer, even on host reapply.
     v.setViewVisibility(symbols[i],android.view.View.VISIBLE);
     v.setImageViewBitmap(symbols[i],android.graphics.BitmapFactory.decodeResource(c.getResources(),glyphs[light?1:0][i]));
     if(mode==SizePolicy.TIMES){
      sky(c,v,tiny[i],mode,motion&&phase==i?i:-1);
     }
     v.setTextViewText(ids[i],times==null?"--:--":clock(times[i]));
     int mark=i==highlight?R.drawable.lens:0;
     if(change.fade&&i==highlight)mark=R.drawable.mark_enter;
     if(change.fade&&i==change.priorHighlight)mark=R.drawable.mark_leave;
     v.setInt(cells[i],"setBackgroundResource",mark);
    }
   }
   if(mode!=SizePolicy.TIMES){
    v.setImageViewResource(R.id.skyBase,phase<0?R.drawable.glyph0:motion?0:stills[phase]);
    sky(c,v,R.id.skyArt,mode,motion?phase:-1);
    v.setImageViewResource(R.id.skyExit,change.swap?exits[change.outgoing]:0);
    v.setTextViewText(R.id.title,heading);
    v.setTextViewText(R.id.hour,hour);
   }
   if(!mini&&mode!=SizePolicy.TIMES){
    v.setTextViewText(R.id.info,subtitle);
    v.setChronometerCountDown(R.id.timer,true);
    v.setChronometer(R.id.timer,timerBase,"%s lagi",timerBase>=0);
    v.setViewVisibility(R.id.timer,timerBase>=0?android.view.View.VISIBLE:android.view.View.GONE);
   }
   if(mode==SizePolicy.FULL)v.setTextViewText(R.id.date,calendar);
   v.setOnClickPendingIntent(R.id.card,PendingIntent.getActivity(c,widget,new Intent(c,EditWidget.class).setAction("id.waktu.EDIT").putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,widget),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
   manager.updateAppWidget(widget,v);
   if(change.swap||change.fade)transitionUntil=android.os.SystemClock.uptimeMillis()+PhaseChange.DURATION_MS+100;
   history.edit().putInt(key+"layout",layout).putInt(key+"phase",phase)
     .putInt(key+"highlight",highlight)
     .putBoolean(key+"motion",motion).apply();
  }
  AlarmManager alarm=c.getSystemService(AlarmManager.class);
  PendingIntent tick=PendingIntent.getBroadcast(c,2,new Intent(c,Widget.class).setAction("id.waktu.TICK"),PendingIntent.FLAG_IMMUTABLE);
  if(times!=null&&!active.isEmpty()){
   long when=date.atStartOfDay().plusMinutes(Solar.tick(times,minute)).atZone(now.getZone()).toInstant().toEpochMilli();
   boolean exact=false;
   try{
    if(android.os.Build.VERSION.SDK_INT<31||alarm.canScheduleExactAlarms()){
     alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,tick);
     exact=true;
    }
   }catch(SecurityException revoked){ /* The user can revoke special access at any time. */ }
   if(!exact)alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,tick);
  }else alarm.cancel(tick);
  return title+"\n"+(stamp==0?"":p.getString("village","Desa belum diketahui")+"\n")+info;
 }
 @SuppressWarnings("deprecation")
 private static Location position(Intent intent){
  if(android.os.Build.VERSION.SDK_INT>=33)return intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED,Location.class);
  return intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED);
 }
 @Override public void onReceive(Context c,Intent intent){
  if(AppWidgetManager.ACTION_APPWIDGET_DELETED.equals(intent.getAction())){
   int[] removed=intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS);
   if(removed!=null){
    SharedPreferences.Editor e=c.getSharedPreferences("displayed",0).edit();
    for(int id:removed)for(String name:new String[]{"layout","phase","slot","highlight","motion","selected","reload"})e.remove(id+"/"+name);
    e.apply();
   }
  }
  boolean wallpaper="android.intent.action.WALLPAPER_CHANGED".equals(intent.getAction());
  if(wallpaper&&(!AutoBlur.enabled(c)||!hasWidgets(c)))return;
  if("id.waktu.MOVE".equals(intent.getAction())){
   if(allowed(c,ACCESS_BACKGROUND_LOCATION))save(c,position(intent));
  }else if(!wallpaper&&!"id.waktu.TICK".equals(intent.getAction()))track(c);
  draw(c);
  if(!hasWidgets(c))return;
  boolean lookup=!wallpaper&&allowed(c,ACCESS_BACKGROUND_LOCATION)&&Lookup.needed(c);
  boolean background=AutoBlur.enabled(c)&&AutoBlur.granted();
  if(!lookup&&!background){
   long left=transitionUntil-android.os.SystemClock.uptimeMillis();
   if(left>0){
    PendingResult fade=goAsync();
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{
     try{draw(c);}finally{fade.finish();}
    },left);
   }
   return;
  }
  PendingResult pending=goAsync();
  int[] remaining={(lookup?1:0)+(background?1:0)};
  Runnable done=()->{
   if(--remaining[0]==0){
    // Keep asynchronous refreshes from clearing an active fade.
    Runnable redraw=()->{try{draw(c);}finally{pending.finish();}};
    long delay=transitionUntil-android.os.SystemClock.uptimeMillis();
    if(delay>0)new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(redraw,delay);
    else redraw.run();
   }
  };
  if(background)AutoBlur.refresh(c,done);
  if(lookup)Lookup.start(c,done);
 }
}
