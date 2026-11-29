//! 平台无关像素算子与各平台绑定层。
//!
//! `pixels` / `pyramid` / `bitmap` 只做纯计算，不依赖任何平台 API；
//! 绑定层按目标平台裁剪：Android 走 JNI（`jni_bridge`），
//! 其余平台走 C ABI（`capi`，配合 `include/nexio.h` 由各端自行绑定）。

pub mod bitmap;
pub mod pixels;
pub mod pyramid;

#[cfg(not(target_os = "android"))]
pub mod capi;

#[cfg(target_os = "android")]
mod jni_bridge;
