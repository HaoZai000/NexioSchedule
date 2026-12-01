package com.haooz.chedule.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

class L10nPluralTest {

    private val plural = Lp("就 %d 节", "Only %d class", "Only %d classes", "就 %d 節", "就 %d 節", "わずか %d 時限")

    @Test
    fun englishSingularAtOne() {
        AppLanguage.init(LanguagePref.EN)
        assertEquals("Only 1 class", plural(1))
    }

    @Test
    fun englishPluralAtZeroAndMany() {
        AppLanguage.init(LanguagePref.EN)
        assertEquals("Only 0 classes", plural(0))
        assertEquals("Only 3 classes", plural(3))
    }

    @Test
    fun chineseIgnoresPluralForms() {
        AppLanguage.init(LanguagePref.ZH)
        assertEquals("就 1 节", plural(1))
        assertEquals("就 3 节", plural(3))
    }

    @Test
    fun positionalArgsReverseOrder() {
        AppLanguage.init(LanguagePref.EN)
        val t = L("回 %s 吧，%s 等开场了", "%2\$s starts soon in %1\$s", "回 %s 吧，%s 等開場了", "回 %s 吧，%s 等開場了", "%s に戻ろう。%s がもうすぐ始まるよ")
        assertEquals("Math starts soon in 302", t("302", "Math"))
    }

    @Test
    fun positionalArgsChineseKeepsSequential() {
        AppLanguage.init(LanguagePref.ZH)
        val t = L("回 %s 吧，%s 等开场了", "%2\$s starts soon in %1\$s", "回 %s 吧，%s 等開場了", "回 %s 吧，%s 等開場了", "%s に戻ろう。%s がもうすぐ始まるよ")
        assertEquals("回 302 吧，Math 等开场了", t("302", "Math"))
    }

    @Test
    fun escapedPercentWithoutArgs() {
        AppLanguage.init(LanguagePref.EN)
        val t = L("进度 0%%", "progress 0%%", "進度 0%%", "進度 0%%", "進捗 0%%")
        assertEquals("progress 0%", t())
    }

    @Test
    fun escapedPercentWithArgs() {
        AppLanguage.init(LanguagePref.EN)
        val t = L("进度 %d%%", "progress %d%%", "進度 %d%%", "進度 %d%%", "進捗 %d%%")
        assertEquals("progress 50%", t(50))
    }

    @Test
    fun traditionalTaiwanUsesItsOwnText() {
        AppLanguage.init(LanguagePref.ZH_TW)
        assertEquals("確定", L("确定", "OK", "確定", "確定", "OK")())
        assertEquals("設定", L("设置", "Settings", "設定", "設定", "設定")())
    }

    @Test
    fun traditionalHongKongUsesItsOwnText() {
        AppLanguage.init(LanguagePref.ZH_HK)
        assertEquals("確定", L("确定", "OK", "確定", "確定", "OK")())
        assertEquals("課程表", L("课程表", "Schedule", "課程表", "課程表", "時間割")())
    }

    @Test
    fun japaneseUsesItsOwnText() {
        AppLanguage.init(LanguagePref.JA)
        assertEquals("時間割", L("课程表", "Schedule", "課程表", "課程表", "時間割")())
        assertEquals("キャンセル", L("取消", "Cancel", "取消", "取消", "キャンセル")())
    }

    @Test
    fun legacyTraditionalPrefMapsToTaiwan() {
        AppLanguage.init(LanguagePref.ZH_HANT)
        assertEquals(AppLang.ZH_TW, AppLanguage.resolved)
        assertEquals("確定", L("确定", "OK", "確定", "確定", "OK")())
    }

    @Test
    fun englishCorrectionsAreApplied() {
        AppLanguage.init(LanguagePref.EN)
        assertEquals("Terms & Statements", L("协议与声明", "Terms & Statements", "協議與宣告", "協議與聲明", "規約と声明")())
    }
}
