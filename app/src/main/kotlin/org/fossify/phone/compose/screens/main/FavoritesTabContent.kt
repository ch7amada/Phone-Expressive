package org.fossify.phone.compose.screens.main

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.ExpressiveEmptyState
import org.fossify.phone.compose.components.ExpressiveLoadingState
import org.fossify.phone.compose.components.HighlightedText
import org.fossify.phone.compose.components.segmentedItemShape
import org.fossify.phone.compose.components.segmentedPositionFor
import org.fossify.phone.compose.theme.expressiveAvatarShape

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
                    top = 12.dp,
                    bottom = bottomContentPadding + 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(filtered, key = { _, contact -> "fav_grid_${contact.rawId}" }) { index, contact ->
                    FavoriteGridCard(
                        contact = contact,
                        query = state.searchQuery,
                        isSelected = contact.rawId in selectedContactIds,
                        isSelectionMode = selectedContactIds.isNotEmpty(),
                        canReorder = state.isCustomFavoritesOrder && state.searchQuery.isBlank() && selectedContactIds.isNotEmpty(),
                        canMoveUp = index > 0,
                        canMoveDown = index < filtered.lastIndex,
                        onMoveUp = { onMoveFavorite(index, index - 1) },
                        onMoveDown = { onMoveFavorite(index, index + 1) },
                        onClick = { onContactClick(contact) },
                        onLongClick = { onContactLongClick(contact) },
                    )
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = bottomContentPadding + 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(filtered, key = { _, contact -> "fav_list_${contact.rawId}" }) { index, contact ->
                    FavoriteListRow(
                        contact = contact,
                        query = state.searchQuery,
                        isSelected = contact.rawId in selectedContactIds,
                        isSelectionMode = selectedContactIds.isNotEmpty(),
                        shape = segmentedItemShape(segmentedPositionFor(index, filtered.size)),
                        canReorder = state.isCustomFavoritesOrder && state.searchQuery.isBlank() && selectedContactIds.isNotEmpty(),
                        canMoveUp = index > 0,
                        canMoveDown = index < filtered.lastIndex,
                        onMoveUp = { onMoveFavorite(index, index - 1) },
                        onMoveDown = { onMoveFavorite(index, index + 1) },
                        onClick = { onContactClick(contact) },
                        onLongClick = { onContactLongClick(contact) },
                        onAvatarClick = { onAvatarClick(contact) },
                        onMoreClick = { onMoreClick(contact) },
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
    isSelectionMode: Boolean,
    canReorder: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val cardShape = RoundedCornerShape(24.dp)
    val avatarShape = expressiveAvatarShape(contact.contactId)
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .semantics { selected = isSelected }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        shape = cardShape,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                ContactAvatar(
                    name = contact.getNameToDisplay(),
                    photoUri = contact.photoUri,
                    size = 64.dp,
                    shape = avatarShape,
                )
                if (isSelected) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            HighlightedText(
                text = contact.getNameToDisplay(),
                query = query,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            if (canReorder && isSelectionMode) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteListRow(
    contact: Contact,
    query: String,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    canReorder: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                    shape = expressiveAvatarShape(contact.contactId),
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

            if (canReorder) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else if (!isSelectionMode) {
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
