package org.fossify.phone.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.helpers.KeypadHelper
import org.fossify.phone.R
import org.fossify.phone.compose.theme.expressiveEmptyBadgeShape

enum class SegmentedPosition {
    Single,
    Top,
    Middle,
    Bottom,
}

fun segmentedPositionFor(index: Int, count: Int): SegmentedPosition {
    return when {
        count <= 1 -> SegmentedPosition.Single
        index == 0 -> SegmentedPosition.Top
        index == count - 1 -> SegmentedPosition.Bottom
        else -> SegmentedPosition.Middle
    }
}

fun segmentedItemShape(position: SegmentedPosition): Shape {
    val outer = 24.dp
    val inner = 4.dp
    return when (position) {
        SegmentedPosition.Single -> RoundedCornerShape(outer)
        SegmentedPosition.Top -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner,
        )

        SegmentedPosition.Middle -> RoundedCornerShape(inner)
        SegmentedPosition.Bottom -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer,
        )
    }
}

@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = color,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
            .semantics { heading() },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingState(
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ContainedLoadingIndicator()
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ExpressiveEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(expressiveEmptyBadgeShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(38.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}

@Composable
fun SimPillBadge(
    simId: Int,
    modifier: Modifier = Modifier,
    simColorInt: Int? = null,
) {
    val containerColor = if (simColorInt != null && simColorInt != 0) {
        Color(simColorInt).copy(alpha = 0.2f)
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
    ) {
        Text(
            text = stringResource(R.string.sim_label, simId),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun HighlightedText(
    text: String,
    query: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    t9Match: Boolean = false,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val annotated = buildHighlightedAnnotatedString(
        text = text,
        query = query,
        highlightColor = highlightColor,
        highlightBackground = highlightBg,
        t9Match = t9Match,
    )

    Text(
        text = annotated,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

private fun buildHighlightedAnnotatedString(
    text: String,
    query: String,
    highlightColor: Color,
    highlightBackground: Color,
    t9Match: Boolean,
): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return AnnotatedString(text)

    val directIndex = text.indexOf(trimmed, ignoreCase = true)
    if (directIndex >= 0) {
        return buildAnnotatedString {
            append(text)
            addStyle(
                style = SpanStyle(
                    color = highlightColor,
                    background = highlightBackground,
                    fontWeight = FontWeight.Bold,
                ),
                start = directIndex,
                end = (directIndex + trimmed.length).coerceAtMost(text.length),
            )
        }
    }

    val normalizedText = text.normalizeString()
    val normalizedQuery = trimmed.normalizeString()
    val normIndex = normalizedText.indexOf(normalizedQuery, ignoreCase = true)
    if (normIndex >= 0 && normIndex + normalizedQuery.length <= text.length) {
        return buildAnnotatedString {
            append(text)
            addStyle(
                style = SpanStyle(
                    color = highlightColor,
                    background = highlightBackground,
                    fontWeight = FontWeight.Bold,
                ),
                start = normIndex,
                end = normIndex + normalizedQuery.length,
            )
        }
    }

    if (t9Match) {
        val indexMap = ArrayList<Int>()
        val strippedChars = StringBuilder()
        text.forEachIndexed { idx, c ->
            if (!c.isWhitespace()) {
                strippedChars.append(c)
                indexMap.add(idx)
            }
        }
        val digits = KeypadHelper.convertKeypadLettersToDigits(strippedChars.toString().normalizeString())
        val matchStart = digits.indexOf(trimmed, ignoreCase = true)
        if (matchStart >= 0) {
            val matchEndExclusive = (matchStart + trimmed.length).coerceAtMost(indexMap.size)
            return buildAnnotatedString {
                append(text)
                for (i in matchStart until matchEndExclusive) {
                    val originalIdx = indexMap[i]
                    addStyle(
                        style = SpanStyle(
                            color = highlightColor,
                            background = highlightBackground,
                            fontWeight = FontWeight.Bold,
                        ),
                        start = originalIdx,
                        end = (originalIdx + 1).coerceAtMost(text.length),
                    )
                }
            }
        }
    }

    return AnnotatedString(text)
}
