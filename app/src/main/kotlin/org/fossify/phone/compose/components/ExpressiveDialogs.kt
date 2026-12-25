package org.fossify.phone.compose.components

import android.provider.CallLog.Calls
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.extensions.formatSecondsToShortTimeString
import org.fossify.commons.extensions.isAValidFilename
import org.fossify.commons.helpers.SORT_BY_CUSTOM
import org.fossify.commons.helpers.SORT_BY_DATE_CREATED
import org.fossify.commons.helpers.SORT_BY_FIRST_NAME
import org.fossify.commons.helpers.SORT_BY_FULL_NAME
import org.fossify.commons.helpers.SORT_BY_MIDDLE_NAME
import org.fossify.commons.helpers.SORT_BY_SURNAME
import org.fossify.commons.helpers.SORT_DESCENDING
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.models.contacts.ContactSource
import org.fossify.phone.R
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.models.AudioRoute
import org.fossify.phone.models.RecentCall
import org.fossify.phone.models.SIMAccount

@Composable
fun ExpressiveConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

data class SheetActionItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveActionSheet(
    title: String,
    actions: List<SheetActionItem>,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                actions.forEachIndexed { index, action ->
                    val shape = segmentedItemShape(segmentedPositionFor(index, actions.size))
                    val containerColor = if (action.isDestructive) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val contentColor = if (action.isDestructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        color = containerColor,
                        onClick = {
                            onDismiss()
                            action.onClick()
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = contentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupedCallsBottomSheet(
    title: String,
    calls: List<RecentCall>,
    formatPhoneNumbers: Boolean,
    areMultipleSimsAvailable: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val phoneColors = LocalPhoneColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(calls, key = { _, item -> item.id }) { index, call ->
                    val shape = segmentedItemShape(segmentedPositionFor(index, calls.size))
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

                    val dateTime = call.startTS.formatDateOrTime(
                        context = context,
                        hideTimeOnOtherDays = false,
                        showCurrentYear = false,
                        hideTodaysDate = false,
                    )
                    val shouldShowDuration =
                        call.type != Calls.MISSED_TYPE && call.type != Calls.REJECTED_TYPE && call.duration > 0
                    val numberDisplay = call.specificNumber.ifBlank { call.phoneNumber }.let { num ->
                        if (formatPhoneNumbers) num.formatPhoneNumber() else num
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = directionIcon,
                                contentDescription = directionLabel,
                                tint = directionColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dateTime,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = if (call.type == Calls.MISSED_TYPE) {
                                        phoneColors.missedCall
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                val subtitleParts = buildList {
                                    if (call.specificType.isNotBlank()) add(call.specificType)
                                    add(numberDisplay)
                                    if (shouldShowDuration) {
                                        add(context.formatSecondsToShortTimeString(call.duration))
                                    }
                                }
                                Text(
                                    text = subtitleParts.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (areMultipleSimsAvailable && call.simID != -1) {
                                Spacer(modifier = Modifier.width(8.dp))
                                SimPillBadge(simId = call.simID, simColorInt = call.simColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SortingBottomSheet(
    currentSorting: Int,
    isCustomOrderSelected: Boolean,
    showCustomSorting: Boolean,
    onApply: (sorting: Int, isCustom: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialField = when {
        showCustomSorting && isCustomOrderSelected -> SORT_BY_CUSTOM
        currentSorting and SORT_BY_FIRST_NAME != 0 -> SORT_BY_FIRST_NAME
        currentSorting and SORT_BY_MIDDLE_NAME != 0 -> SORT_BY_MIDDLE_NAME
        currentSorting and SORT_BY_SURNAME != 0 -> SORT_BY_SURNAME
        currentSorting and SORT_BY_FULL_NAME != 0 -> SORT_BY_FULL_NAME
        else -> SORT_BY_DATE_CREATED
    }
    var selectedField by remember { mutableIntStateOf(initialField) }
    var descending by remember { mutableStateOf(currentSorting and SORT_DESCENDING != 0) }

    val options = buildList {
        add(SORT_BY_FIRST_NAME to stringResource(R.string.first_name))
        add(SORT_BY_MIDDLE_NAME to stringResource(R.string.middle_name))
        add(SORT_BY_SURNAME to stringResource(R.string.surname))
        add(SORT_BY_FULL_NAME to stringResource(R.string.full_name))
        add(SORT_BY_DATE_CREATED to stringResource(R.string.date_created))
        if (showCustomSorting) {
            add(SORT_BY_CUSTOM to stringResource(R.string.custom))
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.sort_by),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { index, (flag, label) ->
                    val selected = selectedField == flag
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentedItemShape(segmentedPositionFor(index, options.size)),
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        onClick = { selectedField = flag },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }

            if (selectedField != SORT_BY_CUSTOM) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    FilledTonalToggleButton(
                        checked = !descending,
                        onCheckedChange = { descending = false },
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.ascending))
                    }
                    FilledTonalToggleButton(
                        checked = descending,
                        onCheckedChange = { descending = true },
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.descending))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val isCustom = showCustomSorting && selectedField == SORT_BY_CUSTOM
                        val result = if (isCustom) {
                            SORT_BY_CUSTOM
                        } else if (descending) {
                            selectedField or SORT_DESCENDING
                        } else {
                            selectedField
                        }
                        onApply(result, isCustom)
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSourcesBottomSheet(
    sources: List<ContactSource>,
    initialSelectedIdentifiers: Set<String>,
    onApply: (selectedIdentifiers: Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(initialSelectedIdentifiers) { mutableStateOf(initialSelectedIdentifiers) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.filter),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                sources.forEachIndexed { index, source ->
                    val id = source.getFullIdentifier()
                    val isChecked = id in selected || source.type in selected
                    val displayName = if (source.count >= 0) {
                        "${source.publicName} (${source.count})"
                    } else {
                        source.publicName
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentedItemShape(segmentedPositionFor(index, sources.size)),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = {
                            selected = if (isChecked) {
                                selected - id - source.type
                            } else {
                                selected + id
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = isChecked, onCheckedChange = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onApply(selected)
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageVisibleTabsBottomSheet(
    currentMask: Int,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var contactsVisible by remember { mutableStateOf(currentMask and TAB_CONTACTS != 0) }
    var favoritesVisible by remember { mutableStateOf(currentMask and TAB_FAVORITES != 0) }
    var recentsVisible by remember { mutableStateOf(currentMask and TAB_CALL_HISTORY != 0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.manage_shown_tabs),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            val rows = listOf(
                Triple(stringResource(R.string.contacts_tab), contactsVisible) { v: Boolean -> contactsVisible = v },
                Triple(stringResource(R.string.favorites_tab), favoritesVisible) { v: Boolean -> favoritesVisible = v },
                Triple(stringResource(R.string.call_history_tab), recentsVisible) { v: Boolean -> recentsVisible = v },
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEachIndexed { index, (label, checked, onChange) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentedItemShape(segmentedPositionFor(index, rows.size)),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = { onChange(!checked) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        var mask = 0
                        if (contactsVisible) mask = mask or TAB_CONTACTS
                        if (favoritesVisible) mask = mask or TAB_FAVORITES
                        if (recentsVisible) mask = mask or TAB_CALL_HISTORY
                        onApply(mask)
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioSelectionBottomSheet(
    title: String,
    options: List<Pair<Int, String>>,
    selectedId: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { index, (id, label) ->
                    val selected = id == selectedId
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentedItemShape(segmentedPositionFor(index, options.size)),
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        onClick = {
                            onSelect(id)
                            onDismiss()
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioRouteBottomSheet(
    routes: List<AudioRoute>,
    activeRoute: AudioRoute?,
    onSelectRoute: (AudioRoute) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.choose_audio_route),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            val sortedRoutes = routes.sortedByDescending { it.route }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                sortedRoutes.forEachIndexed { index, route ->
                    val isSelected = route == activeRoute
                    val icon = when (route) {
                        AudioRoute.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
                        AudioRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                        AudioRoute.WIRED_HEADSET -> Icons.Rounded.Headset
                        AudioRoute.EARPIECE, AudioRoute.WIRED_OR_EARPIECE -> Icons.Rounded.PhoneInTalk
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentedItemShape(segmentedPositionFor(index, sortedRoutes.size)),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        onClick = {
                            onSelectRoute(route)
                            onDismiss()
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = stringResource(route.stringRes),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectSimBottomSheet(
    simAccounts: List<SIMAccount>,
    onSelect: (sim: SIMAccount, rememberSelection: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var rememberSim by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.select_sim),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                simAccounts.forEachIndexed { index, sim ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentedItemShape(segmentedPositionFor(index, simAccounts.size)),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = {
                            onSelect(sim, rememberSim)
                            onDismiss()
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SimCard,
                                contentDescription = null,
                                tint = if (sim.color != 0) Color(sim.color) else MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${sim.id} • ${sim.label}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Switch) { rememberSim = !rememberSim }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.always_use_this_sim),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Switch(checked = rememberSim, onCheckedChange = { rememberSim = it })
            }
        }
    }
}

@Composable
fun ExportFilenameDialog(
    initialFilename: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var filename by remember { mutableStateOf(initialFilename) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = {
            Text(
                text = stringResource(R.string.export_call_history),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = filename,
                    onValueChange = {
                        filename = it
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.filename)) },
                    singleLine = true,
                    isError = errorRes != null,
                    supportingText = errorRes?.let { res ->
                        { Text(stringResource(res)) }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = filename.trim()
                    when {
                        trimmed.isEmpty() -> errorRes = R.string.empty_name
                        trimmed.isAValidFilename() -> {
                            onConfirm(trimmed)
                            onDismiss()
                        }

                        else -> errorRes = R.string.invalid_name
                    }
                },
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
