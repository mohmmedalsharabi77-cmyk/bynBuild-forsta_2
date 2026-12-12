package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppPreferences
import com.example.core.ArabicStrings
import com.example.core.EnglishStrings
import com.example.core.LocalAppStrings
import com.example.core.ThemeMode
import com.example.core.UiState
import com.example.core.UserPreferencesManager
import com.example.core.configureAppCheck
import com.example.data.local.ForsatiRoomDatabase
import com.example.data.model.Opportunity
import com.example.data.repository.AiCvRepository
import com.example.data.repository.ForsatiFirestoreRepository
import com.example.data.repository.OpportunityFeedRepository
import com.example.ui.MainViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.OpportunityDetailSheet
import com.example.ui.screens.CvStudioScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.RemoteAndScholarshipsScreen
import com.example.ui.screens.SavedAndAlertsScreen
import com.example.ui.screens.SettingsAndAdminScreen
import com.example.ui.theme.ForsatiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory first call before setContent/ViewModels for Firebase App Check
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            ForsatiAppRoot()
        }
    }
}

@Composable
fun ForsatiAppRoot() {
    val context = LocalContext.current
    val prefsManager = remember(context) { UserPreferencesManager(context.applicationContext) }
    val prefs by prefsManager.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
    val scope = rememberCoroutineScope()

    val isArabic = prefs.language == "ar"
    val strings = if (isArabic) ArabicStrings else EnglishStrings
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val isDark = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = remember(currentDensity, prefs.largeText) {
        if (prefs.largeText) {
            Density(currentDensity.density, currentDensity.fontScale * 1.15f)
        } else {
            currentDensity
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
        LocalDensity provides scaledDensity
    ) {
        ForsatiTheme(darkTheme = isDark, isArabic = isArabic) {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onToggleLanguage = { lang ->
                        scope.launch { prefsManager.setLanguage(lang) }
                    },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                    }
                )
            } else {
                key(user.uid) {
                    ForsatiAuthenticatedShell(
                        user = user,
                        prefsManager = prefsManager
                    )
                }
            }
        }
    }
}

private data class NavTabItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForsatiAuthenticatedShell(
    user: FirebaseUser,
    prefsManager: UserPreferencesManager
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val firestoreRepo = ForsatiFirestoreRepository(db)
                val roomDb = ForsatiRoomDatabase.getInstance(app)
                val feedRepo = OpportunityFeedRepository(roomDb.opportunityDao(), prefsManager)
                val aiRepo = AiCvRepository()
                MainViewModel(
                    currentUser = user,
                    currentUserId = user.uid,
                    firestoreRepo = firestoreRepo,
                    feedRepo = feedRepo,
                    aiCvRepo = aiRepo,
                    prefsManager = prefsManager
                )
            }
        }
    )

    val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val allOpportunities by viewModel.allOpportunities.collectAsStateWithLifecycle()
    val filteredOpportunities by viewModel.filteredOpportunities.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isOfflineCacheOnly by viewModel.isOfflineCacheOnly.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val resumeState by viewModel.resumeState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val adminOpportunitiesState by viewModel.adminOpportunitiesState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val cvAiState by viewModel.cvAiState.collectAsStateWithLifecycle()
    val pitchAiState by viewModel.pitchAiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val bookmarkedIds = remember(bookmarksState) {
        (bookmarksState as? UiState.Success)?.data?.map { it.opportunityId }?.toSet().orEmpty()
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedOpportunity by remember { mutableStateOf<Opportunity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Handle back press on secondary tabs to return to Discover tab first
    BackHandler(enabled = selectedTab != 0 && selectedOpportunity == null) {
        selectedTab = 0
    }

    val navItems = listOf(
        NavTabItem(strings.navDiscover, Icons.Rounded.Work, Icons.Outlined.WorkOutline, "nav_discover"),
        NavTabItem(strings.navRemoteScholarships, Icons.Rounded.Public, Icons.Outlined.Public, "nav_remote"),
        NavTabItem(strings.navCvStudio, Icons.Rounded.Description, Icons.Outlined.Description, "nav_cv"),
        NavTabItem(strings.navSavedAlerts, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_saved"),
        NavTabItem(strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = if (selectedTab == 0) strings.appName else navItems[selectedTab].title,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEachIndexed { index, item ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == index) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.title,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEachIndexed { index, item ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == index) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = { Text(item.title, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> DiscoverScreen(
                            opportunities = filteredOpportunities,
                            filters = filters,
                            bookmarkedIds = bookmarkedIds,
                            isRefreshing = isRefreshing,
                            isOfflineCacheOnly = isOfflineCacheOnly,
                            lastSyncedMillis = prefs.lastSyncedTimestamp,
                            onSearchChange = viewModel::updateSearchQuery,
                            onUpdateFilters = viewModel::updateFilters,
                            onResetFilters = viewModel::resetFilters,
                            onRefresh = viewModel::refreshLiveFeeds,
                            onSelectOpportunity = {
                                viewModel.resetPitchState()
                                selectedOpportunity = it
                            },
                            onToggleBookmark = viewModel::toggleBookmark
                        )
                        1 -> RemoteAndScholarshipsScreen(
                            allOpportunities = allOpportunities,
                            bookmarkedIds = bookmarkedIds,
                            onSelectOpportunity = {
                                viewModel.resetPitchState()
                                selectedOpportunity = it
                            },
                            onToggleBookmark = viewModel::toggleBookmark
                        )
                        2 -> CvStudioScreen(
                            userProfileState = userProfileState,
                            resumeState = resumeState,
                            cvAiState = cvAiState,
                            defaultEmail = user.email.orEmpty(),
                            defaultName = user.displayName.orEmpty(),
                            onSaveProfileAndCv = { fullName, headline, email, phone, city, country, spec, summary, skills, exp, edu, langs, portfolio ->
                                viewModel.saveProfileAndResume(
                                    fullName, headline, email, phone, city, country, spec,
                                    summary, skills, exp, edu, langs, portfolio, strings.savedSuccess
                                )
                            },
                            onRunAiReview = viewModel::runAiCvReview,
                            onSelectPlan = { tier ->
                                viewModel.selectPlanTier(tier, strings.savedSuccess)
                            }
                        )
                        3 -> SavedAndAlertsScreen(
                            bookmarksState = bookmarksState,
                            notificationsState = notificationsState,
                            onSelectOpportunity = {
                                viewModel.resetPitchState()
                                selectedOpportunity = it
                            },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onScanMatchingAlerts = {
                                viewModel.scanForMatchingOpportunities(context, strings.isArabic)
                            },
                            onMarkNotificationRead = viewModel::markNotificationRead
                        )
                        4 -> SettingsAndAdminScreen(
                            userEmail = user.email.orEmpty(),
                            isAdmin = isAdmin,
                            prefs = prefs,
                            adminOpportunitiesState = adminOpportunitiesState,
                            reportsState = reportsState,
                            onSetLanguage = viewModel::setLanguage,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetLargeText = viewModel::setLargeText,
                            onSetAlertsEnabled = viewModel::setAlertsEnabled,
                            onSubmitOpportunity = viewModel::submitNewOpportunity,
                            onModerateOpportunity = viewModel::moderateOpportunity,
                            onUpdateReportStatus = viewModel::updateReportStatus,
                            onDeleteAccount = {
                                viewModel.deleteAccountAndData {
                                    signOutUser(credentialManager, scope)
                                }
                            },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }

        val currentDetail = selectedOpportunity
        if (currentDetail != null) {
            OpportunityDetailSheet(
                opportunity = currentDetail,
                isBookmarked = currentDetail.id in bookmarkedIds,
                pitchAiState = pitchAiState,
                onDismiss = { selectedOpportunity = null },
                onToggleBookmark = {
                    viewModel.toggleBookmark(currentDetail, currentDetail.id in bookmarkedIds)
                },
                onGeneratePitch = {
                    viewModel.generateApplicationPitch(currentDetail)
                },
                onReportFakeJob = { reason, details ->
                    viewModel.submitFakeJobReport(currentDetail, reason, details) {}
                },
                context = context
            )
        }
    }
}
