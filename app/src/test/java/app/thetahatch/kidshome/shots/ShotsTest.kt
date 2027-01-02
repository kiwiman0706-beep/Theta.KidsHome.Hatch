package app.thetahatch.kidshome.shots

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import app.thetahatch.kidshome.MainActivity
import app.thetahatch.kidshome.ShotNav
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * デザイン 見なおし 用 の スクショ（ふだん の テスト では 走らない）。
 *   ./gradlew :app:testDebugUnitTest --tests '*ShotsTest*' -Pshots=1
 * → app/build/shots フォルダ に png（タブレット 横 1280×800dp）
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-mdpi")
class ShotsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(2000)
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    @Test fun screens() {
        assumeTrue(System.getProperty("shots") == "1")
        rule.mainClock.advanceTimeBy(1500)
        runCatching { rule.onNodeWithText("はじめて つかう").performClick() }
        // 季節 と 時間帯（はる の あさ・なつ の ひる・あき の ゆうがた・ふゆ の よる）
        fun at(y: Int, m: Int, d: Int, h: Int) = java.util.Calendar.getInstance().apply { set(y, m - 1, d, h, 0, 0) }.timeInMillis
        listOf("spring_morning" to at(2026, 4, 10, 8), "summer_day" to at(2026, 7, 20, 13), "autumn_evening" to at(2026, 10, 15, 17), "winter_night" to at(2026, 12, 13, 21), "moon_crescent" to at(2026, 12, 13, 21), "moon_full" to at(2026, 12, 24, 21), "moon_last" to at(2027, 1, 1, 22), "moon_first" to at(2026, 12, 17, 20), "newyear_day" to at(2027, 1, 3, 11), "hina_day" to at(2027, 3, 1, 14),
            "xmas_1morning" to at(2026, 12, 20, 8), "xmas_2day" to at(2026, 12, 20, 13), "xmas_3evening" to at(2026, 12, 20, 17), "xmas_4night" to at(2026, 12, 20, 21))
            .forEach { (n, t) -> rule.runOnUiThread { app.thetahatch.kidshome.data.Ambience.now = t }; shot("00_home_$n") }
        rule.runOnUiThread { app.thetahatch.kidshome.data.Ambience.now = at(2026, 12, 13, 13) }
        shot("01_home")
        // こくばん の とけい（おてんき つき）
        runCatching {
            rule.runOnUiThread {
                val d = app.thetahatch.kidshome.data.Day(at(2026, 12, 13, 0), 0, 11.0, 2.0, 10)
                app.thetahatch.kidshome.data.Weather.forecast = app.thetahatch.kidshome.data.Forecast(8.0, 0, true, List(3) { d }, System.currentTimeMillis())
            }
            rule.onAllNodesWithText("▶")[0].performClick()
            shot("01_home_clock")
        }.onFailure { System.err.println("shot clock: $it") }
        // 👗 クローゼット
        runCatching {
            rule.runOnUiThread { listOf("shoe", "neck", "bag", "head", "hand", "wing").forEach { app.thetahatch.kidshome.ui.RoomArt.setAcc(rule.activity, "moka", it, 2) }; app.thetahatch.kidshome.ui.RoomArt.setColor(rule.activity, "moka", 7); app.thetahatch.kidshome.ui.RoomArt.setFace(rule.activity, "moka", "eye", 6); app.thetahatch.kidshome.ui.RoomArt.setFace(rule.activity, "moka", "mouth", 2) }
            rule.runOnUiThread { app.thetahatch.kidshome.ui.RoomArt.dressFor.value = "moka" }
            shot("01_home_wardrobe")
            rule.runOnUiThread { app.thetahatch.kidshome.ui.RoomArt.dressFor.value = null; app.thetahatch.kidshome.ui.RoomArt.wardrobeTab = "face" }
            rule.waitForIdle()
            rule.runOnUiThread { app.thetahatch.kidshome.ui.RoomArt.dressFor.value = "moka" }
            shot("01_home_wardrobe_face")
            rule.runOnUiThread { app.thetahatch.kidshome.ui.RoomArt.dressFor.value = null; app.thetahatch.kidshome.ui.RoomArt.wardrobeTab = "" }
        }.onFailure { System.err.println("shot wardrobe: $it") }
        // 📆 1 か月 の カレンダー
        runCatching {
            rule.runOnUiThread { app.thetahatch.kidshome.ui.RoomArt.boardSlide = 2; ShotNav.go?.invoke("DICT") }
            rule.waitForIdle()
            rule.runOnUiThread { ShotNav.go?.invoke("HOME") }
            shot("01_home_month")
            rule.runOnUiThread { app.thetahatch.kidshome.ui.RoomArt.boardSlide = 0 }
        }.onFailure { System.err.println("shot month: $it") }
        // いもうと（ピンク）の へや
        runCatching {
            rule.runOnUiThread { app.thetahatch.kidshome.data.Store.update { c -> c.copy(currentProfileId = c.profiles.getOrNull(1)?.id ?: c.currentProfileId) } }
            shot("01_home_pink")
            rule.runOnUiThread { app.thetahatch.kidshome.data.Store.update { c -> c.copy(currentProfileId = c.profiles.first().id) } }
        }
        // もじ れんしゅう：おてほん を すこし ゆがめた 字 を いくつか 書いて おく（えんぴつ の 見え方）
        runCatching {
            val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            app.thetahatch.kidshome.data.KanjiInfo.load(ctx)
            val pid = app.thetahatch.kidshome.data.Store.config.currentProfile.id
            "あいうえおかきく".forEachIndexed { n, c ->
                val st = app.thetahatch.kidshome.data.KanjiInfo.get(c.toString())!!.paths.mapIndexed { si, d ->
                    val pts = app.thetahatch.kidshome.data.MojiCheck.svgPolyline(d)
                    pts.mapIndexed { k, q -> floatArrayOf(0.08f + q[0] / 109f * 0.86f + 0.01f * kotlin.math.sin(k * 0.7f + n + si), 0.06f + q[1] / 109f * 0.88f, 0.35f + 0.4f * kotlin.math.sin(3.14f * k / pts.size)) }
                }
                app.thetahatch.kidshome.data.Moji.save(ctx, pid, c.toString(), st)
            }
        }.onFailure { System.err.println("seed moji: $it") }
        val list = listOf(
            "DRAWING", "MOJI", "KUKU", "TASU", "SOROBAN", "HISSAN", "JAPAN", "DRIVE", "TYPING", "CODING",
            "SUGOROKU", "REGISTER", "TOUCH", "DICT", "PUZZLE", "WORDPRO", "PARENT",
        )
        list.forEachIndexed { i, n ->
            runCatching {
                rule.runOnUiThread { ShotNav.go?.invoke(n) }
                shot("%02d_%s".format(i + 2, n.lowercase()))
            }.onFailure { System.err.println("shot $n: $it") }
        }
        // うさぎ と おはなし（キー は ダミー。はじめ の あいさつ まで）
        runCatching {
            val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            app.thetahatch.kidshome.data.Gemini.setApiKey(ctx, "dummy")
            rule.runOnUiThread { ShotNav.go?.invoke("TALK") }
            rule.mainClock.advanceTimeBy(800)
            shot("31_talk")
            app.thetahatch.kidshome.data.Gemini.setApiKey(ctx, "")
        }.onFailure { System.err.println("shot talk: $it") }
        // すごろく の ゲーム 中
        runCatching {
            rule.runOnUiThread { ShotNav.go?.invoke("SUGOROKU") }
            rule.mainClock.advanceTimeBy(1500)
            rule.onNodeWithText("▶ はじめる").performClick()
            shot("30_sugoroku_game")
        }.onFailure { System.err.println("shot sugoroku game: $it") }
    }
}
