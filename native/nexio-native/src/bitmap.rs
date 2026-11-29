//! 直接读写 Android Bitmap 的原生像素内存（`libjnigraphics`）。
//!
//! 目的：壁纸原始缓存是屏幕分辨率的整图（约 14MB）。走 Kotlin 的
//! `copyPixelsFromBuffer` / `copyPixelsToBuffer` 需要「整图 ByteArray」+「再次拷贝」，
//! 这里通过 `AndroidBitmap_lockPixels` 直接在位图内存上读写，只保留一次内核→用户拷贝。

#[cfg(target_os = "android")]
use jni::sys::JNIEnv as RawJNIEnv;
#[cfg(target_os = "android")]
use jni::sys::jobject;
#[cfg(target_os = "android")]
use std::ffi::c_void;
#[cfg(target_os = "android")]
use std::fs::File;
#[cfg(target_os = "android")]
use std::io::{Read, Write};
#[cfg(target_os = "android")]
use std::marker::PhantomData;
#[cfg(target_os = "android")]
use std::path::Path;

#[cfg(target_os = "android")]
#[repr(C)]
struct AndroidBitmapInfo {
    width: u32,
    height: u32,
    stride: u32,
    format: i32,
    flags: u32,
}

#[cfg(target_os = "android")]
#[link(name = "jnigraphics")]
extern "C" {
    fn AndroidBitmap_getInfo(
        env: *mut RawJNIEnv,
        jbitmap: jobject,
        info: *mut AndroidBitmapInfo,
    ) -> i32;
    fn AndroidBitmap_lockPixels(
        env: *mut RawJNIEnv,
        jbitmap: jobject,
        addr_ptr: *mut *mut c_void,
    ) -> i32;
    fn AndroidBitmap_unlockPixels(env: *mut RawJNIEnv, jbitmap: jobject) -> i32;
}

#[cfg(target_os = "android")]
const RESULT_SUCCESS: i32 = 0;
#[cfg(target_os = "android")]
const FORMAT_RGBA_8888: i32 = 1;
const GRID: usize = 16;

/// 已锁定的位图像素；Drop 时解锁，保证异常路径也不会泄漏锁。
#[cfg(target_os = "android")]
struct LockedBitmap {
    env: *mut RawJNIEnv,
    bitmap: jobject,
    width: usize,
    height: usize,
    stride: usize,
    ptr: *mut u8,
    _marker: PhantomData<()>,
}

#[cfg(target_os = "android")]
impl Drop for LockedBitmap {
    fn drop(&mut self) {
        unsafe {
            AndroidBitmap_unlockPixels(self.env, self.bitmap);
        }
    }
}

#[cfg(target_os = "android")]
fn lock(env: *mut RawJNIEnv, bitmap: jobject) -> Option<LockedBitmap> {
    if env.is_null() || bitmap.is_null() {
        return None;
    }
    let mut info = AndroidBitmapInfo {
        width: 0,
        height: 0,
        stride: 0,
        format: 0,
        flags: 0,
    };
    let result = unsafe { AndroidBitmap_getInfo(env, bitmap, &mut info) };
    if result != RESULT_SUCCESS
        || info.format != FORMAT_RGBA_8888
        || info.width == 0
        || info.height == 0
    {
        return None;
    }
    let mut addr: *mut c_void = std::ptr::null_mut();
    if unsafe { AndroidBitmap_lockPixels(env, bitmap, &mut addr) } != RESULT_SUCCESS || addr.is_null()
    {
        return None;
    }
    Some(LockedBitmap {
        env,
        bitmap,
        width: info.width as usize,
        height: info.height as usize,
        stride: info.stride as usize,
        ptr: addr as *mut u8,
        _marker: PhantomData,
    })
}

/// 直接在位图内存上就地模糊，省掉 Kotlin 侧 `getPixels` / `setPixels` 的整图往返。
///
/// 位图须为可锁定的 `RGBA_8888` 且无行尾 padding；其余情况返回 false，调用方保持原样。
#[cfg(target_os = "android")]
pub fn blur_in_place_bitmap(env: *mut RawJNIEnv, bitmap: jobject, radius: usize) -> bool {
    if radius < 2 {
        return false;
    }
    let locked = match lock(env, bitmap) {
        Some(locked) => locked,
        None => return false,
    };
    // 算法按连续像素行处理，行尾 padding 需要先拆行拷贝，收益反而不如走 IntArray 路径。
    if locked.stride != locked.width.saturating_mul(4) {
        return false;
    }
    let len = match locked.width.checked_mul(locked.height) {
        Some(len) => len,
        None => return false,
    };
    // RGBA_8888 内存按小端读作 u32 时 R/B 与 ARGB 互换；模糊逐通道独立，
    // 通道标签置换不影响结果字节，alpha 由算子统一写 255。
    let view: &mut [u32] = unsafe { std::slice::from_raw_parts_mut(locked.ptr as *mut u32, len) };
    crate::pixels::blur_in_place(view, locked.width, locked.height, radius);
    true
}

/// 把原始像素缓存读进位图。文件格式与 Kotlin 侧一致：
/// 大端 u32 宽、高，随后逐行 RGBA_8888 像素（按位图 stride 排布）。
#[cfg(target_os = "android")]
pub fn read_raw_into(env: *mut RawJNIEnv, bitmap: jobject, path: &str) -> bool {
    let mut file = match File::open(Path::new(path)) {
        Ok(file) => file,
        Err(_) => return false,
    };
    let mut header = [0u8; 8];
    if file.read_exact(&mut header).is_err() {
        return false;
    }
    let width = u32::from_be_bytes([header[0], header[1], header[2], header[3]]) as usize;
    let height = u32::from_be_bytes([header[4], header[5], header[6], header[7]]) as usize;
    let locked = match lock(env, bitmap) {
        Some(locked) => locked,
        None => return false,
    };
    if locked.width != width || locked.height != height {
        return false;
    }
    let row_bytes = match width.checked_mul(4) {
        Some(bytes) if bytes <= locked.stride => bytes,
        _ => return false,
    };
    let expected = match width.checked_mul(height).and_then(|n| n.checked_mul(4)) {
        Some(bytes) => bytes,
        None => return false,
    };
    let file_len = match file.metadata() {
        Ok(meta) => meta.len(),
        Err(_) => return false,
    };
    if file_len < (8 + expected) as u64 {
        return false;
    }
    for y in 0..locked.height {
        let dst = unsafe {
            std::slice::from_raw_parts_mut(locked.ptr.add(y * locked.stride), row_bytes)
        };
        if file.read_exact(dst).is_err() {
            return false;
        }
    }
    true
}

/// 把位图像素写成原始缓存（与 [read_raw_into] 同一格式）。
#[cfg(target_os = "android")]
pub fn write_raw_from(env: *mut RawJNIEnv, bitmap: jobject, path: &str) -> bool {
    let locked = match lock(env, bitmap) {
        Some(locked) => locked,
        None => return false,
    };
    let row_bytes = match locked.width.checked_mul(4) {
        Some(bytes) if bytes <= locked.stride => bytes,
        _ => return false,
    };
    let mut file = match File::create(Path::new(path)) {
        Ok(file) => file,
        Err(_) => return false,
    };
    if file
        .write_all(&(locked.width as u32).to_be_bytes())
        .and_then(|_| file.write_all(&(locked.height as u32).to_be_bytes()))
        .is_err()
    {
        return false;
    }
    for y in 0..locked.height {
        let src = unsafe {
            std::slice::from_raw_parts(locked.ptr.add(y * locked.stride), row_bytes)
        };
        if file.write_all(src).is_err() {
            return false;
        }
    }
    file.flush().is_ok()
}

/// 16×16 网格感知加权平均亮度（0.299R + 0.587G + 0.114B），阈值 128。
///
/// 与 `WallpaperStore.measureLightness` 逐点一致：网格中心点采样、float 截断取整。
#[cfg(target_os = "android")]
pub fn is_light(env: *mut RawJNIEnv, bitmap: jobject) -> Option<bool> {
    let locked = lock(env, bitmap)?;
    Some(is_light_from_pixels(
        locked.ptr, locked.width, locked.height, locked.stride,
    ))
}

/// 输入为 RGBA_8888 字节序（R 在最低地址）时的明暗判定。
pub fn is_light_from_pixels(ptr: *const u8, width: usize, height: usize, stride: usize) -> bool {
    is_light_with_order(ptr, width, height, stride, [0, 1, 2])
}

/// 输入为 BGRA_8888 字节序（Skia N32 在小端的实际布局，B 在最低地址）时的明暗判定。
pub fn is_light_from_pixels_bgra(ptr: *const u8, width: usize, height: usize, stride: usize) -> bool {
    is_light_with_order(ptr, width, height, stride, [2, 1, 0])
}

/// `order` 是 R/G/B 在像素字节中的下标；其余通道（alpha）不参与计算。
fn is_light_with_order(
    ptr: *const u8,
    width: usize,
    height: usize,
    stride: usize,
    order: [usize; 3],
) -> bool {
    if width == 0 || height == 0 {
        return false;
    }
    let [ro, go, bo] = order;
    let mut sum = 0.0f64;
    for gy in 0..GRID {
        let py = ((((gy as f32) + 0.5) / GRID as f32) * height as f32) as usize;
        let py = py.min(height - 1);
        for gx in 0..GRID {
            let px = ((((gx as f32) + 0.5) / GRID as f32) * width as f32) as usize;
            let px = px.min(width - 1);
            let offset = py * stride + px * 4;
            let (r, g, b) = unsafe {
                (
                    *ptr.add(offset + ro) as f64,
                    *ptr.add(offset + go) as f64,
                    *ptr.add(offset + bo) as f64,
                )
            };
            sum += 0.299 * r + 0.587 * g + 0.114 * b;
        }
    }
    (sum / (GRID * GRID) as f64) >= 128.0
}

#[cfg(test)]
mod tests {
    use super::*;

    fn image(width: usize, height: usize, r: u8, g: u8, b: u8) -> Vec<u8> {
        let mut bytes = vec![0u8; width * height * 4];
        for pixel in bytes.chunks_exact_mut(4) {
            pixel[0] = r;
            pixel[1] = g;
            pixel[2] = b;
            pixel[3] = 255;
        }
        bytes
    }

    #[test]
    fn light_and_dark_threshold() {
        let light = image(64, 64, 240, 240, 240);
        assert!(is_light_from_pixels(light.as_ptr(), 64, 64, 64 * 4));
        let dark = image(64, 64, 10, 10, 10);
        assert!(!is_light_from_pixels(dark.as_ptr(), 64, 64, 64 * 4));
    }

    #[test]
    fn channel_order_is_rgba() {
        // 纯红/纯绿/纯蓝的亮度分别 0.299/0.587/0.114；绿色过阈值、蓝红不过
        let green = image(16, 16, 0, 255, 0);
        assert!(is_light_from_pixels(green.as_ptr(), 16, 16, 16 * 4));
        let red = image(16, 16, 255, 0, 0);
        assert!(!is_light_from_pixels(red.as_ptr(), 16, 16, 16 * 4));
        let blue = image(16, 16, 0, 0, 255);
        assert!(!is_light_from_pixels(blue.as_ptr(), 16, 16, 16 * 4));
    }

    #[test]
    fn bgra_order_matches_same_color() {
        // BGRA 内存顺序 [B, G, R, A]；判定结果必须与同色 RGBA 一致
        let mut bgra = image(16, 16, 0, 0, 0);
        for pixel in bgra.chunks_exact_mut(4) {
            pixel[0] = 0;
            pixel[1] = 255;
            pixel[2] = 0;
            pixel[3] = 255;
        }
        assert!(is_light_from_pixels_bgra(bgra.as_ptr(), 16, 16, 16 * 4));
        let mut dark = image(16, 16, 0, 0, 0);
        for pixel in dark.chunks_exact_mut(4) {
            pixel[0] = 255;
            pixel[1] = 0;
            pixel[2] = 0;
            pixel[3] = 255;
        }
        assert!(!is_light_from_pixels_bgra(dark.as_ptr(), 16, 16, 16 * 4));
    }

    #[test]
    fn stride_is_respected() {
        // 行尾多 8 字节 padding，采样仍应落在有效像素上
        let width = 8;
        let height = 8;
        let stride = width * 4 + 8;
        let mut bytes = vec![0u8; stride * height];
        for y in 0..height {
            for x in 0..width {
                let o = y * stride + x * 4;
                bytes[o] = 250;
                bytes[o + 1] = 250;
                bytes[o + 2] = 250;
                bytes[o + 3] = 255;
            }
        }
        assert!(is_light_from_pixels(bytes.as_ptr(), width, height, stride));
    }
}
