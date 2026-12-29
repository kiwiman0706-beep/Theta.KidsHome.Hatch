package app.thetahatch.kidshome.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max

/** 1 画（点の並び：x・y はマスの中で 0〜1、p は筆圧 0〜1） */
typealias MojiStroke = List<FloatArray>

/** れんしゅうする 文字のまとまり */
data class MojiSet(val id: String, val emoji: String, val title: String, val chars: String, val grade: Int = 0)

/**
 * 字の練習：書いた字は 1 字ずつ保存されて、いつのまにか「手書きフォントの素材」が集まる。
 * 学年が上がると、その学年で習う漢字（学年別漢字配当表）が増える。
 * 書き出し：おれん字 の用紙と同じ形の PDF、または 画像（PNG）＋ 線のデータ（JSON・SVG）の ZIP。
 */
object Moji {
    private const val HIRAGANA = "あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをんがぎぐげござじずぜぞだぢづでどばびぶべぼぱぴぷぺぽぁぃぅぇぉっゃゅょ"
    private const val KATAKANA = "アイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホマミムメモヤユヨラリルレロワヲンガギグゲゴザジズゼゾダヂヅデドバビブベボパピプペポァィゥェォッャュョー"
    private const val NUMBERS = "０１２３４５６７８９ＡＢＣＤＥＦＧＨＩＪＫＬＭＮＯＰＱＲＳＴＵＶＷＸＹＺａｂｃｄｅｆｇｈｉｊｋｌｍｎｏｐｑｒｓｔｕｖｗｘｙｚ？！"

    private var grades: List<String> = emptyList()
    private var sheets: List<Pair<String, String>> = emptyList()

    fun load(context: Context) {
        if (grades.isNotEmpty()) return
        runCatching {
            val g = JSONObject(context.assets.open("moji/kyoiku_kanji.json").bufferedReader().readText()).getJSONArray("grades")
            grades = (0 until g.length()).map { g.getString(it) }
            val o = JSONObject(context.assets.open("moji/oren_sheets.json").bufferedReader().readText()).getJSONArray("sheets")
            sheets = (0 until o.length()).map { o.getJSONObject(it) }.map { it.getString("name") to it.getString("chars") }
        }
    }

    /** いまの学年（4 月に 1 つ上がる）。0 = 小学校まえ */
    fun schoolYear(now: Long = System.currentTimeMillis()): Int {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        return c.get(Calendar.YEAR) - if (c.get(Calendar.MONTH) < Calendar.APRIL) 1 else 0
    }

    fun gradeOf(p: Profile): Int {
        val up = if (p.gradeYear == 0) 0 else (schoolYear() - p.gradeYear).coerceAtLeast(0)
        return (p.grade + up).coerceIn(0, 6)
    }

    /** れんしゅう できる まとまり：かな・すうじ と 1〜6 ねんせい の 漢字（学年別漢字配当表） */
    fun sets(context: Context, p: Profile): List<MojiSet> {
        load(context)
        val g = gradeOf(p)
        return buildList {
            add(MojiSet("hira", "あ", "ひらがな", HIRAGANA))
            add(MojiSet("kata", "ア", "カタカナ", KATAKANA))
            add(MojiSet("num", "１", "すうじ・ABC", NUMBERS))
            // 1〜6 ねんせい ぜんぶ えらべる（フォント の 素材 に。まだ ならって いない 学年 は「これから」）
            grades.forEachIndexed { i, chars ->
                add(MojiSet("g${i + 1}", "${i + 1}", "${i + 1}ねんせい の かんじ" + if (i + 1 > g) "（これから）" else "", chars, i + 1))
            }
        }
    }

    // ---------------------------------------------------------------- ほぞん

    private fun dir(c: Context, profileId: String) = File(c.filesDir, "moji/$profileId").apply { mkdirs() }
    private fun file(c: Context, profileId: String, ch: String) = File(dir(c, profileId), ch.codePoints().toArray().joinToString("_") { "%04x".format(it) } + ".json")

    fun save(c: Context, profileId: String, ch: String, strokes: List<MojiStroke>) {
        val a = JSONArray(strokes.map { s -> JSONArray(s.map { p -> JSONArray(listOf(r(p[0]), r(p[1]), r(p.getOrElse(2) { 0.5f }))) }) })
        file(c, profileId, ch).writeText(
            JSONObject().put("char", ch).put("strokes", a).put("outline", outline(strokes)).put("at", System.currentTimeMillis()).toString()
        )
    }

    private fun r(v: Float) = Math.round(v * 1000) / 1000.0

    fun load(c: Context, profileId: String, ch: String): List<MojiStroke>? = runCatching {
        val f = file(c, profileId, ch)
        if (!f.exists()) return null
        parse(JSONObject(f.readText()).getJSONArray("strokes"))
    }.getOrNull()

    fun parse(a: JSONArray): List<MojiStroke> = (0 until a.length()).map { i ->
        val s = a.getJSONArray(i)
        (0 until s.length()).map { j -> val p = s.getJSONArray(j); floatArrayOf(p.getDouble(0).toFloat(), p.getDouble(1).toFloat(), p.optDouble(2, 0.5).toFloat()) }
    }

    fun delete(c: Context, profileId: String, ch: String) = file(c, profileId, ch).delete()

    /** かきなおし の 回数（コイン の かぶり ふせぎ の key に まぜて、かきなおし でも また もらえる よう に） */
    fun generation(c: Context, profileId: String) = c.getSharedPreferences("moji", Context.MODE_PRIVATE).getInt("gen:$profileId", 0)
    fun coinKey(c: Context, profileId: String, k: String) = generation(c, profileId).let { if (it == 0) k else "$k:g$it" }

    /** ぜんぶ かきなおし：書いた 字 を「moji_old/その子/日時」に うつす（けさない。コイン は そのまま） */
    fun resetAll(c: Context, profileId: String): Int {
        val d = dir(c, profileId)
        val files = d.listFiles().orEmpty()
        if (files.isEmpty()) return 0
        val to = File(c.filesDir, "moji_old/$profileId/${System.currentTimeMillis()}").apply { mkdirs() }
        files.forEach { f -> if (!f.renameTo(File(to, f.name))) { f.copyTo(File(to, f.name), true); f.delete() } }
        val p = c.getSharedPreferences("moji", Context.MODE_PRIVATE)
        p.edit().putInt("gen:$profileId", generation(c, profileId) + 1).apply()
        return files.size
    }

    /** 書いた字（文字 → 線） */
    fun written(c: Context, profileId: String): Map<String, List<MojiStroke>> =
        dir(c, profileId).listFiles()?.mapNotNull { f ->
            runCatching { val o = JSONObject(f.readText()); o.getString("char") to parse(o.getJSONArray("strokes")) }.getOrNull()
        }?.toMap().orEmpty()

    fun writtenChars(c: Context, profileId: String): Set<String> = written(c, profileId).keys

    // ---------------------------------------------------------------- かく

    /** 筆圧で太さが変わる線（おれん字 てがき と同じ太さの決め方） */
    fun widthUnit(pr: Float, pen: Float = 0.06f) = max(pen * 0.28f, pen * (0.32f + 1.25f * pr))

    /** えんぴつ（HB くらい）の 太さ：ほそく、つよく おすと すこし 太く・こく */
    fun pencilUnit(pr: Float) = widthUnit(pr, 0.026f)
    const val GRAPHITE = 0xFF3C3C46.toInt()

    /** えんぴつ の ざらざら（すこし すける 点 の もよう） */
    private val grain: android.graphics.BitmapShader by lazy {
        val n = 128; val r = java.util.Random(11)
        val px = IntArray(n * n) { val a = 150 + r.nextInt(106); a shl 24 }
        // よこ に ながい こすれ を すこし
        repeat(260) {
            val x0 = r.nextInt(n); val y0 = r.nextInt(n); val l = 3 + r.nextInt(8)
            for (k in 0 until l) px[y0 * n + (x0 + k) % n] = (110 + r.nextInt(50)) shl 24
        }
        android.graphics.BitmapShader(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888), android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT)
    }

    /** えんぴつ で 書いた ように 描く（線 を 1 まい に して から ざらざら で すかす ので 重なり が こく ならない） */
    fun drawPencil(canvas: Canvas, strokes: List<MojiStroke>, x: Float, y: Float, size: Float) {
        if (strokes.isEmpty()) return
        val layer = canvas.saveLayer(x - size * 0.05f, y - size * 0.05f, x + size * 1.05f, y + size * 1.05f, null)
        draw(canvas, strokes, x, y, size, GRAPHITE, pencil = true)
        val g = Paint().apply { shader = grain; xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN) }
        canvas.drawRect(x - size * 0.05f, y - size * 0.05f, x + size * 1.05f, y + size * 1.05f, g)
        canvas.restoreToCount(layer)
    }

    fun draw(canvas: Canvas, strokes: List<MojiStroke>, x: Float, y: Float, size: Float, color: Int = Color.BLACK, pencil: Boolean = false) {
        fun widthUnit(pr: Float) = if (pencil) pencilUnit(pr) else Moji.widthUnit(pr)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        for (s in strokes) {
            if (s.size == 1) {
                p.style = Paint.Style.FILL
                canvas.drawCircle(x + s[0][0] * size, y + s[0][1] * size, size * widthUnit(s[0][2]) * 0.55f, p)
                continue
            }
            p.style = Paint.Style.STROKE
            for (i in 1 until s.size) {
                val a = s[i - 1]; val b = s[i]
                p.strokeWidth = size * widthUnit((a[2] + b[2]) / 2)
                canvas.drawLine(x + a[0] * size, y + a[1] * size, x + b[0] * size, y + b[1] * size, p)
            }
        }
    }

    fun svg(strokes: List<MojiStroke>, size: Int = 1000): String = buildString {
        append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $size $size" width="$size" height="$size">""")
        for (s in strokes) {
            if (s.isEmpty()) continue
            val w = size * widthUnit(s.map { it[2] }.average().toFloat())
            append("""<path fill="none" stroke="#000" stroke-linecap="round" stroke-linejoin="round" stroke-width="${"%.1f".format(w)}" d="""")
            s.forEachIndexed { i, p -> append(if (i == 0) "M" else " L").append("%.1f %.1f".format(p[0] * size, p[1] * size)) }
            if (s.size == 1) append(" l0.1 0")
            append("\"/>")
        }
        append("</svg>")
    }

    // ---------------------------------------------------------------- アウトライン（フォント 用）

    /** 線 を なめらか に（チャイキン 2 かい。はし は そのまま） */
    private fun smooth(s: List<FloatArray>): List<FloatArray> {
        var a = s
        repeat(2) {
            if (a.size < 3) return a
            val b = ArrayList<FloatArray>(a.size * 2)
            b += a.first()
            for (i in 0 until a.size - 1) {
                val p = a[i]; val q = a[i + 1]
                b += FloatArray(3) { k -> p[k] * 0.75f + q[k] * 0.25f }
                b += FloatArray(3) { k -> p[k] * 0.25f + q[k] * 0.75f }
            }
            b += a.last()
            a = b
        }
        return a
    }

    /**
     * 書いた 字 を「ぬりつぶし の りんかく」に（SVG の path d、1000×1000、y は 下 むき）。
     * 1 かく ずつ：手 の ぶれ を ならして、筆圧 の 太さ で ふちどり、はし は まるく。
     * フォント に する とき は この まま 取りこんで「重なり の 除去」を する。
     */
    fun outline(strokes: List<MojiStroke>, pen: Float = 0.06f, size: Float = 1000f): String = buildString {
        fun pt(x: Float, y: Float) = "%.1f %.1f".format(java.util.Locale.US, x * size, y * size)
        for (raw in strokes) {
            if (raw.isEmpty()) continue
            // ちかすぎる 点 を まとめる
            val s0 = ArrayList<FloatArray>()
            for (p in raw) if (s0.isEmpty() || kotlin.math.hypot(p[0] - s0.last()[0], p[1] - s0.last()[1]) > 0.004f) s0 += p
            if (s0.size > 1 && raw.last() !== s0.last()) s0[s0.size - 1] = raw.last()
            val s = smooth(s0)
            val hw = s.map { widthUnit(it[2], pen) / 2 }
            if (s.size == 1 || s.zipWithNext().sumOf { (a, b) -> kotlin.math.hypot(a[0] - b[0], a[1] - b[1]).toDouble() } < 0.01) {
                val c = s[0]; val r = hw[0] * 1.1f
                append("M").append(pt(c[0] - r, c[1])).append(" A").append("%.1f %.1f 0 1 0 ".format(java.util.Locale.US, r * size, r * size)).append(pt(c[0] + r, c[1]))
                append(" A").append("%.1f %.1f 0 1 0 ".format(java.util.Locale.US, r * size, r * size)).append(pt(c[0] - r, c[1])).append(" Z ")
                continue
            }
            val left = ArrayList<FloatArray>(); val right = ArrayList<FloatArray>()
            for (i in s.indices) {
                val a = s[maxOf(0, i - 1)]; val b = s[minOf(s.size - 1, i + 1)]
                var dx = b[0] - a[0]; var dy = b[1] - a[1]
                val l = kotlin.math.hypot(dx, dy).coerceAtLeast(1e-6f); dx /= l; dy /= l
                left += floatArrayOf(s[i][0] - dy * hw[i], s[i][1] + dx * hw[i])
                right += floatArrayOf(s[i][0] + dy * hw[i], s[i][1] - dx * hw[i])
            }
            append("M").append(pt(left[0][0], left[0][1]))
            for (i in 1 until left.size) append(" L").append(pt(left[i][0], left[i][1]))
            // おわり の まるい はし
            val e = hw.last() * size
            append(" A").append("%.1f %.1f 0 0 0 ".format(java.util.Locale.US, e, e)).append(pt(right.last()[0], right.last()[1]))
            for (i in right.size - 2 downTo 0) append(" L").append(pt(right[i][0], right[i][1]))
            val st = hw.first() * size
            append(" A").append("%.1f %.1f 0 0 0 ".format(java.util.Locale.US, st, st)).append(pt(left[0][0], left[0][1])).append(" Z ")
        }
    }.trim()

    fun outlineSvg(strokes: List<MojiStroke>): String =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1000 1000" width="1000" height="1000"><path fill="#000" fill-rule="nonzero" d="${outline(strokes)}"/></svg>"""

    // ---------------------------------------------------------------- 書き出し

    /** おれん字 の用紙（A4 横・20×10 マス）と同じ形の PDF。書いた字のあるシートだけ */
    fun exportOrenji(c: Context, profileId: String, out: File): Int {
        load(c)
        val w = written(c, profileId)
        val pdf = PdfDocument()
        var pages = 0
        val PT_W = 841.92f; val PT_H = 595.32f
        val COLX0 = 41.11f; val COLPITCH = 36.851f; val ROWTOP0 = 62.37f; val ROWPITCH = 48.19f; val CELL = 36.85f
        val GRID_TOP = 51.03f; val GRID_BOT = 532.95f; val GRID_L = 41.11f; val GRID_R = 778.14f
        for ((_, chars) in sheets) {
            val list = chars.codePoints().toArray().map { String(Character.toChars(it)) }
            if (list.none { it in w }) continue
            pages++
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(PT_W.toInt() + 1, PT_H.toInt() + 1, pages).create())
            val cv = page.canvas
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.6f; color = Color.BLACK }
            cv.drawColor(Color.WHITE)
            cv.drawRoundRect(RectF(32.6f, 42.5f, 786.65f, 541.45f), 9f, 9f, line)
            cv.drawRoundRect(RectF(GRID_L, GRID_TOP, GRID_R, GRID_BOT), 6f, 6f, line)
            line.strokeWidth = 0.5f
            for (col in 0..20) cv.drawLine(COLX0 + col * COLPITCH, GRID_TOP, COLX0 + col * COLPITCH, GRID_BOT, line)
            cv.drawLine(GRID_L, GRID_TOP, GRID_R, GRID_TOP, line)
            for (row in 0 until 10) {
                val yt = ROWTOP0 + row * ROWPITCH
                cv.drawLine(GRID_L, yt, GRID_R, yt, line)
                cv.drawLine(GRID_L, yt + CELL, GRID_R, yt + CELL, line)
            }
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; typeface = Typeface.SERIF; color = Color.BLACK }
            cv.drawText("※", 32.6f, 29.2f, text)
            line.strokeWidth = 0.6f
            cv.drawRect(616.6f, 14.2f, 786.6f, 34.0f, line)
            cv.drawLine(644.9f, 14.2f, 644.9f, 34.0f, line)
            text.textSize = 10f
            cv.drawText("メモ", 619f, 28.5f, text)
            list.take(200).forEachIndexed { i, ch ->
                val s = w[ch] ?: return@forEachIndexed
                draw(cv, s, COLX0 + (i % 20) * COLPITCH, ROWTOP0 + (i / 20) * ROWPITCH, COLPITCH)
            }
            pdf.finishPage(page)
        }
        out.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        return pages
    }

    /** 画像（PNG 512px・すけ）＋ SVG ＋ 線のデータ（JSON）をまとめた ZIP。ほかのフォント作りにも使える */
    fun exportZip(c: Context, profileId: String, name: String, out: File): Int {
        val w = written(c, profileId)
        ZipOutputStream(out.outputStream()).use { z ->
            fun put(path: String, bytes: ByteArray) { z.putNextEntry(ZipEntry(path)); z.write(bytes); z.closeEntry() }
            val all = JSONObject()
            w.forEach { (ch, strokes) ->
                val code = ch.codePoints().toArray().joinToString("_") { "U+%04X".format(it) }
                val bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
                draw(Canvas(bmp), strokes, 0f, 0f, 512f)
                val png = java.io.ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
                put("png/${code}_$ch.png", png)
                put("svg/${code}_$ch.svg", svg(strokes).toByteArray())
                put("outline/${code}_$ch.svg", outlineSvg(strokes).toByteArray())
                all.put(ch, JSONArray(strokes.map { s -> JSONArray(s.map { p -> JSONArray(listOf(r(p[0]), r(p[1]), r(p[2]))) }) }))
            }
            put("strokes.json", JSONObject().put("name", name).put("format", "x,y,pressure in 0..1 per cell").put("chars", all).toString().toByteArray())
            put("README.txt", ("$name の手書き文字（${w.size}字）\npng/ 512px 透過、svg/ 線、outline/ ぬりつぶし の りんかく（フォント 用。FontForge など で 取りこんで「重なり を 除去」）、strokes.json 線のデータ（おれん字 てがき と同じ形式）\n").toByteArray())
        }
        return w.size
    }
}
