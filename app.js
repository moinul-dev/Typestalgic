'use strict';
let COLS=window.innerWidth<640?36:62;const $=id=>document.getElementById(id);
window.addEventListener('resize',()=>{COLS=window.innerWidth<640?36:62});
const store={get(k,d){try{const v=localStorage.getItem(k);return v?JSON.parse(v):d}catch(e){return d}},set(k,v){try{localStorage.setItem(k,JSON.stringify(v))}catch(e){}}};
let cellSeq=0,doc=null,seedBase=4242;
let docs=store.get('typestalgic.docs',null);
if(!docs||!docs.length){docs=[{id:Date.now(),title:'Dear reader',lines:[],events:[],updated:Date.now()}];seedDoc(docs[0]);}
let curId=store.get('typestalgic.cur',docs[0].id);
doc=docs.find(d=>d.id===curId)||docs[0];
let row=0,col=0,authentic=true,ribbon='black',shift=false,soundOn=true,volume=.7,playing=false,playTimer=null;seedBase=doc.id%100000;
function seedDoc(d){const t=['Dear reader,','', 'This machine does not erase.','In Authentic mode every strike','stays on the page — type over a','mistake, cross it out, or dab','correction fluid, then keep going.','','Press RETURN for a new line.','Listen for the bell near the','right margin.','','— Typestalgic'];d.lines=t.map(line=>[...line].map(ch=>makeCell(ch,'black')));d.events=[];}
function rng(n){let x=Math.sin(seedBase+n*127.1)*43758.5453;return x-Math.floor(x)}
function makeCell(ch,color){const n=++cellSeq;const wear=doc?Math.min(.45,(doc.events?doc.events.length:0)/4000):0;
 return{ch,color,ink:+(0.62+rng(n)*0.38-wear*rng(n+9)).toFixed(2),rot:+((rng(n+3)-.5)*3.4).toFixed(2),dy:+((rng(n+5)-.5)*2.6).toFixed(2),over:[],crossed:false,fluid:false};}
function ensureLine(r){while(doc.lines.length<=r)doc.lines.push([]);return doc.lines[r]}
function plainText(){return doc.lines.map(l=>l.map(c=>c.fluid?' ':c.ch).join('').replace(/\s+$/,'')).join('\n').replace(/\n+$/,'')}
function save(msg){doc.updated=Date.now();store.set('typestalgic.docs',docs);store.set('typestalgic.cur',doc.id);$('saveState').textContent=msg||('Saved '+new Date().toLocaleTimeString([],{hour:'2-digit',minute:'2-digit'}));refreshDocList();}
function toast(m){const t=$('toast');t.textContent=m;t.classList.add('show');clearTimeout(t._h);t._h=setTimeout(()=>t.classList.remove('show'),2600)}
/* ---------- sound (synthesised, no files) ---------- */
let AC=null,audioUnlocked=false;['pointerdown','keydown','touchstart'].forEach(ev=>window.addEventListener(ev,()=>{audioUnlocked=true},{once:true,capture:true,passive:true}));function ac(){if(!audioUnlocked)return null;if(!AC)AC=new(window.AudioContext||window.webkitAudioContext)();if(AC.state==='suspended')AC.resume();return AC}
function noiseBurst(dur,freq,gain,type){if(!soundOn)return;try{const c=ac();if(!c)return;const t=c.currentTime,buf=c.createBuffer(1,c.sampleRate*dur,c.sampleRate),d=buf.getChannelData(0);
 for(let i=0;i<d.length;i++)d[i]=(Math.random()*2-1)*Math.pow(1-i/d.length,2);
 const src=c.createBufferSource();src.buffer=buf;const f=c.createBiquadFilter();f.type=type||'bandpass';f.frequency.value=freq;f.Q.value=1.1;
 const g=c.createGain();g.gain.setValueAtTime(gain*volume,t);g.gain.exponentialRampToValueAtTime(.001,t+dur);
 src.connect(f).connect(g).connect(c.destination);src.start();}catch(e){}}
function tone(freq,dur,gain){if(!soundOn)return;try{const c=ac();if(!c)return;const t=c.currentTime,o=c.createOscillator(),g=c.createGain();o.frequency.value=freq;o.type='sine';
 g.gain.setValueAtTime(gain*volume,t);g.gain.exponentialRampToValueAtTime(.001,t+dur);o.connect(g).connect(c.destination);o.start();o.stop(t+dur);}catch(e){}}
const sndKey=()=>{noiseBurst(.07,1900+Math.random()*700,.5);tone(140+Math.random()*40,.05,.12)};
const sndSpace=()=>noiseBurst(.09,700,.4,'lowpass');
const sndBell=()=>{tone(2093,1.1,.16);tone(2637,.7,.06)};
const sndReturn=()=>{noiseBurst(.32,1100,.22,'bandpass');setTimeout(()=>noiseBurst(.06,500,.35,'lowpass'),300)};
const sndPaper=()=>noiseBurst(.45,3200,.12,'highpass');
/* ---------- rendering ---------- */
function cellHTML(c){const colr=c.color==='red'?'#a52a20':'#211a13';let inner=`<span style="opacity:${c.ink}">${c.ch===' '?'&nbsp;':esc(c.ch)}</span>`;
 c.over.forEach(o=>{inner+=`<span class="over" style="opacity:${o.ink};color:${o.color==='red'?'#a52a20':'#211a13'};transform:rotate(${o.rot}deg) translateY(${o.dy}px)">${esc(o.ch)}</span>`});
 return `<span class="ch${c.crossed?' crossed':''}${c.fluid?' fluid':''}" style="color:${colr};transform:rotate(${c.rot}deg) translateY(${c.dy}px)">${inner}</span>`}
function esc(s){return s.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')}
function render(){const wrap=$('paperLines');let html='';
 const lines=doc.lines.length?doc.lines:[[]];
 lines.forEach((line,r)=>{html+='<div class="tline">';
   line.forEach((c,i)=>{if(r===row&&i===col)html+='<span class="cursor"></span>';html+=cellHTML(c)});
   if(r===row&&col>=line.length)html+='<span class="cursor"></span>';
   html+='</div>'});
 wrap.innerHTML=html;
 const text=plainText();const words=text.trim()?text.trim().split(/\s+/).length:0;
 $('statWords').textContent=words+' words';$('statChars').textContent=text.replace(/\n/g,'').length+' characters';
 $('statLine').textContent=`Line ${row+1} · Col ${col+1}`;
 $('pageInfo').textContent='Sheet '+(docs.indexOf(doc)+1)+' of '+docs.length;
 const wear=doc.events.length;$('ribbonWear').textContent=wear>2500?'Ribbon well worn':wear>900?'Ribbon settling in':'Ribbon fresh';
 document.querySelector('.platen').style.transform=`translateX(${Math.min(col,COLS)*1.1}px)`;
 $('paper').style.transform=`translateY(${Math.max(0,row-9)*-6}px)`;
}
function refreshDocList(){const s=$('docSelect');s.innerHTML=docs.map(d=>`<option value="${d.id}"${d.id===doc.id?' selected':''}>${esc(d.title||'Untitled sheet')}</option>`).join('')}
/* ---------- typing engine ---------- */
function record(ev){if(!playing)doc.events.push({t:Date.now(),...ev})}
function typeChar(ch,fromPlay){if(col>=COLS){doReturn(fromPlay)}
 const line=ensureLine(row);const cell=makeCell(ch,ribbon);
 if(col<line.length){ // overtype: strike lands on existing letter
   const old=line[col];if(old.fluid){old.fluid=false;old.ch=ch;old.color=ribbon;old.ink=cell.ink}
   else old.over.push({ch,color:ribbon,ink:cell.ink,rot:cell.rot,dy:cell.dy});
 }else{while(line.length<col)line.push(makeCell(' ',ribbon));line.push(cell)}
 col++;record({k:'ch',ch,ribbon});
 if(ch===' ')sndSpace();else sndKey();
 strikeAnim();if(col===COLS-6){sndBell();const b=$('marginBell');b.classList.add('ring');setTimeout(()=>b.classList.remove('ring'),700)}
 render();if(!fromPlay)saveSoon();}
function doReturn(fromPlay){row++;col=0;ensureLine(row);record({k:'ret'});sndReturn();render();if(!fromPlay)saveSoon()}
function doBack(fromPlay){if(authentic){if(col>0)col--;else if(row>0){row--;col=doc.lines[row].length}noiseBurst(.05,900,.25)}
 else{const line=ensureLine(row);if(col>0){line.splice(col-1,1);col--}else if(row>0){const prev=doc.lines[row-1];col=prev.length;doc.lines[row-1]=prev.concat(line);doc.lines.splice(row,1);row--}sndSpace()}
 record({k:'back'});render();if(!fromPlay)saveSoon()}
function doCross(fromPlay){const line=ensureLine(row);const i=Math.min(col,line.length)-1;if(i>=0){line[i].crossed=!line[i].crossed;sndKey();record({k:'cross'});render();if(!fromPlay)saveSoon()}else toast('Nothing to cross out yet')}
function doFluid(fromPlay){const line=ensureLine(row);const i=Math.min(col,line.length)-1;if(i>=0){line[i].fluid=true;noiseBurst(.12,2600,.15,'highpass');record({k:'fluid'});render();if(!fromPlay)saveSoon()}else toast('Nothing to dab yet')}
let saveT=null;function saveSoon(){clearTimeout(saveT);$('saveState').textContent='Typing…';saveT=setTimeout(()=>save(),700)}
function strikeAnim(){const t=$('typebar');t.classList.remove('strike');void t.offsetWidth;t.classList.add('strike')}
/* ---------- playback ---------- */
function stopPlay(){playing=false;clearTimeout(playTimer);$('playBtn').textContent='▶ Replay'}
function replay(){if(playing){stopPlay();render();return}
 if(!doc.events.length){toast('Type something first, then replay it');return}
 const evs=doc.events.slice();const keep={lines:JSON.parse(JSON.stringify(doc.lines))};
 doc.lines=[[]];row=0;col=0;playing=true;$('playBtn').textContent='■ Stop';render();sndPaper();
 let i=0;const speed=parseFloat($('playSpeed').value);
 const step=()=>{if(!playing)return;
   if(i>=evs.length){doc.lines=keep.lines;row=doc.lines.length-1;col=doc.lines[row].length;stopPlay();render();toast('Replay finished');return}
   const ev=evs[i++];const oldRibbon=ribbon;if(ev.ribbon)ribbon=ev.ribbon;
   if(ev.k==='ch')typeChar(ev.ch,true);else if(ev.k==='ret')doReturn(true);
   else if(ev.k==='back')doBack(true);else if(ev.k==='cross')doCross(true);else if(ev.k==='fluid')doFluid(true);
   ribbon=oldRibbon;
   const next=evs[i];const gap=next?Math.min(900,Math.max(45,(next.t-ev.t)/speed)):300;
   playTimer=setTimeout(step,gap/speed>45?gap:45)};
 playTimer=setTimeout(step,350);}
/* ---------- export ---------- */
function download(name,blob){if(window.AndroidBridge&&AndroidBridge.saveFile){blob.arrayBuffer().then(buf=>{let bin='';const b=new Uint8Array(buf);for(let i=0;i<b.length;i+=32768)bin+=String.fromCharCode.apply(null,b.subarray(i,i+32768));AndroidBridge.saveFile(name,btoa(bin));toast('Saved to Downloads: '+name)});return}
 const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(a.href),4000)}
const fname=ext=>(doc.title||'typestalgic').replace(/[^\w\- ]+/g,'').trim().replace(/\s+/g,'-').toLowerCase()+'.'+ext;
function crc32(buf){let table=crc32.t;if(!table){table=crc32.t=[];for(let n=0;n<256;n++){let c=n;for(let k=0;k<8;k++)c=c&1?0xEDB88320^(c>>>1):c>>>1;table[n]=c>>>0}}
 let crc=0xFFFFFFFF;for(let i=0;i<buf.length;i++)crc=table[(crc^buf[i])&255]^(crc>>>8);return (crc^0xFFFFFFFF)>>>0}
function zipStore(files){const enc=new TextEncoder();let offset=0;const parts=[],central=[];
 files.forEach(f=>{const name=enc.encode(f.name),data=typeof f.data==='string'?enc.encode(f.data):f.data,crc=crc32(data);
  const head=new DataView(new ArrayBuffer(30));head.setUint32(0,0x04034b50,true);head.setUint16(4,20,true);head.setUint32(14,crc,true);
  head.setUint32(18,data.length,true);head.setUint32(22,data.length,true);head.setUint16(26,name.length,true);
  parts.push(new Uint8Array(head.buffer),name,data);
  const cen=new DataView(new ArrayBuffer(46));cen.setUint32(0,0x02014b50,true);cen.setUint16(4,20,true);cen.setUint16(6,20,true);
  cen.setUint32(16,crc,true);cen.setUint32(20,data.length,true);cen.setUint32(24,data.length,true);cen.setUint16(28,name.length,true);
  cen.setUint32(42,offset,true);central.push(new Uint8Array(cen.buffer),name);offset+=30+name.length+data.length;});
 const cenSize=central.reduce((a,p)=>a+p.length,0);const end=new DataView(new ArrayBuffer(22));
 end.setUint32(0,0x06054b50,true);end.setUint16(8,files.length,true);end.setUint16(10,files.length,true);
 end.setUint32(12,cenSize,true);end.setUint32(16,offset,true);
 return new Blob([...parts,...central,new Uint8Array(end.buffer)],{type:'application/zip'})}
function exportDocx(){const paras=plainText().split('\n').map(l=>`<w:p><w:r><w:rPr><w:rFonts w:ascii="Courier New" w:hAnsi="Courier New"/><w:sz w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(l)||' '}</w:t></w:r></w:p>`).join('');
 const docXml=`<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>${paras}</w:body></w:document>`;
 const types=`<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>`;
 const rels=`<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>`;
 download(fname('docx'),zipStore([{name:'[Content_Types].xml',data:types},{name:'_rels/.rels',data:rels},{name:'word/document.xml',data:docXml}]));}
function exportPng(){const lines=plainText().split('\n');const c=document.createElement('canvas');c.width=1240;c.height=Math.max(700,220+lines.length*52);
 const x=c.getContext('2d');const paper=getComputedStyle(document.body).getPropertyValue('--paper')||'#f6ecd4';
 x.fillStyle=paper;x.fillRect(0,0,c.width,c.height);x.fillStyle='#211a13';x.font='44px "Special Elite",monospace';x.textAlign='center';
 x.fillText((doc.title||'UNTITLED').toUpperCase(),c.width/2,90);x.textAlign='left';x.font='34px "Special Elite",monospace';
 lines.forEach((l,i)=>x.fillText(l,110,180+i*52));
 c.toBlob(b=>download(fname('png'),b),'image/png');}
function doExport(kind){const text=plainText();
 if(kind==='txt')download(fname('txt'),new Blob([text],{type:'text/plain'}));
 else if(kind==='md')download(fname('md'),new Blob([`# ${doc.title||'Untitled'}\n\n`+text.split('\n').map(l=>l+'  ').join('\n')],{type:'text/markdown'}));
 else if(kind==='docx')exportDocx();
 else if(kind==='png')exportPng();
 else if(kind==='pdf'){toast('Choose “Save as PDF” in the print dialog');setTimeout(()=>window.print(),350)}
 if(kind!=='pdf')toast('Exported '+kind.toUpperCase());}
/* ---------- on-screen keyboard ---------- */
const ROWS=['1234567890-','QWERTYUIOP','ASDFGHJKL;','ZXCVBNM,.?'];
const SHIFTED={'1':'!','2':'@','3':'#','4':'$','5':'%','6':'^','7':'&','8':'*','9':'(','0':')','-':'_',';':':',',':'<','.':'>','?':'/'};
function buildKeys(){const kb=$('keyboard');kb.innerHTML='';
 ROWS.forEach(r=>{const rowEl=document.createElement('div');rowEl.className='krow';
  [...r].forEach(ch=>{const b=document.createElement('button');b.type='button';b.className='key';b.dataset.ch=ch;
   b.innerHTML=SHIFTED[ch]?`<small>${SHIFTED[ch]}</small>${ch}`:ch;
   b.addEventListener('pointerdown',e=>{e.preventDefault();pressKey(ch)});rowEl.appendChild(b)});
  kb.appendChild(rowEl)});}
function pressKey(ch){let out=ch;
 if(/[A-Z]/.test(ch))out=shift?ch:ch.toLowerCase();
 else if(shift&&SHIFTED[ch])out=SHIFTED[ch];
 typeChar(out);$('paper').focus({preventScroll:true});}
/* ---------- wiring ---------- */
function openDoc(d){doc=d;seedBase=doc.id%100000;row=Math.max(0,doc.lines.length-1);col=doc.lines[row]?doc.lines[row].length:0;
 $('docTitle').value=doc.title||'';refreshDocList();render();sndPaper();}
$('docSelect').addEventListener('change',e=>{const d=docs.find(x=>x.id==e.target.value);if(d){save();openDoc(d)}});
$('newDoc').addEventListener('click',()=>{save();const d={id:Date.now(),title:'Untitled sheet',lines:[[]],events:[],updated:Date.now()};docs.push(d);openDoc(d);save('New sheet ready');$('docTitle').select();});
$('dupDoc').addEventListener('click',()=>{const d=JSON.parse(JSON.stringify(doc));d.id=Date.now();d.title=(doc.title||'Untitled')+' copy';docs.push(d);openDoc(d);save('Duplicated')});
$('delDoc').addEventListener('click',()=>{if(docs.length<2){toast('Keep at least one sheet');return}
 if(!confirm('Delete “'+(doc.title||'Untitled')+'”? This cannot be undone.'))return;
 docs=docs.filter(d=>d.id!==doc.id);openDoc(docs[0]);save('Deleted')});
$('importFile').addEventListener('change',e=>{const f=e.target.files[0];if(!f)return;f.text().then(t=>{
 const d={id:Date.now(),title:f.name.replace(/\.(txt|md)$/i,''),lines:t.replace(/\r/g,'').split('\n').map(l=>[...l.slice(0,COLS)].map(ch=>makeCell(ch,'black'))),events:[],updated:Date.now()};
 docs.push(d);openDoc(d);save('Imported '+f.name)});e.target.value='';});
$('docTitle').addEventListener('input',e=>{doc.title=e.target.value;saveSoon()});
$('docTitle').addEventListener('keydown',e=>{if(e.key==='Enter'){$('paper').focus();e.preventDefault()}e.stopPropagation()});
$('modeBtn').addEventListener('click',()=>{authentic=!authentic;$('modeBtn').textContent=authentic?'Authentic':'Modern';$('modeBtn').classList.toggle('on',authentic);
 toast(authentic?'Authentic mode: no delete key':'Modern mode: delete is back');$('paper').focus({preventScroll:true})});
$('ribbonBtn').addEventListener('click',()=>{ribbon=ribbon==='black'?'red':'black';$('ribbonBtn').textContent='Ribbon: '+(ribbon==='red'?'Red':'Black');sndKey();$('paper').focus({preventScroll:true})});
$('crossBtn').addEventListener('click',()=>doCross());
$('fluidBtn').addEventListener('click',()=>doFluid());
$('playBtn').addEventListener('click',replay);
$('soundBtn').addEventListener('click',()=>{soundOn=!soundOn;$('soundBtn').classList.toggle('on',soundOn);if(soundOn)sndKey()});
$('volume').addEventListener('input',e=>volume=e.target.value/100);
$('paperSel').addEventListener('change',e=>document.body.dataset.paper=e.target.value);
$('deskSel').addEventListener('change',e=>document.body.dataset.desk=e.target.value);
$('sizeSel').addEventListener('change',e=>document.documentElement.style.setProperty('--type-size',e.target.value+'px'));
document.querySelectorAll('[data-export]').forEach(b=>b.addEventListener('click',()=>doExport(b.dataset.export)));
$('focusBtn').addEventListener('click',()=>document.body.classList.toggle('focus'));
$('shiftKey').addEventListener('click',()=>{shift=!shift;$('shiftKey').classList.toggle('on',shift);sndSpace()});
$('spaceKey').addEventListener('pointerdown',e=>{e.preventDefault();typeChar(' ')});
$('returnKey').addEventListener('click',()=>doReturn());
$('paper').addEventListener('click',()=>$('paper').focus({preventScroll:true}));
document.addEventListener('keydown',e=>{
 if(e.key==='F9'){e.preventDefault();document.body.classList.toggle('focus');return}
 if(e.key==='Escape'){document.body.classList.remove('focus');if(playing){stopPlay();render()}return}
 if((e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==='s'){e.preventDefault();save();toast('Saved on this device');return}
 if((e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==='e'){e.preventDefault();doExport('txt');return}
 if(e.ctrlKey||e.metaKey||e.altKey)return;
 if(document.activeElement===$('docTitle')||/SELECT|INPUT/.test(document.activeElement.tagName))return;
 if(playing)return;
 if(e.key==='Enter'){e.preventDefault();doReturn()}
 else if(e.key==='Backspace'){e.preventDefault();doBack()}
 else if(e.key==='Tab'){e.preventDefault();for(let i=0;i<5;i++)typeChar(' ')}
 else if(e.key.length===1){e.preventDefault();typeChar(e.key);
   const k=document.querySelector(`.key[data-ch="${e.key.toUpperCase()}"]`);if(k){k.classList.add('pressed');setTimeout(()=>k.classList.remove('pressed'),110)}}
});
buildKeys();openDoc(doc);
if('serviceWorker' in navigator&&location.protocol.startsWith('http'))navigator.serviceWorker.register('sw.js').catch(()=>{});
