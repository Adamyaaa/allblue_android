package com.allbluehealth.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.AppRole
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SessionStore {
    fun getToken(): String?
    fun getRole(): AppRole?
    fun saveSession(token: String, role: AppRole)
    fun clearSession()
    fun getLanguage(): AppLanguage?
    fun saveLanguage(language: AppLanguage)
}

class PrefsSessionStore(context: Context) : SessionStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getToken(): String? {
        val stored = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return null
        return if (stored.startsWith(ENC_PREFIX)) {
            decryptToken(stored.removePrefix(ENC_PREFIX))
        } else {
            stored
        }
    }

    override fun getRole(): AppRole? = when (prefs.getString(KEY_ROLE, null)) {
        AppRole.PARENT_ELDER.name -> AppRole.PARENT_ELDER
        AppRole.FAMILY_NRI.name -> AppRole.FAMILY_NRI
        else -> null
    }

    override fun saveSession(token: String, role: AppRole) {
        val encoded = encryptToken(token)?.let { "$ENC_PREFIX$it" } ?: token
        prefs.edit()
            .putString(KEY_TOKEN, encoded)
            .putString(KEY_ROLE, role.name)
            .apply()
    }

    override fun clearSession() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_ROLE)
            .apply()
    }

    override fun getLanguage(): AppLanguage? = when (prefs.getString(KEY_LANG, null)) {
        AppLanguage.HI.code -> AppLanguage.HI
        AppLanguage.TE.code -> AppLanguage.TE
        AppLanguage.EN.code -> AppLanguage.EN
        else -> null
    }

    override fun saveLanguage(language: AppLanguage) {
        prefs.edit()
            .putString(KEY_LANG, language.code)
            .apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptToken(plain: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val payload = ByteArray(1 + iv.size + encrypted.size)
        payload[0] = iv.size.toByte()
        System.arraycopy(iv, 0, payload, 1, iv.size)
        System.arraycopy(encrypted, 0, payload, 1 + iv.size, encrypted.size)
        Base64.encodeToString(payload, Base64.NO_WRAP)
    }.getOrNull()

    private fun decryptToken(encoded: String): String? = runCatching {
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        val ivSize = payload[0].toInt() and 0xFF
        val iv = payload.copyOfRange(1, 1 + ivSize)
        val encrypted = payload.copyOfRange(1 + ivSize, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrNull()

    private companion object {
        const val PREFS_NAME = "allblue_prefs"
        const val KEY_TOKEN = "auth_token"
        const val KEY_ROLE = "auth_role"
        const val KEY_LANG = "preferred_lang"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "allblue_session_aes"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val ENC_PREFIX = "enc:"
    }
}

class InMemorySessionStore(
    initialToken: String? = null,
    initialRole: AppRole? = null,
    initialLanguage: AppLanguage? = null
) : SessionStore {
    private var token: String? = initialToken
    private var role: AppRole? = initialRole
    private var language: AppLanguage? = initialLanguage

    override fun getToken(): String? = token

    override fun getRole(): AppRole? = role

    override fun saveSession(token: String, role: AppRole) {
        this.token = token
        this.role = role
    }

    override fun clearSession() {
        this.token = null
        this.role = null
    }

    override fun getLanguage(): AppLanguage? = language

    override fun saveLanguage(language: AppLanguage) {
        this.language = language
    }
}
