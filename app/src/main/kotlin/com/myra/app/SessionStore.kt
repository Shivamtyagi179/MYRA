package com.myra.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtSeconds: Long,
)

class SessionStore(context: Context) {
    private val preferences = context.getSharedPreferences("myra_session", Context.MODE_PRIVATE)
    private val alias = "myra_session_key"

    fun save(session: AuthSession) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val payload = "${session.accessToken}\n${session.refreshToken}\n${session.expiresAtSeconds}"
        val encoded = Base64.encodeToString(cipher.iv + cipher.doFinal(payload.toByteArray()), Base64.NO_WRAP)
        preferences.edit().putString("token", encoded).apply()
    }

    fun read(): AuthSession? = runCatching {
        val raw = Base64.decode(preferences.getString("token", null), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw.copyOfRange(0, 12))) }
        val fields = String(cipher.doFinal(raw.copyOfRange(12, raw.size))).split('\n')
        require(fields.size == 3)
        AuthSession(fields[0], fields[1], fields[2].toLong())
    }.getOrNull()

    fun clear() = preferences.edit().clear().apply()

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val parameters = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance("AES", "AndroidKeyStore").apply { init(parameters) }.generateKey().also { generated ->
            check(generated.algorithm == "AES")
        }
    }
}
