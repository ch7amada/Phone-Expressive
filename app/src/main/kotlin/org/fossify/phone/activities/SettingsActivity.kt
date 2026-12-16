package org.fossify.phone.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.fossify.commons.activities.ManageBlockedNumbersActivity
import org.fossify.commons.dialogs.ChangeDateTimeFormatDialog
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.getCurrentFormattedDateTime
import org.fossify.commons.extensions.getFontSizeText
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.FONT_SIZE_EXTRA_LARGE
import org.fossify.commons.helpers.FONT_SIZE_LARGE
import org.fossify.commons.helpers.FONT_SIZE_MEDIUM
import org.fossify.commons.helpers.FONT_SIZE_SMALL
import org.fossify.commons.helpers.ON_CLICK_CALL_CONTACT
import org.fossify.commons.helpers.ON_CLICK_VIEW_CONTACT
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.TAB_LAST_USED
import org.fossify.commons.helpers.isNougatPlus
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.phone.R
import org.fossify.phone.compose.components.ExportFilenameDialog
import org.fossify.phone.compose.components.ManageVisibleTabsBottomSheet
import org.fossify.phone.compose.components.RadioSelectionBottomSheet
import org.fossify.phone.compose.screens.settings.SettingsActions
import org.fossify.phone.compose.screens.settings.SettingsScreen
import org.fossify.phone.compose.screens.settings.SettingsUiState
import org.fossify.phone.compose.theme.PhoneExpressiveTheme
import org.fossify.phone.extensions.canLaunchAccountsConfiguration
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.launchAccountsConfiguration
import org.fossify.phone.helpers.ALL_TABS_MASK
import org.fossify.phone.helpers.CallManager
import org.fossify.phone.helpers.PhonePalette
import org.fossify.phone.helpers.PhoneThemeMode
import org.fossify.phone.helpers.RecentsHelper
import org.fossify.phone.services.CallService
import org.fossify.phone.models.RecentCall
import java.util.Locale
import kotlin.system.exitProcess

private sealed interface SettingsModal {
    data object FontSize : SettingsModal
    data object DefaultTab : SettingsModal
    data object OnContactClick : SettingsModal
    data object VisibleTabs : SettingsModal
    data class ExportFilename(val suggestedName: String) : SettingsModal
}

class SettingsActivity : SimpleActivity() {
    companion object {
        private const val CALL_HISTORY_FILE_TYPE = "application/json"
        private val IMPORT_CALL_HISTORY_FILE_TYPES = buildList {
            add("application/json")
            if (!isQPlus()) {
                add("application/octet-stream")
            }
        }
    }

    private var uiState by mutableStateOf(SettingsUiState())
    private var activeModal by mutableStateOf<SettingsModal?>(null)

    private val getContent =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                toast(R.string.importing)
                importCallHistory(uri)
            }
        }

    private val saveDocument =
        registerForActivityResult(ActivityResultContracts.CreateDocument(CALL_HISTORY_FILE_TYPE)) { uri ->
            if (uri != null) {
                toast(R.string.exporting)
                RecentsHelper(this).getRecentCalls(queryLimit = Int.MAX_VALUE) { recents ->
                    exportCallHistory(recents, uri)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshState()

        val actions = object : SettingsActions {
            override fun onNavigateBack() = finish()
            override fun onCallingAccounts() = launchAccountsConfiguration()
            override fun onSelectTheme(mode: PhoneThemeMode) {
                config.themeMode = mode
            }

            override fun onSelectPalette(palette: PhonePalette) {
                config.colorPalette = palette
            }

            override fun onToggleUseEnglish(enabled: Boolean) {
                config.useEnglish = enabled
                exitProcess(0)
            }

            override fun onLanguageClick() = launchChangeAppLanguageIntent()
            override fun onManageBlockedNumbers() {
                startActivity(Intent(this@SettingsActivity, ManageBlockedNumbersActivity::class.java))
            }

            override fun onChangeDateTimeFormat() {
                ChangeDateTimeFormatDialog(this@SettingsActivity) {}
            }

            override fun onFontSizeClick() {
                activeModal = SettingsModal.FontSize
            }

            override fun onToggleStartNameWithSurname(enabled: Boolean) {
                config.startNameWithSurname = enabled
                refreshState()
            }

            override fun onToggleFormatPhoneNumbers(enabled: Boolean) {
                config.formatPhoneNumbers = enabled
                refreshState()
            }

            override fun onManageShownTabs() {
                activeModal = SettingsModal.VisibleTabs
            }

            override fun onDefaultTabClick() {
                activeModal = SettingsModal.DefaultTab
            }

            override fun onOnContactClickSetting() {
                activeModal = SettingsModal.OnContactClick
            }

            override fun onToggleOpenDialpadAtLaunch(enabled: Boolean) {
                config.openDialPadAtLaunch = enabled
                refreshState()
            }

            override fun onToggleGroupSubsequentCalls(enabled: Boolean) {
                config.groupSubsequentCalls = enabled
                refreshState()
            }

            override fun onToggleShowCallConfirmation(enabled: Boolean) {
                config.showCallConfirmation = enabled
                refreshState()
            }

            override fun onToggleDisableProximitySensor(enabled: Boolean) {
                config.disableProximitySensor = enabled
                (CallManager.inCallService as? CallService)?.updateProximitySensor()
                refreshState()
            }

            override fun onToggleDisableSwipeToAnswer(enabled: Boolean) {
                config.disableSwipeToAnswer = enabled
                refreshState()
            }

            override fun onToggleAlwaysShowFullscreen(enabled: Boolean) {
                config.alwaysShowFullscreen = enabled
                refreshState()
            }

            override fun onManageSpeedDial() {
                startActivity(Intent(this@SettingsActivity, ManageSpeedDialActivity::class.java))
            }

            override fun onToggleHideDialpadNumbers(enabled: Boolean) {
                config.hideDialpadNumbers = enabled
                refreshState()
            }

            override fun onToggleDialpadVibration(enabled: Boolean) {
                config.dialpadVibration = enabled
                refreshState()
            }

            override fun onToggleDialpadBeeps(enabled: Boolean) {
                config.dialpadBeeps = enabled
                refreshState()
            }

            override fun onExportCallHistory() {
                activeModal = SettingsModal.ExportFilename("call_history_${getCurrentFormattedDateTime()}")
            }

            override fun onImportCallHistory() {
                getContent.launch(IMPORT_CALL_HISTORY_FILE_TYPES.toTypedArray())
            }
        }

        setContent {
            PhoneExpressiveTheme {
                SettingsScreen(state = uiState, actions = actions)

                when (val modal = activeModal) {
                    null -> Unit
                    SettingsModal.FontSize -> {
                        RadioSelectionBottomSheet(
                            title = stringResource(R.string.font_size),
                            options = listOf(
                                FONT_SIZE_SMALL to stringResource(R.string.small),
                                FONT_SIZE_MEDIUM to stringResource(R.string.medium),
                                FONT_SIZE_LARGE to stringResource(R.string.large),
                                FONT_SIZE_EXTRA_LARGE to stringResource(R.string.extra_large),
                            ),
                            selectedId = config.fontSize,
                            onSelect = {
                                config.fontSize = it
                                refreshState()
                            },
                            onDismiss = { activeModal = null },
                        )
                    }

                    SettingsModal.DefaultTab -> {
                        RadioSelectionBottomSheet(
                            title = stringResource(R.string.default_tab_to_open),
                            options = listOf(
                                TAB_CONTACTS to stringResource(R.string.contacts_tab),
                                TAB_FAVORITES to stringResource(R.string.favorites_tab),
                                TAB_CALL_HISTORY to stringResource(R.string.call_history_tab),
                                TAB_LAST_USED to stringResource(R.string.last_used_tab),
                            ),
                            selectedId = config.defaultTab,
                            onSelect = {
                                config.defaultTab = it
                                refreshState()
                            },
                            onDismiss = { activeModal = null },
                        )
                    }

                    SettingsModal.OnContactClick -> {
                        RadioSelectionBottomSheet(
                            title = stringResource(R.string.on_contact_click),
                            options = listOf(
                                ON_CLICK_CALL_CONTACT to stringResource(org.fossify.commons.R.string.call_contact),
                                ON_CLICK_VIEW_CONTACT to stringResource(org.fossify.commons.R.string.view_contact),
                            ),
                            selectedId = config.onContactClick,
                            onSelect = {
                                config.onContactClick = it
                                refreshState()
                            },
                            onDismiss = { activeModal = null },
                        )
                    }

                    SettingsModal.VisibleTabs -> {
                        ManageVisibleTabsBottomSheet(
                            currentMask = config.showTabs,
                            onApply = { mask ->
                                config.showTabs = if (mask == 0) ALL_TABS_MASK else mask
                            },
                            onDismiss = { activeModal = null },
                        )
                    }

                    is SettingsModal.ExportFilename -> {
                        ExportFilenameDialog(
                            initialFilename = modal.suggestedName,
                            onConfirm = { filename ->
                                saveDocument.launch("$filename.json")
                            },
                            onDismiss = { activeModal = null },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun refreshState() {
        uiState = SettingsUiState(
            canLaunchCallingAccounts = canLaunchAccountsConfiguration(),
            showUseEnglish = (config.wasUseEnglishToggled || Locale.getDefault().language != "en") && !isTiramisuPlus(),
            useEnglish = config.useEnglish,
            showLanguagePicker = isTiramisuPlus(),
            currentLanguageName = Locale.getDefault().displayLanguage,
            showManageBlockedNumbers = isNougatPlus(),
            fontSizeLabel = getFontSizeText(),
            defaultTabLabel = getDefaultTabText(),
            onContactClickLabel = getOnContactClickText(),
            startNameWithSurname = config.startNameWithSurname,
            formatPhoneNumbers = config.formatPhoneNumbers,
            openDialpadAtLaunch = config.openDialPadAtLaunch,
            groupSubsequentCalls = config.groupSubsequentCalls,
            showCallConfirmation = config.showCallConfirmation,
            disableProximitySensor = config.disableProximitySensor,
            disableSwipeToAnswer = config.disableSwipeToAnswer,
            alwaysShowFullscreen = config.alwaysShowFullscreen,
            hideDialpadNumbers = config.hideDialpadNumbers,
            dialpadVibration = config.dialpadVibration,
            dialpadBeeps = config.dialpadBeeps,
        )
    }

    private fun getDefaultTabText() = getString(
        when (baseConfig.defaultTab) {
            TAB_CONTACTS -> R.string.contacts_tab
            TAB_FAVORITES -> R.string.favorites_tab
            TAB_CALL_HISTORY -> R.string.call_history_tab
            else -> R.string.last_used_tab
        },
    )

    private fun getOnContactClickText() = getString(
        when (config.onContactClick) {
            ON_CLICK_CALL_CONTACT -> org.fossify.commons.R.string.call_contact
            else -> org.fossify.commons.R.string.view_contact
        },
    )

    private fun importCallHistory(uri: Uri) {
        try {
            val jsonString = contentResolver.openInputStream(uri)!!.use { inputStream ->
                inputStream.bufferedReader().readText()
            }
            val objects = Json.decodeFromString<List<RecentCall>>(jsonString)
            if (objects.isEmpty()) {
                toast(R.string.no_entries_for_importing)
                return
            }
            RecentsHelper(this).restoreRecentCalls(this, objects) {
                toast(R.string.importing_successful)
            }
        } catch (_: SerializationException) {
            toast(R.string.invalid_file_format)
        } catch (_: IllegalArgumentException) {
            toast(R.string.invalid_file_format)
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    private fun exportCallHistory(recents: List<RecentCall>, uri: Uri) {
        if (recents.isEmpty()) {
            toast(R.string.no_entries_for_exporting)
        } else {
            try {
                val outputStream = contentResolver.openOutputStream(uri)!!
                val jsonString = Json.encodeToString(recents)
                outputStream.use { it.write(jsonString.toByteArray()) }
                toast(R.string.exporting_successful)
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }
    }
}
