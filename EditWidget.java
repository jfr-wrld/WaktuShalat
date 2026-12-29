package id.waktu.lokal;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;

public final class EditWidget extends Activity {
 private int id;
 private WidgetPicker picker;

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
  setResult(RESULT_CANCELED,result());
  // Never fall back to another widget if the requested instance was removed.
  if(id<=0||!Widget.installed(this).containsKey(id)){finish();return;}
  LinearLayout box=SettingsUi.page(this);
  Main.note(box,"Edit widget",28);
  Main.note(box,"Waktu Salat  ·  Widget #"+id+"\nPratinjau menggunakan contoh jadwal.",15);
  picker=new WidgetPicker(this,box,state==null?-1:state.getInt("preview",-1));
  Button cancel=new Button(this);
  SettingsUi.button(cancel,false);
  cancel.setText("Batal");
  cancel.setOnClickListener(view->finish());
  box.addView(cancel);
  Button settings=new Button(this);
  SettingsUi.button(settings,false);
  settings.setText("Buka pengaturan Waktu Salat");
  settings.setOnClickListener(v->{
   startActivity(new Intent(this,Main.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));
   finish();
  });
  box.addView(settings);
 }
 private Intent result(){
  return new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
 }
 @Override protected void onSaveInstanceState(Bundle state){
  if(picker!=null)state.putInt("preview",picker.preview());
  super.onSaveInstanceState(state);
 }
 void saved(boolean fits,String size){
  Widget.draw(this,id);
  setResult(RESULT_OK,result());
  if(!fits)Toast.makeText(this,"Tersimpan. Perbesar widget ke "+size+" di layar utama.",Toast.LENGTH_LONG).show();
  finish();
 }
}
