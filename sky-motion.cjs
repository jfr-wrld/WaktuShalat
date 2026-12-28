const sharp=require('sharp');
const w=504,h=240;
const bell=x=>Math.exp(-x*x);
async function layer(index) {
 const data=Buffer.alloc(w*h*4);
 for(let y=0;y<h;y++)for(let x=0;x<w;x++){
  const u=x/w,v=y/h,k=(x+y*w)*4;
  const halo=.34*bell((u-.5)/.145)*bell((v-.52)/.31);
  let mist=0;
  for(let j=0;j<2;j++){
   const t=index*1.72+3.1*j;
   const distance=(v-.7+.1*j+.07*Math.sin(u*9+t)+.02*Math.cos(32*u-t));
   for(let i=0;i<15;i++){
    const cx=.26+.45*j+.12*Math.sin(i*1.55+t);
    mist+=.065*bell((u-cx)/(.055+.04*Math.sin(i+t)))*bell((distance-.045*Math.cos(i*2+t))/.069);
   }
  }
  const alpha=(halo+mist)*Math.min(1,u*10,(1-u)*10,v*7,(1-v)*8);
  data[k]=255;data[k+1]=255;data[k+2]=Math.min(255,215+110*mist);data[k+3]=Math.min(168,alpha*255);
 }
 await sharp(data,{raw:{width:w,height:h,channels:4}}).png().toFile('res/drawable-nodpi/haze'+index+'.png');
}
Promise.all([0,1,2].map(layer)).catch(e=>{console.error(e);process.exitCode=1});
