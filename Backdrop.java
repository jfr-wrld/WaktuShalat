package id.waktu.lokal;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.widget.RemoteViews;
import java.io.*;

final class Backdrop {
 static File file(Context c){return new File(c.getFilesDir(),"frost.png");}
 static void prepare(Context c,Uri uri)throws IOException{
  Bitmap source=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),uri),(decoder,info,s)->{
   decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
   int w=info.getSize().getWidth(),h=info.getSize().getHeight();
   decoder.setTargetSampleSize(Math.max(1,Math.max(w,h)/1024));
  });
  try{store(source,file(c));}finally{source.recycle();}
 }
 static void store(Bitmap source,File target)throws IOException{
  int w=171,h=360;
  Bitmap small=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  float scale=Math.max((float)w/source.getWidth(),(float)h/source.getHeight());
  float x=(w-source.getWidth()*scale)/2,y=(h-source.getHeight()*scale)/2;
  new Canvas(small).drawBitmap(source,null,new RectF(x,y,w-x,h-y),new Paint(Paint.FILTER_BITMAP_FLAG));
  int[] pixels=new int[w*h];
  small.getPixels(pixels,0,w,0,0,w,h);
  small.setPixels(Frost.blur(pixels,w,h),0,w,0,0,w,h);
  File temp=new File(target.getPath()+".tmp");
  try(OutputStream out=new FileOutputStream(temp)){
   if(!small.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
  }
  if(!temp.renameTo(target))throw new IOException();
 }
 static void apply(Context c,RemoteViews v,int mode){
  if(mode!=SizePolicy.TIMES)v.setImageViewResource(R.id.blurLeft,0);
  if(mode==SizePolicy.FULL)v.setImageViewResource(R.id.blurRight,0);
  if(mode!=SizePolicy.NEXT&&mode!=SizePolicy.MINI)v.setImageViewResource(R.id.blurBottom,0);
  if(AutoBlur.enabled(c)&&!AutoBlur.granted()){AutoBlur.clear(c);return;}
  File f=AutoBlur.enabled(c)?AutoBlur.cache(c):file(c);
  if(!f.exists())return;
  Bitmap b=BitmapFactory.decodeFile(f.getPath());
  if(b==null)return;
  int[] px=new int[171*360];
  b.getPixels(px,0,171,0,0,171,360);
  android.util.DisplayMetrics metrics=c.getResources().getDisplayMetrics();
  float scale=Frost.scale(metrics.widthPixels,metrics.heightPixels);
  int percent=AutoBlur.prefs(c).getInt("offset",48);
  if(mode==SizePolicy.MINI){
   set(v,scale,R.id.blurLeft,px,43,276*percent/100,84,84,168,161,30);
   return;
  }
  if(mode!=SizePolicy.FULL){
   int top=(mode==SizePolicy.MEDIUM?289:326)*percent/100;
   if(mode!=SizePolicy.TIMES)set(v,scale,R.id.blurLeft,px,0,top,171,34,342,67,19);
   if(mode!=SizePolicy.NEXT)set(v,scale,R.id.blurBottom,px,0,top+(mode==SizePolicy.MEDIUM?37:0),171,34,342,67,19);
   return;
  }
  int y=225*percent/100;
  set(v,scale,R.id.blurLeft,px,0,y,84,81,168,161,30);
  set(v,scale,R.id.blurRight,px,87,y,84,81,168,161,30);
  set(v,scale,R.id.blurBottom,px,0,y+84,171,51,342,102,24);
 }
 static void set(RemoteViews views,float scale,int id,int[] px,int x,int y,int w,int h,
                 int panelWidth,int panelHeight,int radius){
  int width=Math.max(1,Math.round(panelWidth*scale));
  int height=Math.max(1,Math.round(panelHeight*scale));
  int[] data=Frost.texture(px,171,x,y,w,h,radius/2.0);
  Bitmap tile=Bitmap.createBitmap(data,w,h,Bitmap.Config.ARGB_8888);
  Bitmap result=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
  result.setDensity(Bitmap.DENSITY_NONE);
  BitmapShader shader=new BitmapShader(tile,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
  Matrix transform=new Matrix();
  transform.setScale((float)width/w,(float)height/h);
  shader.setLocalMatrix(transform);
  Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  paint.setShader(shader);
  // Use the same proportions as the glass asset, including when Mini stretches it.
  new Canvas(result).drawRoundRect(0,0,width,height,
    radius*(float)width/panelWidth,radius*(float)height/panelHeight,paint);
  views.setImageViewBitmap(id,result);
 }
}
