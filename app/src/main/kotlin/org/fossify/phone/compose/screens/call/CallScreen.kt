package org.fossify.phone.compose.screens.call

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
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
import org.fossify.phone.extensions.toDisplayPhoneNumber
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val compact = maxHeight < 560.dp || LocalDensity.current.fontScale >= 1.3f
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
                    Spacer(modifier = Modifier.height(if (compact) 8.dp else 24.dp))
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
                            .height(if (compact) 48.dp else 64.dp),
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
    val phoneColors = LocalPhoneColors.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        AnimatedVisibility(visible = showAvatar) {
            RingingCallerAvatar(
                callerName = state.callerName,
                avatarUri = state.avatarUri,
                isRinging = state.isRinging,
            )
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
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            if (state.simId != null) {
                SimPillBadge(simId = state.simId, simColorInt = state.simColor)
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 4.dp else 12.dp))

        Text(
            text = state.callerName.isolateIfPhoneNumber().ifBlank { stringResource(R.string.unknown_caller) },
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
            // The number may be followed by a translated label, which has to stay outside the isolate.
            val number = state.callerNumber.substringBefore(" • ")
            val label = state.callerNumber.removePrefix(number)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = number.toDisplayPhoneNumber(format = false) + label,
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
private fun RingingCallerAvatar(
    callerName: String,
    avatarUri: String?,
    isRinging: Boolean,
) {
    val reducedMotion = LocalReducedMotion.current
    val haloScale = if (isRinging && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "RingingHalo")
        val animatedScale by transition.animateFloat(
            initialValue = 0.98f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "HaloScale",
        )
        animatedScale
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .padding(bottom = 24.dp)
            .size(152.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isRinging) {
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .scale(haloScale)
                    .clip(expressiveCallBackdropShape())
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
            )
        }
        ContactAvatar(
            name = callerName,
            photoUri = avatarUri,
            size = 114.dp,
            shape = CircleShape,
        )
    }
}

/** Callers without a contact use their number as the name. Names containing any letter are left alone. */
private fun String.isolateIfPhoneNumber(): String {
    val isPhoneNumber = any { it.isDigit() } && all { it.isDigit() || it.isWhitespace() || it in "+*#()-./,;" }
    return if (isPhoneNumber) toDisplayPhoneNumber(format = false) else this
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
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = null,
                tint = phoneColors.onHoldContent,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(phoneColors.onHoldContainer)
                    .padding(4.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = callerName.isolateIfPhoneNumber().ifBlank { stringResource(R.string.unknown_caller) },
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapCalls,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.call_swap))
            }
        }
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
            .padding(vertical = 24.dp),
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
                .height(64.dp),
        ) {
            Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.decline),
                style = MaterialTheme.typography.titleMedium,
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
                .height(64.dp),
        ) {
            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.accept),
                style = MaterialTheme.typography.titleMedium,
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
    val paddingPx = with(density) { 12.dp.toPx() }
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
            modifier = Modifier.padding(bottom = 16.dp),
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
                    .padding(horizontal = 12.dp),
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
                            imageVector = if (effectiveRatio < -0.2f) {
                                Icons.Rounded.CallEnd
                            } else {
                                Icons.Rounded.PhoneInTalk
                            },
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
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 8.dp else 12.dp,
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

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
                InCallKeypadRows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { spec ->
                            ExpressiveDialKey(
                                spec = spec,
                                hasRussianLocale = false,
                                dialpadVibration = true,
                                onPressDown = { onKeyPress(spec.digit) },
                                onRelease = {},
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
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
