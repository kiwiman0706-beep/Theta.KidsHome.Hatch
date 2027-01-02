package app.thetahatch.kidshome.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.thetahatch.kidshome.data.BunnyTalk
import app.thetahatch.kidshome.data.Moji
import app.thetahatch.kidshome.data.Store
import kotlinx.coroutines.launch
import java.util.Locale

/** 💬 うさぎ と おはなし：うさぎ を 1 にん えらんで、こえ か もじ で おしゃべり（こたえ は こえ と テロップ） */
@Composable
fun BunnyTalkScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val profile = Store.config.currentProfile
    val theme = themeById(profile.themeId)
    val scope = rememberCoroutineScope()
    var bunny by remember { mutableStateOf(RoomArt.talkWith.value ?: RoomArt.bunny(context, profile.id, theme)) }
    LaunchedEffect(Unit) { RoomArt.talkWith.value = null }
    val lines = remember(bunny) { mutableStateListOf<BunnyTalk.Line>() }
    var busy by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var talking by remember { mutableStateOf(false) }
    val name = RoomArt.BUNNIES.firstOrNull { it.first == bunny }?.second ?: "うさぎ"

    // こえ：うさぎ ごと に すこし ちがう 高さ
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        var t: TextToSpeech? = null
        t = TextToSpeech(context.applicationContext) { if (it == TextToSpeech.SUCCESS) { t?.language = Locale.JAPANESE; tts = t } }
        onDispose { t?.stop(); t?.shutdown() }
    }
    fun say(text: String) {
        val pitch = mapOf("milk" to 1.1f, "moka" to 1.15f, "purin" to 1.3f, "soda" to 1.2f, "chocolat" to 1.45f)[bunny] ?: 1.2f
        tts?.setPitch(pitch); tts?.setSpeechRate(0.95f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "talk")
    }

    val canTalk = BunnyTalk.ready(context) && BunnyTalk.enabled(context)
    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || busy) return
        if (BunnyTalk.used(context, profile.id) >= BunnyTalk.limit(context)) {
            val m = "きょう は たくさん おはなし したね。また あした あそぼう！"
            lines += BunnyTalk.Line(true, t); lines += BunnyTalk.Line(false, m); say(m); return
        }
        lines += BunnyTalk.Line(true, t)
        input = ""; err = null; busy = true
        scope.launch {
            runCatching { BunnyTalk.reply(context, profile.id, Moji.gradeOf(profile), bunny, lines.toList()) }
                .onSuccess { r -> lines += BunnyTalk.Line(false, r); say(r); talking = true }
                .onFailure { e -> err = "つながらなかった みたい…（${e.message}）"; lines.removeAt(lines.lastIndex); input = t }
            busy = false
        }
    }

    val listen = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { send(it) }
        }
    }
    fun mic() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "$name に はなしかけてね")
        runCatching { listen.launch(i) }.onFailure { err = "この タブレット では こえ が つかえない みたい。もじ で かいてね" }
    }

    // はじめ の あいさつ
    LaunchedEffect(bunny, tts != null) {
        if (lines.isEmpty() && canTalk) {
            val hello = "こんにちは！ $name だよ。なにを おはなし しようか？"
            lines += BunnyTalk.Line(false, hello)
            if (tts != null) say(hello)
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size, busy) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.size - 1 + if (busy) 1 else 0) }

    Column(Modifier.fillMaxSize().screenBg(theme).windowInsetsPadding(WindowInsets.safeDrawing).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RetroIconButton("🏠", theme, onClick = onBack)
            DotText("💬 おはなし", theme, 26, theme.text, modifier = Modifier.padding(start = 10.dp))
            Spacer(Modifier.width(28.dp))
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RoomArt.BUNNIES.forEach { (id, n) ->
                    val img = remember(id, RoomArt.version.intValue) { RoomArt.dressed(context, id) }
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(if (id == bunny) theme.titleBars[0] else Color.White.copy(alpha = 0.7f))
                            .border(if (id == bunny) 3.dp else 1.dp, theme.outline.copy(alpha = if (id == bunny) 1f else 0.3f), RoundedCornerShape(12.dp))
                            .clickable { if (id != bunny) { tts?.stop(); bunny = id; err = null } }.padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        img?.let { Image(it, n, Modifier.size(44.dp)) }
                        DotText(n, theme, 12)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.weight(1f)) {
            // えらんだ うさぎ（はなして いる あいだ ぴょこぴょこ）
            val img = remember(bunny, RoomArt.version.intValue) { RoomArt.dressed(context, bunny) }
            val hop by rememberInfiniteTransition(label = "hop").animateFloat(0f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "h")
            Box(Modifier.width(300.dp).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                img?.let { Image(it, name, Modifier.fillMaxHeight(0.95f).offset(y = if (busy || talking) (-6 * hop).dp else 0.dp)) }
            }
            LaunchedEffect(talking) { if (talking) { kotlinx.coroutines.delay(3500); talking = false } }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                if (!canTalk) {
                    RetroWindow(theme, Modifier.fillMaxWidth().weight(1f), title = "$name", titleColor = theme.titleBars[1]) {
                        DotText(
                            if (!BunnyTalk.ready(context)) "おはなし する には、おうちのひと に「Gemini の キー」を いれて もらってね（おうちのひと メニュー）。"
                            else "いま は おはなし が おやすみ だよ。おうちのひと に きいてね。",
                            theme, 20, theme.text, modifier = Modifier.padding(16.dp),
                        )
                    }
                    return@Column
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(lines) { _, l ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (l.kid) Arrangement.End else Arrangement.Start) {
                            Box(
                                Modifier.widthIn(max = 620.dp).clip(RoundedCornerShape(18.dp))
                                    .background(if (l.kid) theme.titleBars[0] else Color.White)
                                    .border(2.dp, theme.outline.copy(alpha = if (l.kid) 0.3f else 0.6f), RoundedCornerShape(18.dp))
                                    .clickable(enabled = !l.kid) { say(l.text) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text((if (l.kid) "" else "$name：") + l.text, fontSize = if (l.kid) 20.sp else 24.sp, color = theme.text, lineHeight = if (l.kid) 28.sp else 34.sp)
                            }
                        }
                    }
                    if (busy) item { DotText("$name が かんがえて いるよ…", theme, 18, theme.text.copy(alpha = 0.6f)) }
                }
                err?.let { DotText(it, theme, 15, Color(0xFFD9475B)) }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("なにしてるの？", "なぞなぞ だして", "すきな たべもの は？", "おはなし して", "どうして？ を しりたい").forEach {
                        RetroButton(it, theme, Color.White, fontSize = 15) { send(it) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RetroButton("🎤 はなす", theme, theme.titleBars[2], fontSize = 24) { if (!busy) { tts?.stop(); mic() } }
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        input, { input = it.take(120) }, Modifier.weight(1f), singleLine = true,
                        placeholder = { Text("もじ で かいても いいよ") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }),
                    )
                    Spacer(Modifier.width(8.dp))
                    RetroButton("おくる", theme, theme.titleBars[1], fontSize = 20) { send(input) }
                }
            }
        }
    }
}

/** おうちのひと：うさぎ と おはなし の せってい と きろく */
@Composable
fun BunnyTalkSection(config: app.thetahatch.kidshome.data.AppConfig) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(BunnyTalk.enabled(context)) }
    var limit by remember { mutableStateOf(BunnyTalk.limit(context)) }
    var showFor by remember { mutableStateOf<app.thetahatch.kidshome.data.Profile?>(null) }
    Section("💬 うさぎ と おはなし（Gemini）") {
        Text(
            "えらんだ うさぎ が Gemini で こども と おしゃべり します（上 の Gemini キー を つかいます）。" +
                "こども むけ の きまり・Google の 安全フィルター・しんぱい な ことば の けんしゅつ（⚠ を つけて きろく）・ながい 数字 を ふせる・1 日 の 回数 で まもって います。" +
                "なまえ は おくりません。はなした こと は ぜんぶ この タブレット に きろく され、下 で 見られます。",
            fontSize = 13.sp, color = Color.Gray,
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            Text("つかう", modifier = Modifier.weight(1f))
            androidx.compose.material3.Switch(on, { on = it; BunnyTalk.setEnabled(context, it) })
        }
        Text("1 日 に おはなし できる 回数（ひとり）", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        FlowRow8 {
            listOf(10, 20, 30, 50, 100).forEach { n ->
                androidx.compose.material3.FilterChip(selected = limit == n, onClick = { limit = n; BunnyTalk.setLimit(context, n) }, label = { Text("$n 回") })
            }
        }
        config.profiles.forEach { p ->
            val logs = remember(p.id, showFor) { BunnyTalk.logs(context, p.id) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                val worry = logs.count { it.worry }
                Text("${themeById(p.themeId).mascot} ${p.name}：きょう ${BunnyTalk.used(context, p.id)} 回" + if (worry > 0) "　⚠ しんぱい な ことば $worry 件" else "", modifier = Modifier.weight(1f), color = if (worry > 0) Color(0xFFC0392B) else Color.Unspecified)
                androidx.compose.material3.OutlinedButton(enabled = logs.isNotEmpty(), onClick = { showFor = p }) { Text("きろく を 見る") }
            }
        }
    }
    showFor?.let { p ->
        val logs = remember(p.id) { BunnyTalk.logs(context, p.id) }
        val fmt = remember { java.text.SimpleDateFormat("M/d H:mm", Locale.JAPAN) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFor = null },
            title = { Text("${p.name} の おはなし（さいきん ${logs.size} 件）") },
            text = {
                LazyColumn(Modifier.height(420.dp)) {
                    itemsIndexed(logs.reversed()) { _, l ->
                        val bn = RoomArt.BUNNIES.firstOrNull { it.first == l.bunny }?.second ?: l.bunny
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text("${fmt.format(java.util.Date(l.time))}　" + if (l.worry) "⚠ しんぱい" else "", fontSize = 11.sp, color = if (l.worry) Color(0xFFC0392B) else Color.Gray)
                            Text("🧒 ${l.kid}", fontSize = 14.sp)
                            Text("🐰 $bn：${l.reply}", fontSize = 14.sp, color = Color(0xFF555566))
                        }
                    }
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showFor = null }) { Text("とじる") } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { BunnyTalk.clearLogs(context, p.id); showFor = null }) { Text("きろく を けす") } },
        )
    }
}
