package com.kageai.app.domain.usecase

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.domain.repository.AiRepository
import com.kageai.app.domain.repository.ApiKeyStore
import com.kageai.app.domain.repository.ModelStore

sealed class KeyStatus {
    data object Missing : KeyStatus()
    data class Saved(val masked: String) : KeyStatus()
}

fun maskKey(key: String): String =
    if (key.length <= 8) "••••" else key.take(4) + "••••" + key.takeLast(4)

class GetKeyStatusUseCase(private val store: ApiKeyStore) {
    operator fun invoke(): KeyStatus {
        val key = store.get()
        return if (key.isNullOrBlank()) KeyStatus.Missing else KeyStatus.Saved(maskKey(key))
    }
}

/** Kalitni avval tekshiradi; faqat ishlasa saqlaydi. */
class SaveApiKeyUseCase(
    private val store: ApiKeyStore,
    private val ai: AiRepository
) {
    suspend operator fun invoke(rawKey: String): AiOutcome<Unit> {
        val key = rawKey.trim()
        if (key.isEmpty()) return AiOutcome.Failure(AiError.NoApiKey)
        val result = ai.validateKey(key)
        if (result is AiOutcome.Success) store.save(key)
        return result
    }
}

class ValidateStoredKeyUseCase(
    private val store: ApiKeyStore,
    private val ai: AiRepository
) {
    suspend operator fun invoke(): AiOutcome<Unit> {
        val key = store.get()
        if (key.isNullOrBlank()) return AiOutcome.Failure(AiError.NoApiKey)
        return ai.validateKey(key)
    }
}

class DeleteApiKeyUseCase(private val store: ApiKeyStore) {
    operator fun invoke() = store.clear()
}

class GetModelUseCase(private val store: ModelStore) {
    operator fun invoke(): String = store.get()
}

/** Model nomini tekshirib saqlaydi. Bo'sh qiymat standart modelga qaytaradi. */
class SaveModelUseCase(private val store: ModelStore) {

    /** true: saqlandi; false: nom noto'g'ri. */
    operator fun invoke(raw: String): Boolean {
        val name = raw.trim().removePrefix("models/")
        if (name.isEmpty()) {
            store.reset()
            return true
        }
        if (!MODEL_REGEX.matches(name)) return false
        store.set(name)
        return true
    }

    private companion object {
        val MODEL_REGEX = Regex("^[A-Za-z0-9._-]{1,64}$")
    }
}
