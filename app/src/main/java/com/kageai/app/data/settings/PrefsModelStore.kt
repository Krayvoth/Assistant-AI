package com.kageai.app.data.settings

import android.content.Context
import com.kageai.app.ai.gemini.GeminiConfig
import com.kageai.app.domain.repository.ModelStore

class PrefsModelStore(context: Context) : ModelStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun get(): String =
        prefs.getString(PREF_MODEL, null)?.takeIf { it.isNotBlank() } ?: GeminiConfig.DEFAULT_MODEL

    override fun set(model: String) {
        prefs.edit().putString(PREF_MODEL, model).apply()
    }

    override fun reset() {
        prefs.edit().remove(PREF_MODEL).apply()
    }

    private companion object {
        const val PREFS_NAME = "kage_settings"
        const val PREF_MODEL = "gemini_model"
    }
}
