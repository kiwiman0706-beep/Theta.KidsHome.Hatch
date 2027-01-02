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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.isActive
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

    // こえ：Gemini の かわいい こえ（うさぎ ごと に ちがう）。だめ な とき は タブレット の こえ
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var afterSpeak by remember { mutableStateOf<(() -> Unit)?>(null) }
    DisposableEffect(Unit) {
        var t: TextToSpeech? = null
        t = TextToSpeech(context.applicationContext) {
            if (it == TextToSpeech.SUCCESS) {
                t?.language = Locale.JAPANESE
                t?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { main.post { afterSpeak?.invoke() } }
                    @Deprecated("") override fun onError(id: String?) { main.post { afterSpeak?.invoke() } }
                })
                tts = t
            }
        }
        onDispose { t?.stop(); t?.shutdown(); app.thetahatch.kidshome.data.BunnyVoice.stop() }
    }
    var speaking by remember { mutableStateOf(false) }
    var speakJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun stopVoice() { speakJob?.cancel(); app.thetahatch.kidshome.data.BunnyVoice.stop(); tts?.stop(); speaking = false }
    /** はなす。おわったら then（ずっと おはなし なら つぎ を きく） */
    fun say(text: String, then: (() -> Unit)? = null) {
        stopVoice()
        speaking = true
        val done = { speaking = false; then?.invoke(); Unit }
        val who = bunny
        fun device() {
            val pitch = mapOf("milk" to 1.1f, "moka" to 1.15f, "purin" to 1.3f, "soda" to 1.2f, "chocolat" to 1.45f)[who] ?: 1.2f
            val t = tts
            if (t == null) { done(); return }
            afterSpeak = { afterSpeak = null; done() }
            t.setPitch(pitch); t.setSpeechRate(0.95f)
            t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "talk")
        }
        if (!app.thetahatch.kidshome.data.BunnyVoice.useAi(context)) { device(); return }
        speakJob = scope.launch {
            val pcm = runCatching { app.thetahatch.kidshome.data.BunnyVoice.synth(context, who, text) }.getOrNull()
            if (!isActive) return@launch
            if (pcm == null) { device(); return@launch }
            runCatching { app.thetahatch.kidshome.data.BunnyVoice.play(pcm) }
            if (isActive) done()
        }
    }

    val canTalk = BunnyTalk.ready(context) && BunnyTalk.enabled(context)
    // 🎤 ずっと おはなし：こたえ を いいおわったら じどう で きく（ボタン を まいかい おさなくて いい）
    var handsFree by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf("") }
    var misses by remember { mutableStateOf(0) }
    var sendRef by remember { mutableStateOf<(String) -> Unit>({}) }
    val recognizer = remember {
        if (android.speech.SpeechRecognizer.isRecognitionAvailable(context)) android.speech.SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(recognizer) { onDispose { runCatching { recognizer?.destroy() } } }
    fun listenNow() {
        val r = recognizer ?: return
        if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        heard = ""; listening = true
        r.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(p: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(t: Int, p: android.os.Bundle?) {}
            override fun onPartialResults(p: android.os.Bundle?) {
                p?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { heard = it }
            }
            override fun onResults(p: android.os.Bundle?) {
                listening = false
                val text = p?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                heard = ""
                if (text.isNotBlank()) { misses = 0; sendRef(text) } else onError(android.speech.SpeechRecognizer.ERROR_NO_MATCH)
            }
            override fun onError(e: Int) {
                listening = false; heard = ""
                if (!handsFree) return
                val quiet = e == android.speech.SpeechRecognizer.ERROR_NO_MATCH || e == android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                misses++
                // しずか な とき は 2 かい まで きき なおす。それ より おおい と やすむ
                if (quiet && misses < 3) main.postDelayed({ if (handsFree && !speaking) listenNow() }, 300)
                else { handsFree = false; misses = 0 }
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        runCatching { r.startListening(i) }.onFailure { listening = false }
    }
    fun stopListening() { runCatching { recognizer?.cancel() }; listening = false; heard = "" }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { handsFree = true; app.thetahatch.kidshome.data.BunnyVoice.setHandsFree(context, true); misses = 0; listenNow() }
    }
    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || busy) return
        if (BunnyTalk.used(context, profile.id) >= BunnyTalk.limit(context)) {
            val m = "きょう は たくさん おはなし したね。また あした あそぼう！"
            handsFree = false
            lines += BunnyTalk.Line(true, t); lines += BunnyTalk.Line(false, m); say(m); return
        }
        stopListening()
        lines += BunnyTalk.Line(true, t)
        input = ""; err = null; busy = true
        scope.launch {
            runCatching { BunnyTalk.reply(context, profile.id, Moji.gradeOf(profile), bunny, lines.toList()) }
                .onSuccess { r -> lines += BunnyTalk.Line(false, r); say(r) { if (handsFree) listenNow() }; talking = true }
                .onFailure { e -> err = "つながらなかった みたい…（${e.message}）"; lines.removeAt(lines.lastIndex); input = t }
            busy = false
        }
    }

    val listen = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { send(it) }
        }
    }
    fun micOld() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "$name に はなしかけてね")
        runCatching { listen.launch(i) }.onFailure { err = "この タブレット では こえ が つかえない みたい。もじ で かいてね" }
    }

    /** 🎤：ずっと おはなし を はじめる／やめる（マイク の きょか が ない・つかえない とき は いつも の 1 かい だけ） */
    fun mic() {
        if (handsFree) { handsFree = false; stopListening(); return }
        stopVoice()
        if (recognizer == null) { micOld(); return }
        if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            runCatching { askMic.launch(android.Manifest.permission.RECORD_AUDIO) }.onFailure { micOld() }
            return
        }
        handsFree = true; misses = 0; listenNow()
    }
    sendRef = { send(it) }

    // はじめ の あいさつ
    LaunchedEffect(bunny) {
        if (lines.isEmpty() && canTalk) {
            val hello = "こんにちは！ $name だよ。なにを おはなし しようか？"
            lines += BunnyTalk.Line(false, hello)
            // まえ に ずっと おはなし を つかって いたら、あいさつ の あと すぐ きく
            val auto = app.thetahatch.kidshome.data.BunnyVoice.handsFree(context) && recognizer != null &&
                context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (auto) handsFree = true
            say(hello) { if (handsFree) listenNow() }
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
                            .clickable { if (id != bunny) { stopVoice(); stopListening(); bunny = id; err = null } }.padding(horizontal = 8.dp, vertical = 2.dp),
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
                img?.let { Image(it, name, Modifier.fillMaxHeight(0.95f).offset(y = if (busy || speaking) (-6 * hop).dp else 0.dp)) }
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
                                    .clickable(enabled = !l.kid) { stopListening(); say(l.text) { if (handsFree) listenNow() } }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text((if (l.kid) "" else "$name：") + l.text, fontSize = if (l.kid) 20.sp else 24.sp, color = theme.text, lineHeight = if (l.kid) 28.sp else 34.sp)
                            }
                        }
                    }
                    if (busy) item { DotText("$name が かんがえて いるよ…", theme, 18, theme.text.copy(alpha = 0.6f)) }
                }
                err?.let { DotText(it, theme, 15, Color(0xFFD9475B)) }
                // 👂 いま きいて いる（はなした ことば が でる）
                if (handsFree) {
                    val pulse by rememberInfiniteTransition(label = "ear").animateFloat(0.4f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p")
                    DotText(
                        when { listening -> "👂 きいてるよ… " + heard; busy -> "💭 かんがえちゅう"; speaking -> "🐰 $name が はなしてるよ"; else -> "🎤 じゅんび ちゅう" },
                        theme, 20, theme.text.copy(alpha = if (listening) pulse else 0.7f), modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("なにしてるの？", "なぞなぞ だして", "すきな たべもの は？", "おはなし して", "どうして？ を しりたい").forEach {
                        RetroButton(it, theme, Color.White, fontSize = 15) { send(it) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RetroButton(if (handsFree) "⏹ おわり" else "🎤 はなす", theme, if (handsFree) Color(0xFFFFD6DC) else theme.titleBars[2], fontSize = 24) { if (!busy) mic() }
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
        // 🔊 こえ
        var ai by remember { mutableStateOf(app.thetahatch.kidshome.data.BunnyVoice.useAi(context)) }
        var vv by remember { mutableIntStateOf(0) }
        var trying by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()
        Text("🔊 うさぎ の こえ", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        Text(
            "「Gemini の こえ」は しぜん で かわいい こえ です（こたえ が でて から 3〜5 びょう ほど かかります。おなじ キー を つかいます）。" +
                "つながらない とき は タブレット の こえ に なります。",
            fontSize = 12.sp, color = Color.Gray,
        )
        FlowRow8 {
            androidx.compose.material3.FilterChip(selected = ai, onClick = { ai = true; app.thetahatch.kidshome.data.BunnyVoice.setUseAi(context, true) }, label = { Text("✨ Gemini の こえ") })
            androidx.compose.material3.FilterChip(selected = !ai, onClick = { ai = false; app.thetahatch.kidshome.data.BunnyVoice.setUseAi(context, false) }, label = { Text("📱 タブレット の こえ") })
        }
        if (ai) RoomArt.BUNNIES.forEach { (id, n) ->
            key(vv) {
                val cur = app.thetahatch.kidshome.data.BunnyVoice.voice(context, id)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text(n, modifier = Modifier.width(72.dp), fontSize = 15.sp)
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        app.thetahatch.kidshome.data.BunnyVoice.VOICES.forEach { (v, label) ->
                            androidx.compose.material3.FilterChip(selected = cur == v, onClick = { app.thetahatch.kidshome.data.BunnyVoice.setVoice(context, id, v); vv++ }, label = { Text(label, fontSize = 13.sp) })
                        }
                    }
                    androidx.compose.material3.TextButton(enabled = trying == null, onClick = {
                        trying = id
                        scope.launch {
                            runCatching {
                                val pcm = app.thetahatch.kidshome.data.BunnyVoice.synth(context, id, "こんにちは！ $n だよ。いっしょに おはなし しようね。")
                                app.thetahatch.kidshome.data.BunnyVoice.play(pcm)
                            }.onFailure { android.widget.Toast.makeText(context, "こえ が つくれませんでした（${it.message}）", android.widget.Toast.LENGTH_SHORT).show() }
                            trying = null
                        }
                    }) { Text(if (trying == id) "…" else "▶ きく") }
                }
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
