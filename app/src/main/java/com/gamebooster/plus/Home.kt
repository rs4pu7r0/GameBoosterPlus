package com.gamebooster.plus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun DrawScope.letter(t: String, x: Float, y: Float, px: Float) {
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.color = android.graphics.Color.WHITE
    p.textSize = px
    p.textAlign = android.graphics.Paint.Align.CENTER
    p.isFakeBoldText = true
    drawContext.canvas.nativeCanvas.drawText(t, x, y + px * .36f, p)
}

private fun DrawScope.pair(front: String, back: String, fc: Color, bc: Color) {
    val w = size.width
    drawCircle(bc, w * .28f, Offset(w * .71f, w * .29f)); letter(back, w * .71f, w * .29f, w * .32f)
    drawCircle(fc, w * .36f, Offset(w * .37f, w * .63f)); letter(front, w * .37f, w * .63f, w * .38f)
}

private fun DrawScope.chip() {
    val w = size.width
    for (i in 0..2) {
        val o = w * (.31f + i * .17f)
        drawRoundRect(Color(0xFFA9B6E8), Offset(o, 0f), Size(w * .08f, w), CornerRadius(w * .04f))
        drawRoundRect(Color(0xFFA9B6E8), Offset(0f, o), Size(w, w * .08f), CornerRadius(w * .04f))
    }
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFF4FA8F5), Color(0xFF8173E8))),
        Offset(w * .12f, w * .12f), Size(w * .76f, w * .76f), CornerRadius(w * .16f))
}

private fun DrawScope.tag() {
    val w = size.width
    val path = Path().apply {
        moveTo(w * .1f, w * .07f); lineTo(w * .52f, w * .07f); lineTo(w * .94f, w * .5f)
        lineTo(w * .53f, w * .94f); lineTo(w * .1f, w * .48f); close()
    }
    drawPath(path, Color(0xFFEA5597))
    drawCircle(Color.White, w * .055f, Offset(w * .25f, w * .22f))
    val s = w * .065f
    drawLine(Color.White, Offset(w * .36f, w * .32f), Offset(w * .55f, w * .51f), s, StrokeCap.Round)
    drawLine(Color.White, Offset(w * .36f, w * .51f), Offset(w * .55f, w * .32f), s, StrokeCap.Round)
    for (x in listOf(.6f, .74f)) for (y in listOf(.58f, .72f)) drawCircle(Color.White, w * .05f, Offset(w * x, w * y))
}

private fun DrawScope.target() {
    val w = size.width; val c = Offset(w / 2, w / 2); val s = Stroke(w * .065f)
    drawCircle(Brush.linearGradient(listOf(Color(0xFFFFA53A), Color(0xFFF0362C))), w / 2)
    drawCircle(Color.White, w * .28f, c, style = s)
    drawCircle(Color.White, w * .1f, c, style = s)
    repeat(4) { rotate(it * 90f) {
        drawLine(Color.White, Offset(w / 2, w * .13f), Offset(w / 2, w * .33f), w * .065f, StrokeCap.Round)
    } }
}

private fun DrawScope.ff() {
    val w = size.width
    drawCircle(Color(0xFF1158AD), w * .45f)
    for (x in listOf(.25f, .5f)) drawPath(Path().apply {
        moveTo(w * x, w * .33f); lineTo(w * (x + .25f), w * .5f); lineTo(w * x, w * .67f); close()
    }, Color.White)
}

private fun DrawScope.play() {
    val w = size.width
    drawCircle(Color(0xFF2BB673), w / 2)
    drawPath(Path().apply {
        moveTo(w * .38f, w * .28f); lineTo(w * .74f, w * .5f); lineTo(w * .38f, w * .72f); close()
    }, Color.White)
}

private fun DrawScope.ram() {
    val w = size.width
    drawRoundRect(Color(0xFF7B61E8), Offset(0f, w * .2f), Size(w, w * .6f), CornerRadius(w * .12f))
    for (i in 0..2) drawRoundRect(Color.White, Offset(w * (.14f + i * .27f), w * .34f), Size(w * .18f, w * .32f), CornerRadius(w * .05f))
}

private fun DrawScope.hud() {
    val w = size.width
    drawRoundRect(Color(0xFF14A3B8), size = size, cornerRadius = CornerRadius(w * .25f))
    for ((i, h) in listOf(.25f, .5f, .37f).withIndex())
        drawRoundRect(Color.White, Offset(w * (.22f + i * .22f), w * (.75f - h)), Size(w * .13f, w * h), CornerRadius(w * .05f))
}

private fun DrawScope.broom() {
    val w = size.width
    drawCircle(Color(0xFFF08A24), w / 2)
    drawArc(Color.White, 30f, 300f, false, Offset(w * .25f, w * .25f), Size(w * .5f, w * .5f),
        style = Stroke(w * .09f, cap = StrokeCap.Round))
    drawCircle(Color.White, w * .1f)
}

private fun DrawScope.gfx() {
    val w = size.width
    drawRoundRect(Color(0xFF8A4FE0), size = size, cornerRadius = CornerRadius(w * .25f))
    drawRoundRect(Color.White, Offset(w * .2f, w * .25f), Size(w * .6f, w * .5f), CornerRadius(w * .06f), style = Stroke(w * .07f))
    drawCircle(Color.White, w * .08f, Offset(w * .5f, w * .5f))
}

@Composable
private fun Entry(title: String, desc: String, icon: DrawScope.() -> Unit, onClick: () -> Unit) {
    Card {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 15.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(28.dp), icon)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, color = Ink, fontSize = 17.sp)
                Spacer(Modifier.height(2.dp))
                Text(desc, color = Gray, fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
fun HomeScreen(go: (Screen) -> Unit) {
    var about by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar("Game Booster +", null) { MoreMenu(listOf("About" to { about = true })) }
        Entry("My games", "Open your games with Game Booster turned on.", { play() }) { go(Screen.Games) }
        Entry("GFX Tool", "Set resolution, refresh rate and graphics profile for each game.", { gfx() }) { go(Screen.Gfx) }
        Entry("RAM Booster", "Check memory usage and clear background apps.", { ram() }) { go(Screen.Ram) }
        Entry("Game HUD", "Customize the info shown on the screen while you play.", { hud() }) { go(Screen.Hud) }
        Entry("Auto clear & boost", "Clear background apps automatically and choose what turns on while playing.", { broom() }) { go(Screen.Auto) }
        Entry("Game controller key remapping", "You can remap the keys of the game controller to other desired keys.",
            { pair("A", "B", Color(0xFFF9CF3F), Color(0xFF38CC8E)) }) { go(Screen.Profiles(false)) }
        Entry("Gamepad Touch Mapping", "Map gamepad input to screen touches so you can control touch-only games with a gamepad.",
            { pair("X", "Y", Color(0xFF0D4FB0), Color(0xFFEF3B4B)) }) { go(Screen.Profiles(true)) }
        Entry("CPU and GPU Settings", "You can change CPU and GPU settings applied to games.",
            { chip() }) { go(Screen.PerfList) }
        Entry("Game category settings", "You can change an app to a game or a game to an app.",
            { tag() }) { go(Screen.Category) }
        Entry("Aim assist", "Shows a reticle on the game screen.", { target() }) { go(Screen.Aim) }
        Entry("Game Intro Fast-Forward", "Play intro sequences faster until gameplay begins.",
            { ff() }) { go(Screen.FastForward) }
    }
    if (about) AlertDialog({ about = false },
        confirmButton = { TextButton({ about = false }) { Text("OK") } },
        title = { Text("Game Booster + 1.2") },
        text = { Text("Aim assist works as a real overlay. Key remapping, touch mapping, CPU/GPU and fast-forward only save settings: applying them needs system or root access.") })
}
