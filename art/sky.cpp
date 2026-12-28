#include <cmath>
#include <cstdio>
#include <algorithm>
#include <cstdlib>
using namespace std;
using F=float;
constexpr int W=1200,H=768,S=360,T=344,N=5;
int X[]={30,420,810,225,615},Y[]={26,26,26,398,398};
constexpr F pi=3.14159265f;
F sat(F x){return clamp(x,0.f,1.f);}
F smooth(F a,F b,F x){x=sat((x-a)/(b-a));return x*x*(3-2*x);}
F g(F x){return expf(-x*x);}
struct C{F r,g,b;
 C operator+(C a)const{return {r+a.r,g+a.g,b+a.b};}
 C operator*(F a)const{return {r*a,g*a,b*a};}
};
C white{255,255,255};
C mix(C a,C b,F t){return a*(1-t)+b*t;}
F rnd(int x,int y){unsigned n=unsigned(x)*34571u+unsigned(y)*3214769u;n=(n^(n>>16))*0x7feb352du;n=(n^(n>>15))*0x846ca68bu;return ((n^(n>>16))&65535)/65535.f;}
F noise(F x,F y,int p){
 int a=floorf(x),b=floorf(y);F sx=smooth(0,1,x-a),sy=smooth(0,1,y-b);
 int l=(a%p+p)%p,r=(l+1)%p;
 return (rnd(l,b)*(1-sx)+rnd(r,b)*sx)*(1-sy)+(rnd(l,b+1)*(1-sx)+rnd(r,b+1)*sx)*sy;
}
F fbm(F x,F y,int p){
 F v=0,k=.51;
 for(int j=0;j<7;j++){v+=k*noise(x,y,p);x*=2;y*=2;p*=2;k*=.51;}
 return v;
}
constexpr int rows=216;
unsigned char sky[rows][S][4];
int selected;
F dist(F x,F y){
 F a=fabsf(x-S*.5f)-114,b=fabsf(y-T*.5f)-106;
 return 66-(sqrtf(max(a,0.f)*max(a,0.f)+max(b,0.f)*max(b,0.f))+min(max(a,b),0.f));
}
struct Fog{F alpha,light;};
Fog clouds[N][230][512];
void init(){
 int n=selected;
 for(int y=0;y<230;y++)for(int x=0;x<512;x++){
  F u=x/512.f,v=y/344.f;
  F h=fbm(u*5,11+n*9+v*6,5);
  F f=fbm(9*u+h*.34f,19+n*13+v*17+h*.62f,9);
  F depth=(v-(n==0?.414f:n==3?.425f:n==4?.49f:.444f))+(h-.52f)*.41f+(f-.5f)*.145f;
  if(n==3)depth+=.036f*sinf(48*v+u*4*pi);
  if(n==1)depth+=.058f;
  F a=smooth(-.02,.016,depth);
  F lit=clamp(.36f+.48f*g(depth/.048f)+.64f*(f-.5f),0.f,1.f);
  clouds[n][y][x]={a,lit};
 }
}
C stars[230][S];
void night(F t){
 __builtin_memset(stars,0,sizeof stars);
 for(int i=0;i<82;i++){
  int cx=14+int(330*rnd(i,232)),cy=9+int(147*rnd(i,678));
  F a=.1+.9*powf(.5f+.5f*cosf(t*2*pi*(2+i%5)+i*1.2f),3.f);
  for(int y=max(cy-8,0);y<=cy+8;y++)for(int x=cx-8;x<=cx+8;x++){
   F u=x-cx,v=y-cy;
   F z=g(u/1.3f)*g(v/1.3f)+.35f*g(u/3)*g(v/3);
   if(i%5==0)z+=g(u/5)*g(v/.66f)+g(v/6)*g(u/.67f);
   stars[y][x]=stars[y][x]+C{219,228,255}*(z*a);
  }
 }
 F k=(t-.39f)*9;
 if(k>0&&k<1)for(int y=0;y<155;y++)for(int x=0;x<S;x++){
  F d=x-(324-k*178);
  if(d>=0&&d<83)stars[y][x]=stars[y][x]+white*(g((y-25-(324-x)*.42f)/1.25f)*expf(-d/31)*sinf(k*pi));
 }
}
void frame(F t){
 if(selected==4)night(t);
 F angle=t*2*pi,rise=smooth(0,.83,t),fade=smooth(.83,1,t);
 F sunx[]={165+rise*35,206+14*sinf(angle),184+46*sinf(angle),162+rise*38,178+8*sinf(angle)};
 F suny[]={153-81*rise,68+8*cosf(angle),78+11*cosf(angle),81+89*rise,83+5*cosf(angle)};
 C high[]={{82,65,139},{22,119,202},{57,110,164},{119,49,114},{10,15,49}};
 C low[]={{255,161,127},{173,226,250},{255,166,93},{255,101,43},{63,65,126}};
 C shade[]={{106,83,135},{120,164,202},{99,86,93},{100,44,71},{39,52,84}};
 C lit[]={{255,193,175},{255,255,255},{255,217,165},{255,156,79},{150,149,195}};
 int n=selected;
 for(int y=0;y<rows;y++)for(int x=0;x<S;x++){
   F d=dist(x+.5f,y+.5f);
   F alphaSky=smooth(0,20,d)*smooth(.62,.405,y/344.f);
   F v=y/344.f;
   F dx=x-sunx[n],dy=y-suny[n],r=sqrtf(dx*dx+dy*dy);
   F daylight=n==0?rise*(1-fade):n==3?1-rise*(1-fade):1;
   C s=mix(high[n],low[n],smooth(.01f,.45f,v));
   if(n==0)s=mix(s,C{255,217,156},.28f*daylight);
   if(n==3)s=s*(.61f+.39f*daylight);
   if(n==4){
    s=s+stars[y][x]+C{108,133,197}*(.68f*g(r/58)+.29f*g(r/96));
    F cut=sqrtf((dx-16)*(dx-16)+(dy+14)*(dy+14));
    F mask=smooth(42,40,r)*smooth(34,36,cut);
    s=mix(s,C{255,253,227},mask);
    s=s+C{255,241,200}*(.28f*g((r-41)/5)*smooth(34,40,cut));
   }else{
    F rad=n==0?25:n==1?29:n==2?35:32;
    F beam=1;
    if(n==2||n==1){
     F a=atan2f(dy,dx);
     beam+=.32f*powf(.5f+.5f*sinf(13*a+angle*2+1.4f*sinf(4*a)),3)*smooth(rad,80,r);
    }
    C glow=n==1?C{111,125,112}:C{209,135,61};
    s=s+glow*((.47f*g(r/90)+.65f*g(r/(rad*1.36f)))*beam*(n==0||n==3?.36f+daylight*.64f:1));
    s=mix(s,n==1?white:C{255,251,186},smooth(rad+1,rad-1,r));
   }
   F speed=n==1?2.f:n==2?-1.f:1.f;
   F pos=x+1024.f+512.f*speed*t;
   auto a=clouds[n][y][int(pos)%512],b=clouds[n][y][(int(pos)+1)%512];F w=pos-floorf(pos);
   F alpha=a.alpha*(1-w)+b.alpha*w,L=a.light*(1-w)+b.light*w;
   C cloud=mix(shade[n],lit[n],L);
   if(n!=4)cloud=cloud+C{85,62,29}*(g(r/74)*daylight);
   if(n==3)cloud=cloud*(.67f+.33f*daylight);
   s=mix(s,cloud,alpha*(n==4?.64f:.96f));
   if((n==0||n==3)&&fade>0){
    F rx=x-(n==0?165:162),ry=y-(n==0?153:81);
    F rr=sqrtf(rx*rx+ry*ry);
    C reset=mix(high[n],low[n],smooth(.01,.45,v));
    reset=reset+C{209,135,61}*((.47f*g(rr/90)+.65f*g(rr/((n==0?25:32)*1.36f)))*(n==0?.36f:1.f));
    reset=mix(reset,C{255,251,186},smooth(n==0?26:33,n==0?24:31,rr));
    s=mix(s,mix(reset,cloud,.96f*alpha),fade);
   }
   auto pixel=sky[y][x];
   pixel[0]=clamp(s.r,0.f,255.f);
   pixel[1]=clamp(s.g,0.f,255.f);
   pixel[2]=clamp(s.b,0.f,255.f);
   pixel[3]=255*alphaSky;
 }
 fwrite(sky,1,sizeof sky,stdout);
}
int main(int argc,char**argv){
 if(argc!=2)return 1;
 selected=atoi(argv[1]);
 if(selected<0||selected>=N)return 1;
 init();
 for(int i=0;i<288;i++)frame(i/288.f);
}
