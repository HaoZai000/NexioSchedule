//! ARGB 像素算子。
//!
//! 这里只放与平台无关的纯计算，JNI 桥接在 `lib.rs`。
//! 语义：边缘按最近像素钳位、整数除法截断、alpha 统一写 255。

/// 常数除数：把每像素的硬件整数除法换成「乘 + 移位」。
/// 盒式模糊里除数只由半径决定，一次调用固定不变，而 `sdiv` 在 ARM 上要 5~10 个周期，
/// 每像素 3 次、每帧 4 遍，是整个算子最贵的一环。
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
}
