package com.example.zhihureader

import android.os.SystemClock
import android.view.View
import android.webkit.WebView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.GeneralLocation
import androidx.test.espresso.action.GeneralSwipeAction
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.Swipe
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 模拟器真安装冒烟测试：加载本地长页面（不依赖知乎线上与登录态），
 * 自动上滑应进全屏（底部工具栏隐藏），下滑应退出（工具栏回来）。
 */
@RunWith(AndroidJUnit4::class)
class FullscreenSwipeTest {

    @Test
    fun swipeUpEntersFullscreenAndSwipeDownExits() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            loadLongTestPage(scenario)
            assertEquals(View.VISIBLE, bottomBarVisibility(scenario))

            // 手指从屏幕中间上滑到顶部：往下读，进全屏
            onView(withId(R.id.webView)).perform(
                GeneralSwipeAction(
                    Swipe.FAST,
                    GeneralLocation.CENTER,
                    GeneralLocation.TOP_CENTER,
                    Press.FINGER
                )
            )
            waitForBottomBar(scenario, View.GONE)

            // 手指从屏幕中间下滑到底部：往回看，退出全屏
            onView(withId(R.id.webView)).perform(
                GeneralSwipeAction(
                    Swipe.FAST,
                    GeneralLocation.CENTER,
                    GeneralLocation.BOTTOM_CENTER,
                    Press.FINGER
                )
            )
            waitForBottomBar(scenario, View.VISIBLE)
        }
    }

    private fun loadLongTestPage(scenario: ActivityScenario<MainActivity>) {
        val html = """
            <html><head><title>fullscreen-test</title>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            </head><body>
            <div style="height:8000px;font-size:24px">long page</div>
            </body></html>
        """.trimIndent()
        scenario.onActivity { activity ->
            activity.findViewById<WebView>(R.id.webView)
                .loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
        }
        // 等页面真正加载完再滑，避免滑在知乎首页的加载过程上
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            var title: String? = null
            scenario.onActivity { activity ->
                title = activity.findViewById<WebView>(R.id.webView).title
            }
            if (title == "fullscreen-test") return
            SystemClock.sleep(100)
        }
        fail("本地测试页面 10 秒内没有加载完成")
    }

    private fun bottomBarVisibility(scenario: ActivityScenario<MainActivity>): Int {
        var visibility = -1
        scenario.onActivity { activity ->
            visibility = activity.findViewById<View>(R.id.bottomContainer).visibility
        }
        return visibility
    }

    private fun waitForBottomBar(scenario: ActivityScenario<MainActivity>, expected: Int) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            if (bottomBarVisibility(scenario) == expected) return
            SystemClock.sleep(100)
        }
        fail("底部工具栏可见性没有在 5 秒内变成 $expected，实际是 ${bottomBarVisibility(scenario)}")
    }
}
