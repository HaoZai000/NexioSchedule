package com.haooz.chedule.data

import com.haooz.chedule.data.platform.AppInfo
import com.haooz.chedule.data.platform.DeviceInfo
import com.haooz.chedule.data.platform.PrivacyConsent
import com.haooz.chedule.data.platform.StatsReporter
import com.haooz.chedule.data.platform.currentDeviceInfo
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.util.optInt
import com.haooz.chedule.data.util.optLong
import com.haooz.chedule.data.util.optString
import com.haooz.chedule.data.util.parseJsonObject
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 上报负载的字段契约：锁住服务端既有统计口径的九个键 —— `device_id` / `event_type` / `timestamp` / `app_version` / `device_model` / `brand` / `manufacturer` / `android_version` / `sdk_level`，改名或漏掉会导致服务端维度数据静默归零。
 * 隔离：[com.haooz.chedule.data.platform.StatsReporter] 是 object 且 `deviceId` 有内存缓存，全类共用一个 [com.haooz.chedule.data.storage.InMemoryKeyValueStore] 实例，避免 install 标记互相干扰。
 */
class StatsReporterPayloadTest {

    companion object {
        private val sharedStore = InMemoryKeyValueStore()
    }

    @BeforeTest
    fun setUp() {
        AppStorage.init { sharedStore }
        // 负载装配有同意闸门；契约测试默认按「已同意」跑，未同意分支另有用例覆盖。
        PrivacyConsent.setConsented()
        AppInfo.init("1.6.5-test")
        // StatsReporter 是全局 object，deviceId 会跨测试类残留；
        // 而别的测试类可能已把 AppStorage 指向另一个存储 —— 不清就会假失败。
        StatsReporter.resetForTest()
    }

    private fun payload(eventType: String) =
        parseJsonObject(StatsReporter.buildPayload(eventType))

    @Test
    fun `十个上报字段一个都不能少`() {
        val expected = setOf(
            "device_id",
            "event_type",
            "timestamp",
            "app_version",
            "device_model",
            "brand",
            "manufacturer",
            "android_version",
            "sdk_level",
            // 新增平台维度；服务端旧版本会忽略，不破坏旧口径
            "platform",
        )
        assertEquals(expected, payload("install").keys, "上报字段集合变化，需同步服务端统计口径")
    }

    /** 平台标签按 sdk_level / brand 推导，与后端 derivePlatform 的兜底口径一致。 */
    @Test
    fun `platform 标签推导`() {
        fun tag(sdk: Int, brand: String) =
            StatsReporter.platformTag(DeviceInfo("m", brand, brand, "1.0", sdk))
        assertEquals("android", tag(35, "Xiaomi"))
        assertEquals("ios", tag(0, "Apple"))
        // 老版 iOS 客户端的 brand 是 osFamily 名，也要归进 iOS
        assertEquals("ios", tag(0, "IOS"))
        assertEquals("desktop", tag(0, "Mac OS X"))
        assertEquals("desktop", tag(0, "Linux"))
        // 鸿蒙：sdk_level 为 0，brand 固定 "HarmonyOS"
        assertEquals("harmony", tag(0, "HarmonyOS"))
        assertEquals("harmony", tag(0, "Harmony"))
    }

    @Test
    fun `event_type 原样透传`() {
        assertEquals("active", payload("active").optString("event_type"))
    }

    @Test
    fun `app_version 取自 AppInfo`() {
        assertEquals("1.6.5-test", payload("install").optString("app_version"))
    }

    @Test
    fun `timestamp 是合理的毫秒时间戳`() {
        val ts = payload("install").optLong("timestamp", 0L)
        // 2020-01-01 之后、2100 年之前，足以发现「误用秒」或「恒为 0」
        assertTrue(ts > 1_577_836_800_000L, "timestamp 过小，可能误用了秒: $ts")
        assertTrue(ts < 4_102_444_800_000L, "timestamp 过大: $ts")
    }

    /** device_id 由平台稳定标识派生，格式必须符合服务端校验。 */
    @Test
    fun `device_id 是合法的稳定标识`() {
        val id = payload("install").optString("device_id")
        assertTrue(id.isNotBlank(), "device_id 不能为空")
        assertTrue(
            Regex("^[A-Za-z0-9_-]{8,64}$").matches(id),
            "device_id 格式不合法: $id",
        )
    }

    /** 重复上报必须复用同一个 device_id，否则服务端会把一台设备统计成多台。 */
    @Test
    fun `多次构造 payload 的 device_id 保持一致`() {
        val a = payload("install").optString("device_id")
        val b = payload("active").optString("device_id")
        val c = payload("install").optString("device_id")
        assertEquals(a, b)
        assertEquals(b, c)
    }

    /** 设备标识来自平台，不再落盘到共享偏好。 */
    @Test
    fun `device_id 不写入 stats_prefs`() {
        payload("install")
        val stored = AppStorage.store("stats_prefs").getString("device_id", "")
        assertTrue(stored.isEmpty(), "不应再把设备标识落盘: $stored")
    }

    /** 清掉内存缓存（模拟冷启动）后，平台标识仍应保持一致。 */
    @Test
    fun `清除内存缓存后 device_id 不变`() {
        val first = payload("install").optString("device_id")
        StatsReporter.resetForTest()
        val second = payload("active").optString("device_id")
        assertEquals(first, second)
    }

    /** 合规：未同意时负载里不能出现任何设备信息，且不能读到稳定设备标识。 */
    @Test
    fun `未同意时负载不含设备信息`() {
        PrivacyConsent.revoke()
        val obj = payload("install")
        assertEquals("", obj.optString("device_id"))
        assertEquals("", obj.optString("device_model"))
        assertEquals("", obj.optString("brand"))
        assertEquals("", obj.optString("manufacturer"))
        assertEquals("", obj.optString("android_version"))
        assertEquals(0, obj.optInt("sdk_level", -1))
    }

    /** 同意前不得读 ANDROID_ID；同意后同一进程仍应拿到平台标识。 */
    @Test
    fun `未同意时 ensureDeviceId 返回空`() {
        PrivacyConsent.revoke()
        StatsReporter.resetForTest()
        assertEquals("", StatsReporter.ensureDeviceId())

        PrivacyConsent.setConsented()
        assertTrue(StatsReporter.ensureDeviceId().isNotBlank())
    }

    @Test
    fun `设备字段来自 currentDeviceInfo`() {
        val device = currentDeviceInfo()
        val obj = payload("install")
        assertEquals(device.sdkLevel, obj.optInt("sdk_level", -999))
        assertEquals(device.osVersion, obj.optString("android_version"))
        assertEquals(device.model, obj.optString("device_model"))
        assertEquals(device.brand, obj.optString("brand"))
        assertEquals(device.manufacturer, obj.optString("manufacturer"))
    }

    /** 上报体必须是合法 JSON 对象（服务端按 JSON 解析）。 */
    @Test
    fun `payload 是合法 JSON 对象`() {
        val raw = StatsReporter.buildPayload("install")
        assertTrue(raw.startsWith("{") && raw.endsWith("}"), "必须是 JSON 对象: $raw")
        // 能被重新解析即说明结构合法
        payload("install")
    }
}
