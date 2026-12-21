// Original noise, resonators and short reflections. No source recordings are mixed in.
const fs=require('fs'),{execFileSync}=require('child_process')
const dir='src/main/resources/assets/rim162d/sounds/'
fs.mkdirSync(dir,{recursive:true})
const rate=44100,ta=2*Math.PI
let seed=162
let s=(f,t)=>Math.sin(ta*f*t),d=(r,t)=>t<0?0:Math.exp(-r*t)
function render(name,dur,fn,level,loop=false){
 let n=Math.round(dur*rate),samples=new Float32Array(n),peak=.001
 let sub=0,lo=0,mid=0,band=0,warm=0
 for(let i=0;i<n;i++){
  let t=i/rate,w=(seed=(Math.imul(1664525,seed)+1013904223)>>>0)/2147483648-1
  sub+=.004*(w-sub);lo+=.027*(w-lo);mid+=.16*(w-mid);band+=.46*(w-band)
  let v=fn(t,(lo-sub)*9,(mid-lo)*4,(band-mid)*3,(w-band)*2)
  if(!loop)for(let [delay,gain] of [[.042,.21],[.071,.12],[.158,.13],[.252,.083]])v+=gain*(samples[i-Math.round(delay*rate)]||0)
  v*=Math.min(1,i/310,(n-i)/(loop?44:2100))
  warm+=.50*(v-warm)
  samples[i]=warm/(1+.10*Math.abs(warm))
  peak=Math.max(Math.abs(samples[i]),peak)
 }
 for(let i=0;i<n;i++)samples[i]*=level/peak
 execFileSync(process.env.FFMPEG||'ffmpeg',['-v','error','-y','-f','f32le','-ar','44100','-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','6',dir+name+'.ogg'],{input:Buffer.from(samples.buffer)})
}
render('drive',.49,(t,l,m,b,h)=>{
  let fade=Math.min(1,t/.074,(.49-t)/.082)
  return fade*(.115*s(560+437*t,t)+.069*s(987+510*t,t)+.08*s(223+19*t,t)+.067*m+.031*b)+.09*b*d(74,t-.4)
},.39)
render('launch',1.62,(t,l,m,b,h)=>{
 let u=t-.028
 let snap=(.14*b+.035*h+.15*s(624,t))*d(98,t)
 let shock=(.41*b+.76*m+.095*h+.96*l)*d(21,u)*Math.min(1,Math.max(0,u/.012))+(.69*s(126/(1+3*u),u)+.34*s(264,u))*d(12,u)
 let clang=(.19*s(470,u)+.13*s(735,u)+.08*s(1690,u))*d(15,u)
 let rush=(.43*l+.51*m+.20*b+.034*h)*d(4.4,t-.064)
 let wash=(.25*l+.15*m+.098*b)*d(2.9,t-.21)*(1+.15*s(9,t))
 return snap+shock+clang+rush+wash
},.57)
render('pass',1,(t,l,m,b,h)=>(.21*l+.19*m+.17*b+.048*h)*(.92+.08*s(7,t))+.022*s(592,t)+.012*s(1034,t),.47,true)
render('burst',2.13,(t,l,m,b,h)=>{
 let v=(.14*h+.44*b)*d(46,t)+.99*s(123/(1+4*t),t)*d(8,t)
 for(let a of [0,.036,.112,.239,.403,.74])v+=((.81*l+.34*m)*d(5,t-a)+.04*h*d(27,t-a))*d(3,a)
 return v+.25*l*d(2.34,t)
},.57)
