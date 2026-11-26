package com.haooz.chedule.ui.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.haooz.chedule.data.platform.NexioLog
import java.util.Locale

/**
 * 应用商店调起器：按当前机型拼对应厂商的 market 协议，拉起商店详情页更新
 */
object StoreOpener {

    private const val TAG = "StoreOpener"

    /** 各厂商应用商店包名，仅用于日志标注，不用于显式 Intent（避免 queries 依赖）。 */
    private val VIVO_BRANDS = setOf("vivo", "iqoo")
    private val OPPO_BRANDS = setOf("oppo", "oneplus", "realme")
    private val XIAOMI_BRANDS = setOf("xiaomi", "redmi", "poco")
    private val HONOR_BRANDS = setOf("honor")
    private val HUAWEI_BRANDS = setOf("huawei")
    private val MEIZU_BRANDS = setOf("meizu")
    private val SAMSUNG_BRANDS = setOf("samsung")

    /**
     * 已上架应用商店的品牌白名单。只有本机能匹配到其中之一，才显示「应用商店更新」入口。
     * 目前上架：OPPO（含一加/realme）、vivo（含 iQOO）、华为。
     * 注意荣耀已从华为独立（brand=honor），未上架，不能混入 HUAWEI_BRANDS。
     */
    private val LISTED_BRANDS = VIVO_BRANDS + OPPO_BRANDS + HUAWEI_BRANDS

    /**
     * 当前机型是否属于已上架商店之一。UI 据此决定是否展示商店更新入口；
     * 未上架的机型跳过去只会看到「应用未找到」，不如不显示。
     */
    fun isStoreListed(): Boolean {
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.ROOT)
        val brand = Build.BRAND.lowercase(Locale.ROOT)
        return manufacturer in LISTED_BRANDS || brand in LISTED_BRANDS
    }

    /**
     * 调起商店。成功发出 Intent（商店或浏览器）返回 true；彻底失败返回 false。
     * 须在主线程调用。
     */
    fun open(context: Context): Boolean {
        val pkg = context.packageName
        val uri = marketUri(pkg)
        NexioLog.i(TAG, "open store: brand=${Build.BRAND}, manufacturer=${Build.MANUFACTURER}, uri=$uri")
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            NexioLog.w(TAG, "market protocol has no handler, fallback to browser", e)
            openFallback(context, pkg)
        } catch (e: Exception) {
            NexioLog.e(TAG, "startActivity failed, fallback to browser", e)
            openFallback(context, pkg)
        }
    }

    /** 浏览器回退：应用宝网页版详情页，国内各品牌 ROM 均可打开。 */
    private fun openFallback(context: Context, pkg: String): Boolean = try {
        val url = "https://sj.qq.com/appdetail/$pkg"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        NexioLog.i(TAG, "opened browser fallback: $url")
        true
    } catch (e: Exception) {
        NexioLog.e(TAG, "browser fallback failed", e)
        false
    }

    /** 按品牌拼 market 协议。internal 便于后续加单元测试。 */
    internal fun marketUri(pkg: String): String {
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.ROOT)
        val brand = Build.BRAND.lowercase(Locale.ROOT)
        return marketUri(manufacturer, brand, pkg)
    }

    internal fun marketUri(manufacturer: String, brand: String, pkg: String): String = when {
        manufacturer in VIVO_BRANDS || brand in VIVO_BRANDS ->
            // th_name=self_update 是自更新来源标识；th_update_delay=1 表示跳转后由用户手动点更新，
            // 不填则会立即自动下载（需要商店 8.1+，且会直接消耗流量）
            "market://details?id=$pkg&th_name=self_update&th_update_delay=1"

        manufacturer in OPPO_BRANDS || brand in OPPO_BRANDS ->
            // caller 带调用方包名；atd=false 手动下载（atd=true 需要提前申请自动下载权限才生效）
            // m 为统计模块标识，限制 10 字符内
            "market://details?id=$pkg&caller=$pkg&atd=false&m=nexio"

        manufacturer in XIAOMI_BRANDS || brand in XIAOMI_BRANDS ->
            "market://details?id=$pkg"

        manufacturer in HONOR_BRANDS || brand in HONOR_BRANDS ->
            "market://details?id=$pkg"

        manufacturer in HUAWEI_BRANDS || brand in HUAWEI_BRANDS ->
            "appmarket://details?id=$pkg"

        manufacturer in MEIZU_BRANDS || brand in MEIZU_BRANDS ->
            "mstore://details?package_name=$pkg&source_apkname=$pkg"

        manufacturer in SAMSUNG_BRANDS || brand in SAMSUNG_BRANDS ->
            "samsungapps://ProductDetail/$pkg"

        else -> "market://details?id=$pkg"
    }
}
