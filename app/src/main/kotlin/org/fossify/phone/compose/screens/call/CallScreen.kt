package org.fossify.phone.compose.screens.call

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.SimPillBadge
import org.fossify.phone.compose.screens.dialpad.DialpadKeySpec
import org.fossify.phone.compose.screens.dialpad.ExpressiveDialKey
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.compose.theme.LocalReducedMotion
import org.fossify.phone.compose.theme.expressiveCallBackdropShape
import org.fossify.phone.models.AudioRoute
import kotlin.math.abs
import kotlin.math.roundToInt

data class CallUiState(
    val callerName: String = "",
    val callerNumber: String = "",
    val avatarUri: String? = null,
    val statusText: String = "",
    val isRinging: Boolean = false,
    val isCallEnded: Boolean = false,
    val isOnHold: Boolean = false,
    val isMicrophoneMuted: Boolean = false,
    val audioRoute: AudioRoute = AudioRoute.EARPIECE,
    val hasBluetoothRoute: Boolean = false,
    val isDialpadVisible: Boolean = false,
    val dtmfInput: String = "",
    val hasSecondCallOnHold: Boolean = false,
    val onHoldCallerName: String = "",
    val isSingleCallActionsEnabled: Boolean = false,
    val isTwoCallActionsEnabled: Boolean = false,
    val canManageConference: Boolean = false,
    val simId: Int? = null,
    val simColor: Int? = null,
    val disableSwipeToAnswer: Boolean = false,
)

private val InCallKeypadRows = listOf(
    listOf(DialpadKeySpec('1'), DialpadKeySpec('2', "ABC"), DialpadKeySpec('3', "DEF")),
    listOf(DialpadKeySpec('4', "GHI"), DialpadKeySpec('5', "JKL"), DialpadKeySpec('6', "MNO")),
    listOf(DialpadKeySpec('7', "PQRS"), DialpadKeySpec('8', "TUV"), DialpadKeySpec('9', "WXYZ")),
    listOf(
        DialpadKeySpec('*', longPressCapable = false, contentDescRes = R.string.asterisk),
        DialpadKeySpec('0', "+"),
        DialpadKeySpec('#', longPressCapable = false, contentDescRes = R.string.hashtag),
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CallScreen(
    state: CallUiState,
    onAcceptCall: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleAudioRoute: () -> Unit,
    onToggleDialpad: () -> Unit,
    onToggleHold: () -> Unit,
    onAddCall: () -> Unit,
    onSwapCalls: () -> Unit,
    onMergeCalls: () -> Unit,
    onManageConference: () -> Unit,
    onKeypadChar: (Char) -> Unit,
    onKeypadBackspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val phoneColors = LocalPhoneColors.current
    val reducedMotion = LocalReducedMotion.current

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val compact = maxHeight < 560.dp || LocalDensity.current.fontScale >= 1.5f
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (compact) 16.dp else 24.dp,
                    vertical = if (compact) 8.dp else 16.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(visible = state.hasSecondCallOnHold) {
                        OnHoldBanner(
                            callerName = state.onHoldCallerName,
                            enabled = state.isTwoCallActionsEnabled && !state.isCallEnded,
                            onSwap = onSwapCalls,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }

                    Spacer(modifier = Modifier.weight(0.45f))

                    CallerIdentityHero(
                        state = state,
                        showAvatar = !state.isDialpadVisible && !compact,
                        compact = compact,
                    )

                    Spacer(modifier = Modifier.weight(0.55f))

                    if (!state.isRinging) {
                        AnimatedContent(
                            targetState = state.isDialpadVisible to state.hasSecondCallOnHold,
                            label = "CallControlsTransition",
                            modifier = Modifier.fillMaxWidth(),
                        ) { (showKeypad, twoCalls) ->
                            if (showKeypad) {
                                InCallKeypadPanel(
                                    dtmfInput = state.dtmfInput,
                                    onKeyPress = onKeypadChar,
                                    onBackspace = onKeypadBackspace,
                                    onHide = onToggleDialpad,
                                    compact = compact,
                                )
                            } else {
                                OngoingCallControlsGrid(
                                    state = state,
                                    twoCalls = twoCalls,
                                    onToggleMute = onToggleMute,
                                    onToggleAudioRoute = onToggleAudioRoute,
                                    onToggleDialpad = onToggleDialpad,
                                    onToggleHold = onToggleHold,
                                    onAddCall = onAddCall,
                                    onSwapCalls = onSwapCalls,
                                    onMergeCalls = onMergeCalls,
                                    onManageConference = onManageConference,
                                )
                            }
                        }
                    }
                }
            }

            if (state.isRinging) {
                if (state.disableSwipeToAnswer) {
                    IncomingCallButtonsRow(onDecline = onEndCall, onAccept = onAcceptCall)
                } else {
                    IncomingCallSwipeControl(onDecline = onEndCall, onAccept = onAcceptCall)
                }
            }

            AnimatedVisibility(
                visible = !state.isRinging,
                enter = if (reducedMotion) fadeIn() else fadeIn() + slideInVertically { it / 2 },
                exit = if (reducedMotion) fadeOut() else fadeOut() + slideOutVertically { it / 2 },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(if (compact) 8.dp else 22.dp))
                    Button(
                        onClick = onEndCall,
                        enabled = !state.isCallEnded,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = phoneColors.declineCallContainer,
                            contentColor = phoneColors.onDeclineCallContainer,
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .width(156.dp)
                            .height(if (compact) 52.dp else 66.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = stringResource(R.string.end_call),
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    if (!compact) Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun CallerIdentityHero(
    state: CallUiState,
    showAvatar: Boolean,
    compact: Boolean,
) {
    val reducedMotion = LocalReducedMotion.current
    val phoneColors = LocalPhoneColors.current

    val haloScale: Float
    val haloRotation: Float
    if (showAvatar && state.isRinging && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "RingingHalo")
        val animatedScale by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "HaloScale",
        )
        val animatedRotation by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "HaloRotation",
        )
        haloScale = animatedScale
        haloRotation = animatedRotation
    } else {
        haloScale = 1f
        haloRotation = 0f
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        AnimatedVisibility(visible = showAvatar) {
            Box(
                modifier = Modifier
                    .padding(bottom = 20.dp)
                    .size(152.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(haloScale)
                        .rotate(haloRotation)
                        .clip(expressiveCallBackdropShape())
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                )
                ContactAvatar(
                    name = state.callerName,
                    photoUri = state.avatarUri,
                    size = 114.dp,
                    shape = CircleShape,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.statusText.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = if (state.isOnHold) {
                        phoneColors.onHoldContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ) {
                    Text(
                        text = if (state.isOnHold) {
                            "${state.statusText} • ${stringResource(R.string.call_on_hold)}"
                        } else {
                            state.statusText
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.isOnHold) {
                            phoneColors.onHoldContent
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            if (state.simId != null) {
                SimPillBadge(simId = state.simId, simColorInt = state.simColor)
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 4.dp else 12.dp))

        Text(
            text = state.callerName.ifBlank { stringResource(R.string.unknown_caller) },
            style = when {
                compact -> MaterialTheme.typography.titleLarge
                showAvatar -> MaterialTheme.typography.displaySmall
                else -> MaterialTheme.typography.headlineMedium
            },
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (state.callerNumber.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.callerNumber,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OnHoldBanner(
    callerName: String,
    enabled: Boolean,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val phoneColors = LocalPhoneColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = null,
                tint = phoneColors.onHoldContent,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(phoneColors.onHoldContainer)
                    .padding(5.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = callerName.ifBlank { stringResource(R.string.unknown_caller) },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.call_on_hold),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(
                onClick = onSwap,
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapCalls,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.call_swap))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OngoingCallControlsGrid(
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
) {
    val audioIcon = when (state.audioRoute) {
        AudioRoute.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
        AudioRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
        AudioRoute.WIRED_HEADSET -> Icons.Rounded.Headset
        AudioRoute.EARPIECE, AudioRoute.WIRED_OR_EARPIECE -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    val audioActive = state.audioRoute != AudioRoute.EARPIECE && state.audioRoute != AudioRoute.WIRED_HEADSET
    val audioLabel = if (state.hasBluetoothRoute) {
        stringResource(state.audioRoute.stringRes)
    } else {
        stringResource(R.string.audio_route_speaker)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                CallToggleActionTile(
                    icon = if (state.isMicrophoneMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    label = stringResource(
                        if (state.isMicrophoneMuted) R.string.turn_microphone_on else R.string.turn_microphone_off,
                    ),
                    shortLabel = if (state.isMicrophoneMuted) "Muted" else "Mute",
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
                    icon = audioIcon,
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                if (twoCalls) {
                    CallActionTile(
                        icon = Icons.Rounded.SwapCalls,
                        label = stringResource(R.string.call_swap),
                        enabled = state.isTwoCallActionsEnabled && !state.isCallEnded,
                        onClick = onSwapCalls,
                        modifier = Modifier.weight(1f),
                    )
                    CallActionTile(
                        icon = Icons.AutoMirrored.Rounded.CallMerge,
                        label = stringResource(R.string.call_merge),
                        enabled = state.isTwoCallActionsEnabled && !state.isCallEnded,
                        onClick = onMergeCalls,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    CallActionTile(
                        icon = Icons.Rounded.AddIcCall,
                        label = stringResource(R.string.call_add),
                        enabled = state.isSingleCallActionsEnabled && !state.isCallEnded,
                        onClick = onAddCall,
                        modifier = Modifier.weight(1f),
                    )
                    CallToggleActionTile(
                        icon = if (state.isOnHold) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        label = stringResource(if (state.isOnHold) R.string.resume_call else R.string.hold_call),
                        shortLabel = stringResource(if (state.isOnHold) R.string.resume_call else R.string.hold_call),
                        checked = state.isOnHold,
                        enabled = state.isSingleCallActionsEnabled && !state.isCallEnded,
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
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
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
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilledTonalIconToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            shapes = IconButtonDefaults.toggleableShapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(16.dp),
                checkedShape = RoundedCornerShape(18.dp),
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
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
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
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            shapes = IconButtonDefaults.shapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(16.dp),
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
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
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

@Composable
private fun IncomingCallButtonsRow(
    onDecline: () -> Unit,
    onAccept: () -> Unit,
) {
    val phoneColors = LocalPhoneColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(
            onClick = onDecline,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = phoneColors.declineCallContainer,
                contentColor = phoneColors.onDeclineCallContainer,
            ),
            modifier = Modifier
                .weight(1f)
                .height(68.dp),
        ) {
            Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.decline),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }

        Button(
            onClick = onAccept,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = phoneColors.acceptCallContainer,
                contentColor = phoneColors.onAcceptCallContainer,
            ),
            modifier = Modifier
                .weight(1f)
                .height(68.dp),
        ) {
            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.accept),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IncomingCallSwipeControl(
    onDecline: () -> Unit,
    onAccept: () -> Unit,
) {
    val phoneColors = LocalPhoneColors.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val motionSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    var trackWidthPx by remember { mutableIntStateOf(0) }
    val thumbSizeDp = 64.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val paddingPx = with(density) { 10.dp.toPx() }
    val maxOffset = ((trackWidthPx - thumbSizePx) / 2f - paddingPx).coerceAtLeast(1f)

    val offsetX = remember { Animatable(0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.swipe_to_answer_or_decline),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .onSizeChanged { trackWidthPx = it.width },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Tap-accessible Decline target on start
                IconButton(
                    onClick = onDecline,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(phoneColors.declineCallContainer.copy(alpha = 0.22f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = stringResource(R.string.decline_call),
                        tint = phoneColors.declineCallContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }

                // Tap-accessible Accept target on end
                IconButton(
                    onClick = onAccept,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(phoneColors.acceptCallContainer.copy(alpha = 0.22f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = stringResource(R.string.accept_call),
                        tint = phoneColors.acceptCallContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }

                // Draggable center expressive pill handle
                val dragRatio = (offsetX.value / maxOffset).coerceIn(-1f, 1f)
                val effectiveRatio = if (isRtl) -dragRatio else dragRatio
                val handleColor = when {
                    effectiveRatio > 0.2f -> phoneColors.acceptCallContainer
                    effectiveRatio < -0.2f -> phoneColors.declineCallContainer
                    else -> MaterialTheme.colorScheme.primary
                }
                val handleIconTint = when {
                    effectiveRatio > 0.2f -> phoneColors.onAcceptCallContainer
                    effectiveRatio < -0.2f -> phoneColors.onDeclineCallContainer
                    else -> MaterialTheme.colorScheme.onPrimary
                }

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                        .size(thumbSizeDp)
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                scope.launch {
                                    offsetX.snapTo((offsetX.value + delta).coerceIn(-maxOffset, maxOffset))
                                }
                            },
                            onDragStopped = {
                                val normalized = if (isRtl) -offsetX.value else offsetX.value
                                val threshold = maxOffset * 0.72f
                                when {
                                    normalized >= threshold -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAccept()
                                    }

                                    normalized <= -threshold -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDecline()
                                    }

                                    else -> {
                                        if (abs(offsetX.value) > 0f) {
                                            scope.launch {
                                                offsetX.animateTo(0f, animationSpec = motionSpec)
                                            }
                                        }
                                    }
                                }
                            },
                        ),
                    shape = CircleShape,
                    color = handleColor,
                    shadowElevation = 4.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (effectiveRatio < -0.2f) Icons.Rounded.CallEnd else Icons.Rounded.PhoneInTalk,
                            contentDescription = null,
                            tint = handleIconTint,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallKeypadPanel(
    dtmfInput: String,
    onKeyPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onHide: () -> Unit,
    compact: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 14.dp,
                    vertical = if (compact) 6.dp else 12.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onHide) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.hide_dialpad),
                    )
                }
                Text(
                    text = dtmfInput,
                    style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 1.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (dtmfInput.isNotEmpty()) {
                    IconButton(onClick = onBackspace) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = stringResource(R.string.clear_input),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
                InCallKeypadRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { spec ->
                            ExpressiveDialKey(
                                spec = spec,
                                hasRussianLocale = false,
                                dialpadVibration = true,
                                onPressDown = { onKeyPress(spec.digit) },
                                onRelease = {},
                                modifier = Modifier.weight(1f),
                                onLongPress = if (spec.digit == '0') {
                                    { onKeyPress('+') }
                                } else {
                                    null
                                },
                                compact = compact,
                            )
                        }
                    }
                }
            }
        }
    }
}
