package id.waktu.lokal;

final class SizePolicy {
 static final int NEXT=0, TIMES=1, MEDIUM=2, FULL=3, MINI=4;
 static int fit(int choice,int height){
  if(choice==MINI)return MINI;
  if(choice<0||choice>FULL)choice=MEDIUM;
  if(height<=0||choice<=TIMES)return choice;
  if(height<104)return NEXT;
  if(height<178 && choice==FULL)return MEDIUM;
  return choice;
 }
 static int resolve(int provider,int requested,int width,int height){
  int original=provider<0?fit(height>=178?FULL:MEDIUM,height):provider;
  if(requested<0||requested>MINI)requested=original;
  boolean narrow=width>0?width<220:original==MINI;
  int space=height>0?height:height(original);
  if(narrow)return MINI;
  if(space<104&&requested>=MEDIUM)return original==TIMES?TIMES:NEXT;
  return fit(requested,space);
 }
 static int height(int mode){
  return new int[]{64,70,144,258,164}[mode];
 }
}
