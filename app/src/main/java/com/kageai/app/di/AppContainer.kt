package com.kageai.app.di

import android.content.Context
import com.kageai.app.ai.api.AiProvider
import com.kageai.app.ai.gemini.GeminiProvider
import com.kageai.app.ai.gemini.HttpUrlConnectionTransport
import com.kageai.app.data.network.AndroidNetworkChecker
import com.kageai.app.data.repository.AiRepositoryImpl
import com.kageai.app.data.repository.AppInfoRepositoryImpl
import com.kageai.app.data.repository.ChatRepositoryImpl
import com.kageai.app.data.secure.KeystoreApiKeyStore
import com.kageai.app.data.settings.PrefsModelStore
import com.kageai.app.domain.repository.AiRepository
import com.kageai.app.domain.repository.ApiKeyStore
import com.kageai.app.domain.repository.AppInfoRepository
import com.kageai.app.domain.repository.ChatRepository
import com.kageai.app.domain.repository.ModelStore
import com.kageai.app.domain.repository.NetworkChecker
import com.kageai.app.domain.usecase.AddUserMessageUseCase
import com.kageai.app.domain.usecase.DeleteApiKeyUseCase
import com.kageai.app.domain.usecase.DeleteConversationUseCase
import com.kageai.app.domain.usecase.GetAppStatusUseCase
import com.kageai.app.domain.usecase.GetKeyStatusUseCase
import com.kageai.app.domain.usecase.GetModelUseCase
import com.kageai.app.domain.usecase.ObserveConversationsUseCase
import com.kageai.app.domain.usecase.ObserveMessagesUseCase
import com.kageai.app.domain.usecase.RequestAiReplyUseCase
import com.kageai.app.domain.usecase.SaveApiKeyUseCase
import com.kageai.app.domain.usecase.SaveModelUseCase
import com.kageai.app.domain.usecase.ValidateStoredKeyUseCase
import com.kageai.app.memory.KageDatabase
import com.kageai.app.presentation.chat.ChatViewModel
import com.kageai.app.presentation.common.SimpleViewModelFactory
import com.kageai.app.presentation.history.HistoryViewModel
import com.kageai.app.presentation.home.HomeViewModelFactory
import com.kageai.app.presentation.settings.SettingsViewModel

/**
 * Qo'lda yozilgan oddiy DI konteyner.
 * Og'ir obyektlar (baza, Keystore) birinchi marta kerak bo'lganda yaratiladi.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    // --- infratuzilma ---
    private val database: KageDatabase by lazy { KageDatabase.create(appContext) }
    private val chatRepository: ChatRepository by lazy { ChatRepositoryImpl(database.chatDao()) }
    private val apiKeyStore: ApiKeyStore by lazy { KeystoreApiKeyStore(appContext) }
    private val modelStore: ModelStore by lazy { PrefsModelStore(appContext) }
    private val networkChecker: NetworkChecker by lazy { AndroidNetworkChecker(appContext) }
    private val aiProvider: AiProvider by lazy { GeminiProvider(HttpUrlConnectionTransport()) }
    private val aiRepository: AiRepository by lazy {
        AiRepositoryImpl(aiProvider, apiKeyStore, modelStore, networkChecker)
    }
    private val appInfoRepository: AppInfoRepository = AppInfoRepositoryImpl()

    // --- use-case'lar ---
    private val getAppStatusUseCase = GetAppStatusUseCase(appInfoRepository)

    // --- ViewModel factory'lar ---
    fun homeViewModelFactory(): HomeViewModelFactory = HomeViewModelFactory(getAppStatusUseCase)

    fun chatViewModelFactory() = SimpleViewModelFactory {
        ChatViewModel(
            observeMessages = ObserveMessagesUseCase(chatRepository),
            addUserMessage = AddUserMessageUseCase(chatRepository),
            requestAiReply = RequestAiReplyUseCase(chatRepository, aiRepository)
        )
    }

    fun historyViewModelFactory() = SimpleViewModelFactory {
        HistoryViewModel(
            observeConversations = ObserveConversationsUseCase(chatRepository),
            deleteConversation = DeleteConversationUseCase(chatRepository)
        )
    }

    fun settingsViewModelFactory() = SimpleViewModelFactory {
        SettingsViewModel(
            getKeyStatus = GetKeyStatusUseCase(apiKeyStore),
            saveApiKey = SaveApiKeyUseCase(apiKeyStore, aiRepository),
            validateStoredKey = ValidateStoredKeyUseCase(apiKeyStore, aiRepository),
            deleteApiKey = DeleteApiKeyUseCase(apiKeyStore),
            getModel = GetModelUseCase(modelStore),
            saveModel = SaveModelUseCase(modelStore)
        )
    }
}
