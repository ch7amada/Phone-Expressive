package org.fossify.phone.compose.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bumptech.glide.Glide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ContactAvatar(
    name: String,
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    contentDescriptionText: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(64) }

    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photoUri, key2 = sizePx) {
        value = if (photoUri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val bitmap: Bitmap = Glide.with(context.applicationContext)
                        .asBitmap()
                        .load(photoUri)
                        .centerCrop()
                        .submit(sizePx, sizePx)
                        .get()
                    bitmap.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val (containerColor, contentColor) = avatarTonalColors(name)
    val initials = extractContactInitials(name)

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            role = Role.Button,
            onClickLabel = contentDescriptionText,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor)
            .then(clickableModifier)
            .semantics {
                if (contentDescriptionText != null) {
                    contentDescription = contentDescriptionText
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val loaded = imageBitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (initials.isNotEmpty()) {
            // Keep the monogram inside the avatar while the adjacent name scales with text settings.
            val fontSize = with(LocalDensity.current) {
                val ratio = if (initials.length == 1) 0.42f else 0.36f
                (size * ratio).coerceAtMost(38.dp).toSp()
            }
            Text(
                text = initials,
                color = contentColor,
                style = MaterialTheme.typography.titleMedium,
                fontSize = fontSize,
                lineHeight = fontSize * 1.2f,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}

@Composable
private fun avatarTonalColors(seedText: String): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val buckets = listOf(
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.secondaryContainer to scheme.onSecondaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
    )
    val index = Math.floorMod(seedText.hashCode(), buckets.size)
    return buckets[index]
}

internal fun extractContactInitials(raw: String): String {
    val cleaned = raw.trim()
    if (cleaned.isEmpty()) return ""
    val parts = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val lettersOnly = parts.mapNotNull { part ->
        part.firstOrNull { it.isLetter() }?.uppercaseChar()
    }
    return when {
        lettersOnly.size >= 2 -> "${lettersOnly.first()}${lettersOnly.last()}"
        lettersOnly.size == 1 -> lettersOnly.first().toString()
        else -> ""
    }
}
