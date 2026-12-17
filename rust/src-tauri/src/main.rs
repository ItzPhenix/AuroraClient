#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod auth;
mod game;

use serde_json::{json, Value};
use std::path::PathBuf;
use std::sync::Mutex;
use tauri::Emitter;

const UA: &str = "AuroraClientRust/0.2 (custom-launcher; unofficial, not affiliated with Mojang or Microsoft)";

type Res = Result<Value, String>;
fn root() -> PathBuf {
    if let Ok(p) = std::env::var("AURORA_HOME") {
        return PathBuf::from(p);
    }
    dirs::config_dir().unwrap_or_else(|| PathBuf::from(".")).join("AuroraClientRust")
}
fn config_file() -> PathBuf { root().join("config.json") }
fn instance_dir(id: &str) -> PathBuf { root().join("instances").join(id) }
struct Store(Mutex<Value>);

fn defaults() -> Value {
    json!({
        "profiles": [], "selectedProfile": null, "accounts": [], "selectedAccount": null, "servers": [],
        "settings": { "minimizeOnLaunch": false, "defaultRam": 4096, "autoInstallMod": true }
    })
}

fn load_config() -> Value {
    let mut cfg = defaults();
    if let Ok(t) = std::fs::read_to_string(config_file()) {
        if let Ok(Value::Object(raw)) = serde_json::from_str::<Value>(&t) {
            for (k, v) in raw {
                if k == "settings" {
                    if let (Some(d), Some(r)) = (cfg["settings"].as_object_mut(), v.as_object()) {
                        for (sk, sv) in r { d.insert(sk.clone(), sv.clone()); }
                    }
                } else {
                    cfg[k.as_str()] = v;
                }
            }
        }
    }
    let mut servers: Vec<Value> = cfg["servers"].as_array().cloned().unwrap_or_default()
        .into_iter().filter(|s| s["id"] != "aurorasmp").collect();
    servers.insert(0, json!({ "id": "aurorasmp", "name": "AuroraSMP", "address": "mc.irgendwas.net", "pinned": true }));
    cfg["servers"] = Value::Array(servers);
    cfg
}

fn save_config(cfg: &Value) -> Result<(), String> {
    std::fs::create_dir_all(root()).map_err(|e| e.to_string())?;
    std::fs::write(config_file(), serde_json::to_string_pretty(cfg).unwrap()).map_err(|e| e.to_string())
}
fn rid(n: usize) -> String {
    use rand::Rng;
    let mut r = rand::thread_rng();
    (0..n).map(|_| format!("{:02x}", r.gen::<u8>())).collect()
}

fn slug(s: &str) -> String {
    let mut out = String::new();
    let mut dash = false;
    for c in s.to_lowercase().chars() {
        if c.is_ascii_alphanumeric() { out.push(c); dash = false; } else if !dash && !out.is_empty() { out.push('-'); dash = true; }
    }
    let t: String = out.trim_matches('-').chars().take(24).collect();
    if t.is_empty() { "profil".into() } else { t }
}

fn now_ms() -> u64 {
    std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).map(|d| d.as_millis() as u64).unwrap_or(0)
}

fn recommended_ram() -> u64 {
    let gb = total_ram() as f64 / 1073741824.0;
    if gb <= 6.0 { 2048 } else if gb <= 10.0 { 3072 } else if gb <= 18.0 { 4096 } else { 6144 }
}

#[cfg(windows)]
fn total_ram() -> u64 {
    #[repr(C)]
    struct MemStatus { len: u32, load: u32, total: u64, avail: u64, tpf: u64, apf: u64, tv: u64, av: u64, ext: u64 }
    extern "system" { fn GlobalMemoryStatusEx(b: *mut MemStatus) -> i32; }
    let mut m = MemStatus { len: std::mem::size_of::<MemStatus>() as u32, load: 0, total: 0, avail: 0, tpf: 0, apf: 0, tv: 0, av: 0, ext: 0 };
    unsafe { if GlobalMemoryStatusEx(&mut m) != 0 { return m.total; } }
    8 * 1073741824
}
#[cfg(not(windows))]
fn total_ram() -> u64 {
    std::fs::read_to_string("/proc/meminfo").ok()
        .and_then(|t| t.lines().find(|l| l.starts_with("MemTotal")).and_then(|l| l.split_whitespace().nth(1)?.parse::<u64>().ok()))
        .map(|kb| kb * 1024).unwrap_or(8 * 1073741824)
}

async fn get_json(url: &str) -> Result<Value, String> {
    let c = reqwest::Client::builder().user_agent(UA).build().map_err(|e| e.to_string())?;
    let r = c.get(url).send().await.map_err(|e| e.to_string())?;
    if !r.status().is_success() { return Err(format!("HTTP {} bei {}", r.status().as_u16(), url)); }
    r.json::<Value>().await.map_err(|e| e.to_string())
}

fn arg_str(a: &[Value], i: usize) -> String { a.get(i).and_then(|v| v.as_str()).unwrap_or("").to_string() }

fn profile_by_id<'a>(cfg: &'a Value, id: &str) -> Result<&'a Value, String> {
    cfg["profiles"].as_array().and_then(|p| p.iter().find(|x| x["id"] == id)).ok_or_else(|| "Profil nicht gefunden".to_string())
}
async fn manifest() -> Result<Value, String> {
    let cache = root().join("cache").join("version_manifest.json");
    match get_json("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").await {
        Ok(m) => {
            let _ = std::fs::create_dir_all(cache.parent().unwrap());
            let _ = std::fs::write(&cache, m.to_string());
            Ok(m)
        }
        Err(e) => std::fs::read_to_string(&cache).ok().and_then(|t| serde_json::from_str(&t).ok()).ok_or(e),
    }
}
fn loaders(profile: &Value, ty: &str) -> Option<Vec<String>> {
    match ty {
        "mod" => {
            let l = profile["loader"].as_str().unwrap_or("fabric");
            Some(if l == "quilt" { vec!["quilt".into(), "fabric".into()] } else { vec![l.into()] })
        }
        "shader" => Some(vec!["iris".into(), "optifine".into()]),
        _ => None,
    }
}

async fn mods_search(profile: &Value, o: &Value) -> Res {
    let ty = o["type"].as_str().unwrap_or("mod");
    if ty == "mod" && profile["loader"] == "vanilla" { return Ok(json!({ "hits": [], "total": 0, "needsLoader": true })); }
    let mut facets = vec![json!([format!("project_type:{ty}")])];
    if ty != "modpack" { facets.push(json!([format!("versions:{}", profile["mc"].as_str().unwrap_or(""))])); }
    if let Some(l) = loaders(profile, ty) { facets.push(Value::Array(l.iter().map(|x| json!(format!("categories:{x}"))).collect())); }
    if let Some(c) = o["category"].as_str().filter(|c| !c.is_empty()) { facets.push(json!([format!("categories:{c}")])); }
    let q = [
        ("query", o["query"].as_str().unwrap_or("").to_string()),
        ("facets", Value::Array(facets).to_string()),
        ("limit", "20".to_string()),
        ("offset", o["offset"].as_u64().unwrap_or(0).to_string()),
        ("index", o["sort"].as_str().unwrap_or("relevance").to_string()),
    ];
    let c = reqwest::Client::builder().user_agent(UA).build().map_err(|e| e.to_string())?;
    let r: Value = c.get("https://api.modrinth.com/v2/search").query(&q).send().await.map_err(|e| e.to_string())?
        .json().await.map_err(|e| e.to_string())?;
    let hits: Vec<Value> = r["hits"].as_array().cloned().unwrap_or_default().iter().map(|h| json!({
        "id": h["project_id"], "slug": h["slug"], "title": h["title"], "description": h["description"], "icon": h["icon_url"],
        "downloads": h["downloads"], "author": h["author"], "categories": h["display_categories"]
    })).collect();
    Ok(json!({ "total": r["total_hits"], "hits": hits }))
}
async fn server_status(address: &str) -> Res {
    match get_json(&format!("https://api.mcsrvstat.us/3/{address}")).await {
        Ok(j) => {
            let motd = j["motd"]["clean"].as_array().map(|a| a.iter().filter_map(|x| x.as_str()).collect::<Vec<_>>().join(" ")).unwrap_or_default();
            Ok(json!({ "online": j["online"].as_bool().unwrap_or(false), "players": j["players"], "version": j["version"].as_str().unwrap_or(""), "motd": motd.trim(), "icon": j["icon"] }))
        }
        Err(_) => Ok(json!({ "online": false })),
    }
}

async fn news() -> Res {
    let j = get_json("https://launchercontent.mojang.com/v2/javaPatchNotes.json").await?;
    let v: Vec<Value> = j["entries"].as_array().cloned().unwrap_or_default().iter().take(9).map(|e| json!({
        "title": e["title"], "version": e["version"], "type": e["type"], "date": e["date"], "text": e["shortText"],
        "image": e["image"]["url"].as_str().map(|u| format!("https://launchercontent.mojang.com{u}"))
    })).collect();
    Ok(Value::Array(v))
}
fn copy_dir(src: &std::path::Path, dst: &std::path::Path) -> std::io::Result<()> {
    std::fs::create_dir_all(dst)?;
    for e in std::fs::read_dir(src)? {
        let e = e?;
        let to = dst.join(e.file_name());
        if e.file_type()?.is_dir() { copy_dir(&e.path(), &to)?; } else { std::fs::copy(e.path(), to)?; }
    }
    Ok(())
}

fn list_mods(id: &str) -> Value {
    let dir = instance_dir(id).join("mods");
    let mut out = vec![];
    if let Ok(rd) = std::fs::read_dir(&dir) {
        for e in rd.flatten() {
            let n = e.file_name().to_string_lossy().to_string();
            if n.ends_with(".jar") || n.ends_with(".jar.disabled") {
                out.push(json!({ "file": n, "enabled": n.ends_with(".jar"), "title": n.trim_end_matches(".disabled").trim_end_matches(".jar") }));
            }
        }
    }
    Value::Array(out)
}
async fn dispatch(app: &tauri::AppHandle, store: &Store, channel: &str, a: Vec<Value>) -> Res {
    let cfg_snapshot = || store.0.lock().unwrap().clone();
    match channel {
        "state" => {
            let mut cfg = cfg_snapshot();
            if cfg["profiles"].as_array().map(|p| p.is_empty()).unwrap_or(true) {
                if let Ok(man) = manifest().await {
                    let id = format!("standard-{}", rid(2));
                    cfg["profiles"] = json!([{
                        "id": id, "name": "Aurora Standard", "mc": man["latest"]["release"], "loader": "fabric", "loaderVersion": null,
                        "ram": recommended_ram(), "jvmPreset": "performance", "jvmArgs": "", "width": 0, "height": 0, "javaPath": "",
                        "color": "#8b5cf6", "lastPlayed": null, "created": now_ms()
                    }]);
                    cfg["selectedProfile"] = json!(id);
                    save_config(&cfg)?;
                    *store.0.lock().unwrap() = cfg.clone();
                }
            }
            cfg["running"] = json!(game::is_running());
            if let Some(accs) = cfg["accounts"].as_array_mut() {
                for a in accs { if let Some(o) = a.as_object_mut() { o.remove("accessToken"); o.remove("refreshToken"); } }
            }
            cfg["sys"] = json!({
                "ram": total_ram(), "cpus": std::thread::available_parallelism().map(|n| n.get()).unwrap_or(4),
                "platform": std::env::consts::OS.replace("macos", "darwin"), "data": root().to_string_lossy(), "recommendedRam": recommended_ram()
            });
            Ok(cfg)
        }
        "versions" => {
            let m = manifest().await?;
            let v: Vec<Value> = m["versions"].as_array().cloned().unwrap_or_default().iter().map(|x| json!({ "id": x["id"], "type": x["type"] })).collect();
            Ok(json!({ "latest": m["latest"], "versions": v }))
        }
        "loader-versions" => {
            let (loader, mc) = (arg_str(&a, 0), arg_str(&a, 1));
            let base = if loader == "quilt" { "https://meta.quiltmc.org/v3" } else { "https://meta.fabricmc.net/v2" };
            let list = get_json(&format!("{base}/versions/loader/{mc}")).await?;
            Ok(Value::Array(list.as_array().cloned().unwrap_or_default().iter().map(|x| json!({ "version": x["loader"]["version"], "stable": x["loader"]["stable"] != false })).collect()))
        }
        "open-path" => {
            let p = arg_str(&a, 0);
            let path = if p.is_empty() { root() } else { PathBuf::from(p) };
            std::fs::create_dir_all(&path).ok();
            opener::open(path).map_err(|e| e.to_string())?;
            Ok(Value::Null)
        }
        "open-url" => {
            let u = arg_str(&a, 0);
            if !u.starts_with("https://") { return Err("Nur https-Links werden geöffnet".into()); }
            opener::open(u).map_err(|e| e.to_string())?;
            Ok(Value::Null)
        }
        "open-licenses" => {
            use tauri::Manager;
            let p = app.path().resolve("legal/THIRD_PARTY_LICENSES.md", tauri::path::BaseDirectory::Resource).map_err(|e| e.to_string())?;
            opener::open(p).map_err(|e| e.to_string())?;
            Ok(Value::Null)
        }
        "app:version" => Ok(json!(env!("CARGO_PKG_VERSION"))),
        "news" => news().await,
        "servers:status" => server_status(&arg_str(&a, 0)).await,
        "servers:add" => {
            let address = arg_str(&a, 1).trim().to_string();
            if address.is_empty() { return Err("Bitte eine Serveradresse eingeben".into()); }
            let name = arg_str(&a, 0).trim().to_string();
            let mut cfg = store.0.lock().unwrap();
            cfg["servers"].as_array_mut().unwrap().push(json!({ "id": rid(3), "name": if name.is_empty() { address.clone() } else { name }, "address": address }));
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "servers:remove" => {
            let id = arg_str(&a, 0);
            let mut cfg = store.0.lock().unwrap();
            cfg["servers"].as_array_mut().unwrap().retain(|s| s["id"] != id.as_str());
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "settings:save" => {
            let mut cfg = store.0.lock().unwrap();
            if let Some(patch) = a.get(0).and_then(|v| v.as_object()) {
                for (k, v) in patch { cfg["settings"][k.as_str()] = v.clone(); }
            }
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "profile:select" => {
            let mut cfg = store.0.lock().unwrap();
            cfg["selectedProfile"] = json!(arg_str(&a, 0));
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "profile:save" => {
            let p = a.get(0).cloned().unwrap_or(Value::Null);
            if p["mc"].as_str().unwrap_or("").is_empty() { return Err("Bitte eine Minecraft-Version wählen".into()); }
            let name = p["name"].as_str().unwrap_or("").trim().to_string();
            if name.is_empty() { return Err("Bitte einen Namen eingeben".into()); }
            let mut cfg = store.0.lock().unwrap();
            let existing = p["id"].as_str().and_then(|id| cfg["profiles"].as_array().unwrap().iter().position(|x| x["id"] == id));
            let id = if let Some(i) = existing {
                let cur = &mut cfg["profiles"][i];
                for (k, v) in p.as_object().unwrap() { cur[k.as_str()] = v.clone(); }
                cur["id"].as_str().unwrap().to_string()
            } else {
                let id = format!("{}-{}", slug(&name), rid(2));
                let mut np = json!({ "color": "#8b5cf6", "lastPlayed": null, "created": now_ms() });
                for (k, v) in p.as_object().unwrap() { np[k.as_str()] = v.clone(); }
                np["id"] = json!(id);
                cfg["profiles"].as_array_mut().unwrap().push(np);
                if cfg["selectedProfile"].is_null() { cfg["selectedProfile"] = json!(id); }
                id
            };
            std::fs::create_dir_all(instance_dir(&id)).map_err(|e| e.to_string())?;
            save_config(&cfg)?;
            Ok(json!(id))
        }
        "profile:delete" => {
            let id = arg_str(&a, 0);
            let mut cfg = store.0.lock().unwrap();
            cfg["profiles"].as_array_mut().unwrap().retain(|p| p["id"] != id.as_str());
            if cfg["selectedProfile"] == id.as_str() { cfg["selectedProfile"] = cfg["profiles"][0]["id"].clone(); }
            if a.get(1).and_then(|v| v.as_bool()).unwrap_or(false) { let _ = std::fs::remove_dir_all(instance_dir(&id)); }
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "profile:duplicate" => {
            let id = arg_str(&a, 0);
            let mut cfg = store.0.lock().unwrap();
            let mut copy = profile_by_id(&cfg, &id)?.clone();
            let name = format!("{} (Kopie)", copy["name"].as_str().unwrap_or("Profil"));
            let nid = format!("{}-{}", slug(copy["name"].as_str().unwrap_or("profil")), rid(2));
            copy["name"] = json!(name); copy["id"] = json!(nid); copy["lastPlayed"] = Value::Null; copy["created"] = json!(now_ms());
            if instance_dir(&id).exists() { copy_dir(&instance_dir(&id), &instance_dir(&nid)).map_err(|e| e.to_string())?; }
            cfg["profiles"].as_array_mut().unwrap().push(copy);
            save_config(&cfg)?;
            Ok(json!(nid))
        }
        "profile:folder" => {
            let id = arg_str(&a, 0);
            let sub = arg_str(&a, 1);
            let dir = if sub.is_empty() { instance_dir(&id) } else { instance_dir(&id).join(sub.replace("..", "")) };
            std::fs::create_dir_all(&dir).ok();
            opener::open(dir).map_err(|e| e.to_string())?;
            Ok(Value::Null)
        }
        "account:select" => {
            let mut cfg = store.0.lock().unwrap();
            cfg["selectedAccount"] = json!(arg_str(&a, 0));
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "account:remove" => {
            let id = arg_str(&a, 0);
            let mut cfg = store.0.lock().unwrap();
            cfg["accounts"].as_array_mut().unwrap().retain(|x| x["id"] != id.as_str());
            if cfg["selectedAccount"] == id.as_str() { cfg["selectedAccount"] = cfg["accounts"][0]["id"].clone(); }
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "mods:search" => {
            let cfg = cfg_snapshot();
            let p = profile_by_id(&cfg, &arg_str(&a, 0))?.clone();
            mods_search(&p, a.get(1).unwrap_or(&Value::Null)).await
        }
        "mods:installed" => Ok(list_mods(&arg_str(&a, 0))),
        "account:msLogin" => {
            let (s, refresh) = auth::device_login(app).await?;
            let id = format!("ms-{}", s.uuid);
            let mut cfg = store.0.lock().unwrap();
            let accs = cfg["accounts"].as_array_mut().unwrap();
            accs.retain(|x| x["id"] != id.as_str());
            accs.push(json!({ "id": id, "type": "msa", "name": s.name, "uuid": s.uuid, "accessToken": s.access_token, "expires": s.expires, "refreshToken": refresh }));
            cfg["selectedAccount"] = json!(id);
            save_config(&cfg)?;
            Ok(Value::Null)
        }
        "game:launch" => {
            let pid = arg_str(&a, 0);
            let server = arg_str(&a, 1);
            if game::is_running() { return Err("Es läuft bereits ein Spiel".into()); }
            let cfg = cfg_snapshot();
            let profile = profile_by_id(&cfg, &pid)?.clone();
            let sel = cfg["selectedAccount"].as_str().unwrap_or("").to_string();
            let acc = cfg["accounts"].as_array().and_then(|l| l.iter().find(|x| x["id"] == sel.as_str())).cloned()
                .ok_or("Bitte melde dich zuerst mit deinem Microsoft-Konto an (Einstellungen)")?;
            let session = if acc["accessToken"].as_str().unwrap_or("").is_empty() || acc["expires"].as_u64().unwrap_or(0) < now_ms() {
                let (s, rt) = auth::refresh(acc["refreshToken"].as_str().unwrap_or("")).await?;
                let mut c = store.0.lock().unwrap();
                if let Some(x) = c["accounts"].as_array_mut().and_then(|l| l.iter_mut().find(|x| x["id"] == sel.as_str())) {
                    x["accessToken"] = json!(s.access_token); x["expires"] = json!(s.expires); x["name"] = json!(s.name); x["refreshToken"] = json!(rt);
                }
                save_config(&c)?;
                s
            } else {
                auth::Session {
                    name: acc["name"].as_str().unwrap_or("").to_string(), uuid: acc["uuid"].as_str().unwrap_or("").to_string(),
                    access_token: acc["accessToken"].as_str().unwrap_or("").to_string(), expires: acc["expires"].as_u64().unwrap_or(0),
                }
            };
            {
                let mut c = store.0.lock().unwrap();
                if let Some(p) = c["profiles"].as_array_mut().and_then(|l| l.iter_mut().find(|x| x["id"] == pid.as_str())) { p["lastPlayed"] = json!(now_ms()); }
                save_config(&c)?;
            }
            let app2 = app.clone();
            let cfg2 = cfg_snapshot();
            tauri::async_runtime::spawn(async move {
                if let Err(e) = game::launch(app2.clone(), cfg2, profile, session, server).await {
                    let _ = app2.emit("toast-main", e.clone());
                    let _ = app2.emit("log", format!("Fehler: {e}"));
                    let _ = app2.emit("game-state", json!({ "state": "idle", "code": 1 }));
                }
            });
            Ok(Value::Null)
        }
        "game:stop" => { game::stop(); Ok(Value::Null) }
        "mods:featured" | "mods:bundled" => Ok(Value::Null),
        "screens:list" | "clips:list" => Ok(json!([])),
        "worlds:list" => Ok(json!({ "worlds": [], "backups": [] })),
        "update:check" => Ok(json!({ "available": false, "current": env!("CARGO_PKG_VERSION") })),
        "hub:state" => Ok(Value::Null),
        _ => {
            let _ = app;
            Err(format!("„{channel}“ gibt es in der Rust Edition noch nicht"))
        }
    }
}

#[tauri::command]
async fn api(app: tauri::AppHandle, store: tauri::State<'_, Store>, channel: String, args: Vec<Value>) -> Result<Value, ()> {
    Ok(match dispatch(&app, &store, &channel, args).await {
        Ok(d) => json!({ "ok": true, "data": d }),
        Err(e) => json!({ "ok": false, "error": e }),
    })
}

#[cfg(debug_assertions)]
fn selftest(app: tauri::AppHandle) {
    let Ok(spec) = std::env::var("AURORA_SELFTEST") else { return };
    let (mc, loader) = spec.split_once(':').unwrap_or((spec.as_str(), "vanilla"));
    let (mc, loader) = (mc.to_string(), loader.to_string());
    tauri::async_runtime::spawn(async move {
        let mc = if mc == "latest" { manifest().await.map(|m| m["latest"]["release"].as_str().unwrap_or("").to_string()).unwrap_or_default() } else { mc };
        let profile = json!({ "id": "selftest", "name": "Selftest", "mc": mc, "loader": loader, "loaderVersion": null, "ram": 2048, "jvmPreset": "balanced", "jvmArgs": "", "width": 854, "height": 480, "javaPath": "" });
        let session = auth::Session { name: "SelfTest".into(), uuid: "00000000000000000000000000000001".into(), access_token: "0".into(), expires: now_ms() + 3600000 };
        let a2 = app.clone();
        tauri::async_runtime::spawn(async move {
            tokio::time::sleep(std::time::Duration::from_secs(2400)).await;
            game::stop();
            tokio::time::sleep(std::time::Duration::from_secs(5)).await;
            a2.exit(0);
        });
        let r = game::launch(app.clone(), defaults(), profile, session, String::new()).await;
        eprintln!("SELFTEST RESULT {:?}", r);
        app.exit(0);
    });
}

fn main() {
    tauri::Builder::default()
        .setup(|app| {
            #[cfg(debug_assertions)]
            selftest(app.handle().clone());
            let _ = app;
            Ok(())
        })
        .manage(Store(Mutex::new(load_config())))
        .invoke_handler(tauri::generate_handler![api])
        .run(tauri::generate_context!())
        .expect("Aurora Client Rust Edition konnte nicht starten");
}
