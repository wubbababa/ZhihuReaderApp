package com.example.zhihureader

import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.webkit.WebView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 模拟器真安装冒烟测试：加载本地长页面（不依赖知乎线上与登录态），
 * 自动上滑应进全屏（底部工具栏隐藏），下滑应退出（工具栏回来）。
 *
 * 每一步都截全屏图保存（CI 上传为产物可下载查看），并做像素验证：
 * 测试页是纯绿色，全屏时屏幕最上/最下边缘应是页面绿色，
 * 非全屏时边缘是状态栏/导航栏，不应是绿色。这能抓住
 * 「状态标志对了但画面没真全屏」的问题。
 */
@RunWith(AndroidJUnit4::class)
class FullscreenSwipeTest {

    @Test
    fun swipeUpEntersFullscreenAndSwipeDownExits() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            loadLongTestPage(scenario)
            assertEquals(View.VISIBLE, bottomBarVisibility(scenario))
            assertActionBarHorizontal(scenario)
            assertTrue("非全屏时根布局顶部应留状态栏高度", rootPaddingTop(scenario) > 0)
            assertTrue("非全屏时知乎顶栏应可见", headerHeight(scenario) > 0)
            SystemClock.sleep(500)
            assertFalse(
                "上滑前屏幕边缘不该是页面绿色（系统栏应在）",
                captureScreenshotAndCheckEdges("01-before-swipe")
            )

            // 手指上滑（避开屏幕边缘，避免触发系统栏临时唤出）：往下读，进全屏
            swipe(scenario, fromYFraction = 0.7f, toYFraction = 0.3f)
            waitForBottomBar(scenario, View.GONE)
            SystemClock.sleep(500)
            // 首次沉浸式全屏系统会弹「Viewing full screen」教育提示盖住顶部，
            // 点掉它（没弹时点在页面上也无害），再等它消失后验像素
            tap(scenario, xFraction = 0.79f, yFraction = 0.27f)
            var edgesGreen = false
            for (attempt in 1..6) {
                edgesGreen = captureScreenshotAndCheckEdges("02-fullscreen")
                if (edgesGreen) break
                SystemClock.sleep(1000)
            }
            assertTrue("全屏时屏幕上下边缘应是页面绿色", edgesGreen)
            assertEquals("全屏时根布局顶部不应留黑条", 0, rootPaddingTop(scenario))
            assertEquals("全屏时知乎顶栏应隐藏", 0, headerHeight(scenario))

            // 手指下滑：往回看，退出全屏
            swipe(scenario, fromYFraction = 0.3f, toYFraction = 0.7f)
            waitForBottomBar(scenario, View.VISIBLE)
            // 系统栏恢复动画在模拟器上可能慢，等边缘不再是页面绿色
            var edgesStillGreen = true
            for (attempt in 1..6) {
                SystemClock.sleep(500)
                edgesStillGreen = captureScreenshotAndCheckEdges("03-after-swipe-down")
                if (!edgesStillGreen) break
            }
            assertFalse(
                "下滑退出后屏幕边缘不该是页面绿色（系统栏应回来）",
                edgesStillGreen
            )
            assertTrue("退出全屏后知乎顶栏应恢复", headerHeight(scenario) > 0)
        }
    }

    /**
     * 用系统输入注入真实滑动。不用 Espresso：沉浸式全屏后窗口失去焦点，
     * Espresso 会等焦点等到超时，滑不下去。
     */
    private fun swipe(
        scenario: ActivityScenario<MainActivity>,
        fromYFraction: Float,
        toYFraction: Float
    ) {
        var width = 0
        var height = 0
        scenario.onActivity { activity ->
            width = activity.window.decorView.width
            height = activity.window.decorView.height
        }
        val x = width * 0.5f
        val fromY = height * fromYFraction
        val toY = height * toYFraction
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val downTime = SystemClock.uptimeMillis()

        fun inject(action: Int, y: Float) {
            val event = MotionEvent.obtain(
                downTime, SystemClock.uptimeMillis(), action, x, y, 0
            )
            uiAutomation.injectInputEvent(event, true)
            event.recycle()
        }

        inject(MotionEvent.ACTION_DOWN, fromY)
        val steps = 20
        for (i in 1..steps) {
            val y = fromY + (toY - fromY) * i / steps
            inject(MotionEvent.ACTION_MOVE, y)
            SystemClock.sleep(16)
        }
        inject(MotionEvent.ACTION_UP, toY)
    }

    private fun tap(
        scenario: ActivityScenario<MainActivity>,
        xFraction: Float,
        yFraction: Float
    ) {
        var width = 0
        var height = 0
        scenario.onActivity { activity ->
            width = activity.window.decorView.width
            height = activity.window.decorView.height
        }
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val downTime = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(
                downTime, SystemClock.uptimeMillis(), action,
                width * xFraction, height * yFraction, 0
            )
            uiAutomation.injectInputEvent(event, true)
            event.recycle()
            SystemClock.sleep(80)
        }
    }

    /**
     * 截全屏图（含系统栏）、保存缩小版供 CI 上传查看，并返回边缘像素检查结果。
     * 原图检查完立即回收，避免几张大图同时占内存把模拟器进程挤死。
     */
    private fun captureScreenshotAndCheckEdges(name: String): Boolean {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        assertNotNull("截图失败：$name", bitmap)
        val edgesGreen = edgesArePageGreen(bitmap)

        // CI 在仪器测试后用 adb pull 把这个目录拉出来上传
        val outputDir = File(
            instrumentation.targetContext.getExternalFilesDir(null),
            "screenshots"
        )
        outputDir.mkdirs()
        val scaled = Bitmap.createScaledBitmap(
            bitmap, bitmap.width / 2, bitmap.height / 2, true
        )
        FileOutputStream(File(outputDir, "$name.png")).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        scaled.recycle()
        bitmap.recycle()
        return edgesGreen
    }

    /**
     * 屏幕最上和最下边缘是否都是测试页的绿色。
     * 每条边取左/中/右三个采样点、至少两个绿才算，避免底部手势小白条、
     * 状态栏图标正好落在采样点上误判。
     */
    private fun edgesArePageGreen(bitmap: Bitmap): Boolean {
        val xs = listOf(bitmap.width / 4, bitmap.width / 2, bitmap.width * 3 / 4)
        val topGreen = xs.count { isPageGreen(bitmap.getPixel(it, 8)) }
        val bottomGreen = xs.count { isPageGreen(bitmap.getPixel(it, bitmap.height - 9)) }
        return topGreen >= 2 && bottomGreen >= 2
    }

    private fun isPageGreen(pixel: Int): Boolean {
        return Color.green(pixel) > 120 && Color.red(pixel) < 80 && Color.blue(pixel) < 80
    }

    private fun loadLongTestPage(scenario: ActivityScenario<MainActivity>) {
        val html = """
            <html><head><title>fullscreen-test</title>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            </head><body style="margin:0;background:#00aa00">
            <header class="AppHeader-xyz" style="height:50px;background:#ffffff">关注 推荐 热榜</header>
            <div class="fake-card">
              <div class="RichContent-cover-xyz" style="float:left;width:45%;height:80px;background:#0000aa"></div>
              <p>card text</p>
              <div class="x-actions-abc" style="display:flex;flex-direction:column;align-items:center">
                <span><button>赞同 101</button><button>▼</button></span>
                <button>5 条评论</button>
                <button>收藏 103</button>
                <button>分享</button>
              </div>
            </div>
            <div style="height:8000px;font-size:24px;background:#00aa00">long page</div>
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

    /**
     * 仿真机截图的操作栏结构（未知类名、竖排居中）应被注入脚本
     * 通用识别并改成单行横排；封面图应整行宽、不再左浮动挤压正文。
     */
    private fun assertActionBarHorizontal(scenario: ActivityScenario<MainActivity>) {
        SystemClock.sleep(800)
        val result = evalJs(
            scenario,
            "(function(){var bar=document.querySelector('.x-actions-abc');" +
                "var tops=[];for(var i=0;i<bar.children.length;i++)" +
                "{tops.push(bar.children[i].offsetTop);}" +
                "var cover=document.querySelector('.RichContent-cover-xyz');" +
                "return tops.join(',')+'|'+cover.offsetWidth+'|'+bar.offsetWidth;})()"
        ).trim('"')
        val parts = result.split("|")
        val tops = parts[0].split(",").map { it.toInt() }
        assertTrue(
            "操作栏应单行横排，各子项 offsetTop 应一致，实际 $result",
            tops.max() - tops.min() <= 2
        )
        assertTrue(
            "封面图应整行宽，实际 $result",
            parts[1].toInt() >= parts[2].toInt() - 2
        )
    }

    private fun evalJs(scenario: ActivityScenario<MainActivity>, script: String): String {
        val latch = CountDownLatch(1)
        val ref = AtomicReference<String>("")
        scenario.onActivity { activity ->
            activity.findViewById<WebView>(R.id.webView)
                .evaluateJavascript(script) { value ->
                    ref.set(value ?: "")
                    latch.countDown()
                }
        }
        assertTrue("JS 执行超时", latch.await(5, TimeUnit.SECONDS))
        return ref.get()
    }

    private fun headerHeight(scenario: ActivityScenario<MainActivity>): Int {
        val result = evalJs(
            scenario,
            "document.querySelector('header').offsetHeight"
        )
        return result.toIntOrNull() ?: -1
    }

    private fun rootPaddingTop(scenario: ActivityScenario<MainActivity>): Int {
        var padding = -1
        scenario.onActivity { activity ->
            val webView = activity.findViewById<WebView>(R.id.webView)
            padding = (webView.parent.parent as View).paddingTop
        }
        return padding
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
