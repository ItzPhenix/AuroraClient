(function(){
'use strict';
var BASE='/auroraclient',EN=document.documentElement.lang==='en',LOC=EN?'en-US':'de-DE';
function t(de,en){return EN?en:de}
$$lang();
function $$lang(){var a=document.querySelectorAll('[data-setlang]');for(var i=0;i<a.length;i++)a[i].addEventListener('click',function(){try{localStorage.setItem('ac-lang',this.getAttribute('data-setlang'))}catch(e){}this.setAttribute('href',this.getAttribute('href').split('#')[0]+location.hash)})}
var $=function(s,r){return (r||document).querySelector(s)},$$=function(s,r){return Array.prototype.slice.call((r||document).querySelectorAll(s))};
var reduce=window.matchMedia&&matchMedia('(prefers-reduced-motion: reduce)').matches;

var tg=$('.nav-toggle'),menu=$('#nav-menu');
if(tg&&menu){tg.addEventListener('click',function(){var o=menu.classList.toggle('open');tg.setAttribute('aria-expanded',o?'true':'false');});
 menu.addEventListener('click',function(e){if(e.target.tagName==='A'){menu.classList.remove('open');tg.setAttribute('aria-expanded','false');}});}

var toc=$$('.toc a');
if(toc.length&&'IntersectionObserver' in window){
 var map={};toc.forEach(function(a){map[a.getAttribute('href').slice(1)]=a});
 var so=new IntersectionObserver(function(es){es.forEach(function(e){if(e.isIntersecting){toc.forEach(function(a){a.classList.remove('act')});var a=map[e.target.id];if(a)a.classList.add('act');}});},{rootMargin:'-20% 0px -70% 0px'});
 $$('.doc section[id]').forEach(function(s){so.observe(s)});
}

function el(t,c,x){var n=document.createElement(t);if(c)n.className=c;if(x!=null)n.textContent=x;return n}
function fmtSize(b){if(!b||isNaN(b))return t('unbekannt','unknown');var u=['B','KB','MB','GB'],i=0;b=+b;while(b>=1024&&i<3){b/=1024;i++}return b.toLocaleString(LOC,{maximumFractionDigits:i?1:0})+' '+u[i]}
function fmtDate(s){var d=new Date(s);return isNaN(d)?(s||t('unbekannt','unknown')):d.toLocaleDateString(LOC,{day:'2-digit',month:'long',year:'numeric'})}
function okFile(r){return fetch(BASE+'/downloads/'+encodeURIComponent(r.file),{method:'HEAD',cache:'no-store'}).then(function(x){return x.ok}).catch(function(){return false})}
function getReleases(){
 return fetch(BASE+'/downloads/releases.json',{cache:'no-store'}).then(function(r){if(!r.ok)throw 0;return r.json()}).then(function(j){
  var l=(j&&Array.isArray(j.releases)?j.releases:[]).filter(function(r){return r&&r.version&&r.file&&/^[\w.\-+ ]+$/.test(r.file)});
  l.sort(function(a,b){return String(b.date).localeCompare(String(a.date))});
  return Promise.all(l.map(okFile)).then(function(ok){return l.filter(function(_,i){return ok[i]})});
 }).catch(function(){return []});
}
function changelogList(r){var ul=el('ul');((EN&&r.changelog_en)||r.changelog||[]).forEach(function(c){ul.appendChild(el('li',null,String(c)))});return ul}
function detectOS(){var ua=navigator.userAgent||'',pl=((navigator.userAgentData&&navigator.userAgentData.platform)||navigator.platform||'')+' '+ua;
 if(/Android|iPhone|iPad|iPod|CrOS/i.test(pl))return 'other';
 if(/Mac/i.test(pl))return navigator.maxTouchPoints>1?'other':'mac';
 if(/Win/i.test(pl))return 'win';
 if(/Linux|X11/i.test(pl))return 'linux';
 return 'other'}
function archOf(os){var ua=navigator.userAgent||'',guess=os==='mac'?'arm64':(/aarch64|arm64|armv8/i.test(ua)?'arm64':'x64'),d=navigator.userAgentData;
 return new Promise(function(res){if(d&&d.getHighEntropyValues&&os!=='other'){d.getHighEntropyValues(['architecture']).then(function(v){res(v&&v.architecture==='arm'?'arm64':v&&v.architecture==='x86'?'x64':guess)},function(){res(guess)});setTimeout(function(){res(guess)},800)}else res(guess)})}
function assetFor(r,os,arch){
 if(os==='win')return{file:r.file,size:r.size,sha256:r.sha256,name:'Windows'};
 if(os==='mac'){var m=r.mac&&r.mac[arch];return m?{file:m.file,size:m.size,sha256:m.sha256,name:'macOS'}:null}
 if(os==='linux'){var l=r.linux,a=(l&&l.appimage&&l.appimage[arch])||(l&&l[arch]);return a?{file:a.file,size:a.size,sha256:a.sha256,name:'Linux'}:null}
 return null}
function dlButton(r,label,asset){var a=el('a','btn btn-primary');a.href=BASE+'/downloads/'+encodeURIComponent((asset||r).file);a.setAttribute('download','');a.textContent=label||('Download v'+r.version);return a}

var needs=$('#releases-latest')||$('#releases-all')||$('#changelog-releases')||$$('[data-dl-btn]').length;
var OS=detectOS();
if(needs){Promise.all([getReleases(),archOf(OS)]).then(function(res){
 var rels=res[0],arch=res[1];
 var latest=rels[0],pick=latest?assetFor(latest,OS,arch):null;
 $$('[data-dl-btn]').forEach(function(b){if(!latest)return;
  if(pick){b.textContent=t('Download für ','Download for ')+pick.name+' · v'+latest.version;b.href=BASE+'/downloads/'+encodeURIComponent(pick.file);b.setAttribute('download','')}
  else{b.textContent='Download v'+latest.version;b.href=BASE+(EN?'/en':'')+'/download/#dl-platforms';b.removeAttribute('download')}
  b.removeAttribute('aria-disabled')});
 var box=$('#releases-latest');
 if(box&&latest){
  box.textContent='';
  var card=el('div','card dl-card');var left=el('div');
  left.appendChild(el('span','muted',t('Neueste Version','Latest version')));
  var h=el('h2',null,'Aurora Client v'+latest.version);left.appendChild(h);
  var m=el('div','meta');
  [[t('Datum','Date'),fmtDate(latest.date)],[t('Datei','File'),(pick||latest).file],[t('Größe','Size'),fmtSize((pick||latest).size)]].forEach(function(p){var d=el('div');d.appendChild(el('small',null,p[0]));d.appendChild(el('span',null,p[1]));m.appendChild(d)});
  left.appendChild(m);
  var hd=el('div','meta');var hx=el('div');hx.appendChild(el('small',null,'SHA-256'));hx.appendChild(el('span','hash',(pick||latest).sha256||t('unbekannt','unknown')));hd.appendChild(hx);left.appendChild(hd);
  card.appendChild(left);
  var right=el('div');right.appendChild(dlButton(latest,pick?t('Herunterladen für ','Download for ')+pick.name:t('Herunterladen','Download'),pick));if(OS!=='other'){var oth=el('a','muted',t('Andere Plattform','Other platform'));oth.href='#dl-platforms';oth.style.display='block';oth.style.marginTop='.7rem';right.appendChild(oth)}card.appendChild(right);
  box.appendChild(card);
  if(latest.changelog&&latest.changelog.length){var c=el('div','card rel');c.appendChild(el('h3',null,t('Neu in v','New in v')+latest.version));c.appendChild(changelogList(latest));box.appendChild(c);}
 }
 var all=$('#releases-all');
 if(all&&rels.length>1){
  all.textContent='';all.appendChild(el('h2',null,t('Ältere Versionen','Older versions')));
  var w=el('div','tbl-wrap'),tbl=el('table'),th=el('thead'),tr=el('tr');
  ['Version',t('Datum','Date'),t('Größe','Size'),'SHA-256',t('Datei','File')].forEach(function(x){tr.appendChild(el('th',null,x))});th.appendChild(tr);tbl.appendChild(th);
  var tb=el('tbody');rels.slice(1).forEach(function(r){var row=el('tr');row.appendChild(el('td',null,'v'+r.version));row.appendChild(el('td',null,fmtDate(r.date)));row.appendChild(el('td',null,fmtSize(r.size)));var hh=el('td');hh.appendChild(el('span','hash',r.sha256||t('unbekannt','unknown')));row.appendChild(hh);var dd=el('td');var a=el('a',null,r.file);a.href=BASE+'/downloads/'+encodeURIComponent(r.file);a.setAttribute('download','');dd.appendChild(a);row.appendChild(dd);tb.appendChild(row)});
  tbl.appendChild(tb);w.appendChild(tbl);all.appendChild(w);
 }
 var cl=$('#changelog-releases');
 if(cl&&rels.length){cl.textContent='';rels.forEach(function(r){var c=el('div','card rel');c.appendChild(el('h3',null,'v'+r.version+' · '+fmtDate(r.date)));c.appendChild(changelogList(r));cl.appendChild(c)});}
});}
})();
(function(){
var fr=[].slice.call(document.querySelectorAll('.frame'));
if(!fr.length||!window.matchMedia||!window.requestAnimationFrame)return;
var mq=matchMedia('(prefers-reduced-motion: reduce)'),items,raf=0,last=0;
function top(e){var y=0;while(e){y+=e.offsetTop;e=e.offsetParent}return y}
function measure(){var phone=innerWidth<=600,stack=innerWidth<=940;items=fr.map(function(f,i){var o=items&&items[i],row=f.closest('.row'),hero=!!f.closest('.stage'),odd=row&&f.previousElementSibling&&getComputedStyle(f.previousElementSibling).order==='2';
 return{el:f,y:top(f),h:f.offsetHeight,hero:hero,rx:phone?16:hero?26:row?26:30,ry:!stack&&row?(odd?18:-18):0,cur:o?o.cur:null}})}
function goal(it){var p=it.hero?Math.min(1,scrollY/(Math.min(innerHeight*.5,it.y*.8))):(scrollY+innerHeight-it.y)/Math.min(innerHeight*.9,it.h*1.05+innerHeight*.16);
 var end=document.documentElement.scrollHeight-innerHeight;if(scrollY>=end-2)p=1;return Math.max(0,Math.min(1,p))}
function draw(it){var c=it.cur,e=it.hero?1-Math.pow(1-c,2):c*c*(3-2*c)*.5+c*.5,k=1-e;it.el.style.transform=k<.002?'none':'perspective(1300px) translateY('+(k*(it.hero?18:56)).toFixed(1)+'px) rotateX('+(k*it.rx).toFixed(2)+'deg) rotateY('+(k*it.ry).toFixed(2)+'deg) scale('+(1-k*(it.hero?.03:.07)).toFixed(4)+')'}
function tick(t){var dt=Math.min(64,t-last||16),a=1-Math.exp(-dt/110),more=false;last=t;
 items.forEach(function(it){var g=goal(it);if(it.cur===null){it.cur=g;draw(it);return}var d=g-it.cur;if(!d)return;if(Math.abs(d)<.0015)it.cur=g;else{it.cur+=d*a;more=true}draw(it)});
 raf=more?requestAnimationFrame(tick):0}
function kick(){if(!raf&&!mq.matches){last=performance.now();raf=requestAnimationFrame(tick)}}
function re(){if(mq.matches){fr.forEach(function(f){f.style.transform=''});return}measure();kick()}
addEventListener('scroll',kick,{passive:true});addEventListener('resize',re);addEventListener('load',re);if(mq.addEventListener)mq.addEventListener('change',re);
if('ResizeObserver' in window)new ResizeObserver(re).observe(document.body);
fr.forEach(function(f){f.addEventListener('focusin',kick)});re();
})();
