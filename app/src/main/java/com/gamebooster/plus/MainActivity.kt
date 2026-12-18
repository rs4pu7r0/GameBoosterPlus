package com.gamebooster.plus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

sealed interface Screen {
    data object Home : Screen
    data class Profiles(val touch: Boolean) : Screen
    data class EditKeys(val name: String) : Screen
    data class EditTouch(val name: String) : Screen
    data object PerfList : Screen
    data class Perf(val app: AppEntry) : Screen
    data object Category : Screen
    data object Aim : Screen
    data object ReticleSettings : Screen
    data object FullPreview : Screen
    data object FastForward : Screen
    data object Games : Screen
    data object Gfx : Screen
    data class GfxGame(val app: AppEntry) : Screen
    data object Ram : Screen
    data object Hud : Screen
    data object Auto : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bar = SystemBarStyle.light(0, 0)
        enableEdgeToEdge(bar, bar)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Bg)) {
                val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
                val go: (Screen) -> Unit = { stack.add(it) }
                val back: () -> Unit = { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
                BackHandler(stack.size > 1, back)
                val s = stack.last()
                if (s == Screen.FullPreview) FullPreview(back)
                else Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding()) {
                    when (s) {
                        Screen.Home -> HomeScreen(go)
                        is Screen.Profiles -> ProfilesScreen(s.touch, go, back)
                        is Screen.EditKeys -> EditKeysScreen(s.name, back)
                        is Screen.EditTouch -> EditTouchScreen(s.name, back)
                        Screen.PerfList -> PerfListScreen(go, back)
                        is Screen.Perf -> PerfScreen(s.app, back)
                        Screen.Category -> CategoryScreen(back)
                        Screen.Aim -> AimScreen(go, back)
                        Screen.ReticleSettings -> ReticleScreen(go, back)
                        Screen.FastForward -> FastForwardScreen(back)
                        Screen.Games -> GamesScreen(go, back)
                        Screen.Gfx -> GfxListScreen(go, back)
                        is Screen.GfxGame -> GfxGameScreen(s.app, back)
                        Screen.Ram -> RamScreen(back)
                        Screen.Hud -> HudScreen(back)
                        Screen.Auto -> AutoScreen(back)
                        Screen.FullPreview -> {}
                    }
                }
            }
        }
    }
}
