const SEG = 60000;
const HALF = SEG / 2;
let stream = null;
let recs = [];
let timer = null;

const mime = ['video/webm;codecs=vp9,opus', 'video/webm;codecs=vp8,opus', 'video/webm'].find((m) => MediaRecorder.isTypeSupported(m));

function begin() {
  const rec = new MediaRecorder(stream, { mimeType: mime, videoBitsPerSecond: 4_000_000, audioBitsPerSecond: 128_000 });
  const o = { rec, chunks: [], start: Date.now() };
  rec.ondataavailable = (e) => { if (e.data && e.data.size) o.chunks.push(e.data); };
  rec.start(1000);
  recs.push(o);
}

function rotate() {
  begin();
  const now = Date.now();
  recs = recs.filter((o) => {
    if (now - o.start < SEG + 2000) return true;
    try { o.rec.stop(); } catch {  }
    return false;
  });
}

async function start() {
  if (stream) return;
  stream = await navigator.mediaDevices.getDisplayMedia({ video: { frameRate: 30 }, audio: true });
  stream.getVideoTracks()[0].addEventListener('ended', stop);
  begin();
  timer = setInterval(rotate, HALF);
  aurora.invoke('clip:state', { recording: true }).catch(() => {});
}

function stop() {
  clearInterval(timer);
  for (const o of recs) { try { o.rec.stop(); } catch {  } }
  recs = [];
  if (stream) stream.getTracks().forEach((t) => t.stop());
  stream = null;
  aurora.invoke('clip:state', { recording: false }).catch(() => {});
}

async function save() {
  if (!stream || !recs.length) return aurora.invoke('clip:saved', null);
  const o = recs.reduce((a, b) => (a.start < b.start ? a : b));
  const done = new Promise((r) => setTimeout(r, 400));
  try { o.rec.requestData(); } catch {  }
  await done;
  const blob = new Blob(o.chunks, { type: 'video/webm' });
  const buf = new Uint8Array(await blob.arrayBuffer());
  return aurora.invoke('clip:saved', buf, Math.round((Date.now() - o.start) / 1000));
}

aurora.on('clip-cmd', async (cmd) => {
  try {
    if (cmd === 'start') await start();
    else if (cmd === 'stop') stop();
    else if (cmd === 'save') await save();
  } catch (e) { aurora.invoke('clip:error', String(e && e.message || e)).catch(() => {}); }
});
aurora.invoke('clip:ready').catch(() => {});
