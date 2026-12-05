package com.kageai.app.testutil

import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.ai.gemini.HttpResult
import com.kageai.app.ai.gemini.HttpTransport
import com.kageai.app.domain.model.Message
import com.kageai.app.domain.model.Role
import com.kageai.app.domain.repository.AiRepository
import com.kageai.app.domain.repository.ApiKeyStore
import com.kageai.app.domain.repository.ModelStore
import com.kageai.app.memory.ChatDao
import com.kageai.app.memory.ConversationEntity
import com.kageai.app.memory.MessageEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

/** Xotiradagi DAO: Room'ning asosiy xatti-harakatini (tartib, cascade, FK) taqlid qiladi. */
class FakeChatDao : ChatDao {
    private val conversations = MutableStateFlow<List<ConversationEntity>>(emptyList())
    private val messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    private var nextConversationId = 1L
    private var nextMessageId = 1L

    private fun sortedMessages(list: List<MessageEntity>, conversationId: Long): List<MessageEntity> =
        list.filter { it.conversationId == conversationId }
            .sortedWith(compareBy<MessageEntity>({ it.createdAt }, { it.id }))

    override fun observeConversations(): Flow<List<ConversationEntity>> =
        conversations.map { list ->
            list.sortedWith(
                compareByDescending<ConversationEntity> { it.updatedAt }.thenByDescending { it.id }
            )
        }

    override fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        messages.map { sortedMessages(it, conversationId) }

    override suspend fun getMessages(conversationId: Long): List<MessageEntity> =
        sortedMessages(messages.value, conversationId)

    override suspend fun getConversation(conversationId: Long): ConversationEntity? =
        conversations.value.firstOrNull { it.id == conversationId }

    override suspend fun insertConversation(conversation: ConversationEntity): Long {
        val id = nextConversationId++
        conversations.value = conversations.value + conversation.copy(id = id)
        return id
    }

    override suspend fun insertMessage(message: MessageEntity): Long {
        check(conversations.value.any { it.id == message.conversationId }) { "FOREIGN KEY constraint failed" }
        val id = nextMessageId++
        messages.value = messages.value + message.copy(id = id)
        return id
    }

    override suspend fun touchConversation(conversationId: Long, time: Long) {
        conversations.value = conversations.value.map {
            if (it.id == conversationId) it.copy(updatedAt = time) else it
        }
    }

    override suspend fun deleteConversation(conversationId: Long) {
        conversations.value = conversations.value.filterNot { it.id == conversationId }
        messages.value = messages.value.filterNot { it.conversationId == conversationId }
    }
}

class FakeApiKeyStore(var key: String? = null) : ApiKeyStore {
    var clearCalls = 0
    override fun get(): String? = key
    override fun save(key: String) {
        this.key = key
    }

    override fun clear() {
        clearCalls++
        key = null
    }
}

class FakeModelStore(private val default: String = "default-model") : ModelStore {
    var model: String = default
    override fun get(): String = model
    override fun set(model: String) {
        this.model = model
    }

    override fun reset() {
        model = default
    }
}

class FakeAiRepository : AiRepository {
    val replies = ArrayDeque<AiOutcome<String>>()
    val received = mutableListOf<List<Message>>()
    var gate: CompletableDeferred<AiOutcome<String>>? = null
    var beforeReply: (suspend () -> Unit)? = null

    var validateResult: AiOutcome<Unit> = AiOutcome.Success(Unit)
    var validateGate: CompletableDeferred<AiOutcome<Unit>>? = null
    val validatedKeys = mutableListOf<String>()

    override suspend fun generateReply(history: List<Message>): AiOutcome<String> {
        received.add(history)
        beforeReply?.invoke()
        val pending = gate
        if (pending != null) return pending.await()
        return if (replies.isEmpty()) AiOutcome.Success("Javob") else replies.removeFirst()
    }

    override suspend fun validateKey(apiKey: String): AiOutcome<Unit> {
        validatedKeys.add(apiKey)
        val pending = validateGate
        if (pending != null) return pending.await()
        return validateResult
    }
}

/** Skriptlangan HTTP javoblari/xatolari bilan soxta transport. */
class FakeTransport(vararg script: Any) : HttpTransport {
    data class Call(
        val method: String,
        val url: String,
        val headers: Map<String, String>,
        val body: String?
    )

    private val queue = ArrayDeque<Any>(script.toList())
    val calls = mutableListOf<Call>()

    override suspend fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?
    ): HttpResult {
        calls.add(Call(method, url, headers, body))
        check(queue.isNotEmpty()) { "Skriptda javob qolmadi" }
        return when (val item = queue.removeFirst()) {
            is HttpResult -> item
            is Throwable -> throw item
            else -> error("Noto'g'ri skript elementi")
        }
    }
}

fun message(id: Long, role: Role, text: String, conversationId: Long = 1L) =
    Message(id = id, conversationId = conversationId, role = role, content = text, createdAt = id)
