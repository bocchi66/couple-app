package com.er.forever.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.er.forever.core.i18n.AppStringsHolder
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.i18n.stringsFor
import com.er.forever.core.ui.theme.ErTheme
import com.er.forever.core.ui.theme.ErThemeMode
import com.er.forever.core.ui.theme.LocalAppBackgroundStyle
import com.er.forever.core.ui.theme.LocalLiquidGlassEnabled
import com.er.forever.core.ui.theme.LocalLiquidGlassStyle
import com.er.forever.feature.auth.AuthScreen
import com.er.forever.feature.main.MainScreen
import com.er.forever.feature.pairing.PairingScreen

@Composable
fun ErApp(
    viewModel: AppViewModel = hiltViewModel()
) {
    val gateState by viewModel.gateState.collectAsStateWithLifecycle()
    val themePalette by viewModel.themePalette.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val appBackgroundStyle by viewModel.appBackgroundStyle.collectAsStateWithLifecycle()
    val liquidGlassStyle by viewModel.liquidGlassStyle.collectAsStateWithLifecycle()
    val strings = remember(appLanguage) {
        stringsFor(appLanguage).also { AppStringsHolder.current = it }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isInForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner, gateState) {
        isInForeground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isInForeground = true
                    if (gateState == AppGateState.Ready(isPaired = true)) {
                        viewModel.verifyPairingOnResume()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isInForeground = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isInForeground, gateState) {
        if (isInForeground && (gateState is AppGateState.Ready || gateState == AppGateState.NeedsPairing)) {
            while (isActive) {
                viewModel.sendPresenceHeartbeat()
                delay(60_000L)
            }
        }
    }
    val isDark = when (themeMode) {
        ErThemeMode.SYSTEM -> isSystemInDarkTheme()
        ErThemeMode.LIGHT -> false
        ErThemeMode.DARK -> true
    }

    ErTheme(palette = themePalette, darkTheme = isDark) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalAppBackgroundStyle provides appBackgroundStyle,
            LocalLiquidGlassStyle provides liquidGlassStyle,
            LocalLiquidGlassEnabled provides liquidGlassStyle.enabled
        ) {
            when (gateState) {
                AppGateState.Loading -> SplashLoadingScreen()
                AppGateState.Unauthenticated -> AuthScreen(
                    currentLanguage = appLanguage,
                    onSelectLanguage = viewModel::selectLanguage,
                    onAuthSuccess = { paired -> viewModel.onAuthSuccess(paired) }
                )
                AppGateState.NeedsPairing -> PairingScreen(
                    onPairedSuccess = { viewModel.onPairedSuccess() },
                    onSkipPairing = { viewModel.enterWithoutPairing() },
                    onLogout = { viewModel.logout() }
                )
                is AppGateState.Ready -> MainScreen(
                    isPaired = (gateState as AppGateState.Ready).isPaired,
                    onGoToPairing = { viewModel.openPairing() },
                    onLogout = { viewModel.logout() }
                )
            }
        }
    }
}

@Composable
private fun SplashLoadingScreen() {
    val s = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = s.appName,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp
            )
        }
    }
}
