// Use independently decodable stills for RemoteViews hosts that freeze animated WebP.
const sharp=require('sharp');
const dir='res/drawable-nodpi/';
(async()=>{
 for(let phase=0;phase<5;phase++){
  const {data,info}=await sharp(dir+'movie'+phase+'.webp',{animated:true})
    .ensureAlpha().raw().toBuffer({resolveWithObject:true});
  if(info.pages!==288||info.channels!==4)throw Error('Unexpected sky format');
  const raw={width:info.width,height:info.pageHeight,channels:4};
  const size=raw.width*raw.height*4;
  for(let i=0;i<48;i++){
   const offset=i*6*size;
   await sharp(data.subarray(offset,offset+size),{raw}).resize(200,120)
    .webp({quality:86,alphaQuality:95}).toFile(dir+'frame_'+phase+'_'+i+'.webp');
  }
 }
})().catch(error=>{console.error(error);process.exit(1)});
