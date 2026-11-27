//! 本机基准：`cargo run --release --bin blur_bench`
//!
//! 用与小部件一致的分辨率量一遍模糊耗时，方便和 Kotlin 实现对照。
//! 参数：[iterations] [radius...]

use std::time::Instant;

use nexio_native::pixels::blur_in_place;

fn main() {
    let width = 600usize;
    let height = 333usize;
    let mut args = std::env::args().skip(1);
    let iterations: usize = args.next().and_then(|v| v.parse().ok()).unwrap_or(300);
    let radii: Vec<usize> = {
        let rest: Vec<usize> = args.filter_map(|v| v.parse().ok()).collect();
        if rest.is_empty() { vec![12, 24, 36] } else { rest }
    };

    for radius in radii {
        let mut pixels = vec![0xFF33_6699u32; width * height];
        // 预热，排除首次内存分配与页错误的影响
        for _ in 0..10 {
            blur_in_place(&mut pixels, width, height, radius);
        }

        let start = Instant::now();
        for _ in 0..iterations {
            blur_in_place(&mut pixels, width, height, radius);
        }
        let elapsed = start.elapsed();
        println!(
            "{}x{} radius={}：{:.2} ms/次（{} 次）",
            width,
            height,
            radius,
            elapsed.as_secs_f64() * 1000.0 / iterations as f64,
            iterations
        );
    }
}
