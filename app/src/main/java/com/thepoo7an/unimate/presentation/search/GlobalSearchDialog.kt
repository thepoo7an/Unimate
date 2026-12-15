package com.thepoo7an.unimate.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.search.SearchHit
import com.thepoo7an.unimate.domain.search.SearchKind
import com.thepoo7an.unimate.presentation.navigation.AppRoute

/** Route to open for a search hit. Routes have no arguments, so the screen opens without a selection. */
fun SearchKind.destinationRoute(): AppRoute = when (this) {
    SearchKind.COURSE -> AppRoute.Courses
    SearchKind.TASK, SearchKind.EXAM, SearchKind.NOTE -> AppRoute.CalendarTasks
}

@Composable
fun GlobalSearchDialog(
    onDismiss: () -> Unit,
    onOpen: (SearchKind) -> Unit,
    viewModel: GlobalSearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val results = state.results

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("global_search_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.global_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("global_search_field")
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (state.query.isBlank()) {
                        item {
                            Text(
                                text = stringResource(R.string.global_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (results.isEmpty) {
                        item {
                            Text(
                                text = stringResource(R.string.global_search_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        group(R.string.global_search_group_courses, results.courses, onOpen)
                        group(R.string.global_search_group_tasks, results.tasks, onOpen)
                        group(R.string.global_search_group_exams, results.exams, onOpen)
                        group(R.string.global_search_group_notes, results.notes, onOpen)
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.group(
    labelRes: Int,
    hits: List<SearchHit>,
    onOpen: (SearchKind) -> Unit
) {
    if (hits.isEmpty()) return
    item(key = "header_$labelRes") {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )
    }
    items(hits, key = { "${it.kind}_${it.id}" }) { hit ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpen(hit.kind) }
                .padding(vertical = 8.dp)
        ) {
            Text(text = hit.title, style = MaterialTheme.typography.bodyLarge)
            if (hit.subtitle.isNotBlank()) {
                Text(
                    text = hit.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
