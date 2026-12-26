package com.haooz.chedule

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.haooz.chedule.data.campus.CampusCredentialCipher
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** 每次写入使用系统生成的独立 IV。包 id 纳入认证数据，防止配置被误用到其他学校。 */
internal object AndroidCampusCredentials : CampusCredentialCipher {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS = "nexio-campus-v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            generateKey()
        }
    }

    override fun seal(packId: String, data: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key(true))
        cipher.updateAAD(packId.encodeToByteArray())
        check(cipher.iv.size == 12)
        return Base64.encodeToString(cipher.iv + cipher.doFinal(data.encodeToByteArray()), Base64.NO_WRAP)
    }

    override fun open(packId: String, data: String): String {
        val bytes = Base64.decode(data, Base64.NO_WRAP)
        require(bytes.size >= 28)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, bytes, 0, 12))
        cipher.updateAAD(packId.encodeToByteArray())
        return cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString()
    }
}
