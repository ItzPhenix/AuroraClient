const Tx = require('../../renderer/i18n');
const crypto = require('crypto');
const S = require('./store');
const U = require('./util');

const CLIENT_ID = '9e6c7002-e974-4e67-b171-789ee73aa32d';
const SCOPE = 'XboxLive.signin offline_access';
const TENANT = 'https://login.microsoftonline.com/consumers/oauth2/v2.0';

function select(id) {
  S.get().selectedAccount = id;
  S.save();
}

function remove(id) {
  const cfg = S.get();
  cfg.accounts = cfg.accounts.filter((a) => a.id !== id);
  if (cfg.selectedAccount === id) cfg.selectedAccount = cfg.accounts[0]?.id || null;
  S.save();
}

async function form(url, data) {
  const r = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'User-Agent': U.UA },
    body: new URLSearchParams(data),
  });
  return { ok: r.ok, status: r.status, json: await r.json().catch(() => ({})) };
}

async function postJson(url, body) {
  const r = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json', 'User-Agent': U.UA },
    body: JSON.stringify(body),
  });
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(j.errorMessage || j.error || Tx`HTTP ${r.status} bei ${url}`);
  return j;
}

async function minecraftLogin(msAccess) {
  const xbl = await postJson('https://user.auth.xboxlive.com/user/authenticate', {
    Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: 'd=' + msAccess },
    RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT',
  });
  const xsts = await postJson('https://xsts.auth.xboxlive.com/xsts/authorize', {
    Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.Token] },
    RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT',
  });
  const uhs = xsts.DisplayClaims.xui[0].uhs;
  const mc = await postJson('https://api.minecraftservices.com/authentication/login_with_xbox', {
    identityToken: `XBL3.0 x=${uhs};${xsts.Token}`,
  });
  const pr = await fetch('https://api.minecraftservices.com/minecraft/profile', {
    headers: { Authorization: 'Bearer ' + mc.access_token, 'User-Agent': U.UA },
  });
  if (pr.status === 404) {
    throw new Error(Tx('Zu diesem Microsoft-Konto gibt es kein Minecraft-Java-Profil (Fehler 404). Entweder besitzt du Minecraft: Java Edition mit diesem Konto nicht, oder du hast noch keinen Profilnamen angelegt. Melde dich einmal auf minecraft.net mit dem Konto an und leg dort dein Profil an. Oder nimm das Konto, mit dem du Minecraft gekauft hast.'));
  }
  if (!pr.ok) throw new Error(Tx`Minecraft-Profil konnte nicht geladen werden (HTTP ${pr.status}).`);
  const prof = await pr.json();
  return { name: prof.name, uuid: prof.id, accessToken: mc.access_token, expires: Date.now() + mc.expires_in * 1000 - 60000 };
}

const REDIRECT = 'https://login.microsoftonline.com/common/oauth2/nativeclient';

async function msLoginWindow(openAuth) {
  const verifier = crypto.randomBytes(32).toString('base64url');
  const challenge = crypto.createHash('sha256').update(verifier).digest('base64url');
  const state = crypto.randomBytes(8).toString('hex');
  const url = `${TENANT}/authorize?` + new URLSearchParams({
    client_id: CLIENT_ID, response_type: 'code', redirect_uri: REDIRECT, scope: SCOPE, response_mode: 'query',
    prompt: 'select_account', code_challenge: challenge, code_challenge_method: 'S256', state,
  });
  const res = await openAuth(url, REDIRECT);
  if (!res) throw new Error(Tx('Anmeldung abgebrochen'));
  const fallback = (msg) => Object.assign(new Error(msg), { fallback: true });
  if (res.problem) throw fallback(Tx('Redirect nicht freigegeben: ') + res.problem);
  const u = new URL(res.url);
  const err = u.searchParams.get('error');
  if (err) {
    const msg = u.searchParams.get('error_description') || err;
    if (err === 'access_denied') throw new Error(Tx('Anmeldung abgebrochen'));
    throw fallback(msg);
  }
  if (u.searchParams.get('state') !== state) throw new Error(Tx('Anmeldung ungültig (state)'));
  const r = await form(`${TENANT}/token`, {
    grant_type: 'authorization_code', client_id: CLIENT_ID, code: u.searchParams.get('code'), redirect_uri: REDIRECT, code_verifier: verifier, scope: SCOPE,
  });
  if (!r.ok) throw fallback(r.json.error_description || r.json.error || Tx('Token-Austausch fehlgeschlagen'));
  return r.json;
}

async function msLoginDevice(emit, openDevice) {
  const cid = CLIENT_ID;
  const dc = (await form(`${TENANT}/devicecode`, { client_id: cid, scope: SCOPE })).json;
  if (!dc.device_code) throw new Error(dc.error_description || Tx('Gerätecode konnte nicht angefordert werden'));
  emit('ms-code', { code: dc.user_code, url: dc.verification_uri });
  if (openDevice) { try { openDevice('https://www.microsoft.com/link?otc=' + encodeURIComponent(dc.user_code)); } catch {  } }
  const until = Date.now() + dc.expires_in * 1000;
  let tok;
  let wait = dc.interval || 5;
  while (Date.now() < until) {
    await U.sleep(wait * 1000);
    const r = await form(`${TENANT}/token`, {
      grant_type: 'urn:ietf:params:oauth:grant-type:device_code', client_id: cid, device_code: dc.device_code,
    });
    if (r.ok) { tok = r.json; break; }
    if (r.json.error === 'slow_down') wait += 5;
    if (r.json.error !== 'authorization_pending' && r.json.error !== 'slow_down') throw new Error(r.json.error_description || r.json.error);
  }
  if (!tok) throw new Error(Tx('Anmeldung abgelaufen'));
  if (openDevice) { try { openDevice(null); } catch {  } }
  return tok;
}

async function msLogin(emit, hooks = {}) {
  let tok = null;
  if (hooks.openAuth) {
    try { tok = await msLoginWindow(hooks.openAuth); } catch (e) { if (!e.fallback) throw e; emit('ms-fallback', { reason: e.message }); }
  }
  if (!tok) tok = await msLoginDevice(emit, hooks.openDevice);
  const mc = await minecraftLogin(tok.access_token);
  const cfg = S.get();
  const id = 'ms-' + mc.uuid;
  cfg.accounts = cfg.accounts.filter((a) => a.id !== id);
  cfg.accounts.push({ id, type: 'msa', name: mc.name, uuid: mc.uuid, accessToken: mc.accessToken, expires: mc.expires, refreshToken: tok.refresh_token });
  select(id);
}

async function forLaunch(acc, force = false) {
  if (force || !acc.accessToken || acc.expires < Date.now()) {
    const cid = CLIENT_ID;
    const r = await form(`${TENANT}/token`, { grant_type: 'refresh_token', client_id: cid, refresh_token: acc.refreshToken, scope: SCOPE });
    if (!r.ok && (r.status >= 500 || r.status === 429)) throw new Error(Tx('Microsoft ist gerade nicht erreichbar. Bitte versuche es gleich noch einmal.'));
    if (!r.ok) throw new Error(Tx('Deine Microsoft-Sitzung ist abgelaufen. Bitte melde dich neu an.'));
    const mc = await minecraftLogin(r.json.access_token);
    Object.assign(acc, { accessToken: mc.accessToken, expires: mc.expires, name: mc.name, refreshToken: r.json.refresh_token || acc.refreshToken });
    S.save();
  }
  return { name: acc.name, uuid: acc.uuid, token: acc.accessToken, type: 'msa' };
}

module.exports = { remove, select, msLogin, forLaunch };
