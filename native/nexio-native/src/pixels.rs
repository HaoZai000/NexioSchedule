//! ARGB 像素算子（纯计算）。
//!
//! 语义：边缘按最近像素钳位、整数除法截断、alpha 统一写 255。

/// 常数除数：把每像素的整数除法换成「乘 + 移位」。
/// 盒式模糊里除数只由半径决定，而 `sdiv` 在 ARM 上要 5~10 个周期，是整个算子最贵的一环。
#[derive(Clone, Copy)]
pub(crate) struct DivBy {
    magic: u64,
    shift: u32,
}

impl DivBy {
    /// 仅适用于本算子：被除数最大 `divisor * 255`（窗口内每个通道最多 255）。
    pub(crate) fn new(divisor: u32) -> Self {
        debug_assert!(divisor >= 2);
        let shift = 32 + (32 - (divisor - 1).leading_zeros());
        let magic = ((1u64 << shift) + divisor as u64 - 1) / divisor as u64;
        Self { magic, shift }
    }

    #[inline(always)]
    pub(crate) fn div(self, n: u32) -> u32 {
        ((n as u64 * self.magic) >> self.shift) as u32
    }
}

/// 就地做两轮「横 + 纵」可分离盒式模糊（近似高斯）。
///
/// `radius < 2` 时与 Kotlin 实现一样直接返回，不做任何修改。
pub fn blur_in_place(pixels: &mut [u32], width: usize, height: usize, radius: usize) {
    if radius < 2 || width == 0 || height == 0 {
        return;
    }
    if pixels.len() < width * height {
        return;
    }
    for _ in 0..2 {
        box_blur_horizontal(pixels, width, height, radius);
        box_blur_vertical(pixels, width, height, radius);
    }
}

/// 横向滑动窗口：每行独立处理，窗口越界按行首/行尾像素钳位。
fn box_blur_horizontal(pixels: &mut [u32], width: usize, height: usize, radius: usize) {
    let div = DivBy::new((radius * 2 + 1) as u32);
    let mut line = vec![0u32; width];
    let mut out = vec![0u32; width];
    for y in 0..height {
        let row = &mut pixels[y * width..(y + 1) * width];
        line.copy_from_slice(row);

        let mut r = 0u32;
        let mut g = 0u32;
        let mut b = 0u32;
        for k in 0..=radius * 2 {
            let c = line[k.saturating_sub(radius).min(width - 1)];
            r += (c >> 16) & 0xFF;
            g += (c >> 8) & 0xFF;
            b += c & 0xFF;
        }
        for x in 0..width {
            out[x] = 0xFF00_0000 | (div.div(r) << 16) | (div.div(g) << 8) | div.div(b);
            let remove = line[x.saturating_sub(radius).min(width - 1)];
            let add = line[(x + radius + 1).min(width - 1)];
            // Kotlin 侧是 Int 运算，通道差为负时整体仍不回退；u32 必须按模 2^32 累加。
            r = r.wrapping_add(((add >> 16) & 0xFF).wrapping_sub((remove >> 16) & 0xFF));
            g = g.wrapping_add(((add >> 8) & 0xFF).wrapping_sub((remove >> 8) & 0xFF));
            b = b.wrapping_add((add & 0xFF).wrapping_sub(remove & 0xFF));
        }
        row.copy_from_slice(&out);
    }
}

/// 纵向滑动窗口：逐列处理。逐列拷贝到连续缓冲区，避免跨行跳跃访问。
fn box_blur_vertical(pixels: &mut [u32], width: usize, height: usize, radius: usize) {
    let div = DivBy::new((radius * 2 + 1) as u32);
    let mut line = vec![0u32; height];
    let mut out = vec![0u32; height];
    for x in 0..width {
        for y in 0..height {
            line[y] = pixels[y * width + x];
        }

        let mut r = 0u32;
        let mut g = 0u32;
        let mut b = 0u32;
        for k in 0..=radius * 2 {
            let c = line[k.saturating_sub(radius).min(height - 1)];
            r += (c >> 16) & 0xFF;
            g += (c >> 8) & 0xFF;
            b += c & 0xFF;
        }
        for y in 0..height {
            out[y] = 0xFF00_0000 | (div.div(r) << 16) | (div.div(g) << 8) | div.div(b);
            let remove = line[y.saturating_sub(radius).min(height - 1)];
            let add = line[(y + radius + 1).min(height - 1)];
            // 同横向：按 Kotlin Int 语义做模 2^32 累加。
            r = r.wrapping_add(((add >> 16) & 0xFF).wrapping_sub((remove >> 16) & 0xFF));
            g = g.wrapping_add(((add >> 8) & 0xFF).wrapping_sub((remove >> 8) & 0xFF));
            b = b.wrapping_add((add & 0xFF).wrapping_sub(remove & 0xFF));
        }
        for y in 0..height {
            pixels[y * width + x] = out[y];
        }
    }
}

// ── 行拷贝 ──────────────────────────────────────────────────────────────────

/// 搬运 `width × height` 个 4 字节像素，`swap_rb` 时交换 R/B（RGBA_8888 ⇄ Skia N32）。
/// 行跨度可不同；参数非法返回 false 且不写目标。
///
/// # Safety
/// 两块指针各覆盖 `(height - 1) * stride + width * 4` 字节且不重叠。
pub unsafe fn copy_rows(
    src: *const u8,
    src_stride: usize,
    dst: *mut u8,
    dst_stride: usize,
    width: usize,
    height: usize,
    swap_rb: bool,
) -> bool {
    let row = match width.checked_mul(4) {
        Some(row) if width > 0 && height > 0 && src_stride >= row && dst_stride >= row => row,
        _ => return false,
    };
    if src.is_null() || dst.is_null() {
        return false;
    }
    if !swap_rb {
        // 行尾无 padding 时整块搬
        if src_stride == row && dst_stride == row {
            let len = match row.checked_mul(height) {
                Some(len) => len,
                None => return false,
            };
            std::ptr::copy_nonoverlapping(src, dst, len);
            return true;
        }
        for y in 0..height {
            std::ptr::copy_nonoverlapping(src.add(y * src_stride), dst.add(y * dst_stride), row);
        }
        return true;
    }
    for y in 0..height {
        let from = std::slice::from_raw_parts(src.add(y * src_stride), row);
        let to = std::slice::from_raw_parts_mut(dst.add(y * dst_stride), row);
        for (s, d) in from.chunks_exact(4).zip(to.chunks_exact_mut(4)) {
            d[0] = s[2];
            d[1] = s[1];
            d[2] = s[0];
            d[3] = s[3];
        }
    }
    true
}

// ── 顶栏主色 ────────────────────────────────────────────────────────────────

/// 4bit/通道量化的桶数（16³）。
pub const DOMINANT_BUCKETS: usize = 4096;

/// 与上一帧颜色视为同一色的通道容差。
pub const DOMINANT_CLOSE_DELTA: i32 = 20;

/// 直方图缓冲，调用方持有复用（每 120ms 一次，不该每次分配 100KB）。
pub struct DominantScratch {
    counts: Box<[u32]>,
    sum_r: Box<[u64]>,
    sum_g: Box<[u64]>,
    sum_b: Box<[u64]>,
    /// 本次非空的桶，按首次出现排序（决定并列时谁胜）
    touched: Box<[u16]>,
}

impl Default for DominantScratch {
    fn default() -> Self {
        Self {
            counts: vec![0u32; DOMINANT_BUCKETS].into_boxed_slice(),
            sum_r: vec![0u64; DOMINANT_BUCKETS].into_boxed_slice(),
            sum_g: vec![0u64; DOMINANT_BUCKETS].into_boxed_slice(),
            sum_b: vec![0u64; DOMINANT_BUCKETS].into_boxed_slice(),
            touched: vec![0u16; DOMINANT_BUCKETS].into_boxed_slice(),
        }
    }
}

/// 取主色 `0xFFRRGGBB`；`None` 表示参数非法，调用方保持原样。
///
/// 有 `prev` 时做滞回（新众数多出 5% 才切换），否则滚动时顶栏会跟着闪。用 bool 而非
/// 颜色哨兵表示「没有上一帧」—— 颜色恒为负数，白色就是 -1，任何魔数都会撞。
///
/// # Safety
/// `src` 可读 `(height - 1) * stride + width * 4` 字节，通道序 RGBA_8888。
pub unsafe fn dominant_color(
    src: *const u8,
    width: usize,
    height: usize,
    stride: usize,
    prev: u32,
    has_prev: bool,
    scratch: &mut DominantScratch,
) -> Option<u32> {
    let row = match width.checked_mul(4) {
        Some(row) if width > 0 && height > 0 && stride >= row => row,
        _ => return None,
    };
    if src.is_null() {
        return None;
    }
    let total = width.checked_mul(height)?;

    // 全表 memset 比按 touched 散点清零快一倍（23µs vs 35µs）：脏桶上千，散写全是 cache miss
    scratch.counts.fill(0);
    scratch.sum_r.fill(0);
    scratch.sum_g.fill(0);
    scratch.sum_b.fill(0);

    let pr = ((prev >> 16) & 0xFF) as i32;
    let pg = ((prev >> 8) & 0xFF) as i32;
    let pb = (prev & 0xFF) as i32;
    let mut prev_near = 0usize;
    let mut touched_n = 0usize;

    for y in 0..height {
        let line = std::slice::from_raw_parts(src.add(y * stride), row);
        for px in line.chunks_exact(4) {
            let r = px[0] as i32;
            let g = px[1] as i32;
            let b = px[2] as i32;
            if has_prev
                && (r - pr).abs() <= DOMINANT_CLOSE_DELTA
                && (g - pg).abs() <= DOMINANT_CLOSE_DELTA
                && (b - pb).abs() <= DOMINANT_CLOSE_DELTA
            {
                prev_near += 1;
            }
            let key = (((r as usize) >> 4) << 8) | (((g as usize) >> 4) << 4) | ((b as usize) >> 4);
            let key = key.min(DOMINANT_BUCKETS - 1);
            if scratch.counts[key] == 0 && touched_n < DOMINANT_BUCKETS {
                scratch.touched[touched_n] = key as u16;
                touched_n += 1;
            }
            scratch.counts[key] += 1;
            scratch.sum_r[key] += r as u64;
            scratch.sum_g[key] += g as u64;
            scratch.sum_b[key] += b as u64;
        }
    }

    if touched_n == 0 {
        return Some(if has_prev { prev } else { 0xFF80_8080 });
    }

    // 严格大于：并列时保留先出现的桶
    let mut best = scratch.touched[0] as usize;
    let mut best_count = scratch.counts[best];
    for index in 1..touched_n {
        let key = scratch.touched[index] as usize;
        if scratch.counts[key] > best_count {
            best_count = scratch.counts[key];
            best = key;
        }
    }

    let n = (best_count as u64).max(1);
    let avg_r = (scratch.sum_r[best] / n).min(255) as u32;
    let avg_g = (scratch.sum_g[best] / n).min(255) as u32;
    let avg_b = (scratch.sum_b[best] / n).min(255) as u32;
    let color = 0xFF00_0000 | (avg_r << 16) | (avg_g << 8) | avg_b;

    if !has_prev {
        return Some(color);
    }
    let close = (avg_r as i32 - pr).abs() <= DOMINANT_CLOSE_DELTA
        && (avg_g as i32 - pg).abs() <= DOMINANT_CLOSE_DELTA
        && (avg_b as i32 - pb).abs() <= DOMINANT_CLOSE_DELTA;
    if close {
        return Some(color);
    }
    // 上一帧的颜色几乎不在采样里，或新众数明显更多 → 切；否则维持
    if prev_near * 20 < total || (best_count as usize) * 100 > prev_near * 105 {
        return Some(color);
    }
    Some(prev)
}

#[cfg(test)]
mod tests {
    use super::*;

    /// 同一算法的朴素实现：直接对窗口求和，用来验证滑动窗口版没有边界/进位错误。
    fn naive(src: &[u32], w: usize, h: usize, radius: usize) -> Vec<u32> {
        let div = (radius * 2 + 1) as u32;
        let mut cur = src.to_vec();
        let mut next = vec![0u32; w * h];
        for _ in 0..2 {
            for y in 0..h {
                for x in 0..w {
                    let (mut r, mut g, mut b) = (0u32, 0u32, 0u32);
                    for dx in 0..=radius * 2 {
                        let sx = (x + dx).saturating_sub(radius).min(w - 1);
                        let c = cur[y * w + sx];
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                    }
                    next[y * w + x] = 0xFF00_0000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
                }
            }
            for y in 0..h {
                for x in 0..w {
                    let (mut r, mut g, mut b) = (0u32, 0u32, 0u32);
                    for dy in 0..=radius * 2 {
                        let sy = (y + dy).saturating_sub(radius).min(h - 1);
                        let c = next[sy * w + x];
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                    }
                    cur[y * w + x] = 0xFF00_0000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
                }
            }
        }
        cur
    }

    #[test]
    fn uniform_image_stays_uniform() {
        let (w, h) = (32, 24);
        let color = 0xFF3A6EA5u32;
        let mut pixels = vec![color; w * h];
        blur_in_place(&mut pixels, w, h, 5);
        for px in pixels {
            let expected = 0xFF00_0000 | (0x3A << 16) | (0x6E << 8) | 0xA5;
            assert!((px >> 16 & 0xFF).abs_diff((expected >> 16) & 0xFF) <= 1);
            assert!((px >> 8 & 0xFF).abs_diff((expected >> 8) & 0xFF) <= 1);
            assert!((px & 0xFF).abs_diff(expected & 0xFF) <= 1);
            assert_eq!(px >> 24, 0xFF);
        }
    }

    #[test]
    fn matches_naive_on_random_image() {
        let (w, h) = (17, 13);
        let mut seed = 0x1234_5678u32;
        let mut src = vec![0u32; w * h];
        for px in src.iter_mut() {
            seed ^= seed << 13;
            seed ^= seed >> 17;
            seed ^= seed << 5;
            *px = 0xFF00_0000 | (seed & 0x00FF_FFFF);
        }
        for radius in [2usize, 3, 5] {
            let mut fast = src.clone();
            blur_in_place(&mut fast, w, h, radius);
            assert_eq!(fast, naive(&src, w, h, radius), "radius={radius}");
        }
    }

    #[test]
    fn small_radius_is_noop() {
        let src = vec![0xFF112233u32; 16];
        let mut pixels = src.clone();
        blur_in_place(&mut pixels, 4, 4, 1);
        assert_eq!(pixels, src);
    }

    #[test]
    fn magic_division_is_exact_for_blur_range() {
        // 覆盖 App 支持的半径与窗口最大和，确保魔数除法与硬件除法逐值一致
        for divisor in 3u32..=511 {
            let div = DivBy::new(divisor);
            for n in 0..=divisor * 255 {
                assert_eq!(div.div(n), n / divisor, "divisor={divisor} n={n}");
            }
        }
    }
    /// 按给定颜色序列平铺的 RGBA 图片。
    fn rgba_image(width: usize, height: usize, colors: &[(u8, u8, u8)]) -> Vec<u8> {
        let mut out = Vec::with_capacity(width * height * 4);
        for index in 0..width * height {
            let (r, g, b) = colors[index % colors.len()];
            out.extend_from_slice(&[r, g, b, 0xFF]);
        }
        out
    }

    #[test]
    fn copy_rows_is_a_memcpy_when_no_swap() {
        let (w, h) = (5, 3);
        let src = rgba_image(w, h, &[(1, 2, 3), (4, 5, 6)]);
        let mut dst = vec![0u8; w * h * 4];
        // SAFETY: 指针来自 Vec，长度与宽高一致
        unsafe {
            assert!(copy_rows(src.as_ptr(), w * 4, dst.as_mut_ptr(), w * 4, w, h, false));
        }
        assert_eq!(dst, src);
    }

    #[test]
    fn copy_rows_swaps_red_and_blue_across_strides() {
        let (w, h) = (2, 2);
        let src = rgba_image(w, h, &[(10, 20, 30)]);
        // 目标行尾多 4 字节 padding，验证按 dst_stride 落位
        let dst_stride = w * 4 + 4;
        let mut dst = vec![0xAAu8; dst_stride * h];
        // SAFETY: src 长度 w*h*4，dst 长度覆盖含 padding 的全部行
        unsafe {
            assert!(copy_rows(src.as_ptr(), w * 4, dst.as_mut_ptr(), dst_stride, w, h, true));
        }
        for y in 0..h {
            let row = &dst[y * dst_stride..y * dst_stride + w * 4];
            assert_eq!(row, &[30u8, 20, 10, 0xFF, 30, 20, 10, 0xFF]);
            // padding 不许被写
            assert!(dst[y * dst_stride + w * 4..(y + 1) * dst_stride].iter().all(|b| *b == 0xAA));
        }
    }

    #[test]
    fn copy_rows_rejects_short_stride() {
        let src = vec![0u8; 8];
        let mut dst = vec![0u8; 8];
        // SAFETY: 只验证参数校验，全部缓冲区都足够长
        unsafe {
            assert!(!copy_rows(src.as_ptr(), 4, dst.as_mut_ptr(), 8, 2, 1, false));
            assert!(!copy_rows(std::ptr::null(), 8, dst.as_mut_ptr(), 8, 2, 1, false));
        }
    }

    #[test]
    fn dominant_color_of_uniform_image_is_exact() {
        let (w, h) = (8, 8);
        let src = rgba_image(w, h, &[(18, 52, 86)]);
        let mut scratch = DominantScratch::default();
        // SAFETY: 指针与尺寸一致
        let color = unsafe { dominant_color(src.as_ptr(), w, h, w * 4, 0, false, &mut scratch) };
        assert_eq!(color, Some(0xFF12_3456));
    }

    #[test]
    fn dominant_color_follows_majority() {
        let (w, h) = (10, 2);
        // 65% 白 + 35% 红：白胜出，均值取白桶实际值
        let mut colors = vec![(250u8, 250u8, 250u8); 13];
        for _ in 0..7 {
            colors.push((255, 0, 0));
        }
        let src = rgba_image(w, h, &colors);
        let mut scratch = DominantScratch::default();
        // SAFETY: 指针与尺寸一致
        let color = unsafe { dominant_color(src.as_ptr(), w, h, w * 4, 0, false, &mut scratch) };
        assert_eq!(color, Some(0xFFFA_FAFA));
    }

    #[test]
    fn dominant_color_keeps_previous_on_even_split() {
        let (w, h) = (10, 2);
        // 50 红 50 蓝，上一帧是蓝：还没真的换色，维持蓝
        let mut colors = vec![(255u8, 0u8, 0u8); 10];
        for _ in 0..10 {
            colors.push((0, 0, 255));
        }
        let src = rgba_image(w, h, &colors);
        let mut scratch = DominantScratch::default();
        // SAFETY: 指针与尺寸一致
        let kept = unsafe {
            dominant_color(src.as_ptr(), w, h, w * 4, 0xFF00_00FF, true, &mut scratch)
        };
        assert_eq!(kept, Some(0xFF00_00FF));

        // 红占 60% 时越过 5% 阈值，应当切过去
        let mut shifted = vec![(255u8, 0u8, 0u8); 12];
        for _ in 0..8 {
            shifted.push((0, 0, 255));
        }
        let src = rgba_image(w, h, &shifted);
        // SAFETY: 同上
        let switched = unsafe {
            dominant_color(src.as_ptr(), w, h, w * 4, 0xFF00_00FF, true, &mut scratch)
        };
        assert_eq!(switched, Some(0xFFFF_0000));
    }

    #[test]
    fn dominant_color_drops_previous_when_it_disappears() {
        let (w, h) = (6, 6);
        let src = rgba_image(w, h, &[(0, 200, 0)]);
        let mut scratch = DominantScratch::default();
        // SAFETY: 指针与尺寸一致
        let color = unsafe {
            dominant_color(src.as_ptr(), w, h, w * 4, 0xFF00_00FF, true, &mut scratch)
        };
        assert_eq!(color, Some(0xFF00_C800));
    }

    #[test]
    fn dominant_color_rejects_invalid_arguments() {
        let src = vec![0u8; 64];
        let mut scratch = DominantScratch::default();
        // SAFETY: 只验证参数校验，空指针与零尺寸都必须安全返回
        unsafe {
            assert_eq!(dominant_color(std::ptr::null(), 4, 4, 16, 0, false, &mut scratch), None);
            assert_eq!(dominant_color(src.as_ptr(), 0, 4, 16, 0, false, &mut scratch), None);
            assert_eq!(dominant_color(src.as_ptr(), 8, 4, 16, 0, false, &mut scratch), None);
        }
    }

}
