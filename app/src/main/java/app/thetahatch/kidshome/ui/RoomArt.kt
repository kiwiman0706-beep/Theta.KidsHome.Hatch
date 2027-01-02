package app.thetahatch.kidshome.ui

import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.clipPath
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

    /** assets の 絵（パス を そのまま） */
    fun asset(c: Context, path: String): ImageBitmap? = cache.getOrPut("@" + path) {
        runCatching { c.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    }

    /** えもじ の 水彩 の 絵（icon/ → shop/ の じゅん に さがす。なければ null） */
    fun emojiArt(c: Context, emoji: String): ImageBitmap? {
        if (!UiStyle.cafe || emoji.isEmpty()) return null
        val h = emoji.codePoints().toArray().filter { it != 0xFE0F }.joinToString("-") { Integer.toHexString(it) }
        return asset(c, "icon/$h.webp") ?: asset(c, "shop/$h.webp")
    }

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

    /** 👗 きがえ：ドレス（ふつう）→ ふだんぎ → しろい ワンピース。うさぎ ごと に おぼえる */
    val OUTFIT_GROUPS = listOf(
        "👗 ドレス" to listOf("", "_d1", "_d2", "_d3", "_d4", "_d5"),
        "👕 ふだんぎ" to listOf("_t1", "_t2", "_t3", "_t4", "_t5") + (1..10).map { "_c$it" } + listOf("_casual", "_slip"),
        "🎭 なりきり" to (1..10).map { "_k$it" } + (1..10).map { "_j$it" },
        "🌏 せかい の ふく" to (1..20).map { "_w$it" },
        "⚽ スポーツ" to (1..10).map { "_s$it" },
        "🎉 ぎょうじ" to (1..7).map { "_e$it" },
    )
    val OUTFITS = OUTFIT_GROUPS.flatMap { it.second }
    /** おそろい：スポーツ の 服 に あう 小物（ない ところ は なし） */
    val SETS = mapOf(
        "_s1" to mapOf("hand" to 6, "shoe" to 13, "neck" to 6), "_s2" to mapOf("hand" to 7, "shoe" to 13), "_s3" to mapOf("hand" to 8, "shoe" to 8),
        "_s4" to mapOf("hand" to 9, "shoe" to 8), "_s5" to mapOf("hand" to 10, "shoe" to 13), "_s6" to mapOf("neck" to 6),
        "_s7" to mapOf("shoe" to 16, "neck" to 6), "_s8" to mapOf("head" to 6, "shoe" to 14), "_s9" to mapOf("head" to 7, "shoe" to 11), "_s10" to mapOf("head" to 8, "shoe" to 8),
        "_c8" to mapOf("shoe" to 10), "_c9" to mapOf("shoe" to 9), "_j8" to mapOf("shoe" to 9), "_j7" to mapOf("wing" to 4), "_k2" to mapOf("shoe" to 12),
    )
    private val thumbCache = android.util.LruCache<String, ImageBitmap>(48)
    /** クローゼット の 小さい 絵（1/3） */
    fun thumb(c: Context, name: String): ImageBitmap? = thumbCache.get(name) ?: runCatching {
        c.assets.open("room/$name").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 3 })?.asImageBitmap() }
    }.getOrNull()?.also { thumbCache.put(name, it) }
    /** 👗 クローゼット を ひらいて いる うさぎ（null = とじて いる） */
    val dressFor = androidx.compose.runtime.mutableStateOf<String?>(null)
    /** 💬 おきがえ から「はなす」：この うさぎ で おはなし を ひらく */
    val talkWith = androidx.compose.runtime.mutableStateOf<String?>(null)

    /** 🏞 まど の そと：きせつ（3〜5 はる…）× ひる・ゆうがた（16〜18 じ）・よる（19〜4 じ） */
    fun viewFile(month: Int, hour: Int): String {
        val season = when (month) { in 3..5 -> "spring"; in 6..8 -> "summer"; in 9..11 -> "autumn"; else -> "winter" }
        val t = when (hour) { in 16..18 -> "eve"; in 5..15 -> "day"; else -> "night" }
        return "view/${season}_$t.webp"
    }
    /**
     * 🎉 ぎょうじ の 日 は みんな その 服（その 日 に じぶん で きがえたら そっち）。
     * おしょうがつ 1/1〜3・せつぶん 2/2〜3・ひなまつり 3/1〜3・こどもの日 5/3〜5・たなばた 7/7・おつきみ 9/15〜17・ハロウィン 10/25〜31・クリスマス 12/20〜25
     */
    fun eventOutfit(c: Context, now: Long = app.thetahatch.kidshome.data.Ambience.now): String? {
        if (RoomEventPref.get(c) == "none") return null
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
        val md = (cal.get(java.util.Calendar.MONTH) + 1) * 100 + cal.get(java.util.Calendar.DAY_OF_MONTH)
        return when (md) {
            in 101..103 -> "_e1"; in 202..203 -> "_e2"; in 301..303 -> "_e3"; in 503..505 -> "_k8"; 707 -> "_e4"
            in 915..917 -> "_e5"; in 1025..1031 -> "_e6"; in 1220..1225 -> "_e7"; else -> null
        }
    }
    private fun today() = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date(app.thetahatch.kidshome.data.Ambience.now))
    fun setOutfit(c: Context, id: String, o: String) { prefs(c).edit().putString("outfit:$id", o).putString("outfitDay:$id", today()).apply(); version.value++ }
    fun outfit(c: Context, id: String): String {
        val ev = eventOutfit(c)
        if (ev != null && prefs(c).getString("outfitDay:$id", "") != today()) return ev
        return prefs(c).getString("outfit:$id", "")!!.takeIf { it in OUTFITS } ?: ""
    }
    fun nextOutfit(c: Context, id: String) {
        val cur = OUTFITS.indexOf(outfit(c, id))
        setOutfit(c, id, OUTFITS[(cur + 1) % OUTFITS.size])
    }
    fun bunnyFile(c: Context, id: String) = "bunny_$id${outfit(c, id)}.webp"

    /** 👟 こもの：くつ・くびかざり・かばん・あたま・て に もつ もの・はね（0 = なし、1〜5）。うさぎ ごと に おぼえる */
    val ACC_SLOTS = listOf("shoe" to "👟", "neck" to "📿", "bag" to "👜", "head" to "👑", "hand" to "🪄", "wing" to "🦋")
    /** 385×700 の うさぎ の 絵 の 上 の いち：まんなか x・はば・y・y が した の はし か */
    private class Anchor(val cx: Float, val w: Float, val y: Float, val bottom: Boolean)
    private val ANCHORS = mapOf(
        "shoe" to listOf(Anchor(193f, 128f, 682f, true), Anchor(193f, 128f, 682f, true), Anchor(193f, 120f, 682f, true), Anchor(193f, 128f, 682f, true), Anchor(193f, 124f, 682f, true), Anchor(193f, 128f, 682f, true), Anchor(193f, 128f, 684f, true), Anchor(193f, 128f, 682f, true), Anchor(193f, 128f, 686f, true), Anchor(193f, 132f, 684f, true), Anchor(193f, 128f, 684f, true), Anchor(193f, 124f, 682f, true), Anchor(193f, 128f, 684f, true), Anchor(193f, 132f, 684f, true), Anchor(193f, 124f, 682f, true), Anchor(193f, 138f, 694f, true)),
        "neck" to listOf(Anchor(193f, 120f, 352f, false), Anchor(193f, 135f, 350f, false), Anchor(193f, 105f, 352f, false), Anchor(193f, 130f, 352f, false), Anchor(193f, 165f, 348f, false), Anchor(193f, 64f, 352f, false)),
        "bag" to listOf(Anchor(332f, 92f, 440f, false), Anchor(332f, 82f, 440f, false), Anchor(332f, 96f, 440f, false), Anchor(332f, 88f, 440f, false), Anchor(332f, 92f, 440f, false)),
        "head" to listOf(Anchor(193f, 140f, 180f, true), Anchor(193f, 115f, 185f, true), Anchor(193f, 175f, 185f, true), Anchor(193f, 145f, 185f, true), Anchor(252f, 85f, 190f, true), Anchor(193f, 165f, 232f, true), Anchor(193f, 178f, 212f, true), Anchor(193f, 190f, 208f, true)),
        "hand" to listOf(Anchor(50f, 82f, 505f, true), Anchor(60f, 120f, 495f, true), Anchor(55f, 92f, 505f, true), Anchor(50f, 72f, 510f, true), Anchor(50f, 72f, 510f, true), Anchor(48f, 82f, 510f, true), Anchor(50f, 92f, 510f, true), Anchor(48f, 84f, 510f, true), Anchor(50f, 92f, 515f, true), Anchor(52f, 96f, 505f, true)),
        "wing" to listOf(Anchor(193f, 384f, 240f, false), Anchor(193f, 370f, 235f, false), Anchor(193f, 384f, 240f, false), Anchor(193f, 384f, 240f, false), Anchor(193f, 384f, 240f, false)),
    )
    fun acc(c: Context, id: String, slot: String): Int = prefs(c).getInt("acc:$id:$slot", 0).coerceIn(0, accCount(slot))
    fun accCount(slot: String): Int = ANCHORS[slot]?.size ?: 0
    fun setAcc(c: Context, id: String, slot: String, n: Int) { prefs(c).edit().putInt("acc:$id:$slot", n).apply(); version.value++ }
    fun accArt(c: Context, slot: String, n: Int): ImageBitmap? = asset(c, "room/acc/$slot$n.webp")

    private val dressedCache = android.util.LruCache<String, ImageBitmap>(8)

    /** 服 と こもの を かさねた うさぎ の 絵 */
    /** 🎨 服 の いろ：0 = もと の いろ。うさぎ と 服 ごと に おぼえる（色相、0 は つかわない） */
    val COLORS = listOf(0f, 345f, 5f, 28f, 50f, 135f, 195f, 222f, 275f)
    fun color(c: Context, id: String, o: String = outfit(c, id)): Int = prefs(c).getInt("col:$id$o", 0).coerceIn(0, COLORS.size - 1)
    fun setColor(c: Context, id: String, n: Int) { prefs(c).edit().putInt("col:$id${outfit(c, id)}", n).apply(); version.value++ }

    /** 服 の ところ（room/mask の 白 い ところ）だけ 色 を かえる */
    private fun recolor(c: Context, file: String, body: android.graphics.Bitmap, hue: Float): android.graphics.Bitmap {
        val mask = runCatching { c.assets.open("room/mask/$file").use { BitmapFactory.decodeStream(it) } }.getOrNull() ?: return body
        val w = body.width; val h = body.height
        val px = IntArray(w * h); body.getPixels(px, 0, w, 0, 0, w, h)
        val m = if (mask.width == w && mask.height == h) mask else android.graphics.Bitmap.createScaledBitmap(mask, w, h, true)
        val mp = IntArray(w * h); m.getPixels(mp, 0, w, 0, 0, w, h)
        val hh = hue / 60f; val sector = hh.toInt() % 6; val f = hh - hh.toInt()
        for (i in px.indices) {
            val k = (mp[i] shr 8 and 0xFF) / 255f
            if (k <= 0.01f) continue
            val p = px[i]
            val r = (p shr 16 and 0xFF) / 255f; val g = (p shr 8 and 0xFF) / 255f; val b = (p and 0xFF) / 255f
            val v = maxOf(r, g, b); val mn = minOf(r, g, b)
            val s = if (v > 0f) (v - mn) / v else 0f
            val s2 = (0.22f + 0.6f * s).coerceAtMost(0.85f)
            val pp = v * (1 - s2); val q = v * (1 - s2 * f); val t = v * (1 - s2 * (1 - f))
            val (nr, ng, nb) = when (sector) { 0 -> Triple(v, t, pp); 1 -> Triple(q, v, pp); 2 -> Triple(pp, v, t); 3 -> Triple(pp, q, v); 4 -> Triple(t, pp, v); else -> Triple(v, pp, q) }
            fun mix(a: Float, z: Float) = ((a * (1 - k) + z * k) * 255f + 0.5f).toInt().coerceIn(0, 255)
            px[i] = (p and 0xFF000000.toInt()) or (mix(r, nr) shl 16) or (mix(g, ng) shl 8) or mix(b, nb)
        }
        val out = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    /** 😊 かお：め と くち（0 = いつも の ウインク と べろ、1〜6 = にこにこ・わらう・びっくり・ぷんぷん・ねむい・ハート） */
    const val FACE_N = 6
    /** クローゼット を ひらいた とき の タブ（テスト 用） */
    var wardrobeTab = ""
    /** けいじばん の はじめ の スライド（テスト 用） */
    var boardSlide = 0
    fun face(c: Context, id: String, part: String): Int = prefs(c).getInt("face:$id:$part", 0).coerceIn(0, FACE_N)
    fun setFace(c: Context, id: String, part: String, n: Int) { prefs(c).edit().putInt("face:$id:$part", n).apply(); version.value++ }
    fun faceArt(c: Context, id: String, part: String, n: Int): ImageBitmap? = asset(c, "room/face/${id}_$part$n.webp")
    private fun faceOffset(c: Context, id: String, part: String): Pair<Float, Float> =
        runCatching { c.assets.open("room/face/${id}_$part.txt").bufferedReader().readText().trim().split(" ").let { it[0].toFloat() to it[1].toFloat() } }.getOrDefault(0f to 0f)

    fun dressed(c: Context, id: String, outfitOverride: String? = null): ImageBitmap? {
        val o = outfitOverride ?: outfit(c, id)
        val file = "bunny_$id$o.webp"
        val accs = ACC_SLOTS.map { (s, _) -> s to acc(c, id, s) }.filter { it.second > 0 }
        val col = color(c, id, o)
        val faces = listOf("eye", "mouth").map { it to face(c, id, it) }.filter { it.second > 0 }
        if (accs.isEmpty() && col == 0 && faces.isEmpty()) return get(c, file)
        val key = file + col + (accs + faces).joinToString("") { "${it.first}${it.second}" }
        dressedCache.get(key)?.let { return it }
        val body0 = runCatching { c.assets.open("room/$file").use { BitmapFactory.decodeStream(it) } }.getOrNull() ?: return get(c, file)
        val body = if (col > 0) recolor(c, file, body0, COLORS[col]) else body0
        val bmp = android.graphics.Bitmap.createBitmap(body.width, body.height, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp)
        val k = bmp.width / 385f
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
        // はね は うさぎ の うしろ、ほか は まえ
        val order = accs.filter { it.first == "wing" } + listOf("" to 0) + accs.filter { it.first != "wing" }
        for ((slot, n) in order) {
            if (slot == "") {
                cv.drawBitmap(body, 0f, 0f, paint)
                for ((part, fn) in faces) {
                    val src = runCatching { c.assets.open("room/face/${id}_$part$fn.webp").use { BitmapFactory.decodeStream(it) } }.getOrNull() ?: continue
                    val (ox, oy) = faceOffset(c, id, part)
                    cv.drawBitmap(src, null, android.graphics.RectF(ox * k, oy * k, (ox + src.width) * k, (oy + src.height) * k), paint)
                }
                continue
            }
            if (slot == "shoe") {
                // 👟 くつ は その うさぎ が はいた 絵（room/shoe）。なければ ふつう の 小物 と おなじ
                val worn = runCatching { c.assets.open("room/shoe/${id}_shoe$n.webp").use { BitmapFactory.decodeStream(it) } }.getOrNull()
                val off = runCatching { c.assets.open("room/shoe/${id}_shoe$n.txt").bufferedReader().readText().trim().split(" ").let { it[0].toFloat() to it[1].toFloat() } }.getOrNull()
                if (worn != null && off != null) {
                    cv.drawBitmap(worn, null, android.graphics.RectF(off.first * k, off.second * k, (off.first + worn.width) * k, (off.second + worn.height) * k), paint)
                    continue
                }
            }
            val a = ANCHORS[slot]?.getOrNull(n - 1) ?: continue
            val src = runCatching { c.assets.open("room/acc/$slot$n.webp").use { BitmapFactory.decodeStream(it) } }.getOrNull() ?: continue
            val h = a.w * src.height / src.width
            val top = if (a.bottom) a.y - h else a.y
            cv.drawBitmap(src, null, android.graphics.RectF((a.cx - a.w / 2) * k, top * k, (a.cx + a.w / 2) * k, (top + h) * k), paint)
        }
        val img = bmp.asImageBitmap()
        dressedCache.put(key, img)
        return img
    }

    /** へや の 絵：key は 行事（newyear・christmas など）か 季節（spring・summerday・autumn・winter）。なければ かざり なし */
    fun background(theme: KidTheme, key: String? = null, night: Boolean = false): String {
        val c = if (theme.id == "cafe_pink") "pink" else "sora"
        val n = if (night) "_night" else ""
        return if (key != null) "room_${c}_$key$n.webp" else "room_$c$n.webp"
    }

    /** よる（絵 も 夜 の もの に する 時間） */
    fun isNight(hour: Int) = hour !in 5..18

    /** よる の 家具・うさぎ に かける 色（夜 の 絵 に なじむ よう に） */
    val nightTint = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFC4BCD9), BlendMode.Modulate)

    /** 行事 が ない 日 の 季節 の かざり */
    fun seasonKey(): String = when (app.thetahatch.kidshome.data.Ambience.season()) {
        app.thetahatch.kidshome.data.Ambience.Season.SPRING -> "spring"
        app.thetahatch.kidshome.data.Ambience.Season.SUMMER -> "summerday"
        app.thetahatch.kidshome.data.Ambience.Season.AUTUMN -> "autumn"
        app.thetahatch.kidshome.data.Ambience.Season.WINTER -> "winter"
    }
}

/** 🛒 おみせ の 商品 の 絵（assets/shop/<えもじ の 16 しん>.webp）。カフェ の テーマ の とき だけ、なければ えもじ */
@Composable
fun ShopIcon(emoji: String, size: androidx.compose.ui.unit.Dp, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val c = LocalContext.current
    val img = remember(emoji, UiStyle.cafe) { RoomArt.emojiArt(c, emoji) }
    if (img != null) androidx.compose.foundation.Image(img, null, modifier.then(androidx.compose.ui.Modifier.size(size)))
    else androidx.compose.material3.Text(emoji, fontSize = androidx.compose.ui.unit.TextUnit(size.value * 0.78f, androidx.compose.ui.unit.TextUnitType.Sp), modifier = modifier)
}

@Composable
fun roomArt(name: String): ImageBitmap? {
    val c = LocalContext.current
    return remember(name) { RoomArt.get(c, name) }
}

/** 絵 を わく の 中 に（たて・よこ の 比 は そのまま、下 そろえ・まんなか） */
fun DrawScope.drawFit(img: ImageBitmap, alignBottom: Boolean = true, tint: androidx.compose.ui.graphics.ColorFilter? = null): Pair<IntOffset, IntSize> {
    val s = minOf(size.width / img.width, size.height / img.height)
    val w = (img.width * s).toInt(); val h = (img.height * s).toInt()
    val x = ((size.width - w) / 2).toInt(); val y = if (alignBottom) (size.height - h).toInt() else ((size.height - h) / 2).toInt()
    drawImage(img, srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h), colorFilter = tint)
    return IntOffset(x, y) to IntSize(w, h)
}

/**
 * まど：ガラス の ところ だけ に 空（あさ・ひる・ゆうがた・よる。お天気 が わるい と くもり 色）を 描いて、その 上 に わく の 絵。
 */
fun DrawScope.cafeWindow(frame: ImageBitmap, glass: ImageBitmap?, hour: Int, cloudy: Boolean, tint: androidx.compose.ui.graphics.ColorFilter? = null, view: ImageBitmap? = null, rain: Boolean = false, moon: ImageBitmap? = null, nowMs: Long = System.currentTimeMillis()) {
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
        if (view != null) {
            // 🏞 そと の けしき（きせつ × あさひる・ゆうがた・よる の 絵）を ガラス いっぱい に
            val sc = maxOf(w.toFloat() / view.width, h.toFloat() / view.height)
            val vw = (view.width * sc).toInt(); val vh = (view.height * sc).toInt()
            drawImage(view, srcOffset = IntOffset.Zero, srcSize = IntSize(view.width, view.height), dstOffset = IntOffset(x + (w - vw) / 2, y + (h - vh) / 2), dstSize = IntSize(vw, vh))
            // 🌙 よる は その 日 の かたち の つき（みかづき・じょうげん・まんげつ・かげん …）
            if (moon != null && (hour >= 19 || hour < 5)) {
                val mr = w * 0.065f; val mcx = x + w * 0.38f; val mcy = y + h * 0.22f
                val dst = IntOffset((mcx - mr).toInt(), (mcy - mr).toInt()); val ds = IntSize((mr * 2).toInt(), (mr * 2).toInt())
                // かげ の ところ も うっすら（地球照）
                drawImage(moon, srcOffset = IntOffset.Zero, srcSize = IntSize(moon.width, moon.height), dstOffset = dst, dstSize = ds, alpha = 0.13f)
                val pts = app.thetahatch.kidshome.data.MoonPhase.outline(nowMs)
                val path = androidx.compose.ui.graphics.Path().apply {
                    pts.forEachIndexed { i, (px, py) -> if (i == 0) moveTo(mcx + px * mr, mcy + py * mr) else lineTo(mcx + px * mr, mcy + py * mr) }
                    close()
                }
                drawCircle(Brush.radialGradient(listOf(Color(0x55FFF3C0), Color.Transparent), Offset(mcx, mcy), mr * 2.2f), mr * 2.2f, Offset(mcx, mcy), alpha = app.thetahatch.kidshome.data.MoonPhase.lit(nowMs).toFloat())
                clipPath(path) { drawImage(moon, srcOffset = IntOffset.Zero, srcSize = IntSize(moon.width, moon.height), dstOffset = dst, dstSize = ds) }
            }
            if (hour in 5..8) drawRect(Color(0xFFFFC9A0).copy(alpha = 0.18f), Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))
            if (cloudy && hour in 5..18) drawRect(Color(0xFF9AA3B5).copy(alpha = 0.32f), Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))
            if (rain) {
                val rr = java.util.Random(5)
                repeat(70) {
                    val px = x + rr.nextFloat() * w; val py = y + rr.nextFloat() * h
                    drawLine(Color.White.copy(alpha = 0.55f), Offset(px, py), Offset(px - w * 0.015f, py + h * 0.05f), strokeWidth = w * 0.004f)
                }
            }
        } else drawRect(Brush.verticalGradient(sky, y.toFloat(), (y + h).toFloat()), Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))
        val cx = x + w * 0.68f; val cy = y + h * 0.28f; val r = w * 0.09f
        if (view != null) Unit
        else if (hour in 5..18) { if (!cloudy) drawCircle(Color(0xFFFFE07A), r, Offset(cx, cy)) }
        else {
            drawCircle(Color(0xFFFFF3B0), r, Offset(cx, cy)); drawCircle(sky[0], r * 0.85f, Offset(cx + r * 0.45f, cy - r * 0.3f))
            listOf(0.3f to 0.25f, 0.45f to 0.45f, 0.62f to 0.55f, 0.35f to 0.6f).forEach { (fx, fy) -> drawCircle(Color.White, w * 0.008f, Offset(x + w * fx, y + h * fy)) }
        }
        // ガラス の 形 で きりぬく
        drawImage(glass, srcOffset = IntOffset.Zero, srcSize = IntSize(glass.width, glass.height), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h), blendMode = BlendMode.DstIn)
        cv.restore()
    }
    drawImage(frame, srcOffset = IntOffset.Zero, srcSize = IntSize(frame.width, frame.height), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h), colorFilter = tint)
}

/** へや の 絵 の 天井 の 電球（1600×1000 の 座標。13 まい とも 同じ 構図 なので 共通） */
private val BULBS = listOf(
    // まんなか の 天井
    573f to 85f, 632f to 78f, 686f to 60f, 736f to 35f, 862f to 40f, 910f to 64f, 968f to 78f, 1030f to 80f, 1088f to 68f,
    // 左 の アーチ
    195f to 330f, 245f to 332f, 297f to 322f, 344f to 305f, 391f to 281f, 430f to 248f, 460f to 212f,
    // 右 の アーチ
    1140f to 210f, 1167f to 245f, 1210f to 277f, 1252f to 305f, 1302f to 322f, 1352f to 333f, 1400f to 333f,
)

/**
 * 🌅 へや の 時間帯 の 光（絵 は そのまま、上 に 色 と 光 を のせる。1600×1000 の 座標 で 描く）。
 * あさ：うすい 暖色 ＋ まど から 朝 の 光 の すじ／ひる：そのまま／ゆうがた：オレンジ ＋ 夕日 の すじ／
 * よる：青く くらく して、天井 の 電球 が ともる（twinkle で ゆっくり またたく）、へや の あかり、まど から 月明かり。
 */
fun DrawScope.roomLighting(hour: Int, twinkle: Float, paintedNight: Boolean = false) {
    val W = 1600f; val H = 1000f
    // まど（カフェ：WINDOW_C = 760,22,380,420）の まんなか と 下
    val wx = 950f; val wy = 210f
    fun shaft(c: Color, a: Float) {
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(830f, 320f); lineTo(1070f, 320f); lineTo(860f, H); lineTo(360f, H); close()
        }
        drawPath(p, Brush.verticalGradient(listOf(c.copy(alpha = a), c.copy(alpha = a * 0.35f), Color.Transparent), 250f, H), blendMode = BlendMode.Screen)
    }
    when (hour) {
        in 5..9 -> {
            drawRect(Color(0xFFFFF1E2), Offset.Zero, Size(W, H), blendMode = BlendMode.Multiply)
            shaft(Color(0xFFFFF4D6), 0.30f)
        }
        in 10..15 -> {}
        in 16..18 -> {
            drawRect(Color(0xFFFFD8BE), Offset.Zero, Size(W, H), blendMode = BlendMode.Multiply)
            drawRect(Brush.verticalGradient(listOf(Color(0x33FF9E6E), Color.Transparent), 0f, H * 0.6f), Offset.Zero, Size(W, H), blendMode = BlendMode.Screen)
            shaft(Color(0xFFFFB27A), 0.34f)
        }
        else -> if (paintedNight) {
            // よる の 絵 が ある とき：絵 に まかせて、まど の 月明かり と 床 の あたたかい ひかり だけ
            drawCircle(Brush.radialGradient(listOf(Color(0x339DB8FF), Color.Transparent), Offset(wx, wy), 240f), 240f, Offset(wx, wy), blendMode = BlendMode.Screen)
            val k = 0.85f + 0.15f * kotlin.math.sin(twinkle * 6.283f)
            drawOval(Brush.radialGradient(listOf(Color(0xFFFFD9A0).copy(alpha = 0.22f * k), Color.Transparent), Offset(800f, 860f), 520f), Offset(280f, 640f), Size(1040f, 440f), blendMode = BlendMode.Screen)
        } else {
            // よる：くらく → あかり
            drawRect(Color(0xFF9AA3CF), Offset.Zero, Size(W, H), blendMode = BlendMode.Multiply)
            // へや の あかり（天井 から の あたたかい ひろがり）
            drawOval(
                Brush.radialGradient(listOf(Color(0x88FFD9A0), Color(0x33FFC98A), Color.Transparent), Offset(800f, 420f), 780f),
                Offset(40f, -300f), Size(1520f, 1320f), blendMode = BlendMode.Screen,
            )
            // まど から 月明かり
            drawCircle(Brush.radialGradient(listOf(Color(0x449DB8FF), Color.Transparent), Offset(wx, wy), 260f), 260f, Offset(wx, wy), blendMode = BlendMode.Screen)
            // 電球
            BULBS.forEachIndexed { i, (x, y) ->
                val k = 0.75f + 0.25f * kotlin.math.sin(twinkle * 6.283f + i * 1.7f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE6A8).copy(alpha = 0.85f * k), Color(0x55FFC870), Color.Transparent), Offset(x, y), 46f), 46f, Offset(x, y), blendMode = BlendMode.Screen)
                drawCircle(Color(0xFFFFF6D8).copy(alpha = 0.9f * k), 6f, Offset(x, y))
            }
        }
    }
}

/** えもじ の かわり に 水彩 の 絵（あれば）。ShopIcon と おなじ */
@Composable
fun EmojiIcon(emoji: String, size: androidx.compose.ui.unit.Dp, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) = ShopIcon(emoji, size, modifier)

@Composable
fun roomArtAsset(path: String): ImageBitmap? {
    val c = LocalContext.current
    return remember(path) { RoomArt.asset(c, path) }
}

/** 水彩 の タイル（ふち に 色 が たまる）を 下 の 色 に かさねる。カフェ の とき だけ */
fun androidx.compose.ui.Modifier.watercolorTile(): androidx.compose.ui.Modifier = if (!UiStyle.cafe) this else composed {
    val tile = roomArtAsset("icon/tile.webp")
    if (tile == null) this else this.drawBehind {
        drawImage(tile, dstSize = IntSize(size.width.toInt(), size.height.toInt()), blendMode = BlendMode.Multiply)
    }
}
