package org.fossify.phone.compose.screens.main

import android.provider.CallLog.Calls
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.extensions.formatSecondsToShortTimeString
import org.fossify.commons.extensions.formatTime
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.ExpressiveEmptyState
import org.fossify.phone.compose.components.ExpressiveLoadingState
import org.fossify.phone.compose.components.ExpressiveSectionHeader
import org.fossify.phone.compose.components.HighlightedText
import org.fossify.phone.compose.components.SimPillBadge
import org.fossify.phone.compose.components.segmentedItemShape
import org.fossify.phone.compose.components.segmentedPositionFor
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.models.RecentCall

@Composable
fun RecentsTabContent(
    state: MainUiState,
    selectedCallIds: Set<Int>,
    onCallClick: (RecentCall) -> Unit,
    onCallLongClick: (RecentCall) -> Unit,
    onAvatarClick: (RecentCall) -> Unit,
    onMoreClick: (RecentCall) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    val dayGroups = remember(state.recentCalls, state.searchQuery) {
        buildRecentsDayGroups(context, state.recentCalls, state.searchQuery)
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

        dayGroups.isEmpty() -> {
            ExpressiveEmptyState(
                icon = Icons.Rounded.History,
                title = if (state.searchQuery.isNotBlank()) {
                    stringResource(R.string.no_items_found)
                } else {
                    stringResource(R.string.no_previous_calls)
                },
                modifier = modifier.padding(bottom = bottomContentPadding),
            )
        }

        else -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding + 104.dp,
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
                            onClick = { onCallClick(call) },
                            onLongClick = { onCallLongClick(call) },
                            onAvatarClick = { onAvatarClick(call) },
                            onMoreClick = { onMoreClick(call) },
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
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val context = LocalContext.current
    val phoneColors = LocalPhoneColors.current

    val rawName = matchingContact?.getNameToDisplay() ?: call.name
    val formattedName = if (rawName == call.phoneNumber && formatPhoneNumbers) {
        rawName.formatPhoneNumber()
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
            phoneColors.outgoingCall,
            stringResource(R.string.outgoing_call),
        )

        Calls.MISSED_TYPE -> Triple(
            Icons.AutoMirrored.Rounded.CallMissed,
            phoneColors.missedCall,
            stringResource(R.string.missed_call),
        )

        else -> Triple(
            Icons.AutoMirrored.Rounded.CallReceived,
            phoneColors.incomingCall,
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
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .semantics { selected = isSelected }
            .combinedClickable(
                enabled = !call.isUnknownNumber || isSelectionMode,
                onClick = onClick,
                onLongClick = { if (!call.isUnknownNumber) onLongClick() },
            ),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isSelected) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                } else {
                    ContactAvatar(
                        name = rawName,
                        photoUri = call.photoUri,
                        size = 44.dp,
                        contentDescriptionText = stringResource(R.string.view_contact_details),
                        onClick = if (isSelectionMode) onClick else onAvatarClick,
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HighlightedText(
                        text = displayTitle,
                        query = query,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (call.type == Calls.MISSED_TYPE) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Medium
                            },
                        ),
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
                            shape = RoundedCornerShape(10.dp),
                            color = if (call.type == Calls.MISSED_TYPE) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        ) {
                            Text(
                                text = groupSize.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (call.type == Calls.MISSED_TYPE) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = directionIcon,
                        contentDescription = directionLabel,
                        tint = directionColor,
                        modifier = Modifier.size(15.dp),
                    )
                    val metaText = buildList {
                        add(formattedTime)
                        if (durationText != null) add(durationText)
                    }.joinToString(" • ")

                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (call.type == Calls.MISSED_TYPE) {
                            phoneColors.missedCall
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (areMultipleSimsAvailable && call.simID != -1) {
                        SimPillBadge(simId = call.simID, simColorInt = call.simColor)
                    }
                }

                if (!locationText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = locationText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isSelectionMode) {
                Spacer(modifier = Modifier.width(4.dp))
                if (!call.isUnknownNumber) {
                    FilledTonalIconButton(
                        onClick = onClick,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = stringResource(R.string.call),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
