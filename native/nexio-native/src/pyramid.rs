//! 柔光玻璃壁纸金字塔。

use crate::pixels::DivBy;

/// 一级金字塔：像素、宽、高。
pub struct Level {
    pub pixels: Vec<u32>,
    pub width: usize,
    pub height: usize,
}

/// 生成金字塔第 1 级到第 `level_count - 1` 级（第 0 级由调用方持有）。
/// `blur_radius` 是每级降采样后的盒式模糊半径，与 Kotlin 的 `LEVEL_BLUR_RADIUS` 对应。
pub fn build_pyramid(
    src: &[u32],
    width: usize,
    height: usize,
    level_count: usize,
    blur_radius: usize,
) -> Vec<Level> {
    let mut levels: Vec<Level> = Vec::with_capacity(level_count.saturating_sub(1));
    if width == 0 || height == 0 || level_count <= 1 || src.len() < width * height {
        return levels;
    }

    // 第一级最大，后续各级只取工作区前缀。结果直接进入 levels，下一层从上一层借用。
    let mut scratch = Vec::new();
    let mut w = width;
    let mut h = height;
    for _ in 1..level_count {
        let next_w = (w / 2).max(1);
        let next_h = (h / 2).max(1);
        let source = levels.last().map_or(src, |level| level.pixels.as_slice());
        let mut pixels = if next_w == w && next_h == h {
            vec![source[0]]
        } else {
            downsample2x(source, w, h, next_w, next_h)
        };
        w = next_w;
        h = next_h;
        if blur_radius > 0 && pixels.len() > 1 {
            scratch.resize(pixels.len(), 0);
            blur_with_scratch(&mut pixels, &mut scratch, w, h, blur_radius);
        }
        levels.push(Level {
            pixels,
            width: w,
            height: h,
        });
    }
    levels
}

/// 2× 降采样：按块求均值，保留 alpha。
fn downsample2x(src: &[u32], width: usize, height: usize, out_w: usize, out_h: usize) -> Vec<u32> {
    let fx = (width / out_w).max(1);
    let fy = (height / out_h).max(1);
    let count = (fx * fy) as u32;
    let mut out = vec![0u32; out_w * out_h];
    if fx == 2 && fy == 2 {
        // 两个通道共用一次加法，16 位槽容得下 4 × 255，右移仍是逐通道向下取整。
        const MASK: u32 = 0x00ff_00ff;
        for (y, row) in out.chunks_exact_mut(out_w).enumerate() {
            let top = &src[y * width * 2..][..width];
            let bottom = &src[(y * 2 + 1) * width..][..width];
            for ((dst, a), b) in row
                .iter_mut()
                .zip(top.chunks_exact(2))
                .zip(bottom.chunks_exact(2))
            {
                let rb = (a[0] & MASK) + (a[1] & MASK) + (b[0] & MASK) + (b[1] & MASK);
                let ag = ((a[0] >> 8) & MASK)
                    + ((a[1] >> 8) & MASK)
                    + ((b[0] >> 8) & MASK)
                    + ((b[1] >> 8) & MASK);
                *dst = ((rb >> 2) & MASK) | (((ag >> 2) & MASK) << 8);
            }
        }
        return out;
    }
    for y in 0..out_h {
        for x in 0..out_w {
            let (mut sa, mut sr, mut sg, mut sb) = (0u32, 0u32, 0u32, 0u32);
            for dy in 0..fy {
                let sy = (y * fy + dy).min(height - 1);
                let row = sy * width;
                for dx in 0..fx {
                    let c = src[row + (x * fx + dx).min(width - 1)];
                    sa += (c >> 24) & 0xFF;
                    sr += (c >> 16) & 0xFF;
                    sg += (c >> 8) & 0xFF;
                    sb += c & 0xFF;
                }
            }
            out[y * out_w + x] =
                ((sa / count) << 24) | ((sr / count) << 16) | ((sg / count) << 8) | (sb / count);
        }
    }
    out
}

/// 三轮「横 + 纵」盒式模糊，alpha 一并参与平均（与 Kotlin `boxBlurTriple` 一致）。
pub fn box_blur_triple(pixels: &mut [u32], width: usize, height: usize, radius: usize) {
    if radius == 0 || width == 0 || height == 0 || pixels.len() < width * height {
        return;
    }
    let mut tmp = vec![0u32; width * height];
    blur_with_scratch(
        &mut pixels[..width * height],
        &mut tmp,
        width,
        height,
        radius,
    );
}

fn blur_with_scratch(
    pixels: &mut [u32],
    tmp: &mut [u32],
    width: usize,
    height: usize,
    radius: usize,
) {
    for _ in 0..3 {
        if radius == 1 {
            box_radius_one(pixels, tmp, width, height);
        } else {
            box_pass(pixels, tmp, width, height, radius, true);
            box_pass(tmp, pixels, width, height, radius, false);
        }
    }
}

// 三点窗口无跨像素累加依赖。纵向也逐行连续读写，编译器可以并行计算多个像素。
fn box_radius_one(pixels: &mut [u32], tmp: &mut [u32], width: usize, height: usize) {
    #[inline]
    fn mean(a: u32, b: u32, c: u32) -> u32 {
        let avg =
            |shift: u32| (((a >> shift) & 255) + ((b >> shift) & 255) + ((c >> shift) & 255)) / 3;
        (avg(24) << 24) | (avg(16) << 16) | (avg(8) << 8) | avg(0)
    }
    for (row, out) in pixels.chunks_exact(width).zip(tmp.chunks_exact_mut(width)) {
        if width == 1 {
            out[0] = row[0];
            continue;
        }
        let last = width - 1;
        out[0] = mean(row[0], row[0], row[1]);
        for (dst, abc) in out[1..last].iter_mut().zip(row.windows(3)) {
            *dst = mean(abc[0], abc[1], abc[2]);
        }
        out[last] = mean(row[last - 1], row[last], row[last]);
    }
    for (y, out) in pixels.chunks_exact_mut(width).enumerate() {
        let prev = &tmp[y.saturating_sub(1) * width..][..width];
        let curr = &tmp[y * width..][..width];
        let next = &tmp[(y + 1).min(height - 1) * width..][..width];
        for x in 0..width {
            out[x] = mean(prev[x], curr[x], next[x]);
        }
    }
}

fn box_pass(
    src: &[u32],
    dst: &mut [u32],
    width: usize,
    height: usize,
    radius: usize,
    horizontal: bool,
) {
    let outer = if horizontal { height } else { width };
    let inner = if horizontal { width } else { height };
    let step = if horizontal { 1 } else { width };
    let line_start = if horizontal { width } else { 1 };

    let div = DivBy::new((radius * 2 + 1) as u32);
    for o in 0..outer {
        let base = o * line_start;
        let sample = |i: usize| src[base + i.min(inner - 1) * step];
        let (mut sa, mut sr, mut sg, mut sb) = (0u32, 0u32, 0u32, 0u32);
        for k in 0..=radius * 2 {
            let c = sample(k.saturating_sub(radius));
            sa += (c >> 24) & 0xFF;
            sr += (c >> 16) & 0xFF;
            sg += (c >> 8) & 0xFF;
            sb += c & 0xFF;
        }
        for i in 0..inner {
            dst[base + i * step] =
                (div.div(sa) << 24) | (div.div(sr) << 16) | (div.div(sg) << 8) | div.div(sb);
            let remove = sample(i.saturating_sub(radius));
            let add = sample(i + radius + 1);
            // 与 Kotlin 的 Int 累加一致：通道差为负时按模 2^32 回绕。
            sa = sa.wrapping_add(((add >> 24) & 0xFF).wrapping_sub((remove >> 24) & 0xFF));
            sr = sr.wrapping_add(((add >> 16) & 0xFF).wrapping_sub((remove >> 16) & 0xFF));
            sg = sg.wrapping_add(((add >> 8) & 0xFF).wrapping_sub((remove >> 8) & 0xFF));
            sb = sb.wrapping_add((add & 0xFF).wrapping_sub(remove & 0xFF));
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// Kotlin 实现的直译：用于逐像素对拍。
    fn reference_pyramid(
        src: &[u32],
        width: usize,
        height: usize,
        level_count: usize,
        blur_radius: usize,
    ) -> Vec<(Vec<u32>, usize, usize)> {
        let mut pixels = src.to_vec();
        let mut w = width;
        let mut h = height;
        let mut levels = vec![(pixels.clone(), w, h)];
        for _ in 1..level_count {
            let next_w = (w / 2).max(1);
            let next_h = (h / 2).max(1);
            if next_w == w && next_h == h {
                levels.push((pixels.clone(), w, h));
                continue;
            }
            pixels = reference_downsample(&pixels, w, h, next_w, next_h);
            w = next_w;
            h = next_h;
            reference_blur_triple(&mut pixels, w, h, blur_radius);
            levels.push((pixels.clone(), w, h));
        }
        levels
    }

    fn reference_downsample(
        src: &[u32],
        width: usize,
        height: usize,
        out_w: usize,
        out_h: usize,
    ) -> Vec<u32> {
        let fx = (width / out_w).max(1);
        let fy = (height / out_h).max(1);
        let count = fx * fy;
        let mut out = vec![0u32; out_w * out_h];
        for y in 0..out_h {
            for x in 0..out_w {
                let (mut sa, mut sr, mut sg, mut sb) = (0usize, 0usize, 0usize, 0usize);
                for dy in 0..fy {
                    let sy = (y * fy + dy).min(height - 1);
                    for dx in 0..fx {
                        let c = src[sy * width + (x * fx + dx).min(width - 1)];
                        sa += ((c >> 24) & 0xFF) as usize;
                        sr += ((c >> 16) & 0xFF) as usize;
                        sg += ((c >> 8) & 0xFF) as usize;
                        sb += (c & 0xFF) as usize;
                    }
                }
                out[y * out_w + x] = (((sa / count) << 24)
                    | ((sr / count) << 16)
                    | ((sg / count) << 8)
                    | (sb / count)) as u32;
            }
        }
        out
    }

    fn reference_blur_triple(pixels: &mut [u32], width: usize, height: usize, radius: usize) {
        if radius == 0 {
            return;
        }
        let mut tmp = vec![0u32; pixels.len()];
        for _ in 0..3 {
            reference_box_pass(pixels, &mut tmp, width, height, radius, true);
            reference_box_pass(&tmp, pixels, width, height, radius, false);
        }
    }

    /// 朴素实现：每个像素直接对窗口求和。
    fn reference_box_pass(
        src: &[u32],
        dst: &mut [u32],
        width: usize,
        height: usize,
        radius: usize,
        horizontal: bool,
    ) {
        let outer = if horizontal { height } else { width };
        let inner = if horizontal { width } else { height };
        let step = if horizontal { 1 } else { width };
        let line_start = if horizontal { width } else { 1 };
        let count = 2 * radius + 1;
        for o in 0..outer {
            let base = o * line_start;
            for i in 0..inner {
                let (mut sa, mut sr, mut sg, mut sb) = (0usize, 0usize, 0usize, 0usize);
                for k in -(radius as isize)..=radius as isize {
                    let idx = (i as isize + k).clamp(0, inner as isize - 1) as usize;
                    let c = src[base + idx * step];
                    sa += ((c >> 24) & 0xFF) as usize;
                    sr += ((c >> 16) & 0xFF) as usize;
                    sg += ((c >> 8) & 0xFF) as usize;
                    sb += (c & 0xFF) as usize;
                }
                dst[base + i * step] = (((sa / count) << 24)
                    | ((sr / count) << 16)
                    | ((sg / count) << 8)
                    | (sb / count)) as u32;
            }
        }
    }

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
    fn pyramid_matches_kotlin_reference() {
        for (w, h) in [(320, 180), (101, 57), (17, 13), (1, 1)] {
            let src = random_image(w, h, 0xC0FFEE ^ (w as u32));
            let fast = build_pyramid(&src, w, h, 7, 1);
            let slow = reference_pyramid(&src, w, h, 7, 1);
            assert_eq!(fast.len(), slow.len() - 1, "levels {w}x{h}");
            for (i, f) in fast.iter().enumerate() {
                let s = &slow[i + 1];
                assert_eq!(f.width, s.1, "width level {i} {w}x{h}");
                assert_eq!(f.height, s.2, "height level {i} {w}x{h}");
                assert_eq!(f.pixels, s.0, "pixels level {i} {w}x{h}");
            }
        }
    }

    #[test]
    fn odd_edges_and_alpha_match_reference_for_every_pass() {
        for (w, h) in [
            (1, 67),
            (43, 1),
            (2, 2),
            (3, 7),
            (7, 3),
            (37, 59),
            (128, 100),
        ] {
            let mut src = random_image(w, h, 979);
            for (i, px) in src.iter_mut().enumerate() {
                *px ^= (i as u32).wrapping_mul(0x9e37_79b9);
            }
            for radius in [0, 1, 2, 4, 17] {
                let actual = build_pyramid(&src, w, h, 7, radius);
                let expected = reference_pyramid(&src, w, h, 7, radius);
                for (i, level) in actual.iter().enumerate() {
                    assert_eq!(
                        level.pixels,
                        expected[i + 1].0,
                        "{w}x{h}, r={radius}, level={i}"
                    );
                }
                let mut direct = src.clone();
                let mut reference = src.clone();
                box_blur_triple(&mut direct, w, h, radius);
                reference_blur_triple(&mut reference, w, h, radius);
                assert_eq!(direct, reference, "box {w}x{h}, r={radius}");
            }
        }
    }

    #[test]
    fn degenerate_size_repeats_last() {
        let src = vec![0xFF102030u32; 4];
        let levels = build_pyramid(&src, 2, 2, 7, 1);
        assert_eq!(levels.len(), 6);
        for level in &levels {
            assert_eq!(level.width, 1);
            assert_eq!(level.height, 1);
            assert_eq!(level.pixels.len(), 1);
        }
    }
}
