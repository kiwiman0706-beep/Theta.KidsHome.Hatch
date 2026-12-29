package app.thetahatch.kidshome

import app.thetahatch.kidshome.data.MojiCheck
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 書き順 チェック：おてほん を ゆがめた「ふつう に 書いた 字」は とおり、ちがう 字・らくがき・書き順 ちがい は とおらない */
class MojiCheckTest {
    private val info = JSONObject(File("src/main/assets/moji/kanji_info.json").readText())
    private fun paths(ch: String) = info.optJSONObject(MojiCheck.refChar(ch))?.optJSONArray("p")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
    private val kana = "あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをんがぎぐげござじずぜぞだぢづでどばびぶべぼぱぴぷぺぽアイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホマミムメモヤユヨラリルレロワヲン"
    private val kanji = "一右雨円王音下火花貝学気九休玉金空月犬見五口校左三山子四糸字耳七車手十出女小上森人水正生青夕石赤千川先早草足村大男竹中虫町天田土二日入年白八百文木本名目立力林六"

    /** こども が 書いた ような ゆがみ */
    private fun wobble(ch: String, r: Random, amt: Float = 1f): List<List<FloatArray>> {
        val sc = 0.6f + r.nextFloat() * 0.4f
        val asp = 1f + (r.nextFloat() - 0.5f) * 0.3f * amt
        val sh = (r.nextFloat() - 0.5f) * 0.24f * amt
        val rot = (r.nextFloat() - 0.5f) * 0.14f * amt
        val tx = (r.nextFloat() - 0.5f) * (1 - sc); val ty = (r.nextFloat() - 0.5f) * (1 - sc)
        return paths(ch).map { d ->
            val ox = (r.nextFloat() - 0.5f) * 0.07f * amt; val oy = (r.nextFloat() - 0.5f) * 0.07f * amt
            val ph = r.nextFloat() * 6f; val a = 0.018f * amt
            val pts = MojiCheck.svgPolyline(d)
            pts.mapIndexed { k, p ->
                var x = p[0] / 109f - 0.5f; var y = p[1] / 109f - 0.5f
                x += sh * y; x *= asp; y /= asp
                val rx = x * cos(rot) - y * sin(rot); val ry = x * sin(rot) + y * cos(rot)
                val t = k.toFloat() / pts.size
                floatArrayOf(0.5f + tx + rx * sc + ox + a * sin(ph + t * 7f) + (r.nextFloat() - 0.5f) * 0.006f,
                    0.5f + ty + ry * sc + oy + a * cos(ph + t * 5f) + (r.nextFloat() - 0.5f) * 0.006f, 0.5f)
            }
        }
    }

    private fun ok(s: List<List<FloatArray>>, ch: String, lv: Int = 1) = MojiCheck.check(s, paths(ch), lv) == MojiCheck.Result.Ok

    @Test fun calibrate() {
        val r = Random(7)
        val all = (kana + kanji).map { it.toString() }
        for (lv in 0..2) {
            var pass = 0; var n = 0; val fails = HashMap<String, Int>()
            for (c in all) repeat(20) { n++; if (ok(wobble(c, r), c, lv)) pass++ else fails[c] = (fails[c] ?: 0) + 1 }
            // ちがう 字（かくすう が おなじ もの）
            var cross = 0; var cn = 0; val crossHits = ArrayList<String>()
            for (a in all) for (b in all) if (a != b && paths(a).size == paths(b).size) { cn++; if (ok(wobble(b, r), a, lv)) { cross++; if (crossHits.size < 25) crossHits += "$a←$b" } }
            // らくがき（かくすう は あって いる）
            var scr = 0; var sn = 0
            for (c in all) repeat(5) {
                sn++
                val s = List(paths(c).size) { List(10) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.5f) } }
                if (ok(s, c, lv)) scr++
            }
            // 書き順 を いれかえ
            var sw = 0; var swn = 0
            for (c in all) { val w = wobble(c, r); if (w.size >= 2) { swn++; if (ok(listOf(w[1], w[0]) + w.drop(2), c, lv)) sw++ } }
            // むき ぎゃく
            var rv = 0; var rvn = 0
            for (c in all) { val w = wobble(c, r); val i = w.indices.maxByOrNull { w[it].size }!!; rvn++; if (ok(w.mapIndexed { k, s -> if (k == i) s.reversed() else s }, c, lv)) rv++ }
            println("lv$lv good ${pass * 100 / n}%  cross ${cross * 1000 / cn}‰ ($cross/$cn)  scribble $scr/$sn  swap $sw/$swn  reverse $rv/$rvn")
            println("  fails: " + fails.entries.sortedByDescending { it.value }.take(15).joinToString(" ") { "${it.key}${it.value}" })
            println("  cross: " + crossHits.joinToString(" "))
            if (lv == 1) { assertTrue(pass * 100 / n >= 95); assertTrue(scr == 0) }
        }
    }

    @Test fun outlineIsClosedPerStroke() {
        val r = Random(3)
        for (c in listOf("あ", "山", "ぱ", "な")) {
            val w = wobble(c, r).map { st -> st.mapIndexed { k, p -> floatArrayOf(p[0], p[1], 0.3f + 0.5f * kotlin.math.sin(k * 3.14f / st.size)) } }
            val d = app.thetahatch.kidshome.data.Moji.outline(w)
            org.junit.Assert.assertEquals(w.size, Regex("Z").findAll(d).count())
            File("build/outline_${c.codePointAt(0)}.svg").writeText(app.thetahatch.kidshome.data.Moji.outlineSvg(w))
        }
    }
}
