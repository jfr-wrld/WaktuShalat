// Generate density-independent glass backgrounds for native RemoteViews.
const sharp = require("sharp");
const folder = "res/drawable-nodpi/";
const clamp = v => Math.min(1,Math.max(0,v));
const bell = v => Math.exp(-v*v);
async function glass(name,w,h,r) {
  const active=name==="lens";
  const size=4, width=w*size, height=h*size;
  const pixels=Buffer.alloc(width*height*4);
  for(let j=0;j<height;j++) for(let i=0;i<width;i++){
    const x=(i+.5)/size,y=(j+.5)/size,u=x/w,v=y/h;
    const qx=r-Math.min(x,w-x),qy=r-Math.min(y,h-y);
    const d=r-Math.hypot(Math.max(qx,0),Math.max(qy,0))-Math.min(Math.max(qx,qy),0);
    if(d<-.5/size)continue;
    const wash=bell((u+v-.7)/.26);
    const red=active?255:18+18*wash;
    const green=active?255:red+5;
    const blue=active?255:red+9;
    const alpha=active ? .19 : .36+.07*v;
    const k=4*(j*width+i);
    pixels[k]=red;pixels[k+1]=green;pixels[k+2]=blue;pixels[k+3]=255*alpha*clamp(d*size+.5);
  }
  if(!active){
    const light=Buffer.from(pixels);
    for(let i=0;i<light.length;i+=4){
      const y=Math.floor(i/4/width)/height;
      const mask=light[i+3]/(255*(.36+.07*y));
      light[i]=light[i+1]=light[i+2]=253;
      light[i+3]=255*clamp(mask)*(name==="panel"?.32+.27*y:.51+.08*y);
    }
    await sharp(light,{raw:{width,height,channels:4}}).webp({quality:96,alphaQuality:100}).toFile(folder+"light_"+name+".webp");
  }
  await sharp(pixels,{raw:{width,height,channels:4}}).webp({quality:96,alphaQuality:100}).toFile(folder+name+".webp");
}
(async()=>{
  await glass("panel",168,161,30);
  await glass("ribbon",342,67,19);
  await glass("strip",342,102,24);
  await glass("lens",65,88,17);

})();

async function glyph(i,light) {
 const fs=require("fs");
 const source=fs.readFileSync("res/drawable/icon"+i+".xml","utf8");
 const colors=light?[["#ac76cc","#653f86"],["#ffc23f","#c87900"],["#ffcc67","#db7f08"],["#ff9a47","#c85116"],["#665f8b","#292939"]][i]:[["#ffe0fb","#cfabff"],["#fff5a6","#ffc13c"],["#ffcc67","#ed8d14"],["#ffad57","#e5671b"],["#ffffff","#dce1ff"]][i];
 const defs='<linearGradient id="sun" x2="0" y2="1"><stop stop-color="'+colors[0]+'"/><stop offset="1" stop-color="'+colors[1]+'"/></linearGradient><linearGradient id="cloud" x2="0" y2="1"><stop stop-color="#ffffff"/><stop offset=".5" stop-color="#f3ffff"/><stop offset="1" stop-color="#79acce"/></linearGradient><radialGradient id="light"><stop stop-color="'+colors[1]+'" stop-opacity=".18"/><stop offset="1" stop-color="'+colors[1]+'" stop-opacity="0"/></radialGradient>';
 const paths=[...source.matchAll(/android:pathData="([^"]+)"/g)].map(([_,d],n)=>{
   if(i===2 && n===0)d=d.split(' M15,26')[0];
   return '<path fill="url(#'+(i===2 && n===2?"cloud":"sun")+')" d="'+d+'"/>';
 }).join("");
 const svg='<svg xmlns="http://www.w3.org/2000/svg" width="144" height="144" viewBox="-1 -1 34 34">'+defs+'<circle cx="16" cy="16" r="17" fill="url(#light)"/>'+paths+'</svg>';
 await sharp(Buffer.from(svg)).png().toFile(folder+(light?"light_":"")+"glyph"+i+".png");
}
for(let i=0;i<5;i++){glyph(i,false);glyph(i,true);}
