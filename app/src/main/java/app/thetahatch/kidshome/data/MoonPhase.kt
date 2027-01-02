package app.thetahatch.kidshome.data

import kotlin.math.cos
import kotlin.math.sqrt

/** 🌙 その 日 の つき の かたち（月齢）。2000/1/6 18:14 UTC の 新月 から かぞえる */
object MoonPhase {
    const val SYNODIC = 29.530588853
    private const val NEW_MOON_2000 = 947182440000L

    /** 月齢（0〜29.5 日） */
    fun age(ms: Long): Double {
        val d = (ms - NEW_MOON_2000) / 86_400_000.0
        return ((d % SYNODIC) + SYNODIC) % SYNODIC
    }

    /** ひかって いる わりあい（0 = しんげつ、1 = まんげつ） */
    fun lit(ms: Long): Double = (1 - cos(2 * Math.PI * age(ms) / SYNODIC)) / 2

    fun name(ms: Long): String = when (age(ms)) {
        in 0.0..1.5 -> "しんげつ"
        in 1.5..5.5 -> "みかづき"
        in 5.5..9.0 -> "じょうげん の つき"
        in 9.0..13.5 -> "じゅうさんや の つき"
        in 13.5..16.0 -> "まんげつ"
        in 16.0..20.5 -> "ねまちづき"
        in 20.5..24.5 -> "かげん の つき"
        in 24.5..28.3 -> "ありあけ の つき"
        else -> "しんげつ"
    }

    /**
     * ひかって いる ところ の りんかく（中心 0,0・はんけい 1。x は 右 が +、y は 下 が +）。
     * 日本 から 見る と、ふくらむ とき は 右 が ひかり、かける とき は 左 が ひかる。
     */
    fun outline(ms: Long, n: Int = 48): List<Pair<Float, Float>> {
        val ph = age(ms) / SYNODIC
        val k = cos(2 * Math.PI * ph)
        val waxing = ph < 0.5
        val right = ArrayList<Pair<Float, Float>>(); val left = ArrayList<Pair<Float, Float>>()
        for (i in 0..n) {
            val y = -1 + 2.0 * i / n
            val s = sqrt((1 - y * y).coerceAtLeast(0.0))
            if (waxing) { right += (s).toFloat() to y.toFloat(); left += (k * s).toFloat() to y.toFloat() }
            else { right += (-k * s).toFloat() to y.toFloat(); left += (-s).toFloat() to y.toFloat() }
        }
        return right + left.reversed()
    }
}
