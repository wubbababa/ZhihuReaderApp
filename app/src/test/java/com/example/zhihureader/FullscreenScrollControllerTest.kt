package com.example.zhihureader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FullscreenScrollControllerTest {

    private val changes = mutableListOf<Boolean>()
    private val controller = FullscreenScrollController(thresholdPx = 100) { changes.add(it) }

    @Test
    fun `上滑累计够阈值才进全屏`() {
        controller.onContentScrolled(deltaY = 60, scrollY = 60)
        assertFalse(controller.isFullscreen)

        controller.onContentScrolled(deltaY = 40, scrollY = 100)
        assertTrue(controller.isFullscreen)
        assertEquals(listOf(true), changes)
    }

    @Test
    fun `下滑累计够阈值退出全屏`() {
        controller.onContentScrolled(deltaY = 150, scrollY = 500)
        assertTrue(controller.isFullscreen)

        controller.onContentScrolled(deltaY = -60, scrollY = 440)
        assertTrue(controller.isFullscreen)

        controller.onContentScrolled(deltaY = -40, scrollY = 400)
        assertFalse(controller.isFullscreen)
        assertEquals(listOf(true, false), changes)
    }

    @Test
    fun `回到顶部强制退出全屏`() {
        controller.onContentScrolled(deltaY = 150, scrollY = 150)
        assertTrue(controller.isFullscreen)

        controller.onContentScrolled(deltaY = -150, scrollY = 0)
        assertFalse(controller.isFullscreen)
    }

    @Test
    fun `方向反转重新累计不误触发`() {
        controller.onContentScrolled(deltaY = 90, scrollY = 90)
        controller.onContentScrolled(deltaY = -90, scrollY = 200)
        controller.onContentScrolled(deltaY = 90, scrollY = 290)
        assertFalse(controller.isFullscreen)
        assertTrue(changes.isEmpty())
    }

    @Test
    fun `手指上滑同样进全屏下滑退出`() {
        // 手指上滑位移为负
        controller.onFingerMoved(fingerDeltaY = -60)
        assertFalse(controller.isFullscreen)
        controller.onFingerMoved(fingerDeltaY = -40)
        assertTrue(controller.isFullscreen)

        controller.onFingerUp()
        controller.onFingerMoved(fingerDeltaY = 120)
        assertFalse(controller.isFullscreen)
        assertEquals(listOf(true, false), changes)
    }

    @Test
    fun `已在全屏时继续上滑不重复回调`() {
        controller.onContentScrolled(deltaY = 150, scrollY = 150)
        controller.onContentScrolled(deltaY = 150, scrollY = 300)
        controller.onFingerMoved(fingerDeltaY = -150)
        assertEquals(listOf(true), changes)
    }

    @Test
    fun `手指抬起后残余累计不清零到下一次`() {
        controller.onFingerMoved(fingerDeltaY = -90)
        controller.onFingerUp()
        controller.onFingerMoved(fingerDeltaY = -90)
        assertFalse(controller.isFullscreen)
    }
}
