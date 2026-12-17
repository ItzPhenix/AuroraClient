(function () {
  const T = window.__TAURI__;
  window.aurora = {
    async invoke(channel, ...args) {
      const r = await T.core.invoke('api', { channel, args });
      if (!r.ok) throw new Error(r.error);
      return r.data;
    },
    send(channel, data) { T.core.invoke('api', { channel, args: [data] }).catch(() => {}); },
    on(channel, cb) {
      let un = null, dead = false;
      T.event.listen(channel, (e) => cb(e.payload)).then((f) => { if (dead) f(); else un = f; });
      return () => { dead = true; if (un) un(); };
    },
  };
})();
