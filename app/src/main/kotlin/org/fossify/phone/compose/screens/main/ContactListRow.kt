package org.fossify.phone.compose.screens.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.HighlightedText

private val AvatarSize = 44.dp
private val AvatarTouchSize = 48.dp

/** The plain contact row shared by the Contacts tab and the Favorites list. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ContactListRow(
    contact: Contact,
    query: String,
    formatPhoneNumbers: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectionActions: @Composable RowScope.() -> Unit = {},
) {
    val shape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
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
            MaterialTheme.colorScheme.surface
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectableAvatar(
                name = contact.getNameToDisplay(),
                photoUri = contact.photoUri,
                isSelected = isSelected,
                onClick = if (isSelectionMode) null else onAvatarClick,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                HighlightedText(
                    text = contact.getNameToDisplay(),
                    query = query,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val number = remember(contact, formatPhoneNumbers) {
                    val primaryNumber = contact.getPrimaryNumber()
                    if (formatPhoneNumbers) primaryNumber?.formatPhoneNumber() else primaryNumber
                }
                if (!number.isNullOrBlank()) {
                    Text(
                        text = number,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isSelectionMode) {
                selectionActions()
            } else {
                IconButton(onClick = onMoreClick) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A 44dp avatar in a 48dp touch target. Without [onClick] it is decorative and taps go to the row. */
@Composable
internal fun SelectableAvatar(
    name: String,
    photoUri: String?,
    isSelected: Boolean,
    onClick: (() -> Unit)?,
) {
    val label = stringResource(R.string.view_contact_details)
    val clickModifier = if (onClick != null && !isSelected) {
        Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .size(AvatarTouchSize)
            .clip(CircleShape)
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            SelectionCheck(size = AvatarSize, iconSize = 24.dp)
        } else {
            ContactAvatar(
                name = name,
                photoUri = photoUri,
                // The row already reads the name, so the initials would only repeat it.
                modifier = Modifier.clearAndSetSemantics {},
                size = AvatarSize,
            )
        }
    }
}

@Composable
internal fun SelectionCheck(
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
