package app.thetahatch.kidshome.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar

/**
 * 時計 から きめる「いま の ふんいき」：季節（はる・なつ・あき・ふゆ）と 時間帯（あさ・ひる・ゆうがた・よる）。
 * 背景 の 色 や 舞う もの、マスコット の あいさつ に つかう。now は 1 分 ごと に MainActivity が 進める。
 */
object Ambience {
    enum class Season(val label: String, val falling: List<String>, val deco: List<String>) {
        SPRING("はる", listOf("🌸", "🌸", "🌷", "🦋"), listOf("🌸", "🍓", "🌷", "🐝", "🦋")),
        SUMMER("なつ", listOf("🫧", "✨", "🌻", "🫧"), listOf("🍉", "🌻", "🐚", "🍧", "🫧")),
        AUTUMN("あき", listOf("🍁", "🍂", "🍁", "🌰"), listOf("🍁", "🍂", "🌰", "🍄", "🍠")),
        WINTER("ふゆ", listOf("❄️", "❄️", "⛄", "✨"), listOf("❄️", "☕", "🧣", "🍪", "⛄")),
    }

    enum class Time(val label: String) { MORNING("あさ"), DAY("ひる"), EVENING("ゆうがた"), NIGHT("よる") }

    /** いま の 時刻（1 分 ごと に かわる。読む と 画面 も かわる） */
    var now by mutableLongStateOf(System.currentTimeMillis())

    fun tick() { now = System.currentTimeMillis() }

    private fun cal(t: Long) = Calendar.getInstance().apply { timeInMillis = t }

    fun season(t: Long = now): Season = when (cal(t).get(Calendar.MONTH) + 1) {
        3, 4, 5 -> Season.SPRING
        6, 7, 8 -> Season.SUMMER
        9, 10, 11 -> Season.AUTUMN
        else -> Season.WINTER
    }

    fun time(t: Long = now): Time = when (cal(t).get(Calendar.HOUR_OF_DAY)) {
        in 5..9 -> Time.MORNING
        in 10..15 -> Time.DAY
        in 16..18 -> Time.EVENING
        else -> Time.NIGHT
    }

    /** マスコット の あいさつ（時間帯・季節） */
    fun greetings(t: Long = now): List<String> = when (time(t)) {
        Time.MORNING -> listOf("おはよう！", "あさごはん たべた？", "きょうも いい 日 に なるね")
        Time.DAY -> listOf("こんにちは！", "おやつ の じかん かな？")
        Time.EVENING -> listOf("ゆうやけ きれいだね", "もうすぐ ばんごはん かな")
        Time.NIGHT -> listOf("こんばんは", "おほしさま でてるかな", "そろそろ ねむねむ…")
    } + when (season(t)) {
        Season.SPRING -> listOf("さくら が さいたね", "はる だね〜")
        Season.SUMMER -> listOf("あつい ね！ おみず のもうね", "なつやすみ たのしいね")
        Season.AUTUMN -> listOf("おちば が きれい", "あき の おいしい もの なに？")
        Season.WINTER -> listOf("さむい ね、あったかく してね", "ゆき ふるかな？")
    }
}
