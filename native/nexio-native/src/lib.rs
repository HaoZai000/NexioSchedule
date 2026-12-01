//! 平台无关算子与各平台绑定层。
//!
//! `pixels` / `pyramid` / `bitmap` / `ai_crypto` 是纯计算；绑定层按目标裁剪：
//! Android 走 JNI，其余走 C ABI（`capi` + `include/nexio.h`）。
//! `ai_crypto` 只在非 Android 编译——Android 走 JCA，链进 `.so` 白涨 50KB。

pub mod bitmap;
pub mod pixels;
pub mod pyramid;

#[cfg(not(target_os = "android"))]
pub mod ai_crypto;

#[cfg(not(target_os = "android"))]
pub mod capi;

#[cfg(target_os = "android")]
mod jni_bridge;
