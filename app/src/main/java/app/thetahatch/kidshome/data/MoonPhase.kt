package app.thetahatch.kidshome.data

import kotlin.math.cos
import kotlin.math.sqrt

/** 🌙 その 日 の つき の かたち（月齢）。2000/1/6 18:14 UTC の 新月 から かぞえる */
object MoonPhase {
    const val SYNODIC = 29.530588853

    /** 月齢（0〜29.5 日） */
    fun age(ms: Long): Double = Almanac.moonAge(ms)

    /** ひかって いる わりあい（0 = しんげつ、1 = まんげつ） */
    fun lit(ms: Long): Double = (1 - cos(2 * Math.PI * age(ms) / SYNODIC)) / 2

    /** なまえ は こよみ（Almanac）と おなじ もの を つかう（けいじばん と まど で くいちがわない） */
    fun name(ms: Long): String = Almanac.moon(ms).name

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
