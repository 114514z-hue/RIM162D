// Original procedural textures, game data and localizations. Run from the project directory.
const fs=require('fs'),zlib=require('zlib'),path=require('path')
const root='src/main/resources/',assets='assets/rim162d/'
function file(p,v){p=root+p;fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,Buffer.isBuffer(v)?v:JSON.stringify(v))}
function art(p,v){file(assets+p,v)}
function be(n){let b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
function chunk(id,buf){
 const b=Buffer.concat([Buffer.from(id),buf]);let c=-1
 for(let v of b){c^=v;for(let j=0;j<8;j++)c=(c>>>1)^((c&1)?0xedb88320:0)}
 return Buffer.concat([be(buf.length),b,be(~c)])
}
let seed=162
const rnd=()=>((seed=Math.imul(seed,1664525)+1013904223>>>0)/4294967296)
const clamp=n=>Math.min(255,Math.max(0,Math.round(n)))
function png(w,h,fn){
 let rows=[]
 for(let y=0;y<h;y++){let row=[0];for(let x=0;x<w;x++){
 let [color,k=0,a=255]=fn(x,y)
 for(let i=16;i>=0;i-=8)row.push(clamp(((color>>i)&255)+k))
 row.push(clamp(a))
 }rows.push(Buffer.from(row))}
 return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',Buffer.concat([be(w),be(h),Buffer.from([8,6,0,0,0])])),chunk('IDAT',zlib.deflateSync(Buffer.concat(rows))),chunk('IEND',Buffer.alloc(0))])
}
const alphabet={R:'75565',I:'72227',M:'57755',K:'55655',1:'26227',6:'44757',2:'71747',9:'75717',D:'65556',' ':'00000',A:'25755',N:'57775',G:'74457',E:'74747',S:'74717',U:'55557'}
function letters(s,x,y,w,h){
 let a=Math.floor(x/w),b=Math.floor(y/h),r=alphabet[s[Math.floor(a/4)]]
 return r&&b>=0&&b<5&&(r[b]&(4>>(a%4)))!==0
}
art('textures/entity/paint.png',png(512,512,(u,v)=>{
 const i=(v>>7)*4+(u>>7),x=u%128,y=v%128,a=Math.min(x,127-x),b=Math.min(y,127-y),d=Math.min(a,b)
 let noise=rnd()*7-3.5+Math.sin(y*.19)*1.6+1.1*Math.sin(x*.4)
 if(i===0)return [0xfcfcfa,noise*.5]
 if(i===1||i===2){
   let k=0
   if(d<5)k=-38
   if(d===5)k=0
   if(d>=6&&d<8)k=-14
   if(i===2&&d===11)k=-44
   if(i===2&&x>26&&x<102&&y>74&&y<104)k=(y%5<=1)?-95:-29
   if(i===2&&x>28&&x<100&&y>26&&y<54)k=(x<45)?-129:-61
   if((a-9)**2+(b-9)**2<=5)return [0x80888b,(a+b<18)?62:-15]
   if((a-9)**2+(b-37)**2<2||(a-37)**2+(b-9)**2<2)return [0xb2b9be]
   return [0xf7f8f7,k+noise-9*y/128]
 }
 if(i===3||i===6){
   if(d<5)return [0x212532]
   if(d<8)return [0x959899]
   if(letters(i===3?'MK 29':'RIM162D',x-11,y-24,i===3?5.6:3.85,9))return [0xf4f6e8]
   if(x>13&&x<112&&((y>83&&y<89)||(y>97&&y<101&&x<88)))return [0xcbccc4]
   return [0x353a40,noise]
 }
 if(i===4){
   if(d<6)return [0x562d23]
   if(letters('DANGER',x-7,y-16,5,6))return [0xfff9dd]
   if(y<57)return [0xae281b]
   if(x>15&&x<113&&y>67&&y<112&&y%8<4)return [0x1d2630]
   return [0xf6efdf]
 }
 return [0xfcfcfc,noise]
}))
art('textures/block/case.png',png(32,32,(x,y)=>[0xaeb4ba,rnd()*10-6]))
for(let n=0;n<4;n++){
 let waves=Array.from({length:16},()=>[rnd()*12-6,rnd()*12-6,rnd()*6.28])
 art('textures/particle/mist'+n+'.png',png(64,64,(x,y)=>{
  let u=(x-31.5)/31.5,v=(y-31.5)/31.5,d=Math.hypot(u,v),w=0
  for(let [a,b,c] of waves)w+=Math.sin(u*a*2+v*b*2+c)/16
  return [0xfbfafa,w*44+7*v,Math.max(0,1-d*d)**1.65*(218+w*252+rnd()*6)]
 }))
}
art('textures/particle/flash.png',png(64,64,(x,y)=>{
 let d=Math.hypot(x-31.5,y-31.5)/31.5
 return [0xfffaf5,0,Math.max(0,1-d)**2*410]
}))
art('particles/impact.json',{textures:['rim162d:flash']})
art('particles/smoke.json',{textures:[0,1,2,3].map(i=>'rim162d:mist'+i)})
art('blockstates/mk29.json',{variants:{'half=lower':{model:'rim162d:block/mk29'},'half=upper':{model:'rim162d:block/mk29'}}})
art('models/block/mk29.json',{textures:{particle:'rim162d:block/case'}})
art('models/item/mk29.json',{parent:'builtin/entity',textures:{particle:'rim162d:block/case'},display:{
 gui:{rotation:[21,0,0],translation:[0,-2.7,0],scale:[.191,.191,.191]},
 ground:{scale:[.13,.13,.13]},fixed:{scale:[.18,.18,.18]},
 firstperson_righthand:{rotation:[0,55,0],translation:[0,0,0],scale:[.135,.135,.135]},
 thirdperson_righthand:{rotation:[39,12,0],translation:[0,2,0],scale:[.125,.125,.125]}}})
file('data/rim162d/loot_tables/blocks/mk29.json',{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:'rim162d:mk29'}],conditions:[{condition:'minecraft:survives_explosion'}]}]})
for(let t of ['mineable/pickaxe','needs_iron_tool'])file('data/minecraft/tags/blocks/'+t+'.json',{replace:false,values:['rim162d:mk29']})
file('data/rim162d/tags/entity_types/protected.json',{replace:false,values:[]})
let key={}
for(let [k,v] of Object.entries({I:'iron_ingot',C:'copper_ingot',R:'redstone_block',A:'amethyst_shard',D:'dispenser'}))key[k]={item:'minecraft:'+v}
file('data/rim162d/recipes/mk29.json',{type:'minecraft:crafting_shaped',pattern:['DAD','DCD','IRI'],key,result:{item:'rim162d:mk29'}})
let sounds={}
for(let s of ['launch','pass','burst','drive'])sounds[s]={sounds:[{name:'rim162d:'+s,attenuation_distance:{launch:88,pass:43,burst:86,drive:29}[s]}]}
sounds.launch.subtitle='subtitles.rim162d.launch'
art('sounds.json',sounds)
for(let [lang,strings] of Object.entries({
 en_us:['RIM162D','RIM162D missile','Magazine','Reload','Scanner','Standby','Reloading','Obstructed','Cycling','Scanning','Traversing','Power','Online','Offline','Mode','Default','Vanilla','View only','RIM162 launch'],
 zh_cn:['RIM162D','RIM162D 导弹','弹仓','装填','雷达','待机','装填中','路径受阻','发射间隔','扫描中','转向中','电源','开启','关闭','目标','默认','原版','只读','RIM162发射']
})){
 let keys=['block.rim162d.mk29','entity.rim162d.missile',...['ammo','reload','radar','state0','state1','state2','state3','state4','state5','power','on','off','filter','default','vanilla','locked'].map(x=>'ui.rim162d.'+x),'subtitles.rim162d.launch']
 art('lang/'+lang+'.json',Object.fromEntries(keys.map((v,i)=>[v,strings[i]])))
}
