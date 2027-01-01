package com.thepoo7an.unimate.presentation.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.news.NewsFilter
import com.thepoo7an.unimate.data.news.NewsSourceType
import com.thepoo7an.unimate.data.news.StudentNewsGateway
import com.thepoo7an.unimate.data.news.StudentNewsItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudentNewsUiState(
    val items: List<StudentNewsItem> = emptyList(),
    val filteredItems: List<StudentNewsItem> = emptyList(),
    val selectedFilter: NewsFilter = NewsFilter.ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val lastUpdatedMillis: Long? = null,
    val errorMessageRes: Int? = null,
    val bookmarkedIds: Set<String> = emptySet(),
    val readIds: Set<String> = emptySet(),
    val unreadCount: Int = 0
)

@HiltViewModel
class StudentNewsViewModel @Inject constructor(
    private val newsGateway: StudentNewsGateway
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(NewsFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private val isLoading = MutableStateFlow(false)
    private val errorMessageRes = MutableStateFlow<Int?>(null)

    private val filterControls = combine(
        selectedFilter,
        searchQuery,
        isLoading,
        errorMessageRes
    ) { filter, query, loading, err ->
        FilterControls(filter, query, loading, err)
    }

    val uiState: StateFlow<StudentNewsUiState> = combine(
        newsGateway.items,
        newsGateway.lastUpdatedMillis,
        newsGateway.bookmarkedIds,
        newsGateway.readIds,
        filterControls
    ) { items, lastUpdated, bookmarks, readIds, controls ->
        val filtered = filterItems(items, bookmarks, controls.filter, controls.query)
        val unread = items.count { it.id !in readIds }
        StudentNewsUiState(
            items = items,
            filteredItems = filtered,
            selectedFilter = controls.filter,
            searchQuery = controls.query,
            isLoading = controls.loading,
            lastUpdatedMillis = lastUpdated,
            errorMessageRes = controls.errorRes,
            bookmarkedIds = bookmarks,
            readIds = readIds,
            unreadCount = unread
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudentNewsUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            newsGateway.loadCached()
            if (newsGateway.items.value.isEmpty()) {
                isLoading.value = true
            }
            newsGateway.refreshIfStale()
            isLoading.value = false
        }
    }

    fun refresh() {
        if (isLoading.value) return
        viewModelScope.launch {
            isLoading.value = true
            errorMessageRes.value = null
            val result = newsGateway.refresh(manual = true)
            isLoading.value = false
            if (!result.succeeded) {
                errorMessageRes.value = R.string.news_error_offline
            }
        }
    }

    fun selectFilter(filter: NewsFilter) {
        selectedFilter.value = filter
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun toggleBookmark(itemId: String) {
        viewModelScope.launch {
            newsGateway.toggleBookmark(itemId)
        }
    }

    fun markAsRead(itemId: String) {
        viewModelScope.launch {
            newsGateway.markAsRead(itemId)
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            newsGateway.markAllRead()
        }
    }

    fun clearError() {
        errorMessageRes.value = null
    }

    private data class FilterControls(
        val filter: NewsFilter,
        val query: String,
        val loading: Boolean,
        val errorRes: Int?
    )

    companion object {
        internal fun filterItems(
            items: List<StudentNewsItem>,
            bookmarks: Set<String>,
            filter: NewsFilter,
            rawQuery: String
        ): List<StudentNewsItem> {
            val byFilter = when (filter) {
                NewsFilter.ALL -> items
                NewsFilter.UNIMATE -> items.filter { it.sourceType == NewsSourceType.UNIMATE }
                NewsFilter.ISNA -> items.filter { it.sourceType == NewsSourceType.ISNA }
                NewsFilter.SNN -> items.filter { it.sourceType == NewsSourceType.SNN }
                NewsFilter.MEHR -> items.filter { it.sourceType == NewsSourceType.MEHR }
                NewsFilter.IRNA -> items.filter { it.sourceType == NewsSourceType.IRNA }
                NewsFilter.BOOKMARKED -> items.filter { it.id in bookmarks }
            }
            val q = rawQuery.trim().lowercase()
            if (q.isEmpty()) return byFilter
            return byFilter.filter { item ->
                item.title.lowercase().contains(q) ||
                    item.summary.lowercase().contains(q) ||
                    item.sourceName.lowercase().contains(q) ||
                    item.category.lowercase().contains(q)
            }
        }
    }
}
