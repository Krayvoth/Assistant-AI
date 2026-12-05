package com.kageai.app.data.repository

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiMessage
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.ai.api.AiProvider
import com.kageai.app.ai.api.AiRequest
import com.kageai.app.ai.api.AiRole
import com.kageai.app.domain.model.Message
import com.kageai.app.domain.model.Role
import com.kageai.app.domain.repository.AiRepository
import com.kageai.app.domain.repository.ApiKeyStore
import com.kageai.app.domain.repository.ModelStore
import com.kageai.app.domain.repository.NetworkChecker

class AiRepositoryImpl(
    private val provider: AiProvider,
    private val keyStore: ApiKeyStore,
    private val modelStore: ModelStore,
    private val network: NetworkChecker,
    private val systemPrompt: String = DEFAULT_SYSTEM_PROMPT
) : AiRepository {

    override suspend fun generateReply(history: List<Message>): AiOutcome<String> {
        val key = keyStore.get()
        if (key.isNullOrBlank()) return AiOutcome.Failure(AiError.NoApiKey)
        if (!network.isOnline()) return AiOutcome.Failure(AiError.NoInternet)

        val messages = history.map {
            AiMessage(if (it.role == Role.USER) AiRole.USER else AiRole.MODEL, it.content)
        }
        return provider.generate(
            AiRequest(
                apiKey = key,
                model = modelStore.get(),
                messages = messages,
                systemPrompt = systemPrompt
            )
        )
    }

    override suspend fun validateKey(apiKey: String): AiOutcome<Unit> {
        if (apiKey.isBlank()) return AiOutcome.Failure(AiError.NoApiKey)
        if (!network.isOnline()) return AiOutcome.Failure(AiError.NoInternet)
        return provider.validate(apiKey.trim(), modelStore.get())
    }

    companion object {
        const val DEFAULT_SYSTEM_PROMPT =
            "Sen KAGE AI — do'stona virtual yordamchisan. " +
                "Foydalanuvchi qaysi tilda yozsa, shu tilda javob ber (asosan o'zbek tilida). " +
                "Javoblarni aniq va qisqa yoz."
    }
}
