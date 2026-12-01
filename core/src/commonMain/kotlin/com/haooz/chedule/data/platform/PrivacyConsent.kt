package com.haooz.chedule.data.platform

import com.haooz.chedule.data.storage.AppStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 隐私政策同意状态：同意前不得申请权限或收集信息；按版本号记录，递增 [CURRENT_VERSION] 让用户重新同意。 */
object PrivacyConsent {

    private const val PREFS_NAME = "app_preferences"
    private const val KEY_CONSENTED_VERSION = "privacy_consent_version"

    /** 当前隐私政策版本号；内容有实质变更时递增，用户重新走同意流程。 */
    const val CURRENT_VERSION = 4

    /** 隐私政策在线地址（华为/小米等应用商店登记用同一网址） */
    const val POLICY_URL = "https://nexioschedule.icu/privacy.html"

    private val _consented = MutableStateFlow(false)

    /** 供 Compose 观察的同意状态；启动时由 [refresh] 从本地读取 */
    val consented: StateFlow<Boolean> = _consented.asStateFlow()

    /** 用户是否已同意「当前版本」的隐私政策；无记录或版本过低均为未同意 */
    fun hasConsented(): Boolean =
        AppStorage.store(PREFS_NAME).getInt(KEY_CONSENTED_VERSION, 0) >= CURRENT_VERSION

    /** 启动时同步内存状态，供界面观察 */
    fun refresh() {
        _consented.value = hasConsented()
    }

    /** 记录用户已同意当前版本的隐私政策 */
    fun setConsented() {
        AppStorage.store(PREFS_NAME).edit {
            putInt(KEY_CONSENTED_VERSION, CURRENT_VERSION)
        }
        _consented.value = true
    }

    /** 撤回同意：清空同意状态，下次启动需重新同意隐私政策 */
    fun revoke() {
        AppStorage.store(PREFS_NAME).edit {
            putInt(KEY_CONSENTED_VERSION, 0)
        }
        _consented.value = false
    }
}
