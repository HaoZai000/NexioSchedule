// Nexio 像素算子 C ABI。
//
// 与 Android 侧 JNI 实现同源（native/nexio-native/src/capi.rs），供 iOS / 桌面 /
// 鸿蒙等平台绑定。所有函数保证不跨 FFI 抛 panic；失败一律返回 0 / false / -1。

#ifndef NEXIO_H
#define NEXIO_H

#include <stdbool.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

// 金字塔单级。pixels 由 Rust 分配，用完必须交给 nexio_free_levels 释放。
typedef struct NexioLevel {
    uint32_t *pixels;
    uint32_t width;
    uint32_t height;
} NexioLevel;

// 就地两轮盒式模糊（近似高斯）。
// pixels: width * height 个打包 32 位像素，任意通道顺序均可（逐通道独立运算）。
// 返回 false 表示参数非法或内部 panic，调用方应保持原图。
bool nexio_blur_argb(uint32_t *pixels, uint32_t width, uint32_t height, uint32_t radius);

// 16x16 网格加权亮度（0.299R + 0.587G + 0.114B），阈值 128。
// pixels 为 RGBA_8888 起始地址，stride 为行字节跨度（可大于 width * 4）。
// 返回 1 = 亮、0 = 暗、-1 = 参数非法。
int32_t nexio_is_light_rgba(const uint8_t *pixels, uint32_t width, uint32_t height,
                            uint32_t stride);

// 同 nexio_is_light_rgba，但像素为 BGRA_8888 字节序（Skia N32 在小端的实际布局）。
int32_t nexio_is_light_bgra(const uint8_t *pixels, uint32_t width, uint32_t height,
                            uint32_t stride);

// 生成柔光玻璃金字塔的第 1 级到第 level_count - 1 级。
// out 需容纳至少 level_count - 1 个 NexioLevel。
// 返回实际写入级数；0 表示失败（参数非法、容量不足或内部 panic）。
uint32_t nexio_build_pyramid(const uint32_t *src, uint32_t width, uint32_t height,
                             uint32_t level_count, uint32_t blur_radius,
                             NexioLevel *out, uint32_t capacity);

// 释放 nexio_build_pyramid 写出的各级像素。
void nexio_free_levels(NexioLevel *levels, uint32_t count);

#ifdef __cplusplus
}
#endif

#endif  // NEXIO_H
