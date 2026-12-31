const fs=require('fs'),z=require('zlib'),path=require('path');
const base='src/main/resources/',a=base+'assets/poop/',data=base+'data/poop/';
function write(p,v){fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,typeof v=='object'&&!Buffer.isBuffer(v)?JSON.stringify(v,null,2):v)}
function word(n){let b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
function chunk(t,b){let m=Buffer.concat([Buffer.from(t),b]);return Buffer.concat([word(b.length),m,word(z.crc32(m))])}
const pal=['00000000','311b12ff','422515ff','55301bff','673b20ff','794924ff','8d572dff','a56b37ff','bd864bff','323029ff','64644cff','ebe1baff','8db43aff','486529ff'];
function png(name,n,fn){
 let bytes=[];for(let y=0;y<n;y++){bytes.push(0);for(let x=0;x<n;x++)bytes.push(...Buffer.from(pal[fn(x,y)],'hex'))}
 let b=Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([word(n),word(n),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(Buffer.from(bytes))),chunk('IEND',Buffer.alloc(0))]);
 write(a+'textures/'+name+'.png',b);return b
}
let seed=714;function noise(){seed=(seed*16807)%2147483647;return seed%3-1}
for(let [name,id] of [['屎','log'],['一坨','poop']]){
 let d=JSON.parse(fs.readFileSync('models/'+name+'.bbmodel')),n=d.resolution.width;
 let vs=[],uvs=[],grid=Array.from({length:n},()=>Array(n).fill(0));
 for(let e of d.elements){
 let corners=Array.from({length:8},(_,i)=>{
 let p=e.origin.map((o,j)=>(i>>j&1?e.to:e.from)[j]-o);
 e.rotation.forEach((r,j)=>{let u=(j+1)%3,v=(j+2)%3,s=Math.sin(r*Math.PI/180),c=Math.cos(r*Math.PI/180);[p[u],p[v]]=[p[u]*c-p[v]*s,p[u]*s+p[v]*c]});
 return p.map((x,j)=>x+e.origin[j])});
 for(let [side,indices] of Object.entries({south:[6,4,5,7],north:[3,1,0,2],east:[7,5,1,3],west:[2,0,4,6],up:[2,6,7,3],down:[4,0,1,5]})){

 let [u,v,U,V]=e.faces[side].uv;
 let h=indices.reduce((s,i)=>s+corners[i][1]/4,0);
 let tone=4;
 let [p,q,r]=indices.map(i=>corners[i]),ny=((q[2]-p[2])*(r[0]-p[0])-(q[0]-p[0])*(r[2]-p[2]))/Math.hypot(...p.map((x,i)=>x-q[i]))/Math.hypot(...q.map((x,i)=>x-r[i]));
 tone+=Math.round(ny*2)+(h>4?1:0);
 for(let y=Math.min(v,V);y<Math.max(v,V);y++)for(let x=Math.min(u,U);x<Math.max(u,U);x++)
 grid[y][x]=Math.min(8,Math.max(1,tone+noise()+(y===Math.min(v,V)&&ny>-.4?1:0)));
 vs.push(...indices.map(i=>corners[i]));uvs.push([u,v],[u,V],[U,V],[U,v])
 }}
 let b=png('item/'+id,n,(x,y)=>grid[y][x]);Object.assign(d.textures[0],{name:id+'.png',path:'',relative_path:'',source:'data:image/png;base64,'+b.toString('base64'),internal:true});write('models/'+name+'.bbmodel',d);write('models/'+id+'.png',b);
 let low=[0,1,2].map(j=>Math.min(...vs.map(p=>p[j]))),high=low.map((_,j)=>Math.max(...vs.map(p=>p[j])));
 console.log(id,low,high);
 let obj='mtllib '+id+'.mtl\nusemtl skin\n';
 for(let p of vs)obj+='v '+p.map((x,j)=>((x-(j===1?low[j]:(high[j]+low[j])/2))/16+(j===1?0:.5)).toFixed(7)).join(' ')+'\n';
 for(let p of uvs)obj+='vt '+p.map(x=>x/n).join(' ')+'\n';
 for(let i=1;i<=vs.length;i+=4)obj+='f '+[i,i+1,i+2,i+3].map(x=>x+'/'+x).join(' ')+'\n';
 write(a+'models/item/'+id+'.obj',obj);write(a+'models/item/'+id+'.mtl','newmtl skin\nKd 1 1 1\nmap_Kd poop:item/'+id+'\n');
 write(a+'models/item/'+id+'.json',{parent:'minecraft:block/block',loader:'forge:obj',model:'poop:models/item/'+id+'.obj',flip_v:false,automatic_culling:false,textures:{particle:'poop:item/'+id},display:{firstperson_righthand:{rotation:[0,45,0],translation:[-.6,5.5,0],scale:[.54,.54,.54]},firstperson_lefthand:{rotation:[0,225,0],translation:[-.6,5.5,0],scale:[.54,.54,.54]},fixed:{scale:[1,1,1]},gui:{rotation:[30,225,0],translation:[0,id==='log'?3:2,0],scale:[.93,.93,.93]},ground:{translation:[0,3,0],scale:[.65,.65,.65]}},overrides:id==='poop'?[{predicate:{custom_model_data:1},model:'poop:item/log'}]:undefined})
}
png('item/ball',16,(x,y)=>{let r=Math.hypot(x-7.5,y-7.5);return r>6?0:r>5?1:Math.min(8,Math.max(2,8-Math.floor(Math.hypot(x-6,y-5)*.8)+noise()))});
png('block/side',16,(x,y)=>y===0||y===15?9:y===1||y===14?10:y>=5&&y<=10?(['0000000','0001000','0011100','0111110','0001000','0000000'][y-5][x-5]==='1'?13:11):x%4===0?2:5+noise());
png('block/top',16,(x,y)=>{let r=Math.max(Math.abs(x-7.5),Math.abs(y-7.5));return r>7?9:r<2?12:r<3?9:5+noise()});
write(a+'models/item/ball.json',{parent:'item/generated',textures:{layer0:'poop:item/ball'}});
write(a+'models/block/biogas.json',{parent:'block/cube_bottom_top',textures:{top:'poop:block/top',bottom:'poop:block/top',side:'poop:block/side'}});
write(a+'models/item/biogas.json',{parent:'poop:block/biogas'});
write(a+'blockstates/biogas.json',{variants:{'':{model:'poop:block/biogas'}}});
let P={item:'poop:poop'};
write(data+'recipes/biogas.json',{type:'minecraft:crafting_shaped',pattern:['PPP','PTP','PPP'],key:{P,T:{item:'minecraft:tnt'}},result:{item:'poop:biogas'}});
write(data+'recipes/ball.json',{type:'minecraft:crafting_shapeless',ingredients:[P],result:{item:'poop:ball',count:4}});
write(data+'loot_tables/blocks/biogas.json',{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:'poop:biogas'}]}]});
for(let [lang,p,b,t] of [['zh_cn','屎','粪球','沼气炸弹'],['en_us','Poop','Dung Ball','Biogas Bomb']])write(a+'lang/'+lang+'.json',{'block.poop.heap':lang==='zh_cn'?'屎堆':'Dung Heap','item.poop.poop':p,'item.poop.ball':b,'block.poop.biogas':t,'entity.poop.pile':p,'entity.poop.ball':b,'entity.poop.biogas':t});
write(base+'pack.mcmeta',{pack:{pack_format:15,description:'Poop?!'}});



png('block/heap',16,(x,y)=>Math.max(1,Math.min(8,4+noise()+Math.round(Math.sin(x*1.2+y*.7)+Math.cos(y*1.6-x*.4)))));
write(a+'models/block/heap.json',{parent:'block/cube_all',textures:{all:'poop:block/heap'}});
write(a+'models/item/heap.json',{parent:'poop:block/heap'});
write(a+'blockstates/heap.json',{variants:{'':{model:'poop:block/heap'}}});
write(data+'recipes/heap.json',{type:'minecraft:crafting_shaped',pattern:['PPP','PPP','PPP'],key:{P},result:{item:'poop:heap'}});
write(data+'loot_tables/blocks/heap.json',{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:'poop:heap'}],conditions:[{condition:'minecraft:survives_explosion'}]}]});
write(base+'data/minecraft/tags/blocks/mineable/shovel.json',{replace:false,values:['poop:heap']});
