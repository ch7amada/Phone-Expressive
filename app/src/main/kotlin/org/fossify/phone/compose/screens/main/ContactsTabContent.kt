package org.fossify.phone.compose.screens.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ExpressiveEmptyState
import org.fossify.phone.compose.components.ExpressiveLoadingState

private val IndexRailWidth = 40.dp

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
            // Each sticky header is one list item in front of its contacts.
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
            // Outlives the touch, so the bubble does not go blank while it fades out.
            var bubbleLetter by remember { mutableStateOf("") }

            val showIndexRail = letters.size > 4

            Box(modifier = modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                ) {
                    groups.forEach { group ->
                        stickyHeader(key = "letter_${group.letter}", contentType = "letter") {
                            LetterHeader(letter = group.letter)
                        }
                        items(
                            items = group.contacts,
                            key = { contact -> "contact_${contact.rawId}" },
                            contentType = { "contact" },
                        ) { contact ->
                            ContactListRow(
                                contact = contact,
                                query = state.searchQuery,
                                formatPhoneNumbers = state.formatPhoneNumbers,
                                isSelected = contact.rawId in selectedContactIds,
                                isSelectionMode = selectedContactIds.isNotEmpty(),
                                onClick = { onContactClick(contact) },
                                onLongClick = { onContactLongClick(contact) },
                                onAvatarClick = { onAvatarClick(contact) },
                                onMoreClick = { onMoreClick(contact) },
                                modifier = Modifier.padding(end = if (showIndexRail) IndexRailWidth - 8.dp else 0.dp),
                            )
                        }
                    }
                }

                if (showIndexRail) {
                    AlphabetIndexRail(
                        letters = letters,
                        activeLetter = activeLetter,
                        currentLetterIndex = {
                            letterIndexMap.values
                                .indexOfLast { it <= listState.firstVisibleItemIndex }
                                .coerceAtLeast(0)
                        },
                        onSelectLetter = { letter ->
                            activeLetter = letter
                            bubbleLetter = letter
                            val target = letterIndexMap[letter]
                            if (target != null) {
                                scope.launch { listState.scrollToItem(target) }
                            }
                        },
                        onRelease = { activeLetter = null },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 16.dp, bottom = bottomContentPadding),
                    )
                }

                AnimatedVisibility(
                    visible = activeLetter != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 48.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = bubbleLetter,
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

@Composable
private fun LetterHeader(letter: String) {
    Text(
        text = letter,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .semantics { heading() },
    )
}

/**
 * Tap or drag to jump to a letter. Screen readers see one adjustable control instead of a letter each,
 * next to the letter headings in the list itself.
 */
@Composable
private fun AlphabetIndexRail(
    letters: List<String>,
    activeLetter: String?,
    currentLetterIndex: () -> Int,
    onSelectLetter: (String) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.alphabet_index)
    val currentOnSelectLetter by rememberUpdatedState(onSelectLetter)
    val currentOnRelease by rememberUpdatedState(onRelease)
    var heightPx by remember { mutableIntStateOf(0) }
    val letterStyle = MaterialTheme.typography.labelSmall
    // With nonlinear font scaling, Text scales its line height by the font size instead of converting it from sp.
    val lineHeightPx = with(LocalDensity.current) {
        letterStyle.fontSize.toPx() * (letterStyle.lineHeight.value / letterStyle.fontSize.value)
    }
    // Every letter stays selectable, but only as many are drawn as fit.
    val drawEvery = if (heightPx == 0) 1 else ceil(lineHeightPx * letters.size / heightPx).toInt().coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(IndexRailWidth)
            .onSizeChanged { heightPx = it.height }
            .clearAndSetSemantics {
                val index = currentLetterIndex()
                contentDescription = label
                stateDescription = letters[index]
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = index.toFloat(),
                    range = 0f..letters.lastIndex.toFloat(),
                    steps = letters.size - 2,
                )
                setProgress { target ->
                    currentOnSelectLetter(letters[target.roundToInt().coerceIn(0, letters.lastIndex)])
                    currentOnRelease()
                    true
                }
            }
            .pointerInput(letters) {
                awaitEachGesture {
                    var selectedIndex = -1
                    fun select(change: PointerInputChange) {
                        change.consume()
                        if (size.height <= 0) return
                        val index = (change.position.y / size.height * letters.size)
                            .toInt()
                            .coerceIn(0, letters.lastIndex)
                        if (index != selectedIndex) {
                            selectedIndex = index
                            currentOnSelectLetter(letters[index])
                        }
                    }

                    val start = awaitTapOrVerticalDrag() ?: return@awaitEachGesture
                    try {
                        select(start)
                        if (start.pressed) drag(start.id, ::select)
                    } finally {
                        currentOnRelease()
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEachIndexed { index, letter ->
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (index % drawEvery == 0) {
                    Text(
                        text = letter,
                        style = letterStyle,
                        color = if (letter == activeLetter) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.wrapContentHeight(unbounded = true),
                    )
                }
            }
        }
    }
}

/**
 * Returns the change that ends a tap or starts a vertical drag, or null for anything else. Nothing is consumed
 * before that, so horizontal swipes still reach the pager or the system back gesture.
 */
private suspend fun AwaitPointerEventScope.awaitTapOrVerticalDrag(): PointerInputChange? {
    val down = awaitFirstDown()
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        // A cancelled gesture arrives as an already consumed change.
        if (change == null || change.isConsumed) return null
        val moved = change.position - down.position
        when {
            moved.getDistance() > viewConfiguration.touchSlop -> return change.takeIf { abs(moved.y) >= abs(moved.x) }
            !change.pressed -> return change
        }
    }
}
