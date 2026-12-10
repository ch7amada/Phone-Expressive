package org.fossify.phone.compose.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.fossify.phone.compose.theme.LocalReducedMotion

internal data class SettingsChoice(val value: Int, @StringRes val label: Int)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsChoiceDialog(
    title: String,
    options: List<SettingsChoice>,
    selectedValue: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    trailingContent: (@Composable (Int) -> Unit)? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .semantics { paneTitle = title },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .semantics { heading() },
                )
                val colors = MaterialTheme.colorScheme
                val motion = MaterialTheme.motionScheme
                options.forEachIndexed { index, option ->
                    val selected = option.value == selectedValue
                    val first = index == 0
                    val last = index == options.lastIndex
                    val topCorner by animateDpAsState(
                        targetValue = if (selected) 16.dp else if (first) 20.dp else 6.dp,
                        animationSpec = if (reducedMotion) snap() else motion.fastSpatialSpec(),
                        label = "Choice top corner",
                    )
                    val bottomCorner by animateDpAsState(
                        targetValue = if (selected) 16.dp else if (last) 20.dp else 6.dp,
                        animationSpec = if (reducedMotion) snap() else motion.fastSpatialSpec(),
                        label = "Choice bottom corner",
                    )
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
                        animationSpec = if (reducedMotion) snap() else motion.fastEffectsSpec(),
                        label = "Choice color",
                    )
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = topCorner.coerceAtLeast(0.dp),
                            topEnd = topCorner.coerceAtLeast(0.dp),
                            bottomStart = bottomCorner.coerceAtLeast(0.dp),
                            bottomEnd = bottomCorner.coerceAtLeast(0.dp),
                        ),
                        color = containerColor,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .selectable(selected = selected, role = Role.RadioButton) {
                                    onDismiss()
                                    onSelect(option.value)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Text(
                                text = stringResource(option.label),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            trailingContent?.invoke(option.value)
                        }
                    }
                }
            }
        }
    }
}
