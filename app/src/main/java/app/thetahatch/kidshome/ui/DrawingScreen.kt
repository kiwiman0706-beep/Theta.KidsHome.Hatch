package app.thetahatch.kidshome.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.draw.rotate
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.thetahatch.kidshome.data.Brush
import app.thetahatch.kidshome.data.Gemini
import app.thetahatch.kidshome.data.Mark
import app.thetahatch.kidshome.data.Fill
import app.thetahatch.kidshome.data.Painter
import app.thetahatch.kidshome.data.Paintings
import app.thetahatch.kidshome.data.Stamp
import app.thetahatch.kidshome.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random
import app.thetahatch.kidshome.data.Stroke as PaintStroke

/** ホーム の イーゼル から「この 絵 を ひらいて」と たのむ */
object DrawingOpen {
    var next: String? = null
}

/** ホームに戻っても絵が消えないように、アプリが動いている間は保持しておく */
private object Drawing {
    var id = Paintings.newId()
    val marks = mutableStateListOf<Mark>()
    var background by mutableStateOf<Bitmap?>(null)
    /** 🖍 ぬりえ の 線（いちばん うえ に かさねる。ぬって も 線 は きえない） */
    var line by mutableStateOf<Bitmap?>(null)
}

private val palette = listOf(
    // こい いろ
    0xFF222222, 0xFF7A7A7A, 0xFFC1121F, 0xFFFF4D6D, 0xFFFF9F1C, 0xFFFFD60A, 0xFF6BCB77, 0xFF2D6A4F,
    0xFF2EC4B6, 0xFF4D96FF, 0xFF1D3557, 0xFF9B5DE5, 0xFF8B5A2B, 0xFF5C3D2E,
    // はだ・あわい いろ
    0xFFF3C9A6, 0xFFE0A47A, 0xFFFFC8DD, 0xFFFFE5A3, 0xFFCDEAC0, 0xFFBDE0FE, 0xFFD9C8F5, 0xFFC0C0C0, 0xFFD4AF37, 0xFFFFFFFF,
).map { Color(it) }
private val stamps = listOf("⭐", "💗", "🌸", "🐰", "🐱", "🦄", "🌈", "🍓", "🎀", "🦋", "🍭", "👑", "🐶", "🚗", "🌳", "☀️")

/**
 * おえかき：画材（ペン・いろえんぴつ・クレヨン・すいさい・あぶらえ・スプレー・ゆび・にじ）、スタンプ、
 * 写真の上に描く、写真を Gemini で ぬりえ・お絵かき風 にしてから描く。
 * 描いたものは 自動でほぞん して、📂 から開いて つづきを描ける。
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun DrawingScreen(onBack: () -> Unit) {
    val theme = themeById(Store.config.currentProfile.themeId)
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val widths = with(density) { listOf(5.dp.toPx(), 14.dp.toPx(), 30.dp.toPx()) }
    val stampSize = with(density) { 64.dp.toPx() }

    // えらんだ 画材・いろ・大きさ・こさ は おぼえる
    val drawPrefs = remember { context.getSharedPreferences("drawing", Context.MODE_PRIVATE) }
    var brush by remember { mutableStateOf(runCatching { Brush.valueOf(drawPrefs.getString("brush", null) ?: "CRAYON") }.getOrDefault(Brush.CRAYON)) }
    var penSize by remember { mutableFloatStateOf(drawPrefs.getFloat("size", widths[1])) }
    var opacity by remember { mutableFloatStateOf(drawPrefs.getFloat("opacity", 1f)) }
    var recent by remember { mutableStateOf(drawPrefs.getString("recent", "").orEmpty().split(",").mapNotNull { it.toIntOrNull() }.map { Color(it) }) }
    var dropper by remember { mutableStateOf(false) }
    var showColorMaker by remember { mutableStateOf(false) }
    var showTip by remember { mutableStateOf(false) }
    var stampMode by remember { mutableStateOf(false) }
    var fillMode by remember { mutableStateOf(false) }
    var showNurie by remember { mutableStateOf(false) }
    var showShop by remember { mutableStateOf(false) }
    var stampPreview by remember { mutableStateOf<Stamp?>(null) }
    var color by remember { mutableStateOf(Color(drawPrefs.getInt("color", palette[3].toArgb()))) }
    // ☕ 水彩 の えのぐ の しずく（パレット）
    val blob = if (theme.cafe) roomArtAsset("icon/paint_blob.webp") else null
    LaunchedEffect(brush, penSize, opacity, color) {
        drawPrefs.edit().putString("brush", brush.name).putFloat("size", penSize).putFloat("opacity", opacity).putInt("color", color.toArgb()).apply()
    }
    /** いろ を えらぶ（つくった いろ・スポイト の いろ は「さいきん」に のこす） */
    fun useColor(c: Color, remember: Boolean = true) {
        color = c
        if (brush == Brush.ERASER || brush == Brush.FINGER) brush = Brush.CRAYON
        if (remember && c !in palette) {
            recent = (listOf(c) + recent.filter { it != c }).take(10)
            drawPrefs.edit().putString("recent", recent.joinToString(",") { it.toArgb().toString() }).apply()
        }
    }
    var widthIndex by remember { mutableIntStateOf(1) }
    // えもじ か "img:<ライブラリの id>"
    var stamp by remember { mutableStateOf(stamps.first()) }
    var showMaker by remember { mutableStateOf(false) }
    // スタンプ の かたむき（ど）。🎲 なら おす たび に ばらばら
    var stampRot by remember { mutableStateOf(0f) }
    var stampRandom by remember { mutableStateOf(false) }
    /** pressure：ペン の ときは つよく おすほど 大きく（ゆび は null） */
    fun stampMark(x: Float, y: Float, pressure: Float? = null, grow: Float = 1f): Stamp {
        val scale = listOf(0.7f, 1.2f, 2.0f)[widthIndex] * (pressure?.let { 0.45f + it.coerceIn(0f, 1f) * 1.3f } ?: 1f) * grow
        val rot = if (stampRandom) (-40..40).random().toFloat() else stampRot
        return if (stamp.startsWith("img:")) Stamp(x, y, "", stampSize * scale, stamp.removePrefix("img:"), rot) else Stamp(x, y, stamp, stampSize * scale, null, rot)
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var askClear by remember { mutableStateOf(false) }
    var showOpen by remember { mutableStateOf(false) }
    var showMagic by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    val current = remember { mutableStateListOf<Offset>() }
    var fingerColor by remember { mutableStateOf(Color.Gray) }
    // ペンモード（スタイラスだけで描く・筆圧）
    var penMode by remember { mutableStateOf(PenPrefs.on(context)) }
    val pressures = remember { mutableStateListOf<Float>() }
    var usePressure by remember { mutableStateOf(false) }
    var eraserTip by remember { mutableStateOf(false) }

    // 描き終わった分は 1 まいの絵にしておく（毎回 ぜんぶ描き直さない）
    var committed by remember { mutableStateOf<Bitmap?>(null) }
    var version by remember { mutableIntStateOf(0) }
    val fitCache = remember { arrayOfNulls<Any>(3) } // line, size, fitted
    fun lineFit(): Bitmap? {
        val l = Drawing.line ?: return null
        if (fitCache[0] !== l || fitCache[1] != canvasSize) { fitCache[0] = l; fitCache[1] = canvasSize; fitCache[2] = Painter.fitLine(l, canvasSize.width, canvasSize.height) }
        return fitCache[2] as Bitmap?
    }
    fun rebuild() {
        if (canvasSize.width <= 0) return
        committed = Painter.render(canvasSize.width, canvasSize.height, Drawing.background, Drawing.marks, lineFit())
        version++
    }
    fun commit(m: Mark) {
        Drawing.marks += m
        val b = committed
        if (b == null || b.width != canvasSize.width) rebuild()
        else { if (m is Fill) Painter.fill(b, lineFit(), m) else Painter.draw(android.graphics.Canvas(b), m); version++ }
    }
    /** いんさつ・ほぞん 用：ぬった 絵 ＋ ぬりえ の 線 */
    fun finalBitmap(): Bitmap? {
        val b = committed ?: return null
        val l = lineFit() ?: return b
        return b.copy(Bitmap.Config.ARGB_8888, true).also { android.graphics.Canvas(it).drawBitmap(l, 0f, 0f, null) }
    }
    fun saveNow() {
        val b = finalBitmap() ?: return
        Paintings.save(context, Drawing.id, Drawing.marks.toList(), Drawing.background, b, Drawing.line)
    }
    fun newDrawing(bg: Bitmap? = null, line: Bitmap? = null) {
        saveNow()
        Drawing.id = Paintings.newId()
        Drawing.marks.clear()
        Drawing.background = bg
        Drawing.line = line
        rebuild()
    }

    DisposableEffect(Unit) { onDispose { saveNow() } }
    BackHandler { saveNow(); onBack() }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val bmp = withContext(Dispatchers.IO) { loadPhoto(context, uri) }
            if (bmp != null) newDrawing(bmp) else Toast.makeText(context, "しゃしんを ひらけなかったよ", Toast.LENGTH_SHORT).show()
        }
    }

    fun line(points: List<Offset>) = PaintStroke(
        points = FloatArray(points.size * 2) { i -> if (i % 2 == 0) points[i / 2].x else points[i / 2].y },
        color = if (brush == Brush.FINGER) fingerColor.toArgb() else color.toArgb(),
        width = penSize, brush = if (eraserTip) Brush.ERASER else brush, seed = Random.nextInt(),
        pressures = if (usePressure && pressures.size == points.size) pressures.map { it.coerceIn(0f, 1f) }.toFloatArray() else null,
        opacity = opacity,
    )

    Box(Modifier.fillMaxSize()) {
        RetroBackground(theme)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
            // 上のボタン
            Row(verticalAlignment = Alignment.CenterVertically) {
                RetroIconButton("🏠", theme) { saveNow(); onBack() }
                DotText("おえかき", theme, 28, theme.text, modifier = Modifier.padding(start = 12.dp))
                busy?.let { DotText("　$it", theme, 16, theme.text) }
                Spacer(Modifier.weight(1f))
                // こども に わかる ように えもじ ＋ ことば の ボタン
                ToolButton(theme, "↩️", "もどす") { if (Drawing.marks.isNotEmpty()) { Drawing.marks.removeAt(Drawing.marks.lastIndex); rebuild() } }
                ToolButton(theme, "🧽", "ぜんぶ けす") { if (Drawing.marks.isNotEmpty()) askClear = true }
                ToolButton(theme, "📃", "あたらしい かみ") { newDrawing() }
                ToolButton(theme, "🖼️", "さくひん") { saveNow(); showOpen = true }
                ToolButton(theme, "🖍", "ぬりえ") { showNurie = true }
                ToolButton(theme, "📷", "しゃしん に かく") { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                if (Drawing.background != null && Gemini.apiKey(context).isNotBlank()) {
                    ToolButton(theme, "🪄", "まほう") { showMagic = true }
                }
                // ペン だけ：うっかり かわらない よう に ながおし で きりかえ
                Box {
                    ToolButton(theme, "✏️", "ペン だけ", penMode) {}
                    Box(Modifier.matchParentSize().pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { Toast.makeText(context, "ながく おすと ${if (penMode) "ゆび でも かける よう に" else "ペン だけ に"} なるよ", Toast.LENGTH_SHORT).show() },
                            onLongPress = {
                                penMode = !penMode
                                PenPrefs.set(context, penMode)
                                Toast.makeText(context, if (penMode) "ペンモード：ペンだけで かけるよ（て は さわっても だいじょうぶ）" else "ゆびでも かけるよ", Toast.LENGTH_LONG).show()
                            },
                        )
                    })
                }
                ToolButton(theme, "🖨️", "いんさつ") { finalBitmap()?.let { printBitmap(context, it) } }
                ToolButton(theme, "📥", "しゃしん に いれる") {
                    val ok = finalBitmap()?.let { savePhoto(context, it) } == true
                    Toast.makeText(context, if (ok) "「しゃしん」に いれたよ！" else "いれられなかったよ", Toast.LENGTH_SHORT).show()
                }
                ToolButton(theme, "🌟", "スタンプ に する") {
                    val ok = Drawing.marks.isNotEmpty() && finalBitmap()?.let { full ->
                        runCatching {
                            val cut = app.thetahatch.kidshome.data.StampLibrary.removeBackground(full)
                            app.thetahatch.kidshome.data.StampLibrary.add(app.thetahatch.kidshome.data.StampLibrary.finish(cut, true), "${Store.config.currentProfile.name} の え")
                        }.isSuccess
                    } == true
                    Toast.makeText(context, if (ok) "スタンプ に なったよ！ チャット や スタンプ で つかえるよ" else "なにか かいてから してね", Toast.LENGTH_SHORT).show()
                }
                ToolButton(theme, "📌", "ホーム に はる") {
                    val ok = Drawing.marks.isNotEmpty() && finalBitmap()?.let { pin(context, it) } == true
                    Toast.makeText(context, if (ok) "ホームに はったよ！" else "なにか かいてから はってね", Toast.LENGTH_SHORT).show()
                }
            }
            Spacer(Modifier.height(10.dp))

            RetroWindow(
                theme, Modifier.weight(1f).fillMaxWidth().padding(end = 6.dp, bottom = 6.dp),
                title = if (stampMode) "スタンプ" else "${brush.emoji} ${brush.label}", titleColor = theme.titleBars[2],
            ) {
                Row(Modifier.weight(1f)) {
                    // 画材（左のたて列）
                    Column(
                        Modifier.fillMaxHeight().background(theme.bubbles[0]).verticalScroll(rememberScrollState()).padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Brush.entries.forEach { b -> RetroIconButton(b.emoji, theme, !stampMode && !fillMode && brush == b, 50.dp) { brush = b; stampMode = false; fillMode = false } }
                        RetroIconButton("🪣", theme, fillMode, 50.dp) { fillMode = true; stampMode = false }
                        RetroIconButton("🌟", theme, stampMode, 50.dp) { stampMode = true; fillMode = false }
                        Spacer(Modifier.height(8.dp))
                        // ⚙️ ペン先：大きさ・こさ を こまかく（見本 つき）
                        RetroIconButton("⚙️", theme, showTip, 50.dp) { showTip = true }
                        widths.forEachIndexed { i, w ->
                            val selected = kotlin.math.abs(penSize - w) < 1f
                            Box(
                                Modifier.padding(5.dp).size(50.dp).clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) theme.titleBars[0] else Color.White)
                                    .border(3.dp, theme.outline, RoundedCornerShape(14.dp))
                                    .clickable { widthIndex = i; penSize = w },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(with(density) { w.toDp() }.coerceAtMost(36.dp)).clip(CircleShape).background(theme.outline))
                            }
                        }
                    }
                    Box(Modifier.fillMaxHeight().width(3.dp).background(theme.outline))
                    // キャンバス
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .background(Color.White)
                            .onSizeChanged { if (it != canvasSize) { canvasSize = it; rebuild() } }
                            .pointerInput(penMode) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    val stylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                                    // ペンモード：手のひら・指は描かない
                                    if (penMode && !stylus) return@awaitEachGesture
                                    down.consume()
                                    if (dropper) {
                                        useColor(pickColor(committed, down.position))
                                        dropper = false
                                        return@awaitEachGesture
                                    }
                                    if (fillMode) {
                                        commit(Fill(down.position.x, down.position.y, color.toArgb()))
                                        return@awaitEachGesture
                                    }
                                    if (stampMode && penMode) {
                                        commit(stampMark(down.position.x, down.position.y, if (stylus) down.pressure else null))
                                        return@awaitEachGesture
                                    }
                                    if (stampMode) {
                                        // ながく おす ほど 大きく（みじかく はなす と 小さい）。おして いる あいだ は 見本 が ふくらむ
                                        val t0 = System.currentTimeMillis()
                                        var pos = down.position
                                        fun grow() = 0.5f + ((System.currentTimeMillis() - t0).coerceAtMost(2000L) / 2000f) * 2.5f
                                        while (true) {
                                            val ev = withTimeoutOrNull(40L) { awaitPointerEvent() }
                                            if (ev != null) {
                                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!ch.pressed) break
                                                pos = ch.position; ch.consume()
                                            }
                                            stampPreview = stampMark(pos.x, pos.y, null, grow())
                                        }
                                        stampPreview = null
                                        commit(stampMark(pos.x, pos.y, null, grow()))
                                        return@awaitEachGesture
                                    }
                                    // ペンのおしり（けしごむ側）なら けしごむ
                                    eraserTip = down.type == PointerType.Eraser
                                    if (brush == Brush.FINGER) fingerColor = pickColor(committed, down.position)
                                    current.clear(); pressures.clear()
                                    current += down.position
                                    pressures += down.pressure
                                    usePressure = stylus
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.historical.forEach { h -> current += h.position; pressures += ch.pressure }
                                        current += ch.position
                                        pressures += ch.pressure
                                        ch.consume()
                                    }
                                    commit(line(current.toList()))
                                    current.clear(); pressures.clear()
                                    eraserTip = false
                                }
                            }
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            version.let { } // 描き直しの合図
                            drawIntoCanvas { c ->
                                committed?.let { c.nativeCanvas.drawBitmap(it, 0f, 0f, null) }
                                if (current.isNotEmpty()) Painter.draw(c.nativeCanvas, line(current.toList()).copy(seed = 1))
                                stampPreview?.let { Painter.draw(c.nativeCanvas, it) }
                                lineFit()?.let { c.nativeCanvas.drawBitmap(it, 0f, 0f, null) }
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(3.dp).background(theme.outline))
                // いろ・スタンプ（下の列）
                Row(
                    Modifier.fillMaxWidth().background(theme.bubbles[0]).horizontalScroll(rememberScrollState()).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (stampMode) {
                        // じぶん の スタンプ を さき に 大きく（ごほうび の まだ の もの は 🔒、おす と こうかん）
                        val all = remember(app.thetahatch.kidshome.data.StampLibrary.version, app.thetahatch.kidshome.data.Points.version) { app.thetahatch.kidshome.data.StampLibrary.list() }
                        val (mine, locked) = all.partition { app.thetahatch.kidshome.data.StampLibrary.usable(it) }
                        RetroIconButton("➕", theme, size = 56.dp) { showMaker = true }
                        StampPicker(theme, stamp.removePrefix("img:"), Modifier.width(560.dp), 56.dp) { stamp = "img:$it" }
                        locked.forEach { item ->
                            Box(contentAlignment = Alignment.Center) {
                                Box(Modifier.alpha(0.35f)) { StampThumb(theme, item.id, false, 64.dp) { showShop = true } }
                                Text("🔒", fontSize = 20.sp)
                            }
                        }
                        RetroButton("🎁 もっと", theme, theme.titleBars[1], fontSize = 15, modifier = Modifier.padding(horizontal = 6.dp)) { showShop = true }
                        Spacer(Modifier.width(6.dp))
                        stamps.forEach { s -> RetroIconButton(s, theme, stamp == s, 50.dp) { stamp = s } }
                        Spacer(Modifier.width(10.dp))
                        // かたむき：↺ ↻ で 30 ど ずつ、🎲 で おす たび ばらばら
                        RetroIconButton("↺", theme, size = 50.dp) { stampRandom = false; stampRot = (stampRot - 30f + 360f) % 360f }
                        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            if (stamp.startsWith("img:")) Box(Modifier.rotate(if (stampRandom) 0f else stampRot)) { StampThumb(theme, stamp.removePrefix("img:"), false) {} }
                            else Text(stamp, fontSize = 34.sp, modifier = Modifier.rotate(if (stampRandom) 0f else stampRot))
                        }
                        RetroIconButton("↻", theme, size = 50.dp) { stampRandom = false; stampRot = (stampRot + 30f) % 360f }
                        RetroIconButton("🎲", theme, stampRandom, 50.dp) { stampRandom = !stampRandom }
                        if (stamp.startsWith("img:")) {
                            RetroIconButton("🏠", theme, size = 50.dp) {
                                floatOnHome(stamp.removePrefix("img:"))
                                Toast.makeText(context, "ホームに うかべたよ！", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else if (brush == Brush.FINGER) {
                        DotText("☝️ ゆびで さわった いろを のばすよ", theme, 18)
                    } else {
                        // いま の いろ（おす と 🎨 いろ を つくる）
                        Box(
                            Modifier.padding(4.dp).size(56.dp).clip(CircleShape).background(color.copy(alpha = opacity.coerceAtLeast(0.15f)))
                                .border(4.dp, theme.outline, CircleShape).clickable { showColorMaker = true },
                            contentAlignment = Alignment.Center,
                        ) { EmojiIcon("🎨", 30.dp) }
                        RetroIconButton("🧪", theme, dropper, 50.dp) { dropper = !dropper; if (dropper) { fillMode = false; stampMode = false } }
                        // さいきん つかった いろ
                        recent.forEach { c ->
                            if (blob != null) PaintBlob(blob, c, color == c, 40.dp, theme) { useColor(c, remember = false) }
                            else Box(
                                Modifier.padding(3.dp).size(38.dp).clip(CircleShape).background(c)
                                    .border(if (color == c) 4.dp else 2.dp, theme.outline, CircleShape).clickable { useColor(c, remember = false) }
                            )
                        }
                        Box(Modifier.padding(horizontal = 6.dp).width(3.dp).height(44.dp).background(theme.outline.copy(alpha = 0.4f)))
                        palette.forEach { c ->
                            val selected = color == c
                            if (blob != null) { PaintBlob(blob, c, selected, 46.dp, theme) { useColor(c) }; return@forEach }
                            Box(
                                Modifier.padding(3.dp)
                                    .offset(y = if (selected) (-4).dp else 0.dp)
                                    .size(42.dp).clip(RoundedCornerShape(10.dp)).background(c)
                                    .border(if (selected) 5.dp else 3.dp, theme.outline, RoundedCornerShape(10.dp))
                                    .clickable { useColor(c) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColorMaker) ColorMakerDialog(theme, color, onDismiss = { showColorMaker = false }) { c -> useColor(c); showColorMaker = false }
    if (showTip) TipDialog(
        theme, brush, color, penSize, opacity,
        minSize = with(density) { 2.dp.toPx() }, maxSize = with(density) { 64.dp.toPx() },
        onBrush = { brush = it; stampMode = false; fillMode = false }, onSize = { penSize = it }, onOpacity = { opacity = it },
    ) { showTip = false }

    if (askClear) {
        Dialog(onDismissRequest = { askClear = false }) {
            RetroWindow(theme, Modifier.width(340.dp), title = "かくにん", titleColor = Color(0xFFFFB3CF)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DotText("かいたものを ぜんぶ けす？", theme, 20)
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        RetroButton("けす", theme, theme.titleBars[0]) { Drawing.marks.clear(); rebuild(); askClear = false }
                        RetroButton("やめる", theme, Color.White) { askClear = false }
                    }
                }
            }
        }
    }

    // イーゼル で えらんだ 絵 を ひらく
    LaunchedEffect(Unit) {
        val id = DrawingOpen.next ?: return@LaunchedEffect
        DrawingOpen.next = null
        if (id != Drawing.id) {
            saveNow()
            val (marks, bg) = Paintings.load(context, id)
            Drawing.id = id
            Drawing.marks.clear(); Drawing.marks.addAll(marks)
            Drawing.background = bg
            Drawing.line = Paintings.line(context, id)
            rebuild()
        }
    }

    if (showOpen) OpenDialog(theme, onDismiss = { showOpen = false }) { id ->
        val (marks, bg) = Paintings.load(context, id)
        Drawing.id = id
        Drawing.marks.clear(); Drawing.marks.addAll(marks)
        Drawing.background = bg
        Drawing.line = Paintings.line(context, id)
        rebuild()
        showOpen = false
    }

    if (showNurie) NurieDialog(theme, onDismiss = { showNurie = false }) { line ->
        newDrawing(null, line); fillMode = true; stampMode = false; showNurie = false
    }
    if (showMaker) StampMakerDialog(theme, onDismiss = { showMaker = false }) { stamp = "img:${it.id}" }
    if (showShop) PointsDialog(theme) { showShop = false }

    if (showMagic) {
        Dialog(onDismissRequest = { showMagic = false }) {
            RetroWindow(theme, Modifier.width(420.dp), title = "✨ まほう", titleColor = theme.titleBars[1]) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DotText("しゃしんを どんな え に する？", theme, 18)
                    Spacer(Modifier.height(12.dp))
                    Gemini.Style.entries.forEach { st ->
                        RetroButton("${st.emoji} ${st.label}", theme, theme.titleBars[st.ordinal % theme.titleBars.size], modifier = Modifier.padding(4.dp)) {
                            showMagic = false
                            val photo = Drawing.background ?: return@RetroButton
                            busy = "まほう ちゅう…"
                            scope.launch {
                                runCatching { Gemini.transform(context, photo, st) }
                                    .onSuccess { newDrawing(it) }
                                    .onFailure { Toast.makeText(context, it.message ?: "できなかったよ", Toast.LENGTH_LONG).show() }
                                busy = null
                            }
                        }
                    }
                }
            }
        }
    }
}

/** えもじ と ことば の ボタン（上 の ならび） */
@Composable
private fun ToolButton(theme: KidTheme, emoji: String, label: String, selected: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        RetroIconButton(emoji, theme, selected, 50.dp, onClick)
        Text(label, fontFamily = DotFont, fontSize = 12.sp, color = theme.text, maxLines = 1, softWrap = false)
    }
}

/**
 * さくひん：いままで かいた 絵 を 大きな カード で ならべる（ギャラリー）。
 * おすと ひらいて つづき が かける。ながおし で けす・ホーム に はる。
 */
@Composable
private fun OpenDialog(theme: KidTheme, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    var list by remember { mutableStateOf(Paintings.list(context)) }
    var menu by remember { mutableStateOf<Paintings.Info?>(null) }
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().screenBg(theme).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RetroIconButton("⬅️", theme, onClick = onDismiss)
                DotText("🖼️ ${Store.config.currentProfile.name} の さくひん（${list.size}）", theme, 26, theme.text, modifier = Modifier.padding(start = 12.dp))
            }
            Spacer(Modifier.height(12.dp))
            if (list.isEmpty()) DotText("まだ ないよ。かいてみよう！", theme, 22, theme.text, modifier = Modifier.padding(20.dp))
            androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid(
                androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells.Adaptive(230.dp),
                Modifier.fillMaxSize(),
                verticalItemSpacing = 16.dp,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(list.size, key = { list[it].id }) { i ->
                    val info = list[i]
                    val thumb = remember(info.id) { Paintings.thumb(context, info.id)?.asImageBitmap() }
                    val date = remember(info.updated) { java.text.SimpleDateFormat("M/d", java.util.Locale.JAPAN).format(java.util.Date(info.updated)) }
                    Column(
                        Modifier.stickerShadow(theme.outline.copy(alpha = 0.8f), 4.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)
                            .border(3.dp, theme.outline, RoundedCornerShape(18.dp))
                            .pointerInput(info.id) { detectTapGestures(onTap = { onOpen(info.id) }, onLongPress = { menu = info }) },
                    ) {
                        if (thumb != null) Image(
                            thumb, null,
                            Modifier.fillMaxWidth().aspectRatio(thumb.width.toFloat() / thumb.height.coerceAtLeast(1)),
                            contentScale = ContentScale.Fit,
                        ) else Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { Text("🎨", fontSize = 48.sp) }
                        Row(Modifier.fillMaxWidth().background(theme.titleBars[i % theme.titleBars.size]).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            DotText("📅 $date", theme, 16, modifier = Modifier.weight(1f))
                            DotText("ひらく ▶", theme, 14)
                        }
                    }
                }
            }
        }
        menu?.let { info ->
            Dialog(onDismissRequest = { menu = null }) {
                RetroWindow(theme, Modifier.width(360.dp), title = "この え", titleColor = theme.titleBars[1]) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RetroButton("▶ ひらく", theme, theme.titleBars[0], modifier = Modifier.fillMaxWidth()) { menu = null; onOpen(info.id) }
                        RetroButton("📌 ホーム に はる", theme, Color.White, modifier = Modifier.fillMaxWidth()) {
                            Paintings.thumb(context, info.id)?.let { pin(context, it) }
                            Toast.makeText(context, "ホームに はったよ！", Toast.LENGTH_SHORT).show(); menu = null
                        }
                        RetroButton("🗑️ けす", theme, Color(0xFFFFD6DE), modifier = Modifier.fillMaxWidth()) {
                            Paintings.delete(context, info.id); list = Paintings.list(context); menu = null
                        }
                    }
                }
            }
        }
    }
}

/** ペンモードを おぼえておく */
private object PenPrefs {
    fun on(c: Context) = c.getSharedPreferences("drawing", Context.MODE_PRIVATE).getBoolean("pen", false)
    fun set(c: Context, v: Boolean) = c.getSharedPreferences("drawing", Context.MODE_PRIVATE).edit().putBoolean("pen", v).apply()
}

/** 印刷（ぬりえ を紙に出す など） */
fun printBitmap(context: Context, bitmap: Bitmap, name: String = "おえかき") {
    runCatching {
        androidx.print.PrintHelper(context).apply { scaleMode = androidx.print.PrintHelper.SCALE_MODE_FIT }.printBitmap(name, bitmap)
    }.onFailure { Toast.makeText(context, "いんさつ できなかったよ", Toast.LENGTH_SHORT).show() }
}

/** ゆび：さわった所の色 */
private fun pickColor(b: Bitmap?, p: Offset): Color {
    b ?: return Color.Gray
    val x = p.x.toInt().coerceIn(0, b.width - 1)
    val y = p.y.toInt().coerceIn(0, b.height - 1)
    return Color(b.getPixel(x, y))
}

private fun loadPhoto(context: Context, uri: Uri): Bitmap? = runCatching {
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val s = 2000f / maxOf(info.size.width, info.size.height)
        if (s < 1f) d.setTargetSize((info.size.width * s).toInt(), (info.size.height * s).toInt())
    }
}.getOrNull()

/** 絵を小さくして、ホームの ふせん にする */
private fun pin(context: Context, full: Bitmap): Boolean = runCatching {
    val scale = 480f / maxOf(full.width, full.height)
    val small = Bitmap.createScaledBitmap(full, (full.width * scale).toInt().coerceAtLeast(1), (full.height * scale).toInt().coerceAtLeast(1), true)
    val name = "drawing_${System.currentTimeMillis()}.png"
    val dir = java.io.File(context.filesDir, "stickers").apply { mkdirs() }
    java.io.File(dir, name).outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
    Store.addSticker(app.thetahatch.kidshome.data.Sticker(image = name, color = 0xFFFFFFFF.toInt()))
    true
}.getOrDefault(false)

private fun savePhoto(context: Context, bitmap: Bitmap): Boolean = runCatching {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "oekaki_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KidsHome")
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
    true
}.getOrDefault(false)

/** 🎨 えのぐ の しずく（白い しずく の 絵 に いろ を かける）。えらぶ と すこし 大きく・うかぶ */
@Composable
private fun PaintBlob(blob: androidx.compose.ui.graphics.ImageBitmap, c: Color, selected: Boolean, size: androidx.compose.ui.unit.Dp, theme: KidTheme, onClick: () -> Unit) {
    val f = remember(c) { androidx.compose.ui.graphics.ColorFilter.tint(c, androidx.compose.ui.graphics.BlendMode.Modulate) }
    Box(
        Modifier.padding(2.dp).offset(y = if (selected) (-5).dp else 0.dp).size(size)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.matchParentSize().clip(CircleShape).background(theme.accent.copy(alpha = 0.25f)))
        androidx.compose.foundation.Image(blob, null, Modifier.fillMaxSize().scale(if (selected) 1.08f else 1f), colorFilter = f)
    }
}
