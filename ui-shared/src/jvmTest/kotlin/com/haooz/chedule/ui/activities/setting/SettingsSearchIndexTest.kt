// Copyright (C) 2026 Haooz · AGPL-3.0-only
//
// 设置搜索索引只收「本机真的看得见」的行。

package com.haooz.chedule.ui.activities.setting

import com.haooz.chedule.data.platform.NoopReminderController
import com.haooz.chedule.i18n.AboutStr
import com.haooz.chedule.i18n.AiStr
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.i18n.PreferenceStr
import com.haooz.chedule.i18n.ReminderStr
import com.haooz.chedule.i18n.SettingsStr
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.isAndroidPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 搜索索引与页面可见性的一致性守护。
 *
 * 起因：小米机型的商店没上架，更新页不渲染「前往应用商店更新」，搜索却照样列出来，
 * 点进去是一页空白。索引必须跟着宿主的入口开关与本机能力裁剪，否则就是在教用户「设置里有」。
 */
class SettingsSearchIndexTest {

    private fun titles(scope: SettingsSearchScope = SettingsSearchScope()): List<String> =
        settingsSearchIndex(scope).map { it.title }

    @Test
    fun storeUpdateOnlyListed() {
        assertTrue(AboutStr.updateViaStore() in titles(SettingsSearchScope(appStoreListed = true)))
        assertFalse(AboutStr.updateViaStore() in titles(SettingsSearchScope(appStoreListed = false)))
    }

    @Test
    fun updateGroupFollowsHostEntry() {
        val hidden = titles(SettingsSearchScope(showUpdate = false))
        assertFalse(SettingsStr.updateSettings() in hidden)
        assertFalse(AboutStr.updateChannel() in hidden)
        assertTrue(SettingsStr.updateSettings() in titles(SettingsSearchScope(showUpdate = true)))
    }

    @Test
    fun widgetGroupFollowsHostEntry() {
        assertFalse(
            SettingsStr.homeScreenWidget() in titles(SettingsSearchScope(showWidget = false))
        )
    }

    @Test
    fun reminderDialogTitlesAreNotRows() {
        // 这三个是弹窗标题，页面上没有同名行；只能作为父行的搜索别名出现
        val all = titles(SettingsSearchScope())
        assertFalse(ReminderStr.preClassSettings() in all)
        assertFalse(ReminderStr.reminderTiming() in all)
        assertFalse(ReminderStr.reminderTime() in all)

        val alias = settingsSearchIndex()
            .first { it.title == ReminderStr.preClassReminder() }
            .summary
        assertTrue(alias?.contains(ReminderStr.preClassSettings()) == true)
    }

    @Test
    fun byokFieldsFollowProviderMode() {
        val free = titles(SettingsSearchScope(byokEnabled = false, byokCustom = false))
        assertFalse(AiStr.byokBaseUrl() in free)
        assertFalse(AiStr.byokApiKey() in free)
        assertFalse(AiStr.testConnection() in free)
        // 服务商选择行在免费额度下也一直在
        assertTrue(AiStr.providerLabel() in free)

        val custom = titles(SettingsSearchScope(byokEnabled = true, byokCustom = true))
        assertTrue(AiStr.byokBaseUrl() in custom)
        assertTrue(AiStr.byokApiKey() in custom)

        // 预设服务商自带 Base URL，只隐藏那一行
        val preset = titles(SettingsSearchScope(byokEnabled = true, byokCustom = false))
        assertFalse(AiStr.byokBaseUrl() in preset)
        assertTrue(AiStr.byokApiKey() in preset)
    }

    @Test
    fun islandGlowNeedsIslandDevice() {
        assertFalse(
            PreferenceStr.superIslandGlow() in titles(SettingsSearchScope(islandSupported = false))
        )
        assertTrue(
            PreferenceStr.superIslandGlow() in titles(SettingsSearchScope(islandSupported = true))
        )
    }

    @Test
    fun androidOnlyTransfersFollowPlatform() {
        val expected = isAndroidPlatform
        for (title in listOf(
            BackupStr.syncToCalendar(),
            BackupStr.exportToWearable(),
            BackupStr.exportToWatch(),
        )) {
            assertEquals(expected, title in titles())
        }
    }

    @Test
    fun reminderPermissionRowsAreAndroidOnly() {
        // 权限卡在 Android 上逐行可点；其它宿主是占位行或整组隐藏，不进索引
        val expected = isAndroidPlatform
        for (title in listOf(
            ReminderStr.exactAlarmPermission(),
            ReminderStr.batteryOptimization(),
            ReminderStr.dndPermission(),
            ReminderStr.autostartPermission(),
        )) {
            assertEquals(expected, title in titles())
        }
    }

    @Test
    fun inertSwitchesAreAndroidOnly() {
        // 预测性返回比「仅 Android」更严：要 API 34+ 才有手势进度，测试机 sdkLevel 恒 0
        assertEquals(PredictiveBackSettings.followSupported, PreferenceStr.predictiveBack() in titles())
        assertEquals(isAndroidPlatform, PreferenceStr.hideFromRecents() in titles())
        // 触感反馈是各端都真生效的，别一起挡掉
        assertTrue(PreferenceStr.hapticFeedback() in titles())
    }

    @Test
    fun companionAndWeatherStayTogetherAfterTheLastPlatformSwitch() {
        val entries = settingsSearchIndex()
        val previous = if (isAndroidPlatform) PreferenceStr.hideFromRecents() else PreferenceStr.hapticFeedback()
        val start = entries.indexOfFirst { it.title == previous }
        assertTrue(start >= 0)
        val companion = entries.single { it.title == MascotStr.enabled() }
        val weather = entries.single { it.title == PreferenceStr.showWeather() }
        assertEquals(companion, entries[start + 1])
        assertEquals(weather, entries[start + 2])
        assertEquals(MascotStr.enabledSummary(), companion.summary)
        assertEquals(weather.route, companion.route)
        assertEquals(weather.ancestors, companion.ancestors)
    }

    @Test
    fun permissionRowsAppearOnlyWhereTheChecklistRenders() {
        // 索引里的权限行与提醒页那张卡必须同开同关：卡不渲染，行就不该搜得到
        assertEquals(
            NoopReminderController.supportsPermissionChecklist,
            ReminderStr.exactAlarmPermission() in titles(),
        )
    }

    @Test
    fun alwaysVisibleBackupRowsAreIndexed() {
        val backup = titles(SettingsSearchScope())
        assertTrue(BackupStr.targetSection() in backup)
        assertTrue(BackupStr.backupModeLabel() in backup)
        assertTrue(BackupStr.selectSchedule() in backup)
    }
}
