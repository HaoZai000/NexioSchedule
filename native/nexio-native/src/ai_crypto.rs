//! AI 信封加密：RSA-OAEP 包会话密钥，AES-256-GCM 加密正文。
//!
//! 参数与 `server/index.js` 的 `openEnvelope` / `sealResponse` 逐项对齐：RSA-OAEP
//! （SHA-256 / MGF1-SHA-256 / 空 label），AES-256-GCM（12 字节 IV、128 位 tag、
//! 密文按 `ciphertext || tag` 拼接）。改任何一项都要两端一起改。

use aes_gcm::aead::{Aead, KeyInit};
use aes_gcm::{Aes256Gcm, Nonce};
use rand_core::{OsRng, RngCore};
use rsa::pkcs8::DecodePublicKey;
use rsa::{Oaep, RsaPublicKey};
use sha2::Sha256;

/// 会话密钥长度（AES-256）。
pub const SESSION_KEY_LEN: usize = 32;

/// GCM nonce 长度；服务端是 `crypto.randomBytes(12)`。
pub const IV_LEN: usize = 12;

/// GCM tag 长度；node 的 `getAuthTag()` 默认 16 字节。
pub const TAG_LEN: usize = 16;

/// 一次请求用的加密会话；密钥随对象一起抹掉。
pub struct AiSession {
    key: [u8; SESSION_KEY_LEN],
    wrapped: Vec<u8>,
}

impl AiSession {
    /// 用服务端公钥（SPKI/DER）建会话；DER 非法或 RSA 运算失败返回 `None`。
    pub fn new(public_key_der: &[u8]) -> Option<Self> {
        if public_key_der.is_empty() {
            return None;
        }
        let public_key = RsaPublicKey::from_public_key_der(public_key_der).ok()?;
        let mut key = [0u8; SESSION_KEY_LEN];
        OsRng.fill_bytes(&mut key);
        let wrapped = public_key
            .encrypt(&mut OsRng, Oaep::new::<Sha256>(), &key)
            .ok()?;
        Some(Self { key, wrapped })
    }

    /// 被公钥加密后的会话密钥（base64 由调用方做）。
    pub fn wrapped_key(&self) -> &[u8] {
        &self.wrapped
    }

    /// 加密正文，返回 `(iv, 密文 || tag)`。每次换新 IV——GCM 复用 IV 等于泄露明文。
    pub fn encrypt(&self, plaintext: &[u8]) -> Option<(Vec<u8>, Vec<u8>)> {
        let cipher = Aes256Gcm::new_from_slice(&self.key).ok()?;
        let mut iv = [0u8; IV_LEN];
        OsRng.fill_bytes(&mut iv);
        let sealed = cipher.encrypt(Nonce::from_slice(&iv), plaintext).ok()?;
        Some((iv.to_vec(), sealed))
    }

    /// 解密 `(iv, 密文 || tag)`；IV 长度不对、密文短于 tag 或校验失败都返回 `None`。
    pub fn decrypt(&self, iv: &[u8], ciphertext: &[u8]) -> Option<Vec<u8>> {
        if iv.len() != IV_LEN || ciphertext.len() < TAG_LEN {
            return None;
        }
        let cipher = Aes256Gcm::new_from_slice(&self.key).ok()?;
        cipher.decrypt(Nonce::from_slice(iv), ciphertext).ok()
    }
}

impl Drop for AiSession {
    fn drop(&mut self) {
        // 普通赋值会被优化器删掉，volatile 写才保证密钥真的消失。
        for byte in self.key.iter_mut() {
            unsafe { core::ptr::write_volatile(byte, 0) };
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// 与服务端逐字节对齐的向量（`ct` 由 node 的 aes-256-gcm 算出），
    /// Kotlin 侧 `AiCryptoSessionTest` 用的是同一组。
    const KAT_KEY: [u8; SESSION_KEY_LEN] = [
        0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09, 0x0a, 0x0b, 0x0c, 0x0d, 0x0e,
        0x0f, 0x10, 0x11, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17, 0x18, 0x19, 0x1a, 0x1b, 0x1c, 0x1d,
        0x1e, 0x1f,
    ];
    const KAT_IV: [u8; IV_LEN] = [
        0x0f, 0x0e, 0x0d, 0x0c, 0x0b, 0x0a, 0x09, 0x08, 0x07, 0x06, 0x05, 0x04,
    ];
    const KAT_PLAINTEXT: &str = "hello nexio";
    const KAT_CIPHERTEXT: [u8; 27] = [
        0xcc, 0x55, 0xdd, 0x30, 0x34, 0xf7, 0xc1, 0xcb, 0x93, 0xb6, 0xde, 0x80, 0x8a, 0xee, 0x79,
        0x5c, 0x8c, 0x23, 0x04, 0x1f, 0x3a, 0xc3, 0xc2, 0x46, 0xac, 0x39, 0x98,
    ];

    fn session_with_key(key: [u8; SESSION_KEY_LEN]) -> AiSession {
        AiSession {
            key,
            wrapped: Vec::new(),
        }
    }

    #[test]
    fn aes_gcm_matches_server_vector() {
        let session = session_with_key(KAT_KEY);
        let plain = session.decrypt(&KAT_IV, &KAT_CIPHERTEXT).expect("解密失败");
        assert_eq!(plain, KAT_PLAINTEXT.as_bytes());
    }

    #[test]
    fn encrypt_round_trip() {
        let session = session_with_key(KAT_KEY);
        let (iv, ciphertext) = session.encrypt(KAT_PLAINTEXT.as_bytes()).expect("加密失败");
        assert_eq!(iv.len(), IV_LEN);
        assert_eq!(ciphertext.len(), KAT_PLAINTEXT.len() + TAG_LEN);
        assert_eq!(session.decrypt(&iv, &ciphertext).unwrap(), KAT_PLAINTEXT.as_bytes());
    }

    #[test]
    fn every_encrypt_uses_a_fresh_iv() {
        let session = session_with_key(KAT_KEY);
        let (first, _) = session.encrypt(b"x").unwrap();
        let (second, _) = session.encrypt(b"x").unwrap();
        assert_ne!(first, second);
    }

    #[test]
    fn tampered_ciphertext_is_rejected() {
        let session = session_with_key(KAT_KEY);
        let mut broken = KAT_CIPHERTEXT;
        broken[0] ^= 0xff;
        assert!(session.decrypt(&KAT_IV, &broken).is_none());
    }

    #[test]
    fn malformed_input_is_rejected() {
        let session = session_with_key(KAT_KEY);
        assert!(session.decrypt(&[0u8; IV_LEN - 1], &KAT_CIPHERTEXT).is_none());
        assert!(session.decrypt(&KAT_IV, &[0u8; TAG_LEN - 1]).is_none());
    }

    #[test]
    fn session_wraps_key_with_real_rsa_key() {
        use rsa::pkcs8::EncodePublicKey;
        use rsa::traits::PublicKeyParts;
        use rsa::RsaPrivateKey;

        let private = RsaPrivateKey::new(&mut OsRng, 2048).expect("生成密钥对失败");
        let der = private.to_public_key().to_public_key_der().unwrap();
        let session = AiSession::new(der.as_bytes()).expect("建会话失败");

        // 服务端拿到 ek 后用私钥解出会话密钥，长度必须是 32。
        let unwrapped = private
            .decrypt(Oaep::new::<Sha256>(), session.wrapped_key())
            .expect("私钥解不开 ek");
        assert_eq!(unwrapped.len(), SESSION_KEY_LEN);
        assert_eq!(private.size() * 8, 2048);

        // 服务端再用这个密钥加密响应，客户端必须能解开——这正是响应链路。
        let mut iv = [0u8; IV_LEN];
        OsRng.fill_bytes(&mut iv);
        let cipher = Aes256Gcm::new_from_slice(&unwrapped).unwrap();
        let response = cipher.encrypt(Nonce::from_slice(&iv), b"{\"ok\":true}".as_slice()).unwrap();
        assert_eq!(
            session.decrypt(&iv, &response).unwrap(),
            b"{\"ok\":true}"
        );
    }

    #[test]
    fn invalid_public_key_is_rejected() {
        assert!(AiSession::new(&[]).is_none());
        assert!(AiSession::new(b"not a der").is_none());
    }
}
