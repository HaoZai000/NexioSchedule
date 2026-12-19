package com.haooz.chedule.edu

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac

internal object HniuOwner {
    private const val alias = "nexio.hniu.v3"
    fun tag(value: String): String {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = store.getKey(alias, null) ?: KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore"
        ).run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN).build())
            generateKey()
        }
        return Mac.getInstance("HmacSHA256").apply { init(key) }
            .doFinal(value.toByteArray()).joinToString("") {
                (it.toInt() and 255).toString(16).padStart(2, '0')
            }
    }

    fun prefix(target: String, term: String, student: String): String =
        "hniu-refresh:$term:v3:" + tag("owner:$term:$student:$target")
}
