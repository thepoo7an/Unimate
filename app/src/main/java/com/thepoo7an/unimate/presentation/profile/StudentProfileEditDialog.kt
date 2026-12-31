package com.thepoo7an.unimate.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.data.preferences.StudentProfile
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.theme.UniMateIcons
import com.thepoo7an.unimate.presentation.util.PersianDigits

@Composable
fun DegreeLevel.labelRes(): Int = when (this) {
    DegreeLevel.ASSOCIATE -> R.string.profile_degree_associate
    DegreeLevel.BACHELOR -> R.string.profile_degree_bachelor
    DegreeLevel.MASTER -> R.string.profile_degree_master
    DegreeLevel.PHD -> R.string.profile_degree_phd
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentProfileCard(
    profileState: StudentProfileUiState,
    language: AppLanguage,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = profileState.profile
    val majorLabel = profileState.displayMajorName(language)
    val hasName = profile.fullName.isNotBlank()
    val termLabel = profile.currentTerm?.let {
        stringResource(R.string.catalog_term_chip, PersianDigits.formatNumber(it, language))
    }

    ObsidianGlassCard(
        onClick = onEditClick,
        accentBorder = MaterialTheme.colorScheme.tertiary,
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .testTag("settings_student_profile_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudentAvatarBadge(
                    initial = profile.avatarInitial,
                    sizeDp = 58
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (hasName) profile.fullName else stringResource(R.string.profile_card_title_empty),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleParts = buildList {
                        if (majorLabel != null) add(majorLabel)
                        if (termLabel != null) add(termLabel)
                    }
                    Text(
                        text = if (subtitleParts.isNotEmpty()) {
                            subtitleParts.joinToString(" • ")
                        } else {
                            stringResource(R.string.profile_card_subtitle_empty)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_profile_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            if (profile.hasAnyIdentity) R.string.profile_edit_cta else R.string.profile_setup_cta
                        ),
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            val metaPills = buildList {
                if (profile.hasAnyIdentity) {
                    add(stringResource(profile.degreeLevel.labelRes()))
                }
                if (profile.universityName.isNotBlank()) {
                    add(profile.universityName)
                }
                if (profile.entryYear.isNotBlank()) {
                    add(
                        stringResource(
                            R.string.profile_entry_year_pill,
                            PersianDigits.format(profile.entryYear, language)
                        )
                    )
                }
                if (profile.studentId.isNotBlank()) {
                    add(
                        stringResource(
                            R.string.profile_student_id_pill,
                            PersianDigits.format(profile.studentId, language)
                        )
                    )
                }
            }

            if (metaPills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    metaPills.forEach { pill ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = pill,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = UniMateIcons.Outlined.OfflineBolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.profile_offline_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StudentAvatarBadge(
    initial: String?,
    sizeDp: Int = 44,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(primary, tertiary)
                )
            )
    ) {
        if (!initial.isNullOrBlank()) {
            Text(
                text = initial,
                style = if (sizeDp >= 52) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = stringResource(R.string.profile_dialog_title),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size((sizeDp * 0.52f).dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentProfileEditDialog(
    initialProfile: StudentProfile,
    majors: List<ResolvedMajorChart>,
    language: AppLanguage,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        universityName: String,
        studentId: String,
        entryYear: String,
        degreeLevel: DegreeLevel,
        selectedMajorId: String?,
        customMajorName: String,
        currentTerm: Int?
    ) -> Unit
) {
    var fullName by rememberSaveable(initialProfile.fullName) { mutableStateOf(initialProfile.fullName) }
    var universityName by rememberSaveable(initialProfile.universityName) { mutableStateOf(initialProfile.universityName) }
    var studentId by rememberSaveable(initialProfile.studentId) { mutableStateOf(initialProfile.studentId) }
    var entryYear by rememberSaveable(initialProfile.entryYear) { mutableStateOf(initialProfile.entryYear) }
    var degreeLevelName by rememberSaveable(initialProfile.degreeLevel.storageKey) {
        mutableStateOf(initialProfile.degreeLevel.storageKey)
    }
    var selectedMajorId by rememberSaveable(initialProfile.selectedMajorId) {
        mutableStateOf(initialProfile.selectedMajorId)
    }
    var customMajorName by rememberSaveable(initialProfile.customMajorName) {
        mutableStateOf(initialProfile.customMajorName)
    }
    var currentTerm by rememberSaveable(initialProfile.currentTerm) {
        mutableStateOf(initialProfile.currentTerm)
    }

    val previewInitial = remember(fullName) {
        fullName.trim().firstOrNull()?.uppercaseChar()?.toString()
    }
    val selectedDegree = DegreeLevel.fromKey(degreeLevelName)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 600.dp)
                .heightIn(max = 760.dp)
                .testTag("student_profile_edit_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudentAvatarBadge(initial = previewInitial, sizeDp = 44)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.profile_offline_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("profile_dialog_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(stringResource(R.string.profile_field_name)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_input_name")
                    )

                    OutlinedTextField(
                        value = universityName,
                        onValueChange = { universityName = it },
                        label = { Text(stringResource(R.string.profile_field_university)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_input_university")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = studentId,
                            onValueChange = { studentId = it },
                            label = { Text(stringResource(R.string.profile_field_student_id)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("profile_input_student_id")
                        )
                        OutlinedTextField(
                            value = entryYear,
                            onValueChange = { if (it.length <= 4) entryYear = it },
                            label = { Text(stringResource(R.string.profile_field_entry_year)) },
                            placeholder = { Text(PersianDigits.format("1403", language)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("profile_input_entry_year")
                        )
                    }

                    Text(
                        text = stringResource(R.string.profile_field_degree_level),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DegreeLevel.entries.forEach { level ->
                            FilterChip(
                                selected = selectedDegree == level,
                                onClick = { degreeLevelName = level.storageKey },
                                label = { Text(stringResource(level.labelRes())) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_degree_${level.storageKey.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.profile_field_major),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        majors.forEach { major ->
                            val title = if (language == AppLanguage.ENGLISH) major.nameEn else major.nameFa
                            FilterChip(
                                selected = selectedMajorId == major.id,
                                onClick = {
                                    selectedMajorId = major.id
                                    customMajorName = ""
                                },
                                label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_major_${major.id}")
                            )
                        }
                        FilterChip(
                            selected = selectedMajorId == null,
                            onClick = { selectedMajorId = null },
                            label = { Text(stringResource(R.string.profile_major_other)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("profile_major_other")
                        )
                    }

                    if (selectedMajorId == null) {
                        OutlinedTextField(
                            value = customMajorName,
                            onValueChange = { customMajorName = it },
                            label = { Text(stringResource(R.string.profile_field_custom_major)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_input_custom_major")
                        )
                    }

                    Text(
                        text = stringResource(R.string.profile_field_term),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..10).forEach { term ->
                            FilterChip(
                                selected = currentTerm == term,
                                onClick = { currentTerm = if (currentTerm == term) null else term },
                                label = { Text(PersianDigits.formatNumber(term, language)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_term_$term")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_cancel_button")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            onSave(
                                fullName,
                                universityName,
                                studentId,
                                entryYear,
                                selectedDegree,
                                selectedMajorId,
                                customMajorName,
                                currentTerm
                            )
                        },
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("profile_save_button")
                    ) {
                        Text(stringResource(R.string.profile_save_cta))
                    }
                }
            }
        }
    }
}
