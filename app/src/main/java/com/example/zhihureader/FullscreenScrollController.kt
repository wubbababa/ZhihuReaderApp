package com.example.zhihureader

/**
 * 上滑进全屏 / 下滑退全屏的判定逻辑，抽成纯 Kotlin 以便单元测试。
 *
 * 两路信号都会喂进来，任一路累计够阈值就切换：
 * - 内容滚动（[onContentScrolled]）：手指松开后的惯性滚动也算，
 *   短促一 flick 也能进全屏。
 * - 手指移动（[onFingerMoved]）：知乎有些区域是内层容器滚动，
 *   WebView 本身的 scrollY 不变，靠手指位移兜底。
 *
 * 方向反转时累计清零重算，避免来回小幅晃动误触发。
 * 回到页面顶部强制退出全屏，让工具栏回来。
 */
class FullscreenScrollController(
    private val thresholdPx: Int,
    private val onFullscreenChanged: (Boolean) -> Unit
) {
    var isFullscreen: Boolean = false
        private set

    // 正数 = 往下读（手指上滑），负数 = 往回看（手指下滑）
    private var accumulatedScroll = 0
    private var accumulatedFinger = 0

    /** @param deltaY 本次内容滚动量，正数表示内容向下滚动（在往下读） */
    fun onContentScrolled(deltaY: Int, scrollY: Int) {
        if (scrollY <= 0) {
            accumulatedScroll = 0
            accumulatedFinger = 0
            setFullscreen(false)
            return
        }
        accumulatedScroll = accumulate(accumulatedScroll, deltaY)
        checkThreshold(accumulatedScroll)
    }

    /** @param fingerDeltaY 本次手指位移，负数表示手指上滑 */
    fun onFingerMoved(fingerDeltaY: Int) {
        // 换算成与内容滚动相同的方向口径：手指上滑 = 往下读 = 正数
        accumulatedFinger = accumulate(accumulatedFinger, -fingerDeltaY)
        checkThreshold(accumulatedFinger)
    }

    /** 手指抬起时清掉手指累计，惯性滚动交给内容滚动那一路继续算 */
    fun onFingerUp() {
        accumulatedFinger = 0
    }

    private fun accumulate(current: Int, delta: Int): Int {
        if (delta == 0) return current
        // 方向反转：从这次的量重新累计
        return if ((current > 0) == (delta > 0) || current == 0) current + delta else delta
    }

    private fun checkThreshold(accumulated: Int) {
        when {
            accumulated >= thresholdPx -> setFullscreen(true)
            accumulated <= -thresholdPx -> setFullscreen(false)
        }
    }

    private fun setFullscreen(fullscreen: Boolean) {
        if (isFullscreen == fullscreen) return
        isFullscreen = fullscreen
        accumulatedScroll = 0
        accumulatedFinger = 0
        onFullscreenChanged(fullscreen)
    }
}
