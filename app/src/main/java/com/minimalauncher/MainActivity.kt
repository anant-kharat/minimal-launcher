package com.minimalauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.minimalauncher.ui.AppDrawer
import com.minimalauncher.ui.BlockSettingsScreen
import com.minimalauncher.ui.HomeScreen
import com.minimalauncher.ui.LauncherTheme
import com.minimalauncher.util.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefs: UserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Show onboarding on first launch
        val onboardingDone = runBlocking { prefs.onboardingDone.first() }
        if (!onboardingDone) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContent {
            LauncherTheme {
                LauncherNavHost()
            }
        }
    }
}

@Composable
fun LauncherNavHost() {
    val nav = rememberNavController()

    NavHost(
        navController = nav,
        startDestination = "home",
        modifier = Modifier.background(Color.Black),
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable("home") {
            HomeScreen(
                onOpenDrawer = { nav.navigate("drawer") },
                onOpenSettings = { nav.navigate("settings") },
            )
        }
        composable("drawer") {
            AppDrawer(
                onClose = { nav.popBackStack() },
            )
        }
        composable("settings") {
            BlockSettingsScreen(
                onBack = { nav.popBackStack() },
            )
        }
    }
}
