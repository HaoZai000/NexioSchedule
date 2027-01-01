//! 算子基准：`cargo bench --bench ops`。尺寸取 App 里真实出现的几个（小部件壁纸
//! 600×333、整屏壁纸 1290×2796、顶栏条带 1080×12），换算法前后各跑一遍。

use std::hint::black_box;

use criterion::{criterion_group, criterion_main, BatchSize, BenchmarkId, Criterion, Throughput};

use nexio_native::pixels::{self, DominantScratch};
use nexio_native::{pyramid, raw_cache};

/// 确定性伪随机图（xorshift），保证跨机器输入一致。
fn frame(width: usize, height: usize, seed: u32) -> Vec<u32> {
    let mut state = seed | 1;
    let mut out = vec![0u32; width * height];
    for px in out.iter_mut() {
        state ^= state << 13;
        state ^= state >> 17;
        state ^= state << 5;
        *px = 0xFF00_0000 | (state & 0x00FF_FFFF);
    }
    out
}

fn bench_blur(c: &mut Criterion) {
    let (width, height) = (1080, 2400);
    let src = frame(width, height, 7);
    let mut group = c.benchmark_group("blur/1080x2400");
    group.throughput(Throughput::Bytes((width * height * 4) as u64));
    for radius in [8usize, 24, 48] {
        group.bench_with_input(BenchmarkId::from_parameter(radius), &radius, |b, &radius| {
            // 模糊是就地改写，每次都得给一份新图；拷贝放在不计时的 setup 里
            b.iter_batched(
                || src.clone(),
                |mut buffer| {
                    pixels::blur_in_place(&mut buffer, width, height, radius);
                    black_box(buffer);
                },
                BatchSize::LargeInput,
            );
        });
    }
    group.finish();
}

fn bench_pyramid(c: &mut Criterion) {
    // 实际的 SoftGlass 热路径：长边缩至 1024，7 级，每级三次半径为 1 的盒式模糊。
    let wallpaper = frame(461, 1024, 11);
    c.bench_function("pyramid/softglass-461x1024", |b| {
        b.iter(|| black_box(pyramid::build_pyramid(&wallpaper, 461, 1024, 7, 1)));
    });

    let (width, height) = (1080, 2400);
    let src = frame(width, height, 11);
    let mut group = c.benchmark_group("pyramid/1080x2400");
    group.throughput(Throughput::Bytes((width * height * 4) as u64));
    for levels in [2usize, 4] {
        group.bench_with_input(
            BenchmarkId::from_parameter(levels),
            &levels,
            |b, &levels| {
                b.iter(|| {
                    let out = pyramid::build_pyramid(&src, width, height, levels, 4);
                    black_box(out);
                });
            },
        );
    }
    group.finish();
}

fn bench_copy_rows(c: &mut Criterion) {
    // iOS 换壁纸时的整屏「ImageBitmap → Skia Bitmap」
    let (width, height) = (1290, 2796);
    let src = frame(width, height, 13);
    let mut dst = vec![0u32; width * height];
    let mut group = c.benchmark_group("copy_rows/1290x2796");
    group.throughput(Throughput::Bytes((width * height * 4) as u64));
    for swap in [false, true] {
        group.bench_with_input(BenchmarkId::from_parameter(swap), &swap, |b, &swap| {
            b.iter(|| {
                // SAFETY: 两块缓冲都由 Vec 持有，长度 = width * height * 4 字节
                let ok = unsafe {
                    pixels::copy_rows(
                        src.as_ptr() as *const u8,
                        width * 4,
                        dst.as_mut_ptr() as *mut u8,
                        width * 4,
                        width,
                        height,
                        swap,
                    )
                };
                assert!(ok);
                black_box(&dst);
            });
        });
    }
    group.finish();
}

fn bench_raw_cache(c: &mut Criterion) {
    let (width, height) = (1290, 2796);
    let src = frame(width, height, 17);
    let path = std::env::temp_dir().join("nexio_bench_wallpaper.pixels");
    let path = path.to_string_lossy().to_string();

    let mut group = c.benchmark_group("raw_cache/1290x2796");
    group.throughput(Throughput::Bytes((width * height * 4) as u64));
    group.bench_function("write", |b| {
        b.iter(|| {
            // SAFETY: 指针来自 Vec，长度与宽高一致
            let ok = unsafe {
                raw_cache::write(&path, src.as_ptr() as *const u8, width, height, width * 4)
            };
            assert!(ok);
        });
    });
    let mut dst = vec![0u32; width * height];
    group.bench_function("read", |b| {
        b.iter(|| {
            // SAFETY: 同上
            let ok = unsafe {
                raw_cache::read(&path, dst.as_mut_ptr() as *mut u8, width, height, width * 4)
            };
            assert!(ok);
            black_box(&dst);
        });
    });
    group.finish();
    let _ = std::fs::remove_file(&path);
}

/// 顶栏条带的样子：大面积纯底色 + 少量噪点。纯随机图会打满 4096 个桶，测不准常态。
fn page_strip(width: usize, height: usize, seed: u32) -> Vec<u32> {
    let mut state = seed | 1;
    let mut out = frame(width, height, seed);
    for (index, px) in out.iter_mut().enumerate() {
        state ^= state << 13;
        state ^= state >> 17;
        state ^= state << 5;
        if (state % 100) < 88 || index % 37 == 0 {
            *px = 0xFFF5_F5F5;
        }
    }
    out
}

fn bench_dominant_color(c: &mut Criterion) {
    let mut group = c.benchmark_group("dominant_color");
    // 顶栏条带是热点（每 120ms 一次，且在主线程）；整屏只用于对照
    for (width, height) in [(1080usize, 12usize), (1080, 2400)] {
        let src = page_strip(width, height, 19);
        group.throughput(Throughput::Bytes((width * height * 4) as u64));
        group.bench_with_input(
            BenchmarkId::new("strip", format!("{width}x{height}")),
            &(width, height),
            |b, &(width, height)| {
                b.iter_batched(
                    DominantScratch::default,
                    |mut scratch| {
                        // SAFETY: 指针来自 Vec，长度与宽高一致
                        let color = unsafe {
                            pixels::dominant_color(
                                src.as_ptr() as *const u8,
                                width,
                                height,
                                width * 4,
                                0xFF33_4455,
                                true,
                                &mut scratch,
                            )
                        };
                        black_box(color);
                    },
                    BatchSize::SmallInput,
                );
            },
        );
    }
    group.finish();
}

criterion_group!(
    benches,
    bench_blur,
    bench_pyramid,
    bench_copy_rows,
    bench_raw_cache,
    bench_dominant_color
);
criterion_main!(benches);
