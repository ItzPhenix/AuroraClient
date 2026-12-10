(() => {
  const KEY = 'aurora-bg';
  const TIME_KEY = 'aurora-sky-time';
  const CLOUD_KEY = 'aurora-sky-clouds';
  const ls = (k, d) => { try { return localStorage.getItem(k) ?? d; } catch { return d; } };
  const lsSet = (k, v) => { try { localStorage.setItem(k, v); } catch {} };
  const get = () => ls(KEY, '') !== 'off';
  const PHASES = ['night', 'dusk', 'gold', 'day'];
  const KEYS = [[-0.2, -0.2], [-0.07, -0.07], [0.04, 0.16], [0.42, 0.42]];
  const PRESETS = { morning: 0.1, noon: 1.15, sunset: Math.PI - 0.13, dusk: Math.PI + 0.13, night: Math.PI + 0.62 };
  const COVER = { clear: 0.1, few: 0.3, normal: 0.42, many: 0.6 };
  const CYCLE = 360;
  let root = null; let gl = null; let prog = null; let uni = {}; let canvas = null; let raf = 0; let last = 0;
  let layers = []; let lights = null; let curMode = ls(TIME_KEY, 'auto'); let curCover = ls(CLOUD_KEY, 'normal');
  const t0 = performance.now();
  const reduced = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

  function dayOfYear(d) { return Math.floor((d - new Date(d.getFullYear(), 0, 0)) / 864e5); }
  function autoTheta(now = new Date()) {
    const doy = dayOfYear(now);
    const len = 12 - 4.1 * Math.cos((2 * Math.PI * (doy + 10)) / 365);
    const jan = new Date(now.getFullYear(), 0, 1).getTimezoneOffset();
    const noon = 12.35 + (now.getTimezoneOffset() < jan ? 1 : 0);
    const rise = noon - len / 2; const set = noon + len / 2;
    const h = now.getHours() + now.getMinutes() / 60 + now.getSeconds() / 3600;
    if (h >= rise && h <= set) return (Math.PI * (h - rise)) / len;
    const dt = (h - set + 24) % 24;
    return Math.PI + (Math.PI * dt) / (24 - len);
  }
  function theta(sec) {
    if (curMode === 'cycle') return ((sec / CYCLE) * 2 * Math.PI + 0.9) % (2 * Math.PI);
    if (PRESETS[curMode] != null) return PRESETS[curMode];
    return autoTheta();
  }
  function weights(e) {
    const w = [0, 0, 0, 0];
    for (let i = 0; i < 4; i++) {
      if (e >= KEYS[i][0] && e <= KEYS[i][1] || (i === 0 && e < KEYS[0][0]) || (i === 3 && e > KEYS[3][1])) { w[i] = 1; return w; }
      if (i < 3 && e > KEYS[i][1] && e < KEYS[i + 1][0]) { const t = (e - KEYS[i][1]) / (KEYS[i + 1][0] - KEYS[i][1]); const s = t * t * (3 - 2 * t); w[i] = 1 - s; w[i + 1] = s; return w; }
    }
    return w;
  }

  const VS = 'attribute vec2 p;varying vec2 v;void main(){v=p*0.5+0.5;gl_Position=vec4(p,0.,1.);}';
  const FS = `precision highp float;
varying vec2 v;
uniform sampler2D uGrad;
uniform vec4 uW;
uniform vec2 uRes;
uniform float uTime, uTheta, uHor, uAsp, uCover, uPx;
const float FOV = 1.22;
float h11(float n){return fract(sin(n)*43758.5453123);}
float h31(vec3 p){p=fract(p*0.3183099+.1);p*=17.;return fract(p.x*p.y*p.z*(p.x+p.y+p.z));}
vec3 h33(vec3 p){return vec3(h31(p),h31(p+19.19),h31(p+47.31));}
float n2(vec2 x){vec2 i=floor(x);vec2 f=fract(x);f=f*f*(3.-2.*f);float a=h31(vec3(i,0.));float b=h31(vec3(i+vec2(1,0),0.));float c=h31(vec3(i+vec2(0,1),0.));float d=h31(vec3(i+vec2(1,1),0.));return mix(mix(a,b,f.x),mix(c,d,f.x),f.y);}
float fbm(vec2 p){float s=0.,a=.5;mat2 r=mat2(1.6,1.2,-1.2,1.6);for(int i=0;i<5;i++){s+=a*n2(p);p=r*p;a*=.5;}return s;}
float fbm3(vec2 p){float s=0.,a=.5;mat2 r=mat2(1.6,1.2,-1.2,1.6);for(int i=0;i<3;i++){s+=a*n2(p);p=r*p;a*=.5;}return s;}
vec3 dirOf(vec2 q){float az=(q.x-.5)*uAsp*FOV;float el=(uHor-q.y)*FOV;return vec3(sin(az)*cos(el),sin(el),cos(az)*cos(el));}
vec3 bodyDir(float th){float az=-0.95+1.9*clamp(th/3.14159265,0.,1.);float el=asin(sin(th)*0.75);return vec3(sin(az)*cos(el),sin(el),cos(az)*cos(el));}
vec3 skyAt(vec2 q){float r=clamp(q.y/uHor,0.,1.)*95.;vec3 c=vec3(0.);for(int i=0;i<4;i++){float w=i==0?uW.x:i==1?uW.y:i==2?uW.z:uW.w;if(w>0.){float vv=(float(i)*96.+r+.5)/384.;c+=w*texture2D(uGrad,vec2(q.x,vv)).rgb;}}return c;}
float dens(vec2 p,float t){vec2 w=vec2(t*0.018,t*0.006);vec2 pw=p+w;pw+=0.28*vec2(fbm3(pw*0.45+vec2(t*0.003,0.)),fbm3(pw*0.45+vec2(5.2,1.3)));float b=fbm(pw);float d=fbm3(pw*4.2+w*2.2+vec2(4.2,1.7));float v=b*0.88+d*0.12;return clamp((v-(1.-uCover))*4.2,0.,1.);}
void main(){
  vec2 q=vec2(v.x,1.-v.y);
  vec3 d=dirOf(q);
  vec3 col=skyAt(q);
  float day=uW.w+uW.z*0.85+uW.y*0.35;
  float night=uW.x+uW.y*0.45;
  vec3 s=bodyDir(uTheta);
  float th2=uTheta-3.14159265;
  vec3 m=bodyDir(th2);
  float se=s.y; float me=m.y;
  float sunUp=smoothstep(-0.12,0.05,se);
  float moonUp=smoothstep(-0.05,0.1,me)*smoothstep(0.02,-0.12,se);
  vec3 sunCol=mix(vec3(1.,.42,.22),vec3(1.,.96,.88),smoothstep(0.,.35,se));
  sunCol=mix(vec3(.85,.35,.45),sunCol,smoothstep(-0.12,0.02,se));
  float cs=max(dot(d,s),0.);float cm=max(dot(d,m),0.);
  col+=sunCol*(pow(cs,6.)*0.22+pow(cs,40.)*0.25)*sunUp*(1.-0.5*smoothstep(0.2,0.6,se));
  col+=vec3(.55,.65,.9)*(pow(cm,60.)*0.22+pow(cm,12.)*0.08+pow(cm,3.)*0.04)*moonUp;
  float st=0.;
  if(night>0.01&&d.y>0.){
    float a=uTime*0.0035;
    vec3 ax=normalize(vec3(-0.35,0.75,-0.55));
    vec3 dr=d*cos(a)+cross(ax,d)*sin(a)+ax*dot(ax,d)*(1.-cos(a));
    for(int k=0;k<2;k++){
      float sc=k==0?180.:330.;
      vec3 g=dr*sc;vec3 c=floor(g);vec3 hh=h33(c);
      float has=step(k==0?0.86:0.9,hh.x);
      vec3 cp=c+0.25+0.5*hh;
      float dd=length(g-cp)/(sc*uPx);
      float tw=0.65+0.35*sin(uTime*(1.5+hh.y*3.5)+hh.z*40.);
      float br=(k==0?1.:0.55)*(0.35+hh.y*hh.y*1.4)*tw;
      st+=has*br*exp(-dd*dd*1.6);
    }
    float mw=fbm(vec2(dot(dr,vec3(0.6,0.2,0.77))*6.,dot(dr,vec3(-0.3,0.9,0.1))*2.))*exp(-pow(dot(dr,normalize(vec3(0.75,-0.3,0.6)))*3.2,2.));
    col+=vec3(.55,.6,.85)*mw*0.10*night;
    float per=floor(uTime/23.);float pt=fract(uTime/23.)*23.;
    if(h11(per)>0.45&&pt<1.1){
      vec2 a0=vec2(0.15+0.7*h11(per+1.),0.05+0.25*h11(per+2.));
      vec2 dir=normalize(vec2(h11(per+3.)>0.5?1.:-1.,0.45+0.3*h11(per+4.)));
      vec2 hd=a0+dir*pt*0.34;
      vec2 qq=q*vec2(uAsp,1.);vec2 hp=hd*vec2(uAsp,1.);vec2 dv=dir*vec2(uAsp,1.);dv=normalize(dv);
      vec2 rel=qq-hp;float along=dot(rel,-dv);float perp=abs(dot(rel,vec2(-dv.y,dv.x)));
      float tail=smoothstep(0.22,0.,along)*step(0.,along)*exp(-perp*perp/(uPx*uPx*2.2));
      col+=vec3(.9,.95,1.)*tail*(1.-pt/1.1)*night*1.4;
    }
  }
  float md=acos(clamp(dot(d,m),-1.,1.));
  float mr=0.021;
  if(moonUp>0.&&md<mr*1.6){
    vec3 up=vec3(0.,1.,0.);vec3 tx=normalize(cross(up,m));vec3 ty=cross(m,tx);
    vec2 lp=vec2(dot(d-m,tx),dot(d-m,ty))/mr;
    float disc=smoothstep(1.,1.-uPx/mr*1.5,length(lp));
    float cr=fbm(lp*2.3+3.)*0.55+fbm(lp*6.+9.)*0.25;
    vec3 mc=vec3(.93,.94,.97)*(0.82+0.18*cr)-vec3(.12)*smoothstep(0.55,0.75,cr);
    float limb=sqrt(max(0.,1.-dot(lp,lp)));
    mc*=0.7+0.3*limb;
    col=mix(col,mc*1.18,disc*moonUp);
    st*=1.-disc;
  }
  float sd=acos(clamp(dot(d,s),-1.,1.));
  float sr=0.017;
  float sdisc=smoothstep(sr,sr-uPx*1.5,sd)*sunUp;
  col+=sunCol*1.6*sdisc+sunCol*exp(-sd*sd/(sr*sr*4.))*0.55*sunUp;
  float cloudA=0.;
  if(d.y>0.004){
    float t=0.9/(d.y+0.045);
    vec2 P=d.xz*t*2.4;
    float de=dens(P,uTime);
    vec2 sxz=normalize(s.xz+vec2(1e-4))*0.09;
    vec2 mxz=normalize(m.xz+vec2(1e-4))*0.09;
    float ls=dens(P+sxz,uTime);
    float lm=dens(P+mxz,uTime);
    float lit=exp(-max(ls-de*0.45,0.)*2.2);
    float litm=exp(-lm*2.2);
    vec3 amb=skyAt(vec2(q.x,uHor*0.35));
    amb=mix(amb,vec3(dot(amb,vec3(.333))),0.35);
    float sunInt=smoothstep(-0.16,0.04,se);
    vec3 lc=sunCol*sunInt*(1.25+0.35*smoothstep(0.12,-0.05,se));
    vec3 mcl=vec3(.5,.58,.78)*0.38*moonUp;
    vec3 shadow=amb*mix(0.92,0.7,de)*vec3(.92,.95,1.04)+lc*0.12;
    vec3 litc=amb*0.42+lc*0.78;
    float ao=fbm3(P*7.+vec2(uTime*0.03,0.));
    vec3 cc=mix(shadow,litc,lit)*(0.86+0.2*ao)+mcl*litm*0.8;
    float edge=pow(cs,6.)*(1.-smoothstep(0.2,0.9,de))*2.4*sunUp+pow(cm,10.)*(1.-de)*0.7*moonUp;
    cc+=sunCol*edge;
    cc=mix(cc,cc*vec3(.8,.85,.96),0.3*(1.-day));
    cc.g=mix(cc.g,min(cc.g,(cc.r+cc.b)*0.5),1.-uW.w);
    float fog=smoothstep(0.004,0.16,d.y);
    float far=exp(-t*0.06);
    float a2=smoothstep(0.,0.55,de)*fog*(0.35+0.65*far);
    float ci=fbm(vec2(P.x*0.55+uTime*0.006,P.y*3.2))*fbm3(P*1.7+vec2(uTime*0.004,0.));
    float cir=smoothstep(0.32,0.62,ci)*0.32*fog*smoothstep(0.03,0.25,d.y)*(0.4+0.6*uCover);
    vec3 cic=mix(amb*1.1,sunCol*1.15,0.55*sunInt)+mcl;
    col=mix(col,cic,cir*(1.-a2));
    col=mix(col,cc,a2);
    cloudA=max(a2,cir*0.6);
  }
  col+=vec3(st)*night*(1.-cloudA)*smoothstep(0.0,0.12,d.y)*vec3(.95,.97,1.);
  float dith=(h31(vec3(gl_FragCoord.xy,uTime))-0.5)/255.;
  gl_FragColor=vec4(col+dith,1.);
}`;

  function shader(type, src) {
    const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s);
    if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s));
    return s;
  }
  function initGL() {
    gl = canvas.getContext('webgl', { alpha: false, antialias: false, premultipliedAlpha: false, preserveDrawingBuffer: false });
    if (!gl) return false;
    try {
      prog = gl.createProgram();
      gl.attachShader(prog, shader(gl.VERTEX_SHADER, VS));
      gl.attachShader(prog, shader(gl.FRAGMENT_SHADER, FS));
      gl.linkProgram(prog);
      if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(prog));
    } catch (e) { console.warn('[sky]', e.message); gl = null; return false; }
    gl.useProgram(prog);
    const buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
    const loc = gl.getAttribLocation(prog, 'p');
    gl.enableVertexAttribArray(loc); gl.vertexAttribPointer(loc, 2, gl.FLOAT, false, 0, 0);
    for (const n of ['uGrad', 'uW', 'uRes', 'uTime', 'uTheta', 'uHor', 'uAsp', 'uCover', 'uPx']) uni[n] = gl.getUniformLocation(prog, n);
    const m = window.AURORA_SKY;
    const rows = m.rows; const data = new Uint8Array(3 * rows * 4 * 4);
    PHASES.forEach((p, pi) => {
      for (let r = 0; r < rows; r++) for (let c = 0; c < 3; c++) {
        const v = m.grad[p][c][r]; const o = ((pi * rows + r) * 3 + c) * 4;
        data[o] = Math.round(v[0] * 255); data[o + 1] = Math.round(v[1] * 255); data[o + 2] = Math.round(v[2] * 255); data[o + 3] = 255;
      }
    });
    const tex = gl.createTexture();
    gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, tex);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, 3, rows * 4, 0, gl.RGBA, gl.UNSIGNED_BYTE, data);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    gl.uniform1i(uni.uGrad, 0);
    gl.uniform1f(uni.uHor, m.horizon);
    gl.uniform1f(uni.uAsp, m.w / m.h);
    return true;
  }

  function size() {
    if (!canvas) return;
    const r = canvas.getBoundingClientRect();
    const k = Math.min(1, 1700 / Math.max(1, r.width)) * Math.min(window.devicePixelRatio || 1, 1.5);
    const w = Math.max(64, Math.round(r.width * k)); const h = Math.max(36, Math.round(r.height * k));
    if (canvas.width !== w || canvas.height !== h) { canvas.width = w; canvas.height = h; }
  }

  function frame(now) {
    raf = requestAnimationFrame(frame);
    if (document.hidden) return;
    const fps = reduced() ? 4 : 30;
    if (now - last < 1000 / fps - 2) return;
    last = now;
    const sec = (now - t0) / 1000 + 4000;
    const th = theta(sec);
    const e = Math.sin(th);
    const w = weights(e);
    applyLayers(w);
    if (!gl) return;
    size();
    gl.viewport(0, 0, canvas.width, canvas.height);
    gl.uniform4f(uni.uW, w[0], w[1], w[2], w[3]);
    gl.uniform2f(uni.uRes, canvas.width, canvas.height);
    gl.uniform1f(uni.uTime, reduced() ? sec * 0.2 : sec);
    gl.uniform1f(uni.uTheta, th);
    gl.uniform1f(uni.uCover, COVER[curCover] ?? COVER.normal);
    gl.uniform1f(uni.uPx, 1.22 / canvas.height);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  }

  let lastW = '';
  function applyLayers(w) {
    const key = w.map((x) => x.toFixed(3)).join();
    if (key === lastW) return;
    lastW = key;
    let lo = w.findIndex((x) => x > 0);
    if (lo < 0) lo = 3;
    const hi = lo < 3 && w[lo + 1] > 0 ? lo + 1 : -1;
    layers.forEach((img, i) => {
      img.style.opacity = i === lo ? '1' : i === hi ? w[hi].toFixed(3) : '0';
      img.style.zIndex = i === hi ? '3' : '2';
    });
    if (lights) lights.style.opacity = Math.min(1, w[0] + w[1] * 0.55).toFixed(3);
    root?.style.setProperty('--sky-night', (w[0] + w[1] * 0.5).toFixed(3));
  }

  function build() {
    const m = window.AURORA_SKY;
    const el = document.createElement('div');
    el.className = 'wbg';
    el.setAttribute('aria-hidden', 'true');
    el.style.setProperty('--wbg-arw', String(m.w / m.h));
    el.style.setProperty('--wbg-arh', String(m.h / m.w));
    el.innerHTML = `<div class="wbg-box"><canvas class="wbg-sky"></canvas>${PHASES.map((p) => `<img class="wbg-ground" data-p="${p}" src="assets/bg/sky/ground-${p}.webp" alt="" decoding="async">`).join('')}<div class="wbg-lights"><img src="assets/bg/sky/lights.webp" alt=""></div></div><div class="wbg-shade"></div>`;
    document.body.insertBefore(el, document.querySelector('.app'));
    canvas = el.querySelector('canvas');
    layers = [...el.querySelectorAll('.wbg-ground')];
    lights = el.querySelector('.wbg-lights');
    if (!initGL()) el.classList.add('wbg-nogl');
    window.addEventListener('resize', size);
    return el;
  }

  function apply(on) {
    document.documentElement.classList.toggle('wbg-on', on);
    if (on && !root) root = build();
    if (on && !raf) { last = 0; raf = requestAnimationFrame(frame); }
    if (!on && raf) { cancelAnimationFrame(raf); raf = 0; }
  }

  function set(on) { lsSet(KEY, on ? 'winter' : 'off'); apply(on); }
  function setTime(mode) { curMode = mode; lsSet(TIME_KEY, mode); lastW = ''; }
  function setClouds(c) { curCover = c; lsSet(CLOUD_KEY, c); }

  window.WinterBg = { enabled: get, set, time: () => curMode, setTime, clouds: () => curCover, setClouds, modes: ['auto', 'morning', 'noon', 'sunset', 'dusk', 'night', 'cycle'], covers: Object.keys(COVER) };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', () => apply(get()));
  else apply(get());
})();
