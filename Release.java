package id.waktu.lokal;
final class Release {
 static final String REPO="jfr-wrld/WaktuShalat";
 static final String API="https://api.github.com/repos/"+REPO+"/releases/latest";
 static String version(String tag){
  if(!tag.matches("v?[0-9]{1,6}(\\.[0-9]{1,6}){1,2}"))throw new IllegalArgumentException();
  return tag.replace("v","");
 }
 static boolean newer(String tag,String installed){
  String[] a=version(tag).split("\\."), b=version(installed).split("\\.");
  for(int i=0;i<3;i++){
   int x=i<a.length?Integer.parseInt(a[i]):0,y=i<b.length?Integer.parseInt(b[i]):0;
   if(x!=y)return x>y;
  }
  return false;
 }
 static boolean asset(String tag,String name,String url){
  return (name.equals("Waktu-"+version(tag)+".apk")||name.equals("Waktu.apk"))
    && url.equals("https://github.com/"+REPO+"/releases/download/"+tag+"/"+name);
 }
}
