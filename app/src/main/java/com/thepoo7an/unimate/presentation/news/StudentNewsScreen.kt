package com.thepoo7an.unimate.presentation.news

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.news.NewsFilter
import com.thepoo7an.unimate.data.news.NewsSourceType
import com.thepoo7an.unimate.data.news.NewsUrlValidator
import com.thepoo7an.unimate.data.news.StudentNewsItem
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.theme.UniMateIcons
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.time.Instant
import java.time.ZoneId

@Composable
fun StudentNewsScreen(
    shellState: AppShellUiState.Ready,
    modifier: Modifier = Modifier,
    viewModel: StudentNewsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val openArticleFailedMsg = stringResource(R.string.news_open_failed)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("student_news_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header row: last updated status + manual refresh button
        item(key = "news_header") {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val lastUpdatedText = state.lastUpdatedMillis?.let { ts ->
                        val date = JalaliDateFormatter.formatDate(ts, shellState.language, shellState.calendarType)
                        val zoned = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault())
                        val time = JalaliDateFormatter.formatTimeOfDay(
                            zoned.hour * 60 + zoned.minute,
                            shellState.language
                        )
                        stringResource(R.string.news_last_updated, "$date • $time")
                    } ?: stringResource(R.string.news_not_updated_yet)

                    Text(
                        text = lastUpdatedText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.unreadCount > 0) {
                        TextButton(
                            onClick = viewModel::markAllRead,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            modifier = Modifier.testTag("student_news_mark_all_read")
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.news_mark_all_read,
                                    PersianDigits.formatNumber(state.unreadCount, shellState.language)
                                ),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = viewModel::refresh,
                    enabled = !state.isLoading,
                    modifier = Modifier.testTag("student_news_refresh_button")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.news_refresh_button))
                }
            }
        }

        if (state.isLoading) {
            item(key = "news_loading_bar") {
                LinearProgressIndicator(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                )
            }
        }

        // Search input
        item(key = "news_search") {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                singleLine = true,
                placeholder = { Text(text = stringResource(R.string.news_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.onSearchQueryChanged("") },
                            modifier = Modifier.testTag("student_news_search_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_close)
                            )
                        }
                    }
                },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("student_news_search_input")
            )
        }

        // Source / Bookmark Filter chips
        item(key = "news_filters") {
            LazyRow(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(NewsFilter.entries, key = { it.name }) { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = { viewModel.selectFilter(filter) },
                        label = {
                            val label = when (filter) {
                                NewsFilter.ALL -> stringResource(R.string.news_filter_all)
                                NewsFilter.UNIMATE -> stringResource(R.string.news_filter_unimate)
                                NewsFilter.ISNA -> stringResource(R.string.news_filter_isna)
                                NewsFilter.SNN -> stringResource(R.string.news_filter_snn)
                                NewsFilter.MEHR -> stringResource(R.string.news_filter_mehr)
                                NewsFilter.IRNA -> stringResource(R.string.news_filter_irna)
                                NewsFilter.BOOKMARKED -> {
                                    val count = state.bookmarkedIds.size
                                    if (count > 0) {
                                        val formatted = PersianDigits.formatNumber(count, shellState.language)
                                        "${stringResource(R.string.news_filter_bookmarked)} ($formatted)"
                                    } else {
                                        stringResource(R.string.news_filter_bookmarked)
                                    }
                                }
                            }
                            Text(text = label, maxLines = 1)
                        },
                        modifier = Modifier.testTag("student_news_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Optional offline / refresh error banner (cached news remain visible below)
        state.errorMessageRes?.let { errRes ->
            item(key = "news_error_banner") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .testTag("student_news_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = UniMateIcons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(errRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::clearError) {
                            Text(text = stringResource(R.string.action_close))
                        }
                    }
                }
            }
        }

        // Empty state or News cards
        if (state.filteredItems.isEmpty() && !state.isLoading) {
            item(key = "news_empty_state") {
                NewsEmptyState(
                    isFiltered = state.selectedFilter != NewsFilter.ALL || state.searchQuery.isNotBlank(),
                    isBookmarksTab = state.selectedFilter == NewsFilter.BOOKMARKED,
                    onRefresh = viewModel::refresh,
                    onClearFilters = {
                        viewModel.selectFilter(NewsFilter.ALL)
                        viewModel.onSearchQueryChanged("")
                    }
                )
            }
        } else {
            items(state.filteredItems, key = { it.id }) { item ->
                val isBookmarked = item.id in state.bookmarkedIds
                val isUnread = item.id !in state.readIds
                NewsArticleCard(
                    item = item,
                    isBookmarked = isBookmarked,
                    isUnread = isUnread,
                    language = shellState.language,
                    calendarType = shellState.calendarType,
                    onToggleBookmark = { viewModel.toggleBookmark(item.id) },
                    onShare = { shareArticle(context, item) },
                    onOpenFull = {
                        viewModel.markAsRead(item.id)
                        if (!openSafeArticleUrl(context, item.url)) {
                            Toast.makeText(context, openArticleFailedMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NewsArticleCard(
    item: StudentNewsItem,
    isBookmarked: Boolean,
    isUnread: Boolean,
    language: AppLanguage,
    calendarType: CalendarType,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onOpenFull: () -> Unit
) {
    val sourceColor = when (item.sourceType) {
        NewsSourceType.UNIMATE -> MaterialTheme.colorScheme.tertiary
        NewsSourceType.ISNA -> MaterialTheme.colorScheme.primary
        NewsSourceType.SNN -> MaterialTheme.colorScheme.secondary
        NewsSourceType.MEHR -> MaterialTheme.colorScheme.tertiary
        NewsSourceType.IRNA -> MaterialTheme.colorScheme.primary
    }
    val hasSafeUrl = NewsUrlValidator.isSafeExternalUrl(item.url)

    ObsidianGlassCard(
        onClick = if (hasSafeUrl) onOpenFull else null,
        accentBorder = if (item.isPinned) MaterialTheme.colorScheme.tertiary else null,
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .testTag("student_news_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Source badge + pinned chip + date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = sourceColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = item.sourceName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = sourceColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (item.isPinned) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.news_pinned_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (item.publishedAtMillis > 0L) {
                    Text(
                        text = JalaliDateFormatter.formatDate(
                            item.publishedAtMillis,
                            language,
                            calendarType
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Title
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Summary
            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("student_news_bookmark_${item.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) NewsBookmarkFilledIcon else NewsBookmarkBorderIcon,
                        contentDescription = stringResource(
                            if (isBookmarked) R.string.news_unbookmark_cd else R.string.news_bookmark_cd
                        ),
                        tint = if (isBookmarked) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("student_news_share_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.news_share_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (hasSafeUrl) {
                    TextButton(
                        onClick = onOpenFull,
                        modifier = Modifier.testTag("student_news_open_${item.id}")
                    ) {
                        Text(
                            text = stringResource(R.string.news_read_more),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsEmptyState(
    isFiltered: Boolean,
    isBookmarksTab: Boolean,
    onRefresh: () -> Unit,
    onClearFilters: () -> Unit
) {
    ObsidianGlassCard(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(top = 12.dp)
            .testTag("student_news_empty_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                TintedIconBadge(
                    icon = UniMateIcons.Outlined.School,
                    tint = MaterialTheme.colorScheme.primary,
                    badgeSize = 52,
                    iconSize = 26
                )
            }
            Text(
                text = stringResource(
                    when {
                        isBookmarksTab -> R.string.news_empty_bookmarks_title
                        isFiltered -> R.string.news_empty_search_title
                        else -> R.string.news_empty_title
                    }
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    when {
                        isBookmarksTab -> R.string.news_empty_bookmarks_desc
                        isFiltered -> R.string.news_empty_search_desc
                        else -> R.string.news_empty_desc
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (isFiltered) {
                FilledTonalButton(onClick = onClearFilters) {
                    Text(text = stringResource(R.string.news_clear_filters))
                }
            } else {
                FilledTonalButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("student_news_empty_refresh")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.news_refresh_button))
                }
            }
        }
    }
}

private fun shareArticle(context: Context, item: StudentNewsItem) {
    val shareBody = buildString {
        append(item.title)
        if (NewsUrlValidator.isSafeExternalUrl(item.url)) {
            append("\n\n")
            append(item.url)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        putExtra(Intent.EXTRA_TEXT, shareBody)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, null))
    }
}

private fun openSafeArticleUrl(context: Context, rawUrl: String): Boolean {
    if (!NewsUrlValidator.isSafeExternalUrl(rawUrl)) return false
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

private val NewsBookmarkFilledIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "NewsBookmarkFilled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(17f, 3f)
            horizontalLineTo(7f)
            curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
            verticalLineToRelative(16f)
            lineToRelative(7f, -3f)
            lineToRelative(7f, 3f)
            verticalLineTo(5f)
            curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
            close()
        }
    }.build()
}

private val NewsBookmarkBorderIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "NewsBookmarkBorder",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(17f, 3f)
            horizontalLineTo(7f)
            curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
            verticalLineToRelative(16f)
            lineToRelative(7f, -3f)
            lineToRelative(7f, 3f)
            verticalLineTo(5f)
            curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
            close()
            moveTo(17f, 18f)
            lineToRelative(-5f, -2.18f)
            lineTo(7f, 18f)
            verticalLineTo(5f)
            horizontalLineToRelative(10f)
            verticalLineTo(18f)
            close()
        }
    }.build()
}
