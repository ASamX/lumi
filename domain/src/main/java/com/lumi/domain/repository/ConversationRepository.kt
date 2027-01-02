package com.lumi.domain.repository

import com.lumi.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    fun observeRecent(limit: Int = 50): Flow<List<ChatMessage>>
    suspend fun add(fromLumi: Boolean, text: String, state: com.lumi.domain.model.LumiState = com.lumi.domain.model.LumiState.IDLE): Long
    suspend fun clear()
}
