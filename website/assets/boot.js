document.documentElement.classList.add('js');
(function(){var p=location.pathname,B='/auroraclient/',en=document.documentElement.lang==='en';
if(/404\.html$/.test(p)||document.documentElement.hasAttribute('data-nolang')||/bot|crawl|spider|slurp|preview|lighthouse/i.test(navigator.userAgent))return;
function go(l){if((l==='en')===en)return;location.replace((l==='en'?p.replace(B,B+'en/'):p.replace(B+'en/',B))+location.search+location.hash)}
function get(s,k){try{return s.getItem(k)}catch(e){return null}}
var l=get(localStorage,'ac-lang')||get(sessionStorage,'ac-geo');
if(l==='de'||l==='en')return go(l);
fetch(B+'hub/lang',{cache:'no-store'}).then(function(r){return r.json()}).then(function(j){return j.lang}).catch(function(){return ''}).then(function(x){
x=x||(/^de/i.test(navigator.language||'')?'de':'en');try{sessionStorage.setItem('ac-geo',x)}catch(e){return}go(x)});})();
