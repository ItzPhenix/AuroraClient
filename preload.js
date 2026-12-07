const { contextBridge, ipcRenderer, webUtils } = require('electron');

contextBridge.exposeInMainWorld('aurora', {
  lang: ipcRenderer.sendSync('lang:current'),
  async invoke(channel, ...args) {
    const r = await ipcRenderer.invoke(channel, ...args);
    if (!r.ok) throw new Error(r.error);
    return r.data;
  },
  pathFor(file) { try { return webUtils.getPathForFile(file) || ''; } catch { return ''; } },
  send(channel, data) { ipcRenderer.send(channel, data); },
  on(channel, cb) {
    const h = (_e, d) => cb(d);
    ipcRenderer.on(channel, h);
    return () => ipcRenderer.removeListener(channel, h);
  },
});
