package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.model.Poem
import com.example.ui.navigation.AboutRoute
import com.example.ui.navigation.CardStudioRoute
import com.example.ui.navigation.CreateHubRoute
import com.example.ui.navigation.ExploreRoute
import com.example.ui.navigation.FavoritesRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.PoemDetailRoute
import com.example.ui.navigation.PrivacyPolicyRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SplashRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CardStudioScreen
import com.example.ui.screens.CreateHubScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PoemDetailScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MRDevilPoetryTheme
import com.example.ui.viewmodel.GeminiViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.worker.NotificationHelper

private data class TopNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: Any,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkPoemId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkPoemId = intent?.getStringExtra(NotificationHelper.EXTRA_POEM_ID)

        setContent {
            val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)
            val geminiViewModel: GeminiViewModel = viewModel(factory = GeminiViewModel.Factory)
            val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()

            MRDevilPoetryTheme(themeMode = preferences.appThemeMode) {
                MRDevilPoetryRoot(
                    mainViewModel = mainViewModel,
                    geminiViewModel = geminiViewModel,
                    pendingPoemId = pendingDeepLinkPoemId,
                    onConsumePendingPoem = { pendingDeepLinkPoemId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(NotificationHelper.EXTRA_POEM_ID)?.let {
            pendingDeepLinkPoemId = it
        }
    }
}

@Composable
private fun MRDevilPoetryRoot(
    mainViewModel: MainViewModel,
    geminiViewModel: GeminiViewModel,
    pendingPoemId: String?,
    onConsumePendingPoem: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val allPoems by mainViewModel.allPoems.collectAsStateWithLifecycle()
    val poemOfTheDay by mainViewModel.poemOfTheDay.collectAsStateWithLifecycle()
    val trendingPoems by mainViewModel.trendingPoems.collectAsStateWithLifecycle()
    val latestPoems by mainViewModel.latestPoems.collectAsStateWithLifecycle()
    val continueReadingPoems by mainViewModel.continueReadingPoems.collectAsStateWithLifecycle()
    val explorePoems by mainViewModel.explorePoems.collectAsStateWithLifecycle()
    val favorites by mainViewModel.favoritePoems.collectAsStateWithLifecycle()
    val userCreated by mainViewModel.userCreatedPoems.collectAsStateWithLifecycle()
    val collections by mainViewModel.collections.collectAsStateWithLifecycle()
    val recentSearches by mainViewModel.recentSearches.collectAsStateWithLifecycle()
    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by mainViewModel.searchResults.collectAsStateWithLifecycle()
    val selectedCategory by mainViewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedType by mainViewModel.selectedType.collectAsStateWithLifecycle()
    val sortOrder by mainViewModel.sortOrder.collectAsStateWithLifecycle()
    val isInitialLoading by mainViewModel.isInitialLoading.collectAsStateWithLifecycle()
    val syncState by mainViewModel.syncState.collectAsStateWithLifecycle()
    val hasApiKey by mainViewModel.hasApiKey.collectAsStateWithLifecycle()
    val isTestingKey by mainViewModel.isTestingKey.collectAsStateWithLifecycle()
    val keyTestMessage by mainViewModel.keyTestMessage.collectAsStateWithLifecycle()
    val geminiState by geminiViewModel.uiState.collectAsStateWithLifecycle()

    var createInitialTab by remember { mutableIntStateOf(0) }

    val topLevelItems = remember {
        listOf(
            TopNavItem("Home", Icons.Filled.Home, Icons.Outlined.Home, HomeRoute, "nav_home"),
            TopNavItem("Explore", Icons.Filled.Explore, Icons.Outlined.Explore, ExploreRoute(), "nav_explore"),
            TopNavItem("Studio", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, CreateHubRoute, "nav_create"),
            TopNavItem("Favorites", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, FavoritesRoute, "nav_favorites"),
            TopNavItem("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, SettingsRoute, "nav_settings")
        )
    }

    val showBottomOrRailNav = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<ExploreRoute>() ||
            dest.hasRoute<CreateHubRoute>() ||
            dest.hasRoute<FavoritesRoute>() ||
            dest.hasRoute<SettingsRoute>()
    } ?: false

    val isSelectedTopLevel: (Any) -> Boolean = { route ->
        when (route) {
            is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
            is ExploreRoute -> currentDestination?.hasRoute<ExploreRoute>() == true
            is CreateHubRoute -> currentDestination?.hasRoute<CreateHubRoute>() == true
            is FavoritesRoute -> currentDestination?.hasRoute<FavoritesRoute>() == true
            is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
            else -> false
        }
    }

    val navigateTopLevel: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(HomeRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showBottomOrRailNav && useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    topLevelItems.forEach { item ->
                        val selected = isSelectedTopLevel(item.route)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label, maxLines = 1) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (showBottomOrRailNav && !useRail) {
                    WindowInsets.safeDrawing
                } else {
                    WindowInsets.safeDrawing
                },
                bottomBar = {
                    if (showBottomOrRailNav && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            topLevelItems.forEach { item ->
                                val selected = isSelectedTopLevel(item.route)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.route is CreateHubRoute) {
                                            createInitialTab = 0
                                        }
                                        navigateTopLevel(item.route)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = SplashRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable<SplashRoute> {
                        SplashScreen(
                            onSplashComplete = {
                                val deepId = pendingPoemId
                                navController.navigate(HomeRoute) {
                                    popUpTo(SplashRoute) { inclusive = true }
                                }
                                if (!deepId.isNullOrBlank()) {
                                    onConsumePendingPoem()
                                    navController.navigate(PoemDetailRoute(deepId))
                                }
                            }
                        )
                    }

                    composable<HomeRoute> {
                        HomeScreen(
                            poemOfTheDay = poemOfTheDay,
                            trendingPoems = trendingPoems,
                            latestPoems = latestPoems,
                            continueReadingPoems = continueReadingPoems,
                            isInitialLoading = isInitialLoading,
                            syncState = syncState,
                            showRoman = preferences.showRomanUrdu,
                            onRefresh = { mainViewModel.syncPoetry(showNotificationIfAdded = true) },
                            onDismissSyncError = { mainViewModel.dismissSyncState() },
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onOpenCategory = { category ->
                                mainViewModel.selectExploreCategory(category)
                                navigateTopLevel(ExploreRoute(category))
                            },
                            onOpenPoem = { id -> navController.navigate(PoemDetailRoute(id)) },
                            onOpenAiGenerator = {
                                createInitialTab = 1
                                navigateTopLevel(CreateHubRoute)
                            },
                            onToggleFavorite = { id -> mainViewModel.toggleFavorite(id) }
                        )
                    }

                    composable<ExploreRoute> { entry ->
                        val args = entry.toRoute<ExploreRoute>()
                        if (args.initialCategory != null && selectedCategory == null) {
                            mainViewModel.selectExploreCategory(args.initialCategory)
                        }
                        ExploreScreen(
                            allPoems = allPoems,
                            filteredPoems = explorePoems,
                            selectedCategory = selectedCategory,
                            selectedType = selectedType,
                            sortOrder = sortOrder,
                            showRoman = preferences.showRomanUrdu,
                            onSelectCategory = { mainViewModel.selectExploreCategory(it) },
                            onSelectType = { mainViewModel.selectExploreType(it) },
                            onSelectSort = { mainViewModel.setSortOrder(it) },
                            onOpenPoem = { id -> navController.navigate(PoemDetailRoute(id)) },
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onToggleFavorite = { id -> mainViewModel.toggleFavorite(id) }
                        )
                    }

                    composable<SearchRoute> {
                        SearchScreen(
                            query = searchQuery,
                            results = searchResults,
                            recentSearches = recentSearches,
                            showRoman = preferences.showRomanUrdu,
                            onQueryChange = { mainViewModel.updateSearchQuery(it) },
                            onSubmitSearch = { mainViewModel.saveSearchQuery(it) },
                            onDeleteRecent = { mainViewModel.deleteRecentSearch(it) },
                            onClearRecent = { mainViewModel.clearRecentSearches() },
                            onOpenPoem = { id -> navController.navigate(PoemDetailRoute(id)) },
                            onToggleFavorite = { id -> mainViewModel.toggleFavorite(id) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<CreateHubRoute> {
                        CreateHubScreen(
                            userCreatedPoems = userCreated,
                            hasApiKey = hasApiKey,
                            geminiState = geminiState,
                            moods = geminiViewModel.moods,
                            initialTab = createInitialTab,
                            onSaveCustomPoem = { urdu, roman, category, type, author, openCard ->
                                mainViewModel.saveCustomPoem(urdu, roman, category, type, author) { saved ->
                                    if (openCard) {
                                        navController.navigate(CardStudioRoute(poemId = saved.id))
                                    }
                                }
                            },
                            onDeleteCustomPoem = { id -> mainViewModel.deleteCustomPoem(id) },
                            onOpenPoem = { id -> navController.navigate(PoemDetailRoute(id)) },
                            onOpenCardForPoem = { poem ->
                                navController.navigate(CardStudioRoute(poemId = poem.id))
                            },
                            onOpenCardForGenerated = { sher ->
                                navController.navigate(
                                    CardStudioRoute(
                                        customUrdu = sher.urdu,
                                        customRoman = sher.roman,
                                        customCategory = sher.category,
                                        customType = sher.type,
                                        customAuthor = "MR DEVIL"
                                    )
                                )
                            },
                            onSelectAiCategory = { geminiViewModel.selectCategory(it) },
                            onSelectAiMood = { geminiViewModel.selectMood(it) },
                            onGenerateAi = { geminiViewModel.generate() },
                            onSaveAiSher = { idx, sher -> geminiViewModel.saveSherToLibrary(idx, sher) },
                            onOpenSettingsForKey = { navigateTopLevel(SettingsRoute) }
                        )
                    }

                    composable<FavoritesRoute> {
                        FavoritesScreen(
                            favorites = favorites,
                            collections = collections,
                            showRoman = preferences.showRomanUrdu,
                            onCreateCollection = { mainViewModel.createCollection(it) },
                            onDeleteCollection = { mainViewModel.deleteCollection(it) },
                            onOpenPoem = { id -> navController.navigate(PoemDetailRoute(id)) },
                            onToggleFavorite = { id -> mainViewModel.toggleFavorite(id) },
                            onExportFavorites = { mainViewModel.exportFavoritesText() },
                            onExploreClick = { navigateTopLevel(ExploreRoute()) }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            preferences = preferences,
                            hasApiKey = hasApiKey,
                            initialApiKeyValue = mainViewModel.getSavedApiKeyForEdit(),
                            isTestingKey = isTestingKey,
                            keyTestMessage = keyTestMessage,
                            onChangeAppTheme = { mainViewModel.setAppThemeMode(it) },
                            onChangeReadingTheme = { mainViewModel.setReadingTheme(it) },
                            onChangeFontSize = { mainViewModel.setFontSizeSp(it) },
                            onChangeDailyNotification = { enabled, hr, min ->
                                mainViewModel.setDailyNotification(enabled, hr, min)
                            },
                            onChangeSyncNotification = { mainViewModel.setSyncNotificationEnabled(it) },
                            onSavePoetryUrl = { mainViewModel.setPoetrySyncUrl(it) },
                            onSyncNow = { mainViewModel.syncPoetry(showNotificationIfAdded = true) },
                            onSaveApiKey = { mainViewModel.saveApiKey(it) },
                            onRemoveApiKey = { mainViewModel.removeApiKey() },
                            onTestApiKey = { mainViewModel.testApiKey(it) },
                            onClearCache = { mainViewModel.clearCache {} },
                            onExportFavorites = { mainViewModel.exportFavoritesText() },
                            onOpenAbout = { navController.navigate(AboutRoute) },
                            onOpenPrivacyPolicy = { navController.navigate(PrivacyPolicyRoute) }
                        )
                    }

                    composable<PoemDetailRoute> { entry ->
                        val args = entry.toRoute<PoemDetailRoute>()
                        val pagerList = remember(allPoems, args.poemId) {
                            if (allPoems.any { it.id == args.poemId }) allPoems else allPoems
                        }
                        PoemDetailScreen(
                            initialPoemId = args.poemId,
                            poems = pagerList,
                            collections = collections,
                            readingTheme = preferences.readingTheme,
                            fontSizeSp = preferences.fontSizeSp,
                            lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                            showRomanUrdu = preferences.showRomanUrdu,
                            onMarkRead = { mainViewModel.markPoemAsRead(it) },
                            onToggleFavorite = { mainViewModel.toggleFavorite(it) },
                            onAssignToCollection = { id, col -> mainViewModel.assignToCollection(id, col) },
                            onCreateCollection = { mainViewModel.createCollection(it) },
                            onChangeReadingTheme = { mainViewModel.setReadingTheme(it) },
                            onChangeFontSize = { mainViewModel.setFontSizeSp(it) },
                            onChangeLineSpacing = { mainViewModel.setLineSpacingMultiplier(it) },
                            onToggleRomanUrdu = { mainViewModel.setShowRomanUrdu(it) },
                            onOpenCardStudio = { poem ->
                                navController.navigate(CardStudioRoute(poemId = poem.id))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<CardStudioRoute> { entry ->
                        val args = entry.toRoute<CardStudioRoute>()
                        val poem = remember(args, allPoems) {
                            if (args.poemId != null) {
                                allPoems.find { it.id == args.poemId }
                            } else {
                                null
                            } ?: Poem(
                                id = "studio_preview",
                                category = args.customCategory ?: "Zindagi",
                                type = args.customType ?: "2-line sher",
                                urdu = args.customUrdu ?: "",
                                roman = args.customRoman ?: "",
                                author = args.customAuthor ?: "MR DEVIL",
                                dateAdded = "",
                                isFavorite = false
                            )
                        }
                        CardStudioScreen(
                            poem = poem,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AboutRoute> {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }

                    composable<PrivacyPolicyRoute> {
                        PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
