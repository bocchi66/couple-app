package com.er.forever.feature.main

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.er.forever.core.update.UpdateDialog
import com.er.forever.feature.diary.DiaryScreen
import com.er.forever.feature.home.HomeScreen
import com.er.forever.feature.house.HouseScreen
import com.er.forever.feature.house.HouseViewModel
import com.er.forever.feature.map.MapScreen
import com.er.forever.feature.profile.ProfileScreen

private enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "首页", Icons.Outlined.FavoriteBorder),
    DIARY("diary", "日记", Icons.Outlined.AutoStories),
    MAP("map", "地图", Icons.Outlined.Map),
    HOUSE("house", "家", Icons.Outlined.Home),
    PROFILE("profile", "我的", Icons.Outlined.PersonOutline)
}

@Composable
fun MainScreen(
    onLogout: () -> Unit,
    houseViewModel: HouseViewModel = hiltViewModel(),
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isMapTab = currentDestination?.hierarchy?.any { it.route == MainTab.MAP.route } == true
    var hasVisitedMap by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isMapTab) {
        if (isMapTab) {
            hasVisitedMap = true
        }
    }
    val houseState by houseViewModel.uiState.collectAsStateWithLifecycle()
    val houseBadgeCount = houseState.pendingConfirmLogs.size + houseState.pendingFulfillCoupons.size
    val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
    val pendingPushTab by mainViewModel.pendingPushTab.collectAsStateWithLifecycle()
    val pendingUpdate by mainViewModel.pendingUpdate.collectAsStateWithLifecycle()

    fun navigateToTab(route: String) {
        val target = MainTab.entries.firstOrNull { it.route == route }?.route ?: return
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(Unit) {
        mainViewModel.onStartUp()
    }

    LaunchedEffect(pendingPushTab) {
        val target = pendingPushTab
        if (!target.isNullOrBlank()) {
            navigateToTab(target)
            mainViewModel.consumePushTab()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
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
                                        contentDescription = tab.label
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            }
                        },
                        label = { Text(tab.label) },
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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isOnline) {
                Text(
                    text = "当前离线，仅可浏览本地缓存",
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
                if (hasVisitedMap) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (isMapTab) 1f else 0f)
                    ) {
                        MapScreen(isActive = isMapTab)
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = MainTab.HOME.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (isMapTab) 0f else 1f),
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None }
                ) {
                    composable(MainTab.HOME.route) {
                        HomeScreen(onNavigateTab = ::navigateToTab)
                    }
                    composable(MainTab.DIARY.route) { DiaryScreen() }
                    composable(MainTab.MAP.route) { Box(modifier = Modifier.fillMaxSize()) }
                    composable(MainTab.HOUSE.route) { HouseScreen() }
                    composable(MainTab.PROFILE.route) { ProfileScreen(onLogout = onLogout) }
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
}
