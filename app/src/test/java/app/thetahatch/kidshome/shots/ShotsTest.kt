package app.thetahatch.kidshome.shots

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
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
        shot("01_home")
        val list = listOf(
            "DRAWING", "KUKU", "TASU", "SOROBAN", "HISSAN", "JAPAN", "DRIVE", "TYPING", "CODING",
            "SUGOROKU", "REGISTER", "TOUCH", "DICT", "PUZZLE", "WORDPRO", "PARENT", "MOJI",
        )
        list.forEachIndexed { i, n ->
            runCatching {
                rule.runOnUiThread { ShotNav.go?.invoke(n) }
                shot("%02d_%s".format(i + 2, n.lowercase()))
            }.onFailure { System.err.println("shot $n: $it") }
        }
    }
}
