package org.fossify.phone.compose.screens.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.phone.R
import org.fossify.phone.models.AudioRoute

@Composable
internal fun OngoingCallControlsGrid(
    state: CallUiState,
    twoCalls: Boolean,
    onToggleMute: () -> Unit,
    onToggleAudioRoute: () -> Unit,
    onToggleDialpad: () -> Unit,
    onToggleHold: () -> Unit,
    onAddCall: () -> Unit,
    onSwapCalls: () -> Unit,
    onMergeCalls: () -> Unit,
    onManageConference: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CallControlsPrimaryRow(
            state = state,
            onToggleMute = onToggleMute,
            onToggleDialpad = onToggleDialpad,
            onToggleAudioRoute = onToggleAudioRoute,
        )
        CallControlsSecondaryRow(
            state = state,
            twoCalls = twoCalls,
            onToggleHold = onToggleHold,
            onAddCall = onAddCall,
            onSwapCalls = onSwapCalls,
            onMergeCalls = onMergeCalls,
            onManageConference = onManageConference,
        )
    }
}

private fun AudioRoute.iconVector(): ImageVector = when (this) {
    AudioRoute.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
    AudioRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
    AudioRoute.WIRED_HEADSET -> Icons.Rounded.Headset
    AudioRoute.EARPIECE, AudioRoute.WIRED_OR_EARPIECE -> Icons.AutoMirrored.Rounded.VolumeUp
}

@Composable
private fun CallControlsPrimaryRow(
    state: CallUiState,
    onToggleMute: () -> Unit,
    onToggleDialpad: () -> Unit,
    onToggleAudioRoute: () -> Unit,
) {
    val audioActive = state.audioRoute != AudioRoute.EARPIECE && state.audioRoute != AudioRoute.WIRED_HEADSET
    val audioLabel = if (state.hasBluetoothRoute) {
        stringResource(state.audioRoute.stringRes)
    } else {
        stringResource(R.string.audio_route_speaker)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        CallToggleActionTile(
            icon = if (state.isMicrophoneMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
            label = stringResource(
                if (state.isMicrophoneMuted) R.string.turn_microphone_on else R.string.turn_microphone_off,
            ),
            shortLabel = stringResource(if (state.isMicrophoneMuted) R.string.muted else R.string.mute),
            checked = state.isMicrophoneMuted,
            enabled = !state.isCallEnded,
            onCheckedChange = { onToggleMute() },
            modifier = Modifier.weight(1f),
        )
        CallToggleActionTile(
            icon = Icons.Rounded.Dialpad,
            label = stringResource(R.string.show_dialpad),
            shortLabel = stringResource(R.string.dialpad),
            checked = state.isDialpadVisible,
            enabled = !state.isCallEnded,
            onCheckedChange = { onToggleDialpad() },
            modifier = Modifier.weight(1f),
        )
        CallToggleActionTile(
            icon = state.audioRoute.iconVector(),
            label = if (state.hasBluetoothRoute) {
                stringResource(R.string.choose_audio_route)
            } else {
                stringResource(if (audioActive) R.string.turn_speaker_off else R.string.turn_speaker_on)
            },
            shortLabel = audioLabel,
            checked = audioActive,
            enabled = !state.isCallEnded,
            onCheckedChange = { onToggleAudioRoute() },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CallControlsSecondaryRow(
    state: CallUiState,
    twoCalls: Boolean,
    onToggleHold: () -> Unit,
    onAddCall: () -> Unit,
    onSwapCalls: () -> Unit,
    onMergeCalls: () -> Unit,
    onManageConference: () -> Unit,
) {
    val twoCallEnabled = state.isTwoCallActionsEnabled && !state.isCallEnded
    val singleCallEnabled = state.isSingleCallActionsEnabled && !state.isCallEnded

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        if (!state.canManageConference) {
            Spacer(modifier = Modifier.weight(0.5f))
        }
        if (twoCalls) {
            CallActionTile(
                icon = Icons.Rounded.SwapCalls,
                label = stringResource(R.string.call_swap),
                enabled = twoCallEnabled,
                onClick = onSwapCalls,
                modifier = Modifier.weight(1f),
            )
            CallActionTile(
                icon = Icons.AutoMirrored.Rounded.CallMerge,
                label = stringResource(R.string.call_merge),
                enabled = twoCallEnabled,
                onClick = onMergeCalls,
                modifier = Modifier.weight(1f),
            )
        } else {
            val holdLabel = stringResource(if (state.isOnHold) R.string.resume_call else R.string.hold_call)
            CallActionTile(
                icon = Icons.Rounded.AddIcCall,
                label = stringResource(R.string.call_add),
                enabled = singleCallEnabled,
                onClick = onAddCall,
                modifier = Modifier.weight(1f),
            )
            CallToggleActionTile(
                icon = if (state.isOnHold) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = holdLabel,
                shortLabel = holdLabel,
                checked = state.isOnHold,
                enabled = singleCallEnabled,
                onCheckedChange = { onToggleHold() },
                modifier = Modifier.weight(1f),
            )
        }

        if (state.canManageConference) {
            CallActionTile(
                icon = Icons.Rounded.Groups,
                label = stringResource(R.string.conference),
                enabled = !state.isCallEnded,
                onClick = onManageConference,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(0.5f))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CallToggleActionTile(
    icon: ImageVector,
    label: String,
    shortLabel: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilledTonalIconToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            shapes = IconButtonDefaults.toggleableShapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(12.dp),
                checkedShape = RoundedCornerShape(16.dp),
            ),
            colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier
                .size(64.dp)
                .semantics { contentDescription = label },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CallActionTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            shapes = IconButtonDefaults.shapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(12.dp),
            ),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
                .size(64.dp)
                .semantics { contentDescription = label },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
