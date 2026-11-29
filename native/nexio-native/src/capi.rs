//! C ABI 绑定层：iOS / 桌面 / 鸿蒙等非 Android 平台经 `include/nexio.h` 调用。
//!
//! 与 JNI 层同源同算法，只做指针校验与 panic 兜底；像素格式约定见头文件注释。

use std::panic::{catch_unwind, AssertUnwindSafe};

use crate::{bitmap, pixels, pyramid};

/// 金字塔单级。`pixels` 由 Rust 分配，调用方用完必须交回 [`nexio_free_levels`]。
#[repr(C)]
pub struct NexioLevel {
    pub pixels: *mut u32,
    pub width: u32,
    pub height: u32,
}

/// 就地两轮盒式模糊。`pixels` 为 `width * height` 个打包 32 位像素。
///
/// 返回 false 表示参数非法或内部 panic，调用方保持原图。
#[no_mangle]
pub unsafe extern "C" fn nexio_blur_argb(
    pixels: *mut u32,
    width: u32,
    height: u32,
    radius: u32,
) -> bool {
    if pixels.is_null() || width == 0 || height == 0 {
        return false;
    }
    let len = match (width as usize).checked_mul(height as usize) {
        Some(len) => len,
        None => return false,
    };
    let view: &mut [u32] = std::slice::from_raw_parts_mut(pixels, len);
    catch_unwind(AssertUnwindSafe(|| {
        pixels::blur_in_place(view, width as usize, height as usize, radius as usize);
    }))
    .is_ok()
}

/// 16×16 网格加权亮度。返回 1 = 亮、0 = 暗、-1 = 参数非法。
///
/// `pixels` 为 RGBA_8888 起始地址（R 在最低地址）。
#[no_mangle]
pub unsafe extern "C" fn nexio_is_light_rgba(
    pixels: *const u8,
    width: u32,
    height: u32,
    stride: u32,
) -> i32 {
    is_light_with(pixels, width, height, stride, bitmap::is_light_from_pixels)
}

/// 同 [`nexio_is_light_rgba`]，但输入为 BGRA_8888 字节序（Skia N32 在小端的实际布局）。
#[no_mangle]
pub unsafe extern "C" fn nexio_is_light_bgra(
    pixels: *const u8,
    width: u32,
    height: u32,
    stride: u32,
) -> i32 {
    is_light_with(pixels, width, height, stride, bitmap::is_light_from_pixels_bgra)
}

fn is_light_with(
    pixels: *const u8,
    width: u32,
    height: u32,
    stride: u32,
    measure: fn(*const u8, usize, usize, usize) -> bool,
) -> i32 {
    if pixels.is_null() || width == 0 || height == 0 || stride < width.saturating_mul(4) {
        return -1;
    }
    match catch_unwind(AssertUnwindSafe(|| {
        measure(pixels, width as usize, height as usize, stride as usize)
    })) {
        Ok(true) => 1,
        Ok(false) => 0,
        Err(_) => -1,
    }
}

/// 生成柔光玻璃金字塔的第 1 级至第 `level_count - 1` 级。
///
/// `out` 需容纳至少 `level_count - 1` 个 [`NexioLevel`]；返回实际写入的级数，
/// 0 表示失败（参数非法、容量不足或内部 panic）。
#[no_mangle]
pub unsafe extern "C" fn nexio_build_pyramid(
    src: *const u32,
    width: u32,
    height: u32,
    level_count: u32,
    blur_radius: u32,
    out: *mut NexioLevel,
    capacity: u32,
) -> u32 {
    if src.is_null() || out.is_null() || width == 0 || height == 0 || level_count <= 1 {
        return 0;
    }
    if (capacity as usize) < level_count as usize - 1 {
        return 0;
    }
    let len = match (width as usize).checked_mul(height as usize) {
        Some(len) => len,
        None => return 0,
    };
    let view: &[u32] = std::slice::from_raw_parts(src, len);
    let levels = match catch_unwind(AssertUnwindSafe(|| {
        pyramid::build_pyramid(
            view,
            width as usize,
            height as usize,
            level_count as usize,
            blur_radius as usize,
        )
    })) {
        Ok(levels) => levels,
        Err(_) => return 0,
    };
    if levels.is_empty() || levels.len() > capacity as usize {
        return 0;
    }

    let mut written = 0u32;
    for (index, level) in levels.into_iter().enumerate() {
        let width = level.width as u32;
        let height = level.height as u32;
        let boxed = level.pixels.into_boxed_slice();
        let ptr = Box::into_raw(boxed) as *mut u32;
        out.add(index).write(NexioLevel {
            pixels: ptr,
            width,
            height,
        });
        written += 1;
    }
    written
}

/// 释放 [`nexio_build_pyramid`] 写出的各级像素。
#[no_mangle]
pub unsafe extern "C" fn nexio_free_levels(levels: *mut NexioLevel, count: u32) {
    if levels.is_null() {
        return;
    }
    for index in 0..count as usize {
        let level = &mut *levels.add(index);
        if level.pixels.is_null() {
            continue;
        }
        let len = (level.width as usize).saturating_mul(level.height as usize);
        let slice = std::ptr::slice_from_raw_parts_mut(level.pixels, len);
        drop(Box::from_raw(slice));
        level.pixels = std::ptr::null_mut();
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn random_image(w: usize, h: usize, seed: u32) -> Vec<u32> {
        let mut s = seed;
        let mut out = vec![0u32; w * h];
        for px in out.iter_mut() {
            s ^= s << 13;
            s ^= s >> 17;
            s ^= s << 5;
            *px = 0xFF00_0000 | (s & 0x00FF_FFFF);
        }
        out
    }

    #[test]
    fn blur_matches_core() {
        let (w, h) = (23, 17);
        let src = random_image(w, h, 7);
        let mut via_c = src.clone();
        // SAFETY: 指针来自 Vec，长度与宽高一致
        assert!(unsafe { nexio_blur_argb(via_c.as_mut_ptr(), w as u32, h as u32, 3) });
        let mut direct = src.clone();
        pixels::blur_in_place(&mut direct, w, h, 3);
        assert_eq!(via_c, direct);
    }

    #[test]
    fn pyramid_round_trip_and_free() {
        let (w, h) = (32, 24);
        let src = random_image(w, h, 11);
        let mut levels: Vec<NexioLevel> = (0..2)
            .map(|_| NexioLevel {
                pixels: std::ptr::null_mut(),
                width: 0,
                height: 0,
            })
            .collect();
        // SAFETY: out 容量 2，源指针长度与宽高一致
        let written = unsafe {
            nexio_build_pyramid(src.as_ptr(), w as u32, h as u32, 3, 1, levels.as_mut_ptr(), 2)
        };
        assert_eq!(written, 2);
        let direct = pyramid::build_pyramid(&src, w, h, 3, 1);
        for index in 0..2 {
            let level = &levels[index];
            assert_eq!(level.width as usize, direct[index].width);
            assert_eq!(level.height as usize, direct[index].height);
            let len = (level.width * level.height) as usize;
            // SAFETY: 指针由 nexio_build_pyramid 分配，长度 = 宽 * 高
            let slice = unsafe { std::slice::from_raw_parts(level.pixels, len) };
            assert_eq!(slice, direct[index].pixels.as_slice());
        }
        // SAFETY: 与 nexio_build_pyramid 配对释放
        unsafe { nexio_free_levels(levels.as_mut_ptr(), written) };
    }

    #[test]
    fn invalid_arguments_are_rejected() {
        // SAFETY: 空指针 / 非法尺寸都必须安全返回
        unsafe {
            assert!(!nexio_blur_argb(std::ptr::null_mut(), 4, 4, 3));
            assert_eq!(nexio_is_light_rgba(std::ptr::null(), 4, 4, 16), -1);
            assert_eq!(nexio_is_light_bgra(std::ptr::null(), 4, 4, 16), -1);
            assert_eq!(nexio_build_pyramid(std::ptr::null(), 4, 4, 3, 1, std::ptr::null_mut(), 2), 0);
        }
    }

    #[test]
    fn bgra_lightness() {
        let mut pixels = vec![0u8; 16 * 16 * 4];
        for pixel in pixels.chunks_exact_mut(4) {
            pixel[0] = 0;
            pixel[1] = 255;
            pixel[2] = 0;
            pixel[3] = 255;
        }
        // SAFETY: 指针来自 Vec，长度与宽高一致
        assert_eq!(unsafe { nexio_is_light_bgra(pixels.as_ptr(), 16, 16, 64) }, 1);
    }
}
