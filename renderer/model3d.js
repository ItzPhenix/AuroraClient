(() => {
  const rad = (d) => (d * Math.PI) / 180;

  const ready = new WeakMap();
  function prepare(m) {
    let r = ready.get(m); if (r) return r;
    const pal = m.pal.map((c) => (c[0] === '@' ? Object.assign([1, 1, 1, 1].map((v, k) => (k < 3 ? parseInt(c.slice(2), 16) / 200 : 1)), { tok: +c[1] }) : [0, 2, 4].map((i) => parseInt(c.slice(i, i + 2), 16) / 255).concat(c.length > 6 ? parseInt(c.slice(6, 8), 16) / 255 : 1)));
    const ely = m.slot === 'elytra'; const n = m.c.length; const P = new Float32Array(m.v.length); for (let i = 0; i < P.length; i++) P[i] = m.v[i] / 50;
    const groups = [];
    for (const g of m.groups) {
      const f = g.f; const q = f.length / 4;
      const fn = new Float32Array(q * 3); const acc = g.s ? new Map() : null;
      const posKey = (i) => m.v[i * 3] + ',' + m.v[i * 3 + 1] + ',' + m.v[i * 3 + 2];
      for (let k = 0; k < q; k++) {
        const [a, b, c, d] = [f[k * 4] * 3, f[k * 4 + 1] * 3, f[k * 4 + 2] * 3, f[k * 4 + 3] * 3];
        const ux = P[c] - P[a], uy = P[c + 1] - P[a + 1], uz = P[c + 2] - P[a + 2];
        let vx = P[d] - P[b], vy = P[d + 1] - P[b + 1], vz = P[d + 2] - P[b + 2];
        let x = -(uy * vz - uz * vy), y = -(uz * vx - ux * vz), z = -(ux * vy - uy * vx);
        const l = Math.hypot(x, y, z) || 1; x /= l; y /= l; z /= l;
        fn[k * 3] = x; fn[k * 3 + 1] = y; fn[k * 3 + 2] = z;
        if (acc) for (let j = 0; j < 4; j++) { const key = posKey(f[k * 4 + j]); const o = acc.get(key); if (o) { o[0] += x * l; o[1] += y * l; o[2] += z * l; } else acc.set(key, [x * l, y * l, z * l]); }
      }
      for (const mir of m.m ? [1, -1] : [1]) {
        const pos = new Float32Array(q * 12), nrm = new Float32Array(q * 12), col = new Float32Array(q * 16), tok = ely ? new Int8Array(q * 4).fill(-1) : null, uv = g.x ? new Float32Array(q * 8) : null;
        for (let k = 0; k < q; k++) for (let j = 0; j < 4; j++) {
          const i = f[k * 4 + (mir < 0 ? 3 - j : j)]; const o = (k * 4 + j) * 3;
          pos[o] = P[i * 3] * mir; pos[o + 1] = P[i * 3 + 1]; pos[o + 2] = P[i * 3 + 2];
          let N = [fn[k * 3], fn[k * 3 + 1], fn[k * 3 + 2]];
          if (acc) { const a = acc.get(posKey(i)); const l = Math.hypot(a[0], a[1], a[2]) || 1; N = [a[0] / l, a[1] / l, a[2] / l]; }
          nrm[o] = N[0] * mir; nrm[o + 1] = N[1]; nrm[o + 2] = N[2];
          const pc = pal[m.c[i]]; col.set(pc, (k * 4 + j) * 4); if (tok && pc.tok !== undefined) tok[k * 4 + j] = pc.tok;
          if (uv) { const U = Math.max(0.01, Math.min(0.99, (1 - P[i * 3]) / 12)); uv[(k * 4 + j) * 2] = U; uv[(k * 4 + j) * 2 + 1] = Math.max(0.01, Math.min(0.99, P[i * 3 + 1] / 22)); }
        }
        groups.push({ q, pos, nrm, col, tok, uv, mir, glow: g.g || 0, clear: !!g.t, anim: g.a || '', p: g.p ? [g.p[0] * mir, g.p[1], g.p[2]] : [0, 0, 0], w: (g.w || 0) * (g.a === 'spin' || g.a === 'sway' || g.a === 'roll' ? mir : 1) });
      }
    }
    r = { wing: m.slot === 'wing', slot: m.slot, mb: m.mb || null, elytra: ely, fp: m.fp || [1.5, 4, 2.4], flap: m.flap || [6, 16], glide: m.glide || [18, 0.8, 0.3, 0.075, 5], groups, n };
    ready.set(m, r); return r;
  }
  const beat = (p, skew = 0) => Math.sin(p + skew * Math.sin(p));
  function animate(model, g, t, flap, out, nOut, pose) {
    const P = g.pos, N = g.nrm, [px, py, pz] = g.p, w = g.w;
    let c = 1, s = 0;
    if (g.anim === 'spin' || g.anim === 'roll') { const a = rad((t * w) % 360); c = Math.cos(a); s = Math.sin(a); } else if (g.anim === 'sway') { const a = rad(Math.sin(t * 1.9 + px) * w); c = Math.cos(a); s = Math.sin(a); }
    const bob = g.anim === 'bob' ? Math.sin(t * 2 + px * 0.7 + pz) * w : 0;
    const f = model.wing ? model.fp : null;
    let R = null;
    if (model.elytra && pose) { const [cx, sx0, cy, sy, cz, sz] = [Math.cos(pose.x), Math.sin(pose.x), Math.cos(pose.y * g.mir), Math.sin(pose.y * g.mir), Math.cos(pose.z * g.mir), Math.sin(pose.z * g.mir)]; R = [cz * cy, cz * sy * sx0 - sz * cx, cz * sy * cx + sz * sx0, sz * cy, sz * sy * sx0 + cz * cx, sz * sy * cx - cz * sx0, -sy, cy * sx0, cy * cx]; }
    const mb = model.mb; const [mbY, mbA] = mb ? hover(mb, t) : [0, 0]; const mc = Math.cos(mbA), ms = Math.sin(mbA);
    const fold = model.wing && pose ? pose.fold : 0; const ra = rad(58 * fold) * g.mir, rc = Math.cos(ra), rs = Math.sin(ra), fs = 1 - 0.22 * fold;
    for (let i = 0; i < P.length; i += 3) {
      let x = P[i], y = P[i + 1], z = P[i + 2], nx = N[i], ny = N[i + 1], nz = N[i + 2];
      if (g.anim === 'spin') { const dx = x - px, dz = z - pz; x = px + dx * c + dz * s; z = pz - dx * s + dz * c; const n0 = nx; nx = n0 * c + nz * s; nz = -n0 * s + nz * c; } else if (g.anim === 'roll') { const dx = x - px, dy = y - py; x = px + dx * c - dy * s; y = py + dx * s + dy * c; const n0 = nx; nx = n0 * c - ny * s; ny = n0 * s + ny * c; } else if (g.anim === 'sway') { const dx = x - px, dy = y - py; x = px + dx * c - dy * s; y = py + dx * s + dy * c; const n0 = nx; nx = n0 * c - ny * s; ny = n0 * s + ny * c; } else if (bob) y += bob; else if (g.anim === 'flame') { const dx = x - px, dy = y - py; const d = Math.sqrt(dx * dx + dy * dy); const k = w * d; x += k * Math.sin(t * 6 - d * 0.55 + px); y += k * 0.6 * Math.sin(t * 7.3 - d * 0.5 + py); z += k * 0.5 * Math.sin(t * 5.1 - d * 0.4); }
      if (R) {
        const d = Math.hypot(x, y) / 20; z += d * d * (pose.bend + pose.flex * Math.sin(pose.flexPhase - d * 2.2));
        const [x0, y0, z0] = [x, y, z]; x = R[0] * x0 + R[1] * y0 + R[2] * z0 + 5 * g.mir; y = R[3] * x0 + R[4] * y0 + R[5] * z0 + pose.dy; z = R[6] * x0 + R[7] * y0 + R[8] * z0 + 2 + (g.mir > 0 ? 0.12 : 0);
        const [a0, b0, c0] = [nx, ny, nz]; nx = R[0] * a0 + R[1] * b0 + R[2] * c0; ny = R[3] * a0 + R[4] * b0 + R[5] * c0; nz = R[6] * a0 + R[7] * b0 + R[8] * c0;
        if (pose.beat) { const dx = x - 5 * g.mir, dz = z - 2; const a = rad(pose.beat * beat(pose.flexPhase - Math.abs(dx) * pose.lag, 0.4)) * g.mir; const ca = Math.cos(a), sa = Math.sin(a); x = 5 * g.mir + dx * ca - dz * sa; z = 2 + dx * sa + dz * ca; const n0 = nx; nx = n0 * ca - nz * sa; nz = n0 * sa + nz * ca; }
      }
      if (f && fold) {
        const sx = f[0] * g.mir; const dx = (x - sx) * fs, dy = (y - f[1]) * fs; x = sx + dx * rc - dy * rs; y = f[1] + dx * rs + dy * rc; const n0 = nx; nx = n0 * rc - ny * rs; ny = n0 * rs + ny * rc;
      }
      if (f && flap) {
        const sx = f[0] * g.mir; let dx = x - sx; const dz = z - f[2]; const inner = fold && dx * g.mir < 0; if (inner) dx *= 1 - fold * 0.8; const d = Math.abs(dx);
        const a = inner ? 0 : rad(flap.base + flap.amp * beat((flap.phase ?? t * flap.speed) - d * (flap.lag ?? 0.075), flap.skew)) * g.mir; const ca = Math.cos(a), sa = Math.sin(a);
        x = sx + dx * ca - dz * sa; z = f[2] + dx * sa + dz * ca; const n0 = nx; nx = n0 * ca - nz * sa; nz = n0 * sa + nz * ca;
      }
      if (mb) { const dx = x - mb[3], dy = y - mb[4]; x = mb[3] + dx * mc - dy * ms; y = mb[4] + dx * ms + dy * mc + mbY; const n0 = nx; nx = n0 * mc - ny * ms; ny = n0 * ms + ny * mc; }
      out[i] = x; out[i + 1] = y; out[i + 2] = z; nOut[i] = nx; nOut[i + 1] = ny; nOut[i + 2] = nz;
    }
  }
  const hover = (mb, t) => [Math.sin(t * mb[1]) * mb[0], rad(Math.sin(t * mb[1] * 0.5 + 0.7) * mb[2])];
  const PART_OF = { hat: 'head', jacket: 'body', rsleeve: 'rarm', lsleeve: 'larm', rpants: 'rleg', lpants: 'lleg' };
  const PIVOT = { head: [0, 0, 0], body: [0, 0, 0], rarm: [-5, 2, 0], larm: [5, 2, 0], rleg: [-1.9, 12, 0], lleg: [1.9, 12, 0] };
  const JSON_PART = { head: 'head', body: 'body', rightArm: 'rarm', leftArm: 'larm', rightLeg: 'rleg', leftLeg: 'lleg' };
  function turn(v, ang, piv, isNormal) {
    let [x, y, z] = isNormal ? v : [v[0] - piv[0], v[1] - piv[1], v[2] - piv[2]];
    const [ax, ay, az] = ang;
    if (ax) { const c = Math.cos(ax), s = Math.sin(ax); [y, z] = [y * c - z * s, y * s + z * c]; }
    if (ay) { const c = Math.cos(ay), s = Math.sin(ay); [x, z] = [x * c + z * s, -x * s + z * c]; }
    if (az) { const c = Math.cos(az), s = Math.sin(az); [x, y] = [x * c - y * s, x * s + y * c]; }
    return isNormal ? [x, y, z] : [x + piv[0], y + piv[1], z + piv[2]];
  }
  function emotePose(def, t) {
    if (!def) return null;
    if (!def.loop && t >= def.len) return null;
    const w = Math.max(0, Math.min(1, t / 0.15, def.loop ? 1 : (def.len - t) / 0.25));
    const tt = def.loop ? t % def.len : t; const out = {};
    const at = (keys, lin) => {
      if (tt <= keys[0][0]) return keys[0].slice(1);
      for (let i = 0; i + 1 < keys.length; i++) if (tt < keys[i + 1][0]) { let u = (tt - keys[i][0]) / Math.max(1e-4, keys[i + 1][0] - keys[i][0]); if (!lin) u = u * u * (3 - 2 * u); return [1, 2, 3].map((j) => keys[i][j] + (keys[i + 1][j] - keys[i][j]) * u); }
      return keys[keys.length - 1].slice(1);
    };
    for (const [part, keys] of Object.entries(def.parts)) out[JSON_PART[part]] = at(keys).map((d) => rad(d) * w);
    if (def.root || def.move) {
      const wrap = (d) => d - 360 * Math.round(d / 360);
      out.root = { ang: (def.root ? at(def.root, def.lin) : [0, 0, 0]).map((d) => rad(w < 1 ? wrap(d) * w : d)), move: (def.move ? at(def.move) : [0, 0, 0]).map((v) => v * w), piv: [0, 24 - (def.pivot ?? 12), 0] };
    }
    return out;
  }
  const rooted = (v, r) => { const p = turn(v, r.ang, r.piv); return [p[0] + r.move[0], p[1] + r.move[1], p[2] + r.move[2]]; };
  const rootQuads = (quads, r) => (r ? quads.map((q) => ({ ...q, v: q.v.map((v) => rooted(v, r)), n: turn(q.n, r.ang, r.piv, true) })) : quads);
  const posedQuads = (quads, pose) => quads.map((q) => { const a = pose[q.part]; if (!a) return q; const p = PIVOT[q.part]; return { ...q, v: q.v.map((v) => turn(v, a, p)), n: turn(q.n, a, p, true) }; });

  const glowOf = (g, t) => (g.anim === 'pulse' ? Math.min(1.25, g.glow * (0.86 + 0.28 * Math.sin(t * 2.6 + g.pos[0] * 0.5))) : g.glow);

  function uvRect(k, u, v, w, h, d) {
    switch (k) {
      case 'w': return [u, v + d, d, h]; case 'n': return [u + d, v + d, w, h]; case 'e': return [u + d + w, v + d, d, h]; case 's': return [u + d + w + d, v + d, w, h];
      case 'u': return [u + d, v, w, d]; default: return [u + d + w, v, w, d];
    }
  }
  const BOX = (x, y, z, w, h, d) => [
    { o: [x, y, z], du: [w, 0, 0], dv: [0, h, 0], n: [0, 0, -1], k: 'n' }, { o: [x + w, y, z + d], du: [-w, 0, 0], dv: [0, h, 0], n: [0, 0, 1], k: 's' },
    { o: [x, y, z + d], du: [0, 0, -d], dv: [0, h, 0], n: [-1, 0, 0], k: 'w' }, { o: [x + w, y, z], du: [0, 0, d], dv: [0, h, 0], n: [1, 0, 0], k: 'e' },
    { o: [x, y, z + d], du: [w, 0, 0], dv: [0, 0, -d], n: [0, -1, 0], k: 'u' }, { o: [x, y + h, z], du: [w, 0, 0], dv: [0, 0, d], n: [0, 1, 0], k: 'd' },
  ];
  function playerParts(slim, legacy) {
    const aw = slim ? 3 : 4;
    const P = [
      ['head', [-4, -8, -4, 8, 8, 8], [0, 0], 0], ['hat', [-4, -8, -4, 8, 8, 8], [32, 0], 0.5], ['body', [-4, 0, -2, 8, 12, 4], [16, 16], 0], ['rarm', [-4 - aw, 0, -2, aw, 12, 4], [40, 16], 0], ['rleg', [-4, 12, -2, 4, 12, 4], [0, 16], 0],
    ];
    if (legacy) P.push(['larm', [4, 0, -2, aw, 12, 4], [40, 16], 0, true], ['lleg', [0, 12, -2, 4, 12, 4], [0, 16], 0, true]);
    else P.push(['larm', [4, 0, -2, aw, 12, 4], [32, 48], 0], ['lleg', [0, 12, -2, 4, 12, 4], [16, 48], 0], ['jacket', [-4, 0, -2, 8, 12, 4], [16, 32], 0.25], ['rsleeve', [-4 - aw, 0, -2, aw, 12, 4], [40, 32], 0.25], ['rpants', [-4, 12, -2, 4, 12, 4], [0, 32], 0.25], ['lsleeve', [4, 0, -2, aw, 12, 4], [48, 48], 0.25], ['lpants', [0, 12, -2, 4, 12, 4], [0, 48], 0.25]);
    return P;
  }
  function skinQuads(slim, legacy, only) {
    const out = [];
    for (const [name, [x, y, z, w, h, d], [u, v], grow, mirror] of playerParts(slim, legacy)) {
      if (only && !only.includes(name)) continue;
      for (const f of BOX(x - grow, y - grow, z - grow, w + grow * 2, h + grow * 2, d + grow * 2)) {
        const [su, sv, sw, sh] = uvRect(f.k, u, v, w, h, d);
        const c = [[0, 0], [1, 0], [1, 1], [0, 1]];
        out.push({ v: c.map(([a, b]) => [0, 1, 2].map((i) => f.o[i] + f.du[i] * a + f.dv[i] * b)), n: f.n, uv: mirror ? [su + sw, sv, su, sv + sh] : [su, sv, su + sw, sv + sh], over: grow > 0, part: PART_OF[name] || name });
      }
    }
    return out;
  }
  function capeQuads(t) {
    const out = []; const N = 16; const seg = 16 / N; const base = 8 + 5 * Math.sin(t * 1.3); let y = 0, z = 2.1, ang = 0;
    const rows = [];
    for (let r = 0; r <= N; r++) {
      if (r < N) ang += (base / N) * (1 + r * 0.05) + Math.sin(t * 2.2 - r * 0.55) * 1.6 * (0.5 + r * 0.06);
      const a = rad(ang); rows.push({ y, z, oy: y - Math.sin(a), oz: z + Math.cos(a), a });
      y += Math.cos(a) * seg; z += Math.sin(a) * seg;
    }
    for (let r = 0; r < N; r++) {
      const p = rows[r], q = rows[r + 1]; const v0 = 1 + r * seg, v1 = v0 + seg; const n = [0, -Math.sin(p.a), Math.cos(p.a)];
      out.push({ v: [[5, p.oy, p.oz], [-5, p.oy, p.oz], [-5, q.oy, q.oz], [5, q.oy, q.oz]], n, uv: [1, v0, 11, v1] });
      out.push({ v: [[-5, p.y, p.z], [5, p.y, p.z], [5, q.y, q.z], [-5, q.y, q.z]], n: n.map((k) => -k), uv: [12, v0, 22, v1] });
      out.push({ v: [[-5, p.oy, p.oz], [-5, p.y, p.z], [-5, q.y, q.z], [-5, q.oy, q.oz]], n: [-1, 0, 0], uv: [11, v0, 12, v1] });
      out.push({ v: [[5, p.y, p.z], [5, p.oy, p.oz], [5, q.oy, q.oz], [5, q.y, q.z]], n: [1, 0, 0], uv: [0, v0, 1, v1] });
    }
    const p = rows[0], q = rows[N];
    out.push({ v: [[5, p.y, p.z], [-5, p.y, p.z], [-5, p.oy, p.oz], [5, p.oy, p.oz]], n: [0, -1, 0], uv: [1, 0, 11, 1] });
    out.push({ v: [[5, q.oy, q.oz], [-5, q.oy, q.oz], [-5, q.y, q.z], [5, q.y, q.z]], n: [0, 1, 0], uv: [11, 0, 21, 1] });
    return out;
  }

  let GLS = null; let glFailed = false; const texCache = new WeakMap();
  const VS = 'attribute vec3 p;attribute vec3 n;attribute vec4 c;attribute vec3 e;uniform mat3 r;uniform vec4 s;uniform float dz;varying vec3 N;varying vec4 C;varying vec3 E;varying vec3 V;void main(){vec3 q=r*p;N=r*n;C=c;E=e;V=q;gl_Position=vec4(q.x*s.x+s.z,-q.y*s.y+s.w,q.z*0.006+dz,1.0);}';
  const FS = 'precision mediump float;varying vec3 N;varying vec4 C;varying vec3 E;varying vec3 V;uniform sampler2D t;uniform float mode;uniform vec3 k;void main(){vec4 b=C;if(E.z>0.5){vec4 x=texture2D(t,E.xy);if(x.a<k.x||x.a>=k.y)discard;b=vec4(x.rgb,k.z>0.5?x.a:1.0)*C;}vec3 n=normalize(N);float g=E.z>0.5?0.0:E.x;'
    + 'if(mode>0.5){if(g<0.05)gl_FragColor=vec4(0.0);else gl_FragColor=vec4(b.rgb*g,g)*b.a;return;}'
    + 'vec3 L=normalize(vec3(-0.42,-0.78,-0.5));float d=max(dot(n,L),0.0);float f=max(dot(n,normalize(vec3(0.7,-0.15,-0.6))),0.0);float u=0.5-0.5*n.y;'
    + 'vec3 lit=b.rgb*(0.40+0.16*u+0.56*d+0.14*f);vec3 h=normalize(L+vec3(0.0,0.0,-1.0));float sp=E.z>0.5?0.0:pow(max(dot(n,h),0.0),26.0)*0.30;float rim=E.z>0.5?0.0:pow(1.0-abs(n.z),3.0)*0.16;'
    + 'vec3 o=mix(lit+sp+b.rgb*rim,b.rgb*1.06,min(g,1.0));gl_FragColor=vec4(o*b.a,b.a);}';
  function gl() {
    if (GLS || glFailed) return GLS;
    try {
      const cv = document.createElement('canvas'); cv.width = 600; cv.height = 800;
      const g = cv.getContext('webgl', { alpha: true, antialias: true, premultipliedAlpha: true, preserveDrawingBuffer: true });
      if (!g) throw new Error('kein WebGL');
      const sh = (type, src) => { const s = g.createShader(type); g.shaderSource(s, src); g.compileShader(s); if (!g.getShaderParameter(s, g.COMPILE_STATUS)) throw new Error(g.getShaderInfoLog(s)); return s; };
      const pr = g.createProgram(); g.attachShader(pr, sh(g.VERTEX_SHADER, VS)); g.attachShader(pr, sh(g.FRAGMENT_SHADER, FS)); g.linkProgram(pr);
      if (!g.getProgramParameter(pr, g.LINK_STATUS)) throw new Error(g.getProgramInfoLog(pr));
      g.useProgram(pr);
      GLS = { cv, g, loc: Object.fromEntries(['p', 'n', 'c', 'e'].map((k) => [k, g.getAttribLocation(pr, k)])), uni: Object.fromEntries(['r', 's', 'dz', 't', 'mode', 'k'].map((k) => [k, g.getUniformLocation(pr, k)])), vb: g.createBuffer(), ib: g.createBuffer(), idx: 0, bloom: document.createElement('canvas') };
      cv.addEventListener('webglcontextlost', (e) => { e.preventDefault(); GLS = null; });
      g.bindBuffer(g.ARRAY_BUFFER, GLS.vb); const st = 13 * 4; let o = 0;
      for (const [k, sz] of [['p', 3], ['n', 3], ['c', 4], ['e', 3]]) { g.enableVertexAttribArray(GLS.loc[k]); g.vertexAttribPointer(GLS.loc[k], sz, g.FLOAT, false, st, o); o += sz * 4; }
      g.enable(g.DEPTH_TEST); g.depthFunc(g.LEQUAL); g.blendFunc(g.ONE, g.ONE_MINUS_SRC_ALPHA);
    } catch (e) { glFailed = true; GLS = null; console.warn('3D-Vorschau ohne WebGL', e); }
    return GLS;
  }
  function texture(S, img) {
    const c = texCache.get(img); if (c && c.ctx === S.g) return c.t;
    const g = S.g; const t = g.createTexture(); g.bindTexture(g.TEXTURE_2D, t); g.pixelStorei(g.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
    g.texImage2D(g.TEXTURE_2D, 0, g.RGBA, g.RGBA, g.UNSIGNED_BYTE, img);
    const big = (img.naturalWidth || img.width) > 128;
    g.texParameteri(g.TEXTURE_2D, g.TEXTURE_MAG_FILTER, g.NEAREST); g.texParameteri(g.TEXTURE_2D, g.TEXTURE_MIN_FILTER, big ? g.LINEAR : g.NEAREST);
    g.texParameteri(g.TEXTURE_2D, g.TEXTURE_WRAP_S, g.CLAMP_TO_EDGE); g.texParameteri(g.TEXTURE_2D, g.TEXTURE_WRAP_T, g.CLAMP_TO_EDGE);
    texCache.set(img, { t, ctx: g }); return t;
  }
  function drawBatch(S, data, quads) {
    const g = S.g;
    for (let o = 0; o < quads; o += 16000) {
      const n = Math.min(16000, quads - o);
      if (S.idx < n) { const ix = new Uint16Array(16000 * 6); for (let i = 0; i < 16000; i++) ix.set([i * 4, i * 4 + 1, i * 4 + 2, i * 4, i * 4 + 2, i * 4 + 3], i * 6); g.bindBuffer(g.ELEMENT_ARRAY_BUFFER, S.ib); g.bufferData(g.ELEMENT_ARRAY_BUFFER, ix, g.STATIC_DRAW); S.idx = 16000; }
      g.bufferData(g.ARRAY_BUFFER, data.subarray(o * 52, (o + n) * 52), g.DYNAMIC_DRAW);
      g.drawElements(g.TRIANGLES, n * 6, g.UNSIGNED_SHORT, 0);
    }
  }
  let buf = new Float32Array(52 * 4096), pBuf = new Float32Array(12288), nBuf = new Float32Array(12288);
  const room = (q) => { if (buf.length < q * 52) buf = new Float32Array(q * 52 * 2); };

  function render(cv, o) {
    const S = gl(); if (!S) return renderFlat(cv, o);
    const g = S.g; const W = cv.width, H = cv.height;
    if (S.cv.width < W || S.cv.height < H) { S.cv.width = Math.max(S.cv.width, W); S.cv.height = Math.max(S.cv.height, H); }
    g.viewport(0, S.cv.height - H, W, H); g.enable(g.SCISSOR_TEST); g.scissor(0, S.cv.height - H, W, H);
    const cy = Math.cos(rad(o.yaw)), sy = Math.sin(rad(o.yaw)), cp = Math.cos(rad(o.pitch)), sp = Math.sin(rad(o.pitch));
    g.uniformMatrix3fv(S.uni.r, false, new Float32Array([cy, sp * sy, -cp * sy, 0, cp, sp, sy, -sp * cy, cp * cy]));
    const lift = o.lift || 0;
    g.uniform4f(S.uni.s, (2 * o.scale) / W, (2 * o.scale) / H, (2 * o.cx) / W - 1, 1 - (2 * (o.cy - lift * cp * o.scale)) / H);
    g.uniform1f(S.uni.dz, 0); g.uniform1i(S.uni.t, 0);
    const textured = (list, img, k, range = [0.1, 2, 0], vo = 0) => {
      if (!img || !list.length) return;
      g.uniform3f(S.uni.k, ...range);
      const iw = (img.naturalWidth || img.width); const scaleU = 1 / 64, scaleV = k / 64; void iw;
      room(list.length); let w = 0;
      for (const q of list) for (let j = 0; j < 4; j++) {
        const v = q.v[j]; const u = j === 0 || j === 3 ? q.uv[0] : q.uv[2]; const vv = j < 2 ? q.uv[1] : q.uv[3];
        buf[w] = v[0]; buf[w + 1] = v[1]; buf[w + 2] = v[2]; buf[w + 3] = q.n[0]; buf[w + 4] = q.n[1]; buf[w + 5] = q.n[2];
        buf[w + 6] = buf[w + 7] = buf[w + 8] = buf[w + 9] = 1; buf[w + 10] = u * scaleU; buf[w + 11] = vv * scaleV + vo; buf[w + 12] = 1; w += 13;
      }
      g.bindTexture(g.TEXTURE_2D, texture(S, img)); drawBatch(S, buf, list.length);
    };
    const meshes = (clear) => {
      let q = 0;
      for (const m of o.models) for (const gr of m.groups) if (gr.clear === clear && !gr.uv) q += gr.q;
      if (!q) return;
      room(q); let w = 0;
      for (const m of o.models) for (const gr of m.groups) {
        if (gr.clear !== clear || gr.uv) continue;
        if (pBuf.length < gr.pos.length) { pBuf = new Float32Array(gr.pos.length * 2); nBuf = new Float32Array(gr.pos.length * 2); }
        animate(m, gr, o.t, m.wing ? o.flap : null, pBuf, nBuf, o.pose);
        const ep = o.emote && o.emote[m.slot === 'hat' || m.slot === 'face' ? 'head' : m.slot === 'wing' || m.slot === 'back' ? 'body' : ''];
        if (ep) for (let i = 0; i < gr.q * 12; i += 3) { const pv = turn([pBuf[i], pBuf[i + 1], pBuf[i + 2]], ep, [0, 0, 0]); const nv = turn([nBuf[i], nBuf[i + 1], nBuf[i + 2]], ep, null, true); pBuf[i] = pv[0]; pBuf[i + 1] = pv[1]; pBuf[i + 2] = pv[2]; nBuf[i] = nv[0]; nBuf[i + 1] = nv[1]; nBuf[i + 2] = nv[2]; }
        const rt = o.emote?.root && m.slot !== 'aura' && m.slot !== 'pet' ? o.emote.root : null;
        if (rt) for (let i = 0; i < gr.q * 12; i += 3) { const pv = rooted([pBuf[i], pBuf[i + 1], pBuf[i + 2]], rt); const nv = turn([nBuf[i], nBuf[i + 1], nBuf[i + 2]], rt.ang, null, true); pBuf[i] = pv[0]; pBuf[i + 1] = pv[1]; pBuf[i + 2] = pv[2]; nBuf[i] = nv[0]; nBuf[i + 1] = nv[1]; nBuf[i + 2] = nv[2]; }
        const T = o.pose?.colors;
        const gl0 = glowOf(gr, o.t); const dz = m.wing ? o.wingShift || 0 : m.slot === 'back' ? o.backShift || 0 : 0;
        for (let i = 0; i < gr.q * 4; i++) {
          buf[w] = pBuf[i * 3]; buf[w + 1] = pBuf[i * 3 + 1]; buf[w + 2] = pBuf[i * 3 + 2] + dz; buf[w + 3] = nBuf[i * 3]; buf[w + 4] = nBuf[i * 3 + 1]; buf[w + 5] = nBuf[i * 3 + 2];
          const tc = T && gr.tok && gr.tok[i] >= 0 ? T[gr.tok[i]] : null;
          buf[w + 6] = gr.col[i * 4] * (tc ? tc[0] : 1); buf[w + 7] = gr.col[i * 4 + 1] * (tc ? tc[1] : 1); buf[w + 8] = gr.col[i * 4 + 2] * (tc ? tc[2] : 1); buf[w + 9] = gr.col[i * 4 + 3]; buf[w + 10] = gl0; buf[w + 11] = 0; buf[w + 12] = 0; w += 13;
        }
      }
      if (clear) {
        const ord = Array.from({ length: q }, (_, i) => { const b = i * 52; let z = 0; for (let j = 0; j < 4; j++) { const x = buf[b + j * 13], y = buf[b + j * 13 + 1], zz = buf[b + j * 13 + 2]; z += sp * y + cp * (-x * sy + zz * cy); } return [z, i]; }).sort((a, b) => b[0] - a[0]);
        const d = new Float32Array(q * 52); ord.forEach(([, i], k) => d.set(buf.subarray(i * 52, i * 52 + 52), k * 52));
        g.enable(g.BLEND); g.depthMask(false); drawBatch(S, d, q); g.depthMask(true); g.disable(g.BLEND);
      } else drawBatch(S, buf, q);
    };
    const cloth = (img) => {
      g.uniform3f(S.uni.k, 0.1, 2, 0); g.bindTexture(g.TEXTURE_2D, texture(S, img));
      for (const m of o.models) for (const gr of m.groups) {
        if (!gr.uv) continue;
        if (pBuf.length < gr.pos.length) { pBuf = new Float32Array(gr.pos.length * 2); nBuf = new Float32Array(gr.pos.length * 2); }
        animate(m, gr, o.t, null, pBuf, nBuf, o.pose); room(gr.q); let w = 0;
        for (let i = 0; i < gr.q * 4; i++) {
          for (let j = 0; j < 3; j++) { buf[w + j] = pBuf[i * 3 + j]; buf[w + 3 + j] = nBuf[i * 3 + j]; buf[w + 6 + j] = gr.col[i * 4 + j] * 1.06; }
          buf[w + 9] = 1; buf[w + 10] = gr.uv[i * 2]; buf[w + 11] = gr.uv[i * 2 + 1]; buf[w + 12] = 1; w += 13;
        }
        drawBatch(S, buf, gr.q);
      }
    };
    if (o.emote && o.skinQuads) o = { ...o, skinQuads: rootQuads(posedQuads(o.skinQuads, o.emote), o.emote.root) };
    const skin = o.skin && o.skinQuads;
    const pass = (mode) => {
      g.uniform1f(S.uni.mode, mode); g.clearColor(0, 0, 0, 0); g.clear(g.COLOR_BUFFER_BIT | g.DEPTH_BUFFER_BIT);
      const vs = skin && legacyOf(o.skin) ? 2 : 1;
      const over = skin ? o.skinQuads.filter((q) => q.over) : [];
      if (skin) { textured(o.skinQuads.filter((q) => !q.over), o.skin, vs); textured(over, o.skin, vs, [0.98, 2, 0]); }
      if (o.pose?.elytra) { if (o.pose.img?.naturalWidth) cloth(o.pose.img); } else if (o.cape && !o.pose) { const an = o.capeAnim; const fr = an ? Math.floor(o.t * an[1]) % an[0] : 0; const cq = rootQuads(o.emote?.body ? capeQuads(o.t).map((q) => ({ ...q, v: q.v.map((v) => turn(v, o.emote.body, [0, 0, 0])), n: turn(q.n, o.emote.body, null, true) })) : capeQuads(o.t), o.emote?.root); textured(cq, o.cape, 2 / (an ? an[0] : 1), undefined, an ? fr / an[0] : 0); }
      meshes(false);
      if (over.length) {
        const depth = (q) => q.v.reduce((s, [x, y, z]) => s + sp * y + cp * (-x * sy + z * cy), 0);
        const seen = over.filter((q) => sp * q.n[1] + cp * (-q.n[0] * sy + q.n[2] * cy) < 0).sort((a, b) => depth(b) - depth(a));
        g.enable(g.BLEND); g.depthMask(false); textured(seen, o.skin, vs, [0.02, 0.98, 1]); g.depthMask(true); g.disable(g.BLEND);
      }
      meshes(true);
    };
    const c = cv.getContext('2d'); c.setTransform(1, 0, 0, 1, 0, 0); c.globalCompositeOperation = 'source-over'; c.filter = 'none'; c.clearRect(0, 0, W, H);
    pass(0); c.drawImage(S.cv, 0, 0, W, H, 0, 0, W, H);
    if (o.models.some((m) => m.groups.some((x) => x.glow > 0.3))) {
      pass(1); const r = Math.max(1.2, o.scale * 0.55);
      const b = S.bloom; const f = 0.5; b.width = Math.ceil(W * f); b.height = Math.ceil(H * f); const bc = b.getContext('2d');
      bc.filter = `blur(${(r * f).toFixed(2)}px)`; bc.drawImage(S.cv, 0, 0, W, H, 0, 0, b.width, b.height);
      c.globalCompositeOperation = 'lighter'; c.globalAlpha = 0.5; c.drawImage(b, 0, 0, W, H); c.globalAlpha = 1; c.globalCompositeOperation = 'source-over';
    }
    return undefined;
  }
  function renderFlat(cv, o) {
    const c = cv.getContext('2d'); c.setTransform(1, 0, 0, 1, 0, 0); c.clearRect(0, 0, cv.width, cv.height);
    const cy = Math.cos(rad(o.yaw)), sy = Math.sin(rad(o.yaw)), cp = Math.cos(rad(o.pitch)), sp = Math.sin(rad(o.pitch));
    const view = (x, y, z) => { const X = x * cy + z * sy, Z = -x * sy + z * cy; const Y = y + (o.lift || 0) * -1; return [o.cx + X * o.scale, o.cy + (Y * cp - Z * sp) * o.scale, Y * sp + Z * cp]; };
    const list = [];
    for (const m of o.models) for (const g of m.groups) {
      const P = new Float32Array(g.pos.length), N = new Float32Array(g.pos.length); animate(m, g, o.t, m.wing ? o.flap : null, P, N);
      for (let k = 0; k < g.q; k++) {
        const nz = -N[k * 12] * sy * cp + N[k * 12 + 1] * sp + N[k * 12 + 2] * cy * cp; if (nz > 0.02) continue;
        const v = [0, 1, 2, 3].map((j) => view(P[k * 12 + j * 3], P[k * 12 + j * 3 + 1], P[k * 12 + j * 3 + 2]));
        const L = g.glow > 0.5 ? 1.05 : 0.5 + 0.55 * Math.max(0, -(N[k * 12] * 0.42 + N[k * 12 + 1] * 0.78 + N[k * 12 + 2] * 0.5));
        const q = [0, 1, 2].map((i) => Math.min(255, 255 * L * (g.col[k * 16 + i] + g.col[k * 16 + 8 + i]) / 2));
        list.push([v, `rgba(${q.map(Math.round).join(',')},${g.col[k * 16 + 3]})`, v[0][2] + v[1][2] + v[2][2] + v[3][2]]);
      }
    }
    if (!o.skin && !o.skinQuads) void 0;
    for (const q of o.skinQuads || []) {
      if (q.over) continue; const nz = -q.n[0] * sy * cp + q.n[1] * sp + q.n[2] * cy * cp; if (nz > 0.02) continue;
      const v = q.v.map((p) => view(p[0], p[1], p[2])); list.push([v, '#b98a66', v[0][2] + v[1][2] + v[2][2] + v[3][2]]);
    }
    list.sort((a, b) => b[2] - a[2]);
    for (const [v, col] of list) { c.fillStyle = col; c.beginPath(); v.forEach((p, i) => (i ? c.lineTo(p[0], p[1]) : c.moveTo(p[0], p[1]))); c.closePath(); c.fill(); }
  }

  let fallback = null;
  function steve() { if (!fallback) { fallback = new Image(); fallback.src = 'assets/steve.png'; } return fallback; }
  const legacyOf = (img) => !!img && (img.naturalHeight || img.height) < (img.naturalWidth || img.width);
  const HEAD = ['head', 'hat']; const BUST = ['head', 'hat', 'body', 'jacket', 'rarm', 'larm', 'rsleeve', 'lsleeve'];
  const quadCache = new Map();
  const quadsFor = (slim, legacy, only) => { const k = `${slim}|${legacy}|${only || ''}`; let q = quadCache.get(k); if (!q) { q = skinQuads(slim, legacy, only); quadCache.set(k, q); } return q; };
  function draw(cv, models, opts = {}) {
    const list = (Array.isArray(models) ? models : [models]).filter(Boolean).map(prepare);
    if (!list.length && !opts.alwaysDummy) { cv.getContext('2d').clearRect(0, 0, cv.width, cv.height); return; }
    const img = opts.skin || steve();
    if (opts.dummy !== false && !img.complete && img.addEventListener) { img.addEventListener('load', () => { if (cv.isConnected) draw(cv, models, opts); }, { once: true }); }
    const has = opts.dummy !== false && img && (img.complete !== false) && (img.naturalWidth || img.width);
    const only = list.some((m) => m.wing) || opts.body ? BUST : HEAD;
    const o = { models: list, t: opts.t ?? 0.6, flap: { base: opts.flap ?? 8, amp: 0, speed: 1 }, skin: has ? img : null, skinQuads: has ? quadsFor(!!opts.slim, legacyOf(img), opts.full ? undefined : opts.parts || only) : null, yaw: opts.yaw ?? 25, pitch: opts.pitch ?? 14, scale: opts.scale || 3, cx: opts.cx ?? cv.width / 2, cy: opts.cy ?? cv.height / 2, wingShift: opts.cape ? 1.4 : 0.4, backShift: opts.cape ? 1.2 : 0, cape: opts.cape || null, capeAnim: opts.capeAnim || null };
    if (opts.focus) {
      const [x, y, z] = opts.focus; const cy = Math.cos(rad(o.yaw)), sy = Math.sin(rad(o.yaw)), cp = Math.cos(rad(o.pitch)), sp = Math.sin(rad(o.pitch));
      o.cx -= (cy * x + sy * z) * o.scale; o.cy -= (sp * sy * x + cp * y - sp * cy * z) * o.scale;
    }
    try { render(cv, o); } catch { o.skin = steve() === img ? null : steve(); try { render(cv, o); } catch { o.skin = null; render(cv, o); } }
  }

  const reachOf = new WeakMap();
  function reach(m, yaw) {
    let c = reachOf.get(m); if (!c) reachOf.set(m, (c = new Map()));
    const k = Math.round(yaw / 4); let r = c.get(k); if (r != null) return r;
    const a = rad(k * 4), ca = Math.cos(a), sa = Math.sin(a);
    r = 0;
    for (const gr of m.groups) for (let i = 0; i < gr.pos.length; i += 3) r = Math.max(r, Math.abs(gr.pos[i] * ca + gr.pos[i + 2] * sa));
    r += m.wing ? 4 : m.slot === 'pet' ? 3 : 0.5;
    if (c.size > 120) c.clear();
    c.set(k, r);
    return r;
  }
  const riseOf = new WeakMap();
  function rise(m, pitch) {
    let c = riseOf.get(m); if (!c) riseOf.set(m, (c = new Map()));
    const k = Math.round(pitch); let v = c.get(k); if (v != null) return v;
    const cp = Math.cos(rad(k)), sp = Math.abs(Math.sin(rad(k)));
    v = 0;
    for (const gr of m.groups) for (let i = 0; i < gr.pos.length; i += 3) v = Math.max(v, (12 - gr.pos[i + 1]) * cp + Math.hypot(gr.pos[i], gr.pos[i + 2]) * sp);
    v += 2;
    c.set(k, v);
    return v;
  }
  function player(cv, opt = {}) {
    const st = { yaw: -22, pitch: 8, drag: false, last: 0, skin: null, slim: false, cape: null, capeImg: null, wing: null, hat: null, pet: null, aura: null, back: null, face: null, elytra: false, capeId: '', wingId: '', flap: 100, ph: 0, raf: 0, t0: performance.now(), auto: false, lazy: !!opt.lazy, hover: false, fit: 1, spread: 0 };
    const hit = opt.grab || cv; const padT = opt.top || 0, padB = opt.bottom || 0;
    hit.style.cursor = 'grab';
    hit.onpointerdown = (e) => { st.drag = true; st.auto = false; st.last = e.clientX; st.lastY = e.clientY; hit.setPointerCapture(e.pointerId); hit.style.cursor = 'grabbing'; if (!st.raf) st.raf = requestAnimationFrame(frame); };
    hit.onpointermove = (e) => { if (!st.drag) return; st.yaw -= (e.clientX - st.last) * 0.8; st.pitch = Math.max(-35, Math.min(45, st.pitch + (e.clientY - st.lastY) * 0.4)); st.last = e.clientX; st.lastY = e.clientY; };
    hit.onpointerup = () => { st.drag = false; hit.style.cursor = 'grab'; };
    hit.ondblclick = () => { st.yaw = -22; st.pitch = 8; };
    if (st.lazy) {
      hit.onpointerenter = () => { st.hover = true; st.auto = true; if (!st.raf) st.raf = requestAnimationFrame(frame); };
      hit.onpointerleave = () => { st.hover = false; st.auto = false; };
    }
    function frame() {
      if (!cv.isConnected) { st.raf = 0; return; }
      const t = (performance.now() - st.t0) / 1000;
      if (st.auto) st.yaw += 0.35;
      const cp = st.elytra && !st.wing && st.capeImg ? window.COS3D?.models.capes?.[st.capeId] : null;
      st.spread += ((st.elytra === 'fly' ? 1 : 0) - st.spread) * 0.08;
      const sp = st.spread;
      if (cp && st.elyId !== st.capeId) { st.elyId = st.capeId; st.elyImg = new Image(); st.elyImg.crossOrigin = 'anonymous'; st.elyImg.src = `assets/cosmetics/elytra/${st.capeId}.png`; }
      const mot = st.wing ? prepare(st.wing) : cp ? prepare(COS3D.models.elytra[cp[0]]) : null;
      const dt = Math.min(0.1, Math.max(0, t - (st.lastT ?? t))); st.lastT = t;
      const gl = mot?.glide || [18, 0.8, 0.3, 0.075, 5];
      st.ph = (st.ph || 0) + dt * ((st.elytra ? 1.6 : 2.4) * (1 - sp) + gl[1] * Math.PI * 2 * sp);
      const ws = (() => { const w0 = 0.5 + 0.5 * Math.sin(st.ph * 0.16); return w0 * w0 * (3 - 2 * w0); })();
      const gAmp = gl[0] * (1 - Math.min(1, gl[2] * 2) * (1 - ws)) * (st.wing && st.wingId === 'phoenix' ? st.flap / 100 : 1);
      const pose = st.elytra && (st.wing || cp) ? { elytra: !!cp, img: cp ? st.elyImg : null, fold: st.wing ? 1 - sp : 0, x: 0.26 + 0.09 * sp, y: 0, z: -0.26 - 1.2 * sp, dy: 0, bend: 0.5 + 0.5 * sp, flex: 0.35 + 0.9 * sp, flexPhase: st.ph, beat: cp ? gAmp * sp : 0, lag: gl[3], colors: cp ? cp.slice(1).map((c) => [0, 2, 4].map((i) => parseInt(c.slice(i, i + 2), 16) / 255)) : null } : null;
      const models = [st.aura, st.back, st.wing, st.hat, st.face, st.pet, cp && COS3D.models.elytra[cp[0]]].filter(Boolean).map(prepare);
      const w = models.find((m) => m.wing);
      const H = cv.height / (1 + padT + padB); const base = (H / 58) * (opt.zoom || 1);
      const span = models.reduce((r, m) => Math.max(r, reach(m, -22)), 9);
      const pref = st.aura || st.pet ? 0.84 : w || (cp && st.elytra === 'fly') ? 0.8 : 1;
      const want = Math.min(pref, Math.max(pref * (opt.shrink || 0.9), (cv.width * 0.5) / span / base));
      st.fit += (want - st.fit) * 0.15;
      if (opt.clip) {
        const room = H * (0.58 + padT) - Math.max(0, opt.clip()) * (cv.height / (cv.clientHeight || cv.height));
        const up = models.reduce((r, m) => Math.max(r, rise(m, st.pitch)), 22);
        st.fit = Math.min(st.fit, Math.max(pref * 0.5, room / up / base));
      }
      const sc = base * st.fit;
      const drop = Math.max(0, base * pref - sc) * (opt.feet ?? 0);
      const o = { models, t, pose, flap: w ? (pose ? { base: 44 - 41 * sp + (gl[4] - 3) * sp, amp: 2 + (gAmp - 2) * sp, phase: st.ph, lag: 0.075 + (gl[3] - 0.075) * sp, skew: 0.4 * sp } : { base: w.flap[1] * 0.55, amp: w.flap[1] * 0.62, phase: st.ph }) : null, skin: st.skin, skinQuads: st.skin ? quadsFor(st.slim, legacyOf(st.skin)) : null, cape: st.capeImg, yaw: st.yaw, pitch: st.pitch, scale: sc, cx: cv.width / 2, cy: H * (0.58 + padT) + drop, lift: 12, wingShift: st.capeImg && !pose ? 1.4 : 0.4, backShift: st.capeImg && !pose ? 1.2 : 0, capeAnim: st.capeAnim, emote: null };
      if (st.emote) { const et = (performance.now() - st.emote.t0) / 1000; o.emote = st.emote.until && et > st.emote.until ? null : emotePose(st.emote.def, et); if (!o.emote) { st.emote = null; st.onEmoteEnd?.(); } }
      try { render(cv, o); } catch (e) { o.skin = null; o.cape = null; st.skin = null; st.capeImg = null; try { render(cv, o); } catch {  } }
      st.raf = st.lazy && !st.drag && !st.hover ? 0 : requestAnimationFrame(frame);
    }
    return {
      st,
      set(o) {
        if ('skin' in o) st.skin = o.skin || null;
        if ('slim' in o) st.slim = !!o.slim;
        if ('flap' in o) st.flap = o.flap ?? 100;
        if ('wingId' in o) st.wingId = o.wingId || '';
        if ('elytra' in o) st.elytra = o.elytra || false;
        if ('capeId' in o) st.capeId = o.capeId || '';
        if ('cape' in o) st.capeImg = o.cape || null;
        if ('capeAnim' in o) st.capeAnim = o.capeAnim || null;
        if ('wing' in o) st.wing = o.wing || null;
        if ('hat' in o) st.hat = o.hat || null;
        for (const k of ['pet', 'aura', 'back', 'face']) if (k in o) st[k] = o[k] || null;
        if ('emote' in o) st.emote = o.emote ? { def: o.emote, t0: performance.now(), until: o.emote.loop ? o.emote.len * 2 : 0 } : null;
        if (!st.raf) st.raf = requestAnimationFrame(frame);
      },
    };
  }
  window.Model3D = { draw, player };
})();
