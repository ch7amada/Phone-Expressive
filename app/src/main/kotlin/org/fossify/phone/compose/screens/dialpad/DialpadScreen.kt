package org.fossify.phone.compose.screens.dialpad

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.HighlightedText
import org.fossify.phone.compose.components.segmentedItemShape
import org.fossify.phone.compose.components.segmentedPositionFor
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.compose.theme.LocalReducedMotion

data class DialpadKeySpec(
    val digit: Char,
    val letters: String = "",
    val russianLetters: String = "",
    val longPressCapable: Boolean = true,
    val contentDescRes: Int? = null,
)

private val DialpadRows: List<List<DialpadKeySpec>> = listOf(
    listOf(
        DialpadKeySpec('1', "∞", ""),
        DialpadKeySpec('2', "ABC", "АБВГ"),
        DialpadKeySpec('3', "DEF", "ДЕЁЖЗ"),
    ),
    listOf(
        DialpadKeySpec('4', "GHI", "ИЙКЛ"),
        DialpadKeySpec('5', "JKL", "МНОП"),
        DialpadKeySpec('6', "MNO", "РСТУ"),
    ),
    listOf(
        DialpadKeySpec('7', "PQRS", "ФХЦЧ"),
        DialpadKeySpec('8', "TUV", "ШЩЪЫ"),
        DialpadKeySpec('9', "WXYZ", "ЬЭЮЯ"),
    ),
    listOf(
        DialpadKeySpec('*', "", "", longPressCapable = false, contentDescRes = R.string.asterisk),
        DialpadKeySpec('0', "+", ""),
        DialpadKeySpec('#', "", "", longPressCapable = false, contentDescRes = R.string.hashtag),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialpadScreen(
    input: String,
    matchedContacts: List<Contact>,
    hideDialpadNumbers: Boolean,
    hasRussianLocale: Boolean,
    dialpadVibration: Boolean,
    areMultipleSimsAvailable: Boolean,
    onNavigateBack: () -> Unit,
    onKeyPressDown: (Char) -> Unit,
    onKeyRelease: (Char) -> Unit,
    onKeyLongPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onCallClick: () -> Unit,
    onCallLongClick: () -> Unit,
    onAddContactClick: () -> Unit,
    onContactClick: (Contact) -> Unit,
    onContactAvatarClick: (Contact) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.dialpad),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    AnimatedVisibility(
                        visible = input.isNotBlank(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        FilledTonalButton(
                            onClick = onAddContactClick,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.create_new_contact),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isWide = maxWidth >= 680.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    T9MatchesList(
                        input = input,
                        contacts = matchedContacts,
                        onContactClick = onContactClick,
                        onAvatarClick = onContactAvatarClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    DialpadSheet(
                        input = input,
                        hideDialpadNumbers = hideDialpadNumbers,
                        hasRussianLocale = hasRussianLocale,
                        dialpadVibration = dialpadVibration,
                        areMultipleSimsAvailable = areMultipleSimsAvailable,
                        onKeyPressDown = onKeyPressDown,
                        onKeyRelease = onKeyRelease,
                        onKeyLongPress = onKeyLongPress,
                        onBackspace = onBackspace,
                        onClearAll = onClearAll,
                        onCallClick = onCallClick,
                        onCallLongClick = onCallLongClick,
                        modifier = Modifier
                            .width(380.dp)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    T9MatchesList(
                        input = input,
                        contacts = matchedContacts,
                        onContactClick = onContactClick,
                        onAvatarClick = onContactAvatarClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    DialpadSheet(
                        input = input,
                        hideDialpadNumbers = hideDialpadNumbers,
                        hasRussianLocale = hasRussianLocale,
                        dialpadVibration = dialpadVibration,
                        areMultipleSimsAvailable = areMultipleSimsAvailable,
                        onKeyPressDown = onKeyPressDown,
                        onKeyRelease = onKeyRelease,
                        onKeyLongPress = onKeyLongPress,
                        onBackspace = onBackspace,
                        onClearAll = onClearAll,
                        onCallClick = onCallClick,
                        onCallLongClick = onCallLongClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun T9MatchesList(
    input: String,
    contacts: List<Contact>,
    onContactClick: (Contact) -> Unit,
    onAvatarClick: (Contact) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (contacts.isEmpty()) {
        Box(
            modifier = modifier.padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.no_contacts_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(contacts, key = { _, contact -> "t9_${contact.rawId}" }) { index, contact ->
                val shape = segmentedItemShape(segmentedPositionFor(index, contacts.size))
                val primaryNumber = contact.getPrimaryNumber().orEmpty()

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = { onContactClick(contact) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContactAvatar(
                            name = contact.getNameToDisplay(),
                            photoUri = contact.photoUri,
                            size = 42.dp,
                            contentDescriptionText = stringResource(R.string.view_contact_details),
                            onClick = { onAvatarClick(contact) },
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            HighlightedText(
                                text = contact.getNameToDisplay(),
                                query = input,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                t9Match = true,
                            )
                            if (primaryNumber.isNotBlank()) {
                                HighlightedText(
                                    text = primaryNumber,
                                    query = input,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialpadSheet(
    input: String,
    hideDialpadNumbers: Boolean,
    hasRussianLocale: Boolean,
    dialpadVibration: Boolean,
    areMultipleSimsAvailable: Boolean,
    onKeyPressDown: (Char) -> Unit,
    onKeyRelease: (Char) -> Unit,
    onKeyLongPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onCallClick: () -> Unit,
    onCallLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val phoneColors = LocalPhoneColors.current
    val numberScrollState = rememberScrollState()

    LaunchedEffect(input) {
        numberScrollState.animateScrollTo(numberScrollState.maxValue)
    }

    val dynamicFontSize = when {
        input.length > 16 -> 22.sp
        input.length > 12 -> 28.sp
        else -> 34.sp
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(numberScrollState),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = input,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = dynamicFontSize,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                AnimatedVisibility(
                    visible = input.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    val backspaceDesc = stringResource(R.string.clear_input)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = {
                                    if (dialpadVibration) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onBackspace()
                                },
                                onLongClick = {
                                    if (dialpadVibration) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onClearAll()
                                },
                            )
                            .semantics {
                                role = Role.Button
                                contentDescription = backspaceDesc
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (hideDialpadNumbers) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        DialpadKeySpec('*', longPressCapable = false, contentDescRes = R.string.asterisk),
                        DialpadKeySpec('+', longPressCapable = false),
                        DialpadKeySpec('#', longPressCapable = false, contentDescRes = R.string.hashtag),
                    ).forEach { keySpec ->
                        ExpressiveDialKey(
                            spec = keySpec,
                            hasRussianLocale = false,
                            dialpadVibration = dialpadVibration,
                            onPressDown = { onKeyPressDown(keySpec.digit) },
                            onRelease = { onKeyRelease(keySpec.digit) },
                            onLongPress = {},
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DialpadRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { keySpec ->
                                ExpressiveDialKey(
                                    spec = keySpec,
                                    hasRussianLocale = hasRussianLocale,
                                    dialpadVibration = dialpadVibration,
                                    onPressDown = { onKeyPressDown(keySpec.digit) },
                                    onRelease = { onKeyRelease(keySpec.digit) },
                                    onLongPress = { onKeyLongPress(keySpec.digit) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val callDescription = stringResource(R.string.call_number)
            Surface(
                modifier = Modifier
                    .width(124.dp)
                    .height(64.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onCallClick,
                        onLongClick = if (areMultipleSimsAvailable) onCallLongClick else null,
                    )
                    .semantics {
                        role = Role.Button
                        contentDescription = callDescription
                    },
                shape = CircleShape,
                color = phoneColors.acceptCallContainer,
                contentColor = phoneColors.onAcceptCallContainer,
                shadowElevation = 3.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveDialKey(
    spec: DialpadKeySpec,
    hasRussianLocale: Boolean,
    dialpadVibration: Boolean,
    onPressDown: () -> Unit,
    onRelease: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    var isPressed by remember { mutableStateOf(false) }

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "DialKeyShape",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "DialKeyColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "DialKeyTextColor",
    )

    val a11yDescription = spec.contentDescRes?.let { stringResource(it) }
        ?: if (spec.letters.isNotBlank()) "${spec.digit}, ${spec.letters}" else spec.digit.toString()

    val shape = RoundedCornerShape(if (reducedMotion) 24.dp else cornerRadius)

    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(shape)
            .semantics {
                role = Role.Button
                contentDescription = a11yDescription
            }
            .pointerInput(spec.digit, spec.longPressCapable, dialpadVibration) {
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        if (dialpadVibration) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onPressDown()

                        val longPressJob = if (spec.longPressCapable) {
                            launch {
                                delay(viewConfiguration.longPressTimeoutMillis)
                                if (dialpadVibration) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onLongPress()
                            }
                        } else {
                            null
                        }

                        waitForUpOrCancellation()
                        longPressJob?.cancel()
                        isPressed = false
                        onRelease()
                    }
                }
            },
        shape = shape,
        color = bgColor,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = spec.digit.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 27.sp,
                    lineHeight = 28.sp,
                ),
                color = contentColor,
            )
            val lettersLabel = buildString {
                if (spec.letters.isNotEmpty()) append(spec.letters)
                if (hasRussianLocale && spec.russianLetters.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append(spec.russianLetters)
                }
            }
            if (lettersLabel.isNotEmpty()) {
                Text(
                    text = lettersLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (hasRussianLocale && spec.russianLetters.isNotEmpty()) 9.sp else 11.sp,
                        letterSpacing = 0.6.sp,
                    ),
                    color = contentColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
