package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class ChatCrypto {
	private ChatCrypto() {
	}

	private static final SecureRandom RNG = new SecureRandom();
	private static final byte[] INFO = "AuroraChat E2E".getBytes(StandardCharsets.US_ASCII);
	private static ECParameterSpec params;

	private static ECParameterSpec params() throws Exception {
		if (params == null) {
			AlgorithmParameters p = AlgorithmParameters.getInstance("EC");
			p.init(new ECGenParameterSpec("secp256r1"));
			params = p.getParameterSpec(ECParameterSpec.class);
		}
		return params;
	}

	public static KeyPair generate() throws Exception {
		KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
		g.initialize(new ECGenParameterSpec("secp256r1"), RNG);
		return g.generateKeyPair();
	}

	public static String b64(byte[] b) {
		return Base64.getEncoder().encodeToString(b);
	}

	public static byte[] unb64(String s) {
		return Base64.getDecoder().decode(s.trim());
	}

	private static byte[] fixed(BigInteger v) {
		byte[] b = v.toByteArray();
		byte[] out = new byte[32];
		int n = Math.min(32, b.length);
		System.arraycopy(b, b.length - n, out, 32 - n, n);
		return out;
	}

	public static String rawPublic(PublicKey k) {
		ECPoint w = ((ECPublicKey) k).getW();
		byte[] out = new byte[65];
		out[0] = 4;
		System.arraycopy(fixed(w.getAffineX()), 0, out, 1, 32);
		System.arraycopy(fixed(w.getAffineY()), 0, out, 33, 32);
		return b64(out);
	}

	public static PublicKey publicFromRaw(String b64) throws Exception {
		byte[] raw = unb64(b64);
		if (raw.length != 65 || raw[0] != 4) throw new IllegalArgumentException("pub");
		BigInteger x = new BigInteger(1, Arrays.copyOfRange(raw, 1, 33));
		BigInteger y = new BigInteger(1, Arrays.copyOfRange(raw, 33, 65));
		return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(new ECPoint(x, y), params()));
	}

	public static PrivateKey privateFromPkcs8(String b64) throws Exception {
		return KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(unb64(b64)));
	}

	private static byte[] hmac(byte[] key, byte[] data) throws Exception {
		Mac m = Mac.getInstance("HmacSHA256");
		m.init(new SecretKeySpec(key, "HmacSHA256"));
		return m.doFinal(data);
	}

	private static byte[] shared(PrivateKey mine, PublicKey theirs) throws Exception {
		KeyAgreement ka = KeyAgreement.getInstance("ECDH");
		ka.init(mine);
		ka.doPhase(theirs, true);
		byte[] bits = ka.generateSecret();
		byte[] prk = hmac(new byte[32], bits);
		byte[] t = new byte[INFO.length + 1];
		System.arraycopy(INFO, 0, t, 0, INFO.length);
		t[INFO.length] = 1;
		return Arrays.copyOf(hmac(prk, t), 32);
	}

	private static byte[] seal(byte[] key, byte[] plain) throws Exception {
		byte[] iv = new byte[12];
		RNG.nextBytes(iv);
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
		byte[] ct = c.doFinal(plain);
		byte[] out = new byte[12 + ct.length];
		System.arraycopy(iv, 0, out, 0, 12);
		System.arraycopy(ct, 0, out, 12, ct.length);
		return out;
	}

	private static byte[] open(byte[] key, byte[] data) throws Exception {
		if (data.length < 28) throw new IllegalArgumentException("kurz");
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, data, 0, 12));
		return c.doFinal(data, 12, data.length - 12);
	}

	public static String envelope(String text, PrivateKey mine, String myPub, Map<String, String> keys, Map<String, String> devices) throws Exception {
		byte[] msgKey = new byte[32];
		RNG.nextBytes(msgKey);
		JsonObject env = new JsonObject();
		env.addProperty("v", 2);
		env.addProperty("ct", b64(seal(msgKey, text.getBytes(StandardCharsets.UTF_8))));
		JsonObject k = new JsonObject();
		for (Map.Entry<String, String> e : keys.entrySet()) {
			try {
				k.addProperty(e.getKey(), b64(seal(shared(mine, publicFromRaw(e.getValue())), msgKey)));
			} catch (Exception ignored) {
			}
		}
		JsonObject dk = new JsonObject();
		for (Map.Entry<String, String> e : devices.entrySet()) {
			try {
				dk.addProperty(e.getKey(), b64(seal(shared(mine, publicFromRaw(e.getValue())), msgKey)));
			} catch (Exception ignored) {
			}
		}
		if (k.size() + dk.size() == 0) throw new IllegalStateException("keine Empfaengerschluessel");
		env.add("keys", k);
		env.add("dk", dk);
		env.addProperty("spk", myPub);
		Arrays.fill(msgKey, (byte) 0);
		return env.toString();
	}

	public static String open(JsonObject env, String slot, String uid, PrivateKey mine) throws Exception {
		if (env.get("v") == null || env.get("v").getAsInt() != 2) throw new IllegalArgumentException("format");
		PublicKey spk = publicFromRaw(env.get("spk").getAsString());
		byte[] wrap = null;
		if (env.has("dk") && env.get("dk").isJsonObject() && env.getAsJsonObject("dk").has(slot)) wrap = unb64(env.getAsJsonObject("dk").get(slot).getAsString());
		else if (env.has("keys") && env.get("keys").isJsonObject() && env.getAsJsonObject("keys").has(uid)) wrap = unb64(env.getAsJsonObject("keys").get(uid).getAsString());
		if (wrap == null) throw new IllegalStateException("kein Schluessel fuer dieses Geraet");
		byte[] msgKey = open(shared(mine, spk), wrap);
		return new String(open(msgKey, unb64(env.get("ct").getAsString())), StandardCharsets.UTF_8);
	}
}
