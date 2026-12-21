const fs=require('fs'),z=require('zlib')
let a=[]
function int(i){a.push(0,0,0,i)}
function str(s){a.push(0,s.length,...Buffer.from(s))}
function tag(t,n){a.push(t);str(n)}
function list(n,t,l){tag(9,n);a.push(t);int(l)}
tag(10,'');tag(3,'DataVersion');a.push(0,0,13,138)
list('size',3,3);[28,16,22].forEach(int)
list('palette',10,1);tag(8,'Name');str('minecraft:air');a.push(0)
list('blocks',10,1);list('pos',3,3);[0,0,0].forEach(int);tag(3,'state');int(0);a.push(0)
list('entities',10,0);a.push(0)
let dir='src/qa/resources/data/rim162d/structures/'
fs.mkdirSync(dir,{recursive:true});fs.writeFileSync(dir+'deck.nbt',z.gzipSync(Buffer.from(a)))

