use serde_json::{json, Value};
use sha1::{Digest, Sha1};
use std::collections::{HashMap, HashSet};
use std::path::{Path, PathBuf};
use std::process::Stdio;
use std::sync::{Arc, Mutex};
use tauri::{AppHandle, Emitter, Manager};
use tokio::io::{AsyncBufReadExt, BufReader};
use tokio::task::JoinSet;

use crate::{get_json, instance_dir, root};

const RUNTIME_INDEX: &str = "https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json";
const ASSET_HOST: &str = "https://resources.download.minecraft.net";
const FABRIC: &str = "https://meta.fabricmc.net/v2";
const QUILT: &str = "https://meta.quiltmc.org/v3";

static STOP: Mutex<Option<Arc<tokio::sync::Notify>>> = Mutex::new(None);

#[derive(Clone)]
struct Job {
    url: String,
    dest: PathBuf,
    sha1: Option<String>,
}

fn progress(app: &AppHandle, stage: &str, done: usize, total: usize) {
    #[cfg(debug_assertions)]
    eprintln!("PROGRESS {stage} {done}/{total}");
    let _ = app.emit("progress", json!({ "stage": stage, "done": done, "total": total }));
}

fn log(app: &AppHandle, line: &str) {
    #[cfg(debug_assertions)]
    eprintln!("{line}");
    let _ = app.emit("log", line.to_string());
}

fn state(app: &AppHandle, s: &str, code: Option<i32>) {
    let _ = app.emit("game-state", json!({ "state": s, "code": code }));
}

fn sha1_file(p: &Path) -> Option<String> {
    let mut f = std::fs::File::open(p).ok()?;
    let mut h = Sha1::new();
    std::io::copy(&mut f, &mut h).ok()?;
    Some(hex::encode(h.finalize()))
}

fn up_to_date(j: &Job) -> bool {
    if !j.dest.exists() { return false; }
    match &j.sha1 {
        Some(h) => sha1_file(&j.dest).as_deref() == Some(h.as_str()),
        None => std::fs::metadata(&j.dest).map(|m| m.len() > 0).unwrap_or(false),
    }
}

async fn fetch(c: &reqwest::Client, j: &Job) -> Result<(), String> {
    if up_to_date(j) { return Ok(()); }
    if let Some(p) = j.dest.parent() { std::fs::create_dir_all(p).map_err(|e| e.to_string())?; }
    let mut last = String::new();
    for _ in 0..3 {
        match c.get(&j.url).send().await {
            Ok(r) if r.status().is_success() => match r.bytes().await {
                Ok(b) => {
                    if let Some(h) = &j.sha1 {
                        let mut s = Sha1::new();
                        s.update(&b);
                        if hex::encode(s.finalize()) != *h { last = "Prüfsumme stimmt nicht".into(); continue; }
                    }
                    let mut tmp = j.dest.clone().into_os_string();
                    tmp.push(".part");
                    let tmp = PathBuf::from(tmp);
                    std::fs::write(&tmp, &b).map_err(|e| e.to_string())?;
                    std::fs::rename(&tmp, &j.dest).map_err(|e| e.to_string())?;
                    return Ok(());
                }
                Err(e) => last = e.to_string(),
            },
            Ok(r) => last = format!("HTTP {}", r.status().as_u16()),
            Err(e) => last = e.to_string(),
        }
    }
    Err(format!("Download fehlgeschlagen ({}): {}", j.url, last))
}

async fn fetch_all(app: &AppHandle, c: &reqwest::Client, stage: &str, jobs: Vec<Job>) -> Result<(), String> {
    let total = jobs.len();
    if total == 0 { return Ok(()); }
    progress(app, stage, 0, total);
    let sem = Arc::new(tokio::sync::Semaphore::new(16));
    let mut set = JoinSet::new();
    for j in jobs {
        let c = c.clone();
        let sem = sem.clone();
        set.spawn(async move {
            let _permit = sem.acquire_owned().await.map_err(|e| e.to_string())?;
            fetch(&c, &j).await
        });
    }
    let mut done = 0;
    while let Some(r) = set.join_next().await {
        r.map_err(|e| e.to_string())??;
        done += 1;
        if done % 6 == 0 || done == total { progress(app, stage, done, total); }
    }
    Ok(())
}

fn os_name() -> &'static str {
    if cfg!(windows) { "windows" } else if cfg!(target_os = "macos") { "osx" } else { "linux" }
}

fn arch_name() -> &'static str {
    if cfg!(target_arch = "x86_64") { "x86_64" } else if cfg!(target_arch = "aarch64") { "arm64" } else { "x86" }
}

fn rule_matches(r: &Value, feats: &HashSet<&str>) -> bool {
    if let Some(os) = r.get("os") {
        if let Some(n) = os["name"].as_str() { if n != os_name() { return false; } }
        if let Some(a) = os["arch"].as_str() { if a != arch_name() { return false; } }
    }
    if let Some(f) = r["features"].as_object() {
        for (k, v) in f {
            if feats.contains(k.as_str()) != v.as_bool().unwrap_or(false) { return false; }
        }
    }
    true
}

fn rules_ok(rules: &Value, feats: &HashSet<&str>) -> bool {
    let Some(arr) = rules.as_array() else { return true };
    if arr.is_empty() { return true; }
    let mut allowed = false;
    for r in arr {
        if rule_matches(r, feats) { allowed = r["action"] == "allow"; }
    }
    allowed
}

fn maven_path(name: &str) -> Option<String> {
    let (coords, ext) = match name.split_once('@') { Some((c, e)) => (c, e), None => (name, "jar") };
    let p: Vec<&str> = coords.split(':').collect();
    if p.len() < 3 { return None; }
    let file = match p.get(3) {
        Some(cl) => format!("{}-{}-{}.{}", p[1], p[2], cl, ext),
        None => format!("{}-{}.{}", p[1], p[2], ext),
    };
    Some(format!("{}/{}/{}/{}", p[0].replace('.', "/"), p[1], p[2], file))
}

fn lib_key(name: &str) -> String {
    let p: Vec<&str> = name.split(':').collect();
    if p.len() >= 4 { format!("{}:{}:{}", p[0], p[1], p[3]) } else { p.iter().take(2).cloned().collect::<Vec<_>>().join(":") }
}

async fn load_version(id: &str) -> Result<Value, String> {
    let f = root().join("versions").join(id).join(format!("{id}.json"));
    if let Ok(t) = std::fs::read_to_string(&f) {
        if let Ok(v) = serde_json::from_str::<Value>(&t) { return Ok(v); }
    }
    let man = crate::manifest().await?;
    let url = man["versions"].as_array().and_then(|a| a.iter().find(|v| v["id"] == id)).and_then(|v| v["url"].as_str())
        .ok_or_else(|| format!("Minecraft-Version {id} gibt es nicht"))?.to_string();
    let v = get_json(&url).await?;
    std::fs::create_dir_all(f.parent().unwrap()).map_err(|e| e.to_string())?;
    std::fs::write(&f, v.to_string()).map_err(|e| e.to_string())?;
    Ok(v)
}

async fn loader_profile(loader: &str, mc: &str, wanted: &str) -> Result<Value, String> {
    let base = if loader == "quilt" { QUILT } else { FABRIC };
    let version = if wanted.is_empty() {
        let list = get_json(&format!("{base}/versions/loader/{mc}")).await?;
        let a = list.as_array().cloned().unwrap_or_default();
        let pick = a.iter().find(|x| x["loader"]["stable"] != false).or(a.first()).ok_or("Für diese Minecraft-Version gibt es keinen Loader")?;
        pick["loader"]["version"].as_str().unwrap_or("").to_string()
    } else {
        wanted.to_string()
    };
    let cache = root().join("cache").join(format!("{loader}-{mc}-{version}.json"));
    match get_json(&format!("{base}/versions/loader/{mc}/{version}/profile/json")).await {
        Ok(v) => {
            let _ = std::fs::create_dir_all(cache.parent().unwrap());
            let _ = std::fs::write(&cache, v.to_string());
            Ok(v)
        }
        Err(e) => std::fs::read_to_string(&cache).ok().and_then(|t| serde_json::from_str(&t).ok()).ok_or(e),
    }
}

fn merge(parent: &Value, child: &Value) -> Value {
    let mut m = parent.clone();
    m["id"] = child["id"].clone();
    if child["mainClass"].is_string() { m["mainClass"] = child["mainClass"].clone(); }
    let mut libs: Vec<Value> = child["libraries"].as_array().cloned().unwrap_or_default();
    libs.extend(parent["libraries"].as_array().cloned().unwrap_or_default());
    m["libraries"] = Value::Array(libs);
    for k in ["jvm", "game"] {
        let mut a: Vec<Value> = parent["arguments"][k].as_array().cloned().unwrap_or_default();
        a.extend(child["arguments"][k].as_array().cloned().unwrap_or_default());
        if m["arguments"].is_object() { m["arguments"][k] = Value::Array(a); }
    }
    m
}

fn extract_natives(jar: &Path, to: &Path) -> Result<(), String> {
    let f = std::fs::File::open(jar).map_err(|e| e.to_string())?;
    let mut z = zip::ZipArchive::new(f).map_err(|e| e.to_string())?;
    std::fs::create_dir_all(to).map_err(|e| e.to_string())?;
    for i in 0..z.len() {
        let mut e = z.by_index(i).map_err(|e| e.to_string())?;
        if e.is_dir() { continue; }
        let Some(name) = e.enclosed_name() else { continue };
        if name.starts_with("META-INF") { continue; }
        let Some(file) = name.file_name() else { continue };
        let mut out = std::fs::File::create(to.join(file)).map_err(|e| e.to_string())?;
        std::io::copy(&mut e, &mut out).map_err(|e| e.to_string())?;
    }
    Ok(())
}

fn runtime_key() -> &'static str {
    if cfg!(windows) {
        if cfg!(target_arch = "aarch64") { "windows-arm64" } else if cfg!(target_arch = "x86") { "windows-x86" } else { "windows-x64" }
    } else if cfg!(target_os = "macos") {
        if cfg!(target_arch = "aarch64") { "mac-os-arm64" } else { "mac-os" }
    } else if cfg!(target_arch = "x86") { "linux-i386" } else { "linux" }
}

fn java_bin(dir: &Path) -> PathBuf {
    if cfg!(windows) { dir.join("bin").join("java.exe") }
    else if cfg!(target_os = "macos") { dir.join("jre.bundle").join("Contents").join("Home").join("bin").join("java") }
    else { dir.join("bin").join("java") }
}

async fn ensure_java(app: &AppHandle, c: &reqwest::Client, ver: &Value, custom: &str) -> Result<PathBuf, String> {
    if !custom.is_empty() {
        let p = PathBuf::from(custom);
        if p.exists() { return Ok(p); }
        return Err(format!("Die gewählte Java-Datei existiert nicht: {custom}"));
    }
    let component = ver["javaVersion"]["component"].as_str().unwrap_or("jre-legacy").to_string();
    let all = get_json(RUNTIME_INDEX).await?;
    let Some(entry) = all[runtime_key()][&component][0]["manifest"].as_object() else {
        return Ok(PathBuf::from("java"));
    };
    let manifest_url = entry["url"].as_str().unwrap_or("").to_string();
    let manifest_sha = entry["sha1"].as_str().unwrap_or("").to_string();
    let dir = root().join("runtime").join(&component);
    let mark = dir.join(".ready");
    if std::fs::read_to_string(&mark).map(|t| t.trim() == manifest_sha).unwrap_or(false) && java_bin(&dir).exists() {
        return Ok(java_bin(&dir));
    }
    let m = get_json(&manifest_url).await?;
    let mut jobs = vec![];
    let mut exec = vec![];
    if let Some(files) = m["files"].as_object() {
        for (path, f) in files {
            if f["type"] != "file" { continue; }
            let Some(url) = f["downloads"]["raw"]["url"].as_str() else { continue };
            let dest = dir.join(path);
            if f["executable"] == true { exec.push(dest.clone()); }
            jobs.push(Job { url: url.to_string(), dest, sha1: f["downloads"]["raw"]["sha1"].as_str().map(|s| s.to_string()) });
        }
    }
    fetch_all(app, c, "Java wird geladen", jobs).await?;
    #[cfg(unix)]
    {
        use std::os::unix::fs::PermissionsExt;
        for p in exec { let _ = std::fs::set_permissions(&p, std::fs::Permissions::from_mode(0o755)); }
    }
    #[cfg(not(unix))]
    let _ = exec;
    std::fs::write(&mark, &manifest_sha).map_err(|e| e.to_string())?;
    Ok(java_bin(&dir))
}

fn subst(s: &str, vars: &HashMap<&str, String>) -> String {
    let mut out = s.to_string();
    for (k, v) in vars { out = out.replace(&format!("${{{k}}}"), v); }
    out
}

fn collect_args(list: &Value, feats: &HashSet<&str>, vars: &HashMap<&str, String>) -> Vec<String> {
    let mut out = vec![];
    for a in list.as_array().cloned().unwrap_or_default() {
        if let Some(s) = a.as_str() { out.push(subst(s, vars)); continue; }
        if !rules_ok(&a["rules"], feats) { continue; }
        match &a["value"] {
            Value::String(s) => out.push(subst(s, vars)),
            Value::Array(v) => for x in v { if let Some(s) = x.as_str() { out.push(subst(s, vars)); } },
            _ => {}
        }
    }
    out
}

fn jvm_preset(name: &str) -> Vec<String> {
    let flags: &[&str] = match name {
        "performance" => &["-XX:+UseG1GC", "-XX:+ParallelRefProcEnabled", "-XX:MaxGCPauseMillis=200", "-XX:+UnlockExperimentalVMOptions", "-XX:+DisableExplicitGC", "-XX:+AlwaysPreTouch", "-XX:G1NewSizePercent=30", "-XX:G1MaxNewSizePercent=40", "-XX:G1HeapRegionSize=8M", "-XX:G1ReservePercent=20", "-XX:InitiatingHeapOccupancyPercent=15"],
        "low" => &["-XX:+UseSerialGC"],
        _ => &["-XX:+UseG1GC", "-XX:MaxGCPauseMillis=200"],
    };
    flags.iter().map(|s| s.to_string()).collect()
}

pub fn is_running() -> bool {
    STOP.lock().map(|g| g.is_some()).unwrap_or(false)
}

pub fn stop() {
    if let Some(n) = STOP.lock().unwrap().as_ref() { n.notify_one(); }
}

pub async fn launch(app: AppHandle, cfg: Value, profile: Value, session: crate::auth::Session, server: String) -> Result<(), String> {
    if is_running() { return Err("Es läuft bereits ein Spiel".into()); }
    let c = reqwest::Client::builder().user_agent(crate::UA).build().map_err(|e| e.to_string())?;
    let mc = profile["mc"].as_str().unwrap_or("").to_string();
    let loader = profile["loader"].as_str().unwrap_or("vanilla").to_string();
    let id = profile["id"].as_str().unwrap_or("").to_string();
    state(&app, "installing", None);
    progress(&app, "Prüfe Version", 0, 1);
    log(&app, &format!("Aurora Client Rust Edition – bereite {mc} ({loader}) vor"));

    let base = load_version(&mc).await?;
    let ver = if loader == "fabric" || loader == "quilt" {
        let lp = loader_profile(&loader, &mc, profile["loaderVersion"].as_str().unwrap_or("")).await?;
        merge(&base, &lp)
    } else if loader == "vanilla" {
        base.clone()
    } else {
        return Err("Forge und NeoForge werden von der Rust Edition noch nicht unterstützt. Nutze Vanilla, Fabric oder Quilt.".into());
    };

    let mut feats: HashSet<&str> = HashSet::new();
    let (w, h) = (profile["width"].as_u64().unwrap_or(0), profile["height"].as_u64().unwrap_or(0));
    if w > 0 && h > 0 { feats.insert("has_custom_resolution"); }
    if !server.is_empty() { feats.insert("has_quick_plays_support"); feats.insert("is_quick_play_multiplayer"); }

    let libs_dir = root().join("libraries");
    let natives_dir = root().join("natives").join(&id);
    let mut jobs: Vec<Job> = vec![];
    let mut classpath: Vec<PathBuf> = vec![];
    let mut natives: Vec<PathBuf> = vec![];
    let mut seen: HashSet<String> = HashSet::new();
    for lib in ver["libraries"].as_array().cloned().unwrap_or_default() {
        if !rules_ok(&lib["rules"], &feats) { continue; }
        let name = lib["name"].as_str().unwrap_or("");
        if let Some(cl) = lib["natives"][os_name()].as_str() {
            let cl = cl.replace("${arch}", if cfg!(target_pointer_width = "64") { "64" } else { "32" });
            if let Some(a) = lib["downloads"]["classifiers"].get(&cl) {
                if let (Some(p), Some(u)) = (a["path"].as_str(), a["url"].as_str()) {
                    let dest = libs_dir.join(p);
                    jobs.push(Job { url: u.to_string(), dest: dest.clone(), sha1: a["sha1"].as_str().map(|s| s.to_string()) });
                    natives.push(dest);
                }
            }
            continue;
        }
        let key = lib_key(name);
        if !seen.insert(key) { continue; }
        let (path, url, sha) = if let Some(a) = lib["downloads"].get("artifact").filter(|a| a["path"].is_string()) {
            (a["path"].as_str().unwrap().to_string(), a["url"].as_str().unwrap_or("").to_string(), a["sha1"].as_str().map(|s| s.to_string()))
        } else if let Some(p) = maven_path(name) {
            let base_url = lib["url"].as_str().unwrap_or("https://libraries.minecraft.net/");
            (p.clone(), format!("{}{}", base_url.trim_end_matches('/').to_string() + "/", p), lib["sha1"].as_str().map(|s| s.to_string()))
        } else {
            continue;
        };
        let dest = libs_dir.join(&path);
        if !url.is_empty() { jobs.push(Job { url, dest: dest.clone(), sha1: sha }); }
        classpath.push(dest);
    }

    let client_dl = &base["downloads"]["client"];
    let base_id = base["id"].as_str().unwrap_or(&mc).to_string();
    let client_jar = root().join("versions").join(&base_id).join(format!("{base_id}.jar"));
    jobs.push(Job {
        url: client_dl["url"].as_str().ok_or("Diese Version hat keinen Client-Download")?.to_string(),
        dest: client_jar.clone(),
        sha1: client_dl["sha1"].as_str().map(|s| s.to_string()),
    });
    classpath.push(client_jar);
    fetch_all(&app, &c, "Bibliotheken werden geladen", jobs).await?;

    if !natives.is_empty() {
        let _ = std::fs::remove_dir_all(&natives_dir);
        for n in &natives { extract_natives(n, &natives_dir)?; }
    }
    std::fs::create_dir_all(&natives_dir).ok();

    let assets_dir = root().join("assets");
    let index_id = ver["assetIndex"]["id"].as_str().unwrap_or("legacy").to_string();
    let index_path = assets_dir.join("indexes").join(format!("{index_id}.json"));
    fetch(&c, &Job {
        url: ver["assetIndex"]["url"].as_str().ok_or("Asset-Index fehlt")?.to_string(),
        dest: index_path.clone(),
        sha1: ver["assetIndex"]["sha1"].as_str().map(|s| s.to_string()),
    }).await?;
    let index: Value = serde_json::from_str(&std::fs::read_to_string(&index_path).map_err(|e| e.to_string())?).map_err(|e| e.to_string())?;
    let mut ajobs = vec![];
    if let Some(objs) = index["objects"].as_object() {
        for (_, o) in objs {
            let hash = o["hash"].as_str().unwrap_or("");
            if hash.len() < 2 { continue; }
            ajobs.push(Job {
                url: format!("{ASSET_HOST}/{}/{}", &hash[..2], hash),
                dest: assets_dir.join("objects").join(&hash[..2]).join(hash),
                sha1: Some(hash.to_string()),
            });
        }
    }
    fetch_all(&app, &c, "Spieldateien werden geladen", ajobs).await?;

    let java = ensure_java(&app, &c, &ver, profile["javaPath"].as_str().unwrap_or("")).await?;

    let game_dir = instance_dir(&id);
    std::fs::create_dir_all(game_dir.join("mods")).ok();
    let sep = if cfg!(windows) { ";" } else { ":" };
    let cp = classpath.iter().map(|p| p.to_string_lossy().to_string()).collect::<Vec<_>>().join(sep);
    let mut vars: HashMap<&str, String> = HashMap::new();
    vars.insert("auth_player_name", session.name.clone());
    vars.insert("version_name", ver["id"].as_str().unwrap_or(&mc).to_string());
    vars.insert("game_directory", game_dir.to_string_lossy().to_string());
    vars.insert("assets_root", assets_dir.to_string_lossy().to_string());
    vars.insert("assets_index_name", index_id);
    vars.insert("auth_uuid", session.uuid.clone());
    vars.insert("auth_access_token", session.access_token.clone());
    vars.insert("clientid", String::new());
    vars.insert("auth_xuid", String::new());
    vars.insert("user_type", "msa".into());
    vars.insert("version_type", ver["type"].as_str().unwrap_or("release").to_string());
    vars.insert("natives_directory", natives_dir.to_string_lossy().to_string());
    vars.insert("launcher_name", "AuroraClientRust".into());
    vars.insert("launcher_version", env!("CARGO_PKG_VERSION").into());
    vars.insert("classpath", cp.clone());
    vars.insert("classpath_separator", sep.into());
    vars.insert("library_directory", libs_dir.to_string_lossy().to_string());
    vars.insert("resolution_width", w.to_string());
    vars.insert("resolution_height", h.to_string());
    let (host, port) = match server.rsplit_once(':') {
        Some((a, b)) if b.parse::<u16>().is_ok() => (a.to_string(), b.to_string()),
        _ => (server.clone(), String::new()),
    };
    vars.insert("quickPlayMultiplayer", server.clone());

    let ram = profile["ram"].as_u64().filter(|r| *r >= 512).or(cfg["settings"]["defaultRam"].as_u64()).unwrap_or(4096);
    let mut args: Vec<String> = vec![format!("-Xmx{ram}M"), format!("-Xms{}M", (ram / 4).max(512).min(ram))];
    args.extend(jvm_preset(profile["jvmPreset"].as_str().unwrap_or("balanced")));
    args.extend(profile["jvmArgs"].as_str().unwrap_or("").split_whitespace().map(|s| s.to_string()));
    let mut game_args: Vec<String>;
    if ver["arguments"].is_object() {
        args.extend(collect_args(&ver["arguments"]["jvm"], &feats, &vars));
        game_args = collect_args(&ver["arguments"]["game"], &feats, &vars);
    } else {
        args.push(format!("-Djava.library.path={}", natives_dir.to_string_lossy()));
        args.push("-cp".into());
        args.push(cp);
        game_args = ver["minecraftArguments"].as_str().unwrap_or("").split_whitespace().map(|s| subst(s, &vars)).collect();
        if !server.is_empty() {
            game_args.push("--server".into());
            game_args.push(host);
            if !port.is_empty() { game_args.push("--port".into()); game_args.push(port); }
        }
        if w > 0 && h > 0 {
            game_args.extend(["--width".into(), w.to_string(), "--height".into(), h.to_string()]);
        }
    }
    args.push(ver["mainClass"].as_str().ok_or("Hauptklasse fehlt")?.to_string());
    args.extend(game_args);

    let mut cmd = tokio::process::Command::new(&java);
    cmd.args(&args).current_dir(&game_dir).stdout(Stdio::piped()).stderr(Stdio::piped()).stdin(Stdio::null()).kill_on_drop(true);
    #[cfg(windows)]
    cmd.creation_flags(0x08000000);
    let mut child = cmd.spawn().map_err(|e| format!("Java konnte nicht gestartet werden: {e}"))?;
    log(&app, &format!("Minecraft {} wird gestartet", ver["id"].as_str().unwrap_or(&mc)));

    let notify = Arc::new(tokio::sync::Notify::new());
    *STOP.lock().unwrap() = Some(notify.clone());
    state(&app, "running", None);
    let win = app.get_webview_window("main");
    if cfg["settings"]["minimizeOnLaunch"] == true { if let Some(w) = &win { let _ = w.minimize(); } }

    let secret = session.access_token.clone();
    for (pipe, is_err) in [(child.stdout.take().map(|s| Box::new(s) as Box<dyn tokio::io::AsyncRead + Unpin + Send>), false), (child.stderr.take().map(|s| Box::new(s) as Box<dyn tokio::io::AsyncRead + Unpin + Send>), true)] {
        if let Some(p) = pipe {
            let app2 = app.clone();
            let secret = secret.clone();
            tokio::spawn(async move {
                let mut lines = BufReader::new(p).lines();
                while let Ok(Some(l)) = lines.next_line().await {
                    let l = if secret.len() < 12 { l } else { l.replace(&secret, "***") };
                    log(&app2, &if is_err { format!("[err] {l}") } else { l });
                }
            });
        }
    }

    let code = tokio::select! {
        r = child.wait() => r.ok().and_then(|s| s.code()),
        _ = notify.notified() => { let _ = child.kill().await; Some(0) }
    };
    *STOP.lock().unwrap() = None;
    if let Some(w) = &win { let _ = w.unminimize(); let _ = w.set_focus(); }
    log(&app, &format!("Spiel beendet (Code {})", code.unwrap_or(-1)));
    state(&app, "idle", code);
    Ok(())
}
