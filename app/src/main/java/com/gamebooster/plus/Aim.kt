package com.gamebooster.plus

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val scenes = listOf(
    listOf(Color(0xFF52613E), Color(0xFF1C2718), Color(0xFF090D08)),
    listOf(Color(0xFF7A5A3C), Color(0xFF33231A), Color(0xFF0E0907)),
    listOf(Color(0xFF3E5468), Color(0xFF182430), Color(0xFF070B10)),
)

private fun DrawScope.scene(cfg: ReticleCfg, i: Int) {
    drawRect(Brush.radialGradient(scenes[i], Offset(size.width * .45f, size.height * .2f), size.maxDimension * .8f))
    drawContext.canvas.nativeCanvas.let {
        drawReticle(it, size.width / 2, size.height / 2, (10 + cfg.size * 6) * density,
            (1f + cfg.thick * .7f) * density, cfg.shape, reticleColors[cfg.color], 255 * (cfg.opacity + 1) / 7)
    }
}

@Composable
fun AimScreen(go: (Screen) -> Unit, back: () -> Unit) {
    val c = LocalContext.current
    var on by remember { mutableStateOf(ReticleService.view != null) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Aim assist", back)
        Card {
            SwitchRow("Aim assist", on) {
                if (it && !Settings.canDrawOverlays(c)) {
                    c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}")))
                } else {
                    ReticleService.set(c, it); on = it
                }
            }
            Divider()
            Box(Modifier.fillMaxWidth().clickable { go(Screen.ReticleSettings) }.padding(18.dp)) {
                Text("Reticle settings", color = Ink, fontSize = 17.sp)
            }
        }
        Text("Shows a reticle on the game screen. Allow \"Display over other apps\" the first time, then turn the switch on again.",
            Modifier.padding(28.dp), color = Gray, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun Stepper(title: String, value: Int, onChange: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
        Text(title, color = Ink, fontSize = 17.sp)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { onChange(maxOf(0, value - 1)) }, Alignment.Center) {
                Text("−", color = Color(0xFFF0473E), fontSize = 28.sp)
            }
            SeekBar(value, 6, true, Modifier.weight(1f).padding(horizontal = 6.dp), onChange)
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { onChange(minOf(6, value + 1)) }, Alignment.Center) {
                Text("+", color = Color(0xFF25C95A), fontSize = 28.sp)
            }
        }
    }
}

@Composable
fun ReticleScreen(go: (Screen) -> Unit, back: () -> Unit) {
    val c = LocalContext.current
    var cfg by remember { mutableStateOf(ReticleCfg.load(c)) }
    var auto by remember { mutableStateOf(Store.bool(c, "r.auto", true)) }
    var sceneIdx by remember { mutableIntStateOf(0) }
    fun update(n: ReticleCfg) { cfg = n; n.save(c); ReticleService.view?.invalidate() }
    LaunchedEffect(auto) { while (auto) { delay(3000); sceneIdx = (sceneIdx + 1) % scenes.size } }
    Column(Modifier.fillMaxSize()) {
        TopBar("Reticle settings", back)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Card { SwitchRow("Background auto change", auto) { auto = it; Store.put(c, "r.auto", it) } }
            Spacer(Modifier.height(16.dp))
            Canvas(Modifier.padding(horizontal = 10.dp).fillMaxWidth().aspectRatio(2.06f)
                .clip(RoundedCornerShape(24.dp))) { scene(cfg, sceneIdx) }
            Spacer(Modifier.height(20.dp))
            Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFE4E4E6)).clickable { go(Screen.FullPreview) }
                .padding(horizontal = 34.dp, vertical = 18.dp)) {
                Text("Fullscreen preview", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            Card {
                Text("Shape", Modifier.padding(start = 18.dp, top = 6.dp), color = Ink, fontSize = 17.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(SHAPES) { s ->
                        val sel = s == cfg.shape
                        Canvas(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Color(0xFFBCD2FF) else CardBg)
                            .border(if (sel) 3.dp else 1.dp, if (sel) Blue else Line, RoundedCornerShape(14.dp))
                            .clickable { update(cfg.copy(shape = s)) }) {
                            drawReticle(drawContext.canvas.nativeCanvas, size.width / 2, size.height / 2,
                                size.width * .35f, 2.2.dp.toPx(), s, 0xFF222222.toInt(), 255)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Card {
                Stepper("Size", cfg.size) { update(cfg.copy(size = it)) }
                Divider()
                Stepper("Line thickness", cfg.thick) { update(cfg.copy(thick = it)) }
                Divider()
                Stepper("Opacity", cfg.opacity) { update(cfg.copy(opacity = it)) }
                Divider()
                Column(Modifier.padding(18.dp)) {
                    Text("Color", color = Ink, fontSize = 17.sp)
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        reticleColors.forEachIndexed { i, col ->
                            Box(Modifier.size(36.dp).clip(CircleShape).background(Color(col))
                                .border(if (i == cfg.color) 3.dp else 1.dp, if (i == cfg.color) Blue else Line, CircleShape)
                                .clickable { update(cfg.copy(color = i)) })
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun FullPreview(back: () -> Unit) {
    val c = LocalContext.current
    val cfg = remember { ReticleCfg.load(c) }
    Canvas(Modifier.fillMaxSize().clickable(onClick = back)) { scene(cfg, 0) }
}
