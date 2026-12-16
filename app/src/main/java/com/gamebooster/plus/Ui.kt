package com.gamebooster.plus

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

val Bg = Color(0xFFF1F1F3)
val CardBg = Color(0xFFFDFDFF)
val Blue = Color(0xFF387AFF)
val LinkBlue = Color(0xFF3E72D1)
val Gray = Color(0xFF858588)
val Line = Color(0xFFE5E5E8)
val Ink = Color(0xFF0C0C0C)

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.padding(horizontal = 10.dp).fillMaxWidth()
        .clip(RoundedCornerShape(24.dp)).background(CardBg), content = content)
}

@Composable
fun Divider(start: Dp = 18.dp) {
    Box(Modifier.padding(start = start, end = 16.dp).fillMaxWidth().height(1.dp).background(Line))
}

@Composable
fun Label(text: String, bold: Boolean = false) {
    Text(text, Modifier.padding(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 9.dp),
        color = if (bold) Color(0xFF252525) else Gray, fontSize = if (bold) 14.sp else 13.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
}

@Composable
fun IconBtn(onClick: () -> Unit, draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    Box(Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Canvas(Modifier.size(22.dp), draw)
    }
}

@Composable
fun BackBtn(onClick: () -> Unit) = IconBtn(onClick) {
    val w = size.width; val s = 1.8.dp.toPx()
    drawLine(Ink, Offset(w * .65f, w * .12f), Offset(w * .28f, w * .5f), s, StrokeCap.Round)
    drawLine(Ink, Offset(w * .28f, w * .5f), Offset(w * .65f, w * .88f), s, StrokeCap.Round)
}

@Composable
fun SearchBtn(onClick: () -> Unit) = IconBtn(onClick) {
    val w = size.width; val s = 1.8.dp.toPx()
    drawCircle(Ink, w * .33f, Offset(w * .43f, w * .43f), style = Stroke(s))
    drawLine(Ink, Offset(w * .67f, w * .67f), Offset(w * .92f, w * .92f), s, StrokeCap.Round)
}

@Composable
fun MoreMenu(items: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconBtn({ open = true }) {
            for (f in listOf(.15f, .5f, .85f))
                drawCircle(Ink, 1.8.dp.toPx(), Offset(size.width / 2, size.height * f))
        }
        DropdownMenu(open, { open = false }, Modifier.background(CardBg)) {
            items.forEach { (t, a) ->
                DropdownMenuItem({ Text(t, color = Ink) }, { open = false; a() })
            }
        }
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = if (onBack == null) 28.dp else 12.dp, end = 12.dp)
        .height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) { BackBtn(onBack); Spacer(Modifier.width(5.dp)) }
        Text(title, Modifier.weight(1f), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (on) 16.dp else 2.dp, label = "thumb")
    Box(Modifier.size(35.dp, 20.dp).clip(CircleShape)
        .background(if (on) Blue else Color(0xFF9A9A9D)).clickable { onChange(!on) }) {
        Box(Modifier.offset(x = x, y = 2.dp).size(16.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
fun Radio(on: Boolean) {
    Canvas(Modifier.size(20.dp)) {
        drawCircle(if (on) Blue else Color(0xFFA0A0A3), size.width / 2 - 1.dp.toPx(), style = Stroke(1.6.dp.toPx()))
        if (on) drawCircle(Blue, size.width * .25f)
    }
}

@Composable
fun SeekBar(value: Int, max: Int, dots: Boolean, modifier: Modifier, onChange: (Int) -> Unit) {
    val cb by rememberUpdatedState(onChange)
    Canvas(modifier.height(36.dp)
        .pointerInput(max) {
            detectTapGestures { o ->
                val pad = 10.dp.toPx()
                cb(((o.x - pad) / (size.width - 2 * pad) * max).roundToInt().coerceIn(0, max))
            }
        }
        .pointerInput(max) {
            detectHorizontalDragGestures { ch, _ ->
                val pad = 10.dp.toPx()
                cb(((ch.position.x - pad) / (size.width - 2 * pad) * max).roundToInt().coerceIn(0, max))
            }
        }) {
        val pad = 10.dp.toPx(); val cy = size.height / 2; val h = 14.dp.toPx()
        val span = size.width - 2 * pad
        drawRoundRect(Color(0xFFE4E4E8), Offset(0f, cy - h / 2),
            androidx.compose.ui.geometry.Size(size.width, h), CornerRadius(h / 2))
        if (dots) for (i in 0..max) drawCircle(Color(0xFFA5A5A8), 4.dp.toPx(), Offset(pad + span * i / max, cy))
        val c = Offset(pad + span * value / max, cy)
        drawCircle(Color.White, 9.dp.toPx(), c)
        drawCircle(Blue, 9.dp.toPx(), c, style = Stroke(2.dp.toPx()))
    }
}

@Composable
fun SwitchRow(title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = Ink, fontSize = 17.sp)
        Toggle(on, onChange)
    }
}
