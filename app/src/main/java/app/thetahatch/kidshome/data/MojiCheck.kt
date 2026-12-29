package app.thetahatch.kidshome.data

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * もじ れんしゅう：書いた 字 が おてほん（KanjiVG の 書き順）と あって いるか しらべる。
 * かくすう → 1 かく ずつ「かたち・むき・じゅんばん」→ ぜんたい の にかた。
 * ここ は Android に よらない（テスト で たしかめる）。
 */
object MojiCheck {
    sealed class Result {
        object Ok : Result()
        /** おてほん が ない 字（？！ など）：しらべない */
        object NoData : Result()
        data class Count(val want: Int, val got: Int) : Result()
        /** stroke：何 かく め（1〜） */
        data class Order(val stroke: Int) : Result()
        data class Direction(val stroke: Int) : Result()
        data class Shape(val stroke: Int) : Result()
        object Whole : Result()
    }

    /** きびしさ：0 やさしい・1 ふつう・2 きびしい */
    private fun limits(level: Int) = when (level) {
        0 -> Triple(0.20f, 0.14f, 0.65f)
        2 -> Triple(0.13f, 0.09f, 0.8f)
        else -> Triple(0.16f, 0.11f, 0.75f)
    }

    private const val N = 24

    /** 書き順 の データ を さがす 字（ぜんかく の すうじ・ABC は はんかく の データ を つかう） */
    fun refChar(ch: String): String {
        val c = ch.codePointAt(0)
        return if (c in 0xFF10..0xFF5A) String(Character.toChars(c - 0xFEE0)) else ch
    }

    /** strokes：書いた 線（0〜1）。refPaths：KanjiVG の path（109×109） */
    fun check(strokes: List<List<FloatArray>>, refPaths: List<String>, level: Int = 1): Result {
        if (refPaths.isEmpty()) return Result.NoData
        val ref = refPaths.map { resample(svgPolyline(it).map { p -> floatArrayOf(p[0] / 109f, p[1] / 109f) }) }
        val user = strokes.filter { it.isNotEmpty() }.map { s -> resample(s.map { floatArrayOf(it[0], it[1]) }) }
        if (user.size != ref.size) return Result.Count(ref.size, user.size)
        val (shapeMax, avgMax, revRatio) = limits(level)
        val u = align(user, ref)
        val d = Array(u.size) { i -> FloatArray(ref.size) { j -> dist(u[i], ref[j]) } }
        val diag = FloatArray(u.size) { d[it][it] }
        // じゅんばん：ほか の かく と ぴったり なら「書き順 が ちがう」
        for (i in u.indices) {
            val best = ref.indices.minByOrNull { d[i][it] }!!
            if (best != i && d[i][best] < shapeMax * 0.6f && d[i][best] < diag[i] * 0.5f) return Result.Order(i + 1)
        }
        for (i in u.indices) {
            val len = length(ref[i])
            val rev = dist(u[i].reversed(), ref[i])
            if (len > 0.12f && rev < diag[i] * revRatio && diag[i] > 0.08f) return Result.Direction(i + 1)
            if (diag[i] > shapeMax) return Result.Shape(i + 1)
        }
        if (diag.average() > avgMax) return Result.Whole
        return Result.Ok
    }

    // ---------------------------------------------------------------- かたち の けいさん

    /** 書いた 字 ぜんたい を おてほん の 大きさ・いち に あわせる（たて よこ の のび は すこし だけ ゆるす） */
    private fun align(user: List<List<FloatArray>>, ref: List<List<FloatArray>>): List<List<FloatArray>> {
        val ub = box(user.flatten()); val rb = box(ref.flatten())
        val uw = max(ub[2] - ub[0], 0.02f); val uh = max(ub[3] - ub[1], 0.02f)
        val rw = max(rb[2] - rb[0], 0.02f); val rh = max(rb[3] - rb[1], 0.02f)
        // ほそながい 字（一・ー・｜）は みじかい ほう で 合わせない
        val s = max(rw, rh) / max(uw, uh)
        var sx = if (rw < 0.12f || uw < 0.12f) s else rw / uw
        var sy = if (rh < 0.12f || uh < 0.12f) s else rh / uh
        val r = sx / sy
        if (r > 1.35f) sx = sy * 1.35f else if (r < 1 / 1.35f) sy = sx * 1.35f
        val ucx = (ub[0] + ub[2]) / 2; val ucy = (ub[1] + ub[3]) / 2
        val rcx = (rb[0] + rb[2]) / 2; val rcy = (rb[1] + rb[3]) / 2
        return user.map { st -> st.map { floatArrayOf(rcx + (it[0] - ucx) * sx, rcy + (it[1] - ucy) * sy) } }
    }

    private fun box(ps: List<FloatArray>): FloatArray {
        var a = 1e9f; var b = 1e9f; var c = -1e9f; var d = -1e9f
        for (p in ps) { a = min(a, p[0]); b = min(b, p[1]); c = max(c, p[0]); d = max(d, p[1]) }
        return floatArrayOf(a, b, c, d)
    }

    private fun dist(a: List<FloatArray>, b: List<FloatArray>): Float {
        var s = 0f
        for (k in a.indices) s += hypot(a[k][0] - b[k][0], a[k][1] - b[k][1])
        return s / a.size
    }

    private fun length(s: List<FloatArray>): Float {
        var l = 0f
        for (i in 1 until s.size) l += hypot(s[i][0] - s[i - 1][0], s[i][1] - s[i - 1][1])
        return l
    }

    /** おなじ 間かく の N 点 に */
    fun resample(s: List<FloatArray>, n: Int = N): List<FloatArray> {
        if (s.isEmpty()) return emptyList()
        val total = length(s)
        if (s.size == 1 || total < 1e-6f) return List(n) { floatArrayOf(s[0][0], s[0][1]) }
        val out = ArrayList<FloatArray>(n)
        val step = total / (n - 1)
        var acc = 0f; var i = 1
        var prev = floatArrayOf(s[0][0], s[0][1])
        out += prev
        var want = step
        while (out.size < n - 1 && i < s.size) {
            val seg = hypot(s[i][0] - prev[0], s[i][1] - prev[1])
            if (acc + seg >= want && seg > 0f) {
                val t = (want - acc) / seg
                val p = floatArrayOf(prev[0] + t * (s[i][0] - prev[0]), prev[1] + t * (s[i][1] - prev[1]))
                out += p; acc = want; prev = p; want += step
            } else { acc += seg; prev = floatArrayOf(s[i][0], s[i][1]); i++ }
        }
        while (out.size < n) out += floatArrayOf(s.last()[0], s.last()[1])
        return out
    }

    /** KanjiVG の path（M・C・S・L と 小文字）を 点 の ならび に */
    fun svgPolyline(d: String): List<FloatArray> {
        val tok = Regex("[MmCcSsLlZz]|-?\\d*\\.?\\d+(?:e-?\\d+)?").findAll(d).map { it.value }.toList()
        val out = ArrayList<FloatArray>()
        var x = 0f; var y = 0f; var cmd = 'M'; var i = 0
        var lc2x = 0f; var lc2y = 0f; var lastCubic = false
        fun num() = tok[i++].toFloat()
        fun cubic(x1: Float, y1: Float, x2: Float, y2: Float, ex: Float, ey: Float) {
            for (k in 1..8) {
                val t = k / 8f; val m = 1 - t
                out += floatArrayOf(m * m * m * x + 3 * m * m * t * x1 + 3 * m * t * t * x2 + t * t * t * ex, m * m * m * y + 3 * m * m * t * y1 + 3 * m * t * t * y2 + t * t * t * ey)
            }
            lc2x = x2; lc2y = y2; x = ex; y = ey; lastCubic = true
        }
        while (i < tok.size) {
            if (tok[i][0].isLetter()) { cmd = tok[i][0]; i++; if (cmd == 'Z' || cmd == 'z') continue }
            val rel = cmd.isLowerCase()
            val ox = if (rel) x else 0f; val oy = if (rel) y else 0f
            when (cmd.uppercaseChar()) {
                'M' -> { x = ox + num(); y = oy + num(); out += floatArrayOf(x, y); lastCubic = false; cmd = if (rel) 'l' else 'L' }
                'L' -> { x = ox + num(); y = oy + num(); out += floatArrayOf(x, y); lastCubic = false }
                'C' -> { val a = ox + num(); val b = oy + num(); val c = ox + num(); val e = oy + num(); val f = ox + num(); val g = oy + num(); cubic(a, b, c, e, f, g) }
                'S' -> {
                    val a = if (lastCubic) 2 * x - lc2x else x; val b = if (lastCubic) 2 * y - lc2y else y
                    val c = ox + num(); val e = oy + num(); val f = ox + num(); val g = oy + num(); cubic(a, b, c, e, f, g)
                }
                else -> i++
            }
        }
        return out
    }

    fun message(r: Result): String? = when (r) {
        is Result.Count -> if (r.got < r.want) "${r.want} かく で かくよ（いま ${r.got} かく）" else "${r.want} かく で かくよ（いま ${r.got} かく。おおい よ）"
        is Result.Order -> "${r.stroke} かくめ の かきじゅん が ちがう よ"
        is Result.Direction -> "${r.stroke} かくめ の むき が ぎゃく だよ"
        is Result.Shape -> "${r.stroke} かくめ の かたち を よく みて ね"
        Result.Whole -> "おてほん を よく みて、ていねい に かこう"
        else -> null
    }
}
