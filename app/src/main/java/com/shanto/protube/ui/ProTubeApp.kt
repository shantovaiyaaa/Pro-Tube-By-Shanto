package com.shanto.protube.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.shanto.protube.AppContainer
import com.shanto.protube.R
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.data.prefs.UserSettings
import com.shanto.protube.ui.components.MiniPlayerBar
import com.shanto.protube.ui.components.PlaylistPickerDialog
import com.shanto.protube.ui.screens.ChannelScreen
import com.shanto.protube.ui.screens.DeveloperTabScreen
import com.shanto.protube.ui.screens.DownloadsScreen
import com.shanto.protube.ui.screens.FirstLaunchWelcomeDialog
import com.shanto.protube.ui.screens.HomeScreen
import com.shanto.protube.ui.screens.LibraryScreen
import com.shanto.protube.ui.screens.PlayerScreen
import com.shanto.protube.ui.screens.SearchScreen
import com.shanto.protube.ui.screens.SettingsScreen
import com.shanto.protube.ui.screens.ShortsScreen
import com.shanto.protube.ui.screens.SubscriptionsScreen
import com.shanto.protube.ui.strings.LocalAppStrings
import com.shanto.protube.ui.strings.stringsFor
import com.shanto.protube.ui.theme.ProTubeTheme
import com.shanto.protube.ui.viewmodel.ChannelViewModel
import com.shanto.protube.ui.viewmodel.HomeViewModel
import com.shanto.protube.ui.viewmodel.LibraryViewModel
import com.shanto.protube.ui.viewmodel.SearchViewModel
import com.shanto.protube.ui.viewmodel.SettingsViewModel
import com.shanto.protube.ui.viewmodel.ShortsViewModel
import com.shanto.protube.ui.viewmodel.SubscriptionsViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object RouteHome
@Serializable data object RouteShorts
@Serializable data object RouteSubscriptions
@Serializable data object RouteLibrary
@Serializable data object RouteDeveloper
@Serializable data object RouteSearch
@Serializable data object RouteDownloads
@Serializable data object RouteSettings
@Serializable data object RoutePlayer
@Serializable data class RouteChannel(val channelUrl: String)

private data class BottomNavTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProTubeApp(
    container: AppContainer,
    inPictureInPicture: Boolean,
    openPlayerTrigger: Int,
    onEnterPip: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by container.preferencesRepository.settings
        .collectAsStateWithLifecycle(initialValue = UserSettings(hasSeenWelcome = true))
    val rawSettings by container.preferencesRepository.settings
        .collectAsStateWithLifecycle(initialValue = null)

    val strings = remember(settings.language) { stringsFor(settings.language) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { },
    )

    LaunchedEffect(rawSettings?.hasSeenWelcome) {
        if (rawSettings?.hasSeenWelcome == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    ProTubeTheme(
        themeMode = settings.themeMode,
        language = settings.language,
    ) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            if (rawSettings == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                )
                return@CompositionLocalProvider
            }

            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDest = navBackStackEntry?.destination

            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(container.youTubeRepository)
            )
            val shortsViewModel: ShortsViewModel = viewModel(
                factory = ShortsViewModel.Factory(container.youTubeRepository)
            )
            val subscriptionsViewModel: SubscriptionsViewModel = viewModel(
                factory = SubscriptionsViewModel.Factory(
                    container.libraryRepository,
                    container.youTubeRepository,
                )
            )
            val libraryViewModel: LibraryViewModel = viewModel(
                factory = LibraryViewModel.Factory(container.libraryRepository)
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    container.preferencesRepository,
                    container.libraryRepository,
                )
            )

            val currentVideo by container.playbackController.currentVideo.collectAsStateWithLifecycle()
            val isPlaying by container.playbackController.isPlaying.collectAsStateWithLifecycle()
            val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()
            var playlistTargetVideo by remember { mutableStateOf<VideoItem?>(null) }

            LaunchedEffect(openPlayerTrigger) {
                if (openPlayerTrigger > 0 && currentVideo != null) {
                    navController.navigate(RoutePlayer) {
                        launchSingleTop = true
                    }
                }
            }

            val playAndOpenPlayer: (VideoItem, List<VideoItem>) -> Unit = { video, queue ->
                container.playbackController.playVideo(video, queue)
                navController.navigate(RoutePlayer) {
                    launchSingleTop = true
                }
            }

            val toggleWatchLaterToast: (VideoItem) -> Unit = { video ->
                scope.launch {
                    container.libraryRepository.toggleWatchLater(video, currentlySaved = false)
                    Toast.makeText(context, strings.addedToWatchLater, Toast.LENGTH_SHORT).show()
                }
            }

            val isHome = currentDest?.hasRoute<RouteHome>() == true
            val isShorts = currentDest?.hasRoute<RouteShorts>() == true
            val isSubscriptions = currentDest?.hasRoute<RouteSubscriptions>() == true
            val isLibrary = currentDest?.hasRoute<RouteLibrary>() == true
            val isDeveloper = currentDest?.hasRoute<RouteDeveloper>() == true
            val isPlayer = currentDest?.hasRoute<RoutePlayer>() == true

            val showBottomBar = !inPictureInPicture && (isHome || isShorts || isSubscriptions || isLibrary || isDeveloper)
            val showTopBar = !inPictureInPicture && (isHome || isSubscriptions || isLibrary)

            val bottomTabs = listOf(
                BottomNavTab(RouteHome, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
                BottomNavTab(RouteShorts, strings.navShorts, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, "tab_shorts"),
                BottomNavTab(RouteSubscriptions, strings.navSubscriptions, Icons.Filled.Subscriptions, Icons.Outlined.Subscriptions, "tab_subscriptions"),
                BottomNavTab(RouteLibrary, strings.navLibrary, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "tab_library"),
                BottomNavTab(RouteDeveloper, strings.navDeveloper, Icons.Filled.Code, Icons.Outlined.Code, "tab_developer"),
            )

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (showTopBar) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.pro_tube_logo),
                                        contentDescription = strings.appName,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = strings.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = strings.byShanto,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navController.navigate(RouteSearch) },
                                    modifier = Modifier.testTag("top_bar_search"),
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = strings.searchHint)
                                }
                                IconButton(
                                    onClick = { navController.navigate(RouteDownloads) },
                                    modifier = Modifier.testTag("top_bar_downloads"),
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = strings.downloads)
                                }
                                IconButton(
                                    onClick = { navController.navigate(RouteSettings) },
                                    modifier = Modifier.testTag("top_bar_settings"),
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = strings.settings)
                                }
                            },
                        )
                    }
                },
                bottomBar = {
                    if (showBottomBar) {
                        Column {
                            if (currentVideo != null && !isPlayer && !isShorts) {
                                MiniPlayerBar(
                                    video = currentVideo!!,
                                    isPlaying = isPlaying,
                                    onTogglePlayPause = { container.playbackController.togglePlayPause() },
                                    onOpenPlayer = {
                                        navController.navigate(RoutePlayer) { launchSingleTop = true }
                                    },
                                    onClose = { container.playbackController.stopPlayback() },
                                )
                            }

                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                bottomTabs.forEach { tab ->
                                    val selected = when (tab.route) {
                                        is RouteHome -> isHome
                                        is RouteShorts -> isShorts
                                        is RouteSubscriptions -> isSubscriptions
                                        is RouteLibrary -> isLibrary
                                        is RouteDeveloper -> isDeveloper
                                        else -> false
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 10.sp,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        ),
                                        modifier = Modifier.testTag(tab.testTag),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = RouteHome,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    composable<RouteHome> {
                        HomeScreen(
                            viewModel = homeViewModel,
                            onVideoClick = playAndOpenPlayer,
                            onChannelClick = { url ->
                                if (url.isNotBlank()) navController.navigate(RouteChannel(url))
                            },
                            onWatchLaterClick = toggleWatchLaterToast,
                            onAddToPlaylistClick = { playlistTargetVideo = it },
                        )
                    }

                    composable<RouteShorts> {
                        ShortsScreen(
                            viewModel = shortsViewModel,
                            libraryRepository = container.libraryRepository,
                            onOpenFullPlayer = playAndOpenPlayer,
                            onChannelClick = { url ->
                                if (url.isNotBlank()) navController.navigate(RouteChannel(url))
                            },
                            onWatchLaterClick = toggleWatchLaterToast,
                            onPauseMainPlayer = {
                                if (container.playbackController.isPlaying.value) {
                                    container.playbackController.togglePlayPause()
                                }
                            },
                        )
                    }

                    composable<RouteSubscriptions> {
                        SubscriptionsScreen(
                            viewModel = subscriptionsViewModel,
                            onChannelClick = { url ->
                                if (url.isNotBlank()) navController.navigate(RouteChannel(url))
                            },
                            onVideoClick = playAndOpenPlayer,
                            onWatchLaterClick = toggleWatchLaterToast,
                            onAddToPlaylistClick = { playlistTargetVideo = it },
                        )
                    }

                    composable<RouteLibrary> {
                        LibraryScreen(
                            viewModel = libraryViewModel,
                            onVideoClick = playAndOpenPlayer,
                            onOpenDownloads = { navController.navigate(RouteDownloads) },
                        )
                    }

                    composable<RouteDeveloper> {
                        DeveloperTabScreen(modifier = Modifier.statusBarsPadding())
                    }

                    composable<RouteSearch> {
                        val searchViewModel: SearchViewModel = viewModel(
                            factory = SearchViewModel.Factory(
                                container.youTubeRepository,
                                container.libraryRepository,
                            )
                        )
                        SearchScreen(
                            viewModel = searchViewModel,
                            onBack = { navController.popBackStack() },
                            onVideoClick = playAndOpenPlayer,
                            onChannelClick = { url ->
                                if (url.isNotBlank()) navController.navigate(RouteChannel(url))
                            },
                            onWatchLaterClick = toggleWatchLaterToast,
                            onAddToPlaylistClick = { playlistTargetVideo = it },
                        )
                    }

                    composable<RouteDownloads> {
                        DownloadsScreen(
                            viewModel = libraryViewModel,
                            onBack = { navController.popBackStack() },
                            onPlayOffline = { download ->
                                container.playbackController.playOfflineDownload(download)
                                navController.navigate(RoutePlayer) { launchSingleTop = true }
                            },
                        )
                    }

                    composable<RouteSettings> {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RoutePlayer> {
                        PlayerScreen(
                            playbackController = container.playbackController,
                            libraryRepository = container.libraryRepository,
                            inPictureInPicture = inPictureInPicture,
                            onEnterPip = onEnterPip,
                            onMinimize = { navController.popBackStack() },
                            onChannelClick = { url ->
                                if (url.isNotBlank()) navController.navigate(RouteChannel(url))
                            },
                            onAddToPlaylistClick = { playlistTargetVideo = it },
                        )
                    }

                    composable<RouteChannel> { backStack ->
                        val route = backStack.toRoute<RouteChannel>()
                        val channelViewModel: ChannelViewModel = viewModel(
                            key = route.channelUrl,
                            factory = ChannelViewModel.Factory(
                                route.channelUrl,
                                container.youTubeRepository,
                                container.libraryRepository,
                            )
                        )
                        ChannelScreen(
                            viewModel = channelViewModel,
                            onBack = { navController.popBackStack() },
                            onVideoClick = playAndOpenPlayer,
                            onWatchLaterClick = toggleWatchLaterToast,
                            onAddToPlaylistClick = { playlistTargetVideo = it },
                        )
                    }
                }
            }

            playlistTargetVideo?.let { target ->
                PlaylistPickerDialog(
                    playlists = playlists,
                    onSelectPlaylist = { playlistId ->
                        libraryViewModel.addVideoToPlaylist(playlistId, target)
                    },
                    onCreateAndSelectPlaylist = { name ->
                        libraryViewModel.createPlaylistAndAddVideo(name, target)
                    },
                    onDismiss = { playlistTargetVideo = null },
                )
            }

                if (rawSettings?.hasSeenWelcome == false) {
                    FirstLaunchWelcomeDialog(
                        onDismiss = {
                            scope.launch {
                                container.preferencesRepository.markWelcomeSeen()
                            }
                        }
                    )
                }
            }
        }
    }
}
