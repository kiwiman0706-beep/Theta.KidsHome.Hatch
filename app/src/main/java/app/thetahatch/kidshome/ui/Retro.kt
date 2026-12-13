package app.thetahatch.kidshome.ui

import androidx.compose.ui.composed
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WindowShape = RoundedCornerShape(18.dp)
private val dotColors = listOf(Color(0xFFFFE29A), Color(0xFFB8F0A8), Color(0xFFFFB3CF))

/** シールのような、ずらした影 */
fun Modifier.stickerShadow(color: Color, offset: Dp = 5.dp, radius: Dp = 18.dp) = drawBehind {
    val o = offset.toPx()
    drawRoundRect(color, topLeft = Offset(o, o), size = size, cornerRadius = CornerRadius(radius.toPx()))
}

/**
 * レトロなパソコンのウィンドウ。タイトルバーに小さな丸が3つ。
 * onClick を渡すと、押したときに少し沈むボタンになる。
 */
@Composable
fun RetroWindow(
    theme: KidTheme,
    modifier: Modifier = Modifier,
    title: String? = null,
    titleColor: Color = theme.titleBars.first(),
    body: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // テレビのリモコン（十字キー）で選んでいるとき
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else if (focused) 1.05f else 1f, label = "press")
    if (theme.cafe) {
        // ☕ カフェ：角 の 大きい 紙、セピア の ほそい 線、やわらかい 影。タイトル は しましま の ひさし
        val shape = RoundedCornerShape(22.dp)
        val shadowC = theme.outline.copy(alpha = 0.55f)
        Column(
            modifier
                .scale(scale)
                .shadow(if (pressed) 2.dp else 7.dp, shape, ambientColor = shadowC, spotColor = shadowC)
                .clip(shape)
                .background(if (body == Color.Unspecified) theme.paper else body)
                .border(if (focused) 4.dp else 2.dp, if (focused) theme.accent else theme.outline.copy(alpha = 0.8f), shape)
                .then(
                    if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                    else Modifier
                ),
        ) {
            if (title != null) {
                Box(Modifier.fillMaxWidth().drawBehind { awning(titleColor, 6.dp.toPx()) }.padding(start = 16.dp, end = 12.dp, top = 7.dp, bottom = 15.dp)) {
                    Text(title, fontFamily = KiwiFont, fontSize = 15.sp, color = theme.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            content()
        }
        return
    }
    val body = if (body == Color.Unspecified) Color(0xFFFFFDFE) else body
    Column(
        modifier
            .scale(scale)
            .stickerShadow(theme.outline.copy(alpha = 0.85f), if (pressed) 2.dp else 5.dp)
            .clip(WindowShape)
            .background(body)
            .border(if (focused) 6.dp else 3.dp, if (focused) theme.accent else theme.outline, WindowShape)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
    ) {
        if (title != null) {
            Row(
                Modifier.fillMaxWidth().background(titleColor)
                    .drawBehind {
                        val w = 3.dp.toPx()
                        drawLine(theme.outline, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
                    }
                    .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title, fontFamily = DotFont, fontSize = 15.sp, color = theme.outline,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                dotColors.forEach { c ->
                    Box(
                        Modifier.padding(start = 5.dp).size(11.dp).clip(CircleShape)
                            .background(c).border(2.dp, theme.outline, CircleShape)
                    )
                }
            }
        }
        content()
    }
}

/** カフェ の ひさし：しましま（色 と うすい 色）の 下 に、なみなみ（半円）の ふち */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.awning(c: Color, r: Float) {
    val light = androidx.compose.ui.graphics.lerp(c, Color.White, 0.55f)
    val base = size.height - r
    val sw = r * 2
    var x = 0f
    var i = 0
    while (x < size.width) {
        drawRect(if (i % 2 == 0) c else light, Offset(x, 0f), androidx.compose.ui.geometry.Size(sw, base))
        drawCircle(if (i % 2 == 0) c else light, r, Offset(x + r, base))
        x += sw; i++
    }
}

/** ドット文字のボタン */
@Composable
fun RetroButton(
    text: String,
    theme: KidTheme,
    color: Color = theme.titleBars.first(),
    fontSize: Int = 20,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    if (theme.cafe) {
        // ☕ カフェ：ころん と した まるい ボタン。おす と すこし ちぢむ
        val shape = RoundedCornerShape(50)
        val shadowC = theme.outline.copy(alpha = 0.5f)
        Box(
            modifier
                .scale(if (pressed) 0.95f else 1f)
                .shadow(if (pressed) 1.dp else 4.dp, shape, ambientColor = shadowC, spotColor = shadowC)
                .clip(shape)
                .background(color)
                .border(if (focused) 4.dp else 2.dp, if (focused) theme.accent else theme.outline.copy(alpha = 0.8f), shape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 22.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) { EmojiText(text, fontSize, theme.text, KiwiFont) }
        return
    }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .offset(x = if (pressed) 3.dp else 0.dp, y = if (pressed) 3.dp else 0.dp)
            .stickerShadow(theme.outline, if (pressed) 0.dp else 3.dp, 12.dp)
            .clip(shape)
            .background(color)
            .border(if (focused) 5.dp else 3.dp, if (focused) theme.accent else theme.outline, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontFamily = DotFont, fontSize = fontSize.sp, color = theme.outline)
    }
}

/** 正方形のアイコンボタン（えもじ） */
@Composable
fun RetroIconButton(
    emoji: String,
    theme: KidTheme,
    selected: Boolean = false,
    size: Dp = 56.dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    if (theme.cafe) {
        val shape = RoundedCornerShape(18.dp)
        val shadowC = theme.outline.copy(alpha = 0.5f)
        Box(
            Modifier.padding(5.dp)
                .scale(if (selected) 0.94f else 1f)
                .shadow(if (selected) 1.dp else 4.dp, shape, ambientColor = shadowC, spotColor = shadowC)
                .size(size).clip(shape)
                .background(if (selected) theme.titleBars.first() else theme.paper)
                .border(if (focused || selected) 3.dp else 2.dp, if (focused) theme.accent else theme.outline.copy(alpha = 0.8f), shape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { EmojiIcon(emoji, size * 0.62f) }
        return
    }
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.padding(5.dp)
            .offset(x = if (selected) 3.dp else 0.dp, y = if (selected) 3.dp else 0.dp)
            .stickerShadow(theme.outline, if (selected) 0.dp else 3.dp, 14.dp)
            .size(size).clip(shape)
            .background(if (selected) theme.titleBars.first() else Color.White)
            .border(if (focused) 5.dp else 3.dp, if (focused) theme.accent else theme.outline, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = (size.value * 0.48f).sp) }
}

/**
 * 「👀 みる」の よう に あたま に えもじ が ある 文字：水彩 の 絵 が あれば 絵 ＋ 文字 に する。
 */
@Composable
fun EmojiText(text: String, fontSize: Int, color: Color, font: androidx.compose.ui.text.font.FontFamily) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val sp = text.indexOf(' ')
    val head = if (sp > 0) text.substring(0, sp) else ""
    val art = remember(head, UiStyle.cafe) { if (head.isNotEmpty() && head.codePointAt(0) >= 0x2190 && head.codePointAt(0) !in 0x3000..0x9FFF && head.codePointAt(0) !in 0xFF00..0xFFEF) RoomArt.emojiArt(c, head) else null }
    if (art == null) { Text(text, fontFamily = font, fontSize = fontSize.sp, color = color); return }
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Image(art, null, Modifier.size((fontSize * 1.45f).dp))
        Text(text.substring(sp), fontFamily = font, fontSize = fontSize.sp, color = color)
    }
}

/** 方眼紙のグラデーション背景（カフェ の とき は 水彩紙 ＋ 時間帯 の 色） */
@Composable
fun RetroBackground(theme: KidTheme, modifier: Modifier = Modifier) {
    if (theme.cafe) { CafeBackground(theme, modifier); return }
    Canvas(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))) {
        val step = 36.dp.toPx()
        val w = 1.5.dp.toPx()
        var x = step
        while (x < size.width) { drawLine(theme.grid, Offset(x, 0f), Offset(x, size.height), w); x += step }
        var y = step
        while (y < size.height) { drawLine(theme.grid, Offset(0f, y), Offset(size.width, y), w); y += step }
    }
}

/**
 * ☕ 水彩紙 の 背景：ぼんやり した 色 の にじみ と 紙 の つぶ。
 * 時計 に あわせて：あさ は あわい 朝日、ひる は 空色、ゆうがた は ゆうやけ、よる は 夜空 と ほし。
 */
@Composable
fun CafeBackground(theme: KidTheme, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().screenBg(theme))
}

private val CafeGrain = run { val r = java.util.Random(7); List(260) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.6f) } }
private val CafeStars = run { val r = java.util.Random(11); List(28) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.55f, 1f + r.nextFloat() * 2f) } }

/** 画面 の 地（カフェ の とき は 水彩紙 の 絵 ＋ 時間帯 の 色、ほか は bgBottom） */
fun Modifier.screenBg(theme: KidTheme): Modifier = if (!theme.cafe) this.background(theme.bgBottom) else composed {
    val time = app.thetahatch.kidshome.data.Ambience.time()
    val paper = roomArt(if (theme.id == "cafe_pink") "paper_pink.webp" else "paper_sora.webp")
    this.drawBehind {
        drawRect(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))
        if (paper != null) {
            // 水彩紙 の 絵（いっぱい に、はみだし は きりとる）
            val k = maxOf(size.width / paper.width, size.height / paper.height)
            val dw = (paper.width * k).toInt(); val dh = (paper.height * k).toInt()
            drawImage(paper, dstOffset = androidx.compose.ui.unit.IntOffset(((size.width - dw) / 2).toInt(), ((size.height - dh) / 2).toInt()), dstSize = androidx.compose.ui.unit.IntSize(dw, dh))
        } else {
            // 水彩 の にじみ
            val blobs = listOf(
                floatArrayOf(0.10f, 0.15f, 0.34f), floatArrayOf(0.88f, 0.10f, 0.30f), floatArrayOf(0.72f, 0.88f, 0.42f),
                floatArrayOf(0.18f, 0.82f, 0.30f), floatArrayOf(0.48f, 0.42f, 0.45f),
            )
            blobs.forEachIndexed { i, b ->
                val c = theme.titleBars[i % theme.titleBars.size]
                val center = Offset(size.width * b[0], size.height * b[1])
                val r = size.minDimension * b[2]
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.30f), c.copy(alpha = 0.10f), Color.Transparent), center, r), r, center)
            }
            // 紙 の つぶ
            val dot = theme.outline.copy(alpha = 0.05f)
            CafeGrain.forEach { g -> drawCircle(dot, g[2].dp.toPx(), Offset(size.width * g[0], size.height * g[1])) }
        }
        // 時間帯
        when (time) {
            app.thetahatch.kidshome.data.Ambience.Time.MORNING ->
                drawRect(Brush.verticalGradient(listOf(Color(0x40FFD9A8), Color(0x18FFE9C9), Color.Transparent)))
            app.thetahatch.kidshome.data.Ambience.Time.DAY ->
                drawRect(Brush.verticalGradient(listOf(Color(0x22BFE3FF), Color.Transparent)))
            app.thetahatch.kidshome.data.Ambience.Time.EVENING ->
                drawRect(Brush.verticalGradient(listOf(Color(0x4CFF9E7A), Color(0x22FFC2A8), Color(0x0AFFE0C9))))
            app.thetahatch.kidshome.data.Ambience.Time.NIGHT -> {
                drawRect(Brush.verticalGradient(listOf(Color(0x552B2F6B), Color(0x33303A6B), Color(0x1A303A6B))))
                CafeStars.forEach { st -> drawCircle(Color.White.copy(alpha = 0.7f), st[2].dp.toPx(), Offset(size.width * st[0], size.height * st[1])) }
            }
        }
    }
}

/** ゲームのXPバーのような、すすみぐあいの棒 */
@Composable
fun RetroProgress(fraction: Float, theme: KidTheme, fill: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier.height(22.dp).clip(shape).background(Color.White).border(3.dp, theme.outline, shape).padding(4.dp)
    ) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0.03f, 1f)).height(14.dp).clip(shape).background(fill))
    }
}

/** ウィンドウの中のちいさな見出し（ドット文字） */
@Composable
fun DotText(text: String, theme: KidTheme, size: Int = 18, color: Color = theme.outline, modifier: Modifier = Modifier) {
    Text(text, fontFamily = DotFont, fontSize = size.sp, color = color, modifier = modifier, lineHeight = (size * 1.3).sp)
}

@Composable
fun VSpace(h: Int) = Spacer(Modifier.height(h.dp))

@Composable
fun HSpace(w: Int) = Spacer(Modifier.width(w.dp))
