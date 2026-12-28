package id.waktu.lokal;
import java.time.*;
class Test {
 public static void main(String[] args){
  if(!Release.newer("v1.10","1.9")||!Release.newer("1.9.1","1.9")||Release.newer("1.9.0","1.9")||Release.newer("v1.8.3","1.9"))throw new AssertionError();
  String url="https://github.com/jfr-wrld/WaktuShalat/releases/download/v1.10/Waktu-1.10.apk";
  if(!Release.asset("v1.10","Waktu-1.10.apk",url)||Release.asset("v1.10","Waktu-1.10.apk",url.replace("github.com","example.org")))throw new AssertionError();
  for(int provider=-1;provider<=4;provider++){
   for(int selected=0;selected<=4;selected++){
    if(SizePolicy.resolve(provider,selected,342,258)!=selected)throw new AssertionError();
    if(SizePolicy.resolve(provider,selected,164,164)!=SizePolicy.MINI)throw new AssertionError();
   }
   if(provider>=0&&SizePolicy.resolve(provider,-1,0,0)!=provider)throw new AssertionError();
  }
  if(SizePolicy.resolve(0,1,342,64)!=1||SizePolicy.resolve(1,0,342,64)!=0)throw new AssertionError();
  if(SizePolicy.resolve(1,2,342,64)!=1||SizePolicy.resolve(1,2,342,144)!=2)throw new AssertionError();
  for(int from=0;from<5;from++){
   int to=(from+1)%5;
   PhaseChange step=new PhaseChange(from,to,from,to==0?-1:to,true);
   if(!step.swap||!step.fade||step.outgoing!=from)throw new AssertionError();
   PhaseChange repeat=new PhaseChange(to,to,step.highlight,step.highlight,true);
   if(repeat.swap||repeat.fade||repeat.outgoing!=-1)throw new AssertionError();
  }
  PhaseChange midnight=new PhaseChange(0,0,-1,0,true);
  if(midnight.swap||!midnight.fade)throw new AssertionError();
  if(new PhaseChange(-1,1,-1,1,true).swap)throw new AssertionError();
  if(new PhaseChange(2,3,2,3,false).swap)throw new AssertionError();
  for(int height:new int[]{0,90,110,168,240}){
   if(SizePolicy.fit(SizePolicy.MINI,height)!=SizePolicy.MINI)throw new AssertionError();
  }
  if(SizePolicy.height(SizePolicy.MINI)!=164)throw new AssertionError();
  for(int i=0;i<4;i++){
   if(SizePolicy.fit(i,270)!=i || SizePolicy.fit(i,0)!=i)throw new AssertionError();
   if(SizePolicy.fit(i,56)!=(i==1?1:0))throw new AssertionError();
   if(SizePolicy.fit(i,136)!=Math.min(i,2))throw new AssertionError();
  }
  if(SizePolicy.fit(-1,200)!=SizePolicy.MEDIUM)throw new AssertionError();
  if(WallpaperPolicy.decide(false,true,false,4,2,true)!=WallpaperPolicy.Action.OFF)throw new AssertionError();
  if(WallpaperPolicy.decide(true,false,false,4,4,true)!=WallpaperPolicy.Action.DENIED)throw new AssertionError();
  if(WallpaperPolicy.decide(true,true,true,4,2,true)!=WallpaperPolicy.Action.UNAVAILABLE)throw new AssertionError();
  if(WallpaperPolicy.decide(true,true,false,4,4,true)!=WallpaperPolicy.Action.CACHED)throw new AssertionError();
  if(WallpaperPolicy.decide(true,true,false,5,4,true)!=WallpaperPolicy.Action.READ)throw new AssertionError();
  if(WallpaperPolicy.decide(true,true,false,4,4,false)!=WallpaperPolicy.Action.READ)throw new AssertionError();
  if(WallpaperPolicy.decide(true,true,false,0,0,true)!=WallpaperPolicy.Action.READ)throw new AssertionError();
  if(!Village.choose("Kecamatan X","Jl. A, Desa Sukamaju, Kec. Y").equals("Sukamaju"))throw new AssertionError();
  if(!Village.choose("Kel. Menteng",null).equals("Menteng"))throw new AssertionError();
  if(!Village.choose("-6.123, 106.444",null).isEmpty())throw new AssertionError();
  if(!Village.choose("Kecamatan Cibiru",null).isEmpty())throw new AssertionError();
  int[] pixels=new int[171*360];
  java.util.Arrays.fill(pixels,0xffffffff);
  pixels[171*10+10]=0xff000000;
  int[] blur=Frost.blur(pixels,171,360);
  if(blur[1720]==0xff000000||blur[1721]==0xffffffff)throw new AssertionError();
  int[] strip=Frost.texture(blur,171,0,309,171,51,12);
  if(strip[0]!=0xffffffff||strip[171*20+90]!=0xffffffff)throw new AssertionError();
  for(int[] area:new int[][]{{43,276,84,84,15},{87,225,84,81,15},{0,326,171,34,10},{0,309,171,51,12}}){
   int[] tile=Frost.texture(blur,171,area[0],area[1],area[2],area[3],area[4]);
   for(int pixel:tile)if(pixel!=0xffffffff)throw new AssertionError("Transparent texture edge");
  }
  for(int width:new int[]{480,720,1080,1440}){
   float scale=Frost.scale(width,width*2);
   if(Math.round(342*scale)>width||Math.round(168*scale)<width*.45)throw new AssertionError();
  }
  LocalDate day=LocalDate.of(2026,3,20);
  ZoneId zone=ZoneId.of("Asia/Jakarta");
  int[] a=Solar.times(day,zone,-6.2,106.8);
  if(a[1]<716||a[1]>730||a[0]<260||a[0]>310)throw new AssertionError(java.util.Arrays.toString(a));
  for(int j=0;j<366;j++){
   int[] b=Solar.times(day.plusDays(j),zone,-6.2,106.8);
   if(Solar.next(b,0)!=0||Solar.next(b,1439)!=5)throw new AssertionError();
   for(int i=0;i<5;i++){
    if(Solar.tick(b,b[i]-1)!=b[i]||Solar.tick(b,b[i])!=(i<4?b[i+1]:1440))throw new AssertionError();
    if(Solar.next(b,b[i]-1)!=i||Solar.next(b,b[i])!=i+1)throw new AssertionError();
   }
   for(int i=1;i<5;i++)if(b[i]<=b[i-1])throw new AssertionError();
  }
  if(Solar.times(day,zone,-6.2,111.8)[1]!=a[1]-20)throw new AssertionError();
 }
}
