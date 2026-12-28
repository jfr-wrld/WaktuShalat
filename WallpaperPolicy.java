package id.waktu.lokal;

final class WallpaperPolicy {
 enum Action { OFF, DENIED, UNAVAILABLE, CACHED, READ }
 static Action decide(boolean enabled, boolean granted, boolean live, int id, int previous, boolean exists){
  if(!enabled)return Action.OFF;
  if(!granted)return Action.DENIED;
  if(live)return Action.UNAVAILABLE;
  if(id>0 && id==previous && exists)return Action.CACHED;
  return Action.READ;
 }
}
