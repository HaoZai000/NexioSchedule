package com.haooz.chedule.widget

import android.app.AppOpsManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.KeyValueStore
import com.haooz.chedule.i18n.AndroidWidgetStr
import com.haooz.chedule.ui.activities.XiaomiWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

private const val HOME = "com.miui.home"
private const val INSTALL = "com.miui.home.launcher.action.INSTALL_WIDGET"
private const val SHORTCUT_OP = 10017

internal enum class PinResult { Requested, PermissionRequired, Unavailable }

internal fun XiaomiWidget.provider(glass: Boolean): Class<out XiaomiWidgetProvider> = when (this) {
    XiaomiWidget.Wide -> if (glass) XiaomiGlassWideWidgetProvider::class.java else XiaomiWideWidgetProvider::class.java
    XiaomiWidget.TodayTomorrow -> if (glass) XiaomiGlassTodayTomorrowWidgetProvider::class.java else XiaomiTodayTomorrowWidgetProvider::class.java
    XiaomiWidget.Compact -> if (glass) XiaomiGlassCompactWidgetProvider::class.java else XiaomiCompactWidgetProvider::class.java
    XiaomiWidget.Single -> if (glass) XiaomiGlassSingleWidgetProvider::class.java else XiaomiSingleWidgetProvider::class.java
}

internal val XiaomiWidget.standardProvider: Class<out AppWidgetProvider>
    get() = when (this) {
        XiaomiWidget.Wide -> CourseWidgetProviderStandard::class.java
        XiaomiWidget.TodayTomorrow -> TodayTomorrowCourseWidgetProvider::class.java
        XiaomiWidget.Compact -> CourseReminderSmallWidgetProvider::class.java
        XiaomiWidget.Single -> TodayCourseWidgetProviderStandard::class.java
    }

class XiaomiWideWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.Wide, CourseWidgetProviderStandard())
class XiaomiTodayTomorrowWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.TodayTomorrow, TodayTomorrowCourseWidgetProvider())
class XiaomiCompactWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.Compact, CourseReminderSmallWidgetProvider())
class XiaomiSingleWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.Single, TodayCourseWidgetProviderStandard())

class XiaomiGlassWideWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.Wide, CourseWidgetProviderStandard())
class XiaomiGlassTodayTomorrowWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.TodayTomorrow, TodayTomorrowCourseWidgetProvider())
class XiaomiGlassCompactWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.Compact, CourseReminderSmallWidgetProvider())
class XiaomiGlassSingleWidgetProvider : XiaomiWidgetProvider(XiaomiWidget.Single, TodayCourseWidgetProviderStandard())

// HyperOS 按 receiver 的 supportBackgroundBlur 绘制玻璃，RemoteViews 的底色无法撤销桌面材质。
internal object XiaomiWidgetGlass {
    private const val KEY_ENABLED = "soft_glass_enabled"
    private val preferences get() = AppStorage.store("xiaomi_widget_preferences")

    // 旧版本可能已保存 true；本地开关只表示偏好，不能充当解锁凭据。
    fun enabled(context: Context): Boolean =
        enabled(ThemeWidgetUnlock.isUnlocked(context), preferences)

    internal fun enabled(unlocked: Boolean, store: KeyValueStore): Boolean =
        unlocked && store.getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        if (enabled && !ThemeWidgetUnlock.isUnlocked(context)) return
        preferences.edit { putBoolean(KEY_ENABLED, enabled) }
        syncProviders(context)
        XiaomiWidgetProvider.refreshInstalled(context)
    }

    fun useGlassProvider(context: Context): Boolean =
        WidgetTextSizes.isXiaomi && enabled(context) && isHyperOs4()

    // 普通版在清单中默认启用，玻璃版默认停用。切回普通版时可直接撤销系统中的覆盖值。
    internal fun registrationChange(
        glassProvider: Boolean,
        glassSelected: Boolean,
        current: Int,
        hasWidgets: () -> Boolean,
    ): Int? {
        val wanted = glassProvider == glassSelected
        val target = when {
            !glassSelected -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            wanted -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        if (current == target) return null
        // 禁用仍在使用的 receiver 会删除桌面实例。等最后一份移除再收起旧入口。
        if (!wanted && hasWidgets()) return null
        return target
    }

    // 覆盖安装后 PackageManager 会保留之前的组件状态，首次启动时也要按本机解锁状态校正。
    @Synchronized
    fun syncProviders(context: Context) {
        if (!WidgetTextSizes.isXiaomi) return
        try {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val pm = context.packageManager
            val glassSelected = useGlassProvider(context)
            val changes = mutableListOf<Pair<ComponentName, Int>>()
            for (glass in listOf(glassSelected, !glassSelected)) {
                for (style in XiaomiWidget.entries) {
                    val component = ComponentName(context, style.provider(glass))
                    val state = registrationChange(glass, glassSelected, pm.getComponentEnabledSetting(component)) {
                        manager.getAppWidgetIds(component).isNotEmpty()
                    } ?: continue
                    changes += component to state
                }
            }
            if (changes.isEmpty()) return
            val flags = PackageManager.DONT_KILL_APP
            if (Build.VERSION.SDK_INT >= 33) {
                pm.setComponentEnabledSettings(changes.map { (name, state) ->
                    PackageManager.ComponentEnabledSetting(name, state, flags)
                })
            } else {
                changes.forEach { (name, state) -> pm.setComponentEnabledSetting(name, state, flags) }
            }
        } catch (error: RuntimeException) {
            NexioLog.e("XiaomiWidget", "Failed to update widget providers", error)
        }
    }

    fun isActive(context: Context, manager: AppWidgetManager, appWidgetId: Int): Boolean {
        // 开关决定下一次添加的版本。旧实例保留绑定时的材质，避免玻璃底座与卡片配色不一致。
        if (!WidgetTextSizes.isXiaomi || !ThemeWidgetUnlock.isUnlocked(context) || !isHyperOs4()) return false
        val provider = manager.getAppWidgetInfo(appWidgetId)?.provider ?: return false
        if (XiaomiWidget.entries.none { provider == ComponentName(context, it.provider(glass = true)) }) return false
        return Settings.Secure.getInt(context.contentResolver, "material_style", -1) != -1
    }

    private fun isHyperOs4(): Boolean {
        val code = systemProp("ro.mi.os.version.code").toIntOrNull()
        if (code != null) return code >= 4
        return Build.VERSION.SDK_INT >= 36 && Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)
    }

    private fun systemProp(key: String): String = try {
        Class.forName("android.os.SystemProperties")
            .getMethod("get", String::class.java, String::class.java)
            .invoke(null, key, "") as? String ?: ""
    } catch (_: Throwable) {
        ""
    }
}

internal suspend fun requestXiaomiWidget(context: Context, style: XiaomiWidget): PinResult {
    val manager = AppWidgetManager.getInstance(context) ?: return PinResult.Unavailable
    val glass = XiaomiWidgetGlass.useGlassProvider(context)
    val provider = ComponentName(context, style.provider(glass))
    // 刚切换开关时，系统可能还在异步注册新组件。等待注册完成，避免桌面静默丢弃安装请求。
    if (WidgetTextSizes.isXiaomi && !manager.awaitRegistration(context, provider, glass)) return PinResult.Unavailable
    val install = Intent(INSTALL).setClassName(HOME, "$HOME.launcher.InstallWidgetReceiver")
        .putExtra("miui.intent.extra.provider_component_name", provider)
        .putExtra(Intent.EXTRA_UID, Process.myUid())
        .putExtra("packageName", provider.packageName)
        .putExtra("className", provider.className)
        .putExtra("install-widget", true)

    // 装有小米桌面但默认桌面已切换时，交给当前桌面的标准固定接口。
    val receiver = runCatching {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val current = context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
        if (current != null && current != HOME) return@runCatching null
        context.packageManager.queryBroadcastReceivers(install, 0)
            .mapNotNull { it.activityInfo }.firstOrNull { it.exported && it.enabled }
    }.getOrNull()
    if (receiver == null) return requestStandardWidget(context, style, manager, provider)

    val permission = receiver.permission
    if (!permission.isNullOrEmpty() && context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
        return PinResult.PermissionRequired
    }
    // 私有 AppOp 在部分系统上不可读，不能把未知状态当成已授权。
    val mode = runCatching {
        AppOpsManager::class.java.getMethod(
            "checkOpNoThrow", Integer.TYPE, Integer.TYPE, String::class.java,
        ).invoke(context.getSystemService(AppOpsManager::class.java), SHORTCUT_OP, Process.myUid(), context.packageName) as Int
    }.getOrNull()
    if (mode == null) return requestStandardWidget(context, style, manager, provider)
    if (mode != AppOpsManager.MODE_ALLOWED) return PinResult.PermissionRequired

    val pending = pendingPin(provider)
    return try {
        pending.start(manager.getAppWidgetIds(provider), System.currentTimeMillis())
        context.sendBroadcast(install)
        PinResult.Requested
    } catch (_: RuntimeException) {
        pending.clear()
        requestStandardWidget(context, style, manager, provider)
    }
}

private suspend fun AppWidgetManager.awaitRegistration(context: Context, provider: ComponentName, glass: Boolean): Boolean {
    fun registered() = getInstalledProvidersForPackage(context.packageName, null).any { it.provider == provider }
    return try {
        if (registered()) return true
        XiaomiWidgetGlass.syncProviders(context)
        withTimeoutOrNull(5_000L) {
            while (!registered()) {
                delay(200)
                if (glass != XiaomiWidgetGlass.useGlassProvider(context)) return@withTimeoutOrNull false
            }
            true
        } ?: false
    } catch (e: CancellationException) {
        throw e
    } catch (error: RuntimeException) {
        NexioLog.e("XiaomiWidget", "Failed to check widget registration", error)
        false
    }
}

private fun requestStandardWidget(
    context: Context,
    style: XiaomiWidget,
    manager: AppWidgetManager,
    provider: ComponentName,
): PinResult {
    return try {
        if (!manager.isRequestPinAppWidgetSupported) return PinResult.Unavailable
        val callback = PendingIntent.getBroadcast(
            context, 0, Intent(XiaomiWidgetProvider.ACTION_NATIVE_PINNED).setComponent(provider),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // 小米桌面禁用私有安装广播时仍固定同一款小米组件，保留材质渲染路径。
        val target = if (WidgetTextSizes.isXiaomi) provider else ComponentName(context, style.standardProvider)
        if (manager.requestPinAppWidget(target, null, callback)) {
            PinResult.Requested
        } else PinResult.Unavailable
    } catch (_: RuntimeException) {
        PinResult.Unavailable
    }
}

private fun pendingPin(provider: ComponentName) =
    PendingWidgetPin(AppStorage.store("xiaomi_widget_pin_" + provider.className))

private fun confirmXiaomiPin(provider: ComponentName, updated: IntArray, installed: IntArray) {
    if (pendingPin(provider).confirm(updated, installed, System.currentTimeMillis())) {
        showToast(AndroidWidgetStr.added())
    }
}

// 安装广播没有成功回调。落盘保留请求前的实例，进程重建后也只认一分钟内新增的已安装 id。
internal class PendingWidgetPin(private val store: KeyValueStore) {
    fun start(installed: IntArray, now: Long) {
        store.edit {
            putLong("started", now)
            putStringSet("existing", installed.map { it.toString() }.toSet())
        }
    }

    fun confirm(updated: IntArray, installed: IntArray, now: Long): Boolean {
        val started = store.getLong("started", 0L)
        if (started == 0L) return false
        if (now - started !in 0L until 60_000L) {
            clear()
            return false
        }
        val previous = store.getStringSet("existing", emptySet())
        if (updated.none { it in installed && it.toString() !in previous }) return false
        clear()
        return true
    }

    fun clear() = store.clear()
}

// 小米桌面按组件名识别规格。只转发带明确 id 的生命周期回调，复用同一套课表、壁纸与点击逻辑。
abstract class XiaomiWidgetProvider(
    private val style: XiaomiWidget,
    private val renderer: AppWidgetProvider,
) : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val component = ComponentName(context, javaClass)
        when (intent.action) {
            ACTION_NATIVE_PINNED -> showToast(AndroidWidgetStr.added())
            REFRESH -> {
                val manager = AppWidgetManager.getInstance(context)
                onUpdate(context, manager, manager.getAppWidgetIds(component))
            }
            MIUI_UPDATE, AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(component)
                val requested = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                val targets = ids.filter { requested == null || it in requested }.toIntArray()
                // 桌面重建视图时即使课程没变也要重绘。
                targets.forEach { onAppWidgetOptionsChanged(context, manager, it, manager.getAppWidgetOptions(it)) }
                confirmXiaomiPin(component, targets, ids)
            }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val component = ComponentName(context, javaClass)
        confirmXiaomiPin(component, ids, manager.getAppWidgetIds(component))
        for (id in ids) {
            render { renderer.onUpdate(context, manager, intArrayOf(id)) }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        render { renderer.onAppWidgetOptionsChanged(context, manager, id, options) }
    }

    override fun onDeleted(context: Context, ids: IntArray) = renderer.onDeleted(context, ids)

    override fun onDisabled(context: Context) = XiaomiWidgetGlass.syncProviders(context)

    private inline fun render(block: () -> Unit) {
        try {
            block()
        } catch (error: RuntimeException) {
            NexioLog.e("XiaomiWidget", "Failed to render $style", error)
        }
    }

    companion object {
        private const val REFRESH = "com.haooz.chedule.REFRESH_XIAOMI_WIDGET"
        private const val MIUI_UPDATE = "miui.appwidget.action.APPWIDGET_UPDATE"
        internal const val ACTION_NATIVE_PINNED = "com.haooz.chedule.XIAOMI_WIDGET_PINNED"

        internal fun refreshInstalled(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            for (style in XiaomiWidget.entries) for (glass in listOf(false, true)) {
                val component = ComponentName(context, style.provider(glass))
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    context.sendBroadcast(Intent(REFRESH).setComponent(component))
                }
            }
        }
    }
}
