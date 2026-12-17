use serde_json::{json, Value};
use tauri::{AppHandle, Emitter};

const CLIENT_ID: &str = "9e6c7002-e974-4e67-b171-789ee73aa32d";
const SCOPE: &str = "XboxLive.signin offline_access";
const TENANT: &str = "https://login.microsoftonline.com/consumers/oauth2/v2.0";

pub struct Session {
    pub name: String,
    pub uuid: String,
    pub access_token: String,
    pub expires: u64,
}

fn http() -> Result<reqwest::Client, String> {
    reqwest::Client::builder().user_agent(crate::UA).build().map_err(|e| e.to_string())
}

async fn form(url: &str, pairs: &[(&str, &str)]) -> Result<(bool, Value), String> {
    let r = http()?.post(url).form(pairs).send().await.map_err(|e| e.to_string())?;
    let ok = r.status().is_success();
    Ok((ok, r.json::<Value>().await.unwrap_or(Value::Null)))
}

async fn post_json(url: &str, body: Value) -> Result<Value, String> {
    let r = http()?.post(url).header("Accept", "application/json").json(&body).send().await.map_err(|e| e.to_string())?;
    let status = r.status();
    let j = r.json::<Value>().await.unwrap_or(Value::Null);
    if !status.is_success() {
        if let Some(x) = j["XErr"].as_u64() { return Err(format!("XErr{x}")); }
        let msg = j["errorMessage"].as_str().or(j["error"].as_str()).map(|s| s.to_string());
        return Err(msg.unwrap_or_else(|| format!("HTTP {} bei {}", status.as_u16(), url)));
    }
    Ok(j)
}

fn xsts_hint(xerr: u64) -> &'static str {
    match xerr {
        2148916233 => "Dieses Microsoft-Konto hat kein Xbox-Profil. Lege auf xbox.com eines an und versuche es erneut.",
        2148916235 => "Xbox Live ist in deinem Land nicht verfügbar.",
        2148916236 | 2148916237 => "Für dieses Konto ist eine Altersprüfung nötig. Bitte erledige sie auf account.xbox.com.",
        2148916238 => "Dieses Konto gehört einem Kind und muss von einem Erwachsenen in eine Familie aufgenommen werden.",
        _ => "",
    }
}

async fn minecraft_login(ms_access: &str) -> Result<Session, String> {
    let xbl = post_json(
        "https://user.auth.xboxlive.com/user/authenticate",
        json!({
            "Properties": { "AuthMethod": "RPS", "SiteName": "user.auth.xboxlive.com", "RpsTicket": format!("d={ms_access}") },
            "RelyingParty": "http://auth.xboxlive.com", "TokenType": "JWT"
        }),
    ).await?;
    let xsts = match post_json(
        "https://xsts.auth.xboxlive.com/xsts/authorize",
        json!({
            "Properties": { "SandboxId": "RETAIL", "UserTokens": [xbl["Token"]] },
            "RelyingParty": "rp://api.minecraftservices.com/", "TokenType": "JWT"
        }),
    ).await {
        Ok(v) => v,
        Err(e) => return Err(e),
    };
    let uhs = xsts["DisplayClaims"]["xui"][0]["uhs"].as_str().ok_or("Xbox-Anmeldung unvollständig")?.to_string();
    let mc = post_json(
        "https://api.minecraftservices.com/authentication/login_with_xbox",
        json!({ "identityToken": format!("XBL3.0 x={};{}", uhs, xsts["Token"].as_str().unwrap_or("")) }),
    ).await?;
    let token = mc["access_token"].as_str().ok_or("Kein Minecraft-Token erhalten")?.to_string();
    let pr = http()?.get("https://api.minecraftservices.com/minecraft/profile").bearer_auth(&token).send().await.map_err(|e| e.to_string())?;
    if pr.status().as_u16() == 404 {
        return Err("Zu diesem Microsoft-Konto gibt es kein Minecraft-Java-Profil. Entweder besitzt du Minecraft: Java Edition mit diesem Konto nicht, oder du hast noch keinen Profilnamen angelegt. Melde dich einmal auf minecraft.net an und lege dort dein Profil an.".into());
    }
    if !pr.status().is_success() {
        return Err(format!("Minecraft-Profil konnte nicht geladen werden (HTTP {}).", pr.status().as_u16()));
    }
    let prof: Value = pr.json().await.map_err(|e| e.to_string())?;
    Ok(Session {
        name: prof["name"].as_str().unwrap_or("").to_string(),
        uuid: prof["id"].as_str().unwrap_or("").to_string(),
        access_token: token,
        expires: crate::now_ms() + mc["expires_in"].as_u64().unwrap_or(86400) * 1000 - 60000,
    })
}

pub async fn device_login(app: &AppHandle) -> Result<(Session, String), String> {
    let (_, dc) = form(&format!("{TENANT}/devicecode"), &[("client_id", CLIENT_ID), ("scope", SCOPE)]).await?;
    let device = dc["device_code"].as_str().ok_or_else(|| dc["error_description"].as_str().unwrap_or("Gerätecode konnte nicht angefordert werden").to_string())?.to_string();
    let user_code = dc["user_code"].as_str().unwrap_or("").to_string();
    let _ = app.emit("ms-code", json!({ "code": user_code, "url": dc["verification_uri"] }));
    let _ = opener::open(format!("https://www.microsoft.com/link?otc={user_code}"));
    let until = crate::now_ms() + dc["expires_in"].as_u64().unwrap_or(900) * 1000;
    let interval = dc["interval"].as_u64().unwrap_or(5).max(2);
    let mut tok = Value::Null;
    while crate::now_ms() < until {
        tokio::time::sleep(std::time::Duration::from_secs(interval)).await;
        let (ok, r) = form(&format!("{TENANT}/token"), &[
            ("grant_type", "urn:ietf:params:oauth:grant-type:device_code"), ("client_id", CLIENT_ID), ("device_code", &device),
        ]).await?;
        if ok { tok = r; break; }
        let e = r["error"].as_str().unwrap_or("");
        if e != "authorization_pending" && e != "slow_down" {
            return Err(r["error_description"].as_str().unwrap_or(e).to_string());
        }
    }
    if tok.is_null() { return Err("Anmeldung abgelaufen".into()); }
    let s = minecraft_login(tok["access_token"].as_str().unwrap_or("")).await.map_err(explain)?;
    Ok((s, tok["refresh_token"].as_str().unwrap_or("").to_string()))
}

pub async fn refresh(refresh_token: &str) -> Result<(Session, String), String> {
    let (ok, r) = form(&format!("{TENANT}/token"), &[
        ("grant_type", "refresh_token"), ("client_id", CLIENT_ID), ("refresh_token", refresh_token), ("scope", SCOPE),
    ]).await?;
    if !ok { return Err("Deine Microsoft-Sitzung ist abgelaufen. Bitte melde dich neu an.".into()); }
    let s = minecraft_login(r["access_token"].as_str().unwrap_or("")).await.map_err(explain)?;
    Ok((s, r["refresh_token"].as_str().unwrap_or(refresh_token).to_string()))
}

fn explain(e: String) -> String {
    if let Some(n) = e.split("XErr").nth(1) {
        let digits: String = n.chars().filter(|c| c.is_ascii_digit()).collect();
        if let Ok(x) = digits.parse::<u64>() {
            let h = xsts_hint(x);
            if !h.is_empty() { return h.to_string(); }
        }
    }
    e
}
