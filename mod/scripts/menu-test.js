const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { prepare } = require('./test-instance');
(async () => {
  const { exe, args, gameDir } = await prepare({ jvm: ['-Daurora.boost.menutest=true'] });
  const child = spawn(exe, args, { cwd: gameDir });
  const lines = [];
  const on = (d) => { for (const l of d.toString().split(/\r?\n/)) if (/MENUTEST/.test(l)) { lines.push(l); console.log(l.replace(/.*MENUTEST/, 'MENUTEST').slice(0, 220)); } };
  child.stdout.on('data', on); child.stderr.on('data', on);
  await new Promise((r) => child.on('exit', r));
})();
