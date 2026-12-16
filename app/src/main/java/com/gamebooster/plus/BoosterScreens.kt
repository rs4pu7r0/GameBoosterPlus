package com.gamebooster.plus

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun Note(text: String) {
    Text(text, Modifier.padding(horizontal = 28.dp, vertical = 16.dp), color = Gray, fontSize = 13.sp, lineHeight = 19.sp)
}

private fun askOverlay(c: Context) {
    c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}")))
}

@Composable
fun GamesScreen(go: (Screen) -> Unit, back: () -> Unit) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    val apps by produceState<List<AppEntry>?>(null) { value = withContext(Dispatchers.IO) { loadApps(c) } }
    var running by remember { mutableStateOf(BoosterService.running) }
    var launching by remember { mutableStateOf(false) }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) notif.launch("android.permission.POST_NOTIFICATIONS")
        while (true) { running = BoosterService.running; delay(500) }
    }
    fun play(a: AppEntry) {
        val i = c.packageManager.getLaunchIntentForPackage(a.pkg)
        if (i == null) { Toast.makeText(c, "Cannot open ${a.label}", Toast.LENGTH_SHORT).show(); return }
        if (launching) return
        launching = true
        scope.launch {
            try {
                if (Store.bool(c, "auto.onLaunch", true)) withContext(Dispatchers.IO) { clearBackground(c, a.pkg) }
                if (BoosterService.running) BoosterService.stop(c)
                delay(200)
                BoosterService.start(c, a.pkg)
                c.startActivity(i)
            } catch (e: Exception) {
                BoosterService.stop(c)
                Toast.makeText(c, "Cannot open ${a.label}: ${e.message}", Toast.LENGTH_LONG).show()
            } finally { launching = false }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar("My games", back)
        if (running) {
            Card {
                Row(Modifier.clickable { BoosterService.stop(c) }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Game Booster is active", Modifier.weight(1f), color = Ink, fontSize = 17.sp)
                    Text("Stop", color = Color(0xFFE0392F), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        val games = apps?.filter { it.isGame(c) }
        when {
            games == null -> Note("Loading…")
            games.isEmpty() -> Note("No games found. Add one from Game category settings below.")
            else -> Card {
                games.forEachIndexed { n, a ->
                    Row(Modifier.fillMaxWidth().clickable { play(a) }.height(62.dp).padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Image(a.icon, null, Modifier.size(34.dp))
                        Spacer(Modifier.width(16.dp))
                        Text(a.label, Modifier.weight(1f), color = Ink, fontSize = 17.sp, maxLines = 1)
                        Text("Play", Modifier.clip(CircleShape).background(Blue).padding(horizontal = 18.dp, vertical = 7.dp),
                            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    if (n != games.lastIndex) Divider(68.dp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Card {
            Text("Add or remove games", Modifier.fillMaxWidth().clickable { go(Screen.Category) }.padding(18.dp),
                color = LinkBlue, fontSize = 16.sp)
        }
        Note("Games opened from this list start with Game Booster: background cleanup, HUD, and the options in Auto clear & boost. Press Stop here or in the notification when you finish playing.")
    }
}

@Composable
fun RamScreen(back: () -> Unit) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    var mem by remember { mutableStateOf(readMem(c)) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { while (true) { mem = readMem(c); delay(1500) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar("RAM Booster", back)
        Card {
            Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(190.dp), Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val s = 16.dp.toPx()
                        val o = Offset(s / 2, s / 2)
                        val z = Size(size.width - s, size.height - s)
                        drawArc(Line, 0f, 360f, false, o, z, style = Stroke(s))
                        drawArc(Blue, -90f, mem.percent * 3.6f, false, o, z, style = Stroke(s, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${mem.percent}%", color = Ink, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        Text("RAM used", color = Gray, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("${gb(mem.used)} used  ·  ${gb(mem.avail)} free  ·  ${gb(mem.total)} total", color = Gray, fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                Box(Modifier.clip(CircleShape).background(if (busy) Color(0xFF9DBBFA) else Blue)
                    .clickable(enabled = !busy) {
                        busy = true; result = null
                        scope.launch {
                            val before = readMem(c).avail
                            withContext(Dispatchers.IO) { clearBackground(c, null) }
                            delay(1500)
                            mem = readMem(c)
                            val freed = (mem.avail - before) / 1048576
                            result = if (freed > 0) "$freed MB freed" else "No extra memory was freed"
                            busy = false
                        }
                    }.padding(horizontal = 46.dp, vertical = 14.dp)) {
                    Text(if (busy) "Boosting…" else "Boost now", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                result?.let { Spacer(Modifier.height(14.dp)); Text(it, color = Ink, fontSize = 14.sp) }
            }
        }
        Note("The numbers are read from your phone. Android 14 and newer block normal apps from closing other apps' processes, so on those versions Boost may free little or no memory.")
    }
}

@Composable
fun HudScreen(back: () -> Unit) {
    val c = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    fun set(k: String, v: Any) { Store.put(c, k, v); version++ }
    val started = remember { SystemClock.elapsedRealtime() }
    LaunchedEffect(Unit) { while (true) { delay(1000); version++ } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar("Game HUD", back)
        val v = version
        val pos = remember(v) { Store.int(c, "hud.pos", 0) }
        Box(Modifier.padding(horizontal = 10.dp).fillMaxWidth().height(210.dp)
            .clip(RoundedCornerShape(24.dp)).background(Color(0xFF26313B)).padding(12.dp),
            contentAlignment = listOf(Alignment.TopStart, Alignment.TopCenter, Alignment.TopEnd,
                Alignment.BottomStart, Alignment.BottomCenter, Alignment.BottomEnd)[pos]) {
            AndroidView(factory = { HudView(it) }, update = {
                if (v >= 0) it.lines = hudLines(c, started)
            })
        }
        Spacer(Modifier.height(16.dp))
        Card {
            SwitchRow("Show HUD while playing", remember(v) { Store.bool(c, "hud.on", true) }) {
                if (it && !Settings.canDrawOverlays(c)) askOverlay(c)
                set("hud.on", it)
            }
            if (!Settings.canDrawOverlays(c)) {
                Text("Allow \"Display over other apps\"", Modifier.fillMaxWidth().clickable { askOverlay(c) }.padding(18.dp),
                    color = LinkBlue, fontSize = 15.sp)
            }
        }
        Label("Show")
        Card {
            hudItems.forEach { (k, title) ->
                SwitchRow(title, remember(v) { Store.bool(c, "hud.$k", k != "timer") }) { set("hud.$k", it) }
            }
            SwitchRow("Dark background", remember(v) { Store.bool(c, "hud.bg", true) }) { set("hud.bg", it) }
        }
        Label("Position")
        Card {
            hudPositions.forEachIndexed { i, t ->
                Row(Modifier.fillMaxWidth().clickable { set("hud.pos", i) }.padding(horizontal = 22.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Radio(pos == i); Spacer(Modifier.width(18.dp)); Text(t, color = Ink, fontSize = 16.sp)
                }
            }
        }
        Label("Appearance")
        Card {
            Column(Modifier.padding(18.dp)) {
                Text("Text size", color = Ink, fontSize = 17.sp)
                SeekBar(remember(v) { Store.int(c, "hud.size", 2) }, 6, true,
                    Modifier.fillMaxWidth().padding(top = 10.dp)) { set("hud.size", it) }
                Spacer(Modifier.height(18.dp))
                Text("Color", color = Ink, fontSize = 17.sp)
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    val sel = remember(v) { Store.int(c, "hud.color", 0) }
                    reticleColors.forEachIndexed { i, col ->
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Color(col))
                            .border(if (i == sel) 3.dp else 1.dp, if (i == sel) Blue else Line, CircleShape)
                            .clickable { set("hud.color", i) })
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun AutoScreen(back: () -> Unit) {
    val c = LocalContext.current
    var onLaunch by remember { mutableStateOf(Store.bool(c, "auto.onLaunch", true)) }
    var minutes by remember { mutableIntStateOf(Store.int(c, "auto.minutes", 0)) }
    var reticle by remember { mutableStateOf(Store.bool(c, "boost.reticle")) }
    var dnd by remember { mutableStateOf(Store.bool(c, "boost.dnd")) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar("Auto clear & boost", back)
        Label("Auto clear background")
        Card {
            SwitchRow("Clear when a game opens", onLaunch) { onLaunch = it; Store.put(c, "auto.onLaunch", it) }
            Divider()
            listOf(0 to "Don't repeat while playing", 5 to "Every 5 minutes", 10 to "Every 10 minutes", 15 to "Every 15 minutes")
                .forEach { (m, t) ->
                    Row(Modifier.fillMaxWidth().clickable { minutes = m; Store.put(c, "auto.minutes", m) }
                        .padding(horizontal = 22.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Radio(minutes == m); Spacer(Modifier.width(18.dp)); Text(t, color = Ink, fontSize = 16.sp)
                    }
                }
        }
        Label("While playing")
        Card {
            SwitchRow("Show crosshair", reticle) {
                if (it && !Settings.canDrawOverlays(c)) askOverlay(c)
                reticle = it; Store.put(c, "boost.reticle", it)
            }
            Divider()
            SwitchRow("Do not disturb", dnd) {
                if (it && !c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted)
                    c.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                dnd = it; Store.put(c, "boost.dnd", it)
            }
        }
        Note("These run when you open a game from My games, and stop when you press Stop. On Android 14 and newer, the system limits how much background cleanup an app can do.")
    }
}
