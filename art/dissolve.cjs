// Render a short, non-repeating overlay. The underlying sky keeps its own loop.
const fs=require('fs'),sharp=require('sharp');
const dir='res/drawable-nodpi/';
function int(n,size){let b=Buffer.alloc(size);b.writeUIntLE(n,0,size);return b}
function chunk(id,b){return Buffer.concat([Buffer.from(id),int(b.length,4),b,Buffer.alloc(b.length%2)])}
async function render(index){
 const {data,info}=await sharp(dir+'movie'+index+'.webp',{page:96,pages:39}).ensureAlpha().raw().toBuffer({resolveWithObject:true});
 const w=info.width,h=info.pageHeight,size=w*h*4;
 const frames=[Buffer.from('WEBP'),chunk('VP8X',Buffer.concat([int(18,4),int(w-1,3),int(h-1,3)])),chunk('ANIM',Buffer.from([0,0,0,0,1,0]))];
 for(let f=0;f<39;f++){
  const pixels=data.subarray(f*size,(f+1)*size);
  const alpha=(1+Math.cos(Math.PI*f/38))/2;
  for(let i=3;i<pixels.length;i+=4)pixels[i]=Math.round(pixels[i]*alpha);
  const encoded=await sharp(pixels,{raw:{width:w,height:h,channels:4}}).webp({quality:84,alphaQuality:100}).toBuffer();
  if(encoded.toString('ascii',30,34)!=='ALPH')throw Error('expected transparency');
  const ms=Math.round(1600*(f+1)/39)-Math.round(1600*f/39);
  frames.push(chunk('ANMF',Buffer.concat([Buffer.alloc(6),int(w-1,3),int(h-1,3),int(ms,3),int(2,1),encoded.subarray(30)])));
 }
 fs.writeFileSync(dir+'exit'+index+'.webp',chunk('RIFF',Buffer.concat(frames)));
 fs.writeFileSync('res/drawable/exit_sky'+index+'.xml','<animated-image xmlns:android="http://schemas.android.com/apk/res/android" android:src="@drawable/exit'+index+'" android:autoStart="true" android:repeatCount="0"/>\n');
}
(async()=>{for(let i=0;i<5;i++)await render(i)})().catch(e=>{console.error(e);process.exit(1)})
