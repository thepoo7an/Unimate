package com.thepoo7an.unimate.data.news

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class NewsRefreshResult(
    val succeeded: Boolean,
    val fetchedCount: Int
)

interface StudentNewsGateway {
    val items: StateFlow<List<StudentNewsItem>>
    val lastUpdatedMillis: StateFlow<Long?>
    val bookmarkedIds: StateFlow<Set<String>>
    val readIds: StateFlow<Set<String>>
    val unreadCount: Flow<Int>
    suspend fun loadCached()
    suspend fun refreshIfStale()
    suspend fun refresh(manual: Boolean = true): NewsRefreshResult
    suspend fun toggleBookmark(itemId: String)
    suspend fun markAsRead(itemId: String)
    suspend fun markAllRead()
}
