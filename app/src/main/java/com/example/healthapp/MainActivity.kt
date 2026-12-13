package com.example.healthapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.healthapp.ui.elder.ElderHomeScreen
import com.example.healthapp.ui.family.FamilyApp
import com.example.healthapp.ui.onboarding.ElderPairingScreen
import com.example.healthapp.ui.onboarding.ErrorScreen
import com.example.healthapp.ui.onboarding.FamilyPairingScreen
import com.example.healthapp.ui.onboarding.LoadingScreen
import com.example.healthapp.ui.onboarding.WelcomeScreen
import com.example.healthapp.ui.theme.Clay
import com.example.healthapp.ui.theme.HealthTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Clay.Cream.toArgb(), Clay.Cream.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Clay.Cream.toArgb(), Clay.Cream.toArgb()),
        )
        setContent {
            val vm: AppViewModel = viewModel()
            val route by vm.route.collectAsStateWithLifecycle()
            val fontScale by vm.fontScale.collectAsStateWithLifecycle()
            HealthTheme(fontScale = fontScale) {
                Box(Modifier.fillMaxSize().background(Clay.Cream).safeDrawingPadding()) {
                    when (val r = route) {
                        Route.Loading -> LoadingScreen()
                        Route.Welcome -> WelcomeScreen(onElder = vm::chooseElder, onFamily = vm::chooseFamily)
                        is Route.ElderPairing -> ElderPairingScreen(
                            elderId = r.elderId,
                            onDone = vm::elderPairingFinished,
                        )
                        is Route.ElderHome -> ElderHomeScreen(
                            elderId = r.elderId,
                            fontScale = fontScale,
                            onFontScale = vm::setFontScale,
                            onShowPairing = vm::showElderPairing,
                            onResetRole = vm::resetRole,
                        )
                        Route.FamilyPairing -> FamilyPairingScreen(onJoined = vm::familyJoined, onBack = vm::backToWelcome)
                        is Route.FamilyHome -> FamilyApp(elderId = r.elderId, onResetRole = vm::resetRole)
                        is Route.Error -> ErrorScreen(message = r.message, onRetry = { vm.start() })
                    }
                }
            }
        }
    }
}
