# HYPEROS_GLASS.md — HyperOS 系统柔光玻璃接入手册

让 App 的某个 View 用上**框架层真实的柔光玻璃**，材质由 system_server / RenderThread 绘制，和系统控件走同一条管线，不是 App 自己拿 shader 画的仿制品。

适用：小米 / Redmi 的 HyperOS（澎湃 OS），已确认由 `com.android.provision`（开机引导，小米 17 / OS4.0.8.0，targetSdk 37）实测使用。非小米 ROM 上所有 `setMi*` 方法都不存在，必须回退。

> **证据等级标注**：`[确证]` 来自 Provision.apk 的 `dexdump -d` 反汇编；`[推断]` 是从指令推导但没有运行验证；`[未验证]` 是国内第三方 App 环境下的空白项。

---

## 1. 能力边界

| 能做 | 不能做 |
|---|---|
| 让**任意 View**（含 Compose 的 `AndroidView`）盖上一层框架玻璃 | 给 Compose 的 `Modifier.background` 直接加材质，必须是真实 View |
| 调模糊半径、材质类型、混色、边缘 bloom、阴影、渐变模糊 | 自定义玻璃的光学参数（折射率/粗糙度之类），只能换整数档位 |
| 玻璃放在卡片、按钮、底栏、浮层任意容器 | 影响玻璃后面的内容（它采样的是窗口下的背景层） |

玻璃是**框架在合成阶段采样并绘制**的：View 自己画的东西会在玻璃**上面**，玻璃不会吃掉 View 的子内容。`clipToOutline` 只决定玻璃的裁切形状。

---

## 2. 环境门禁（四道）

Provision 的 `GlassMaterialHelper.isSupported()` 只有三道，真正跑之前还会过一道低端机判定 `[确证]`：

```java
HyperMaterialUtils.isSupport()        // 系统级：这台机器有没有背景模糊能力
  && HyperMaterialUtils.isSupportGlass()   // 系统级：有没有玻璃材质能力
  && HyperMaterialUtils.isFeatureEnable(ctx) // 用户级：设置里开没开
// 然后才是 ProvisionLibUtils.isLowDevice() —— 低端机直接放弃
```

属性来源（`HyperMaterialUtils.<clinit>`）`[确证]`：

| 属性 / 键 | 类型 | 默认 | 含义 |
|---|---|---|---|
| `persist.sys.background_blur_supported` | bool | `false` | 整机模糊能力 |
| `persist.sys.bionic_material_supported` | bool | `false` | **玻璃材质能力**，这一位才是柔光玻璃的开关 |
| `persist.sys.background_blur_status_default` | bool | `false` | 出厂默认开关 |
| `persist.sys.advanced_visual_release` | int | `-1` | HyperOS > 1 时的材质版本号 |
| `persist.sys.background_blur_version` | int | `-1` | HyperOS 1 时的材质版本号 |
| `Settings.Secure.background_blur_enable` | int | 跟随默认值 | 用户开关（控制中心/设置里那个） |
| `Settings.Secure.material_style` | int | `-1` | 用户的"材质风格"档位，影响最终观感 |

`isFeatureEnable(ctx)` 的实际逻辑 `[确证]`：先看 `mIsSupport`，为 `false` 直接返回 `false`；否则读 `Settings.Secure.background_blur_enable`，结果缓存进 `mEnable`。另有 `isForceEnable` 这个 public static 常量，反编译值是 `true`，是留给部分系统进程强制开的口子。

`Settings.Secure.material_style` 由 `getMaterialType(ctx)` 读取，`isEnableBionics(ctx)` 用 `!= 0` 判断有没有开"仿生"材质。这一档不是 `setMiViewMaterialType` 的入参，但它会让系统画出来的玻璃换一种观感 `[未验证]`。

第三方 App 读 `Settings.Secure` 需要 `READ_SECURE_SETTINGS`——**普通 App 拿不到**，所以这三层只能自己降级成"探测方法能不能调通"。

> 实践结论：这三道门禁是给系统 App 用的。第三方 App 抄不到 `SystemProperties` 和 `Settings.Secure`，只能靠**反射探测 + 调用结果**判断，见 §8。

---

## 3. 调用序列

### 3.1 Provision 原版：9 步 `[确证]`

`GlassMaterialHelper.apply(View)` 逐条对应（顺序不能换）：

| # | 方法 | 参数 | 作用 |
|---|---|---|---|
| 1 | `setMiViewBlurMode(int)` | `1` | 打开自身模糊 |
| 2 | `setMiBackgroundBlendColors(ArrayList)` | 空表 | 不叠加背景混色 |
| 3 | `setMiViewMaterialType(int)` | `1` | 材质类型 = 玻璃 |
| 4 | `setMiGlass(float[])` | 42 个 float | 玻璃光学参数（唯一预设） |
| 5 | `setMiBackgroundBlurMode(int)` | `1` | 打开背景模糊 |
| 6 | `setMiBackgroundBlurType(int)` | `0` | 模糊类型 |
| 7 | `setMiBackgroundBlurRadius(int)` | `0` | 背景模糊半径清零（半径交给第 9 步） |
| 8 | `setPassWindowBlurEnabled(boolean)` | `false` | 不用穿透窗口模糊 |
| 9 | `setMiGlassBlurRadius(int, int)` | `70, 500` | 小半径 / 大半径，单位 dp |

第 4 步的常量 `GLASS_DATA` 与第 9 步的 `70/500` 就是全部"样式"了——Provision 整个 APK 里**只有这一套**。

### 3.2 框架封装：5 步 `[确证]`

`HyperMaterialUtils.applyContainerWithGlass(View, GlassConfig)` 是同一件事的干净版本：

```java
setBackgroundBlurMode(view, 1);
setViewBlurMode(view, 1);
setMiViewMaterialType(view, 1);
if (glass.hasBlurRadius()) setMiGlassBlurRadius(view, glass.smallBlurRadius, glass.bigBlurRadius);
setGlass(view, glass.shaderParams);
```

比 9 步少的 4 步（不设混色、模糊类型、背景半径、穿透模糊）是"把 View 恢复成干净状态"，如果你的 View 没被别处改过就可以省。

`GlassConfig` 结构 `[确证]`：

```java
class GlassConfig {
    final float[] shaderParams;   // 42 个，clone 存
    final int smallBlurRadius;    // <=0 表示不设
    final int bigBlurRadius;
    boolean hasBlurRadius() { return smallBlurRadius > 0 && bigBlurRadius > 0; }
}
```

### 3.3 关闭与重刷 `[确证]`

```java
// disable(view)：只要 3 步
setMiViewBlurMode(view, 0);
setMiBackgroundBlurMode(view, 0);
setMiViewMaterialType(view, 0);

// reapply(view)：先把模糊关掉，再完整 apply 一遍
// —— View 尺寸变化、切深浅色、从后台回来时用这个，不要直接重复 apply
```

---

## 4. View 上的方法全表（21 个）`[确证]`

`miuix.core.util.MiuiBlurUtils` 用 `View.class.getMethod(...)` 懒加载这 21 个，全部 public，全部在 `android.view.View` 上：

| 高层封装 | 目标方法 | 签名 |
|---|---|---|
| `setViewBlurMode` | `setMiViewBlurMode` | `(int)` |
| `setBackgroundBlurMode` | `setMiBackgroundBlurMode` | `(int)` |
| `setBackgroundBlurType` | `setMiBackgroundBlurType` | `(int)` |
| `setBackgroundBlurRadius` | `setMiBackgroundBlurRadius` | `(int)` |
| `setBackgroundBlendConfig` | `setMiBackgroundBlendColors` | `(ArrayList)` |
| `addBackgroundBlenderColor` | `addMiBackgroundBlendColor` | `(int, int)` |
| `clearBackgroundBlendConfig` | `clearMiBackgroundBlendColor` | `()` |
| `setBackgroundLightBlendMode` | `setMiBackgroundLightBlendMode` | `(int)` |
| `setGlass` | `setMiGlass` | `(float[])` |
| `setMiGlassBlurRadius` | `setMiGlassBlurRadius` | `(int, int)` |
| `setMiViewMaterialType` | `setMiViewMaterialType` | `(int)` |
| `setPassWindowBlurEnabled` | `setPassWindowBlurEnabled` | `(boolean)` |
| `getPassWindowBlurEnabled` | `getPassWindowBlurEnabled` | `()` → `boolean` |
| `isPassWindowBlurWhitelisted` | `isPassWindowBlurWhitelisted` | `(String)` → `boolean` |
| `setColorAdjust` | `setMiColorAdjust` | `(ArrayList)` |
| `setMiBlurWinType` | `setMiBlurWinType` | `(int)` |
| `setSelfBlur` | `setMiSelfBlur` | `(int, ArrayList)` |
| `setSelfBlur`（三参重载） | `setMiSelfBlur` | `(int, ArrayList, int)` |
| `setMiSelfBlurEnhanceFlag` | `setMiSelfBlurEnhanceFlag` | `(int, int)` |
| `setMixEffectEnabled` | `setMixEffectEnabled` | `(boolean)` |
| `setBackgroundGradientBlurParams` | `setBackgroundGradientBlurParams` | `(float[], int)` |

注意最后一个**没有 `setMi` 前缀**，但确实挂在 `View` 上，别以为写错了。

实参取值分布（Provision 全包统计）`[确证]`：

| 参数 | 出现过的值 |
|---|---|
| `setMiViewMaterialType` | 只有 `1` |
| `setMiViewBlurMode` | `0`（关）/ `1`（模糊）/ `2` / `3` |
| `setMiBackgroundBlurMode` | `0`（关）/ `1`（模糊）/ `2` |
| `setMiBackgroundBlurType` | `0` |
| `setMiGlassBlurRadius` | `(70, 500)` |

`2` / `3` 是系统内部的窗口级/采样源模式，Provision 里只零星出现，语义 `[未验证]`，不要乱填。

---

## 5. 参数详解

### 5.1 GLASS_DATA：42 个 float `[确证]`

`GlassMaterialHelper.GLASS_DATA`，按 `fill-array-data` 逐字取出：

```
0.5,   1.0,   0.0,   1.0,   0.8,   4.0,
0.4,   0.15,  0.0,   1.0,   0.05,  1.0,
1.0,   1.0,   0.1,   0.1,   0.7,   1.2,
1.0,   20.0,  1.0,   1000.0, 400.0, 0.2,
1.0,  -0.3,   0.5,   0.0,   1.0,   0.7,
0.25,  1.0,   1.5,   3.0,   0.0,   11.0,
0.0,   1.0,   1.0,   0.17,  0.23,  0.16
```

这是**唯一一份玻璃光学参数**，没有第二套可对照，所以逐位语义没有官方说明 `[未验证]`。能确定的是：

- 数值里出现 `1000.0` / `400.0` / `20.0` / `11.0` 这类量级差异极大的数，说明是**混合了多种单位的打包结构**（半径、强度、角度、阈值混在一起），不是一组同质系数
- 最后 3 个 `0.17 / 0.23 / 0.16` 是 0~1 之间的小数，位置在末尾，`[推断]` 是颜色或透明度类系数
- 中间的 `-0.3` 是唯一的负数，`[推断]` 是方向/偏移类参数

**结论：不要试图手改这 42 个数**。改一位就可能让玻璃变黑、消失或过曝；要调观感请改 §5.2 的半径和 §5.3 的混色/描边。

### 5.2 模糊半径

`setMiGlassBlurRadius(70, 500)`：同时给小、大两个半径，单位 dp。`[推断]` 框架按控件尺寸在两者之间取，小控件偏 70、大面积容器偏 500——但两个值是"一对配置"而不是"二选一开关"，别只传一个。`GlassConfig.hasBlurRadius()` 要求两者都 > 0，任一为 0 就整体不设半径、走框架默认。

`GlassConfig.hasBlurRadius()` 要求两者都 > 0，任一为 0 就不设半径、走框架默认。

### 5.3 观感的其它旋钮

玻璃本体之外，框架还认这几组（全在 `MaterialConfig$*` 里）：

| 配置 | 字段 | 作用 |
|---|---|---|
| `ColorBlendConfig` | `int[] blendColors`, `int[] blendModes` | 玻璃上叠的混色层，两个数组一一对应 |
| `BloomStrokeConfig` | 描边参数 | 边缘高光，`MaterialToken` 里对应 `BloomStrokeToken.Glass_Stroke_Small_Light` |
| `ShadowConfig` | 阴影 | 玻璃下方的投影 |

`MaterialToken.Builder(int type, String token, String variant)` 是系统里的"样式命名"：Provision 卡片玻璃用 `(30, "glass-card", "light")`，再 `setColorBlend` / `setBlur` / `setBloomStroke` / `setShadow` 拼出来。这个 `30` 是 token 类型，**不是** `setMiViewMaterialType` 的值（后者固定 `1`），别混。

---

## 6. 反射怎么写

Provision 用的是**最稳的那一种** `[确证]`：

```java
View.class.getDeclaredMethod(name, types)  // 在 View 本身找，不是 view.getClass()
method.setAccessible(true)
method.invoke(view, args)
```

三个要点：

1. **`View.class` 而不是 `view.javaClass`**。`getMethod` 会顺着继承链找，遇到某 ROM 给子类加了同名 private 方法就会拿到错的那个；`getDeclaredMethod` 锁死基类。
2. **`setAccessible(true)` 必须调**。方法即使是 public，被 OEM 标成非 SDK 后 `invoke` 可能被拦，`setAccessible` 至少能过 `IllegalAccessException`。
3. **`miuix.*` 类不能直接引**。第三方 App 的 classpath 里没有 `miuix.core.util.MiuiBlurUtils`，所以只能自己抄方法名，不能 `import`。

---

## 7. 接入模板

放 `ui-shared/src/androidMain/`，只在 Android 上编译：

```kotlin
package com.haooz.chedule.ui.glass

import android.util.Log
import android.view.View

/** HyperOS 系统柔光玻璃。材质由框架绘制，不是 App shader。 */
internal object HyperOSGlass {
    private const val TAG = "HyperOSGlass"

    /** Provision 的 GLASS_DATA，逐字一致，勿改。 */
    private val GLASS_DATA = floatArrayOf(
        0.5f, 1.0f, 0.0f, 1.0f, 0.8f, 4.0f,
        0.4f, 0.15f, 0.0f, 1.0f, 0.05f, 1.0f,
        1.0f, 1.0f, 0.1f, 0.1f, 0.7f, 1.2f,
        1.0f, 20.0f, 1.0f, 1000.0f, 400.0f, 0.2f,
        1.0f, -0.3f, 0.5f, 0.0f, 1.0f, 0.7f,
        0.25f, 1.0f, 1.5f, 3.0f, 0.0f, 11.0f,
        0.0f, 1.0f, 1.0f, 0.17f, 0.23f, 0.16f,
    )
    private const val BLUR_SMALL = 70
    private const val BLUR_BIG = 500

    @Volatile
    private var available: Boolean? = null

    /** 只探测方法存在，不做系统属性门禁（第三方 App 读不到）。 */
    fun isAvailable(): Boolean {
        available?.let { return it }
        val ok = runCatching {
            View::class.java.getDeclaredMethod("setMiGlass", FloatArray::class.java)
        }.isSuccess
        available = ok
        if (!ok) Log.w(TAG, "platform glass unavailable")
        return ok
    }

    fun apply(view: View): Boolean = runCatching {
        call(view, "setMiViewBlurMode", INT, 1)
        call(view, "setMiBackgroundBlendColors", ArrayList::class.java, ArrayList<Any>())
        call(view, "setMiViewMaterialType", INT, 1)
        call(view, "setMiGlass", FloatArray::class.java, GLASS_DATA)
        call(view, "setMiBackgroundBlurMode", INT, 1)
        call(view, "setMiBackgroundBlurType", INT, 0)
        call(view, "setMiBackgroundBlurRadius", INT, 0)
        call(view, "setPassWindowBlurEnabled", BOOLEAN, false)
        method("setMiGlassBlurRadius", INT, INT).invoke(view, BLUR_SMALL, BLUR_BIG)
        true
    }.onFailure { Log.w(TAG, "apply failed: ${it.message}") }.getOrDefault(false)

    /** 3 步关掉，View 复用时先调这个。 */
    fun disable(view: View): Boolean = runCatching {
        call(view, "setMiViewBlurMode", INT, 0)
        call(view, "setMiBackgroundBlurMode", INT, 0)
        call(view, "setMiViewMaterialType", INT, 0)
        true
    }.onFailure { Log.w(TAG, "disable failed: ${it.message}") }.getOrDefault(false)

    /** 尺寸变化/切深浅色后重刷：先关再开。 */
    fun reapply(view: View): Boolean = disable(view) && apply(view)

    private fun method(name: String, vararg types: Class<*>) =
        View::class.java.getDeclaredMethod(name, *types).also { it.isAccessible = true }

    private fun call(view: View, name: String, type: Class<*>, value: Any) {
        method(name, type).invoke(view, value)
    }

    private val INT = Int::class.javaPrimitiveType!!
    private val BOOLEAN = Boolean::class.javaPrimitiveType!!
}
```

用法：`AndroidView(factory = { MyGlassView(it) })`，在 `onAttachedToWindow` 和 `onSizeChanged` 里调 `reapply`。

**关键：View 必须先有宽高再 apply**，`width/height` 为 0 时框架拿不到尺寸，玻璃不出现。

### 与现有实现的差异

`HyperOSGlassButton.android.kt` 里的 `HyperOSGlassMaterial` 是早期版本，和本模板有三处不同，不影响已经跑通的效果，但值得对齐：

| 项 | 现有 | 本模板 |
|---|---|---|
| 取方法 | `view.javaClass.getMethod(...)` | `View::class.java.getDeclaredMethod(...)` + `isAccessible` |
| 复位 | 无 | 有 `disable` / `reapply`（3 步） |
| 门禁 | 只探方法存在 | 同（第三方 App 抄不到系统属性） |

---

## 8. 降级策略（必须写）

三层兜底，从上到下：

1. `isAvailable()` 通过 → 玻璃走框架
2. 不通过（非小米 ROM、老系统）→ Compose 自绘近似（项目里是 `SoftGlassSurface` / `LiquidGlassBottomBar` 那套）
3. 自绘也没有采样源（没壁纸）→ 纯色底 + 描边

判定不要写在 Composable 的 composition 里做 IO，缓存到 `object` 的 `@Volatile` 字段，一次就够。

---

## 9. 坑

| 坑 | 现象 | 处理 |
|---|---|---|
| View 尺寸为 0 时 apply | 调成功但看不见玻璃 | 在 `onSizeChanged` 里补一次 `reapply` |
| 复用 View / 换肤 | 旧材质残留、颜色不对 | `reapply`（先 disable 再 apply） |
| 反复 apply | 越叠越糊/发黑 | 只在尺寸变化后刷新，别在每帧里调 |
| `view.javaClass.getMethod` | 某些 ROM 上找不到方法 | 一律 `View.class.getDeclaredMethod` |
| 非小米 ROM | `NoSuchMethodException` | `isAvailable()` 直接短路，不要 log 成 error |
| `setMiBackgroundBlendColors` 传 `List` | `NoSuchMethodException` | 必须传 `ArrayList`，签名是 `(Ljava/util/ArrayList;)V` |
| 低端机 | 方法存在但无效果 | 抄不到 `isLowDevice`，只能用"有没有渲染"肉眼兜底 |

---

## 10. 怎么验证生效

1. **方法存不存在**：`isAvailable()` 打一行 log，`HyperOSGlass: platform glass unavailable` 出现就是没有。
2. **调用有没有抛**：`apply failed: xxx`，看 message 是 `NoSuchMethodException`（方法不存在）还是 `IllegalAccessException`（hidden API 拦了）。
3. **玻璃有没有画**：截图看玻璃区域是否采样到了背后的壁纸/内容；把壁纸换成高对比图更容易看出来。玻璃生效时，View 背后的内容会**模糊且带边缘折射**，自绘近似通常只是均匀高斯。
4. **对比基准**：在同一台机器上找系统自带界面的玻璃（控制中心、设置里的卡片、开机引导页）截图对照，重点看边缘有没有折射亮边。

logcat 过滤：`adb logcat -s HyperOSGlass`。

---

## 11. 证据与空白

**来源**：`~/.trae-cn/attachments/..._开机引导_17.apk`（`com.android.provision`，小米 17 / OS4.0.8.0 / CP2A.260605.016，targetSdk 37），`dexdump -d` 反汇编，逐个类读 `method@` / `field@` 索引。

**已确证**：9 步序列与实参、`GLASS_DATA` 42 值、`70/500`、`disable`/`reapply` 语义、21 个方法的签名与接收类、门禁属性名与取值逻辑、`GlassConfig` 结构、`applyContainerWithGlass` 的 5 步等价实现、`MaterialToken(30, "glass-card", "light")` 的卡片样式。

**空白**：

| 项 | 状态 | 怎么补 |
|---|---|---|
| 第三方 App 反射能否过 hidden API | `[未验证]`。`setMiGlass` 是 public，按 AOSP 名单规则应是 `unsupported`（可调 + 警告），但没实测 | 小米真机装 debug 包，看 `apply failed` 的 message |
| HyperOS 2.x / 3.x 是否同样有这 21 个方法 | `[未验证]`，只在 4.0.8.0 上确认 | 多版本机器跑 `isAvailable()` |
| `materialType` 除 `1` 以外的取值 | `[未验证]`，Provision 只用 1 | 反编译系统设置/桌面等更多系统 App |
| `setMiViewBlurMode` 的 `2`/`3` 语义 | `[未验证]` | 同上 |
| 42 个 float 逐位含义 | `[未验证]`，无官方文档 | 只能靠改单个值 + 截图对比反推 |
| `isLowDevice()` 判定依据 | `[推断]` 读 `ro.config.low_ram` 之类 | 反编译 `ProvisionLibUtils` 确认 |
| `Settings.Secure.material_style` 的档位与观感对应 | `[未验证]`，只确认它存在且被 `isEnableBionics` 使用 | 在设置里逐档切换截图对比 |

---

## 12. 相关文件

| 文件 | 说明 |
|---|---|
| `ui-shared/src/androidMain/.../oobe/HyperOSGlassButton.android.kt` | 现有实现：欢迎页圆形箭头按钮，`HyperOSGlassMaterial` 内联了 9 步 |
| `ui-shared/src/commonMain/.../oobe/HyperOSActivationScreen.kt` | 调用点，`:660` 附近，失败回退 Compose 近似 |
| `ui-shared/src/commonMain/.../components/SoftGlassSurface.kt` | 自绘降级实现 |
