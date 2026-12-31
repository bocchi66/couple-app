package com.er.forever.feature.main

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.er.forever.core.i18n.AppStrings
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.ui.theme.AppBackgroundLayer
import com.er.forever.core.ui.theme.LocalAppBackgroundStyle
import com.er.forever.core.ui.theme.LocalBgBackdrop
import com.er.forever.core.ui.theme.LocalContentBackdrop
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.LocalLiquidGlassEnabled
import com.er.forever.core.ui.theme.liquidGlassSurface
import com.er.forever.core.update.UpdateDialog
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.er.forever.feature.diary.DiaryScreen
import com.er.forever.feature.home.HomeScreen
import com.er.forever.feature.house.HouseScreen
import com.er.forever.feature.house.HouseViewModel
import com.er.forever.feature.map.MapScreen
import com.er.forever.feature.profile.ProfileScreen

private enum class MainTab(
    val route: String,
    val icon: ImageVector
) {
    HOME("home", Icons.Outlined.FavoriteBorder),
    DIARY("diary", Icons.Outlined.AutoStories),
    MAP("map", Icons.Outlined.Map),
    HOUSE("house", Icons.Outlined.Home),
    PROFILE("profile", Icons.Outlined.PersonOutline);

    fun label(s: AppStrings): String = when (this) {
        HOME -> s.tabHome
        DIARY -> s.tabDiary
        MAP -> s.tabMap
        HOUSE -> s.tabHouse
        PROFILE -> s.tabProfile
    }
}

@Composable
fun MainScreen(
    isPaired: Boolean = true,
    onGoToPairing: () -> Unit = {},
    onLogout: () -> Unit,
    houseViewModel: HouseViewModel = hiltViewModel(),
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val s = LocalAppStrings.current
    val appBgStyle = LocalAppBackgroundStyle.current
    val liquidGlass = LocalLiquidGlassEnabled.current
    val bgBackdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()
    val navBarBackdrop = rememberCombinedBackdrop(bgBackdrop, contentBackdrop)
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isMapTab = currentDestination?.hierarchy?.any { it.route == MainTab.MAP.route } == true
    var hasVisitedMap by rememberSaveable { mutableStateOf(false) }
    var focusedPinId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedDiaryId by rememberSaveable { mutableStateOf<String?>(null) }
    var diaryInitialSubTab by rememberSaveable { mutableStateOf(0) }
    var showBindPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(isMapTab) {
        if (isMapTab) {
            hasVisitedMap = true
        }
    }
    val houseState by houseViewModel.uiState.collectAsStateWithLifecycle()
    val houseBadgeCount = if (isPaired) {
        houseState.pendingConfirmLogs.size + houseState.pendingFulfillCoupons.size
    } else {
        0
    }
    val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
    val pendingPushTab by mainViewModel.pendingPushTab.collectAsStateWithLifecycle()
    val pendingUpdate by mainViewModel.pendingUpdate.collectAsStateWithLifecycle()

    fun navigateToTab(route: String) {
        if (!isPaired && route != MainTab.PROFILE.route) {
            showBindPrompt = true
            return
        }
        val actualRoute = when (route) {
            "diary_todo" -> {
                diaryInitialSubTab = 1
                MainTab.DIARY.route
            }
            "diary_bucket" -> {
                diaryInitialSubTab = 2
                MainTab.DIARY.route
            }
            else -> route
        }
        val target = MainTab.entries.firstOrNull { it.route == actualRoute }?.route ?: return
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(isPaired) {
        if (isPaired) {
            mainViewModel.onStartUp()
        }
    }

    LaunchedEffect(pendingPushTab, isPaired) {
        val target = pendingPushTab
        if (isPaired && !target.isNullOrBlank()) {
            navigateToTab(target)
            mainViewModel.consumePushTab()
        }
    }

    CompositionLocalProvider(
        LocalBgBackdrop provides bgBackdrop,
        LocalContentBackdrop provides if (liquidGlass) contentBackdrop else null,
        LocalLiquidGlassBottomPadding provides if (liquidGlass) 88.dp else 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(bgBackdrop)
            ) {
                AppBackgroundLayer(
                    style = appBgStyle,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (liquidGlass) Modifier.layerBackdrop(contentBackdrop) else Modifier)
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        if (!liquidGlass) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(
                                    alpha = if (appBgStyle.hasCustomBackground) 0.92f else 1f
                                )
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navigateToTab(tab.route)
                                        },
                                        icon = {
                                            if (tab == MainTab.HOUSE && houseBadgeCount > 0) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge {
                                                            Text(houseBadgeCount.toString())
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = tab.icon,
                                                        contentDescription = tab.label(s)
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label(s)
                                                )
                                            }
                                        },
                                        label = { Text(tab.label(s)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasVisitedMap && isPaired) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (liquidGlass) 0.dp else innerPadding.calculateBottomPadding())
                        .zIndex(if (isMapTab) 1f else 0f)
                        .graphicsLayer { alpha = if (isMapTab) 1f else 0f }
                ) {
                    MapScreen(
                        isActive = isMapTab,
                        focusedPinId = focusedPinId,
                        onConsumeFocusedPin = { focusedPinId = null }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .zIndex(if (isMapTab) 0f else 1f)
            ) {
                if (!isOnline) {
                    Text(
                        text = s.offlineBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = if (isPaired) MainTab.HOME.route else MainTab.PROFILE.route,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.None },
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = { ExitTransition.None }
                    ) {
                        composable(MainTab.HOME.route) {
                            HomeScreen(
                                onNavigateTab = ::navigateToTab,
                                suppressAnnouncementPopup = pendingUpdate != null
                            )
                        }
                        composable(MainTab.DIARY.route) {
                            DiaryScreen(
                                onOpenPinOnMap = { pinId ->
                                    focusedPinId = pinId
                                    navigateToTab(MainTab.MAP.route)
                                },
                                focusDiaryId = focusedDiaryId,
                                onFocusDiaryConsumed = { focusedDiaryId = null },
                                initialSubTab = diaryInitialSubTab,
                                onConsumeInitialSubTab = { diaryInitialSubTab = 0 }
                            )
                        }
                        composable(MainTab.MAP.route) { Box(modifier = Modifier.fillMaxSize()) }
                        composable(MainTab.HOUSE.route) { HouseScreen() }
                        composable(MainTab.PROFILE.route) {
                            ProfileScreen(
                                isPaired = isPaired,
                                onGoToPairing = onGoToPairing,
                                onOpenDiary = { diaryId ->
                                    focusedDiaryId = diaryId
                                    navigateToTab(MainTab.DIARY.route)
                                },
                                onOpenPinOnMap = { pinId ->
                                    focusedPinId = pinId
                                    navigateToTab(MainTab.MAP.route)
                                },
                                onOpenBucket = {
                                    navigateToTab("diary_bucket")
                                },
                                onLogout = onLogout
                            )
                        }
                    }
                }
            }

            if (!isOnline && isMapTab) {
                Text(
                    text = s.offlineBanner,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .zIndex(2f)
                )
            }
        }
        }
            }

            if (liquidGlass) {
                val capsuleShape = RoundedCornerShape(33.dp)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth()
                        .height(66.dp)
                        .liquidGlassSurface(
                            shape = capsuleShape,
                            backdrop = navBarBackdrop,
                            isFloatingBar = true
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        val tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(27.dp))
                                .then(
                                    if (selected) {
                                        Modifier.background(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { navigateToTab(tab.route) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (tab == MainTab.HOUSE && houseBadgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text(houseBadgeCount.toString())
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label(s),
                                            tint = tint,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label(s),
                                        tint = tint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.label(s),
                                    fontSize = 11.sp,
                                    color = tint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingUpdate?.let { version ->
        UpdateDialog(
            version = version,
            updateManager = mainViewModel.updateManager,
            onDismiss = mainViewModel::dismissUpdate
        )
    }

    if (showBindPrompt) {
        AlertDialog(
            onDismissRequest = { showBindPrompt = false },
            title = { Text(s.bindPromptTitle) },
            text = { Text(s.bindPromptMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBindPrompt = false
                        onGoToPairing()
                    }
                ) {
                    Text(s.goToPair)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBindPrompt = false }) {
                    Text(s.later)
                }
            }
        )
    }
}
