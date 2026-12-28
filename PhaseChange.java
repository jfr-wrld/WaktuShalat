package id.waktu.lokal;

final class PhaseChange {
 static final int DURATION_MS=1600;
 final boolean swap;
 final int outgoing;
 final int priorHighlight;
 final int highlight;
 final boolean fade;

 PhaseChange(int previous,int current,int priorHighlight,int highlight,boolean motion){
  swap=motion && previous>=0 && current>=0 && previous!=current;
  outgoing=swap?previous:-1;
  this.priorHighlight=priorHighlight;
  this.highlight=highlight;
  fade=motion && previous>=0 && current>=0 && priorHighlight!=highlight;
 }
}
