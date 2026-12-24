package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.LocalPrefsState
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.screens.AiVaultScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.UniHorizonThemeTokens
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiToastEvent
import kotlinx.coroutines.launch

enum class AppTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    MATCHES("matches", Icons.Rounded.Explore, Icons.Outlined.Explore),
    PROFILE("profile", Icons.Rounded.Person, Icons.Outlined.Person),
    AI_VAULT("ai_vault", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TRACKER("tracker", Icons.Rounded.TrackChanges, Icons.Outlined.TrackChanges),
    SETTINGS("settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun MainScaffold(
    viewModel: MainViewModel,
    prefs: LocalPrefsState,
    userEmail: String?,
    userDisplayName: String?,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSaveGithubUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = UniHorizonThemeTokens.strings
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.MATCHES) }

    val universities by viewModel.universities.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isSyncedRemote by viewModel.catalogSyncedRemote.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedVaultUniId by viewModel.selectedVaultUniId.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val profileUiState by viewModel.profileState.collectAsStateWithLifecycle()
    val appsUiState by viewModel.applicationsState.collectAsStateWithLifecycle()
    val vaultUiState by viewModel.vaultState.collectAsStateWithLifecycle()

    val profile = (profileUiState as? UiState.Success)?.data
    val applications = (appsUiState as? UiState.Success)?.data.orEmpty()
    val vaultEntries = (vaultUiState as? UiState.Success)?.data.orEmpty()

    val matchItems = remember(universities, profile, applications, selectedFilter, searchQuery) {
        viewModel.buildMatches(universities, profile, applications, selectedFilter, searchQuery)
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                UiToastEvent.ProfileSaved -> strings.profileSavedToast
                UiToastEvent.TrackerUpdated -> strings.trackerUpdatedToast
                UiToastEvent.TrackerRemoved -> strings.trackerRemovedToast
                UiToastEvent.TrackerCleared -> strings.trackerClearedToast
                UiToastEvent.VaultSaved -> strings.draftSavedToast
                UiToastEvent.CacheCleared -> strings.cacheClearedToast
                is UiToastEvent.SyncSuccess -> strings.syncSuccessToast(event.count)
                UiToastEvent.SyncFallback -> strings.syncFallbackToast
                UiToastEvent.SaveError -> strings.saveErrorToast
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back gesture from secondary tabs returns to Matches tab
    BackHandler(enabled = currentTab != AppTab.MATCHES) {
        currentTab = AppTab.MATCHES
    }

    val openPortal: (String) -> Unit = { rawUrl ->
        if (rawUrl.isNotBlank()) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))
                context.startActivity(intent)
            } catch (_: Exception) {
                scope.launch { snackbarHostState.showSnackbar(strings.couldNotOpenLink) }
            }
        }
    }

    fun tabLabel(tab: AppTab): String = when (tab) {
        AppTab.MATCHES -> strings.tabMatches
        AppTab.PROFILE -> strings.tabProfile
        AppTab.AI_VAULT -> strings.tabAiVault
        AppTab.TRACKER -> strings.tabTracker
        AppTab.SETTINGS -> strings.tabSettings
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val mainContent: @Composable (Modifier) -> Unit = { mod ->
            Box(
                modifier = mod
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Crossfade(
                    targetState = currentTab,
                    label = "tab_crossfade",
                    modifier = Modifier.widthIn(max = 760.dp)
                ) { tab ->
                    when (tab) {
                        AppTab.MATCHES -> MatchesScreen(
                            items = matchItems,
                            selectedFilter = selectedFilter,
                            searchQuery = searchQuery,
                            isSyncedRemote = isSyncedRemote,
                            onFilterSelected = viewModel::setFilter,
                            onSearchChange = viewModel::setSearchQuery,
                            onToggleSave = viewModel::toggleSaveUniversity,
                            onOpenPortal = openPortal,
                            onOpenInVault = { uni ->
                                viewModel.selectVaultUniversity(uni.id)
                                currentTab = AppTab.AI_VAULT
                            }
                        )
                        AppTab.PROFILE -> ProfileScreen(
                            profile = profile,
                            defaultUserName = userDisplayName.orEmpty(),
                            onSaveProfile = viewModel::saveProfile
                        )
                        AppTab.AI_VAULT -> AiVaultScreen(
                            savedApplications = applications,
                            universities = universities,
                            vaultEntries = vaultEntries,
                            profile = profile,
                            selectedUniId = selectedVaultUniId,
                            aiState = aiState,
                            onSelectUni = viewModel::selectVaultUniversity,
                            onGenerateAi = { target, uni, lang, letter, cv, checklist ->
                                viewModel.generateWithAi(target, uni, profile, lang, letter, cv, checklist)
                            },
                            onSaveVault = viewModel::saveVaultEntry,
                            onCopiedToast = {
                                scope.launch { snackbarHostState.showSnackbar(strings.copiedToast) }
                            },
                            onGoToMatches = { currentTab = AppTab.MATCHES }
                        )
                        AppTab.TRACKER -> TrackerScreen(
                            applications = applications,
                            onUpdateEntry = viewModel::updateTrackerEntry,
                            onDeleteEntry = viewModel::deleteApplication,
                            onOpenPortal = openPortal,
                            onOpenInVault = { uniId ->
                                viewModel.selectVaultUniversity(uniId)
                                currentTab = AppTab.AI_VAULT
                            },
                            onGoToMatches = { currentTab = AppTab.MATCHES }
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            userEmail = userEmail,
                            userDisplayName = userDisplayName,
                            prefs = prefs,
                            isSyncing = isSyncing,
                            onSelectLanguage = onSelectLanguage,
                            onSelectTheme = onSelectTheme,
                            onSaveGithubUrl = onSaveGithubUrl,
                            onRefreshFromGithub = viewModel::refreshFromGithub,
                            onClearCache = viewModel::clearCatalogCache,
                            onClearAllTracker = viewModel::clearAllApplications,
                            onSignOut = {
                                performSignOut(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                    }
                }
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                    mainContent(Modifier.weight(1f))
                }
            } else {
                mainContent(Modifier.padding(innerPadding))
            }
        }
    }
}
