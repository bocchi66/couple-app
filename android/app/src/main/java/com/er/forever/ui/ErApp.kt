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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.er.forever.core.ui.theme.ErTheme
import com.er.forever.core.ui.theme.ErThemeMode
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
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, gateState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && gateState == AppGateState.Ready(isPaired = true)) {
                viewModel.verifyPairingOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val isDark = when (themeMode) {
        ErThemeMode.SYSTEM -> isSystemInDarkTheme()
        ErThemeMode.LIGHT -> false
        ErThemeMode.DARK -> true
    }

    ErTheme(palette = themePalette, darkTheme = isDark) {
        when (gateState) {
            AppGateState.Loading -> SplashLoadingScreen()
            AppGateState.Unauthenticated -> AuthScreen(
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

@Composable
private fun SplashLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "我们俩",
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
