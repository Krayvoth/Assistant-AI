package com.kageai.app.data.secure

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.kageai.app.domain.repository.ApiKeyStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * API kalitni AES-256-GCM bilan shifrlab saqlaydi.
 * Shifrlash kaliti Android Keystore ichida turadi; SharedPreferences'da faqat shifrlangan matn bor.
 * Kalit hech qachon log'ga yozilmaydi.
 */
class KeystoreApiKeyStore(context: Context) : ApiKeyStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    override fun get(): String? {
        val stored = prefs.getString(PREF_KEY, null) ?: return null
        return try {
            val parts = stored.split(SEPARATOR)
            if (parts.size != 2) throw IllegalStateException("format")
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            // Keystore kaliti yo'qolgan yoki ma'lumot buzilgan: eski yozuvni tozalaymiz.
            prefs.edit().remove(PREF_KEY).commit()
            null
        }
    }

    @Synchronized
    override fun save(key: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(key.toByteArray(Charsets.UTF_8))
        val value = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) +
            SEPARATOR + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        prefs.edit().putString(PREF_KEY, value).commit()
    }

    @Synchronized
    override fun clear() {
        prefs.edit().remove(PREF_KEY).commit()
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
        } catch (e: Exception) {
            // Kalit allaqachon yo'q yoki Keystore javob bermadi: shifrlangan matn o'chirilgan.
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "kage_ai_api_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val PREFS_NAME = "kage_secure_prefs"
        const val PREF_KEY = "gemini_api_key_enc"
        const val SEPARATOR = ":"
    }
}
