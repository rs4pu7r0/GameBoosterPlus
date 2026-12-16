package com.gamebooster.plus

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun rememberApps(): List<AppEntry>? {
    val c = LocalContext.current
    val apps by produceState<List<AppEntry>?>(null) { value = withContext(Dispatchers.IO) { loadApps(c) } }
    return apps
}

@Composable
private fun AppRow(a: AppEntry, onClick: () -> Unit, end: @Composable () -> Unit = {}) {
    Row(Modifier.padding(horizontal = 10.dp).fillMaxWidth().background(CardBg).clickable(onClick = onClick)
        .height(56.dp).padding(start = 18.dp, end = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(a.icon, null, Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Text(a.label, Modifier.weight(1f), color = Ink, fontSize = 17.sp, maxLines = 1)
        end()
    }
}

@Composable
fun CategoryScreen(back: () -> Unit) {
    val c = LocalContext.current
    val apps = rememberApps()
    var query by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Game category settings", back) {
            SearchBtn { query = if (query == null) "" else null }
            MoreMenu(listOf("Reset to default" to {
                apps?.forEach { Store.remove(c, "game:${it.pkg}") }; version++
            }))
        }
        query?.let { q ->
            Card {
                Box(Modifier.padding(16.dp)) {
                    if (q.isEmpty()) Text("Search", color = Gray, fontSize = 16.sp)
                    BasicTextField(q, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = TextStyle(color = Ink, fontSize = 16.sp))
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Text("You can change an app to a game or a game to an app.\n(If you set a non-game app as a game, the app may malfunction.)",
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            color = Color(0xFF2B2B2B), fontSize = 14.sp, lineHeight = 22.sp)
        if (apps == null) Text("Loading…", Modifier.padding(28.dp), color = Gray)
        else {
            val shown = apps.filter { query.isNullOrBlank() || it.label.contains(query!!, true) }
            LazyColumn {
                itemsIndexed(shown, key = { _, a -> a.pkg }) { i, a ->
                    val on = remember(version, a.pkg) { a.isGame(c) }
                    val top = if (i == 0) 24.dp else 0.dp
                    val bottom = if (i == shown.lastIndex) 24.dp else 0.dp
                    fun flip() {
                        if (!on == a.systemGame) Store.remove(c, "game:${a.pkg}") else Store.put(c, "game:${a.pkg}", !on)
                        version++
                    }
                    Column(Modifier.padding(horizontal = 10.dp).clip(RoundedCornerShape(top, top, bottom, bottom)).background(CardBg)) {
                        Box(Modifier.offset()) {
                            Row(Modifier.fillMaxWidth().clickable { flip() }.height(56.dp).padding(start = 18.dp, end = 22.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Image(a.icon, null, Modifier.size(28.dp))
                                Spacer(Modifier.width(16.dp))
                                Text(a.label, Modifier.weight(1f), color = Ink, fontSize = 17.sp, maxLines = 1)
                                if (remember(version, a.pkg) { Store.has(c, "game:${a.pkg}") })
                                    Text("User-defined", Modifier.padding(horizontal = 8.dp), color = Gray, fontSize = 13.sp)
                                Toggle(on) { flip() }
                            }
                        }
                        if (i != shown.lastIndex) Divider(62.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun PerfListScreen(go: (Screen) -> Unit, back: () -> Unit) {
    val c = LocalContext.current
    val apps = rememberApps()
    Column(Modifier.fillMaxSize()) {
        TopBar("CPU and GPU Settings", back)
        val games = apps?.filter { it.isGame(c) }
        when {
            games == null -> Text("Loading…", Modifier.padding(28.dp), color = Gray)
            games.isEmpty() -> Text("No games found. Mark an app as a game in Game category settings.",
                Modifier.padding(28.dp), color = Gray)
            else -> LazyColumn(Modifier.clip(RoundedCornerShape(24.dp))) {
                itemsIndexed(games) { _, a -> AppRow(a, { go(Screen.Perf(a)) }) }
            }
        }
    }
}

@Composable
fun PerfScreen(app: AppEntry, back: () -> Unit) {
    val c = LocalContext.current
    fun k(s: String) = "perf:${app.pkg}:$s"
    val saved = remember { listOf(Store.int(c, k("cpu")), Store.int(c, k("gpu")), Store.int(c, k("pre")), Store.int(c, k("tex")), Store.int(c, k("msaa"))) }
    var v by remember { mutableStateOf(saved) }
    fun set(i: Int, x: Int) { v = v.toMutableList().also { it[i] = x } }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(12.dp))
            Card {
                Row(Modifier.height(76.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(72.dp)) {
                        Image(app.icon, null, Modifier.padding(start = 20.dp).size(48.dp))
                        Box(Modifier.shadow(3.dp, CircleShape).clip(CircleShape).background(Color(0xF2FAF8F5))) { BackBtn(back) }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(app.label, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(app.pkg, color = Gray, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
            Label("AP clock limitation", true)
            Card {
                listOf("CPU", "GPU").forEachIndexed { i, t ->
                    Row(Modifier.fillMaxWidth().clickable { set(i, 1 - v[i]) }.height(60.dp).padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Radio(v[i] == 1); Spacer(Modifier.width(20.dp)); Text(t, color = Ink, fontSize = 17.sp)
                    }
                    if (i == 0) Divider(16.dp)
                }
            }
            Label("GPU settings", true)
            Text("The following settings will cause the game to restart when saved.",
                Modifier.padding(start = 28.dp, end = 28.dp, bottom = 9.dp), color = Gray, fontSize = 13.sp, lineHeight = 17.sp)
            Card {
                Row(Modifier.clickable { set(2, 1 - v[2]) }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PreTransform", color = Ink, fontSize = 17.sp)
                        Text("Improve texture quality or enhance game frames more stable.", color = Gray, fontSize = 13.sp, lineHeight = 17.sp)
                    }
                    Spacer(Modifier.width(16.dp)); Toggle(v[2] == 1) { set(2, if (it) 1 else 0) }
                }
                Divider(16.dp)
                Column(Modifier.padding(top = 18.dp, bottom = 12.dp)) {
                    Column(Modifier.padding(horizontal = 18.dp)) {
                        Text("Texture Filter", color = Ink, fontSize = 17.sp)
                        Text("Improve texture quality or enhance game frames more stable.", color = Gray, fontSize = 13.sp, lineHeight = 17.sp)
                    }
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("Default", "Performance", "Quality").forEachIndexed { i, t ->
                            if (i > 0) Box(Modifier.size(1.dp, 60.dp).background(Line))
                            Column(Modifier.weight(1f).clickable { set(3, i) }.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(t, color = Ink, fontSize = 13.sp)
                                Spacer(Modifier.height(12.dp)); Radio(v[3] == i)
                            }
                        }
                    }
                }
                Divider(16.dp)
                Column(Modifier.padding(18.dp)) {
                    Text("Multisample anti-aliasing (MSAA)", color = Ink, fontSize = 17.sp)
                    Text("Remove aliasing of an object or enhance game frames more stable.", color = Gray, fontSize = 13.sp, lineHeight = 17.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SeekBar(v[4], 3, false, Modifier.weight(1f)) { set(4, it) }
                        Text("${listOf(0, 2, 4, 8)[v[4]]}x", Modifier.width(44.dp).padding(start = 16.dp),
                            color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(90.dp))
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
            .shadow(6.dp, CircleShape).clip(CircleShape).background(Color(0xFFF9F9FB)).height(52.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(98.dp).fillMaxHeight().clickable(onClick = back), Alignment.Center) {
                Text("Cancel", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.size(1.dp, 16.dp).background(Line))
            val dirty = v != saved
            Box(Modifier.width(98.dp).fillMaxHeight().clickable(enabled = dirty) {
                listOf("cpu", "gpu", "pre", "tex", "msaa").forEachIndexed { i, s -> Store.put(c, k(s), v[i]) }
                back()
            }, Alignment.Center) {
                Text("Save", color = if (dirty) Ink else Color(0xFF98989B), fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FastForwardScreen(back: () -> Unit) {
    val c = LocalContext.current
    var on by remember { mutableStateOf(Store.bool(c, "ff")) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Game Intro Fast-Forward", back)
        Card { SwitchRow("Game Intro Fast-Forward", on) { on = it; Store.put(c, "ff", it) } }
        Text("Play intro sequences faster until gameplay begins.\n\nThis only saves your preference. Changing another game's speed requires system access.",
            Modifier.padding(28.dp), color = Gray, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
