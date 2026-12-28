const fs=require('fs'),sharp=require('sharp')
const dir='res/drawable-nodpi/'
function int(n,size){let b=Buffer.alloc(size);b.writeUIntLE(n,0,size);return b}
function chunk(id,b){return Buffer.concat([Buffer.from(id),int(b.length,4),b,Buffer.alloc(b.length%2)])}
async function build(){
 const {data,info}=await sharp(dir+'lens.webp').ensureAlpha().raw().toBuffer({resolveWithObject:true})
 const {width:w,height:h}=info
 const images=[]
 for(let frame=0;frame<24;frame++){
  const rgba=Buffer.from(data),scale=(1-Math.cos(Math.PI*frame/23))/2
  for(let k=3;k<rgba.length;k+=4)rgba[k]=Math.round(data[k]*scale)
  const img=await sharp(rgba,{raw:{width:w,height:h,channels:4}}).webp({quality:90,alphaQuality:100}).toBuffer()
  if(img.toString('ascii',30,34)!=='ALPH')throw Error('alpha channel missing')
  images.push(chunk('ANMF',Buffer.concat([Buffer.alloc(6),int(w-1,3),int(h-1,3),int(40,3),int(2,1),img.subarray(30)])))
 }
 for(const name of ['enter','leave']){
  const content=[Buffer.from('WEBP'),chunk('VP8X',Buffer.concat([int(18,4),int(w-1,3),int(h-1,3)])),chunk('ANIM',Buffer.from([0,0,0,0,1,0]))]
  content.push(...(name==='enter'?images:images.slice().reverse()))
  fs.writeFileSync(dir+'fade_'+name+'.webp',chunk('RIFF',Buffer.concat(content)))
  fs.writeFileSync('res/drawable/mark_'+name+'.xml','<animated-image xmlns:android="http://schemas.android.com/apk/res/android" android:src="@drawable/fade_'+name+'" android:autoStart="true" android:repeatCount="0"/>\n')
 }
}
build().catch(e=>{console.error(e);process.exit(1)})
