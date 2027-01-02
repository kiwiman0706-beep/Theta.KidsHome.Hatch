package app.thetahatch.kidshome.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * 🐰 うさぎ の こえ（Gemini の こえ）。つながらない とき は タブレット の こえ に もどす（よぶ がわ で）。
 * こえ は 24kHz・16bit・モノラル の PCM。おなじ ことば は キャッシュ から すぐ だす。
 */
object BunnyVoice {
    /** えらべる こえ（Gemini の こえ の なまえ → おうちのひと むけ の せつめい） */
    val VOICES = listOf(
        "Leda" to "わかい・かわいい", "Laomedeia" to "げんき", "Zephyr" to "あかるい", "Achernar" to "やわらか",
        "Sulafat" to "あたたか", "Aoede" to "かろやか", "Autonoe" to "はきはき", "Vindemiatrix" to "おだやか",
    )
    private val DEFAULT = mapOf("milk" to "Achernar", "moka" to "Sulafat", "purin" to "Laomedeia", "soda" to "Zephyr", "chocolat" to "Leda")
    /** うさぎ ごと の はなしかた（こえ に つける しじ） */
    private val STYLE = mapOf(
        "milk" to "やさしい おねえさん の ような、おちついた かわいい 女の子 の こえ で、ゆっくり ていねい に",
        "moka" to "おっとり した かわいい 女の子 の こえ で、のんびり にこにこ",
        "purin" to "げんき いっぱい の かわいい 女の子 の こえ で、わくわく はずむ ように",
        "soda" to "あかるい かわいい 女の子 の こえ で、たのしそう に",
        "chocolat" to "ちいさな すえっこ の かわいい 女の子 の こえ で、すこし あまえた ように",
    )

    private fun prefs(c: Context) = c.getSharedPreferences("bunnyvoice", Context.MODE_PRIVATE)
    /** true = Gemini の こえ、false = タブレット の こえ */
    fun useAi(c: Context) = prefs(c).getBoolean("ai", true)
    fun setUseAi(c: Context, on: Boolean) = prefs(c).edit().putBoolean("ai", on).apply()
    fun voice(c: Context, bunny: String) = prefs(c).getString("voice:$bunny", null) ?: DEFAULT[bunny] ?: "Leda"
    fun setVoice(c: Context, bunny: String, v: String) = prefs(c).edit().putString("voice:$bunny", v).apply()
    /** こえ で ずっと おはなし（こたえ の あと に じどう で きく） */
    fun handsFree(c: Context) = prefs(c).getBoolean("handsfree", true)
    fun setHandsFree(c: Context, on: Boolean) = prefs(c).edit().putBoolean("handsfree", on).apply()

    private fun cacheFile(c: Context, key: String): File {
        val h = MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(c.cacheDir, "bunnyvoice/$h.pcm").apply { parentFile?.mkdirs() }
    }

    /** ことば → PCM（しっぱい は 例外） */
    suspend fun synth(c: Context, bunny: String, text: String, voiceName: String = voice(c, bunny)): ByteArray = withContext(Dispatchers.IO) {
        val style = STYLE[bunny] ?: STYLE["purin"]!!
        val f = cacheFile(c, "$voiceName|$style|$text")
        if (f.exists() && f.length() > 0) return@withContext f.readBytes()
        val key = Gemini.apiKey(c).ifBlank { throw IOException("Gemini の キー が ありません") }
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "${style} はなして：$text")))))
            .put("generationConfig", JSONObject()
                .put("responseModalities", JSONArray().put("AUDIO"))
                .put("speechConfig", JSONObject().put("voiceConfig", JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voiceName)))))
        var last: Exception? = null
        for (m in listOf("gemini-2.5-flash-preview-tts", "gemini-2.5-pro-preview-tts")) {
            try {
                val h = URL("https://generativelanguage.googleapis.com/v1beta/models/$m:generateContent").openConnection() as HttpURLConnection
                h.connectTimeout = 10_000; h.readTimeout = 30_000; h.requestMethod = "POST"; h.doOutput = true
                h.setRequestProperty("Content-Type", "application/json"); h.setRequestProperty("x-goog-api-key", key)
                h.outputStream.use { it.write(body.toString().toByteArray()) }
                if (h.responseCode / 100 != 2) throw IOException("TTS ${h.responseCode}")
                val json = JSONObject(h.inputStream.bufferedReader().use { it.readText() })
                val data = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getJSONObject("inlineData").getString("data")
                val pcm = Base64.decode(data, Base64.DEFAULT)
                if (pcm.size < 2000) throw IOException("TTS が みじかすぎ")
                runCatching { f.writeBytes(pcm) }
                trimCache(c)
                return@withContext pcm
            } catch (e: Exception) { last = e }
        }
        throw last ?: IOException("TTS")
    }

    private fun trimCache(c: Context) = runCatching {
        val files = File(c.cacheDir, "bunnyvoice").listFiles()?.sortedBy { it.lastModified() } ?: return@runCatching
        if (files.size > 120) files.take(files.size - 120).forEach { it.delete() }
    }

    @Volatile private var track: AudioTrack? = null

    /** PCM を ならす（おわる まで まつ。とちゅう で stop() すると すぐ おわる） */
    suspend fun play(pcm: ByteArray) = withContext(Dispatchers.IO) {
        stop()
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(24000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size).setTransferMode(AudioTrack.MODE_STATIC).build()
        track = t
        try {
            t.write(pcm, 0, pcm.size)
            t.play()
            val frames = pcm.size / 2
            while (isActive && track === t && t.playState == AudioTrack.PLAYSTATE_PLAYING && t.playbackHeadPosition < frames) delay(50)
        } finally {
            runCatching { t.stop() }; runCatching { t.release() }
            if (track === t) track = null
        }
    }

    fun stop() { track?.let { runCatching { it.pause(); it.flush() } }; track = null }
}
