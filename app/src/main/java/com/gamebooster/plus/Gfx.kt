package com.gamebooster.plus

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val resSteps = listOf(50, 60, 70, 80, 90, 100)
val fpsSteps = listOf(0, 30, 45, 60, 90, 120)
val gfxPresets = listOf("Smooth", "Balanced", "HD", "Ultra")

object Gfx {
    fun k(pkg: String, s: String) = "gfx:$pkg:$s"

    @Suppress("DEPRECATION")
    fun rates(c: Context): List<Int> {
        val d = c.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        return d.supportedModes.map { Math.round(it.refreshRate) }.distinct().sorted()
    }

    /** Locks the screen refresh rate while a game session is running. Needs the "Modify system settings" permission. */
    fun apply(c: Context, pkg: String?) {
        if (pkg == null) return
        val hz = Store.int(c, k(pkg, "hz"), 0)
        if (hz <= 0 || !Settings.System.canWrite(c) || Store.has(c, "gfx.prev.min")) return
        val cr = c.contentResolver
        Store.put(c, "gfx.prev.min", Settings.System.getString(cr, "min_refresh_rate") ?: "none")
        Store.put(c, "gfx.prev.peak", Settings.System.getString(cr, "peak_refresh_rate") ?: "none")
        runCatching {
            Settings.System.putFloat(cr, "min_refresh_rate", hz.toFloat())
            Settings.System.putFloat(cr, "peak_refresh_rate", hz.toFloat())
        }
    }

    fun restore(c: Context) {
        if (!Store.has(c, "gfx.prev.min")) return
        val min = Store.str(c, "gfx.prev.min")
        val peak = Store.str(c, "gfx.prev.peak")
        if (Settings.System.canWrite(c)) runCatching {
            val cr = c.contentResolver
            Settings.System.putFloat(cr, "min_refresh_rate", min.toFloatOrNull() ?: 0f)
            Settings.System.putFloat(cr, "peak_refresh_rate",
                peak.toFloatOrNull() ?: (rates(c).maxOrNull() ?: 60).toFloat())
        }
        Store.remove(c, "gfx.prev.min"); Store.remove(c, "gfx.prev.peak")
    }

    @Suppress("DEPRECATION")
    fun adb(c: Context, pkg: String): String {
        val m = DisplayMetrics()
        c.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(m)
        val w = minOf(m.widthPixels, m.heightPixels); val h = maxOf(m.widthPixels, m.heightPixels)
        val s = resSteps[Store.int(c, k(pkg, "res"), 5)]
        val hz = Store.int(c, k(pkg, "hz"), 0)
        val sb = StringBuilder("# Run before playing\n")
        if (s < 100) sb.append("adb shell wm size ${w * s / 100 / 2 * 2}x${h * s / 100 / 2 * 2}\n")
        if (hz > 0) sb.append("adb shell settings put system min_refresh_rate $hz\nadb shell settings put system peak_refresh_rate $hz\n")
        if (s == 100 && hz == 0) sb.append("# Nothing to change with the current settings\n")
        sb.append("\n# Restore after playing\nadb shell wm size reset\n")
        if (hz > 0) sb.append("adb shell settings put system min_refresh_rate 0\nadb shell settings put system peak_refresh_rate ${rates(c).maxOrNull() ?: 60}\n")
        return sb.toString()
    }
}

@Composable
private fun Choices(title: String, desc: String, labels: List<String>, sel: Int, onSel: (Int) -> Unit) {
    Column(Modifier.padding(top = 18.dp, bottom = 10.dp)) {
        Column(Modifier.padding(horizontal = 18.dp)) {
            Text(title, color = Ink, fontSize = 17.sp)
            Text(desc, color = Gray, fontSize = 13.sp, lineHeight = 17.sp)
        }
        Row(Modifier.padding(top = 6.dp)) {
            labels.forEachIndexed { i, t ->
                Column(Modifier.weight(1f).clickable { onSel(i) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t, color = Ink, fontSize = 12.sp, maxLines = 1)
                    Spacer(Modifier.height(10.dp)); Radio(sel == i)
                }
            }
        }
    }
}

@Composable
fun GfxListScreen(go: (Screen) -> Unit, back: () -> Unit) {
    val c = LocalContext.current
    val apps by produceState<List<AppEntry>?>(null) { value = withContext(Dispatchers.IO) { loadApps(c) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar("GFX Tool", back)
        val games = apps?.filter { it.isGame(c) }
        when {
            games == null -> Text("Loading…", Modifier.padding(28.dp), color = Gray)
            games.isEmpty() -> Text("No games found. Mark an app as a game in Game category settings.",
                Modifier.padding(28.dp), color = Gray, fontSize = 14.sp)
            else -> Card {
                games.forEachIndexed { n, a ->
                    val on = Store.int(c, Gfx.k(a.pkg, "res"), 5) < 5 || Store.int(c, Gfx.k(a.pkg, "hz"), 0) > 0
                    Row(Modifier.fillMaxWidth().clickable { go(Screen.GfxGame(a)) }.height(62.dp).padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Image(a.icon, null, Modifier.size(34.dp)); Spacer(Modifier.width(16.dp))
                        Text(a.label, Modifier.weight(1f), color = Ink, fontSize = 17.sp, maxLines = 1)
                        if (on) Text("Customized", color = LinkBlue, fontSize = 13.sp)
                    }
                    if (n != games.lastIndex) Divider(68.dp)
                }
            }
        }
    }
}

@Composable
fun GfxGameScreen(app: AppEntry, back: () -> Unit) {
    val c = LocalContext.current
    val pkg = app.pkg
    var v by remember { mutableIntStateOf(0) }
    fun gi(s: String, d: Int): Int { v; return Store.int(c, Gfx.k(pkg, s), d) }
    fun set(s: String, x: Any) { Store.put(c, Gfx.k(pkg, s), x); v++ }
    val rates = remember { Gfx.rates(c) }
    val hz = gi("hz", 0)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(app.label, back)
        Label("Display (works when you open the game from My games)")
        Card {
            Column(Modifier.padding(18.dp)) {
                Text("Refresh rate lock", color = Ink, fontSize = 17.sp)
                Text("Forces the screen to one refresh rate while this game runs, then restores it.",
                    color = Gray, fontSize = 13.sp, lineHeight = 17.sp)
            }
            Row(Modifier.padding(bottom = 10.dp)) {
                listOf(0) .plus(rates).forEach { r ->
                    Column(Modifier.weight(1f).clickable { set("hz", r) }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (r == 0) "Off" else "$r Hz", color = Ink, fontSize = 12.sp, maxLines = 1)
                        Spacer(Modifier.height(10.dp)); Radio(hz == r)
                    }
                }
            }
            if (hz > 0 && !Settings.System.canWrite(c)) {
                Divider()
                Text("Allow \"Modify system settings\"", Modifier.fillMaxWidth().clickable {
                    c.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}")))
                }.padding(18.dp), color = LinkBlue, fontSize = 15.sp)
            }
        }
        Label("Game graphics (saved profile)")
        Card {
            Choices("Resolution scale", "Lower resolution gives higher FPS.", resSteps.map { "$it%" }, gi("res", 5)) { set("res", it) }
            Divider()
            Choices("FPS limit", "Target frame rate.", fpsSteps.map { if (it == 0) "Default" else "$it" }, gi("fps", 0)) { set("fps", it) }
            Divider()
            Choices("Graphics style", "Overall quality preset.", gfxPresets, gi("preset", 1)) { set("preset", it) }
            Divider()
            SwitchRow("Shadows", gi("shadow", 1) == 1) { set("shadow", if (it) 1 else 0) }
            Divider()
            SwitchRow("Anti-aliasing", gi("aa", 1) == 1) { set("aa", if (it) 1 else 0) }
        }
        Spacer(Modifier.height(20.dp))
        Box(Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).background(Blue).clickable {
            c.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("GFX", Gfx.adb(c, pkg)))
            Toast.makeText(c, "ADB commands copied", Toast.LENGTH_SHORT).show()
        }.padding(horizontal = 34.dp, vertical = 15.dp)) {
            Text("Copy ADB commands", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Text("Android does not let normal apps change another game's resolution, FPS or quality. Only the refresh rate lock runs by itself. " +
            "Resolution scale is applied by the copied ADB commands (run them from a computer, or from Shizuku/Termux with ADB access). " +
            "FPS limit, style, shadows and anti-aliasing are saved here as your profile; applying them needs root or the game's own settings.",
            Modifier.padding(28.dp), color = Gray, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
