package com.gamebooster.plus

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

val buttons = listOf("A button", "B button", "X button", "Y button", "Left bumper", "Right bumper",
    "Left trigger", "Right trigger", "Left stick button", "Right stick button", "Select", "Start")
private val short = listOf("A", "B", "X", "Y", "LB", "RB", "LT", "RT", "L3", "R3", "SE", "ST")
private val faces = listOf(Color(0xFF86D433) to Color(0xFF5C9F1D), Color(0xFFDD2C2C) to Color(0xFF97201F),
    Color(0xFF4797EF) to Color(0xFF2D639F), Color(0xFFEEB13A) to Color(0xFFB98426))

@Composable
private fun PadIcon(i: Int) {
    Box(Modifier.size(30.dp), Alignment.Center) {
        if (i < 4) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(faces[i].second).padding(2.dp)
                .clip(CircleShape).background(faces[i].first), Alignment.Center) {
                Text(short[i], color = Color.White, fontSize = 12.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(short[i], color = Color(0xFF333333), fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold)
            Canvas(Modifier.size(28.dp, 14.dp)) {
                val w = size.width; val h = size.height
                val p = Path()
                when (i) {
                    4 -> { p.moveTo(0f, 0f); p.lineTo(w * .85f, 0f); p.lineTo(w, h / 2); p.lineTo(w * .85f, h); p.lineTo(0f, h) }
                    5 -> { p.moveTo(w, 0f); p.lineTo(w * .15f, 0f); p.lineTo(0f, h / 2); p.lineTo(w * .15f, h); p.lineTo(w, h) }
                    6 -> { p.moveTo(0f, h * .25f); p.lineTo(w, 0f); p.lineTo(w, h * .7f); p.lineTo(0f, h) }
                    7 -> { p.moveTo(w, h * .25f); p.lineTo(0f, 0f); p.lineTo(0f, h * .7f); p.lineTo(w, h) }
                    else -> p.addOval(androidx.compose.ui.geometry.Rect(Offset(w * .25f, 0f), Size(h, h)))
                }
                p.close()
                drawPath(p, Color(0xFF4D4D4D))
            }
        }
    }
}

private fun names(c: android.content.Context, touch: Boolean) =
    Store.str(c, if (touch) "touchProfiles" else "keyProfiles", "game1").split("\n").filter { it.isNotBlank() }

@Composable
private fun RedPad() {
    Box(Modifier.size(28.dp, 16.dp).clip(CircleShape).background(Color(0xFFE02B2B)), Alignment.Center) {
        Text("+ ∷", color = Color.White, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ProfilesScreen(touch: Boolean, go: (Screen) -> Unit, back: () -> Unit) {
    val c = LocalContext.current
    var list by remember { mutableStateOf(names(c, touch)) }
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    fun save(l: List<String>) { list = l; Store.put(c, if (touch) "touchProfiles" else "keyProfiles", l.joinToString("\n")) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(if (touch) "Touch Mapping" else "Key remapping", back) {
            MoreMenu(listOf("Add profile" to { text = ""; adding = true }))
        }
        Label("Profiles")
        Card {
            list.forEach { n ->
                Row(Modifier.fillMaxWidth()
                    .clickable { go(if (touch) Screen.EditTouch(n) else Screen.EditKeys(n)) }
                    .padding(start = 20.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    RedPad(); Spacer(Modifier.width(14.dp))
                    Text(n, Modifier.weight(1f), color = Ink, fontSize = 17.sp)
                    MoreMenu(listOf("Delete" to { save(list - n) }))
                }
            }
            Text("+  Add profile", Modifier.fillMaxWidth().clickable { text = ""; adding = true }.padding(20.dp),
                color = LinkBlue, fontSize = 16.sp)
        }
    }
    if (adding) AlertDialog({ adding = false },
        title = { Text("Profile name") },
        text = { OutlinedTextField(text, { text = it.replace("\n", "") }, singleLine = true) },
        dismissButton = { TextButton({ adding = false }) { Text("Cancel") } },
        confirmButton = { TextButton({
            val t = text.trim()
            if (t.isNotEmpty() && t !in list) { save(list + t); adding = false }
        }) { Text("Add") } })
}

@Composable
fun EditKeysScreen(name: String, back: () -> Unit) {
    val c = LocalContext.current
    fun key(b: String) = "key:$name:$b"
    val map = remember { mutableStateMapOf<String, String>().apply { buttons.forEach { put(it, Store.str(c, key(it), it)) } } }
    var picking by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Edit profile", back) {
            MoreMenu(listOf("Reset buttons" to { buttons.forEach { map[it] = it; Store.remove(c, key(it)) } }))
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Label("Edit Profile")
            Card(Modifier.padding(horizontal = 10.dp)) {
                Row(Modifier.padding(horizontal = 22.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    RedPad(); Spacer(Modifier.width(14.dp)); Text(name, color = Ink, fontSize = 17.sp)
                }
            }
            Label("Edit buttons")
            Card(Modifier.padding(horizontal = 10.dp)) {
                buttons.forEachIndexed { i, b ->
                    Row(Modifier.fillMaxWidth().clickable { picking = b }.height(74.dp).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        PadIcon(i); Spacer(Modifier.width(18.dp))
                        Column {
                            Text(b, color = Ink, fontSize = 17.sp)
                            Text(map[b] ?: b, color = LinkBlue, fontSize = 13.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    picking?.let { b ->
        AlertDialog({ picking = null },
            title = { Text(b) },
            confirmButton = { TextButton({ picking = null }) { Text("Cancel") } },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    buttons.forEach { t ->
                        Row(Modifier.fillMaxWidth().clickable {
                            map[b] = t; Store.put(c, key(b), t); picking = null
                        }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Radio(map[b] == t); Spacer(Modifier.width(14.dp)); Text(t, fontSize = 16.sp)
                        }
                    }
                }
            })
    }
}

@Composable
fun EditTouchScreen(name: String, back: () -> Unit) {
    val c = LocalContext.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    val pos = remember {
        mutableStateMapOf<Int, Offset>().apply {
            for (i in 0..7) put(i, Offset(Store.float(c, "tx:$name:$i", .12f + (i % 4) * .22f),
                Store.float(c, "ty:$name:$i", if (i < 4) .3f else .55f)))
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(name, back)
        Text("Drag each button to where it should touch the screen. Positions are saved automatically.",
            Modifier.padding(horizontal = 28.dp, vertical = 6.dp), color = Gray, fontSize = 13.sp)
        Card(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Box(Modifier.fillMaxSize().onSizeChanged { area = it }) {
                for (i in 0..7) {
                    Box(Modifier.offset {
                        val p = pos.getValue(i)
                        IntOffset((p.x * (area.width - 44.dp.toPx())).roundToInt(), (p.y * (area.height - 44.dp.toPx())).roundToInt())
                    }.size(44.dp).clip(CircleShape).background(Blue.copy(alpha = .12f))
                        .pointerInput(i) {
                            detectDragGestures(onDragEnd = {
                                Store.put(c, "tx:$name:$i", pos.getValue(i).x); Store.put(c, "ty:$name:$i", pos.getValue(i).y)
                            }) { change, d ->
                                change.consume()
                                val p = pos.getValue(i)
                                pos[i] = Offset((p.x + d.x / maxOf(1, area.width)).coerceIn(0f, 1f),
                                    (p.y + d.y / maxOf(1, area.height)).coerceIn(0f, 1f))
                            }
                        }, Alignment.Center) { PadIcon(i) }
                }
            }
        }
    }
}
