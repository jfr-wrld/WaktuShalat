package id.waktu.lokal;

import java.util.Locale;

final class Village {
 static String clean(String value){
  if(value==null)return "";
  String s=value.trim();
  if(s.isEmpty()||s.matches(".*[0-9+,°].*"))return "";
  String lower=s.toLowerCase(Locale.ROOT);
  if(lower.matches("^(kec(amatan)?|kab(upaten)?|kota|provinsi|jl|jalan|rt|rw|dusun|gang|gg)\\b.*"))return "";
  return s.replaceFirst("(?i)^(desa|kelurahan|kel\\.|desa\\.)\\s+","").trim();
 }
 static String choose(String sub,String line){
  if(line!=null)for(String part:line.split(",")){
   if(part.trim().matches("(?i)^(desa|kelurahan|kel\\.|desa\\.)\\s+.*")){
    String village=clean(part);
    if(!village.isEmpty())return village;
   }
  }
  return clean(sub);
 }
}
