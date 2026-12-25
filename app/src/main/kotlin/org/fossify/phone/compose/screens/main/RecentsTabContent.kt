package org.fossify.phone.compose.screens.main

import android.provider.CallLog.Calls
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.formatSecondsToShortTimeString
import org.fossify.commons.extensions.formatTime
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ExpressiveEmptyState
import org.fossify.phone.compose.components.ExpressiveLoadingState
import org.fossify.phone.compose.components.ExpressiveSectionHeader
import org.fossify.phone.compose.components.HighlightedText
import org.fossify.phone.compose.components.SimPillBadge
import org.fossify.phone.compose.components.segmentedItemShape
import org.fossify.phone.compose.components.segmentedPositionFor
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.extensions.toDisplayPhoneNumber
import org.fossify.phone.models.RecentCall

@Composable
fun RecentsTabContent(
    state: MainUiState,
    calls: List<RecentCall>,
    missedOnly: Boolean,
    selectedCallIds: Set<Int>,
    onMissedOnlyChange: (Boolean) -> Unit,
    onRowClick: (RecentCall) -> Unit,
    onRowLongClick: (RecentCall) -> Unit,
    onAvatarClick: (RecentCall) -> Unit,
    onCallClick: (RecentCall) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    val dayGroups = remember(calls, state.searchQuery) {
        buildRecentsDayGroups(context, calls, state.searchQuery)
    }

    when {
        !state.hasCallLogPermission -> {
            ExpressiveEmptyState(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.could_not_access_the_call_history),
                actionLabel = stringResource(R.string.request_access),
                onAction = onRequestPermission,
                modifier = modifier.padding(bottom = bottomContentPadding),
            )
        }

        state.isLoadingRecents && state.recentCalls.isEmpty() -> {
            ExpressiveLoadingState(modifier = modifier.padding(bottom = bottomContentPadding))
        }

        else -> {
            Column(modifier = modifier.fillMaxSize()) {
                if (state.recentCalls.isNotEmpty()) {
                    RecentsFilterChips(missedOnly = missedOnly, onMissedOnlyChange = onMissedOnlyChange)
                }

                if (dayGroups.isEmpty()) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.History,
                        title = when {
                            state.searchQuery.isNotBlank() -> stringResource(R.string.no_items_found)
                            missedOnly -> stringResource(R.string.no_missed_calls)
                            else -> stringResource(R.string.no_previous_calls)
                        },
                        modifier = Modifier.padding(bottom = bottomContentPadding),
                    )
                } else {
                    LazyColumn(
                        state = key(missedOnly) { rememberLazyListState() },
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = bottomContentPadding,
                        ),
                    ) {
                        dayGroups.forEach { group ->
                            item(key = "header_${group.dayCode}") {
                                ExpressiveSectionHeader(title = group.title)
                            }
                            itemsIndexed(
                                items = group.calls,
                                key = { _, call -> "call_${call.id}" },
                            ) { index, call ->
                                val isSelected = call.id in selectedCallIds
                                val shape = segmentedItemShape(segmentedPositionFor(index, group.calls.size))
                                val matchingContact = remember(call.id, call.name, call.phoneNumber, state.contacts) {
                                    state.contacts.find {
                                        it.name == call.name && it.doesHavePhoneNumber(call.phoneNumber)
                                    }
                                }

                                RecentCallRow(
                                    call = call,
                                    matchingContact = matchingContact,
                                    query = state.searchQuery,
                                    formatPhoneNumbers = state.formatPhoneNumbers,
                                    areMultipleSimsAvailable = state.areMultipleSimsAvailable,
                                    isSelected = isSelected,
                                    isSelectionMode = selectedCallIds.isNotEmpty(),
                                    shape = shape,
                                    onClick = { onRowClick(call) },
                                    onLongClick = { onRowLongClick(call) },
                                    onAvatarClick = { onAvatarClick(call) },
                                    onCallClick = { onCallClick(call) },
                                )

                                if (index < group.calls.lastIndex) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentCallRow(
    call: RecentCall,
    matchingContact: Contact?,
    query: String,
    formatPhoneNumbers: Boolean,
    areMultipleSimsAvailable: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onCallClick: () -> Unit,
) {
    val context = LocalContext.current
    val phoneColors = LocalPhoneColors.current

    val rawName = matchingContact?.getNameToDisplay() ?: call.name
    val formattedName = if (rawName == call.phoneNumber) {
        rawName.toDisplayPhoneNumber(formatPhoneNumbers)
    } else {
        rawName
    }
    val displayTitle = if (call.specificType.isNotBlank()) {
        "$formattedName • ${call.specificType}"
    } else {
        formattedName
    }

    val (directionIcon, directionColor, directionLabel) = when (call.type) {
        Calls.OUTGOING_TYPE -> Triple(
            Icons.AutoMirrored.Rounded.CallMade,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.outgoing_call),
        )

        Calls.MISSED_TYPE -> Triple(
            Icons.AutoMirrored.Rounded.CallMissed,
            phoneColors.missedCall,
            stringResource(R.string.missed_call),
        )

        else -> Triple(
            Icons.AutoMirrored.Rounded.CallReceived,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.incoming_call),
        )
    }

    val shouldShowDuration =
        call.type != Calls.MISSED_TYPE && call.type != Calls.REJECTED_TYPE && call.duration > 0
    val formattedTime = remember(call.startTS) { call.startTS.formatTime(context) }
    val durationText = remember(call.duration, shouldShowDuration) {
        if (shouldShowDuration) context.formatSecondsToShortTimeString(call.duration) else null
    }
    val locationText = remember(call.phoneNumber, matchingContact != null) {
        CallLocationResolver.resolve(call.phoneNumber, matchingContact != null)
    }

    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .semantics { selected = isSelected }
            .combinedClickable(
                enabled = !isSelectionMode || !call.isUnknownNumber,
                onClickLabel = if (isSelectionMode) null else stringResource(R.string.more_options),
                onClick = onClick,
                onLongClick = if (call.isUnknownNumber) null else onLongClick,
            ),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectableAvatar(
                name = rawName,
                photoUri = call.photoUri,
                isSelected = isSelected,
                onClick = if (isSelectionMode || call.isUnknownNumber) null else onAvatarClick,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HighlightedText(
                        text = displayTitle,
                        query = query,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (call.type == Calls.MISSED_TYPE) {
                            phoneColors.missedCall
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    val groupSize = call.groupedCalls?.size ?: 0
                    if (groupSize > 1) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = groupSize.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = directionIcon,
                        contentDescription = directionLabel,
                        tint = directionColor,
                        modifier = Modifier.size(16.dp),
                    )
                    val metaText = buildList {
                        add(formattedTime)
                        if (durationText != null) add(durationText)
                    }.joinToString(" • ")

                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    if (areMultipleSimsAvailable && call.simID != -1) {
                        SimPillBadge(simId = call.simID, simColorInt = call.simColor)
                    }
                }

                if (!locationText.isNullOrBlank()) {
                    Text(
                        text = locationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isSelectionMode && !call.isUnknownNumber) {
                IconButton(onClick = onCallClick) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = stringResource(R.string.call_person, formattedName),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentsFilterChips(
    missedOnly: Boolean,
    onMissedOnlyChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            false to stringResource(R.string.recents_filter_all),
            true to stringResource(R.string.recents_filter_missed),
        ).forEach { (value, label) ->
            FilterChip(
                selected = missedOnly == value,
                onClick = { if (missedOnly != value) onMissedOnlyChange(value) },
                label = { Text(label) },
                // The two chips are one choice, not two independent checkboxes.
                modifier = Modifier.semantics { role = Role.RadioButton },
            )
        }
    }
}
