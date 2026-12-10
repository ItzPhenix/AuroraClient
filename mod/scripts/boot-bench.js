const { spawn } = require('child_process');
const { prepare } = require('./test-instance');
(async () => {
  const runs = Number(process.env.RUNS || 3);
  const extra = (process.env.BOOT_JVM || '').split(' ').filter(Boolean);
  const { exe, args, gameDir } = await prepare({ jvm: ['-Daurora.boost.styletest=-', '-Daurora.boost.styletest.boot=1', ...extra] });
  const res = [];
  for (let i = 0; i < runs; i++) {
    const t0 = Date.now();
    const child = spawn(exe, args, { cwd: gameDir });
    let up = null;
    const on = (d) => { const m = /STYLETEST BOOT (\d+)/.exec(d.toString()); if (m && up === null) up = { wall: Date.now() - t0, jvm: Number(m[1]) }; };
    child.stdout.on('data', on); child.stderr.on('data', on);
    await new Promise((r) => child.on('exit', r));
    res.push(up);
    console.log('run', i, JSON.stringify(up), 'exit after', Date.now() - t0);
  }
  console.log('RESULT', JSON.stringify(res));
})().catch((e) => console.error(e));
