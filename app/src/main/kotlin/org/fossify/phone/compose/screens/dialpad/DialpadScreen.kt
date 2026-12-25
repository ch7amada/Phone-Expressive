package org.fossify.phone.compose.screens.dialpad

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.HighlightedText
import org.fossify.phone.compose.components.segmentedItemShape
import org.fossify.phone.compose.components.segmentedPositionFor
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.compose.theme.LocalReducedMotion
import org.fossify.phone.extensions.toDisplayPhoneNumber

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

private val SymbolRows = listOf(
    listOf(
        DialpadKeySpec('*', longPressCapable = false, contentDescRes = R.string.asterisk),
        DialpadKeySpec('+', longPressCapable = false),
        DialpadKeySpec('#', longPressCapable = false, contentDescRes = R.string.hashtag),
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
    val largeText = LocalDensity.current.fontScale >= 1.3f
    val compactTopBar = LocalWindowInfo.current.containerDpSize.width < 360.dp || largeText
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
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
                title = {},
                actions = {
                    AnimatedVisibility(
                        visible = input.isNotBlank(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        val addContactLabel = stringResource(R.string.create_new_contact)
                        if (compactTopBar) {
                            IconButton(onClick = onAddContactClick) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = addContactLabel)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onAddContactClick,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.padding(end = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = addContactLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val topPadding = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        val startInset = innerPadding.calculateStartPadding(layoutDirection)
        val endInset = innerPadding.calculateEndPadding(layoutDirection)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            val isWide = maxWidth >= 680.dp
            val compact = (maxHeight - bottomInset) < 520.dp || largeText

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp + startInset, end = 16.dp + endInset),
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
                        bottomContentPadding = bottomInset,
                    )
                    DialpadSheet(
                        input = input,
                        hideDialpadNumbers = hideDialpadNumbers,
                        hasRussianLocale = hasRussianLocale,
                        dialpadVibration = dialpadVibration,
                        areMultipleSimsAvailable = areMultipleSimsAvailable,
                        compact = compact,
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
                        contentInsets = PaddingValues(bottom = bottomInset),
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
                        startInset = startInset,
                        endInset = endInset,
                    )
                    DialpadSheet(
                        input = input,
                        hideDialpadNumbers = hideDialpadNumbers,
                        hasRussianLocale = hasRussianLocale,
                        dialpadVibration = dialpadVibration,
                        areMultipleSimsAvailable = areMultipleSimsAvailable,
                        compact = compact,
                        onKeyPressDown = onKeyPressDown,
                        onKeyRelease = onKeyRelease,
                        onKeyLongPress = onKeyLongPress,
                        onBackspace = onBackspace,
                        onClearAll = onClearAll,
                        onCallClick = onCallClick,
                        onCallLongClick = onCallLongClick,
                        modifier = Modifier.fillMaxWidth(),
                        contentInsets = PaddingValues(
                            start = startInset,
                            end = endInset,
                            bottom = bottomInset,
                        ),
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
    startInset: Dp = 0.dp,
    endInset: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
) {
    when {
        input.isBlank() -> {
            Box(modifier = modifier)
        }

        contacts.isEmpty() -> {
            Box(
                modifier = modifier.padding(
                    start = 24.dp + startInset,
                    top = 24.dp,
                    end = 24.dp + endInset,
                    bottom = 24.dp + bottomContentPadding,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.no_contacts_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        else -> {
            LazyColumn(
                modifier = modifier,
                contentPadding = PaddingValues(
                    start = 16.dp + startInset,
                    top = 8.dp,
                    end = 16.dp + endInset,
                    bottom = 8.dp + bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(contacts, key = { _, contact -> "t9_${contact.rawId}" }) { index, contact ->
                    val shape = segmentedItemShape(segmentedPositionFor(index, contacts.size))
                    val primaryNumber = contact.getPrimaryNumber().orEmpty()

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        onClick = { onContactClick(contact) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ContactAvatar(
                                name = contact.getNameToDisplay(),
                                photoUri = contact.photoUri,
                                size = 48.dp,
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
                                        text = primaryNumber.toDisplayPhoneNumber(format = false),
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialpadSheet(
    input: String,
    hideDialpadNumbers: Boolean,
    hasRussianLocale: Boolean,
    dialpadVibration: Boolean,
    areMultipleSimsAvailable: Boolean,
    compact: Boolean,
    onKeyPressDown: (Char) -> Unit,
    onKeyRelease: (Char) -> Unit,
    onKeyLongPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onCallClick: () -> Unit,
    onCallLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentInsets: PaddingValues = PaddingValues(0.dp),
) {
    val phoneColors = LocalPhoneColors.current
    val keys = if (hideDialpadNumbers) SymbolRows else DialpadRows
    val layoutDirection = LocalLayoutDirection.current
    val verticalPad = if (compact) 8.dp else 16.dp
    val startPad = 16.dp + contentInsets.calculateStartPadding(layoutDirection)
    val endPad = 16.dp + contentInsets.calculateEndPadding(layoutDirection)
    val bottomPad = verticalPad + contentInsets.calculateBottomPadding()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startPad, top = verticalPad, end = endPad, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DialpadNumber(
                input = input,
                compact = compact,
                dialpadVibration = dialpadVibration,
                onBackspace = onBackspace,
                onClearAll = onClearAll,
            )

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 12.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
            ) {
                keys.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                    ) {
                        row.forEach { keySpec ->
                            ExpressiveDialKey(
                                spec = keySpec,
                                hasRussianLocale = hasRussianLocale,
                                dialpadVibration = dialpadVibration,
                                onPressDown = { onKeyPressDown(keySpec.digit) },
                                onRelease = { onKeyRelease(keySpec.digit) },
                                onLongPress = { onKeyLongPress(keySpec.digit) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                compact = compact,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 8.dp else 16.dp))

            val callDescription = stringResource(R.string.call_number)
            Surface(
                modifier = Modifier
                    .width(128.dp)
                    .height(if (compact) 48.dp else 64.dp)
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

@Composable
private fun DialpadNumber(
    input: String,
    compact: Boolean,
    dialpadVibration: Boolean,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val numberScrollState = rememberScrollState()

    LaunchedEffect(input) {
        numberScrollState.animateScrollTo(numberScrollState.maxValue)
    }

    val dynamicFontSize = when {
        input.length > 16 -> 22.sp
        input.length > 12 -> 28.sp
        else -> 34.sp
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 48.dp else 56.dp)
            .padding(horizontal = 8.dp),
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
                    lineHeight = dynamicFontSize * 1.15f,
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveDialKey(
    spec: DialpadKeySpec,
    hasRussianLocale: Boolean,
    dialpadVibration: Boolean,
    onPressDown: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    compact: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val longPress = onLongPress?.takeIf { spec.longPressCapable }

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 16.dp else 28.dp,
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
    val longPressLabel = if (longPress != null) {
        stringResource(if (spec.digit == '0') R.string.dialpad_enter_plus else R.string.speed_dial)
    } else {
        null
    }

    val shape = RoundedCornerShape(if (reducedMotion) 24.dp else cornerRadius)

    Surface(
        modifier = modifier
            .heightIn(min = if (compact) 48.dp else 64.dp)
            .clip(shape)
            .combinedClickable(
                role = Role.Button,
                interactionSource = interactionSource,
                hapticFeedbackEnabled = dialpadVibration,
                onLongClickLabel = longPressLabel,
                onLongClick = longPress?.let { action ->
                    {
                        onPressDown()
                        action()
                        onRelease()
                    }
                },
                onClick = {
                    if (dialpadVibration) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onPressDown()
                    onRelease()
                },
            )
            .semantics { contentDescription = a11yDescription },
        shape = shape,
        color = bgColor,
    ) {
        DialKeyLabels(spec, hasRussianLocale, contentColor, compact)
    }
}

@Composable
private fun DialKeyLabels(
    spec: DialpadKeySpec,
    hasRussianLocale: Boolean,
    contentColor: Color,
    compact: Boolean,
) {
    val labels: @Composable () -> Unit = {
        Text(
            text = spec.digit.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Normal,
                fontSize = if (compact) 24.sp else 34.sp,
                lineHeight = if (compact) 28.sp else 36.sp,
            ),
            color = contentColor,
            maxLines = 1,
        )
        val lettersLabel = buildString {
            if (spec.letters.isNotEmpty()) append(spec.letters)
            if (hasRussianLocale && spec.russianLetters.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append(spec.russianLetters)
            }
        }
        if (lettersLabel.isNotEmpty()) {
            val letterSize = if (hasRussianLocale && spec.russianLetters.isNotEmpty()) 9.sp else 11.sp
            Text(
                text = lettersLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = letterSize,
                    letterSpacing = 0.6.sp,
                ),
                color = contentColor.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    val labelModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 4.dp)
        .clearAndSetSemantics {}
    if (compact) {
        Row(
            modifier = labelModifier,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = { labels() },
        )
    } else {
        Column(
            modifier = labelModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = { labels() },
        )
    }
}
