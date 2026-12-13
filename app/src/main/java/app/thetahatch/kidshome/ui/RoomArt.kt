package app.thetahatch.kidshome.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * 🌳 ツリーハウス・カフェ の へや の 絵（assets/room。Gemini で 作った 水彩 の 素材、docs/design）。
 * 背景 は 水色 と ピンク の 2 まい。家具 は 透過 の 絵。うさぎ の 5 にん しまい。
 */
object RoomArt {
    private val cache = HashMap<String, ImageBitmap?>()

    fun get(c: Context, name: String): ImageBitmap? = cache.getOrPut(name) {
        runCatching { c.assets.open("room/$name").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    }

    /** うさぎ の しまい（id と なまえ） */
    val BUNNIES = listOf("milk" to "ミルク", "moka" to "モカ", "purin" to "プリン", "soda" to "ソーダ", "chocolat" to "ショコラ")

    private fun prefs(c: Context) = c.getSharedPreferences("room", Context.MODE_PRIVATE)

    /** その 子 の へや に いる うさぎ（えらんで いなければ 水色 の へや は ミルク、ピンク の へや は モカ） */
    fun bunny(c: Context, profileId: String, theme: KidTheme): String =
        prefs(c).getString("bunny:$profileId", null) ?: if (theme.id == "cafe_pink") "moka" else "milk"

    fun setBunny(c: Context, profileId: String, id: String) { prefs(c).edit().putString("bunny:$profileId", id).apply(); version.value++ }

    val version = androidx.compose.runtime.mutableIntStateOf(0)

    /** へや の 絵：key は 行事（newyear・christmas など）か 季節（spring・summerday・autumn・winter）。なければ かざり なし */
    fun background(theme: KidTheme, key: String? = null): String {
        val c = if (theme.id == "cafe_pink") "pink" else "sora"
        return if (key != null) "room_${c}_$key.webp" else "room_$c.webp"
    }

    /** 行事 が ない 日 の 季節 の かざり */
    fun seasonKey(): String = when (app.thetahatch.kidshome.data.Ambience.season()) {
        app.thetahatch.kidshome.data.Ambience.Season.SPRING -> "spring"
        app.thetahatch.kidshome.data.Ambience.Season.SUMMER -> "summerday"
        app.thetahatch.kidshome.data.Ambience.Season.AUTUMN -> "autumn"
        app.thetahatch.kidshome.data.Ambience.Season.WINTER -> "winter"
    }
}

@Composable
fun roomArt(name: String): ImageBitmap? {
    val c = LocalContext.current
    return remember(name) { RoomArt.get(c, name) }
}

/** 絵 を わく の 中 に（たて・よこ の 比 は そのまま、下 そろえ・まんなか） */
fun DrawScope.drawFit(img: ImageBitmap, alignBottom: Boolean = true): Pair<IntOffset, IntSize> {
    val s = minOf(size.width / img.width, size.height / img.height)
    val w = (img.width * s).toInt(); val h = (img.height * s).toInt()
    val x = ((size.width - w) / 2).toInt(); val y = if (alignBottom) (size.height - h).toInt() else ((size.height - h) / 2).toInt()
    drawImage(img, srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h))
    return IntOffset(x, y) to IntSize(w, h)
}

/**
 * まど：ガラス の ところ だけ に 空（あさ・ひる・ゆうがた・よる。お天気 が わるい と くもり 色）を 描いて、その 上 に わく の 絵。
 */
fun DrawScope.cafeWindow(frame: ImageBitmap, glass: ImageBitmap?, hour: Int, cloudy: Boolean) {
    val s = minOf(size.width / frame.width, size.height / frame.height)
    val w = (frame.width * s).toInt(); val h = (frame.height * s).toInt()
    val x = ((size.width - w) / 2).toInt(); val y = ((size.height - h) / 2).toInt()
    val sky = when (hour) {
        in 5..9 -> listOf(Color(0xFFFFD3B5), Color(0xFFCDE8FF))
        in 10..15 -> listOf(Color(0xFF8FD0FF), Color(0xFFDDF2FF))
        in 16..18 -> listOf(Color(0xFFFF9E7A), Color(0xFFD9B3F0))
        else -> listOf(Color(0xFF1F2A5C), Color(0xFF3C4A8C))
    }.map { if (cloudy && hour in 5..18) androidx.compose.ui.graphics.lerp(it, Color(0xFFA7B0C0), 0.45f) else it }
    if (glass != null) drawIntoCanvas { cv ->
        val bounds = androidx.compose.ui.geometry.Rect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat())
        cv.saveLayer(bounds, Paint())
        drawRect(Brush.verticalGradient(sky, y.toFloat(), (y + h).toFloat()), Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))
        val cx = x + w * 0.68f; val cy = y + h * 0.28f; val r = w * 0.09f
        if (hour in 5..18) { if (!cloudy) drawCircle(Color(0xFFFFE07A), r, Offset(cx, cy)) }
        else {
            drawCircle(Color(0xFFFFF3B0), r, Offset(cx, cy)); drawCircle(sky[0], r * 0.85f, Offset(cx + r * 0.45f, cy - r * 0.3f))
            listOf(0.3f to 0.25f, 0.45f to 0.45f, 0.62f to 0.55f, 0.35f to 0.6f).forEach { (fx, fy) -> drawCircle(Color.White, w * 0.008f, Offset(x + w * fx, y + h * fy)) }
        }
        // ガラス の 形 で きりぬく
        drawImage(glass, srcOffset = IntOffset.Zero, srcSize = IntSize(glass.width, glass.height), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h), blendMode = BlendMode.DstIn)
        cv.restore()
    }
    drawImage(frame, srcOffset = IntOffset.Zero, srcSize = IntSize(frame.width, frame.height), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h))
}
