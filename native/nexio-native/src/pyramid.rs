//! 柔光玻璃壁纸金字塔。

use crate::pixels::DivBy;

/// 一级金字塔：像素、宽、高。
pub struct Level {
    pub pixels: Vec<u32>,
    pub width: usize,
    pub height: usize,
}

/// 生成金字塔的第 1 级到第 `level_count - 1` 级（不含第 0 级——调用方已经持有基础像素）。
///
/// `blur_radius` 是每级降采样后的盒式模糊半径（与 Kotlin 的 `LEVEL_BLUR_RADIUS` 对应）。
pub fn build_pyramid(
    src: &[u32],
    width: usize,
    height: usize,
    level_count: usize,
    blur_radius: usize,
) -> Vec<Level> {
    let mut levels = Vec::with_capacity(level_count.saturating_sub(1));
    if width == 0 || height == 0 || level_count <= 1 || src.len() < width * height {
        return levels;
    }

    let mut pixels: Vec<u32> = Vec::new();
    let mut w = width;
    let mut h = height;
    for _ in 1..level_count {
        let next_w = (w / 2).max(1);
        let next_h = (h / 2).max(1);
        if next_w == w && next_h == h {
            // 已到最小尺寸：Kotlin 复用上一级实例，这里复制像素保持级数一致
            let level_pixels = if pixels.is_empty() { src.to_vec() } else { pixels.clone() };
            levels.push(Level {
                pixels: level_pixels,
                width: w,
                height: h,
            });
            continue;
        }
        let source: &[u32] = if pixels.is_empty() { src } else { pixels.as_slice() };
        let down = downsample2x(source, w, h, next_w, next_h);
        pixels = down;
        w = next_w;
        h = next_h;
        box_blur_triple(&mut pixels, w, h, blur_radius);
        levels.push(Level {
            pixels: pixels.clone(),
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
            out[y * out_w + x] = ((sa / count) << 24)
                | ((sr / count) << 16)
                | ((sg / count) << 8)
                | (sb / count);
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
    for _ in 0..3 {
        box_pass(pixels, &mut tmp, width, height, radius, true);
        box_pass(&tmp, pixels, width, height, radius, false);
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
    let mut line = vec![0u32; inner];
    let mut out = vec![0u32; inner];

    for o in 0..outer {
        let base = o * line_start;
        for i in 0..inner {
            line[i] = src[base + i * step];
        }

        let (mut sa, mut sr, mut sg, mut sb) = (0u32, 0u32, 0u32, 0u32);
        for k in 0..=radius * 2 {
            let c = line[k.saturating_sub(radius).min(inner - 1)];
            sa += (c >> 24) & 0xFF;
            sr += (c >> 16) & 0xFF;
            sg += (c >> 8) & 0xFF;
            sb += c & 0xFF;
        }
        for i in 0..inner {
            out[i] = (div.div(sa) << 24)
                | (div.div(sr) << 16)
                | (div.div(sg) << 8)
                | div.div(sb);
            let remove = line[i.saturating_sub(radius).min(inner - 1)];
            let add = line[(i + radius + 1).min(inner - 1)];
            // 与 Kotlin 的 Int 累加一致：通道差为负时按模 2^32 回绕。
            sa = sa.wrapping_add(((add >> 24) & 0xFF).wrapping_sub((remove >> 24) & 0xFF));
            sr = sr.wrapping_add(((add >> 16) & 0xFF).wrapping_sub((remove >> 16) & 0xFF));
            sg = sg.wrapping_add(((add >> 8) & 0xFF).wrapping_sub((remove >> 8) & 0xFF));
            sb = sb.wrapping_add((add & 0xFF).wrapping_sub(remove & 0xFF));
        }
        for i in 0..inner {
            dst[base + i * step] = out[i];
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
