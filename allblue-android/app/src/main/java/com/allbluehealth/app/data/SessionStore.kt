package com.allbluehealth.app.data

import android.content.Context
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.AppRole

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

    override fun getToken(): String? = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    override fun getRole(): AppRole? = when (prefs.getString(KEY_ROLE, null)) {
        AppRole.PARENT_ELDER.name -> AppRole.PARENT_ELDER
        AppRole.FAMILY_NRI.name -> AppRole.FAMILY_NRI
        else -> null
    }

    override fun saveSession(token: String, role: AppRole) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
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

    private companion object {
        const val PREFS_NAME = "allblue_prefs"
        const val KEY_TOKEN = "auth_token"
        const val KEY_ROLE = "auth_role"
        const val KEY_LANG = "preferred_lang"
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
