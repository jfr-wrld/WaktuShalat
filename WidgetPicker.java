package id.waktu.lokal;

import android.appwidget.AppWidgetManager;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class WidgetPicker {
 private static final String[] names={"Ringkas","Jadwal","Sedang","Lengkap","Mini"};
 private static final String[] sizes={"4 × 1","4 × 1","4 × 2","4 × 3","2 × 2"};
 private static final String[] details={
  "Waktu berikutnya, nama desa, dan hitung mundur.",
  "Lima waktu salat dalam satu baris.",
  "Hitung mundur dan jadwal lima waktu.",
  "Langit, tanggal Hijriah, dan jadwal lengkap.",
  "Animasi langit, nama salat, dan jamnya."};
 private final Main activity;
 private final FrameLayout sample;
 private final TextView summary;
 private final Button pin,save;
 private final float density;
 private int mode,target;
 private final TextView feedback;
 private final java.util.Map<Integer,Integer> installed;
 boolean stale(){
  return !installed.equals(Widget.installed(activity));
 }
 private int chosen(int id){
  return activity.getSharedPreferences("displayed",0).getInt(id+"/selected",current(id));
 }
 private int current(int id){
  return Widget.resolve(activity,id,installed.get(id));
 }
 private void apply(){
  if(stale()){activity.recreate();return;}
  if(target<0)return;
  android.content.SharedPreferences history=activity.getSharedPreferences("displayed",0);
  String key=target+"/";
  history.edit().putInt(key+"selected",mode)
    .putBoolean(key+"reload",!history.getBoolean(key+"reload",false)).apply();
  activity.showStatus();
  explain();
  boolean fits=current(target)==mode;
  Toast.makeText(activity,fits?"Tampilan "+names[mode]+" dikirim ke widget #"+target:
    "Tersimpan. Perbesar widget ke "+sizes[mode]+".",Toast.LENGTH_LONG).show();
  if(!fits)new android.app.AlertDialog.Builder(activity)
    .setTitle("Butuh ruang "+sizes[mode])
    .setMessage("Tekan lama widget di layar utama dan perbesar ke "+sizes[mode]+". Pilihan "+names[mode]+" akan muncul saat ruang cukup. Kamu juga bisa menambah widget baru.")
    .setNegativeButton("Mengerti",null).setPositiveButton("Tambah baru",(dialog,which)->install()).show();
 }
 void explain(){
  save.setEnabled(target>=0);
  save.setText(target<0?"Pilih widget di atas":"Terapkan ke widget #"+target);
  if(target<0){
   feedback.setText(installed.isEmpty()?"Belum ada widget di layar utama.":"Pilih widget di atas atau ketuk widget yang ingin diubah di layar utama.");
   return;
  }
  int actual=current(target);
  if(mode!=chosen(target)){
   feedback.setText("Pratinjau "+names[mode]+" · Tekan Terapkan untuk menyimpan.");
  }else if(actual!=mode){
   feedback.setText("Tersimpan. Perbesar widget ke "+sizes[mode]+" agar "+names[mode]+" muncul.");
  }else{
   feedback.setText("Pilihan aktif: "+names[mode]+". Tekan Terapkan untuk memuat ulang.");
  }
 }
 private int dp(int n){return Math.round(density*n);}

 WidgetPicker(Main a,LinearLayout parent){
  activity=a;
  density=a.getResources().getDisplayMetrics().density;
  mode=SizePolicy.fit(AutoBlur.prefs(a).getInt("picker",AutoBlur.prefs(a).getInt("style",SizePolicy.MEDIUM)),0);
  a.note(parent,"Tampilan widget",21);
  installed=Widget.installed(a);
  target=a.getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
  if(!installed.containsKey(target))target=installed.size()==1?installed.keySet().iterator().next():-1;
  if(target>=0)mode=chosen(target);
  Spinner selector=new Spinner(a);
  java.util.List<Integer> keys=new java.util.ArrayList<>(installed.keySet());
  java.util.Collections.sort(keys);
  if(keys.size()>1){
   java.util.List<String> labels=new java.util.ArrayList<>();
   labels.add("Pilih widget untuk diubah");
   for(int id:keys)labels.add("Widget #"+id+" · "+(installed.get(id)<0?"Lama":sizes[installed.get(id)])+" awal");
   selector.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,labels));
   selector.setSelection(keys.indexOf(target)+1);
   parent.addView(selector);
  }
  RadioGroup choices=buttons(parent,names,mode);
  summary=new TextView(a);
  summary.setTextColor(0xff135759);
  summary.setTextSize(15);
  summary.setPadding(0,dp(10),0,dp(10));
  parent.addView(summary);
  sample=new FrameLayout(a);
  sample.setPadding(dp(8),dp(8),dp(8),dp(8));
  GradientDrawable wallpaper=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff5d918d,0xff294357,0xff807364});
  wallpaper.setCornerRadius(dp(18));
  sample.setBackground(wallpaper);
  parent.addView(sample,new LinearLayout.LayoutParams(-1,-2));
  save=new Button(a);
  save.setAllCaps(false);
  save.setTextColor(0xffffffff);
  save.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff085553));
  save.setOnClickListener(view->apply());
  if(installed.isEmpty())save.setVisibility(View.GONE);
  parent.addView(save);
  feedback=new TextView(a);
  feedback.setTextColor(0xff135759);
  parent.addView(feedback);
  a.note(parent,"Tema semua widget",18);
  RadioGroup themes=buttons(parent,new String[]{"Auto","Light","Dark"},Widget.theme(a));
  a.note(parent,"Auto mengikuti mode terang atau gelap HP. Pratinjau memakai contoh jadwal.",14);
  pin=new Button(a);
  pin.setAllCaps(false);
  pin.setOnClickListener(view->install());
  parent.addView(pin);
  explain();
  if(keys.size()>1)selector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(AdapterView<?> view){}
   public void onItemSelected(AdapterView<?> view,View item,int index,long row){
    int selected=index==0?-1:keys.get(index-1);
    if(selected==target)return;
    target=selected;
    if(target>=0){
     mode=chosen(target);
     choices.check(choices.getChildAt(mode).getId());
    }
    explain();
   }
  });
  render();
  choices.setOnCheckedChangeListener((group,id)->{
   int index=group.indexOfChild(group.findViewById(id));
   if(index<0)return;
   mode=index;
   paint(group,index);
   AutoBlur.prefs(a).edit().putInt("picker",mode).apply();
   render();
   explain();
  });
  themes.setOnCheckedChangeListener((group,id)->{
   int index=group.indexOfChild(group.findViewById(id));
   if(index<0)return;
   paint(group,index);
   AutoBlur.prefs(a).edit().putInt("appearance",index).apply();
   render();
   a.showStatus();
  });
 }
 private void install(){
  AppWidgetManager m=AppWidgetManager.getInstance(activity);
  if(!m.isRequestPinAppWidgetSupported()||!m.requestPinAppWidget(Widget.provider(activity,mode),null,null))
   Toast.makeText(activity,"Tekan lama layar utama → Widget → Waktu Salat "+names[mode]+" ("+sizes[mode]+")",Toast.LENGTH_LONG).show();
 }
 private RadioGroup buttons(LinearLayout parent,String[] labels,int selected){
  RadioGroup group=new RadioGroup(activity);
  group.setOrientation(LinearLayout.HORIZONTAL);
  parent.addView(group);
  for(String label:labels){
   RadioButton button=new RadioButton(activity);
   button.setId(View.generateViewId());
   button.setButtonDrawable(null);
   button.setAllCaps(false);
   button.setGravity(Gravity.CENTER);
   button.setText(label);
   button.setAutoSizeTextTypeUniformWithConfiguration(9,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   button.setMaxLines(1);
   button.setPadding(dp(1),0,dp(1),0);
   group.addView(button,new RadioGroup.LayoutParams(0,dp(48),1));
  }
  group.check(group.getChildAt(selected).getId());
  paint(group,selected);
  return group;
 }
 private void paint(RadioGroup group,int selected){
  for(int i=0;i<group.getChildCount();i++){
   RadioButton button=(RadioButton)group.getChildAt(i);
   GradientDrawable fill=new GradientDrawable();
   fill.setCornerRadius(dp(12));
   fill.setColor(i==selected?0xff085553:0x00000000);
   button.setTextColor(i==selected?0xffffffff:0xff164b49);
   button.setBackground(fill);
  }
 }
 private void showSky(ImageView image,boolean animate){
  image.setImageResource(Widget.stills[2]);
  if(!animate)return;
  image.post(()->{
   if(!image.isAttachedToWindow())return;
   try{
    android.graphics.drawable.Drawable sky=android.graphics.ImageDecoder.decodeDrawable(
      android.graphics.ImageDecoder.createSource(activity.getResources(),R.drawable.movie2));
    if(sky instanceof android.graphics.drawable.AnimatedImageDrawable){
     android.graphics.drawable.AnimatedImageDrawable loop=(android.graphics.drawable.AnimatedImageDrawable)sky;
     loop.setRepeatCount(android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE);
     image.setImageDrawable(loop);
     loop.start();
    }
   }catch(java.io.IOException|RuntimeException ignored){
    image.setImageResource(Widget.stills[2]);
   }
  });
 }
 void render(){
  boolean mini=mode==SizePolicy.MINI;
  summary.setText(sizes[mode]+"  ·  "+details[mode]);
  pin.setText("Tambah widget baru · "+names[mode]+" "+sizes[mode]);
  sample.removeAllViews();
  View card=activity.getLayoutInflater().inflate(Widget.layouts[Widget.theme(activity)][mode],sample,false);
  int height=dp(SizePolicy.height(mode));
  sample.addView(card,new FrameLayout.LayoutParams(mini?height:-1,height,Gravity.CENTER));
  boolean animate=AutoBlur.prefs(activity).getBoolean("motion",true)&&android.animation.ValueAnimator.areAnimatorsEnabled();
  if(mode==SizePolicy.TIMES&&animate){
   // Keep the prayer icon above the sky, matching the home screen.
   showSky(card.findViewById(Widget.tiny[2]),true);
  }
  if(mode!=SizePolicy.TIMES){
   showSky(card.findViewById(R.id.skyArt),animate);
   ((TextView)card.findViewById(R.id.title)).setText("Asar");
   ((TextView)card.findViewById(R.id.hour)).setText("15:24");
   if(mini)return;
   ((TextView)card.findViewById(R.id.info)).setText("Sukamaju");
   Chronometer timer=card.findViewById(R.id.timer);
   timer.setVisibility(View.VISIBLE);
   timer.setText("1:16:00 lagi");
  }
  if(mode==SizePolicy.FULL)((TextView)card.findViewById(R.id.date)).setText("20 Rajab 1448 H");
  if(mode!=SizePolicy.NEXT){
   String[] times={"04:17","11:57","15:24","18:11","19:27"};
   for(int i=0;i<5;i++)((TextView)card.findViewById(Widget.ids[i])).setText(times[i]);
   card.findViewById(Widget.cells[2]).setBackgroundResource(R.drawable.lens);
  }
 }
}
