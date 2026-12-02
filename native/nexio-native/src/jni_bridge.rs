//! JNI 桥接层。只做参数搬运与 panic 兜底，算法在 `pixels` / `pyramid` / `bitmap`。

use std::cell::RefCell;
use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JIntArray, JObject, JObjectArray, ReleaseMode};
use jni::objects::JString;
use jni::sys::{jboolean, jint, jobject, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;

use crate::pixels::DominantScratch;
use crate::{bitmap, pyramid};

thread_local! {
    /// 直方图缓冲跟着采样线程复用，避免每 120ms 分配 100KB。
    static DOMINANT_SCRATCH: RefCell<DominantScratch> = RefCell::new(DominantScratch::default());
}

/// `NativePixels.blurBitmapInPlace(bitmap, radius)`：直接在位图内存上就地模糊，
/// 省掉 `getPixels → IntArray → setPixels` 三次整图拷贝；不可用时返回 false。
#[no_mangle]
pub extern "system" fn Java_com_haooz_chedule_data_NativePixels_blurBitmapInPlace(
    env: JNIEnv,
    _class: JClass,
    bitmap: JObject,
    radius: jint,
) -> jboolean {
    if radius < 2 {
        return JNI_FALSE;
    }
    let raw_env = env.get_raw();
    let raw_bitmap = bitmap.as_raw();
    let ok = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        bitmap::blur_in_place_bitmap(raw_env, raw_bitmap, radius as usize)
    }))
    .unwrap_or(false);
    if ok {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

/// `NativePixels.backdropPyramid(...)` 的本地实现：返回第 1 级到第 `levelCount-1` 级，
/// 失败返回 null，由 Kotlin 侧回退到内置实现。
#[no_mangle]
pub extern "system" fn Java_com_haooz_chedule_data_NativePixels_backdropPyramid(
    mut env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
    width: jint,
    height: jint,
    level_count: jint,
    blur_radius: jint,
) -> jobject {
    if width <= 0 || height <= 0 || level_count <= 1 || blur_radius < 0 {
        return std::ptr::null_mut();
    }
    let (w, h, count, radius) = (
        width as usize,
        height as usize,
        level_count as usize,
        blur_radius as usize,
    );
    let len = w * h;

    // 输入直接锁定数组内存（不回写），省掉一次 4MB 级拷贝。
    let levels = {
        let elements = match unsafe { env.get_array_elements(&pixels, ReleaseMode::NoCopyBack) }
        {
            Ok(elements) => elements,
            Err(_) => return std::ptr::null_mut(),
        };
        let ptr = elements.as_ptr() as *const u32;
        if ptr.is_null() {
            return std::ptr::null_mut();
        }
        let view: &[u32] = unsafe { std::slice::from_raw_parts(ptr, len) };
        match std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
            pyramid::build_pyramid(view, w, h, count, radius)
        })) {
            Ok(levels) if !levels.is_empty() => levels,
            _ => return std::ptr::null_mut(),
        }
    };

    let element_class = match env.find_class("[I") {
        Ok(class) => class,
        Err(_) => return std::ptr::null_mut(),
    };
    let array: JObjectArray =
        match env.new_object_array(levels.len() as jint, element_class, JObject::null()) {
            Ok(array) => array,
            Err(_) => return std::ptr::null_mut(),
        };

    for (index, level) in levels.iter().enumerate() {
        let ints: &[jint] = unsafe {
            std::slice::from_raw_parts(level.pixels.as_ptr() as *const jint, level.pixels.len())
        };
        let level_array = match env.new_int_array(level.pixels.len() as jint) {
            Ok(array) => array,
            Err(_) => return std::ptr::null_mut(),
        };
        if env
            .set_int_array_region(&level_array, 0, ints)
            .is_err()
        {
            return std::ptr::null_mut();
        }
        if env
            .set_object_array_element(&array, index as jint, level_array)
            .is_err()
        {
            return std::ptr::null_mut();
        }
    }
    array.into_raw()
}

/// `NativePixels.readRawCache(path, bitmap)`：把原始像素缓存直接读进位图内存。
#[no_mangle]
pub extern "system" fn Java_com_haooz_chedule_data_NativePixels_readRawCache(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    bitmap: JObject,
) -> jboolean {
    let path: String = match env.get_string(&path) {
        Ok(path) => path.into(),
        Err(_) => return JNI_FALSE,
    };
    let raw_env = env.get_raw();
    let raw_bitmap = bitmap.as_raw();
    let ok = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        bitmap::read_raw_into(raw_env, raw_bitmap, &path)
    }))
    .unwrap_or(false);
    if ok {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

/// `NativePixels.writeRawCache(path, bitmap)`：把位图内存直接写成原始像素缓存。
#[no_mangle]
pub extern "system" fn Java_com_haooz_chedule_data_NativePixels_writeRawCache(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    bitmap: JObject,
) -> jboolean {
    let path: String = match env.get_string(&path) {
        Ok(path) => path.into(),
        Err(_) => return JNI_FALSE,
    };
    let raw_env = env.get_raw();
    let raw_bitmap = bitmap.as_raw();
    let ok = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        bitmap::write_raw_from(raw_env, raw_bitmap, &path)
    }))
    .unwrap_or(false);
    if ok {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

/// `NativePixels.measureLightnessIsLight(bitmap)`：直接采样位图内存判断明暗。
/// 返回 1 = 亮、0 = 暗、-1 = 不可用（调用方回退）。
#[no_mangle]
pub extern "system" fn Java_com_haooz_chedule_data_NativePixels_measureLightnessIsLight(
    env: JNIEnv,
    _class: JClass,
    bitmap: JObject,
) -> jint {
    let raw_env = env.get_raw();
    let raw_bitmap = bitmap.as_raw();
    match std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        bitmap::is_light(raw_env, raw_bitmap)
    })) {
        Ok(Some(true)) => 1,
        Ok(Some(false)) => 0,
        _ => -1,
    }
}

/// 顶栏条带主色，返回 `0xFFRRGGBB`；0 表示不可用（颜色恒带 alpha，不可能是 0）。
#[no_mangle]
pub extern "system" fn Java_com_haooz_chedule_data_NativePixels_pickDominantColorNative(
    env: JNIEnv,
    _class: JClass,
    bitmap: JObject,
    prev: jint,
    has_prev: jboolean,
) -> jint {
    let raw_env = env.get_raw();
    let raw_bitmap = bitmap.as_raw();
    let color = DOMINANT_SCRATCH.with(|cell| match cell.try_borrow_mut() {
        Ok(mut scratch) => catch_unwind(AssertUnwindSafe(|| {
            bitmap::pick_dominant_color(
                raw_env,
                raw_bitmap,
                prev as u32,
                has_prev != JNI_FALSE,
                &mut scratch,
            )
        }))
        .unwrap_or(None),
        // 重入时放弃本次，宁可维持原色也不炸主线程
        Err(_) => None,
    });
    color.map(|value| value as jint).unwrap_or(0)
}
