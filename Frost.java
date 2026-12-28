package id.waktu.lokal;

final class Frost {
 static int[] blur(int[] src,int w,int h){
  int[] out=new int[src.length];
  for(int pass=0;pass<6;pass++){
   boolean horizontal=(pass%2)==0;
   for(int y=0;y<h;y++)for(int x=0;x<w;x++){
    int r=0,g=0,b=0;
    for(int i=-3;i<=3;i++){
     int xx=horizontal?Math.max(0,Math.min(w-1,x+i)):x;
     int yy=horizontal?y:Math.max(0,Math.min(h-1,y+i));
     int p=src[yy*w+xx];
     r+=(p>>16)&255;g+=(p>>8)&255;b+=p&255;
    }
    out[y*w+x]=0xff000000|(r/7<<16)|(g/7<<8)|b/7;
   }
   int[] t=out;out=src;src=t;
  }
  return src;
 }
 // Leave the texture opaque. Rounding before upscaling magnifies stair steps.
 static int[] texture(int[] src,int width,int left,int top,int w,int h,double radius){
  int[] out=new int[w*h];
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){
   double dx=Math.max(0,radius-Math.min(x+.5,w-x-.5));
   double dy=Math.max(0,radius-Math.min(y+.5,h-y-.5));
   double d=radius-Math.hypot(dx,dy);
   d=Math.max(0,d);
   double bend=.16*Math.exp(-d/4);
   double u=x+((w-1)*.5-x)*bend,v=y+((h-1)*.5-y)*bend;
   int x0=(int)u,y0=(int)v,x1=Math.min(x0+1,w-1),y1=Math.min(y0+1,h-1);
   int first=(top+y0)*width+left,second=(top+y1)*width+left;
   int a=blend(src[first+x0],src[first+x1],u-x0);
   int b=blend(src[second+x0],src[second+x1],u-x0);
   out[y*w+x]=blend(a,b,v-y0);
  }
  return out;
 }
 private static int blend(int a,int b,double t){
  int color=0xff000000;
  for(int shift=0;shift<=16;shift+=8){
   int first=(a>>shift)&255,second=(b>>shift)&255;
   color|=(int)Math.round(first+(second-first)*t)<<shift;
  }
  return color;
 }
 static float scale(int screenWidth,int screenHeight){
  return Math.min(4f,Math.min(screenWidth,screenHeight)/342f);
 }
}
