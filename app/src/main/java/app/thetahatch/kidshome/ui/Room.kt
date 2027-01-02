package app.thetahatch.kidshome.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.thetahatch.kidshome.data.Events
import app.thetahatch.kidshome.data.GuidePack
import app.thetahatch.kidshome.data.Profile
import app.thetahatch.kidshome.data.Store
import app.thetahatch.kidshome.data.Tile
import app.thetahatch.kidshome.data.Weather
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** へや の 行事 の かざり：auto（日付 で）／none／行事 の なまえ（ためし に 見る） */
object RoomEventPref {
    var version by androidx.compose.runtime.mutableIntStateOf(0)
    fun get(c: android.content.Context) = c.getSharedPreferences("room", android.content.Context.MODE_PRIVATE).getString("event", "auto") ?: "auto"
    fun set(c: android.content.Context, v: String) { c.getSharedPreferences("room", android.content.Context.MODE_PRIVATE).edit().putString("event", v).apply(); version++ }
}

/** 本棚の 1 だん／ショーウインドウの 1 だん。open があれば だん を押すと それを ひらく（おはなし など） */
class Shelf(val key: String, val emoji: String, val title: String, val tiles: List<Tile>, val open: (() -> Unit)? = null)

/** 部屋の絵は 1600×1000 の 目盛りで かく */
private const val RW = 1600f
private const val RH = 1000f
private const val FLOOR = 700f

private class R(val x: Float, val y: Float, val w: Float, val h: Float)

private val BOARD = R(40f, 40f, 660f, 440f)
private val WINDOW = R(790f, 45f, 300f, 274f)
// カフェ の まど は 大きく（そと の けしき が 見える）。なふだ は おかない
private val WINDOW_C = R(705f, 8f, 452f, 564f)
private val PLATE = R(775f, 340f, 280f, 100f)
private val SWITCH = R(1100f, 360f, 44f, 64f)
private val SHELF = R(1160f, 35f, 410f, 910f)
private val GEAR = R(1470f, 18f, 100f, 100f)
private val APPS = R(1160f, 905f, 410f, 82f)
private val TV = R(60f, 545f, 320f, 260f)
private val RADIO = R(385f, 705f, 120f, 80f)
private val EASEL = R(515f, 470f, 200f, 400f)
private val PHONE = R(1072f, 362f, 82f, 70f)
private val PIANO = R(880f, 430f, 270f, 400f)
private val TOYBOX = R(860f, 640f, 270f, 330f)
private val MASCOT = R(705f, 720f, 190f, 230f)
private val GUIDE = R(700f, 500f, 200f, 470f)
private val VASE = R(990f, 150f, 120f, 180f)
// カフェ：花びん と たんじょうせき は ピアノ の うえ
private val VASE_C = R(1022f, 382f, 100f, 155f)
/** 出窓 の まどだい に おく きせつ の かざり */
private val SILL_C = R(722f, 408f, 190f, 142f)
private val GEM_C = R(915f, 494f, 66f, 56f)
private val PHONE_C = R(960f, 470f, 56f, 50f)
// 🌳 カフェ の へや（絵 の 素材）の とき の 大きさ
private val RADIO_C = R(370f, 655f, 150f, 135f)
// 🐰 5 にん しまい：みんな 同じ 大きさ で 手前 に ならぶ（えらんだ 子 は まんなか）
private val BUNNY = R(690f, 610f, 195f, 370f)
private val SISTERS = listOf(R(25f, 610f, 195f, 370f), R(190f, 610f, 195f, 370f), R(495f, 610f, 195f, 370f), R(975f, 610f, 195f, 370f))

private enum class Slide { CLOCK, CALENDAR, MONTH, TIMETABLE }

/**
 * へや の ホーム：部屋に おくのは 6 つだけ（けいじばん・まど・ほんだな・テレビ・おもちゃばこ・でんわ）。
 * 本棚 と おもちゃばこ は、押すと 小さな まど で なかみ（だん ごと）を ひらく。
 */
@Composable
fun RoomView(
    theme: KidTheme,
    now: Long,
    profile: Profile,
    shelves: List<Shelf>,
    toys: List<Shelf>,
    calls: List<Tile>,
    hasTv: Boolean,
    locked: Boolean,
    lockText: String?,
    tvEmoji: String,
    mascotLine: String,
    playful: Boolean,
    updateBadge: Boolean,
    modifier: Modifier = Modifier,
    tileView: @Composable (Tile, Int) -> Unit,
    onGate: () -> Unit,
    onMascot: (Offset) -> Unit,
    onBoard: (String) -> Unit,
    onTv: () -> Unit,
    onRadio: () -> Unit,
    onCall: () -> Unit,
    onPiano: (() -> Unit)? = null,
    /** イーゼル：かいた 絵 を ひらく（null なら あたらしい 絵） */
    onEasel: ((String?) -> Unit)? = null,
    apps: List<Shelf> = emptyList(),
    initialPopup: String? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // まど の 空・季節 の 飾り・花 は Ambience（1 分 ごと の 時計）に あわせる
    val cal = Calendar.getInstance().apply { timeInMillis = app.thetahatch.kidshome.data.Ambience.now }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val night = Store.config.nightDim && !app.thetahatch.kidshome.data.Beta.on && (hour >= 19 || hour < 6)
    var popup by remember { mutableStateOf(initialPopup) } // "shelf" / "toys"
    val roomEventSetting = remember(RoomEventPref.version) { RoomEventPref.get(context) }
    var popupKey by remember { mutableStateOf(shelves.firstOrNull { it.tiles.isNotEmpty() }?.key) }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val u = minOf(maxWidth / RW, maxHeight / RH)
        val ox = (maxWidth - u * RW) / 2
        val oy = (maxHeight - u * RH) / 2
        Box(Modifier.size(u * RW, u * RH).clip(RoundedCornerShape(u * 28f)).border(3.dp, theme.outline, RoundedCornerShape(u * 28f))) {
            val cafe = theme.cafe
            // 行事 の 日 は その かざり付け、ない 日 は 季節 の かざり（おやメニュー で「なし」なら かざらない）
            val evNow = roomEventSetting.let { if (it == "auto") RoomSeason.eventOf(cal) else if (it == "none") null else it }
            val bgKey = if (roomEventSetting == "none") null else evNow ?: RoomArt.seasonKey()
            // よる は 夜 の 絵（電球 が ともった へや）。家具 と うさぎ は 夜 の 色 を かけて なじませる
            val nightRoom = cafe && RoomArt.isNight(hour)
            val nightBg = if (nightRoom) roomArt(RoomArt.background(theme, bgKey, night = true)) ?: roomArt(RoomArt.background(theme, null, night = true)) else null
            val bgArt = if (cafe) nightBg ?: roomArt(RoomArt.background(theme, bgKey)) ?: roomArt(RoomArt.background(theme)) else null
            val tintF = if (nightBg != null) RoomArt.nightTint else null
            if (bgArt != null) androidx.compose.foundation.Image(bgArt, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
            else Canvas(Modifier.fillMaxSize()) { roomBack(theme) }

            // けいじばん（スライド）
            Board(theme, now, profile, u, onBoard)
            // まど
            val frameArt = if (cafe) roomArt("window3.webp") ?: roomArt("window.webp") else null
            val glassArt = if (cafe) roomArt("window3_glass.png") ?: roomArt("window_glass.png") else null
            val moonArt = if (cafe) roomArt("moon.webp") else null
            val month0 = cal.get(Calendar.MONTH) + 1
            val viewArt = if (cafe) roomArt(RoomArt.viewFile(month0, hour)) else null
            if (frameArt != null) ArtThing(WINDOW_C, u, onClick = { onBoard("clock") }) { cafeWindow(frameArt, glassArt, hour, (Weather.forecast?.code ?: 0) >= 51, tintF, viewArt, (Weather.forecast?.code ?: 0) in 51..99, moonArt, app.thetahatch.kidshome.data.Ambience.now) }
            else Thing(WINDOW, u, 350f, 320f, onClick = { onBoard("clock") }) { window(theme, hour) }
            val win = if (frameArt != null) WINDOW_C else WINDOW
            // 🌙 よる は こんや の つき の なまえ
            if (frameArt != null && (hour >= 19 || hour < 5)) Tag("🌙 ${app.thetahatch.kidshome.data.MoonPhase.name(app.thetahatch.kidshome.data.Ambience.now)}", win.x + win.w / 2, win.y + 34f, u, theme, Color.White)
            Weather.forecast?.let { f -> Tag("${Weather.emoji(f.code, f.isDay)} ${f.temp.toInt()}℃", win.x + win.w / 2, win.y + win.h - if (frameArt != null) 40f else 80f, u, theme, Color.White) }
            // なふだ（カフェ の へや では おかない）
            if (!cafe) NamePlate(theme, profile, u)
            // ほんだな
            if (shelves.isNotEmpty()) Bookshelf(theme, shelves, u) { s ->
                if (s.open != null && s.tiles.isEmpty()) s.open.invoke() else { popup = "shelf"; popupKey = s.key }
            }
            // テレビ・ラジオ
            val tvArt = if (cafe) roomArt("tv.webp") else null
            if (hasTv) { if (tvArt != null) ArtThing(TV, u, onClick = onTv) { drawFit(tvArt, tint = tintF) } else Thing(TV, u, 240f, 195f, onClick = onTv) { tv(theme) } }
            if (hasTv) Overlay(TV, u) {
                Text(if (locked) "🔒" else tvEmoji, fontSize = (u.value * (if (tvArt != null) 60 else 90)).sp, modifier = Modifier.align(if (tvArt != null) Alignment.TopCenter else Alignment.Center).offset(y = if (tvArt != null) u * 40f else -u * 10f))
            }
            if (locked && lockText != null && hasTv) Tag(lockText, TV.x + TV.w / 2, TV.y + TV.h - 12f, u, theme, theme.titleBars[0])
            val radioArt = if (cafe) roomArt("radio.webp") else null
            if (radioArt != null) ArtThing(RADIO_C, u, onClick = onRadio) { drawFit(radioArt, tint = tintF) } else Thing(RADIO, u, 135f, 85f, onClick = onRadio) { radio(theme) }
            // でんわ
            // イーゼル：いままで かいた 絵 を ときどき かえて かざる
            onEasel?.let { open -> Easel(theme, u, open) }
            // ピアノ（がっき）：かべぎわ に。でんわ は ピアノ の うえ
            val pianoArt = if (cafe) roomArt("piano.webp") else null
            onPiano?.let { if (pianoArt != null) ArtThing(PIANO, u, onClick = it) { drawFit(pianoArt, tint = tintF) } else Thing(PIANO, u, 250f, 400f, onClick = it) { piano(theme) } }
            if (calls.isNotEmpty()) Thing(if (cafe) PHONE_C else PHONE, u, 72f, 62f, onClick = onCall) { phone(theme) }
            // おもちゃばこ
            if (toys.isNotEmpty()) {
                val toyArt = if (cafe) roomArt("toybox.webp") else null
                if (toyArt != null) ArtThing(TOYBOX, u, onClick = { popup = "toys"; popupKey = toys.first().key }) { drawFit(toyArt, tint = tintF) }
                else Thing(TOYBOX, u, 270f, 330f, onClick = { popup = "toys"; popupKey = toys.first().key }) { toyChest(theme) }
                if (toyArt == null) Overlay(TOYBOX, u) {
                    Text("🧸🪀⚽", fontSize = (u.value * 54).sp, modifier = Modifier.align(Alignment.TopCenter).offset(y = u * 92f))
                }
            }
            val dollGuide = remember(app.thetahatch.kidshome.data.DollPack.version, app.thetahatch.kidshome.data.DollPack.pack, profile.id) { app.thetahatch.kidshome.data.DollPack.guideOn(context, profile.id) }
            val bunnyArt = if (cafe) remember(RoomArt.version.intValue, profile.id, theme.id) { RoomArt.dressed(context, RoomArt.bunny(context, profile.id, theme)) } else null
            var dressFor by RoomArt.dressFor
            if (bunnyArt != null) {
                // 🐰 5 にん しまい：えらんだ 子 は まんなか に 大きく、ほか の 4 にん は へや の あちこち に
                val main = RoomArt.bunny(context, profile.id, theme)
                RoomArt.BUNNIES.filter { it.first != main }.forEachIndexed { i, (id, name) ->
                    val art = remember(id, RoomArt.version.intValue) { RoomArt.dressed(context, id) }
                    if (art != null && i < SISTERS.size) SisterBunny(theme, SISTERS[i], name, art, u, playful, i, tintF) { dressFor = id }
                }
                BunnyMascot(theme, mascotLine, u, playful, bunnyArt, onMascot, tintF) { dressFor = main }
                dressFor?.let { id -> Wardrobe(theme, id) { dressFor = null } }
            }
            else if (dollGuide || (GuidePack.installed && GuidePack.sprites != null)) {
                // ガイド役（パラパラ漫画）
                var center by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.offset(u * GUIDE.x, u * GUIDE.y).size(u * GUIDE.w, u * GUIDE.h).onGloballyPositioned { center = it.boundsInRoot().center }) {
                    if (dollGuide) DollGuide(profile.id, Modifier.fillMaxSize(), onTap = { onMascot(center) })
                    else GuideSprite(profile.id, Modifier.fillMaxSize(), onTap = { onMascot(center) })
                }
                Bubble(theme, mascotLine, GUIDE.x + GUIDE.w / 2, GUIDE.y - 10f, u)
                Box(
                    Modifier.offset(u * (GUIDE.x + GUIDE.w - 40f), u * (GUIDE.y + GUIDE.h - 110f)).size(u * 84f).clip(CircleShape)
                        .background(Color.White).border(2.dp, theme.outline, CircleShape).clickable { popup = "wardrobe" },
                    contentAlignment = Alignment.Center,
                ) { Text("👗", fontSize = (u.value * 44).sp) }
            } else Mascot(theme, mascotLine, u, playful, onMascot)
            // 🌷 つき の 花（まどべ の 花びん。おす と なまえ）
            val month = cal.get(Calendar.MONTH) + 1
            var vaseTag by remember { mutableStateOf(false) }
            val vase = if (cafe) VASE_C else VASE
            Thing(vase, u, 160f, 240f, onClick = { vaseTag = true }) { flowerVase(month, theme.outline) }
            if (vaseTag) {
                LaunchedEffect(Unit) { delay(3500); vaseTag = false }
                Tag("${month}がつ の はな：${RoomSeason.FLOWERS[month - 1]}", vase.x + vase.w / 2, vase.y - 30f, u, theme, Color.White)
            }
            // 💎 つき の たんじょうせき（ピアノ の うえ。おす と なまえ）
            val gemArt = if (cafe) roomArt("gem/gem$month.webp") else null
            if (gemArt != null) {
                var gemTag by remember { mutableStateOf(false) }
                ArtThing(GEM_C, u, onClick = { gemTag = true }) { drawFit(gemArt, tint = tintF) }
                if (gemTag) {
                    LaunchedEffect(Unit) { delay(3500); gemTag = false }
                    Tag("${month}がつ の たんじょうせき：${RoomSeason.GEMS[month - 1]}", GEM_C.x + GEM_C.w / 2, GEM_C.y - 30f, u, theme, Color.White)
                }
            }
            // 🎍 出窓 の まどだい の きせつ の かざり（1がつ かがみもち … 12がつ ツリー）
            val sillArt = if (cafe) roomArt("sill/m$month.webp") else null
            if (sillArt != null) {
                var sillTag by remember { mutableStateOf(false) }
                ArtThing(SILL_C, u, onClick = { sillTag = true }) { drawFit(sillArt, tint = tintF) }
                if (sillTag) {
                    LaunchedEffect(Unit) { delay(3500); sillTag = false }
                    Tag(RoomSeason.SILL[month - 1], SILL_C.x + SILL_C.w / 2, SILL_C.y - 30f, u, theme, Color.White)
                }
            }
            // 🎄 行事 の かざり
            val ev = remember(cal.get(Calendar.DAY_OF_YEAR), roomEventSetting) { roomEventSetting.let { if (it == "auto") RoomSeason.eventOf(cal) else if (it == "none") null else it } }
            if (ev != null && bgArt == null) Canvas(Modifier.fillMaxSize()) {
                val k = size.width / RW
                withTransform({ scale(k, k, pivot = Offset.Zero) }) { seasonDecor(ev, theme.outline) }
            }
            if (cafe && bgArt != null) {
                // 🌅 時間帯 の 光（朝日・夕日 の すじ、よる は 電球 と へや の あかり）
                val tw = rememberInfiniteTransition(label = "light")
                val twinkle by tw.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "tw")
                Canvas(Modifier.fillMaxSize()) {
                    val k = size.width / RW
                    withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                        // 掲示板・本棚 は よみやすい まま（光 を のせない）
                        clipRect(BOARD.x, BOARD.y, BOARD.x + BOARD.w, BOARD.y + BOARD.h, androidx.compose.ui.graphics.ClipOp.Difference) {
                            clipRect(SHELF.x, SHELF.y, SHELF.x + SHELF.w, APPS.y + APPS.h, androidx.compose.ui.graphics.ClipOp.Difference) {
                                roomLighting(hour, if (playful) twinkle else 0f, paintedNight = nightBg != null)
                            }
                        }
                    }
                }
            } else if (night) Box(Modifier.fillMaxSize().background(Color(0xFF1B1F4A).copy(alpha = 0.22f)))

        }
        // 小さな まど（本棚・ショーウインドウ・きせかえ）
        if (popup != null) Box(Modifier.align(Alignment.TopStart).offset(ox, oy).size(u * RW, u * RH)) {
            when (popup) {
                "shelf" -> Popup(theme, "📚 ほんだな", u, onClose = { popup = null }) {
                    ShelfPicker(theme, shelves, popupKey, u, onPick = { popupKey = it.key }, tileView = tileView)
                }
                "toys" -> Popup(theme, "🧸 おもちゃばこ", u, onClose = { popup = null }, glass = true) {
                    Showcase(theme, toys, u, tileView)
                }
                "apps" -> Popup(theme, "📱 アプリ", u, onClose = { popup = null }) { Showcase(theme, apps, u, tileView) }
                "wardrobe" -> Popup(theme, "👗 きせかえ", u, onClose = { popup = null }) {
                    if (app.thetahatch.kidshome.data.DollPack.guideOn(context, profile.id)) DollDressUp(theme, profile.id) else Wardrobe(theme, profile.id)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- へや の もの

@Composable
private fun Thing(r: R, u: Dp, artW: Float, artH: Float, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val k by animateFloatAsState(if (pressed) 0.94f else if (focused) 1.05f else 1f, label = "press")
    Box(
        Modifier.offset(u * r.x, u * r.y).size(u * r.w, u * r.h).scale(k)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            withTransform({ scale(size.width / artW, size.height / artH, pivot = Offset.Zero) }) { draw() }
            if (focused) drawRoundRect(Color(0xFFFFB300), style = Stroke(6.dp.toPx()), cornerRadius = CornerRadius(12.dp.toPx()))
        }
    }
}

/** 絵 の 素材 の 家具（おす と すこし しずむ） */
@Composable
private fun ArtThing(r: R, u: Dp, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val k by animateFloatAsState(if (pressed) 0.94f else if (focused) 1.05f else 1f, label = "press")
    Box(
        Modifier.offset(u * r.x, u * r.y).size(u * r.w, u * r.h).scale(k)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            draw()
            if (focused) drawRoundRect(Color(0xFFFFB300), style = Stroke(6.dp.toPx()), cornerRadius = CornerRadius(12.dp.toPx()))
        }
    }
}

/** 🐰 しまい の ひとり（小さめ）：ゆらゆら、さわる と なまえ を いう */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun SisterBunny(theme: KidTheme, r: R, name: String, art: androidx.compose.ui.graphics.ImageBitmap, u: Dp, playful: Boolean, index: Int, tint: androidx.compose.ui.graphics.ColorFilter?, onDress: () -> Unit) {
    val idle = rememberInfiniteTransition(label = "sis$index")
    val bob by idle.animateFloat(0f, -6f, infiniteRepeatable(tween(900 + index * 170), RepeatMode.Reverse), label = "bob")
    var line by remember { mutableStateOf("") }
    var n by remember { mutableIntStateOf(0) }
    val lines = listOf("$name だよ！", "あそぼ！", "なに してるの？", "$name、だいすき？", "えへへ")
    Box(
        Modifier.offset(u * r.x, u * (r.y + (if (playful) bob else 0f))).size(u * r.w, u * r.h)
            // ながおし で おきがえ
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onLongClick = { onDress(); line = "どれ に しようかな？" }) { line = lines[n % lines.size]; n++ },
    ) { Canvas(Modifier.fillMaxSize()) { drawFit(art, tint = tint) } }
    if (line.isNotEmpty()) Bubble(theme, line, r.x + r.w / 2, r.y + 10f, u)
}

/** 🐰 うさぎ の しまい：ゆらゆら して、さわる と おしゃべり */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun BunnyMascot(theme: KidTheme, line: String, u: Dp, playful: Boolean, art: androidx.compose.ui.graphics.ImageBitmap, onTap: (Offset) -> Unit, tint: androidx.compose.ui.graphics.ColorFilter? = null, onDress: () -> Unit = {}) {
    val idle = rememberInfiniteTransition(label = "bunny")
    val bob by idle.animateFloat(0f, -8f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "bob")
    var center by remember { mutableStateOf(Offset.Zero) }
    var dressed by remember { mutableStateOf(false) }
    Box(
        Modifier.offset(u * BUNNY.x, u * (BUNNY.y + (if (playful) bob else 0f))).size(u * BUNNY.w, u * BUNNY.h)
            .onGloballyPositioned { center = it.boundsInRoot().center }
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onLongClick = { onDress() }) { dressed = false; onTap(center) },
    ) { Canvas(Modifier.fillMaxSize()) { drawFit(art, tint = tint) } }
    Bubble(theme, if (dressed) "おきがえ したよ！" else line, BUNNY.x + BUNNY.w / 2, BUNNY.y + 20f, u)
}

@Composable
private fun Overlay(r: R, u: Dp, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.offset(u * r.x, u * r.y).size(u * r.w, u * r.h), content = content)
}

@Composable
private fun Tag(text: String, cx: Float, y: Float, u: Dp, theme: KidTheme, bg: Color) {
    Box(Modifier.offset(u * (cx - 160f), u * y).size(u * 320f, u * 60f), contentAlignment = Alignment.TopCenter) {
        Text(
            text, fontFamily = DotFont, fontSize = (u.value * 28).sp, color = theme.outline, maxLines = 1, softWrap = false,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).border(2.dp, theme.outline, RoundedCornerShape(50)).padding(horizontal = u * 16f, vertical = u * 2f),
        )
    }
}

@Composable
private fun NamePlate(theme: KidTheme, profile: Profile, u: Dp) {
    val profiles = Store.config.profiles
    Box(Modifier.offset(u * PLATE.x, u * PLATE.y).size(u * PLATE.w, u * PLATE.h)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / PLATE.w
            withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                drawLine(theme.outline, Offset(60f, 0f), Offset(160f, -40f), 4f)
                drawLine(theme.outline, Offset(260f, 0f), Offset(160f, -40f), 4f)
                box(Wood, 0f, 0f, PLATE.w, PLATE.h, theme.outline, 20f)
            }
        }
        Row(Modifier.fillMaxSize().padding(horizontal = u * 14f), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(profile.name, fontFamily = DotFont, fontSize = (u.value * 24).sp, color = theme.outline, maxLines = 1, softWrap = false)
                Text("の へや", fontFamily = DotFont, fontSize = (u.value * 20).sp, color = theme.outline)
            }
        }
    }
}

/** でんきの スイッチ：2 びょう ながおし で おうちのひと */
@Composable
private fun LightSwitch(theme: KidTheme, u: Dp, badge: Boolean, onTriggered: () -> Unit) {
    var progress by remember { mutableStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(holding) {
        if (!holding) { progress = 0f; return@LaunchedEffect }
        val start = System.currentTimeMillis()
        while (holding) {
            progress = ((System.currentTimeMillis() - start) / 2000f).coerceAtMost(1f)
            if (progress >= 1f) { holding = false; onTriggered(); break }
            delay(30)
        }
    }
    Box(
        Modifier.size(u * SWITCH.w, u * SWITCH.h).clip(RoundedCornerShape(u * 8f)).background(Color.White)
            .border(2.dp, theme.outline, RoundedCornerShape(u * 8f))
            .pointerInputHold { holding = it },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(u * 18f, u * 34f).clip(RoundedCornerShape(u * 5f)).background(lerp(Color(0xFFE0E0E0), theme.accent, progress)))
        if (badge) Box(Modifier.align(Alignment.TopEnd).size(u * 14f).clip(CircleShape).background(Color(0xFFE85D75)))
    }
}

private fun Modifier.pointerInputHold(onHold: (Boolean) -> Unit) = this.then(
    Modifier.pointerInput(Unit) {
        detectTapGestures(onPress = { onHold(true); tryAwaitRelease(); onHold(false) })
    },
)

// ---------------------------------------------------------------- けいじばん

@Composable
private fun Board(theme: KidTheme, now: Long, profile: Profile, u: Dp, onOpen: (String) -> Unit) {
    val slides = buildList { add(Slide.CLOCK); add(Slide.CALENDAR); add(Slide.MONTH); if (profile.hasTimetable) add(Slide.TIMETABLE) }
    var index by remember { mutableIntStateOf(RoomArt.boardSlide.coerceIn(0, slides.lastIndex)) }
    var auto by remember { mutableIntStateOf(0) }
    LaunchedEffect(index, auto, slides.size) {
        delay(10_000)
        index = (index + 1) % slides.size
    }
    val slide = slides[index.coerceIn(0, slides.lastIndex)]
    val boardArt = if (theme.cafe) roomArt("board.webp") else null
    Box(Modifier.offset(u * BOARD.x, u * BOARD.y).size(u * BOARD.w, u * BOARD.h)) {
        if (boardArt != null) androidx.compose.foundation.Image(boardArt, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
        else Canvas(Modifier.fillMaxSize()) {
            val k = size.width / BOARD.w
            withTransform({ scale(k, k, pivot = Offset.Zero) }) { corkBoard(theme) }
        }
        // かみ（スライド）。カフェ の とき は 額 の 白い ところ に そのまま
        Box(
            (if (boardArt != null) Modifier.padding(start = u * 96f, end = u * 88f, top = u * 72f, bottom = u * 66f).fillMaxSize()
            else Modifier.padding(start = u * 70f, end = u * 70f, top = u * 34f, bottom = u * 60f).fillMaxSize()
                .clip(RoundedCornerShape(u * 10f)).background(Color.White).border(3.dp, theme.outline, RoundedCornerShape(u * 10f)))
                .pointerInput(slides.size) {
                    var dx = 0f
                    detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
                        if (abs(dx) > 60) { index = (index + (if (dx < 0) 1 else -1) + slides.size) % slides.size; auto++ }
                    }) { _, d -> dx += d }
                }
                .clickable { onOpen(if (slide == Slide.TIMETABLE) "timetable" else "clock") },
        ) {
            AnimatedContent(slide, transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(400)) }, label = "slide") { s ->
                when (s) {
                    Slide.CLOCK -> ClockSlide(theme, now, u)
                    Slide.CALENDAR -> CalendarSlide(theme, now, u)
                    Slide.MONTH -> MonthSlide(theme, now, u)
                    Slide.TIMETABLE -> TimetableSlide(theme, profile, now, u)
                }
            }
            // ピン
            Box(Modifier.align(Alignment.TopCenter).offset(y = -u * 10f).size(u * 22f).clip(CircleShape).background(Color(0xFFE85D75)).border(2.dp, theme.outline, CircleShape))
        }
        // ◀ ▶ と ●○○
        listOf(-1 to Alignment.CenterStart, 1 to Alignment.CenterEnd).forEach { (d, a) ->
            Box(
                Modifier.align(a).padding(horizontal = u * 12f).size(u * 50f).clip(CircleShape).background(Color.White.copy(alpha = 0.85f))
                    .border(2.dp, theme.outline, CircleShape).clickable { index = (index + d + slides.size) % slides.size; auto++ },
                contentAlignment = Alignment.Center,
            ) { Text(if (d < 0) "◀" else "▶", fontSize = (u.value * 22).sp, color = theme.outline) }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = u * 18f), horizontalArrangement = Arrangement.spacedBy(u * 12f)) {
            slides.indices.forEach { i ->
                Box(Modifier.size(u * 18f).clip(CircleShape).background(if (i == index) theme.outline else Color.White).border(2.dp, theme.outline, CircleShape))
            }
        }
    }
}

@Composable
private fun ClockSlide(theme: KidTheme, now: Long, u: Dp) {
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val f = Weather.forecast
    Row(Modifier.fillMaxSize().padding(u * 12f), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(u * 190f)) {
            val k = size.width / 150f
            withTransform({ scale(k, k, pivot = Offset.Zero) }) { clock(theme, cal) }
        }
        Column(Modifier.weight(1f).padding(start = u * 20f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("%d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)), fontFamily = DotFont, fontSize = (u.value * 56).sp, lineHeight = (u.value * 60).sp, color = theme.outline)
            Text(app.thetahatch.kidshome.data.Almanac.readTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)), fontFamily = DotFont, fontSize = (u.value * 18).sp, color = theme.outline.copy(alpha = 0.75f), maxLines = 1)
            if (f != null) {
                // おてんき：え と「はれ／いま 8℃」を よこ に ならべる（はみださない よう に）
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = u * 6f)) {
                    Text(Weather.emoji(f.code, f.isDay), fontSize = (u.value * 44).sp)
                    Column(Modifier.padding(start = u * 10f)) {
                        Text(Weather.label(f.code), fontFamily = DotFont, fontSize = (u.value * 18).sp, color = theme.outline, maxLines = 1, softWrap = false)
                        Text("いま ${f.temp.toInt()}℃", fontFamily = DotFont, fontSize = (u.value * 26).sp, color = theme.outline, maxLines = 1, softWrap = false)
                    }
                }
                f.days.firstOrNull()?.let { d -> Text("${d.max.toInt()}℃ / ${d.min.toInt()}℃  ☂${d.rain}%", fontFamily = DotFont, fontSize = (u.value * 18).sp, color = theme.outline.copy(alpha = 0.7f), maxLines = 1) }
                app.thetahatch.kidshome.data.Almanac.moon(now).let { m -> Text("${m.emoji} ${m.name}", fontFamily = DotFont, fontSize = (u.value * 18).sp, color = theme.outline.copy(alpha = 0.75f), maxLines = 1) }
            }
        }
    }
}

@Composable
private fun CalendarSlide(theme: KidTheme, now: Long, u: Dp) {
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val start = (today.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, -(get(Calendar.DAY_OF_WEEK) - 1))
    }
    val names = listOf("にち", "げつ", "か", "すい", "もく", "きん", "ど")
    Column(Modifier.fillMaxSize().padding(u * 18f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${today.get(Calendar.MONTH) + 1}がつ ${today.get(Calendar.DAY_OF_MONTH)}にち ${names[today.get(Calendar.DAY_OF_WEEK) - 1]}ようび", fontFamily = DotFont, fontSize = (u.value * 34).sp, color = theme.outline)
        run {
            val y = today.get(Calendar.YEAR); val m = today.get(Calendar.MONTH) + 1; val d = today.get(Calendar.DAY_OF_MONTH)
            val hol = app.thetahatch.kidshome.data.Almanac.holiday(y, m, d)
            val bd = app.thetahatch.kidshome.data.KinStore.people.firstOrNull { it.birthMonth == m && it.birthDay == d }
            if (bd != null) Text("🎂 きょう は ${bd.call} の たんじょうび！", fontFamily = DotFont, fontSize = (u.value * 22).sp, color = Color(0xFFE0457B), maxLines = 1)
            val mi = app.thetahatch.kidshome.data.Almanac.MONTHS[m - 1]
            Text(
                (hol?.let { "🎌 ${it.kana}　" } ?: "") + "${mi.old}（${mi.oldKana}）・${app.thetahatch.kidshome.data.Almanac.sekki(m, d).second}・${app.thetahatch.kidshome.data.Almanac.eto(y).emoji}",
                fontFamily = DotFont, fontSize = (u.value * 18).sp, color = if (hol != null) Color(0xFFE85D75) else theme.outline.copy(alpha = 0.7f), maxLines = 1,
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = u * 10f), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (i in 0 until 7) {
                val d = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
                val isToday = d.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
                val ev = Events.on(d.timeInMillis)
                Column(
                    Modifier.width(u * 66f).clip(RoundedCornerShape(u * 10f)).background(if (isToday) theme.titleBars[0] else Color.Transparent).padding(vertical = u * 4f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(names[i], fontFamily = DotFont, fontSize = (u.value * 18).sp, color = if (i == 0) Color(0xFFE85D75) else if (i == 6) Color(0xFF3D7BE0) else theme.outline)
                    Text("${d.get(Calendar.DAY_OF_MONTH)}", fontFamily = DotFont, fontSize = (u.value * 34).sp, color = theme.outline)
                    Row { ev.take(3).forEach { e -> Box(Modifier.padding(u * 1f).size(u * 9f).clip(CircleShape).background(Color(e.color))) } }
                }
            }
        }
        val todayStart = (today.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val list = (Events.on(todayStart).map { "きょう" to it } + Events.on(todayStart + 86_400_000L).map { "あした" to it }).take(3)
        Column(Modifier.fillMaxWidth().padding(top = u * 10f)) {
            if (list.isEmpty()) Text("よていは ないよ", fontFamily = DotFont, fontSize = (u.value * 24).sp, color = theme.outline.copy(alpha = 0.6f), modifier = Modifier.align(Alignment.CenterHorizontally))
            list.forEach { (day, e) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(u * 16f).clip(CircleShape).background(Color(e.color)))
                    Text(" $day  ${e.title}", fontFamily = DotFont, fontSize = (u.value * 24).sp, color = theme.outline, maxLines = 1)
                }
            }
        }
    }
}

/** 📆 1 か月 の カレンダー：やすみ の 日 は あか、きょう に まる、予定 の ある 日 に てん */
@Composable
private fun MonthSlide(theme: KidTheme, now: Long, u: Dp) {
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val y = today.get(Calendar.YEAR); val m = today.get(Calendar.MONTH) + 1
    val first = (today.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
    val lead = first.get(Calendar.DAY_OF_WEEK) - 1
    val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val weeks = (lead + days + 6) / 7
    val names = listOf("にち", "げつ", "か", "すい", "もく", "きん", "ど")
    val mi = app.thetahatch.kidshome.data.Almanac.MONTHS[m - 1]
    Column(Modifier.fillMaxSize().padding(start = u * 14f, end = u * 14f, top = u * 26f, bottom = u * 4f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${m}がつ（${mi.oldKana}）", fontFamily = DotFont, fontSize = (u.value * 24).sp, color = theme.outline)
        val rowH = u * (if (weeks > 5) 31f else 37f)
        Row(Modifier.fillMaxWidth()) {
            names.forEachIndexed { i, n ->
                Text(n, Modifier.weight(1f), fontFamily = DotFont, fontSize = (u.value * 15).sp, textAlign = TextAlign.Center,
                    color = if (i == 0) Color(0xFFE85D75) else if (i == 6) Color(0xFF3D7BE0) else theme.outline)
            }
        }
        for (w in 0 until weeks) Row(Modifier.fillMaxWidth().height(rowH)) {
            for (i in 0 until 7) {
                val d = w * 7 + i - lead + 1
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    if (d in 1..days) {
                        val isToday = d == today.get(Calendar.DAY_OF_MONTH)
                        val hol = app.thetahatch.kidshome.data.Almanac.holiday(y, m, d) != null
                        val dayStart = first.timeInMillis + (d - 1) * 86_400_000L
                        val ev = Events.on(dayStart)
                        val bd = app.thetahatch.kidshome.data.KinStore.people.any { it.birthMonth == m && it.birthDay == d }
                        if (isToday) Box(Modifier.size(rowH * 0.92f).clip(CircleShape).background(theme.titleBars[0]).border(2.dp, theme.outline, CircleShape))
                        Text("$d", fontFamily = DotFont, fontSize = (u.value * 22).sp, color = if (i == 0 || hol) Color(0xFFE85D75) else if (i == 6) Color(0xFF3D7BE0) else theme.outline)
                        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = u * 1f)) {
                            if (bd) Text("🎂", fontSize = (u.value * 9).sp)
                            ev.take(3).forEach { e -> Box(Modifier.padding(horizontal = u * 1f).size(u * 7f).clip(CircleShape).background(Color(e.color))) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableSlide(theme: KidTheme, profile: Profile, now: Long, u: Dp) {
    val (day, tomorrow) = timetableDay(now)
    val list = profile.timetable.getOrNull(day).orEmpty().filter { it.isNotBlank() }
    val bring = profile.belongings.getOrNull(day).orEmpty()
    Column(Modifier.fillMaxSize().padding(u * 18f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${if (tomorrow) "あした" else "きょう"}の じかんわり（${SchoolDays.getOrElse(day) { "" }}）", fontFamily = DotFont, fontSize = (u.value * 30).sp, color = theme.outline)
        Row(Modifier.fillMaxWidth().padding(top = u * 12f), horizontalArrangement = Arrangement.SpaceEvenly) {
            list.take(7).forEachIndexed { i, s ->
                val (emoji, color) = subjectStyle(s)
                Column(
                    Modifier.width(u * 74f).clip(RoundedCornerShape(u * 10f)).background(color).border(2.dp, theme.outline.copy(alpha = 0.4f), RoundedCornerShape(u * 10f)).padding(vertical = u * 6f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("${i + 1}", fontFamily = DotFont, fontSize = (u.value * 16).sp, color = theme.outline.copy(alpha = 0.6f))
                    Text(emoji, fontSize = (u.value * 34).sp)
                    Text(s, fontFamily = DotFont, fontSize = (u.value * 15).sp, color = theme.outline, maxLines = 1)
                }
            }
        }
        if (bring.isNotBlank()) Text("もちもの：$bring", fontFamily = DotFont, fontSize = (u.value * 24).sp, color = theme.outline, modifier = Modifier.padding(top = u * 12f))
    }
}

// ---------------------------------------------------------------- ほんだな

@Composable
private fun Bookshelf(theme: KidTheme, shelves: List<Shelf>, u: Dp, onShelf: (Shelf) -> Unit) {
    val o = theme.outline
    // ☕ 白い 本棚（絵）：3 だん と 4 だん（おはなし が ある とき）。だん の 位置 は 絵 に あわせる（たて の わりあい）
    val four = shelves.size == 4
    val shelfArt = if (theme.cafe && shelves.size in 3..4) roomArt(if (four) "shelf4.webp" else "shelf.webp") else null
    if (shelfArt != null) {
        val rows = if (four) listOf(0.150f to 0.308f, 0.340f to 0.491f, 0.530f to 0.671f, 0.712f to 0.844f)
        else listOf(0.165f to 0.372f, 0.415f to 0.618f, 0.665f to 0.842f)
        val k = if (four) 0.72f else 1f
        Box(Modifier.offset(u * SHELF.x, u * SHELF.y).size(u * SHELF.w, u * SHELF.h)) {
            androidx.compose.foundation.Image(shelfArt, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
            shelves.forEachIndexed { i, s ->
                val (t, b) = rows[i]
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                Box(
                    Modifier.offset(u * (SHELF.w * 0.16f), u * (SHELF.h * t)).size(u * (SHELF.w * 0.69f), u * (SHELF.h * (b - t)))
                        .scale(if (pressed) 0.95f else 1f).clickable(interactionSource = interaction, indication = null) { onShelf(s) },
                ) {
                    Row(Modifier.align(Alignment.BottomStart).padding(start = u * 4f), verticalAlignment = Alignment.Bottom) {
                        val books = s.tiles.map { it.emoji }.ifEmpty { listOf(s.emoji) }
                        books.take(5).forEachIndexed { j, e ->
                            val bookArt = roomArtAsset("icon/book_${(i * 3 + j) % 5 + 1}.webp")
                            val bw = u * (50f * k); val bh = u * ((100f + (j % 3) * 12f) * k)
                            if (bookArt != null) Box(Modifier.padding(end = u * 3f).size(bw, bh), contentAlignment = Alignment.Center) {
                                androidx.compose.foundation.Image(bookArt, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
                                EmojiIcon(e, u * (46f * k))
                            } else Box(
                                Modifier.padding(end = u * 3f).size(bw, bh).clip(RoundedCornerShape(u * 6f))
                                    .background(BookColors[(i * 3 + j) % BookColors.size]).border(2.dp, o.copy(alpha = 0.7f), RoundedCornerShape(u * 6f)),
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = (u.value * 28).sp) }
                        }
                    }
                    Row(
                        Modifier.align(Alignment.TopEnd).padding(u * 4f).clip(RoundedCornerShape(u * 10f)).background(Color.White.copy(alpha = 0.92f))
                            .border(2.dp, o.copy(alpha = 0.6f), RoundedCornerShape(u * 10f)).padding(horizontal = u * 8f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EmojiIcon(s.emoji, u * 26f)
                        Text(" ${s.title}", fontFamily = DotFont, fontSize = (u.value * 22).sp, color = o, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        return
    }
    Box(Modifier.offset(u * SHELF.x, u * SHELF.y).size(u * SHELF.w, u * SHELF.h)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / SHELF.w
            withTransform({ scale(k, k, pivot = Offset.Zero) }) { box(WoodDark, 0f, 0f, SHELF.w, SHELF.h, o, 14f) }
        }
        Column(Modifier.fillMaxSize().padding(u * 16f), verticalArrangement = Arrangement.spacedBy(u * 10f)) {
            shelves.forEachIndexed { i, s ->
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                Box(
                    Modifier.weight(1f).fillMaxWidth().scale(if (pressed) 0.95f else 1f).clip(RoundedCornerShape(u * 8f)).background(Wood)
                        .clickable(interactionSource = interaction, indication = null) { onShelf(s) },
                ) {
                    // 本（なかみ の えもじ を せびょうし に）
                    Row(Modifier.align(Alignment.BottomStart).padding(start = u * 8f, bottom = u * 8f), verticalAlignment = Alignment.Bottom) {
                        val books = s.tiles.map { it.emoji }.ifEmpty { listOf(s.emoji) }
                        books.take(5).forEachIndexed { j, e ->
                            Box(
                                Modifier.padding(end = u * 4f).size(u * 54f, u * (96f + (j % 3) * 12f)).clip(RoundedCornerShape(u * 6f))
                                    .background(BookColors[(i * 3 + j) % BookColors.size]).border(2.dp, o, RoundedCornerShape(u * 6f)),
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = (u.value * 30).sp) }
                        }
                    }
                    // なふだ
                    Text(
                        "${s.emoji} ${s.title}", fontFamily = DotFont, fontSize = (u.value * 24).sp, color = o, maxLines = 1, softWrap = false,
                        modifier = Modifier.align(Alignment.TopEnd).padding(u * 6f).clip(RoundedCornerShape(u * 8f)).background(Color.White).border(2.dp, o, RoundedCornerShape(u * 8f)).padding(horizontal = u * 10f),
                    )
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(u * 8f).background(WoodDark))
                }
            }
        }
    }
}

private val BookColors: List<Color> get() = if (UiStyle.cafe)
    listOf(Color(0xFFF7B9CB), Color(0xFFA9D3F2), Color(0xFFF8E3A0), Color(0xFFBFE3C3), Color(0xFFD5C5F0), Color(0xFFF9CBA7))
    else listOf(Color(0xFFFF8FB1), Color(0xFF6FB7FF), Color(0xFFFFD84D), Color(0xFF8BD17C), Color(0xFFB79CFF), Color(0xFFFFB067))

@Composable
private fun ShelfPicker(theme: KidTheme, shelves: List<Shelf>, key: String?, u: Dp, onPick: (Shelf) -> Unit, tileView: @Composable (Tile, Int) -> Unit) {
    val cur = shelves.firstOrNull { it.key == key } ?: shelves.first()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
            shelves.forEach { s ->
                RetroButton("${s.emoji} ${s.title}", theme, if (s.key == cur.key) theme.titleBars[1 % theme.titleBars.size] else Color.White, fontSize = 18, modifier = Modifier.padding(end = 8.dp)) {
                    if (s.open != null && s.tiles.isEmpty()) s.open.invoke() else onPick(s)
                }
            }
        }
        Row(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            cur.tiles.forEachIndexed { i, t -> Box(Modifier.width(200.dp)) { tileView(t, i) } }
        }
    }
}

// ---------------------------------------------------------------- おもちゃばこ（ショーウインドウ）

@Composable
private fun Showcase(theme: KidTheme, toys: List<Shelf>, u: Dp, tileView: @Composable (Tile, Int) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        toys.forEach { s ->
            Text(
                "${s.emoji} ${s.title}", fontFamily = DotFont, fontSize = 20.sp, color = theme.outline,
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).border(2.dp, theme.outline, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 2.dp),
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                s.tiles.forEachIndexed { i, t -> Box(Modifier.width(180.dp)) { tileView(t, i) } }
            }
            // ガラスの たな
            Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).background(WoodDark).border(2.dp, theme.outline, RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
private fun Popup(theme: KidTheme, title: String, u: Dp, onClose: () -> Unit, glass: Boolean = false, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)).pointerInput(Unit) { detectTapGestures { onClose() } },
        contentAlignment = Alignment.Center,
    ) {
        RetroWindow(
            theme, Modifier.size(u * 1250f, u * 820f).pointerInput(Unit) { detectTapGestures { } },
            title = title, titleColor = theme.titleBars[0],
            body = if (glass) Color(0xFFEAF6FF) else Color(0xFFFFFDFE),
        ) {
            Box(Modifier.fillMaxSize()) {
                if (glass) Canvas(Modifier.fillMaxSize()) {
                    // ガラスの ひかり
                    for (i in 0 until 3) drawLine(Color.White.copy(alpha = 0.7f), Offset(size.width * (0.1f + i * 0.08f), 0f), Offset(size.width * (0.0f + i * 0.08f), size.height * 0.4f), 14f)
                }
                content()
                Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { RetroIconButton("✖️", theme, size = 52.dp, onClick = onClose) }
            }
        }
    }
}

@Composable
private fun Mascot(theme: KidTheme, line: String, u: Dp, playful: Boolean, onTap: (Offset) -> Unit) {
    val idle = rememberInfiniteTransition(label = "mascot")
    val bob by idle.animateFloat(0f, -10f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob")
    var shown by remember(line) { mutableStateOf(true) }
    LaunchedEffect(line) { delay(9000); shown = false }
    val x = MASCOT.x; val y = MASCOT.y
    Box(Modifier.offset(u * (x + 40f), u * (y + 214f)).size(u * 120f, u * 22f).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.12f)))
    var center by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.offset(u * x, u * (y + (if (playful) bob else 0f))).size(u * MASCOT.w, u * MASCOT.h)
            .onGloballyPositioned { center = it.boundsInRoot().center }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                shown = true
                onTap(center)
            },
        contentAlignment = Alignment.BottomCenter,
    ) { Text(theme.mascot, fontSize = (u.value * 140).sp, maxLines = 1, softWrap = false) }
    if (shown && line.isNotBlank()) {
        Box(Modifier.offset(u * (x - 80f), u * (y - 110f)).size(u * 360f, u * 110f), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier.wrapContentSize().clip(RoundedCornerShape(u * 22f)).background(theme.bubbles[0])
                    .border(2.5.dp, theme.outline, RoundedCornerShape(u * 22f)).padding(horizontal = u * 18f, vertical = u * 8f),
            ) { Text(line, fontFamily = DotFont, fontSize = (u.value * 28).sp, color = theme.outline, textAlign = TextAlign.Center) }
        }
    }
}

// ---------------------------------------------------------------- へや の え

private fun DrawScope.roomBack(t: KidTheme) {
    val k = size.width / RW
    withTransform({ scale(k, k, pivot = Offset.Zero) }) { roomArt(t) }
}

/** へや の かべ・ゆか・家具の うしろ がわ（目盛り で かく） */
private fun DrawScope.roomArt(t: KidTheme) {
    run {
        drawRect(t.bgTop, size = Size(RW, FLOOR))
        for (x in 0..32) for (y in 0..14) {
            if ((x + y) % 2 == 0) drawCircle(t.grid.copy(alpha = 0.55f), 5f, Offset(x * 50f + 25f, y * 50f + 25f))
        }
        drawRect(Wood, Offset(0f, FLOOR), Size(RW, RH - FLOOR))
        for (i in 0..6) drawLine(WoodDark.copy(alpha = 0.55f), Offset(0f, FLOOR + 30f + i * 48f), Offset(RW, FLOOR + 30f + i * 48f), 3f)
        for (i in 0..20) {
            val row = i % 6
            drawLine(WoodDark.copy(alpha = 0.4f), Offset((i * 173f + row * 61f) % RW, FLOOR + 30f + row * 48f), Offset((i * 173f + row * 61f) % RW, FLOOR + 78f + row * 48f), 3f)
        }
        drawRect(Color.White, Offset(0f, FLOOR - 16f), Size(RW, 22f))
        drawLine(t.outline, Offset(0f, FLOOR - 16f), Offset(RW, FLOOR - 16f), 4f)
        drawLine(t.outline, Offset(0f, FLOOR + 6f), Offset(RW, FLOOR + 6f), 4f)
        val o = t.outline
        // テレビ台
        box(WoodDark, 40f, 790f, 470f, 170f, o, 12f)
        box(Wood, 56f, 812f, 213f, 130f, o, 8f)
        box(Wood, 281f, 812f, 213f, 130f, o, 8f)
        dot(o, 255f, 877f, 7f); dot(o, 295f, 877f, 7f)
        // ラグ
        drawOval(lerp(t.titleBars[0], Color.White, 0.3f), Offset(600f, 900f), Size(560f, 90f))
        drawOval(o, Offset(600f, 900f), Size(560f, 90f), style = Stroke(5f))
    }
}

private fun DrawScope.corkBoard(t: KidTheme) {
    if (t.cafe) {
        // ☕ カフェ：パステル の 布 の パネル に、ステッチ と リボン
        val c = lerp(t.titleBars[0], Color.White, 0.35f)
        drawRoundRect(t.outline.copy(alpha = 0.18f), Offset(6f, 10f), Size(BOARD.w, BOARD.h), CornerRadius(34f))
        drawRoundRect(c, Offset.Zero, Size(BOARD.w, BOARD.h), CornerRadius(34f))
        drawRoundRect(t.outline.copy(alpha = 0.8f), Offset.Zero, Size(BOARD.w, BOARD.h), CornerRadius(34f), style = Stroke(4f))
        drawRoundRect(Color.White.copy(alpha = 0.9f), Offset(14f, 14f), Size(BOARD.w - 28f, BOARD.h - 28f), CornerRadius(24f),
            style = Stroke(3f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
        // 水玉
        for (i in 0 until 60) drawCircle(Color.White.copy(alpha = 0.55f), 5f, Offset(30f + (i * 97f) % (BOARD.w - 60f), 30f + (i * 61f) % (BOARD.h - 60f)))
        // リボン（上 の まんなか）
        val rb = lerp(t.titleBars[1], t.outline, 0.15f)
        val cx = BOARD.w / 2; val cy = 10f
        drawPath(Path().apply { moveTo(cx, cy); lineTo(cx - 60f, cy - 28f); lineTo(cx - 60f, cy + 28f); close() }, rb)
        drawPath(Path().apply { moveTo(cx, cy); lineTo(cx + 60f, cy - 28f); lineTo(cx + 60f, cy + 28f); close() }, rb)
        drawCircle(lerp(rb, t.outline, 0.2f), 13f, Offset(cx, cy))
        return
    }
    box(WoodDark, 0f, 0f, BOARD.w, BOARD.h, t.outline, 16f)
    drawRoundRect(Color(0xFFE6BC86), Offset(16f, 16f), Size(BOARD.w - 32f, BOARD.h - 32f), CornerRadius(8f))
    for (i in 0 until 140) drawCircle(Color(0xFFCF9F66), 3f, Offset(24f + (i * 53f) % (BOARD.w - 48f), 24f + (i * 31f) % (BOARD.h - 48f)))
}

/** ふた の あいた おもちゃばこ（270×330） */
private fun DrawScope.toyChest(t: KidTheme) {
    val o = t.outline
    val c = t.titleBars[2 % t.titleBars.size]
    // ふた（うしろに ひらいている）
    val lid = Path().apply { moveTo(20f, 160f); lineTo(40f, 40f); lineTo(250f, 40f); lineTo(250f, 160f); close() }
    drawPath(lid, lerp(c, Color.Black, 0.1f)); drawPath(lid, o, style = Stroke(5f))
    box(c, 0f, 150f, 270f, 175f, o, 14f)
    drawRoundRect(Color.White.copy(alpha = 0.5f), Offset(24f, 190f), Size(222f, 14f), CornerRadius(7f))
    listOf(60f, 135f, 210f).forEach { dot(Color(0xFFFFD84D), it, 268f, 16f, o, 3f) }
}


// カフェ の とき は 白っぽい パステル の 木（水彩 の へや に あわせる）
private val Wood: Color get() = if (UiStyle.cafe) Color(0xFFFAF1E8) else Color(0xFFF2D3A6)
private val WoodDark: Color get() = if (UiStyle.cafe) Color(0xFFE8D5C4) else Color(0xFFD9A46B)

private fun DrawScope.box(c: Color, x: Float, y: Float, w: Float, h: Float, line: Color, r: Float = 14f, sw: Float = 5f) {
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r))
    drawRoundRect(line, Offset(x, y), Size(w, h), CornerRadius(r), style = Stroke(sw))
}

private fun DrawScope.dot(c: Color, x: Float, y: Float, r: Float, line: Color? = null, sw: Float = 4f) {
    drawCircle(c, r, Offset(x, y))
    if (line != null) drawCircle(line, r, Offset(x, y), style = Stroke(sw))
}


private fun DrawScope.window(t: KidTheme, hour: Int) {
    val o = t.outline
    val f = Weather.forecast
    val code = f?.code ?: 0
    val sky = when {
        hour in 6..8 -> listOf(Color(0xFFFFC9A8), Color(0xFFBFE3FF))
        hour in 9..15 -> listOf(Color(0xFF8FD0FF), Color(0xFFD8F0FF))
        hour in 16..18 -> listOf(Color(0xFFFF9E7A), Color(0xFFC9A6E8))
        else -> listOf(Color(0xFF1F2A5C), Color(0xFF3C4A8C))
    }.let { if (code >= 51 && hour in 6..18) it.map { c -> lerp(c, Color(0xFF9AA4B5), 0.5f) } else it }
    // わく と そら
    box(Color.White, 25f, 10f, 300f, 270f, o, 16f)
    drawRoundRect(Brush.verticalGradient(sky, 22f, 270f), Offset(42f, 26f), Size(266f, 238f), CornerRadius(8f))
    if (hour in 6..18) {
        if (code < 3) {
            dot(Color(0xFFFFD84D), 240f, 85f, 34f)
            for (i in 0 until 8) {
                val a = i * PI / 4
                drawLine(Color(0xFFFFD84D), Offset(240f + cos(a).toFloat() * 44f, 85f + sin(a).toFloat() * 44f), Offset(240f + cos(a).toFloat() * 58f, 85f + sin(a).toFloat() * 58f), 6f)
            }
        }
    } else {
        dot(Color(0xFFFFF3B0), 235f, 80f, 28f)
        dot(sky[0], 248f, 70f, 24f)
        listOf(80f to 60f, 130f to 110f, 180f to 50f, 100f to 170f, 270f to 160f).forEach { (x, y) -> dot(Color.White, x, y, 3f) }
    }
    if (code >= 2) {
        val cloud = if (code >= 51) Color(0xFFE3E6EE) else Color.White
        listOf(110f to 120f, 200f to 160f).forEach { (x, y) ->
            dot(cloud, x, y, 26f); dot(cloud, x + 28f, y - 10f, 30f); dot(cloud, x + 58f, y, 24f)
        }
        if (code in 51..67 || code in 80..82 || code >= 95) for (i in 0 until 14) {
            val x = 60f + (i * 37f) % 240f; val y = 170f + (i * 23f) % 80f
            drawLine(Color(0xFF5FA8FF), Offset(x, y), Offset(x - 6f, y + 18f), 4f)
        }
        if (code in 71..77 || code in 85..86) for (i in 0 until 16) dot(Color.White, 60f + (i * 41f) % 240f, 150f + (i * 29f) % 110f, 5f)
    }
    // まどわく の じゅうじ
    drawLine(o, Offset(175f, 26f), Offset(175f, 264f), 6f)
    drawLine(o, Offset(42f, 145f), Offset(308f, 145f), 6f)
    drawRoundRect(o, Offset(42f, 26f), Size(266f, 238f), CornerRadius(8f), style = Stroke(4f))
    // カーテン
    val cur = t.titleBars[0]
    listOf(0f, 290f).forEach { x ->
        val p = Path().apply {
            moveTo(x, 0f); lineTo(x + 60f, 0f)
            cubicTo(x + 50f, 120f, x + 70f, 200f, x + (if (x == 0f) 70f else 0f), 300f)
            lineTo(x + (if (x == 0f) 0f else 60f), 300f); close()
        }
        drawPath(p, cur); drawPath(p, o, style = Stroke(4f))
    }
    // まどべ
    box(Wood, 15f, 278f, 320f, 22f, o, 6f)
}

private fun DrawScope.clock(t: KidTheme, cal: Calendar) {
    val o = t.outline
    dot(t.titleBars[1 % t.titleBars.size], 75f, 75f, 72f, o, 5f)
    dot(Color.White, 75f, 75f, 56f, o, 3f)
    for (i in 0 until 12) {
        val a = i * PI / 6
        dot(o, 75f + sin(a).toFloat() * 46f, 75f - cos(a).toFloat() * 46f, if (i % 3 == 0) 5f else 3f)
    }
    val h = (cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) * 30f
    val m = cal.get(Calendar.MINUTE) * 6f + cal.get(Calendar.SECOND) / 10f
    rotate(h, Offset(75f, 75f)) { drawLine(o, Offset(75f, 75f), Offset(75f, 45f), 8f, cap = androidx.compose.ui.graphics.StrokeCap.Round) }
    rotate(m, Offset(75f, 75f)) { drawLine(t.accent, Offset(75f, 75f), Offset(75f, 30f), 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round) }
    dot(o, 75f, 75f, 6f)
}




private fun DrawScope.radio(t: KidTheme) {
    val o = t.outline
    drawLine(o, Offset(100f, 20f), Offset(125f, 0f), 4f)
    box(t.titleBars[2 % t.titleBars.size], 5f, 18f, 125f, 64f, o, 14f)
    dot(Color.White, 38f, 50f, 20f, o, 4f); dot(o, 38f, 50f, 7f)
    box(Color.White, 70f, 34f, 48f, 16f, o, 4f)
    dot(o, 82f, 64f, 5f); dot(o, 104f, 64f, 5f)
}









/** 260×520 の イーゼル（キャンバス は 20,40 から 220×230） */
private fun DrawScope.easel(t: KidTheme) {
    val o = t.outline
    drawLine(WoodDark, Offset(130f, 10f), Offset(130f, 510f), 14f)
    drawLine(WoodDark, Offset(120f, 60f), Offset(30f, 515f), 14f)
    drawLine(WoodDark, Offset(140f, 60f), Offset(230f, 515f), 14f)
    box(Color.White, 20f, 40f, 220f, 230f, o, 8f)
    box(Wood, 10f, 270f, 240f, 22f, o, 6f)
    drawOval(Color(0xFFF7E3C4), Offset(60f, 330f), Size(150f, 90f))
    drawOval(o, Offset(60f, 330f), Size(150f, 90f), style = Stroke(4f))
    listOf(Color(0xFFE85D75), Color(0xFF3D7BE0), Color(0xFFFFD84D), Color(0xFF2E9E5B)).forEachIndexed { i, c -> dot(c, 90f + i * 28f, 360f + (i % 2) * 22f, 10f) }
}

@Composable
private fun Easel(theme: KidTheme, u: Dp, onOpen: (String?) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val list = remember { app.thetahatch.kidshome.data.Paintings.list(context) }
    var pick by remember { mutableStateOf(list.randomOrNull()?.id) }
    // 20 びょう ごと に べつの 絵
    LaunchedEffect(list) { while (list.size > 1) { delay(20_000); pick = list.filter { it.id != pick }.randomOrNull()?.id ?: pick } }
    Thing(EASEL, u, 260f, 520f, onClick = { onOpen(pick) }) { easel(theme) }
    val k = EASEL.w / 260f
    Box(Modifier.offset(u * (EASEL.x + 23f * k), u * (EASEL.y + 43f * k)).size(u * (214f * k), u * (224f * k))) {
        androidx.compose.animation.Crossfade(pick, label = "easel") { id ->
            val bmp = remember(id) { id?.let { app.thetahatch.kidshome.data.Paintings.thumb(context, it)?.asImageBitmap() } }
            if (bmp != null) androidx.compose.foundation.Image(bmp, "え", Modifier.fillMaxSize().clickable { onOpen(id) }, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else Canvas(Modifier.fillMaxSize().clickable { onOpen(null) }) {
                // まだ 絵 が ない とき：にじ
                val w = size.width
                listOf(Color(0xFFFF8FB1), Color(0xFFFFD84D), Color(0xFF8BD17C), Color(0xFF6FB7FF)).forEachIndexed { i, c ->
                    drawArc(c, 180f, 180f, false, Offset(w * (0.12f + i * 0.07f), w * (0.3f + i * 0.07f)), Size(w * (0.76f - i * 0.14f), w * (0.76f - i * 0.14f)), style = Stroke(w * 0.06f))
                }
            }
        }
    }
}

private fun DrawScope.piano(t: KidTheme) {
    val o = t.outline
    val body = t.titleBars[1 % t.titleBars.size]
    box(body, 0f, 0f, 250f, 330f, o, 14f)
    box(Color.White, 60f, 22f, 130f, 80f, o, 6f)
    for (i in 0 until 3) drawLine(o.copy(alpha = 0.5f), Offset(70f, 40f + i * 18f), Offset(180f, 40f + i * 18f), 2f)
    dot(o, 100f, 58f, 7f); dot(o, 140f, 76f, 7f)
    box(Color.White, 10f, 150f, 230f, 60f, o, 4f)
    for (i in 1 until 10) drawLine(o, Offset(10f + i * 23f, 150f), Offset(10f + i * 23f, 210f), 2f)
    listOf(1, 2, 4, 5, 6, 8, 9).forEach { i -> drawRect(o, Offset(10f + i * 23f - 7f, 150f), Size(14f, 34f)) }
    box(lerp(body, Color.Black, 0.12f), 0f, 210f, 250f, 26f, o, 6f)
    box(body, 18f, 236f, 26f, 160f, o, 6f)
    box(body, 206f, 236f, 26f, 160f, o, 6f)
}

private fun DrawScope.phone(t: KidTheme) {
    val o = t.outline
    box(Color(0xFFFF8FB1), 6f, 22f, 60f, 38f, o, 10f)
    dot(Color.White, 36f, 41f, 11f, o, 3f)
    drawRoundRect(Color(0xFFFF8FB1), Offset(2f, 4f), Size(68f, 18f), CornerRadius(9f))
    drawRoundRect(o, Offset(2f, 4f), Size(68f, 18f), CornerRadius(9f), style = Stroke(4f))
}

private fun DrawScope.tv(t: KidTheme) {
    val o = t.outline
    drawLine(o, Offset(110f, 20f), Offset(70f, 0f), 4f)
    drawLine(o, Offset(130f, 20f), Offset(170f, 0f), 4f)
    box(Color(0xFF555A70), 0f, 18f, 240f, 172f, o, 18f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF9BE0FF), Color(0xFFD7F2FF))), Offset(16f, 32f), Size(208f, 132f), CornerRadius(12f))
    dot(Color(0xFFFF8FB1), 214f, 176f, 5f)
}

private fun DrawScope.toybox(t: KidTheme) {
    val o = t.outline
    box(t.titleBars[2 % t.titleBars.size], 0f, 30f, 235f, 112f, o, 12f)
    drawRoundRect(Color.White.copy(alpha = 0.5f), Offset(20f, 60f), Size(195f, 12f), CornerRadius(6f))
    listOf(50f, 117f, 185f).forEach { dot(Color(0xFFFFD84D), it, 105f, 12f, o, 3f) }
}


@Composable
private fun Bubble(theme: KidTheme, line: String, cx: Float, bottom: Float, u: Dp) {
    var shown by remember(line) { mutableStateOf(true) }
    LaunchedEffect(line) { delay(9000); shown = false }
    if (!shown || line.isBlank()) return
    Box(Modifier.offset(u * (cx - 200f), u * (bottom - 110f)).size(u * 400f, u * 110f), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier.wrapContentSize().clip(RoundedCornerShape(u * 22f)).background(theme.bubbles[0])
                .border(2.5.dp, theme.outline, RoundedCornerShape(u * 22f)).padding(horizontal = u * 18f, vertical = u * 8f),
        ) { Text(line, fontFamily = DotFont, fontSize = (u.value * 28).sp, color = theme.outline, textAlign = TextAlign.Center) }
    }
}

/** 👗 クローゼット：左 に いま の うさぎ、右 で 服 と こもの（くつ・くびかざり・かばん・あたま）を えらぶ */
@Composable
private fun Wardrobe(theme: KidTheme, id: String, onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val name = RoomArt.BUNNIES.firstOrNull { it.first == id }?.second ?: ""
    val ver = RoomArt.version.intValue
    val cur = remember(ver) { RoomArt.outfit(context, id) }
    val preview = remember(ver, id) { RoomArt.dressed(context, id) }
    var tab by remember { mutableStateOf(RoomArt.wardrobeTab) }
    val tabs = listOf("" to "👗", "face" to "😊") + RoomArt.ACC_SLOTS
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        RetroWindow(theme, Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.92f), title = "👗 $name の おきがえ", titleColor = theme.titleBars[1 % theme.titleBars.size]) {
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(0.3f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (preview != null) androidx.compose.foundation.Image(preview, null, Modifier.fillMaxSize())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroButton("✨ おそろい", theme, color = theme.titleBars[2 % theme.titleBars.size], fontSize = 18) {
                            val set = RoomArt.SETS[cur]
                            if (set != null) RoomArt.ACC_SLOTS.forEach { (s, _) -> RoomArt.setAcc(context, id, s, set[s] ?: 0) }
                            else {
                                val n = Regex("\\d+$").find(cur)?.value?.toIntOrNull()?.takeIf { it in 1..5 } ?: (1..5).random()
                                RoomArt.ACC_SLOTS.forEach { (s, _) -> RoomArt.setAcc(context, id, s, n) }
                            }
                        }
                        RetroButton("✔ できた", theme, fontSize = 18) { onClose() }
                    }
                    // 💬 この うさぎ と おはなし へ
                    RetroButton("🎤 $name と はなす", theme, color = theme.titleBars[0], fontSize = 18, modifier = Modifier.padding(top = 8.dp)) {
                        onClose(); RoomArt.talkWith.value = id
                    }
                }
                Column(Modifier.weight(0.7f).fillMaxHeight()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tabs.forEach { (t, e) ->
                            val icon = if (t == "") null else RoomArt.accArt(context, t, when (t) { "shoe", "neck", "wing" -> 2; "hand" -> 3; else -> 1 })
                            if (icon == null) RetroIconButton(e, theme, selected = tab == t, size = 60.dp) { tab = t }
                            else Box(
                                Modifier.size(60.dp).clip(RoundedCornerShape(18.dp))
                                    .background(if (tab == t) theme.titleBars[0] else Color.White)
                                    .border(if (tab == t) 4.dp else 2.dp, if (tab == t) theme.accent else theme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                    .clickable { tab = t }.padding(7.dp),
                                contentAlignment = Alignment.Center,
                            ) { androidx.compose.foundation.Image(icon, e, Modifier.fillMaxSize()) }
                        }
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                    if (tab == "") {
                        // 🎨 いま の 服 の いろ
                        val curCol = remember(ver) { RoomArt.color(context, id) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            EmojiIcon("🎨", 34.dp)
                            RoomArt.COLORS.forEachIndexed { i, h ->
                                val on = i == curCol
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape)
                                        .background(
                                            if (i == 0) androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color(0xFFF7A8C4), Color(0xFFF9E08B), Color(0xFFA8E0C0), Color(0xFFA8C8F0), Color(0xFFD0B0F0), Color(0xFFF7A8C4)))
                                            else androidx.compose.ui.graphics.SolidColor(Color.hsv(h, 0.45f, 0.95f)),
                                        )
                                        .border(if (on) 4.dp else 2.dp, if (on) theme.accent else theme.outline.copy(alpha = 0.5f), CircleShape)
                                        .clickable { RoomArt.setColor(context, id, i) },
                                )
                            }
                        }
                        androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                    }
                    if (tab == "face") {
                        // 😊 かお：め と くち を べつべつ に えらぶ（0 = いつも の かお）
                        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                            androidx.compose.foundation.lazy.grid.GridCells.Adaptive(150.dp), Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (part in listOf("eye", "mouth")) {
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                    Text(if (part == "eye") "👀 め" else "👄 くち", fontFamily = DotFont, fontSize = 22.sp, color = theme.outline)
                                }
                                items(RoomArt.FACE_N + 1) { n ->
                                    val on = n == RoomArt.face(context, id, part).also { ver }
                                    val img = remember(id, part, n) { RoomArt.faceArt(context, id, part, n) }
                                    Box(
                                        Modifier.height(if (part == "eye") 96.dp else 110.dp).clip(RoundedCornerShape(16.dp))
                                            .background(if (on) theme.titleBars[0] else Color.White.copy(alpha = 0.85f))
                                            .border(if (on) 4.dp else 2.dp, if (on) theme.accent else theme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                            .clickable { RoomArt.setFace(context, id, part, n) }
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { if (img != null) androidx.compose.foundation.Image(img, null, Modifier.fillMaxSize()) }
                                }
                            }
                        }
                    } else if (tab == "") {
                        // 👗 服：なかま ごと に ならべる（絵 は 小さい もの を 見える ところ だけ）
                        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                            androidx.compose.foundation.lazy.grid.GridCells.Adaptive(110.dp), Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for ((label, outs) in RoomArt.OUTFIT_GROUPS) {
                                val have = outs.filter { o -> runCatching { context.assets.open("room/bunny_$id$o.webp").close(); true }.getOrDefault(false) }
                                if (have.isEmpty()) continue
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                    Text(label, fontFamily = DotFont, fontSize = 22.sp, color = theme.outline, modifier = Modifier.padding(top = 6.dp))
                                }
                                items(have.size) { i ->
                                    val o = have[i]
                                    val on = o == cur
                                    val img = remember(id, o) { RoomArt.thumb(context, "bunny_$id$o.webp") }
                                    Box(
                                        Modifier.height(200.dp).clip(RoundedCornerShape(16.dp))
                                            .background(if (on) theme.titleBars[0] else Color.White.copy(alpha = 0.85f))
                                            .border(if (on) 4.dp else 2.dp, if (on) theme.accent else theme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                            .clickable { RoomArt.setOutfit(context, id, o) }
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { if (img != null) androidx.compose.foundation.Image(img, null, Modifier.fillMaxSize()) }
                                }
                            }
                        }
                    } else {
                    val choices: List<Pair<Any, androidx.compose.ui.graphics.ImageBitmap?>> = listOf<Pair<Any, androidx.compose.ui.graphics.ImageBitmap?>>(0 to null) + (1..RoomArt.accCount(tab)).map { it to RoomArt.accArt(context, tab, it) }
                    val selKey: Any = RoomArt.acc(context, id, tab).also { ver }
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        androidx.compose.foundation.lazy.grid.GridCells.Adaptive(if (tab == "") 110.dp else 130.dp), Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(choices.size) { i ->
                            val (k, img) = choices[i]
                            val on = k == selKey
                            Box(
                                Modifier.height(if (tab == "") 200.dp else 130.dp).clip(RoundedCornerShape(16.dp))
                                    .background(if (on) theme.titleBars[0] else Color.White.copy(alpha = 0.85f))
                                    .border(if (on) 4.dp else 2.dp, if (on) theme.accent else theme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                    .clickable { if (tab == "") RoomArt.setOutfit(context, id, k as String) else RoomArt.setAcc(context, id, tab, k as Int) }
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (img != null) androidx.compose.foundation.Image(img, null, Modifier.fillMaxSize())
                                else Text("なし", fontFamily = DotFont, fontSize = 24.sp, color = theme.outline)
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
