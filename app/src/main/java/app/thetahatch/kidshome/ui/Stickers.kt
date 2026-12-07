package app.thetahatch.kidshome.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.thetahatch.kidshome.data.Sticker
import app.thetahatch.kidshome.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * ホームの上に はった ふせん。ゆびで うごかせて、タップで大きく見る・はがす。
 * 小さめ に して、はじめ は 下 の はし に ならべる。左下 の 📌 で ぜんぶ しまえる（おぼえる）。
 */
@Composable
fun StickerLayer(theme: KidTheme, stickers: List<Sticker>, width: Dp, height: Dp) {
    if (stickers.isEmpty()) return
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("home", android.content.Context.MODE_PRIVATE) }
    var hidden by remember { mutableStateOf(prefs.getBoolean("stickersHidden", false)) }
    var open by remember { mutableStateOf<Sticker?>(null) }
    if (!hidden) stickers.forEach { s ->
        androidx.compose.runtime.key(s.id) {
            if (s.stamp != null) FloatingStamp(s, width, height) { open = s } else StickerNote(theme, s, width, height) { open = s }
        }
    }
    // 📌 しまう・だす
    Box(
        Modifier.offset(x = 6.dp, y = height - 52.dp).clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.85f)).border(2.dp, theme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .pointerInput(hidden) { detectTapGestures { hidden = !hidden; prefs.edit().putBoolean("stickersHidden", hidden).apply() } }
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) { Text(if (hidden) "📌 ${stickers.size}" else "📌 しまう", fontSize = 14.sp, color = theme.outline) }
    open?.let { s -> StickerDialog(theme, s) { open = null } }
}

@Composable
private fun stickerImage(s: Sticker): ImageBitmap? {
    val context = LocalContext.current
    val img by produceState<ImageBitmap?>(null, s.image, s.stamp) {
        val st = s.stamp
        if (st != null) { value = withContext(Dispatchers.IO) { app.thetahatch.kidshome.data.StampLibrary.bitmap(st)?.asImageBitmap() }; return@produceState }
        value = s.image?.let { name ->
            withContext(Dispatchers.IO) { BitmapFactory.decodeFile(File(File(context.filesDir, "stickers"), name).path)?.asImageBitmap() }
        }
    }
    return img
}

@Composable
private fun StickerNote(theme: KidTheme, s: Sticker, width: Dp, height: Dp, onOpen: () -> Unit) {
    val density = LocalDensity.current
    val wPx = with(density) { width.toPx() }
    val hPx = with(density) { height.toPx() }
    var pos by remember(s.x, s.y) { mutableStateOf(Offset(s.x * wPx, s.y * hPx)) }
    val img = stickerImage(s)
    Box(
        Modifier
            .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
            .rotate(s.rotation)
            .width(100.dp)
            .stickerShadow(theme.outline.copy(alpha = 0.35f), 4.dp, 4.dp)
            .background(Color(s.color))
            .border(2.dp, theme.outline.copy(alpha = 0.5f))
            .pointerInput(s.id) {
                detectDragGestures(
                    onDrag = { change, d -> change.consume(); pos += d },
                    onDragEnd = { Store.moveSticker(s.id, pos.x / wPx, pos.y / hPx) },
                )
            }
            .pointerInput(s.id) { detectTapGestures { onOpen() } }
            .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
    ) {
        if (img != null) {
            Image(img, null, Modifier.fillMaxWidth().heightIn(max = 90.dp), contentScale = ContentScale.Fit)
        } else {
            Text(s.text, fontFamily = DotFont, fontSize = 12.sp, color = theme.outline, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        // マスキングテープ
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = (-22).dp).size(width = 56.dp, height = 18.dp)
                .rotate(-4f).background(theme.titleBars[0].copy(alpha = 0.75f)).size(width = 40.dp, height = 12.dp)
        )
    }
}

/** スタンプライブラリの シール：紙なしで、ふわふわ うかぶ */
@Composable
private fun FloatingStamp(s: Sticker, width: Dp, height: Dp, onOpen: () -> Unit) {
    val density = LocalDensity.current
    val wPx = with(density) { width.toPx() }
    val hPx = with(density) { height.toPx() }
    var pos by remember(s.x, s.y) { mutableStateOf(Offset(s.x * wPx, s.y * hPx)) }
    val img = stickerImage(s)
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "float")
    val phase = (s.id.hashCode() % 1000) / 1000f
    val bob by t.animateFloat(
        -10f, 10f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2200 + (phase * 900).toInt()), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "bob",
    )
    val tilt by t.animateFloat(
        -6f, 6f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3100 + (phase * 700).toInt()), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "tilt",
    )
    if (img == null) return
    Image(
        img, null,
        Modifier
            .offset { IntOffset(pos.x.roundToInt(), (pos.y + bob * density.density).roundToInt()) }
            .rotate(s.rotation + tilt)
            .size(84.dp)
            .pointerInput(s.id) {
                detectDragGestures(
                    onDrag = { change, d -> change.consume(); pos += d },
                    onDragEnd = { Store.moveSticker(s.id, pos.x / wPx, pos.y / hPx) },
                )
            }
            .pointerInput(s.id) { detectTapGestures { onOpen() } },
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun StickerDialog(theme: KidTheme, s: Sticker, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val img = stickerImage(s)
    Dialog(onDismissRequest = onDismiss) {
        RetroWindow(theme, Modifier.width(520.dp), title = "ふせん", titleColor = theme.titleBars[1]) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(s.color)).padding(12.dp)) {
                    if (img != null) Image(img, null, Modifier.fillMaxWidth().heightIn(max = 420.dp), contentScale = ContentScale.Fit)
                    else DotText(s.text, theme, 22)
                }
                Row(Modifier.padding(top = 16.dp)) {
                    RetroButton("もどる", theme, theme.titleBars[1], onClick = onDismiss)
                    RetroButton("はがす", theme, Color.White, modifier = Modifier.padding(start = 12.dp)) {
                        Store.removeSticker(context, s.id)
                        onDismiss()
                    }
                }
            }
        }
    }
}
