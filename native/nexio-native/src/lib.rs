//! 平台无关算子与各平台绑定层：Android 走 JNI，其余走 C ABI（`capi` + `include/nexio.h`）。
//!
//! 加算子前先看 AGENT.md §4.8 的三条判据，并补 host 单测与 `cargo bench` 基线。

pub mod bitmap;
pub mod pixels;
pub mod pyramid;
pub mod raw_cache;

#[cfg(not(target_os = "android"))]
pub mod ai_crypto;

#[cfg(not(target_os = "android"))]
pub mod capi;

#[cfg(target_os = "android")]
mod jni_bridge;
