package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ContentType
import com.example.data.MediaPlaybackItem
import com.example.data.SmartTvRepository
import com.example.data.UiState
import com.example.data.signOutUser
import com.example.ui.SmartTvViewModel
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.SeriesScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MySmartTvTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    LIVE("Live TV", Icons.Rounded.LiveTv, Icons.Outlined.LiveTv),
    MOVIES("Movies", Icons.Rounded.Movie, Icons.Outlined.Movie),
    SERIES("Series", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary),
    ACCOUNT("Account", Icons.Rounded.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MySmartTvTheme {
                MySmartTvApp()
            }
        }
    }
}

@Composable
private fun MySmartTvApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: SmartTvViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        SmartTvViewModel(SmartTvRepository(db), uid)
                    }
                }
            )
            AuthenticatedSmartTvShell(
                viewModel = viewModel,
                fallbackEmail = user.email.orEmpty(),
                fallbackName = user.displayName ?: "Viewer"
            )
        }
    }
}

@Composable
private fun AuthenticatedSmartTvShell(
    viewModel: SmartTvViewModel,
    fallbackEmail: String,
    fallbackName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showAdminPanel by rememberSaveable { mutableStateOf(false) }

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val watchHistoryState by viewModel.watchHistory.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favorites.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val moviesState by viewModel.moviesState.collectAsStateWithLifecycle()
    val seriesState by viewModel.seriesState.collectAsStateWithLifecycle()
    val bannersState by viewModel.bannersState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()

    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val selectedMovie by viewModel.selectedMovie.collectAsStateWithLifecycle()
    val selectedSeries by viewModel.selectedSeries.collectAsStateWithLifecycle()
    val seriesEpisodes by viewModel.seriesEpisodes.collectAsStateWithLifecycle()
    val episodesLoading by viewModel.episodesLoading.collectAsStateWithLifecycle()

    val channels = remember(channelsState) { viewModel.effectiveChannels(channelsState) }
    val movies = remember(moviesState) { viewModel.effectiveMovies(moviesState) }
    val series = remember(seriesState) { viewModel.effectiveSeries(seriesState) }
    val banners = remember(bannersState) { viewModel.effectiveBanners(bannersState) }
    val categories = remember(categoriesState) { viewModel.effectiveCategories(categoriesState) }

    val profile = (profileState as? UiState.Success)?.data
    val watchHistory = (watchHistoryState as? UiState.Success)?.data.orEmpty()
    val favorites = (favoritesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back from secondary tabs returns to Home
    if (activeTab != MainTab.HOME && activePlayback == null && !showAdminPanel) {
        BackHandler { activeTab = MainTab.HOME }
    }

    if (activePlayback != null) {
        VideoPlayerScreen(
            playbackItem = activePlayback!!,
            channels = channels,
            onSwitchChannel = { ch ->
                viewModel.playItem(
                    MediaPlaybackItem(
                        contentId = ch.id,
                        contentType = ContentType.CHANNEL,
                        title = ch.title,
                        subtitle = "CH ${ch.number} • ${ch.category} • ${ch.qualityLabel}",
                        streamUrl = ch.streamUrl,
                        thumbnailKey = ch.thumbnailKey,
                        liveStream = true
                    )
                )
            },
            onSaveProgress = { item, pos, dur ->
                viewModel.savePlaybackProgress(item, pos, dur)
            },
            onBack = { viewModel.closePlayer() }
        )
        return
    }

    if (showAdminPanel && isAdmin) {
        AdminPanelScreen(
            channels = (channelsState as? UiState.Success)?.data?.ifEmpty { channels } ?: channels,
            movies = (moviesState as? UiState.Success)?.data?.ifEmpty { movies } ?: movies,
            series = (seriesState as? UiState.Success)?.data?.ifEmpty { series } ?: series,
            banners = (bannersState as? UiState.Success)?.data?.ifEmpty { banners } ?: banners,
            categories = (categoriesState as? UiState.Success)?.data?.ifEmpty { categories } ?: categories,
            users = adminUsers,
            isSeeding = isSeeding,
            onSeedCatalog = { viewModel.seedCatalog() },
            onSaveChannel = { viewModel.saveChannel(it) },
            onDeleteChannel = { viewModel.removeChannel(it) },
            onSaveMovie = { viewModel.saveMovie(it) },
            onDeleteMovie = { viewModel.removeMovie(it) },
            onSaveSeries = { viewModel.saveSeries(it) },
            onDeleteSeries = { viewModel.removeSeries(it) },
            onSaveBanner = { viewModel.saveBanner(it) },
            onDeleteBanner = { viewModel.removeBanner(it) },
            onSaveCategory = { viewModel.saveCategory(it) },
            onDeleteCategory = { viewModel.removeCategory(it) },
            onUpdateUser = { uid, plan, role -> viewModel.updateUserAccountByAdmin(uid, plan, role) },
            onBack = { showAdminPanel = false }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ObsidianSurfaceElevated,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name}")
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
                // NavigationRail for Android TV, tablets & foldables
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = "My Smart TV",
                            tint = ElectricBlue,
                            modifier = Modifier.padding(bottom = 18.dp)
                        )
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ObsidianSurfaceElevated,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(targetState = activeTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            MainTab.HOME -> HomeScreen(
                                banners = banners,
                                channels = channels,
                                movies = movies,
                                series = series,
                                watchHistory = watchHistory,
                                onPlay = { viewModel.playItem(it) },
                                onOpenMovie = {
                                    activeTab = MainTab.MOVIES
                                    viewModel.openMovieDetails(it)
                                },
                                onOpenSeries = {
                                    activeTab = MainTab.SERIES
                                    viewModel.openSeriesDetails(it)
                                },
                                onNavigateLiveTv = { activeTab = MainTab.LIVE },
                                onNavigateMovies = { activeTab = MainTab.MOVIES },
                                onNavigateSeries = { activeTab = MainTab.SERIES }
                            )

                            MainTab.LIVE -> LiveTvScreen(
                                channels = channels,
                                categories = categories,
                                favorites = favorites,
                                onPlayChannel = { viewModel.playItem(it) },
                                onToggleFavorite = { ch, isFav ->
                                    viewModel.toggleFavorite(
                                        contentId = ch.id,
                                        contentType = ContentType.CHANNEL,
                                        title = ch.title,
                                        category = ch.category,
                                        thumbnailKey = ch.thumbnailKey,
                                        currentlyFavorite = isFav
                                    )
                                }
                            )

                            MainTab.MOVIES -> MoviesScreen(
                                movies = movies,
                                categories = categories,
                                favorites = favorites,
                                selectedMovie = selectedMovie,
                                onSelectMovie = { viewModel.openMovieDetails(it) },
                                onDismissMovie = { viewModel.closeMovieDetails() },
                                onPlayMovie = { viewModel.playItem(it) },
                                onToggleWatchlist = { mv, isSaved ->
                                    viewModel.toggleFavorite(
                                        contentId = mv.id,
                                        contentType = ContentType.MOVIE,
                                        title = mv.title,
                                        category = mv.genre,
                                        thumbnailKey = mv.thumbnailKey,
                                        currentlyFavorite = isSaved
                                    )
                                }
                            )

                            MainTab.SERIES -> SeriesScreen(
                                seriesList = series,
                                favorites = favorites,
                                watchHistory = watchHistory,
                                selectedSeries = selectedSeries,
                                episodes = seriesEpisodes,
                                episodesLoading = episodesLoading,
                                onSelectSeries = { viewModel.openSeriesDetails(it) },
                                onDismissSeries = { viewModel.closeSeriesDetails() },
                                onPlayEpisode = { viewModel.playItem(it) },
                                onToggleFavorite = { sr, isFav ->
                                    viewModel.toggleFavorite(
                                        contentId = sr.id,
                                        contentType = ContentType.SERIES,
                                        title = sr.title,
                                        category = sr.genre,
                                        thumbnailKey = sr.thumbnailKey,
                                        currentlyFavorite = isFav
                                    )
                                }
                            )

                            MainTab.ACCOUNT -> AccountScreen(
                                profile = profile,
                                fallbackEmail = fallbackEmail,
                                fallbackName = fallbackName,
                                isAdmin = isAdmin,
                                watchHistory = watchHistory,
                                favorites = favorites,
                                onUpdateName = { viewModel.updateDisplayName(it) },
                                onSelectPlan = { viewModel.changeSubscription(it) },
                                onPlayHistory = { viewModel.playItem(it) },
                                onDeleteHistory = { viewModel.removeHistoryItem(it) },
                                onRemoveFavorite = { fav ->
                                    viewModel.toggleFavorite(
                                        contentId = fav.contentId,
                                        contentType = fav.contentTypeEnum,
                                        title = fav.title,
                                        category = fav.category,
                                        thumbnailKey = fav.thumbnailKey,
                                        currentlyFavorite = true
                                    )
                                },
                                onOpenAdminPanel = { showAdminPanel = true },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
