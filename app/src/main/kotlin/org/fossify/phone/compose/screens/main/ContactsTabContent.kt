package org.fossify.phone.compose.screens.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.ExpressiveEmptyState
import org.fossify.phone.compose.components.ExpressiveLoadingState
import org.fossify.phone.compose.components.ExpressiveSectionHeader
import org.fossify.phone.compose.components.HighlightedText
import org.fossify.phone.compose.components.segmentedItemShape
import org.fossify.phone.compose.components.segmentedPositionFor

@Composable
fun ContactsTabContent(
    state: MainUiState,
    selectedContactIds: Set<Int>,
    onContactClick: (Contact) -> Unit,
    onContactLongClick: (Contact) -> Unit,
    onAvatarClick: (Contact) -> Unit,
    onMoreClick: (Contact) -> Unit,
    onCreateContact: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val filtered = remember(state.contacts, state.searchQuery) {
        filterContacts(state.contacts, state.searchQuery)
    }
    val groups = remember(filtered) { groupContactsByLetter(filtered) }

    when {
        !state.hasContactsPermission -> {
            ExpressiveEmptyState(
                icon = Icons.Rounded.Contacts,
                title = stringResource(R.string.could_not_access_contacts),
                actionLabel = stringResource(R.string.request_access),
                onAction = onRequestPermission,
                modifier = modifier.padding(bottom = bottomContentPadding),
            )
        }

        state.isLoadingContacts && state.contacts.isEmpty() -> {
            ExpressiveLoadingState(modifier = modifier.padding(bottom = bottomContentPadding))
        }

        groups.isEmpty() -> {
            ExpressiveEmptyState(
                icon = Icons.Rounded.Contacts,
                title = if (state.searchQuery.isNotBlank()) {
                    stringResource(R.string.no_items_found)
                } else {
                    stringResource(R.string.no_contacts_found)
                },
                actionLabel = if (state.searchQuery.isBlank()) {
                    stringResource(R.string.create_new_contact)
                } else {
                    null
                },
                onAction = if (state.searchQuery.isBlank()) onCreateContact else null,
                modifier = modifier.padding(bottom = bottomContentPadding),
            )
        }

        else -> {
            val listState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            val letterIndexMap = remember(groups) {
                val map = LinkedHashMap<String, Int>()
                var offset = 0
                groups.forEach { group ->
                    map[group.letter] = offset
                    offset += 1 + group.contacts.size
                }
                map
            }
            val letters = remember(letterIndexMap) { letterIndexMap.keys.toList() }
            var activeLetter by remember { mutableStateOf<String?>(null) }

            Box(modifier = modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = if (letters.size > 4) 36.dp else 16.dp,
                        top = 4.dp,
                        bottom = bottomContentPadding + 104.dp,
                    ),
                ) {
                    groups.forEach { group ->
                        item(key = "letter_${group.letter}") {
                            ExpressiveSectionHeader(title = group.letter)
                        }
                        itemsIndexed(
                            items = group.contacts,
                            key = { _, contact -> "contact_${contact.rawId}" },
                        ) { index, contact ->
                            ContactListRow(
                                contact = contact,
                                query = state.searchQuery,
                                isSelected = contact.rawId in selectedContactIds,
                                isSelectionMode = selectedContactIds.isNotEmpty(),
                                shape = segmentedItemShape(segmentedPositionFor(index, group.contacts.size)),
                                onClick = { onContactClick(contact) },
                                onLongClick = { onContactLongClick(contact) },
                                onAvatarClick = { onAvatarClick(contact) },
                                onMoreClick = { onMoreClick(contact) },
                            )
                            if (index < group.contacts.lastIndex) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                }

                if (letters.size > 4) {
                    AlphabetIndexRail(
                        letters = letters,
                        activeLetter = activeLetter,
                        onSelectLetter = { letter ->
                            activeLetter = letter
                            val target = letterIndexMap[letter]
                            if (target != null) {
                                scope.launch { listState.scrollToItem(target) }
                            }
                        },
                        onRelease = { activeLetter = null },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp, top = 16.dp, bottom = bottomContentPadding + 96.dp),
                    )
                }

                AnimatedVisibility(
                    visible = activeLetter != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 44.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = activeLetter.orEmpty(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactListRow(
    contact: Contact,
    query: String,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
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
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                    name = contact.getNameToDisplay(),
                    photoUri = contact.photoUri,
                    size = 44.dp,
                    contentDescriptionText = stringResource(R.string.view_contact_details),
                    onClick = if (isSelectionMode) onClick else onAvatarClick,
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                HighlightedText(
                    text = contact.getNameToDisplay(),
                    query = query,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val primaryNumber = contact.getPrimaryNumber()
                if (!primaryNumber.isNullOrBlank()) {
                    Text(
                        text = primaryNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isSelectionMode) {
                IconButton(onClick = onMoreClick, modifier = Modifier.size(40.dp)) {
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

@Composable
private fun AlphabetIndexRail(
    letters: List<String>,
    activeLetter: String?,
    onSelectLetter: (String) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var heightPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(26.dp)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val idx = ((offset.y / heightPx) * letters.size)
                            .toInt()
                            .coerceIn(0, letters.lastIndex)
                        onSelectLetter(letters[idx])
                    },
                    onDragEnd = onRelease,
                    onDragCancel = onRelease,
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val idx = ((change.position.y / heightPx) * letters.size)
                            .toInt()
                            .coerceIn(0, letters.lastIndex)
                        onSelectLetter(letters[idx])
                    },
                )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            val isActive = letter == activeLetter
            Text(
                text = letter,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
