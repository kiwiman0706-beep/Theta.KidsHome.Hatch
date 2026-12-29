package app.thetahatch.kidshome.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.thetahatch.kidshome.data.Moji
import app.thetahatch.kidshome.data.MojiSet
import app.thetahatch.kidshome.data.MojiStroke
import app.thetahatch.kidshome.data.Store

/**
 * もじ れんしゅう：マスに ペン（ゆびでも）で書く。書いた字は 1 字ずつ保存され、
 * いつのまにか その子の「手書きフォントの素材」が集まる（おうちのひと メニューから書き出し）。
 * 学年が上がると、その学年の漢字が ふえる。
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun MojiScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val profile = Store.config.currentProfile
    val theme = themeById(profile.themeId)
    val sets = remember(profile.id, profile.grade, profile.gradeYear) { Moji.sets(context, profile) }
    var set by remember { mutableStateOf(sets.first()) }
    val chars = remember(set) { set.chars.codePoints().toArray().map { String(Character.toChars(it)) } }
    var written by remember { mutableStateOf(Moji.written(context, profile.id)) }
    var index by remember(set) { mutableIntStateOf(chars.indexOfFirst { it !in written }.coerceAtLeast(0)) }
    val ch = chars.getOrElse(index) { chars.first() }
    val strokes = remember(ch) { mutableStateListOf<MojiStroke>().apply { written[ch]?.let { addAll(it) } } }
    var penMode by remember { mutableStateOf(context.getSharedPreferences("drawing", 0).getBoolean("pen", false)) }
    var cheer by remember { mutableStateOf<String?>(null) }
    val padPrefs = remember { context.getSharedPreferences("moji", 0) }
    var padScale by remember { mutableStateOf(padPrefs.getFloat("padScale", 1f)) }

    val speak = rememberSpeaker()
    var miss by remember { mutableStateOf(false) }

    fun save() {
        if (strokes.isEmpty()) return
        // おてほん と くらべる（かくすう・かきじゅん・むき・かたち）。ちがったら かきなおし（ほぞん も コイン も なし）
        app.thetahatch.kidshome.data.KanjiInfo.load(context)
        val ref = app.thetahatch.kidshome.data.KanjiInfo.get(app.thetahatch.kidshome.data.MojiCheck.refChar(ch))?.paths.orEmpty()
        val res = app.thetahatch.kidshome.data.MojiCheck.check(strokes.toList(), ref, padPrefs.getInt("strict", 1))
        app.thetahatch.kidshome.data.MojiCheck.message(res)?.let { m ->
            miss = true
            cheer = "🙅 $m。もう いちど かこう"
            speak(m)
            return
        }
        miss = false
        Moji.save(context, profile.id, ch, strokes.toList())
        written = written + (ch to strokes.toList())
        val done = chars.count { it in written }
        val got = app.thetahatch.kidshome.data.Points.earn(1, "もじ「$ch」", Moji.coinKey(context, profile.id, "moji:$ch")) +
            if (done == chars.size) app.thetahatch.kidshome.data.Points.earn(10, "${set.title} ぜんぶ", Moji.coinKey(context, profile.id, "mojiset:${set.title}")) else 0
        cheer = when {
            done == chars.size -> "🏅 ${set.title} ぜんぶ かけた！" + if (got > 0) "　🪙 +$got" else ""
            got > 0 -> listOf("じょうず！", "すてき！", "いいね！", "かっこいい！").random() + "　🪙 +$got"
            else -> listOf("じょうず！", "すてき！", "いいね！", "かっこいい！").random()
        }
        // つぎの まだ書いていない字へ
        val next = (1..chars.size).map { (index + it) % chars.size }.firstOrNull { chars[it] !in written }
        if (next != null) index = next
    }

    Column(Modifier.fillMaxSize().screenBg(theme).windowInsetsPadding(WindowInsets.safeDrawing).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RetroIconButton("🏠", theme, onClick = onBack)
            DotText("もじ れんしゅう", theme, 28, theme.text, modifier = Modifier.padding(start = 10.dp))
            Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                sets.forEach { s ->
                    val n = s.chars.codePoints().toArray().count { String(Character.toChars(it)) in written }
                    val total = s.chars.codePointCount(0, s.chars.length)
                    val label = if (s.grade > 0) "${s.grade}ねん $n/$total" else "${s.emoji} ${s.title} $n"
                    val later = s.grade > Moji.gradeOf(profile)
                    RetroButton(
                        label, theme, if (s == set) theme.titleBars[0] else if (later) Color(0xFFEFEFEF) else Color.White, fontSize = 15,
                        modifier = Modifier.padding(end = 6.dp),
                    ) { set = s }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.weight(1f)) {
            // 字の いちらん（書いた字は その子の字で）
            RetroWindow(
                theme, Modifier.width(330.dp).fillMaxHeight().padding(end = 6.dp, bottom = 6.dp),
                title = "${set.title}　${chars.count { it in written }} / ${chars.size}", titleColor = theme.titleBars[1],
            ) {
                LazyVerticalGrid(GridCells.Adaptive(50.dp), Modifier.padding(6.dp)) {
                    items(chars.size) { i ->
                        val c = chars[i]
                        val w = written[c]
                        Box(
                            Modifier.padding(2.dp).aspectRatio(1f).clip(RoundedCornerShape(6.dp))
                                .background(if (i == index) theme.titleBars[0] else if (w != null) Color.White else Color(0xFFF4F0F2))
                                .border(if (i == index) 3.dp else 1.dp, theme.outline.copy(alpha = if (i == index) 1f else 0.3f), RoundedCornerShape(6.dp))
                                .clickable { index = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (w != null) Canvas(Modifier.fillMaxSize()) { drawIntoCanvas { Moji.drawPencil(it.nativeCanvas, w, 0f, 0f, size.width) } }
                            else Text(c, fontSize = 22.sp, color = theme.outline.copy(alpha = 0.45f))
                        }
                    }
                }
            }
            Spacer(Modifier.width(16.dp))
            // かく ところ
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                // おてほん（書き順）・よみ・ことば・いみ（なぞらず よこ に）
                KanjiSide(theme, ch)
                Box(
                    Modifier.fillMaxHeight(padScale).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color.White)
                        .border(4.dp, theme.outline, RoundedCornerShape(16.dp)),
                ) {
                    val grid = theme.outline.copy(alpha = 0.25f).toArgb()
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { MojiPadView(it) },
                        update = { v ->
                            v.penOnly = penMode
                            v.gridColor = grid
                            v.strokes = strokes.toList()
                            v.onStroke = { st -> if (miss) { strokes.clear(); miss = false }; strokes += st; cheer = null }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RetroIconButton("⬅️", theme) { index = (index - 1 + chars.size) % chars.size }
                    RetroIconButton("↩️", theme) { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }
                    RetroIconButton("🗑️", theme) { strokes.clear() }
                    RetroIconButton("🖊️", theme, penMode) {
                        penMode = !penMode
                        context.getSharedPreferences("drawing", 0).edit().putBoolean("pen", penMode).apply()
                    }
                    // 書く ところ の 大きさ（おぼえる）
                    RetroIconButton("🔍➖", theme) { padScale = (padScale - 0.1f).coerceAtLeast(0.4f); padPrefs.edit().putFloat("padScale", padScale).apply() }
                    RetroIconButton("🔍➕", theme) { padScale = (padScale + 0.1f).coerceAtMost(1f); padPrefs.edit().putFloat("padScale", padScale).apply() }
                    RetroButton("⭐ できた！", theme, theme.titleBars[2], fontSize = 22) { save() }
                    RetroIconButton("➡️", theme) { index = (index + 1) % chars.size }
                }
                cheer?.let { DotText(if (miss) it else "${theme.mascot} $it", theme, 22, if (miss) Color(0xFFD9475B) else theme.text, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
    }
}

/** おうちのひと：学年（4 月に 自動で 1 つ上がる） */
@Composable
fun GradeEditor(profile: app.thetahatch.kidshome.data.Profile) {
    val g = Moji.gradeOf(profile)
    Text("がくねん（もじ れんしゅう は 1〜6 ねんせい の 漢字 を ぜんぶ えらべます。この学年 より 上 は「これから」と 出ます。4 月に 自動で 1 つ上がります）", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(top = 12.dp))
    FlowRow8 {
        (0..6).forEach { n ->
            androidx.compose.material3.FilterChip(
                selected = g == n,
                onClick = { Store.updateProfile(profile.id) { it.copy(grade = n, gradeYear = Moji.schoolYear()) } },
                label = { Text(if (n == 0) "小学校まえ" else "${n}年生") },
            )
        }
    }
}

/** おうちのひと：書いた字を フォントの素材として書き出す */
@Composable
fun MojiExportSection(config: app.thetahatch.kidshome.data.AppConfig) {
    val context = LocalContext.current
    Section("✍️ 手書きフォントの素材（もじ れんしゅう）") {
        Text(
            "「もじ れんしゅう」で書いた字が 1 字ずつ保存されています。おれん字 の用紙と同じ形の PDF（そのまま取り込める想定）か、" +
                "画像（PNG）・SVG・ぬりつぶし の りんかく（フォント 用）・線のデータ（JSON）の ZIP で書き出せます。",
            fontSize = 14.sp,
        )
        val prefs = remember { context.getSharedPreferences("moji", 0) }
        var strict by remember { mutableIntStateOf(prefs.getInt("strict", 1)) }
        Text(
            "「できた！」の とき、おてほん（書き順）と くらべます：かくすう・かきじゅん・線 の むき・かたち。ちがう と ほぞん せず、コイン も なしで「もう いちど」。",
            fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(top = 8.dp),
        )
        FlowRow8 {
            listOf("やさしい", "ふつう", "きびしい").forEachIndexed { i, l ->
                androidx.compose.material3.FilterChip(selected = strict == i, onClick = { strict = i; prefs.edit().putInt("strict", i).apply() }, label = { Text("チェック：$l") })
            }
        }
        var resetFor by remember { mutableStateOf<app.thetahatch.kidshome.data.Profile?>(null) }
        var ver by remember { mutableIntStateOf(0) }
        resetFor?.let { p ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { resetFor = null },
                title = { Text("${p.name} の 字 を ぜんぶ かきなおし？") },
                text = { Text("いままで 書いた 字 は しまって（けさず に べつ の ところ へ）、あいうえお から また 書けるように します。もらった コイン は そのまま。書きなおし た 字 にも また コイン が つきます（1 日 の 上限 は いつも どおり）。") },
                confirmButton = { androidx.compose.material3.TextButton(onClick = {
                    val n = Moji.resetAll(context, p.id); resetFor = null; ver++
                    android.widget.Toast.makeText(context, "${n}字 を しまいました", android.widget.Toast.LENGTH_SHORT).show()
                }) { Text("かきなおし に する") } },
                dismissButton = { androidx.compose.material3.TextButton(onClick = { resetFor = null }) { Text("やめる") } },
            )
        }
        config.profiles.forEach { p ->
            val n = remember(p.id, ver) { Moji.writtenChars(context, p.id).size }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Text("${themeById(p.themeId).mascot} ${p.name}：${n}字", modifier = Modifier.weight(1f))
                androidx.compose.material3.OutlinedButton(enabled = n > 0, onClick = { shareExport(context, p, pdf = true) }) { Text("おれん字 PDF") }
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.OutlinedButton(enabled = n > 0, onClick = { shareExport(context, p, pdf = false) }) { Text("ZIP") }
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.OutlinedButton(enabled = n > 0, onClick = { resetFor = p }) { Text("ぜんぶ かきなおし") }
            }
        }
    }
}

private fun shareExport(context: android.content.Context, p: app.thetahatch.kidshome.data.Profile, pdf: Boolean) {
    runCatching {
        val dir = java.io.File(context.cacheDir, "export").apply { mkdirs() }
        val file = java.io.File(dir, "${p.name}_てがき.${if (pdf) "pdf" else "zip"}")
        if (pdf) Moji.exportOrenji(context, p.id, file) else Moji.exportZip(context, p.id, p.name, file)
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = android.content.Intent(android.content.Intent.ACTION_SEND)
            .setType(if (pdf) "application/pdf" else "application/zip")
            .putExtra(android.content.Intent.EXTRA_STREAM, uri)
            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(android.content.Intent.createChooser(send, "書き出す").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { android.widget.Toast.makeText(context, "書き出せませんでした（${it.message}）", android.widget.Toast.LENGTH_LONG).show() }
}
