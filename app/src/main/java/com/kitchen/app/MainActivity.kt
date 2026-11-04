package com.kitchen.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.kitchen.app.ui.nav.KitchenNavHost
import xyz.whiledo.yui.design.theme.YuiTheme
import xyz.whiledo.yui.design.theme.ThemeMode
import xyz.whiledo.yui.design.theme.isDark
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)

        val container = (application as KitchenApp).container
        val themeState = container.settings.themeMode.stateIn(lifecycleScope, SharingStarted.Eagerly, null)
        // Системна заставка тримається, поки не прочитано збережену тему — без блимання.
        splash.setKeepOnScreenCondition { themeState.value == null }

        enableEdgeToEdge()
        setContent {
            val mode by themeState.collectAsState()
            val resolved = mode ?: ThemeMode.AUTO
            val dark = resolved.isDark()
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose {}
            }
            YuiTheme(resolved) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    KitchenNavHost(container.settings)
                }
            }
        }
    }
}
