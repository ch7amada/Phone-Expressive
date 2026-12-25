package org.fossify.phone.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.SimCardAlert
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.google.gson.Gson
import org.fossify.commons.extensions.addBlockedNumber
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.blockContact
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getVisibleContactSources
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.isContactBlocked
import org.fossify.commons.extensions.isDefaultDialer
import org.fossify.commons.extensions.launchMoreAppsFromUsIntent
import org.fossify.commons.extensions.launchSendSMSIntent
import org.fossify.commons.extensions.shortcutManager
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.unblockContact
import org.fossify.commons.helpers.CONTACTS_GRID_MAX_COLUMNS_COUNT
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.Converters
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_CALL_PHONE
import org.fossify.commons.helpers.PERMISSION_READ_CALL_LOG
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.PERMISSION_WRITE_CALL_LOG
import org.fossify.commons.helpers.PERMISSION_WRITE_CONTACTS
import org.fossify.commons.helpers.REQUEST_CODE_SET_DEFAULT_CALLER_ID
import org.fossify.commons.helpers.REQUEST_CODE_SET_DEFAULT_DIALER
import org.fossify.commons.helpers.SMT_PRIVATE
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.TAB_LAST_USED
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isNougatMR1Plus
import org.fossify.commons.helpers.isNougatPlus
import org.fossify.commons.helpers.isOreoPlus
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.ContactSource
import org.fossify.phone.BuildConfig
import org.fossify.phone.R
import org.fossify.phone.compose.components.ExpressiveActionSheet
import org.fossify.phone.compose.components.ExpressiveConfirmDialog
import org.fossify.phone.compose.components.FilterSourcesBottomSheet
import org.fossify.phone.compose.components.GroupedCallsBottomSheet
import org.fossify.phone.compose.components.RadioSelectionBottomSheet
import org.fossify.phone.compose.components.SheetActionItem
import org.fossify.phone.compose.components.SortingBottomSheet
import org.fossify.phone.compose.screens.main.MainScreen
import org.fossify.phone.compose.screens.main.MainScreenActions
import org.fossify.phone.compose.screens.main.MainTab
import org.fossify.phone.compose.screens.main.MainUiState
import org.fossify.phone.compose.screens.main.removeCalls
import org.fossify.phone.compose.theme.PhoneExpressiveTheme
import org.fossify.phone.extensions.areMultipleSIMsAvailable
import org.fossify.phone.extensions.callContactWithSim
import org.fossify.phone.extensions.callContactWithSimWithConfirmationCheck
import org.fossify.phone.extensions.clearMissedCalls
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.handleFullScreenNotificationsPermission
import org.fossify.phone.extensions.handleGenericContactClick
import org.fossify.phone.extensions.launchCreateNewContactIntent
import org.fossify.phone.extensions.startAddContactIntent
import org.fossify.phone.extensions.startCallWithConfirmationCheck
import org.fossify.phone.extensions.startContactDetailsIntent
import org.fossify.phone.extensions.toDisplayPhoneNumber
import org.fossify.phone.helpers.OPEN_DIAL_PAD_AT_LAUNCH
import org.fossify.phone.helpers.RecentsHelper
import org.fossify.phone.models.Events
import org.fossify.phone.models.RecentCall
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import java.util.Collections

private sealed interface MainModal {
    data class RecentOptions(val call: RecentCall) : MainModal
    data class ContactOptions(val contact: Contact, val isBlocked: Boolean, val showDelete: Boolean) : MainModal
    data class GroupedCalls(val title: String, val calls: List<RecentCall>) : MainModal
    data class Sort(val showCustomSorting: Boolean) : MainModal
    data class Filter(val sources: List<ContactSource>, val selectedIds: Set<String>) : MainModal
    data object ViewType : MainModal
    data object ColumnCount : MainModal
    data object ClearCallHistory : MainModal
    data class ConfirmDeleteCalls(val calls: List<RecentCall>) : MainModal
    data class ConfirmBlockCalls(val calls: List<RecentCall>) : MainModal
    data class ConfirmDeleteContacts(val contacts: List<Contact>) : MainModal
    data class ConfirmBlockContact(val contact: Contact) : MainModal
}

class MainActivity : SimpleActivity() {
    private var launchedDialer = false
    private var currentTabIndex = 0
    private var currentTab = MainTab.CONTACTS
    private val mainHandler = Handler(Looper.getMainLooper())
    private val recentsHelper by lazy { RecentsHelper(this) }

    var cachedContacts = ArrayList<Contact>()

    private var uiState by mutableStateOf(MainUiState())
    private var activeModal by mutableStateOf<MainModal?>(null)
    private var shouldPromptOverlay by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appLaunched(BuildConfig.APPLICATION_ID)
        EventBus.getDefault().register(this)

        launchedDialer = savedInstanceState?.getBoolean(OPEN_DIAL_PAD_AT_LAUNCH) ?: false
        Contact.sorting = config.sorting

        val visibleTabs = computeVisibleTabs()
        val initialTab = computeInitialTabIndex(visibleTabs)
        currentTabIndex = initialTab
        currentTab = visibleTabs.getOrElse(initialTab) { MainTab.CONTACTS }

        uiState = MainUiState(
            visibleTabs = visibleTabs,
            hasContactsPermission = hasPermission(PERMISSION_READ_CONTACTS),
            hasCallLogPermission = hasPermission(PERMISSION_READ_CALL_LOG),
            areMultipleSimsAvailable = areMultipleSIMsAvailable(),
            favoritesViewType = config.favoritesViewType,
            favoritesColumnCount = config.contactsGridColumnCount,
            formatPhoneNumbers = config.formatPhoneNumbers,
            isCustomFavoritesOrder = config.isCustomOrderSelected,
            isGooglePlayBuild = resources.getBoolean(R.bool.is_google_play_build),
        )

        if (isDefaultDialer()) {
            checkContactPermissions()
            if (!config.wasOverlaySnackbarConfirmed && !Settings.canDrawOverlays(this)) {
                shouldPromptOverlay = true
            }
            handleFullScreenNotificationsPermission { granted ->
                if (!granted) {
                    toast(org.fossify.commons.R.string.notifications_disabled)
                }
            }
        } else {
            launchSetDefaultDialerIntent()
        }

        if (isQPlus() && (config.blockUnknownNumbers || config.blockHiddenNumbers)) {
            setDefaultCallerIdApp()
        }

        if (config.openDialPadAtLaunch && !launchedDialer) {
            launchDialpad()
            launchedDialer = true
        }

        val screenActions = buildScreenActions()

        setContent {
            PhoneExpressiveTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                val overlayPromptText = stringResource(R.string.allow_displaying_over_other_apps)
                val okText = stringResource(R.string.ok)

                LaunchedEffect(shouldPromptOverlay) {
                    if (shouldPromptOverlay) {
                        val result = snackbarHostState.showSnackbar(
                            message = overlayPromptText,
                            actionLabel = okText,
                            withDismissAction = true,
                            duration = SnackbarDuration.Indefinite,
                        )
                        shouldPromptOverlay = false
                        config.wasOverlaySnackbarConfirmed = true
                        if (result == SnackbarResult.ActionPerformed) {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                        }
                    }
                }

                MainScreen(
                    state = uiState,
                    initialTabIndex = initialTab,
                    snackbarHostState = snackbarHostState,
                    actions = screenActions,
                )

                MainModalHost(modal = activeModal)
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun MainModalHost(modal: MainModal?) {
        when (modal) {
            null -> Unit
            is MainModal.RecentOptions -> {
                val call = modal.call
                val contact = findContactByCall(call)
                val actions = buildRecentSheetActions(call, contact)
                ExpressiveActionSheet(
                    title = contact?.getNameToDisplay() ?: call.getDisplayName(),
                    subtitle = call.phoneNumber
                        .takeIf { !call.isUnknownNumber && it != call.name }
                        ?.let(::formatNumberForDisplay),
                    actions = actions,
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.ContactOptions -> {
                val contact = modal.contact
                val actions = buildContactSheetActions(contact, modal.isBlocked, modal.showDelete)
                ExpressiveActionSheet(
                    title = contact.getNameToDisplay(),
                    subtitle = contact.getPrimaryNumber()?.let(::formatNumberForDisplay),
                    actions = actions,
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.GroupedCalls -> {
                GroupedCallsBottomSheet(
                    title = modal.title,
                    calls = modal.calls,
                    formatPhoneNumbers = uiState.formatPhoneNumbers,
                    areMultipleSimsAvailable = uiState.areMultipleSimsAvailable,
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.Sort -> {
                SortingBottomSheet(
                    currentSorting = config.sorting,
                    isCustomOrderSelected = config.isCustomOrderSelected,
                    showCustomSorting = modal.showCustomSorting,
                    onApply = { sorting, isCustom ->
                        if (modal.showCustomSorting) {
                            config.isCustomOrderSelected = isCustom
                            if (!isCustom) {
                                config.sorting = sorting
                                Contact.sorting = sorting
                            }
                        } else {
                            config.sorting = sorting
                            Contact.sorting = sorting
                        }
                        uiState = uiState.copy(isCustomFavoritesOrder = config.isCustomOrderSelected)
                        refreshContactsAndFavorites()
                    },
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.Filter -> {
                FilterSourcesBottomSheet(
                    sources = modal.sources,
                    initialSelectedIdentifiers = modal.selectedIds,
                    onApply = { selectedIds ->
                        val ignored = modal.sources
                            .filter { src ->
                                src.getFullIdentifier() !in selectedIds && src.type !in selectedIds
                            }
                            .map { if (it.type == SMT_PRIVATE) SMT_PRIVATE else it.getFullIdentifier() }
                            .toHashSet()
                        config.ignoredContactSources = ignored
                        refreshAllData(invalidateRecents = true)
                    },
                    onDismiss = { activeModal = null },
                )
            }

            MainModal.ViewType -> {
                RadioSelectionBottomSheet(
                    title = stringResource(R.string.change_view_type),
                    options = listOf(
                        VIEW_TYPE_LIST to stringResource(R.string.list_view),
                        VIEW_TYPE_GRID to stringResource(R.string.grid),
                    ),
                    selectedId = uiState.favoritesViewType,
                    onSelect = { newType ->
                        config.favoritesViewType = newType
                        uiState = uiState.copy(favoritesViewType = newType)
                    },
                    onDismiss = { activeModal = null },
                )
            }

            MainModal.ColumnCount -> {
                val options = (1..CONTACTS_GRID_MAX_COLUMNS_COUNT).map { count ->
                    count to resources.getQuantityString(R.plurals.column_counts, count, count)
                }
                RadioSelectionBottomSheet(
                    title = stringResource(R.string.column_count),
                    options = options,
                    selectedId = uiState.favoritesColumnCount,
                    onSelect = { newCount ->
                        config.contactsGridColumnCount = newCount
                        uiState = uiState.copy(favoritesColumnCount = newCount)
                    },
                    onDismiss = { activeModal = null },
                )
            }

            MainModal.ClearCallHistory -> {
                val message = "${stringResource(R.string.clear_history_confirmation)}\n\n" +
                    stringResource(R.string.cannot_be_undone)
                ExpressiveConfirmDialog(
                    title = stringResource(R.string.clear_call_history),
                    message = message,
                    confirmLabel = stringResource(R.string.delete),
                    isDestructive = true,
                    onConfirm = {
                        recentsHelper.removeAllRecentCalls(this@MainActivity) {
                            runOnUiThread {
                                uiState = uiState.copy(recentCalls = emptyList())
                                refreshRecents(loadAll = true, invalidate = true)
                            }
                        }
                    },
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.ConfirmDeleteCalls -> {
                ExpressiveConfirmDialog(
                    title = stringResource(R.string.delete),
                    message = stringResource(R.string.remove_confirmation),
                    confirmLabel = stringResource(R.string.delete),
                    isDestructive = true,
                    onConfirm = {
                        handlePermission(PERMISSION_WRITE_CALL_LOG) { granted ->
                            if (granted) deleteCalls(modal.calls)
                        }
                    },
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.ConfirmBlockCalls -> {
                val numbers = modal.calls.map { it.phoneNumber }.distinct()
                    .joinToString(transform = ::formatNumberForDisplay)
                val message = String.format(getString(R.string.block_confirmation), numbers)
                ExpressiveConfirmDialog(
                    title = stringResource(R.string.block_number),
                    message = message,
                    confirmLabel = stringResource(R.string.block_number),
                    isDestructive = true,
                    onConfirm = { blockCallNumbers(modal.calls) },
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.ConfirmDeleteContacts -> {
                val count = modal.contacts.size
                val itemsText = if (count == 1) {
                    "\"${modal.contacts.first().getNameToDisplay()}\""
                } else {
                    resources.getQuantityString(R.plurals.delete_contacts, count, count)
                }
                val message = String.format(getString(R.string.deletion_confirmation), itemsText)
                ExpressiveConfirmDialog(
                    title = stringResource(R.string.delete),
                    message = message,
                    confirmLabel = stringResource(R.string.delete),
                    isDestructive = true,
                    onConfirm = {
                        handlePermission(PERMISSION_WRITE_CONTACTS) { granted ->
                            if (granted) deleteContacts(modal.contacts)
                        }
                    },
                    onDismiss = { activeModal = null },
                )
            }

            is MainModal.ConfirmBlockContact -> {
                val message = String.format(getString(R.string.block_confirmation), modal.contact.getNameToDisplay())
                ExpressiveConfirmDialog(
                    title = stringResource(R.string.block_contact),
                    message = message,
                    confirmLabel = stringResource(R.string.block_contact),
                    isDestructive = true,
                    onConfirm = {
                        val blocked = blockContact(modal.contact)
                        toast(if (blocked) R.string.block_contact_success else R.string.block_contact_fail)
                    },
                    onDismiss = { activeModal = null },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val updatedTabs = computeVisibleTabs()
        uiState = uiState.copy(
            visibleTabs = updatedTabs,
            hasContactsPermission = hasPermission(PERMISSION_READ_CONTACTS),
            hasCallLogPermission = hasPermission(PERMISSION_READ_CALL_LOG),
            areMultipleSimsAvailable = areMultipleSIMsAvailable(),
            favoritesViewType = config.favoritesViewType,
            favoritesColumnCount = config.contactsGridColumnCount,
            formatPhoneNumbers = config.formatPhoneNumbers,
            isCustomFavoritesOrder = config.isCustomOrderSelected,
        )
        Contact.sorting = config.sorting
        refreshAllData(invalidateRecents = false)
        checkShortcuts()

        mainHandler.postDelayed({
            if (!isDestroyed && !isFinishing) {
                refreshRecents(loadAll = true, invalidate = false)
            }
        }, 2000L)
    }

    override fun onPause() {
        super.onPause()
        config.lastUsedViewPagerPage = currentTabIndex
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(OPEN_DIAL_PAD_AT_LAUNCH, launchedDialer)
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacksAndMessages(null)
        EventBus.getDefault().unregister(this)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (requestCode == REQUEST_CODE_SET_DEFAULT_DIALER) {
            checkContactPermissions()
        } else if (requestCode == REQUEST_CODE_SET_DEFAULT_CALLER_ID && resultCode != Activity.RESULT_OK) {
            toast(R.string.must_make_default_caller_id_app, length = Toast.LENGTH_LONG)
            baseConfig.blockUnknownNumbers = false
            baseConfig.blockHiddenNumbers = false
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun refreshCallLog(event: Events.RefreshCallLog) {
        refreshRecents(loadAll = true, invalidate = false)
    }

    private fun buildScreenActions(): MainScreenActions = object : MainScreenActions {
        override fun onSearchQueryChange(query: String) {
            uiState = uiState.copy(searchQuery = query)
        }

        override fun onTabSelected(index: Int, tab: MainTab) {
            currentTabIndex = index
            currentTab = tab
            if (tab == MainTab.RECENTS) {
                clearMissedCalls()
            }
        }

        override fun onLaunchDialpad() = launchDialpad()
        override fun onLaunchSettings() = launchSettings()
        override fun onLaunchAbout() = launchAbout()
        override fun onLaunchMoreApps() = launchMoreAppsFromUsIntent()
        override fun onCreateNewContact() = launchCreateNewContactIntent()
        override fun onClearCallHistory() {
            activeModal = MainModal.ClearCallHistory
        }

        override fun onOpenSort(showCustomSorting: Boolean) {
            activeModal = MainModal.Sort(showCustomSorting)
        }

        override fun onOpenFilter() = openFilterSourcesSheet()

        override fun onClearSourceFilter() {
            config.ignoredContactSources = hashSetOf()
            refreshAllData(invalidateRecents = true)
        }
        override fun onOpenViewType() {
            activeModal = MainModal.ViewType
        }

        override fun onOpenColumnCount() {
            activeModal = MainModal.ColumnCount
        }

        override fun onRequestContactsPermission() {
            handlePermission(PERMISSION_READ_CONTACTS) { granted ->
                uiState = uiState.copy(hasContactsPermission = granted)
                if (granted) refreshContactsAndFavorites()
            }
        }

        override fun onRequestCallLogPermission() {
            handlePermission(PERMISSION_READ_CALL_LOG) { granted ->
                uiState = uiState.copy(hasCallLogPermission = granted)
                if (granted) refreshRecents(loadAll = false, invalidate = true)
            }
        }

        override fun onRecentCallClick(call: RecentCall) {
            if (!call.isUnknownNumber) {
                startCallWithConfirmationCheck(call.phoneNumber, call.name)
            }
        }

        override fun onRecentAvatarClick(call: RecentCall) {
            val contact = findContactByCall(call)
            if (contact != null) {
                startContactDetailsIntent(contact)
            } else if (!call.isUnknownNumber) {
                startAddContactIntent(call.phoneNumber)
            }
        }

        override fun onRecentMoreClick(call: RecentCall) {
            activeModal = MainModal.RecentOptions(call)
        }

        override fun onContactClick(contact: Contact) {
            handleGenericContactClick(contact)
        }

        override fun onContactAvatarClick(contact: Contact) {
            startContactDetailsIntent(contact)
        }

        override fun onContactMoreClick(contact: Contact) {
            isContactBlocked(contact) { blocked ->
                runOnUiThread {
                    activeModal = MainModal.ContactOptions(
                        contact = contact,
                        isBlocked = blocked,
                        showDelete = currentTab != MainTab.FAVORITES,
                    )
                }
            }
        }

        override fun onMoveFavorite(fromIndex: Int, toIndex: Int) {
            val mutable = uiState.favorites.toMutableList()
            if (fromIndex !in mutable.indices || toIndex !in mutable.indices) return
            Collections.swap(mutable, fromIndex, toIndex)
            config.favoritesContactsOrder = Gson().toJson(mutable.map { it.contactId })
            uiState = uiState.copy(favorites = mutable)
        }

        override fun onMultiSendSmsCalls(calls: List<RecentCall>) {
            val recipient = TextUtils.join(";", calls.map { it.phoneNumber })
            launchSendSMSIntent(recipient)
        }

        override fun onMultiBlockCalls(calls: List<RecentCall>) {
            activeModal = MainModal.ConfirmBlockCalls(calls)
        }

        override fun onMultiDeleteCalls(calls: List<RecentCall>) {
            activeModal = MainModal.ConfirmDeleteCalls(calls)
        }

        override fun onMultiSendSmsContacts(contacts: List<Contact>) {
            val numbers = contacts.mapNotNull { contact ->
                val primary = contact.phoneNumbers.firstOrNull { it.isPrimary }
                primary?.normalizedNumber ?: contact.phoneNumbers.firstOrNull()?.normalizedNumber
            }
            launchSendSMSIntent(TextUtils.join(";", numbers))
        }

        override fun onMultiDeleteContacts(contacts: List<Contact>) {
            activeModal = MainModal.ConfirmDeleteContacts(contacts)
        }
    }

    private fun buildRecentSheetActions(call: RecentCall, contact: Contact?): List<SheetActionItem> {
        val multipleSims = areMultipleSIMsAvailable()
        val selectedNumber = "tel:${call.phoneNumber}"
        val hasCustomSim = config.getCustomSIM(selectedNumber) != null

        return buildList {
            if (!call.isUnknownNumber) {
                if (multipleSims) {
                    add(
                        SheetActionItem(
                            id = "sim1",
                            label = getString(R.string.call_from_sim_1),
                            icon = Icons.Rounded.SimCard,
                            onClick = { callContactWithSimWithConfirmationCheck(call.phoneNumber, call.name, true) },
                        ),
                    )
                    add(
                        SheetActionItem(
                            id = "sim2",
                            label = getString(R.string.call_from_sim_2),
                            icon = Icons.Rounded.SimCard,
                            onClick = { callContactWithSimWithConfirmationCheck(call.phoneNumber, call.name, false) },
                        ),
                    )
                } else {
                    add(
                        SheetActionItem(
                            id = "call",
                            label = getString(R.string.call),
                            icon = Icons.Rounded.Call,
                            onClick = { startCallWithConfirmationCheck(call.phoneNumber, call.name) },
                        ),
                    )
                }

                add(
                    SheetActionItem(
                        id = "sms",
                        label = getString(R.string.send_sms),
                        icon = Icons.Rounded.Sms,
                        onClick = { launchSendSMSIntent(call.phoneNumber) },
                    ),
                )

                if (contact != null) {
                    add(
                        SheetActionItem(
                            id = "details",
                            label = getString(R.string.view_contact_details),
                            icon = Icons.Rounded.Person,
                            onClick = { startContactDetailsIntent(contact) },
                        ),
                    )
                }

                add(
                    SheetActionItem(
                        id = "add",
                        label = getString(R.string.add_number_to_contact),
                        icon = Icons.Rounded.PersonAdd,
                        onClick = { startAddContactIntent(call.phoneNumber) },
                    ),
                )

                add(
                    SheetActionItem(
                        id = "call_details",
                        label = getString(R.string.show_call_details),
                        icon = Icons.Rounded.Info,
                        onClick = {
                            val grouped = call.groupedCalls ?: listOf(call)
                            activeModal = MainModal.GroupedCalls(
                                title = contact?.getNameToDisplay() ?: call.getDisplayName(),
                                calls = grouped,
                            )
                        },
                    ),
                )

                add(
                    SheetActionItem(
                        id = "copy",
                        label = getString(R.string.copy_number_to_clipboard),
                        icon = Icons.Rounded.ContentCopy,
                        onClick = { copyToClipboard(call.phoneNumber) },
                    ),
                )

                if (hasCustomSim) {
                    add(
                        SheetActionItem(
                            id = "unset_sim",
                            label = getString(R.string.unset_default_sim),
                            icon = Icons.Rounded.SimCardAlert,
                            onClick = { config.removeCustomSIM(call.phoneNumber) },
                        ),
                    )
                }

                if (isNougatPlus()) {
                    add(
                        SheetActionItem(
                            id = "block",
                            label = getString(R.string.block_number),
                            icon = Icons.Rounded.Block,
                            isDestructive = true,
                            onClick = { activeModal = MainModal.ConfirmBlockCalls(listOf(call)) },
                        ),
                    )
                }
            }

            add(
                SheetActionItem(
                    id = "delete",
                    label = getString(R.string.delete),
                    icon = Icons.Rounded.DeleteOutline,
                    isDestructive = true,
                    onClick = { activeModal = MainModal.ConfirmDeleteCalls(listOf(call)) },
                ),
            )
        }
    }

    private fun buildContactSheetActions(
        contact: Contact,
        isBlocked: Boolean,
        showDelete: Boolean,
    ): List<SheetActionItem> {
        val multipleSims = areMultipleSIMsAvailable()
        val primaryNumber = contact.getPrimaryNumber().orEmpty()
        val hasCustomSim = primaryNumber.isNotEmpty() && config.getCustomSIM(primaryNumber) != null

        return buildList {
            if (multipleSims && primaryNumber.isNotEmpty()) {
                add(
                    SheetActionItem(
                        id = "sim1",
                        label = getString(R.string.call_from_sim_1),
                        icon = Icons.Rounded.SimCard,
                        onClick = { callContactWithSim(primaryNumber, true) },
                    ),
                )
                add(
                    SheetActionItem(
                        id = "sim2",
                        label = getString(R.string.call_from_sim_2),
                        icon = Icons.Rounded.SimCard,
                        onClick = { callContactWithSim(primaryNumber, false) },
                    ),
                )
            } else {
                add(
                    SheetActionItem(
                        id = "call",
                        label = getString(R.string.call),
                        icon = Icons.Rounded.Call,
                        onClick = { startCallWithConfirmationCheck(contact) },
                    ),
                )
            }

            if (primaryNumber.isNotEmpty()) {
                add(
                    SheetActionItem(
                        id = "sms",
                        label = getString(R.string.send_sms),
                        icon = Icons.Rounded.Sms,
                        onClick = { launchSendSMSIntent(primaryNumber) },
                    ),
                )
            }

            add(
                SheetActionItem(
                    id = "view",
                    label = getString(R.string.view_contact_details),
                    icon = Icons.Rounded.Person,
                    onClick = { startContactDetailsIntent(contact) },
                ),
            )

            if (isOreoPlus() && primaryNumber.isNotEmpty()) {
                add(
                    SheetActionItem(
                        id = "shortcut",
                        label = getString(R.string.create_shortcut),
                        icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                        onClick = { createContactShortcut(contact, primaryNumber) },
                    ),
                )
            }

            if (hasCustomSim) {
                add(
                    SheetActionItem(
                        id = "unset_sim",
                        label = getString(R.string.unset_default_sim),
                        icon = Icons.Rounded.SimCardAlert,
                        onClick = { config.removeCustomSIM(primaryNumber) },
                    ),
                )
            }

            if (isNougatPlus()) {
                add(
                    SheetActionItem(
                        id = "block",
                        label = getString(if (isBlocked) R.string.unblock_contact else R.string.block_contact),
                        icon = Icons.Rounded.Block,
                        isDestructive = !isBlocked,
                        onClick = {
                            if (isBlocked) {
                                val ok = unblockContact(contact)
                                toast(if (ok) R.string.unblock_contact_success else R.string.unblock_contact_fail)
                            } else {
                                activeModal = MainModal.ConfirmBlockContact(contact)
                            }
                        },
                    ),
                )
            }

            if (showDelete) {
                add(
                    SheetActionItem(
                        id = "delete",
                        label = getString(R.string.delete),
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = { activeModal = MainModal.ConfirmDeleteContacts(listOf(contact)) },
                    ),
                )
            }
        }
    }

    private fun checkContactPermissions() {
        handlePermission(PERMISSION_READ_CONTACTS) { granted ->
            uiState = uiState.copy(hasContactsPermission = granted)
            refreshAllData(invalidateRecents = false)
        }
    }

    private fun refreshAllData(invalidateRecents: Boolean) {
        refreshContactsAndFavorites()
        refreshRecents(loadAll = false, invalidate = invalidateRecents) {
            refreshRecents(loadAll = true, invalidate = false)
        }
    }

    private fun refreshContactsAndFavorites() {
        if (!hasPermission(PERMISSION_READ_CONTACTS)) {
            uiState = uiState.copy(
                hasContactsPermission = false,
                isLoadingContacts = false,
                contacts = emptyList(),
                favorites = emptyList(),
            )
            return
        }

        val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            val merged = ArrayList(contacts)
            if (SMT_PRIVATE !in baseConfig.ignoredContactSources) {
                val privateContacts = MyContactsContentProvider.getContacts(this, privateCursor)
                if (privateContacts.isNotEmpty()) {
                    merged.addAll(privateContacts)
                    merged.sort()
                }
            }

            val favPrivateCursor = getMyContactsCursor(favoritesOnly = true, withPhoneNumbersOnly = true)
            val favoritesPool = ArrayList(contacts)
            if (SMT_PRIVATE !in baseConfig.ignoredContactSources) {
                val privateFavs = MyContactsContentProvider.getContacts(this, favPrivateCursor).map {
                    it.copy(starred = 1)
                }
                if (privateFavs.isNotEmpty()) {
                    favoritesPool.addAll(privateFavs)
                    favoritesPool.sort()
                }
            }
            val rawFavorites = favoritesPool.filter { it.starred == 1 }
            val orderedFavorites = if (config.isCustomOrderSelected) {
                sortFavoritesByCustomOrder(rawFavorites)
            } else {
                rawFavorites
            }

            cachedContacts = ArrayList(merged)
            runOnUiThread {
                uiState = uiState.copy(
                    sourcesFiltered = config.ignoredContactSources.isNotEmpty(),
                    contacts = merged,
                    favorites = orderedFavorites,
                    isLoadingContacts = false,
                    hasContactsPermission = true,
                )
            }
        }
    }

    private fun refreshRecents(
        loadAll: Boolean,
        invalidate: Boolean,
        onComplete: (() -> Unit)? = null,
    ) {
        if (!hasPermission(PERMISSION_READ_CALL_LOG)) {
            uiState = uiState.copy(
                hasCallLogPermission = false,
                isLoadingRecents = false,
                recentCalls = emptyList(),
            )
            return
        }

        val existing = if (invalidate) emptyList() else uiState.recentCalls
        val limit = if (loadAll) Int.MAX_VALUE else RecentsHelper.QUERY_LIMIT

        val processCalls: (List<RecentCall>) -> Unit = { calls ->
            if (calls.isEmpty()) {
                runOnUiThread {
                    uiState = uiState.copy(
                        recentCalls = emptyList(),
                        isLoadingRecents = false,
                        hasCallLogPermission = true,
                    )
                    onComplete?.invoke()
                }
            } else {
                ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
                    ensureBackgroundThread {
                        val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
                        val privateContacts = MyContactsContentProvider.getContacts(this, privateCursor)
                        val filtered = filterPrivateCalls(calls, privateContacts)
                        val enriched = enrichCallNames(filtered, contacts, privateContacts)
                        runOnUiThread {
                            uiState = uiState.copy(
                                recentCalls = enriched,
                                isLoadingRecents = false,
                                hasCallLogPermission = true,
                            )
                            onComplete?.invoke()
                        }
                    }
                }
            }
        }

        if (config.groupSubsequentCalls) {
            recentsHelper.getGroupedRecentCalls(existing, limit, processCalls)
        } else {
            recentsHelper.getRecentCalls(existing, limit, processCalls)
        }
    }

    private fun filterPrivateCalls(calls: List<RecentCall>, privateContacts: List<Contact>): List<RecentCall> {
        return if (SMT_PRIVATE in baseConfig.ignoredContactSources) {
            val privateNumbers = privateContacts.flatMap { it.phoneNumbers }.map { it.value }.toSet()
            calls.filterNot { it.phoneNumber in privateNumbers }
        } else {
            calls
        }
    }

    private fun enrichCallNames(
        calls: List<RecentCall>,
        contacts: List<Contact>,
        privateContacts: List<Contact>,
    ): List<RecentCall> {
        val contactsWithNumbers = contacts.filter { it.phoneNumbers.isNotEmpty() }
        return calls.map { call ->
            if (call.phoneNumber == call.name) {
                val privateContact = privateContacts.firstOrNull { it.doesContainPhoneNumber(call.phoneNumber) }
                val contact = contactsWithNumbers.firstOrNull {
                    it.phoneNumbers.first().normalizedNumber == call.phoneNumber
                }
                val resolvedName = privateContact?.getNameToDisplay() ?: contact?.getNameToDisplay()
                if (resolvedName != null) {
                    call.copy(
                        name = resolvedName,
                        groupedCalls = call.groupedCalls
                            ?.map { it.copy(name = resolvedName) }
                            ?.toMutableList()
                            ?.ifEmpty { null },
                    )
                } else {
                    call
                }
            } else {
                call
            }
        }
    }

    private fun openFilterSourcesSheet() {
        val helper = ContactsHelper(this)
        helper.getContactSources { sources ->
            helper.getContacts(getAll = true, showOnlyContactsWithNumbers = true) { allContacts ->
                val combined = ArrayList(allContacts)
                val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
                combined.addAll(MyContactsContentProvider.getContacts(this, privateCursor))
                val withCounts = sources.map { source ->
                    source.copy(count = combined.count { it.source == source.name })
                }
                val visibleIds = getVisibleContactSources().toSet()
                runOnUiThread {
                    activeModal = MainModal.Filter(sources = withCounts, selectedIds = visibleIds)
                }
            }
        }
    }

    private fun deleteCalls(calls: List<RecentCall>) {
        val idsToRemove = ArrayList<Int>()
        calls.forEach { call ->
            idsToRemove.add(call.id)
            call.groupedCalls?.mapTo(idsToRemove) { it.id }
        }
        recentsHelper.removeRecentCalls(idsToRemove) {
            runOnUiThread {
                uiState = uiState.copy(recentCalls = removeCalls(uiState.recentCalls, idsToRemove.toSet()))
                refreshRecents(loadAll = true, invalidate = false)
            }
        }
    }

    private fun blockCallNumbers(calls: List<RecentCall>) {
        // The Missed filter passes rows that hold only part of a group, so match by number, not by row.
        val numbers = calls.filterNot { it.isUnknownNumber }.map { it.phoneNumber }.toSet()
        ensureBackgroundThread {
            numbers.forEach { addBlockedNumber(it) }
            runOnUiThread {
                val remaining = uiState.recentCalls.filterNot { row ->
                    val members = row.groupedCalls ?: listOf(row)
                    !row.isUnknownNumber && members.any { it.phoneNumber in numbers }
                }
                uiState = uiState.copy(recentCalls = remaining)
            }
        }
    }

    private fun deleteContacts(contacts: List<Contact>) {
        val rawIds = ArrayList(contacts.map { it.rawId })
        SimpleContactsHelper(this).deleteContactRawIDs(rawIds) {
            runOnUiThread {
                refreshContactsAndFavorites()
            }
        }
    }

    @SuppressLint("NewApi")
    private fun createContactShortcut(contact: Contact, phoneNumber: String) {
        val manager = shortcutManager
        if (manager.isRequestPinShortcutSupported) {
            SimpleContactsHelper(this).getShortcutImage(contact.photoUri, contact.getNameToDisplay()) { image ->
                runOnUiThread {
                    handlePermission(PERMISSION_CALL_PHONE) { hasCallPerm ->
                        val action = if (hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL
                        val shortcutIntent = Intent(action).apply {
                            data = Uri.fromParts("tel", phoneNumber, null)
                        }
                        val shortcut = ShortcutInfo.Builder(this, contact.hashCode().toString())
                            .setShortLabel(contact.getNameToDisplay())
                            .setIcon(Icon.createWithBitmap(image))
                            .setIntent(shortcutIntent)
                            .build()
                        manager.requestPinShortcut(shortcut, null)
                    }
                }
            }
        }
    }

    private fun sortFavoritesByCustomOrder(favorites: List<Contact>): List<Contact> {
        val favoritesOrder = config.favoritesContactsOrder
        if (favoritesOrder.isEmpty()) return favorites
        val orderList = Converters().jsonToStringList(favoritesOrder)
        val indexMap = orderList.withIndex().associate { it.value to it.index }
        return favorites.sortedBy { indexMap[it.contactId.toString()] ?: Int.MAX_VALUE }
    }

    private fun formatNumberForDisplay(number: String): String {
        return number.toDisplayPhoneNumber(uiState.formatPhoneNumbers)
    }

    private fun RecentCall.getDisplayName(): String {
        return if (name == phoneNumber) formatNumberForDisplay(name) else name
    }

    private fun findContactByCall(recentCall: RecentCall): Contact? {
        return cachedContacts.find {
            it.name == recentCall.name && it.doesHavePhoneNumber(recentCall.phoneNumber)
        }
    }

    private fun computeVisibleTabs(): List<MainTab> {
        val mask = config.showTabs
        val list = MainTab.entries.filter { mask and it.mask != 0 }
        return list.ifEmpty { MainTab.entries }
    }

    private fun computeInitialTabIndex(tabs: List<MainTab>): Int {
        if (intent.action == Intent.ACTION_VIEW && MainTab.RECENTS in tabs) {
            return tabs.indexOf(MainTab.RECENTS)
        }
        return when (config.defaultTab) {
            TAB_LAST_USED -> config.lastUsedViewPagerPage.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
            TAB_CONTACTS -> tabs.indexOf(MainTab.CONTACTS).takeIf { it >= 0 } ?: 0
            TAB_FAVORITES -> tabs.indexOf(MainTab.FAVORITES).takeIf { it >= 0 } ?: 0
            TAB_CALL_HISTORY -> tabs.indexOf(MainTab.RECENTS).takeIf { it >= 0 } ?: 0
            else -> 0
        }
    }

    private fun launchDialpad() {
        startActivity(Intent(applicationContext, DialpadActivity::class.java))
    }

    private fun launchSettings() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SettingsActivity::class.java))
    }

    private fun launchAbout() {
        startActivity(Intent(this, AboutActivity::class.java))
    }

    @SuppressLint("NewApi")
    private fun checkShortcuts() {
        val appIconColor = config.appIconColor
        if (isNougatMR1Plus() && config.lastHandledShortcutColor != appIconColor) {
            try {
                val label = getString(R.string.dialpad)
                val drawable = resources.getDrawable(R.drawable.shortcut_dialpad, theme)
                (drawable as LayerDrawable)
                    .findDrawableByLayerId(R.id.shortcut_dialpad_background)
                    .applyColorFilter(appIconColor)
                val bmp = drawable.convertToBitmap()
                val shortcutIntent = Intent(this, DialpadActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                }
                val launchDialpad = ShortcutInfo.Builder(this, "launch_dialpad")
                    .setShortLabel(label)
                    .setLongLabel(label)
                    .setIcon(Icon.createWithBitmap(bmp))
                    .setIntent(shortcutIntent)
                    .build()
                shortcutManager.dynamicShortcuts = listOf(launchDialpad)
                config.lastHandledShortcutColor = appIconColor
            } catch (_: Exception) {
            }
        }
    }
}
