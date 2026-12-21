// Optional QA movie. Record with capture.qa in a clean run-client<scene> directory.
// The sound mix uses the mod's own files and actual PlaySoundEvent times.
const fs=require('fs'),cp=require('child_process')
let [scene,logFile,out]=process.argv.slice(2)
const frames='run-client'+scene+'/screenshots/',snd='src/main/resources/assets/rim162d/sounds/'
let entries=fs.readdirSync(frames).filter(n=>/^frame-[0-9]+\.png$/.test(n)).map(n=>parseInt(n.slice(6))).sort((a,b)=>a-b)
if(entries.length<100)throw Error('not enough frames')
let a=entries[0],b=entries.at(-1),fps=40
let track=[],logs=fs.readFileSync(logFile,'utf8'),ins=[],filters=[]
for(let m of logs.matchAll(/RIM162D audio rim162d:(\w+) tick=(\d+)/g)){
 let t=(Number(m[2])*2-a)/fps
 if(t<0||t>=(b-a)/fps)continue
 let i=track.length+1,kind=m[1],gain=({drive:.36,pass:.23,launch:.65,burst:.49})[kind]
 ins.push('-i',snd+kind+'.ogg')
 // One nearby missile at a time in this capture. End the loop at the matching impact.
 let gate=''
 if(kind==='pass'){
   const hit=logs.slice(m.index+m[0].length).match(/RIM162D audio rim162d:burst tick=(\d+)/)
   const end=hit?Math.max(.05,Math.min(1,(Number(hit[1])-Number(m[2]))/20)):1
   gate='atrim=duration='+end+',afade=t=out:st='+(end-.045)+':d=0.045,'
 }
 filters.push('['+i+':a]'+gate+'volume='+gain+',adelay='+Math.round(t*1000)+':all=1[a'+i+']')
 track.push('[a'+i+']')
}
filters.push(track.join('')+'amix=inputs='+track.length+':normalize=0:duration=longest,alimiter=limit=0.70:level=false,apad[mix]')
let list=[]
for(let i=a;i<=b;i++)list.push("file '"+frames+"frame-"+entries.find(k=>k>=i)+".png'")
fs.writeFileSync('build/frames.txt',list.join('\n').replaceAll("file 'run-client","file '../run-client"))
let ff=process.env.FFMPEG||'ffmpeg'
cp.execFileSync(ff,['-y','-v','error','-f','concat','-safe','0','-r','40','-i','build/frames.txt',...ins,'-filter_complex',filters.join(';'),'-map','0:v','-map','[mix]','-c:v','libx264','-crf','16','-pix_fmt','yuv420p','-c:a','aac','-b:a','160k','-movflags','+faststart','-shortest',out])
console.log({a,b,frames:entries.length,audioCues:track.length})
