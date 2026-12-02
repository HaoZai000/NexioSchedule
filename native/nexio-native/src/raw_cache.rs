//! 壁纸原始像素缓存：8 字节大端宽高 + 逐行像素，行尾无 padding。
//!
//! 只认裸指针与行跨度，不关心通道序 —— 缓存只被同一平台读回，各端保持原生字节布局。

use std::fs::File;
use std::io::{Read, Write};
use std::path::Path;

/// 头部长度：大端 u32 宽 + 大端 u32 高。
pub const HEADER_LEN: usize = 8;

/// 单边尺寸上限，挡住坏文件把内存撑爆。
pub const MAX_SIDE: usize = 16_384;

/// 校验尺寸并拿到行字节数；`stride` 必须容得下一整行。
fn row_bytes(width: usize, stride: usize) -> Option<usize> {
    let row = width.checked_mul(4)?;
    if width == 0 || stride < row {
        return None;
    }
    Some(row)
}

/// 只读头部拿宽高，给「先分配位图再读正文」用；文件缺失或头部非法返回 None。
pub fn size(path: &str) -> Option<(usize, usize)> {
    let mut file = File::open(Path::new(path)).ok()?;
    let mut header = [0u8; HEADER_LEN];
    file.read_exact(&mut header).ok()?;
    let width = u32::from_be_bytes([header[0], header[1], header[2], header[3]]) as usize;
    let height = u32::from_be_bytes([header[4], header[5], header[6], header[7]]) as usize;
    if width == 0 || height == 0 || width > MAX_SIDE || height > MAX_SIDE {
        return None;
    }
    // 正文不够长也当坏缓存，否则调用方会按这个尺寸分配
    let expected = width.checked_mul(height)?.checked_mul(4)?;
    match file.metadata() {
        Ok(meta) if meta.len() >= (HEADER_LEN + expected) as u64 => Some((width, height)),
        _ => None,
    }
}

/// 把 `src` 指向的像素写成缓存文件。
///
/// # Safety
/// `src` 必须可读 `(height - 1) * stride + width * 4` 字节。
pub unsafe fn write(
    path: &str,
    src: *const u8,
    width: usize,
    height: usize,
    stride: usize,
) -> bool {
    let row = match row_bytes(width, stride) {
        Some(row) => row,
        None => return false,
    };
    if src.is_null() || height == 0 {
        return false;
    }
    let mut file = match File::create(Path::new(path)) {
        Ok(file) => file,
        Err(_) => return false,
    };
    let header = [
        (width as u32).to_be_bytes(),
        (height as u32).to_be_bytes(),
    ];
    if file.write_all(&header[0]).and_then(|_| file.write_all(&header[1])).is_err() {
        return false;
    }
    // 一次成块写：14MB 的图分 height 次 write 会白搭系统调用
    let len = match width.checked_mul(height).and_then(|n| n.checked_mul(4)) {
        Some(len) => len,
        None => return false,
    };
    let body = std::slice::from_raw_parts(src, len);
    if stride == row {
        if file.write_all(body).is_err() {
            return false;
        }
    } else {
        for y in 0..height {
            let line = std::slice::from_raw_parts(src.add(y * stride), row);
            if file.write_all(line).is_err() {
                return false;
            }
        }
    }
    file.flush().is_ok()
}

/// 把缓存文件读进 `dst` 指向的像素内存；尺寸不符或文件被截断都返回 false。
///
/// # Safety
/// `dst` 必须可写 `(height - 1) * stride + width * 4` 字节。
pub unsafe fn read(
    path: &str,
    dst: *mut u8,
    width: usize,
    height: usize,
    stride: usize,
) -> bool {
    let row = match row_bytes(width, stride) {
        Some(row) => row,
        None => return false,
    };
    if dst.is_null() || height == 0 {
        return false;
    }
    let mut file = match File::open(Path::new(path)) {
        Ok(file) => file,
        Err(_) => return false,
    };
    let mut header = [0u8; HEADER_LEN];
    if file.read_exact(&mut header).is_err() {
        return false;
    }
    let file_width = u32::from_be_bytes([header[0], header[1], header[2], header[3]]) as usize;
    let file_height = u32::from_be_bytes([header[4], header[5], header[6], header[7]]) as usize;
    if file_width != width || file_height != height {
        return false;
    }
    let expected = match width.checked_mul(height).and_then(|n| n.checked_mul(4)) {
        Some(bytes) => bytes,
        None => return false,
    };
    // 先看文件长度，避免读到半截才失败（半截内容已写进位图会更糟）
    match file.metadata() {
        Ok(meta) if meta.len() >= (HEADER_LEN + expected) as u64 => {}
        _ => return false,
    }
    if stride == row {
        let body = std::slice::from_raw_parts_mut(dst, expected);
        return file.read_exact(body).is_ok();
    }
    for y in 0..height {
        let line = std::slice::from_raw_parts_mut(dst.add(y * stride), row);
        if file.read_exact(line).is_err() {
            return false;
        }
    }
    true
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::path::PathBuf;

    /// 每个用例独立临时文件：并行跑测试时不能互相踩。
    fn temp_path(name: &str) -> PathBuf {
        let dir = std::env::temp_dir();
        dir.join(format!("nexio_raw_{}_{}.pixels", name, std::process::id()))
    }

    fn image(width: usize, height: usize, seed: u8) -> Vec<u8> {
        (0..width * height * 4)
            .map(|i| (i as u8).wrapping_mul(31).wrapping_add(seed))
            .collect()
    }

    #[test]
    fn round_trip_without_padding() {
        let (w, h) = (7, 5);
        let src = image(w, h, 3);
        let path = temp_path("tight");
        let path_str = path.to_string_lossy().to_string();
        // SAFETY: 指针来自 Vec，长度与宽高一致
        unsafe {
            assert!(write(&path_str, src.as_ptr(), w, h, w * 4));
            let mut dst = vec![0u8; w * h * 4];
            assert!(read(&path_str, dst.as_mut_ptr(), w, h, w * 4));
            assert_eq!(dst, src);
        }
        let _ = std::fs::remove_file(&path);
    }

    #[test]
    fn stride_padding_is_dropped_on_write_and_kept_on_read() {
        let (w, h) = (3, 4);
        let stride = w * 4 + 8;
        let mut src = vec![0xEEu8; stride * h];
        for y in 0..h {
            for x in 0..w * 4 {
                src[y * stride + x] = (y * 16 + x) as u8;
            }
        }
        let path = temp_path("stride");
        let path_str = path.to_string_lossy().to_string();
        // SAFETY: 指针来自 Vec，长度覆盖含 padding 的全部行
        unsafe {
            assert!(write(&path_str, src.as_ptr(), w, h, stride));
            let meta = std::fs::metadata(&path).expect("文件应存在");
            assert_eq!(meta.len() as usize, HEADER_LEN + w * h * 4);

            let mut dst = vec![0x11u8; stride * h];
            assert!(read(&path_str, dst.as_mut_ptr(), w, h, stride));
            for y in 0..h {
                assert_eq!(&dst[y * stride..y * stride + w * 4], &src[y * stride..y * stride + w * 4]);
                // 行尾 padding 必须保持原样，不能被读入的数据覆盖
                assert!(dst[y * stride + w * 4..(y + 1) * stride].iter().all(|b| *b == 0x11));
            }
        }
        let _ = std::fs::remove_file(&path);
    }

    #[test]
    fn size_mismatch_and_truncated_files_are_rejected() {
        let (w, h) = (4, 4);
        let src = image(w, h, 1);
        let path = temp_path("mismatch");
        let path_str = path.to_string_lossy().to_string();
        // SAFETY: 指针来自 Vec，长度与宽高一致
        unsafe {
            assert!(write(&path_str, src.as_ptr(), w, h, w * 4));
            let mut dst = vec![0u8; w * h * 4];
            // 宽高任一不符都必须拒绝，否则会把别的尺寸的像素画进位图
            assert!(!read(&path_str, dst.as_mut_ptr(), w + 1, h, (w + 1) * 4));
            assert!(!read(&path_str, dst.as_mut_ptr(), w, h - 1, w * 4));
            // 截断：只剩头部，正文缺失
            std::fs::write(&path, [0, 0, 0, 4, 0, 0, 0, 4]).unwrap();
            assert!(!read(&path_str, dst.as_mut_ptr(), w, h, w * 4));
        }
        let _ = std::fs::remove_file(&path);
    }

    #[test]
    fn size_reads_header_and_rejects_junk() {
        let (w, h) = (9, 4);
        let src = image(w, h, 7);
        let path = temp_path("size");
        let path_str = path.to_string_lossy().to_string();
        // SAFETY: 指针来自 Vec，长度与宽高一致
        unsafe {
            assert!(write(&path_str, src.as_ptr(), w, h, w * 4));
        }
        assert_eq!(size(&path_str), Some((w, h)));
        // 头部宽高为 0 / 超限：必须拒绝，否则调用方会按坏尺寸分配位图
        std::fs::write(&path, [0, 0, 0, 0, 0, 0, 0, 4]).unwrap();
        assert_eq!(size(&path_str), None);
        std::fs::write(&path, [0, 0, 0, 9, 0, 0, 0, 4]).unwrap();
        assert_eq!(size(&path_str), None, "正文缺失也要拒绝");
        let _ = std::fs::remove_file(&path);
        assert_eq!(size("/tmp/nexio_raw_nothing_here.pixels"), None);
    }

    #[test]
    fn invalid_arguments_are_rejected() {
        let src = image(2, 2, 0);
        // SAFETY: 空指针 / 零尺寸都必须安全返回
        unsafe {
            assert!(!write("/tmp/nexio_raw_never.pixels", std::ptr::null(), 2, 2, 8));
            assert!(!write("/tmp/nexio_raw_never.pixels", src.as_ptr(), 0, 2, 8));
            // stride 容不下一行：会把相邻像素读串
            assert!(!write("/tmp/nexio_raw_never.pixels", src.as_ptr(), 4, 1, 8));
            let mut dst = vec![0u8; 16];
            assert!(!read("/tmp/nexio_raw_missing.pixels", dst.as_mut_ptr(), 2, 2, 8));
        }
        assert!(!Path::new("/tmp/nexio_raw_never.pixels").exists());
    }
}
