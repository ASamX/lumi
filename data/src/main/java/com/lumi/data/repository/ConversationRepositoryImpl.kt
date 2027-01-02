package com.lumi.data.repository

import com.lumi.data.crypto.CryptoManager
import com.lumi.data.local.db.ChatDao
import com.lumi.data.local.db.ChatMessageEntity
import com.lumi.domain.model.ChatMessage
import com.lumi.domain.model.LumiState
import com.lumi.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationRepositoryImpl @Inject constructor(
    private val chatDao: ChatDao,
    private val crypto: CryptoManager
) : ConversationRepository {

    override fun observeRecent(limit: Int): Flow<List<ChatMessage>> =
        chatDao.observeRecent(limit).map { rows ->
            rows.map {
                ChatMessage(
                    id = it.id,
                    fromLumi = it.fromLumi,
                    text = crypto.decrypt(it.textCipher),
                    atMillis = it.atMillis,
                    state = runCatching { LumiState.valueOf(it.state) }.getOrDefault(LumiState.IDLE)
                )
            }.reversed()
        }

    override suspend fun add(fromLumi: Boolean, text: String, state: LumiState): Long =
        chatDao.insert(
            ChatMessageEntity(
                fromLumi = fromLumi,
                textCipher = crypto.encrypt(text),
                atMillis = System.currentTimeMillis(),
                state = state.name
            )
        )

    override suspend fun clear() = chatDao.clear()
}
