package app.thetahatch.kidshome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush as GBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke as DStroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.thetahatch.kidshome.data.Brush
import app.thetahatch.kidshome.data.Painter
import app.thetahatch.kidshome.data.Stroke

/**
 * 🎨 いろ を つくる：右 の にじ で 色合い、四角 で あかるさ・あざやかさ。
 * 「しろ を まぜる」「くろ を まぜる」「となり の いろ」で えのぐ みたい に ちょっと ずつ かえられる。
 */
@Composable
fun ColorMakerDialog(theme: KidTheme, initial: Color, onDismiss: () -> Unit, onPick: (Color) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toArgb(), it) } }
    var h by remember { mutableFloatStateOf(hsv[0]) }
    var s by remember { mutableFloatStateOf(hsv[1]) }
    var v by remember { mutableFloatStateOf(hsv[2]) }
    val cur = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))
    Dialog(onDismissRequest = onDismiss) {
        RetroWindow(theme, Modifier.width(560.dp), title = "🎨 いろ を つくる", titleColor = theme.titleBars[0]) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                // あざやかさ（よこ）× あかるさ（たて）
                val hue = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, 1f, 1f)))
                Box(
                    Modifier.size(260.dp).clip(RoundedCornerShape(12.dp)).border(3.dp, theme.outline, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            fun at(o: Offset) { s = (o.x / size.width).coerceIn(0f, 1f); v = (1f - o.y / size.height).coerceIn(0f, 1f) }
                            detectTapGestures { at(it) }
                        }
                        .pointerInput(Unit) {
                            fun at(o: Offset) { s = (o.x / size.width).coerceIn(0f, 1f); v = (1f - o.y / size.height).coerceIn(0f, 1f) }
                            detectDragGestures(onDragStart = { at(it) }) { ch, _ -> at(ch.position) }
                        },
                ) {
                    Canvas(Modifier.size(260.dp)) {
                        drawRect(GBrush.horizontalGradient(listOf(Color.White, hue)))
                        drawRect(GBrush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val p = Offset(s * size.width, (1f - v) * size.height)
                        drawCircle(Color.White, 14.dp.toPx(), p, style = DStroke(4.dp.toPx()))
                        drawCircle(Color.Black, 16.dp.toPx(), p, style = DStroke(1.5.dp.toPx()))
                    }
                }
                Spacer(Modifier.width(12.dp))
                // にじ（色合い）
                Box(
                    Modifier.size(44.dp, 260.dp).clip(RoundedCornerShape(12.dp)).border(3.dp, theme.outline, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) { detectTapGestures { h = (it.y / size.height * 360f).coerceIn(0f, 359.9f) } }
                        .pointerInput(Unit) {
                            detectDragGestures(onDragStart = { h = (it.y / size.height * 360f).coerceIn(0f, 359.9f) }) { ch, _ -> h = (ch.position.y / size.height * 360f).coerceIn(0f, 359.9f) }
                        },
                ) {
                    Canvas(Modifier.size(44.dp, 260.dp)) {
                        drawRect(GBrush.verticalGradient((0..12).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 30f % 360f, 1f, 1f))) }))
                        val y = h / 360f * size.height
                        drawRect(Color.White, Offset(0f, y - 3.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 6.dp.toPx()), style = DStroke(3.dp.toPx()))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.width(170.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(96.dp).clip(CircleShape).background(cur).border(4.dp, theme.outline, CircleShape))
                    RetroButton("⚪ しろ を まぜる", theme, Color.White, fontSize = 14) { s = (s * 0.8f); v = (v + (1f - v) * 0.2f) }
                    RetroButton("⚫ くろ を まぜる", theme, Color.White, fontSize = 14) { v *= 0.82f }
                    Row {
                        RetroButton("◀", theme, Color.White, fontSize = 14) { h = (h - 15f + 360f) % 360f }
                        Spacer(Modifier.width(6.dp))
                        RetroButton("▶", theme, Color.White, fontSize = 14) { h = (h + 15f) % 360f }
                    }
                    RetroButton("✅ これ に する", theme, theme.titleBars[2], fontSize = 18) { onPick(cur) }
                }
            }
        }
    }
}

/**
 * ⚙️ ペン先：画材 と 大きさ・こさ を えらんで、見本 で たしかめる（ArtRage の ツール せってい みたい に）。
 */
@Composable
fun TipDialog(
    theme: KidTheme, brush: Brush, color: Color, penSize: Float, opacity: Float,
    minSize: Float, maxSize: Float,
    onBrush: (Brush) -> Unit, onSize: (Float) -> Unit, onOpacity: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        RetroWindow(theme, Modifier.width(620.dp), title = "⚙️ ペン先 ・ ${brush.emoji} ${brush.label}", titleColor = theme.titleBars[1]) {
            Column(Modifier.padding(14.dp)) {
                // 見本（白い 紙 に なみなみ の 線）
                Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)).border(3.dp, theme.outline, RoundedCornerShape(12.dp)).background(Color.White)) {
                    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                        val n = 60
                        val pts = FloatArray(n * 2) { i ->
                            val k = i / 2
                            if (i % 2 == 0) size.width * (0.08f + 0.84f * k / (n - 1)) else size.height * (0.5f + 0.25f * kotlin.math.sin(k / (n - 1f) * 6.283f))
                        }
                        val pr = FloatArray(n) { 0.3f + 0.7f * kotlin.math.sin(it / (n - 1f) * 3.1416f) }
                        drawContext.canvas.nativeCanvas.let { c ->
                            Painter.draw(c, Stroke(pts, color.toArgb(), penSize, brush, 7, if (brush == Brush.PEN || brush == Brush.PENCIL || brush == Brush.INK) pr else null, opacity))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("おおきさ", fontSize = 15.sp, color = theme.outline)
                Slider(value = penSize, onValueChange = onSize, valueRange = minSize..maxSize)
                Text("こさ（うすく ⇔ こく）", fontSize = 15.sp, color = theme.outline)
                Slider(value = opacity, onValueChange = onOpacity, valueRange = 0.1f..1f)
                Text("がざい", fontSize = 15.sp, color = theme.outline)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    Brush.entries.filter { it != Brush.ERASER && it != Brush.FINGER }.forEach { b ->
                        Column(Modifier.padding(4.dp).clickable { onBrush(b) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(if (b == brush) theme.titleBars[0] else Color.White)
                                    .border(3.dp, theme.outline, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) { Text(b.emoji, fontSize = 26.sp) }
                            Text(b.label, fontSize = 11.sp, color = theme.outline)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                RetroButton("✅ これ で かく", theme, theme.titleBars[2], fontSize = 18, modifier = Modifier.align(Alignment.End)) { onDismiss() }
            }
        }
    }
}
