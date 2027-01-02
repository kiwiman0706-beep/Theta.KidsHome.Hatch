package app.thetahatch.kidshome

import app.thetahatch.kidshome.data.MoonPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class MoonPhaseTest {
    private fun at(y: Int, m: Int, d: Int, h: Int = 21) = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tokyo")).apply { set(y, m - 1, d, h, 0, 0) }.timeInMillis

    @Test fun knownPhases() {
        // 2025/1/14 まんげつ・2025/1/29 しんげつ・2025/1/7 じょうげん・2025/1/21 かげん（国立天文台 の こよみ）
        assertEquals("まんげつ", MoonPhase.name(at(2025, 1, 14, 7)))  // こよみ の なまえ
        assertTrue(MoonPhase.lit(at(2025, 1, 29, 21)) < 0.03)
        assertEquals("じょうげん の つき", MoonPhase.name(at(2025, 1, 7)))
        assertEquals("かげん の つき", MoonPhase.name(at(2025, 1, 21)))
        assertTrue(MoonPhase.lit(at(2025, 1, 14, 7)) > 0.97)
    }

    /** まど の 上 の なまえ・けいじばん の なまえ・えがく かたち が くいちがわない */
    @Test fun sameNameEverywhere() {
        var t = at(2026, 1, 1, 0)
        repeat(24 * 800) {
            val alm = app.thetahatch.kidshome.data.Almanac.moon(t)
            assertEquals(alm.name, MoonPhase.name(t))
            val xs = MoonPhase.outline(t).map { it.first }.average()
            // ふくらむ とき（みかづき〜まんげつ）は 右、かける とき（ねまちづき〜ありあけ）は 左 が ひかる
            if (alm.name in listOf("みかづき", "じょうげん の つき", "じゅうさんや")) assertTrue(alm.name, xs > 0)
            if (alm.name in listOf("ねまちづき", "かげん の つき", "ありあけ の つき")) assertTrue(alm.name, xs < 0)
            t += 3_600_000L
        }
        // 2027/1/2 20:04 は ありあけ の つき
        assertEquals("ありあけ の つき", MoonPhase.name(at(2027, 1, 2, 20)))
    }

    @Test fun waxingIsLitOnTheRight() {
        val o = MoonPhase.outline(at(2025, 1, 4))
        assertTrue(o.map { it.first }.average() > 0.3)
        val w = MoonPhase.outline(at(2025, 1, 25))
        assertTrue(w.map { it.first }.average() < -0.3)
    }
}
