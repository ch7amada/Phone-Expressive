package org.fossify.phone.compose.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.phone.R
import org.fossify.phone.compose.components.ExpressiveSectionHeader
import org.fossify.phone.compose.components.SegmentedPosition
import org.fossify.phone.compose.components.SettingsChoice
import org.fossify.phone.compose.components.SettingsChoiceDialog
import org.fossify.phone.compose.components.segmentedItemShape
import org.fossify.phone.compose.components.segmentedPositionFor
import org.fossify.phone.compose.theme.LocalPhoneAppearance
import org.fossify.phone.compose.theme.connectedRowShape
import org.fossify.phone.compose.theme.phoneColorScheme
import org.fossify.phone.helpers.PhoneAppearance
import org.fossify.phone.helpers.PhonePalette
import org.fossify.phone.helpers.PhoneThemeMode
import org.fossify.commons.R as CommonsR

data class SettingsUiState(
    val canLaunchCallingAccounts: Boolean = false,
    val showUseEnglish: Boolean = false,
    val useEnglish: Boolean = false,
    val showLanguagePicker: Boolean = false,
    val currentLanguageName: String = "",
    val showManageBlockedNumbers: Boolean = true,
    val fontSizeLabel: String = "",
    val defaultTabLabel: String = "",
    val onContactClickLabel: String = "",
    val startNameWithSurname: Boolean = false,
    val formatPhoneNumbers: Boolean = false,
    val openDialpadAtLaunch: Boolean = false,
    val groupSubsequentCalls: Boolean = true,
    val showCallConfirmation: Boolean = false,
    val disableProximitySensor: Boolean = false,
    val disableSwipeToAnswer: Boolean = false,
    val alwaysShowFullscreen: Boolean = false,
    val hideDialpadNumbers: Boolean = false,
    val dialpadVibration: Boolean = true,
    val dialpadBeeps: Boolean = true,
)

interface SettingsActions {
    fun onNavigateBack()
    fun onCallingAccounts()
    fun onSelectTheme(mode: PhoneThemeMode)
    fun onSelectPalette(palette: PhonePalette)
    fun onToggleUseEnglish(enabled: Boolean)
    fun onLanguageClick()
    fun onManageBlockedNumbers()
    fun onChangeDateTimeFormat()
    fun onFontSizeClick()
    fun onToggleStartNameWithSurname(enabled: Boolean)
    fun onToggleFormatPhoneNumbers(enabled: Boolean)
    fun onManageShownTabs()
    fun onDefaultTabClick()
    fun onOnContactClickSetting()
    fun onToggleOpenDialpadAtLaunch(enabled: Boolean)
    fun onToggleGroupSubsequentCalls(enabled: Boolean)
    fun onToggleShowCallConfirmation(enabled: Boolean)
    fun onToggleDisableProximitySensor(enabled: Boolean)
    fun onToggleDisableSwipeToAnswer(enabled: Boolean)
    fun onToggleAlwaysShowFullscreen(enabled: Boolean)
    fun onManageSpeedDial()
    fun onToggleHideDialpadNumbers(enabled: Boolean)
    fun onToggleDialpadVibration(enabled: Boolean)
    fun onToggleDialpadBeeps(enabled: Boolean)
    fun onExportCallHistory()
    fun onImportCallHistory()
}

private sealed interface SettingRowSpec {
    data class Clickable(
        val title: String,
        val subtitle: String? = null,
        val onClick: () -> Unit,
    ) : SettingRowSpec

    data class Toggle(
        val title: String,
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
    ) : SettingRowSpec
}

private enum class AppearanceChoiceMenu { Theme, Palette }

private val PhoneThemeMode.label: Int
    get() = when (this) {
        PhoneThemeMode.System -> R.string.appearance_follow_system
        PhoneThemeMode.Dark -> CommonsR.string.dark_theme
        PhoneThemeMode.Light -> CommonsR.string.light_theme
    }

private val PhonePalette.label: Int
    get() = when (this) {
        PhonePalette.System -> R.string.appearance_follow_system
        PhonePalette.Indigo -> R.string.appearance_palette_indigo
        PhonePalette.Teal -> R.string.appearance_palette_teal
        PhonePalette.Violet -> R.string.appearance_palette_violet
        PhonePalette.Plum -> R.string.appearance_palette_plum
    }

private val ThemeChoices = PhoneThemeMode.entries.map { SettingsChoice(it.ordinal, it.label) }
private val PaletteChoices = PhonePalette.entries.map { SettingsChoice(it.ordinal, it.label) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var appearanceChoiceMenu by rememberSaveable { mutableStateOf<AppearanceChoiceMenu?>(null) }
    val appearance = LocalPhoneAppearance.current

    val generalRows = buildList<SettingRowSpec> {
        if (state.showUseEnglish) {
            add(
                SettingRowSpec.Toggle(
                    title = stringResource(R.string.use_english_language),
                    checked = state.useEnglish,
                    onCheckedChange = actions::onToggleUseEnglish,
                ),
            )
        }
        if (state.showLanguagePicker) {
            add(
                SettingRowSpec.Clickable(
                    title = stringResource(R.string.language),
                    subtitle = state.currentLanguageName,
                    onClick = actions::onLanguageClick,
                ),
            )
        }
        if (state.showManageBlockedNumbers) {
            add(
                SettingRowSpec.Clickable(
                    title = stringResource(R.string.manage_blocked_numbers),
                    onClick = actions::onManageBlockedNumbers,
                ),
            )
        }
        add(
            SettingRowSpec.Clickable(
                title = stringResource(R.string.change_date_and_time_format),
                onClick = actions::onChangeDateTimeFormat,
            ),
        )
        add(
            SettingRowSpec.Clickable(
                title = stringResource(R.string.font_size),
                subtitle = state.fontSizeLabel,
                onClick = actions::onFontSizeClick,
            ),
        )
        add(
            SettingRowSpec.Toggle(
                title = stringResource(R.string.start_name_with_surname),
                checked = state.startNameWithSurname,
                onCheckedChange = actions::onToggleStartNameWithSurname,
            ),
        )
        add(
            SettingRowSpec.Toggle(
                title = stringResource(R.string.format_phone_numbers),
                checked = state.formatPhoneNumbers,
                onCheckedChange = actions::onToggleFormatPhoneNumbers,
            ),
        )
    }

    val mainScreenRows = listOf<SettingRowSpec>(
        SettingRowSpec.Clickable(
            title = stringResource(R.string.manage_shown_tabs),
            onClick = actions::onManageShownTabs,
        ),
        SettingRowSpec.Clickable(
            title = stringResource(R.string.default_tab_to_open),
            subtitle = state.defaultTabLabel,
            onClick = actions::onDefaultTabClick,
        ),
        SettingRowSpec.Clickable(
            title = stringResource(R.string.on_contact_click),
            subtitle = state.onContactClickLabel,
            onClick = actions::onOnContactClickSetting,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.open_dialpad_by_default),
            checked = state.openDialpadAtLaunch,
            onCheckedChange = actions::onToggleOpenDialpadAtLaunch,
        ),
    )

    val callsRows = listOf<SettingRowSpec>(
        SettingRowSpec.Toggle(
            title = stringResource(R.string.group_subsequent_calls),
            checked = state.groupSubsequentCalls,
            onCheckedChange = actions::onToggleGroupSubsequentCalls,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.show_call_confirmation_dialog),
            checked = state.showCallConfirmation,
            onCheckedChange = actions::onToggleShowCallConfirmation,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.disable_proximity_sensor),
            checked = state.disableProximitySensor,
            onCheckedChange = actions::onToggleDisableProximitySensor,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.disable_swipe_to_answer),
            checked = state.disableSwipeToAnswer,
            onCheckedChange = actions::onToggleDisableSwipeToAnswer,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.show_incoming_calls_full_screen),
            checked = state.alwaysShowFullscreen,
            onCheckedChange = actions::onToggleAlwaysShowFullscreen,
        ),
    )

    val dialpadRows = listOf<SettingRowSpec>(
        SettingRowSpec.Clickable(
            title = stringResource(R.string.manage_speed_dial),
            onClick = actions::onManageSpeedDial,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.hide_dialpad_numbers),
            checked = state.hideDialpadNumbers,
            onCheckedChange = actions::onToggleHideDialpadNumbers,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.dialpad_vibrations),
            checked = state.dialpadVibration,
            onCheckedChange = actions::onToggleDialpadVibration,
        ),
        SettingRowSpec.Toggle(
            title = stringResource(R.string.dialpad_beeps),
            checked = state.dialpadBeeps,
            onCheckedChange = actions::onToggleDialpadBeeps,
        ),
    )

    val migrationRows = listOf<SettingRowSpec>(
        SettingRowSpec.Clickable(
            title = stringResource(R.string.export_call_history),
            onClick = actions::onExportCallHistory,
        ),
        SettingRowSpec.Clickable(
            title = stringResource(R.string.import_call_history),
            onClick = actions::onImportCallHistory,
        ),
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    IconButton(onClick = actions::onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                title = { Text(stringResource(R.string.settings)) },
                actions = {
                    if (state.canLaunchCallingAccounts) {
                        IconButton(onClick = actions::onCallingAccounts) {
                            Icon(
                                imageVector = Icons.Rounded.SimCard,
                                contentDescription = stringResource(R.string.calling_accounts),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            ) {
                item(key = "sec_color") {
                    AppearancePanel(
                        appearance = appearance,
                        onChooseTheme = { appearanceChoiceMenu = AppearanceChoiceMenu.Theme },
                        onChoosePalette = { appearanceChoiceMenu = AppearanceChoiceMenu.Palette },
                    )
                }
                item(key = "sec_general") {
                    SettingsSectionCard(
                        title = stringResource(R.string.general_settings),
                        rows = generalRows,
                    )
                }
                item(key = "sec_main") {
                    SettingsSectionCard(
                        title = stringResource(R.string.main_screen),
                        rows = mainScreenRows,
                    )
                }
                item(key = "sec_calls") {
                    SettingsSectionCard(
                        title = stringResource(R.string.calls),
                        rows = callsRows,
                    )
                }
                item(key = "sec_dialpad") {
                    SettingsSectionCard(
                        title = stringResource(R.string.dialpad),
                        rows = dialpadRows,
                    )
                }
                item(key = "sec_migration") {
                    SettingsSectionCard(
                        title = stringResource(R.string.migrating),
                        rows = migrationRows,
                    )
                }
            }
        }
    }

    when (appearanceChoiceMenu) {
        AppearanceChoiceMenu.Theme -> SettingsChoiceDialog(
            title = stringResource(R.string.appearance_theme),
            options = ThemeChoices,
            selectedValue = appearance.mode.ordinal,
            onDismiss = { appearanceChoiceMenu = null },
            onSelect = { actions.onSelectTheme(PhoneThemeMode.entries[it]) },
        )

        AppearanceChoiceMenu.Palette -> SettingsChoiceDialog(
            title = stringResource(R.string.appearance_color_palette),
            options = PaletteChoices,
            selectedValue = appearance.palette.ordinal,
            onDismiss = { appearanceChoiceMenu = null },
            onSelect = { actions.onSelectPalette(PhonePalette.entries[it]) },
            trailingContent = { PaletteSwatches(PhonePalette.entries[it]) },
        )

        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearancePanel(
    appearance: PhoneAppearance,
    onChooseTheme: () -> Unit,
    onChoosePalette: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomStart = 28.dp, bottomEnd = 28.dp),
        color = colors.primary,
        contentColor = colors.onPrimary,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CommonsR.string.color_customization),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                )
                Surface(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(painterResource(CommonsR.drawable.ic_edit_vector), contentDescription = null)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                AppearanceConnectedRow(colors.surfaceContainerLow, colors.onSurface, first = true) {
                    AppearanceActionRow(
                        label = R.string.appearance_theme,
                        summary = stringResource(appearance.mode.label),
                        onClick = onChooseTheme,
                    )
                }
                AppearanceConnectedRow(colors.surfaceContainerLow, colors.onSurface, last = true) {
                    AppearanceActionRow(
                        label = R.string.appearance_color_palette,
                        summary = stringResource(appearance.palette.label),
                        trailingContent = { PaletteSwatches(appearance.palette) },
                        onClick = onChoosePalette,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatches(palette: PhonePalette) {
    val mode = LocalPhoneAppearance.current.mode
    val scheme = LocalContext.current.phoneColorScheme(palette, mode.isDark(isSystemInDarkTheme()))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(14.dp).background(scheme.primary, CircleShape))
        Box(Modifier.size(14.dp).background(scheme.secondary, CircleShape))
        Box(Modifier.size(14.dp).background(scheme.tertiary, CircleShape))
    }
}

@Composable
private fun AppearanceConnectedRow(
    color: Color,
    contentColor: Color,
    first: Boolean = false,
    last: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = connectedRowShape(first = first, last = last),
        color = color,
        contentColor = contentColor,
        content = content,
    )
}

@Composable
private fun AppearanceActionRow(
    @StringRes label: Int,
    summary: String? = null,
    summaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            summary?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = summaryColor,
                )
            }
        }
        trailingContent?.invoke()
        Icon(
            painter = painterResource(CommonsR.drawable.ic_chevron_right_vector),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = LocalContentColor.current.copy(alpha = 0.54f),
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    rows: List<SettingRowSpec>,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        ExpressiveSectionHeader(title = title)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            rows.forEachIndexed { index, spec ->
                val position: SegmentedPosition = segmentedPositionFor(index, rows.size)
                val shape = segmentedItemShape(position)
                when (spec) {
                    is SettingRowSpec.Clickable -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            onClick = spec.onClick,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = spec.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (!spec.subtitle.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = spec.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    is SettingRowSpec.Toggle -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            onClick = { spec.onCheckedChange(!spec.checked) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = spec.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Switch(
                                    checked = spec.checked,
                                    onCheckedChange = spec.onCheckedChange,
                                    thumbContent = if (spec.checked) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
