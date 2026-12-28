// Encode independent transparent frames so the launcher can composite its wallpaper beneath them.
const sharp=require('sharp'),fs=require('fs'),{spawn}=require('child_process');
const w=360,h=216,dir='res/drawable-nodpi/';
function int(n,size){let b=Buffer.alloc(size);b.writeUIntLE(n,0,size);return b}
function chunk(id,b){return Buffer.concat([Buffer.from(id),int(b.length,4),b,Buffer.alloc(b.length%2)])}
async function render(i){
 const child=spawn('out/sky',[String(i)]);
 let pending=Buffer.alloc(0),idx=0;
 const frames=[Buffer.from('WEBP'),chunk('VP8X',Buffer.concat([int(18,4),int(w-1,3),int(h-1,3)])),chunk('ANIM',Buffer.alloc(6))];
 for await(const part of child.stdout){
  pending=Buffer.concat([pending,part]);
  if(pending.length<w*h*4)continue;
  let img=await sharp(pending.subarray(0,w*h*4),{raw:{width:w,height:h,channels:4}}).webp({quality:86,alphaQuality:95,effort:2}).toBuffer();
  pending=pending.subarray(w*h*4);
  if(idx===100)fs.writeFileSync(dir+'still'+i+'.webp',img);
  if(img.toString('ascii',12,16)!=='VP8X'||img.toString('ascii',30,34)!=='ALPH')throw Error('Invalid frame');
  const ms=Math.round((idx+1)*1000/24)-Math.round(idx*1000/24);
  frames.push(chunk('ANMF',Buffer.concat([Buffer.alloc(6),int(w-1,3),int(h-1,3),int(ms,3),int(2,1),img.subarray(30)])));
  idx++;
 }
 if(idx!==288||pending.length)throw Error('Missing frames');
 const movie=chunk('RIFF',Buffer.concat(frames));
 fs.writeFileSync(dir+'movie'+i+'.webp',movie);
 const info=await sharp(movie,{animated:true}).metadata();
 console.log(i,info.pages,info.delay.reduce((a,b)=>a+b),movie.length);
}
(async()=>{for(let i=0;i<5;i++)await render(i)})().catch(e=>{console.error(e);process.exit(1)})
