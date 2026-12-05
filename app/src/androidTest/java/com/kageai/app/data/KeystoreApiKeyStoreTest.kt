package com.kageai.app.data

import androidx.test.platform.app.InstrumentationRegistry
import com.kageai.app.data.secure.KeystoreApiKeyStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class KeystoreApiKeyStoreTest {

    private lateinit var store: KeystoreApiKeyStore
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        store = KeystoreApiKeyStore(context)
        store.clear()
    }

    @After
    fun tearDown() {
        store.clear()
    }

    @Test
    fun saveAndReadBack() {
        store.save("AIzaSyInstrumentedKey123")
        assertEquals("AIzaSyInstrumentedKey123", store.get())
    }

    @Test
    fun storedValueIsNotPlainText() {
        store.save("AIzaSyInstrumentedKey123")
        val prefs = context.getSharedPreferences("kage_secure_prefs", 0)
        val raw = prefs.getString("gemini_api_key_enc", "") ?: ""
        assertFalse(raw.contains("AIzaSyInstrumentedKey123"))
    }

    @Test
    fun overwriteReplacesKey() {
        store.save("first-key-123456")
        store.save("second-key-654321")
        assertEquals("second-key-654321", store.get())
    }

    @Test
    fun clearRemovesKey() {
        store.save("some-key-123456")
        store.clear()
        assertNull(store.get())
    }

    @Test
    fun worksAgainAfterClear() {
        store.save("one-key-123456")
        store.clear()
        store.save("two-key-654321")
        assertEquals("two-key-654321", store.get())
    }
}
