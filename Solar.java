package id.waktu.lokal;
import java.time.*;
import static java.lang.Math.*;
final class Solar {
 static int next(int[] times,int minute){
  int index=0;
  while(index<times.length&&minute>=times[index])index++;
  return index;
 }
 static int tick(int[] times,int minute){
  int index=next(times,minute);
  return index==times.length?1440:times[index];
 }
 static double angle(double altitude,double lat,double dec){
  return 4*toDegrees(acos((sin(toRadians(altitude))-sin(lat)*sin(dec))/(cos(lat)*cos(dec))));
 }
 static int[] times(LocalDate day,ZoneId zone,double latitude,double longitude){
  double g=2*PI*(day.getDayOfYear()-1)/day.lengthOfYear();
  double eq=229.18*(.000075+.001868*cos(g)-.032077*sin(g)-.014615*cos(2*g)-.040849*sin(2*g));
  double d=.006918-.399912*cos(g)+.070257*sin(g)-.006758*cos(2*g)+.000907*sin(2*g)-.002697*cos(3*g)+.00148*sin(3*g);
  double lat=toRadians(latitude);
  double noon=720-4*longitude-eq+day.atTime(12,0).atZone(zone).getOffset().getTotalSeconds()/60.;
  double asr=toDegrees(atan(1/(1+tan(abs(lat-d)))));
  double[] offsets={-angle(-20,lat,d),0,angle(asr,lat,d),angle(-.833,lat,d),angle(-18,lat,d)};
  int[] result=new int[5];
  for(int i=0;i<5;i++){
   if(!Double.isFinite(offsets[i]))return null;
   result[i]=(int)ceil(noon+offsets[i])+2;
   if(result[i]<0||result[i]>=1440)return null;
  }
  return result;
 }
}
