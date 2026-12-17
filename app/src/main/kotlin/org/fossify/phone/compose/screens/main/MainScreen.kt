package org.fossify.phone.compose.screens.main

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.models.RecentCall

interface MainScreenActions {
    fun onSearchQueryChange(query: String)
    fun onTabSelected(index: Int, tab: MainTab)
    fun onLaunchDialpad()
    fun onLaunchSettings()
    fun onLaunchAbout()
    fun onLaunchMoreApps()
    fun onCreateNewContact()
    fun onClearCallHistory()
    fun onOpenSort(showCustomSorting: Boolean)
    fun onOpenFilter()
    fun onClearSourceFilter()
    fun onOpenViewType()
    fun onOpenColumnCount()
    fun onRequestContactsPermission()
    fun onRequestCallLogPermission()
    fun onRecentCallClick(call: RecentCall)
    fun onRecentAvatarClick(call: RecentCall)
    fun onRecentMoreClick(call: RecentCall)
    fun onContactClick(contact: Contact)
    fun onContactAvatarClick(contact: Contact)
    fun onContactMoreClick(contact: Contact)
    fun onMoveFavorite(fromIndex: Int, toIndex: Int)
    fun onMultiSendSmsCalls(calls: List<RecentCall>)
    fun onMultiBlockCalls(calls: List<RecentCall>)
    fun onMultiDeleteCalls(calls: List<RecentCall>)
    fun onMultiSendSmsContacts(contacts: List<Contact>)
    fun onMultiDeleteContacts(contacts: List<Contact>)
}

@Composable
fun MainScreen(
    state: MainUiState,
    initialTabIndex: Int,
    snackbarHostState: SnackbarHostState,
    actions: MainScreenActions,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val tabs = state.visibleTabs.ifEmpty { listOf(MainTab.CONTACTS, MainTab.FAVORITES, MainTab.RECENTS) }
    val safeInitial = initialTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    var selectedCallIds by remember { mutableStateOf(emptySet<Int>()) }
    var selectedContactIds by remember { mutableStateOf(emptySet<Int>()) }

    val currentTab = tabs.getOrElse(pagerState.currentPage) { tabs.first() }
    val hasSelection = selectedCallIds.isNotEmpty() || selectedContactIds.isNotEmpty()

    LaunchedEffect(pagerState.currentPage) {
        selectedCallIds = emptySet()
        selectedContactIds = emptySet()
        actions.onTabSelected(pagerState.currentPage, currentTab)
    }

    BackHandler(enabled = hasSelection || state.searchQuery.isNotEmpty()) {
        when {
            hasSelection -> {
                selectedCallIds = emptySet()
                selectedContactIds = emptySet()
            }

            state.searchQuery.isNotEmpty() -> actions.onSearchQueryChange("")
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().imePadding()) {
        val isWide = maxWidth >= 600.dp
        val isNarrow = maxWidth < 360.dp

        val tabContent: @Composable (Modifier, Dp) -> Unit = { contentModifier, bottomContentPadding ->
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !hasSelection,
                modifier = contentModifier.fillMaxSize(),
                beyondViewportPageCount = 1,
            ) { page ->
                val tab = tabs[page]
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val constrainedModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)

                    when (tab) {
                        MainTab.CONTACTS -> ContactsTabContent(
                            state = state,
                            selectedContactIds = selectedContactIds,
                            onContactClick = { contact ->
                                if (selectedContactIds.isNotEmpty()) {
                                    selectedContactIds = toggleSelection(selectedContactIds, contact.rawId)
                                } else {
                                    actions.onContactClick(contact)
                                }
                            },
                            onContactLongClick = { contact ->
                                selectedContactIds = toggleSelection(selectedContactIds, contact.rawId)
                            },
                            onAvatarClick = actions::onContactAvatarClick,
                            onMoreClick = actions::onContactMoreClick,
                            onCreateContact = actions::onCreateNewContact,
                            onRequestPermission = actions::onRequestContactsPermission,
                            bottomContentPadding = bottomContentPadding,
                            modifier = constrainedModifier,
                        )

                        MainTab.FAVORITES -> FavoritesTabContent(
                            state = state,
                            selectedContactIds = selectedContactIds,
                            onContactClick = { contact ->
                                if (selectedContactIds.isNotEmpty()) {
                                    selectedContactIds = toggleSelection(selectedContactIds, contact.rawId)
                                } else {
                                    actions.onContactClick(contact)
                                }
                            },
                            onContactLongClick = { contact ->
                                selectedContactIds = toggleSelection(selectedContactIds, contact.rawId)
                            },
                            onAvatarClick = actions::onContactAvatarClick,
                            onMoreClick = actions::onContactMoreClick,
                            onMoveFavorite = actions::onMoveFavorite,
                            onRequestPermission = actions::onRequestContactsPermission,
                            bottomContentPadding = bottomContentPadding,
                            modifier = constrainedModifier,
                        )

                        MainTab.RECENTS -> RecentsTabContent(
                            state = state,
                            selectedCallIds = selectedCallIds,
                            onCallClick = { call ->
                                if (selectedCallIds.isNotEmpty()) {
                                    selectedCallIds = toggleSelection(selectedCallIds, call.id)
                                } else {
                                    actions.onRecentCallClick(call)
                                }
                            },
                            onCallLongClick = { call ->
                                selectedCallIds = toggleSelection(selectedCallIds, call.id)
                            },
                            onAvatarClick = actions::onRecentAvatarClick,
                            onMoreClick = actions::onRecentMoreClick,
                            onRequestPermission = actions::onRequestCallLogPermission,
                            bottomContentPadding = bottomContentPadding,
                            modifier = constrainedModifier,
                        )
                    }
                }
            }
        }

        val showNavigation = !hasSelection && !imeVisible
        val topBar: @Composable () -> Unit = {
            AnimatedContent(targetState = hasSelection, label = "TopBarTransition") { selecting ->
                if (selecting) {
                    SelectionTopBar(
                        selectedCount = if (currentTab == MainTab.RECENTS) {
                            selectedCallIds.size
                        } else {
                            selectedContactIds.size
                        },
                        onClearSelection = {
                            selectedCallIds = emptySet()
                            selectedContactIds = emptySet()
                        },
                        onSelectAll = {
                            when (currentTab) {
                                MainTab.RECENTS -> {
                                    selectedCallIds = buildRecentsDayGroups(
                                        context, state.recentCalls, state.searchQuery,
                                    )
                                        .flatMap { it.calls }
                                        .filterNot { it.isUnknownNumber }
                                        .map { it.id }
                                        .toSet()
                                }

                                MainTab.FAVORITES -> {
                                    selectedContactIds = filterFavorites(state.favorites, state.searchQuery)
                                        .map { it.rawId }
                                        .toSet()
                                }

                                MainTab.CONTACTS -> {
                                    selectedContactIds = filterContacts(state.contacts, state.searchQuery)
                                        .map { it.rawId }
                                        .toSet()
                                }
                            }
                        },
                    )
                } else {
                    ExpressiveSearchTopBar(
                        query = state.searchQuery,
                        currentTab = currentTab,
                        favoritesViewType = state.favoritesViewType,
                        isGooglePlayBuild = state.isGooglePlayBuild,
                        onQueryChange = actions::onSearchQueryChange,
                        onClearCallHistory = actions::onClearCallHistory,
                        onCreateNewContact = actions::onCreateNewContact,
                        onSort = { actions.onOpenSort(currentTab == MainTab.FAVORITES) },
                        onFilter = actions::onOpenFilter,
                        onChangeViewType = actions::onOpenViewType,
                        onColumnCount = actions::onOpenColumnCount,
                        onSettings = actions::onLaunchSettings,
                        onAbout = actions::onLaunchAbout,
                        onMoreApps = actions::onLaunchMoreApps,
                    )
                }
            }
        }

        val header: @Composable () -> Unit = {
            Column {
                topBar()
                if (state.sourcesFiltered && currentTab != MainTab.RECENTS) {
                    TextButton(
                        onClick = actions::onClearSourceFilter,
                        enabled = !hasSelection,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Icon(Icons.Rounded.FilterList, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.show_all_sources))
                    }
                }
            }
        }

        val selectionBar: @Composable () -> Unit = {
            if (hasSelection) {
                SelectionToolbar(
                    onSendSms = {
                        if (currentTab == MainTab.RECENTS) {
                            val selected = state.recentCalls.filter { it.id in selectedCallIds }
                            selectedCallIds = emptySet()
                            actions.onMultiSendSmsCalls(selected)
                        } else {
                            val source = if (currentTab == MainTab.FAVORITES) state.favorites else state.contacts
                            val selected = source.filter { it.rawId in selectedContactIds }
                            selectedContactIds = emptySet()
                            actions.onMultiSendSmsContacts(selected)
                        }
                    },
                    onBlock = if (currentTab == MainTab.RECENTS) {
                        {
                            val selected = state.recentCalls.filter { it.id in selectedCallIds }
                            selectedCallIds = emptySet()
                            actions.onMultiBlockCalls(selected)
                        }
                    } else {
                        null
                    },
                    onDelete = if (currentTab != MainTab.FAVORITES) {
                        {
                            if (currentTab == MainTab.RECENTS) {
                                val selected = state.recentCalls.filter { it.id in selectedCallIds }
                                selectedCallIds = emptySet()
                                actions.onMultiDeleteCalls(selected)
                            } else {
                                val selected = state.contacts.filter { it.rawId in selectedContactIds }
                                selectedContactIds = emptySet()
                                actions.onMultiDeleteContacts(selected)
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        }

        val snackbarHost: @Composable () -> Unit = {
            if (!imeVisible) SnackbarHost(snackbarHostState)
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (showNavigation && tabs.size > 1) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        header = {
                            Spacer(modifier = Modifier.height(8.dp))
                            FloatingActionButton(
                                onClick = actions::onLaunchDialpad,
                                shape = RoundedCornerShape(18.dp),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dialpad,
                                    contentDescription = stringResource(R.string.dialpad),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        },
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val selected = pagerState.currentPage == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                    topBar = header,
                    bottomBar = selectionBar,
                    snackbarHost = snackbarHost,
                    floatingActionButton = {
                        if (showNavigation && tabs.size <= 1) {
                            DialpadFab(onClick = actions::onLaunchDialpad)
                        }
                    },
                ) { innerPadding ->
                    tabContent(
                        Modifier.padding(top = innerPadding.calculateTopPadding()),
                        innerPadding.calculateBottomPadding(),
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.surface,
                topBar = header,
                snackbarHost = snackbarHost,
                floatingActionButton = {
                    if (showNavigation) DialpadFab(onClick = actions::onLaunchDialpad)
                },
                bottomBar = {
                    selectionBar()
                    if (showNavigation && tabs.size > 1) {
                        FloatingBottomNavigationBar(
                            tabs = tabs,
                            activeTabIndex = pagerState.targetPage,
                            isNarrow = isNarrow,
                            onTabClick = { index ->
                                if (index != pagerState.currentPage || pagerState.isScrollInProgress) {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                            },
                        )
                    }
                },
            ) { innerPadding ->
                tabContent(
                    Modifier.padding(top = innerPadding.calculateTopPadding()),
                    innerPadding.calculateBottomPadding(),
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomNavigationBar(
    tabs: List<MainTab>,
    activeTabIndex: Int,
    isNarrow: Boolean,
    onTabClick: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val dockShape = CircleShape
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(bottomInsets)
            .padding(
                horizontal = if (isNarrow) 12.dp else 24.dp,
                vertical = if (landscape) 4.dp else 12.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        ShortNavigationBar(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .shadow(6.dp, dockShape)
                .clip(dockShape)
                .border(BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.24f)), dockShape)
                .wrapContentWidth(),
            containerColor = colors.surfaceContainerHighest,
            contentColor = colors.onSurface,
            windowInsets = WindowInsets(0),
            arrangement = ShortNavigationBarArrangement.EqualWeight,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == activeTabIndex
                val (indicatorColor, selectedContentColor) = tabAccent(tab)
                ShortNavigationBarItem(
                    selected = selected,
                    onClick = { onTabClick(index) },
                    icon = {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = null,
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(tab.labelRes),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
                        )
                    },
                    iconPosition = if (landscape) NavigationItemIconPosition.Start else NavigationItemIconPosition.Top,
                    colors = ShortNavigationBarItemDefaults.colors(
                        selectedIconColor = selectedContentColor,
                        selectedTextColorTopIconPosition = colors.onSurface,
                        selectedTextColorStartIconPosition = selectedContentColor,
                        selectedIndicatorColor = indicatorColor,
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
private fun tabAccent(tab: MainTab) = with(MaterialTheme.colorScheme) {
    when (tab) {
        MainTab.CONTACTS -> primary to onPrimary
        MainTab.FAVORITES -> secondary to onSecondary
        MainTab.RECENTS -> tertiary to onTertiary
    }
}

@Composable
private fun DialpadFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LargeFloatingActionButton(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
        modifier = modifier.size(68.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Dialpad,
            contentDescription = stringResource(R.string.dialpad),
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun ExpressiveSearchTopBar(
    query: String,
    currentTab: MainTab,
    favoritesViewType: Int,
    isGooglePlayBuild: Boolean,
    onQueryChange: (String) -> Unit,
    onClearCallHistory: () -> Unit,
    onCreateNewContact: () -> Unit,
    onSort: () -> Unit,
    onFilter: () -> Unit,
    onChangeViewType: () -> Unit,
    onColumnCount: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val searchLabel = stringResource(R.string.search)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .height(56.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = searchLabel,
                            modifier = Modifier.clearAndSetSemantics {},
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = searchLabel },
                    )
                }

                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.clear_input),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    if (currentTab == MainTab.CONTACTS) {
                        IconButton(onClick = onCreateNewContact) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = stringResource(R.string.create_new_contact),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = MaterialTheme.shapes.large,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            if (currentTab == MainTab.RECENTS) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.clear_call_history)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onClearCallHistory()
                                    },
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.sort_by)) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSort()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.filter)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.FilterList, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onFilter()
                                    },
                                )
                            }

                            if (currentTab == MainTab.FAVORITES) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.change_view_type)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.GridView, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onChangeViewType()
                                    },
                                )
                                if (favoritesViewType == VIEW_TYPE_GRID) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.column_count)) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.ViewColumn, contentDescription = null)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onColumnCount()
                                        },
                                    )
                                }
                            }

                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSettings()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.about)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Info, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAbout()
                                },
                            )
                            if (isGooglePlayBuild) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.more_fossify_apps)) },
                                    onClick = {
                                        menuExpanded = false
                                        onMoreApps()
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

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClearSelection) {
                Icon(Icons.Rounded.Close, stringResource(R.string.cancel))
            }
            Text(
                text = selectedCount.toString(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSelectAll) {
                Icon(Icons.Rounded.SelectAll, stringResource(R.string.select_all))
            }
        }
    }
}

@Composable
private fun SelectionToolbar(
    onSendSms: () -> Unit,
    onBlock: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    Box(
        modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Row(modifier = Modifier.padding(4.dp)) {
                IconButton(onClick = onSendSms) {
                    Icon(
                        imageVector = Icons.Rounded.Sms,
                        contentDescription = stringResource(R.string.send_sms),
                    )
                }
                if (onBlock != null) {
                    IconButton(onClick = onBlock) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = stringResource(R.string.block_number),
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.delete),
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector {
    return when (tab) {
        MainTab.CONTACTS -> if (selected) Icons.Rounded.Contacts else Icons.Outlined.Contacts
        MainTab.FAVORITES -> if (selected) Icons.Rounded.Star else Icons.Outlined.StarOutline
        MainTab.RECENTS -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    }
}

private fun toggleSelection(current: Set<Int>, id: Int): Set<Int> {
    return if (id in current) current - id else current + id
}
