const path = require('path');
const os = require('os');
const fs = require('fs');

const root = process.env.AURORA_HOME ||
  (process.platform === 'win32'
    ? path.join(process.env.APPDATA || os.homedir(), 'AuroraClient')
    : process.platform === 'darwin'
      ? path.join(os.homedir(), 'Library', 'Application Support', 'AuroraClient')
      : path.join(os.homedir(), '.auroraclient'));
const j = (...a) => path.join(root, ...a);

fs.mkdirSync(j('cache'), { recursive: true });

module.exports = {
  root,
  libraries: j('libraries'),
  assets: j('assets'),
  versions: j('versions'),
  runtime: j('runtime'),
  instances: j('instances'),
  config: j('config.json'),
  manifestFile: j('cache', 'version_manifest.json'),
  runtimeIndex: j('cache', 'java_runtimes.json'),
  versionDir: (id) => j('versions', id),
  versionJson: (id) => j('versions', id, id + '.json'),
  versionJar: (id) => j('versions', id, id + '.jar'),
  natives: (id) => j('versions', id, 'natives'),
  instance: (id) => j('instances', id),
  runtimeDir: (c) => j('runtime', c),
};
