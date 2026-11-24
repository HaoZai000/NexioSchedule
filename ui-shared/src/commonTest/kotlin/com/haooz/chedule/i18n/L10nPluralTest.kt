package com.haooz.chedule.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

class L10nPluralTest {

    private val plural = Lp("就 %d 节", "Only %d class", "Only %d classes")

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
        val t = L("回 %s 吧，%s 等开场了", "%2\$s starts soon in %1\$s")
        assertEquals("Math starts soon in 302", t("302", "Math"))
    }

    @Test
    fun positionalArgsChineseKeepsSequential() {
        AppLanguage.init(LanguagePref.ZH)
        val t = L("回 %s 吧，%s 等开场了", "%2\$s starts soon in %1\$s")
        assertEquals("回 302 吧，Math 等开场了", t("302", "Math"))
    }

    @Test
    fun escapedPercentWithoutArgs() {
        AppLanguage.init(LanguagePref.EN)
        val t = L("进度 0%%", "progress 0%%")
        assertEquals("progress 0%", t())
    }

    @Test
    fun escapedPercentWithArgs() {
        AppLanguage.init(LanguagePref.EN)
        val t = L("进度 %d%%", "progress %d%%")
        assertEquals("progress 50%", t(50))
    }
}
