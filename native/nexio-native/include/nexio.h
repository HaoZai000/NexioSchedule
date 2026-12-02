// Nexio 原生算子 C ABI（iOS / 桌面 / 鸿蒙经 cinterop 绑定）。
// 与 Android 的 JNI 实现同源，不跨 FFI 抛 panic；失败一律返回 0 / false / -1。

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

// 就地两轮盒式模糊（近似高斯）。pixels: width * height 个打包 32 位像素，通道顺序无关。
// 返回 false 表示参数非法或 panic，调用方应保持原图。
bool nexio_blur_argb(uint32_t *pixels, uint32_t width, uint32_t height, uint32_t radius);

// 16x16 网格加权亮度（0.299R + 0.587G + 0.114B），阈值 128；pixels 为 RGBA_8888，
// stride 为行字节跨度（可大于 width * 4）。返回 1 = 亮、0 = 暗、-1 = 参数非法。
int32_t nexio_is_light_rgba(const uint8_t *pixels, uint32_t width, uint32_t height,
                            uint32_t stride);

// 同 nexio_is_light_rgba，但像素为 BGRA_8888 字节序（Skia N32 在小端的实际布局）。
int32_t nexio_is_light_bgra(const uint8_t *pixels, uint32_t width, uint32_t height,
                            uint32_t stride);

// 生成柔光玻璃金字塔的第 1 级到第 level_count - 1 级；out 至少容纳 level_count - 1 个。
// 返回实际写入级数；0 表示失败。
uint32_t nexio_build_pyramid(const uint32_t *src, uint32_t width, uint32_t height,
                             uint32_t level_count, uint32_t blur_radius,
                             NexioLevel *out, uint32_t capacity);

// 释放 nexio_build_pyramid 写出的各级像素。
void nexio_free_levels(NexioLevel *levels, uint32_t count);

// 把 width * height 个 4 字节像素从 src 搬到 dst，两边行跨度可不同。
// swap_rb 交换每像素 R/B 通道（RGBA_8888 ⇄ Skia N32/BGRA_8888）。
// 返回 false 表示参数非法或 panic，调用方应保持目标内存原样。
bool nexio_copy_rows(const uint8_t *src, uint32_t src_stride,
                     uint8_t *dst, uint32_t dst_stride,
                     uint32_t width, uint32_t height, bool swap_rb);

// 壁纸原始像素缓存：8 字节大端宽高 + 逐行像素（行尾无 padding）。
// stride 为源/目标行字节跨度，可含行尾 padding；写出时丢弃，读入时保持。
// 宽高与文件头部不符、文件被截断、路径非法都返回 false。
bool nexio_write_raw_cache(const char *path, const uint8_t *src,
                           uint32_t width, uint32_t height, uint32_t stride);
bool nexio_read_raw_cache(const char *path, uint8_t *dst,
                          uint32_t width, uint32_t height, uint32_t stride);

// 只读头部拿宽高（不加载正文），用于先分配位图再读正文。
bool nexio_raw_cache_size(const char *path, uint32_t *width, uint32_t *height);

// ── AI 信封加密 ────────────────────────────────────────────────────────────
// RSA-OAEP(SHA-256) 包会话密钥 + AES-256-GCM（12 字节 IV、128 位 tag，密文 || tag）。
// 句柄由 Rust 分配，用完必须交给 nexio_ai_session_destroy。

typedef void *NexioAiSession;

// 用 SPKI/DER 公钥建会话；失败返回 NULL。
NexioAiSession nexio_ai_session_create(const uint8_t *der, int32_t der_len);

// 销毁句柄；传 NULL 是安全的空操作。
void nexio_ai_session_destroy(NexioAiSession session);

// 取被公钥加密的会话密钥；返回字节数，-1 表示失败。
int32_t nexio_ai_wrap_key(NexioAiSession session, uint8_t *out, int32_t capacity);

// 加密正文：iv_out 写 12 字节，ct_out 写「密文 || tag」；返回密文长度，-1 表示失败。
int32_t nexio_ai_encrypt(NexioAiSession session, const uint8_t *plain, int32_t plain_len,
                         uint8_t *iv_out, int32_t iv_capacity,
                         uint8_t *ct_out, int32_t ct_capacity);

// 解密「密文 || tag」；返回明文字节数，-1 表示失败。
int32_t nexio_ai_decrypt(NexioAiSession session, const uint8_t *iv, int32_t iv_len,
                         const uint8_t *ciphertext, int32_t ct_len,
                         uint8_t *out, int32_t out_capacity);

#ifdef __cplusplus
}
#endif

#endif  // NEXIO_H
