package org.fossify.phone.compose.screens.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.ExpressiveEmptyState
import org.fossify.phone.compose.components.ExpressiveLoadingState
import org.fossify.phone.compose.components.HighlightedText

@Composable
fun FavoritesTabContent(
    state: MainUiState,
    selectedContactIds: Set<Int>,
    onContactClick: (Contact) -> Unit,
    onContactLongClick: (Contact) -> Unit,
    onAvatarClick: (Contact) -> Unit,
    onMoreClick: (Contact) -> Unit,
    onMoveFavorite: (fromIndex: Int, toIndex: Int) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val filtered = remember(state.favorites, state.searchQuery) {
        filterFavorites(state.favorites, state.searchQuery)
    }
    val canReorder = state.isCustomFavoritesOrder && state.searchQuery.isBlank() && selectedContactIds.isNotEmpty()

    when {
        !state.hasContactsPermission -> {
            ExpressiveEmptyState(
                icon = Icons.Rounded.StarOutline,
                title = stringResource(R.string.could_not_access_contacts),
                actionLabel = stringResource(R.string.request_access),
                onAction = onRequestPermission,
                modifier = modifier.padding(bottom = bottomContentPadding),
            )
        }

        state.isLoadingContacts && state.favorites.isEmpty() -> {
            ExpressiveLoadingState(modifier = modifier.padding(bottom = bottomContentPadding))
        }

        filtered.isEmpty() -> {
            ExpressiveEmptyState(
                icon = Icons.Rounded.StarOutline,
                title = if (state.searchQuery.isNotBlank()) {
                    stringResource(R.string.no_items_found)
                } else {
                    stringResource(R.string.no_contacts_found)
                },
                modifier = modifier.padding(bottom = bottomContentPadding),
            )
        }

        state.favoritesViewType == VIEW_TYPE_GRID -> {
            val columns = state.favoritesColumnCount.coerceIn(1, 5)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(filtered, key = { _, contact -> "fav_grid_${contact.rawId}" }) { index, contact ->
                    FavoriteGridCard(
                        contact = contact,
                        query = state.searchQuery,
                        isSelected = contact.rawId in selectedContactIds,
                        onClick = { onContactClick(contact) },
                        onLongClick = { onContactLongClick(contact) },
                        reorderActions = {
                            if (canReorder) {
                                // Wraps in narrow tiles, where two 48dp buttons do not fit side by side.
                                FlowRow(horizontalArrangement = Arrangement.Center) {
                                    ReorderButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        label = stringResource(R.string.move_earlier),
                                        enabled = index > 0,
                                        onClick = { onMoveFavorite(index, index - 1) },
                                    )
                                    ReorderButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        label = stringResource(R.string.move_later),
                                        enabled = index < filtered.lastIndex,
                                        onClick = { onMoveFavorite(index, index + 1) },
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
            ) {
                itemsIndexed(filtered, key = { _, contact -> "fav_list_${contact.rawId}" }) { index, contact ->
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
                        selectionActions = {
                            if (canReorder) {
                                ReorderButton(
                                    icon = Icons.Rounded.ArrowUpward,
                                    label = stringResource(R.string.move_earlier),
                                    enabled = index > 0,
                                    onClick = { onMoveFavorite(index, index - 1) },
                                )
                                ReorderButton(
                                    icon = Icons.Rounded.ArrowDownward,
                                    label = stringResource(R.string.move_later),
                                    enabled = index < filtered.lastIndex,
                                    onClick = { onMoveFavorite(index, index + 1) },
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteGridCard(
    contact: Contact,
    query: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    reorderActions: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val nameStyle = MaterialTheme.typography.titleSmall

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
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Five columns on a small phone leave less room than the full avatar needs.
            BoxWithConstraints(contentAlignment = Alignment.Center) {
                ContactAvatar(
                    name = contact.getNameToDisplay(),
                    photoUri = contact.photoUri,
                    size = minOf(maxWidth, 72.dp),
                    shape = shape,
                )
                if (isSelected) {
                    SelectionCheck(
                        size = 24.dp,
                        iconSize = 16.dp,
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Reserves two lines, so tiles in a row keep the same height. Text has to measure this itself:
                // with nonlinear font scaling, line heights converted from sp come out too small.
                Text(
                    text = "",
                    style = nameStyle,
                    minLines = 2,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                HighlightedText(
                    text = contact.getNameToDisplay(),
                    query = query,
                    style = nameStyle.copy(textAlign = TextAlign.Center),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            reorderActions()
        }
    }
}

@Composable
private fun ReorderButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(imageVector = icon, contentDescription = label)
    }
}
