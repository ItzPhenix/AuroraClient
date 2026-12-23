const acorn=require('acorn'),walk=require('acorn-walk'),fs=require('fs');
const R=require('path').join(__dirname,'..')+'/',Tx=require(R+'renderer/i18n.js'),D=require(R+'renderer/lang-en.js');
const files=['main.js','renderer/app.js','renderer/eventpacks/advent/pack.js','renderer/calendar.js', 'renderer/cloud.js', 'renderer/servers.js', 'renderer/moddetail.js', 'renderer/outfits.js', 'renderer/consolesheet.js', 'renderer/palette.js', 'renderer/shortcuts.js', 'renderer/custombg.js', 'renderer/homegrid.js', 'renderer/profiles.js', 'renderer/timemachine.js', 'renderer/modfinder.js', 'renderer/worldinfo.js', 'renderer/sizing.js', 'src/core/background.js', 'renderer/shotedit.js',...fs.readdirSync(R+'src/core').map(f=>'src/core/'+f)];
const used=new Set(),miss=[];
for(const f of files){const src=fs.readFileSync(R+f,'utf8');const ast=acorn.parse(src,{ecmaVersion:'latest'});const seen=new Set();
 const add=(x)=>{const k=Tx.keyOf(x).key;if(D[k]!==undefined||D[k]===''){used.add(k);return;}if(/\p{L}{2}/u.test(k.replace(/\{\d+\}/g,''))&&!seen.has(k)&&(/[äöüß„…]/i.test(k)||/[A-Z]/.test(k)&&!/^[A-Z_\d]+$/.test(k)||/ /.test(k))&&!/^[-#.\[:\/(]|;$|^[a-z]+[A-Z]|\(|=/.test(k)){seen.add(k);miss.push(f+'| '+k);}};
 const h=(s)=>{const k=Tx.keyOf(s).key;if(D[k]){used.add(k);return;}s.replace(Tx.TOKEN,(_,tag,t)=>{if(tag)tag.replace(Tx.ATTR,(_m,a,v)=>add(v));else add(t);return'';});};
 walk.full(ast,n=>{if(n.type==='Literal'&&typeof n.value==='string')h(n.value);if(n.type==='TemplateLiteral')h(n.quasis.map((q,i)=>(i?'\x01'+(i-1)+'\x02':'')+q.value.cooked).join(''));});}
console.log(miss.join('\n'));console.log('UNUSED');for(const k in D)if(!used.has(k))console.log(k);
