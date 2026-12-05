package com.hgtv.app

import com.hgtv.app.data.DanmakuAlphaTier
import com.hgtv.app.data.DanmakuAreaTier
import com.hgtv.app.data.DanmakuFontTier
import com.hgtv.app.data.DanmakuSpeedTier
import com.hgtv.app.player.DanmakuEngine
import com.hgtv.app.ui.pages.stepTier
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 票22 ①②：弹幕四项设置档位与持久化口径（纯函数离线测）。默认值全部钉死为票19
 * 硬编码现状——升级后老用户未调档时渲染零漂移，此处防无声改动。
 */
class DanmakuSettingsTest {

    @Test
    fun `默认档=票19现状值`() {
        assertEquals(DanmakuFontTier.STANDARD, DanmakuFontTier.DEFAULT)
        assertEquals(15f, DanmakuFontTier.DEFAULT.sp)
        assertEquals(DanmakuAlphaTier.FULL, DanmakuAlphaTier.DEFAULT)
        assertEquals(1f, DanmakuAlphaTier.DEFAULT.alphaPct)
        assertEquals(DanmakuAreaTier.HALF, DanmakuAreaTier.DEFAULT)
        assertEquals(0.5f, DanmakuAreaTier.DEFAULT.factor)
        assertEquals(DanmakuSpeedTier.STANDARD, DanmakuSpeedTier.DEFAULT)
        assertEquals(DanmakuEngine.DANMAKU_CROSS_MS, DanmakuSpeedTier.DEFAULT.crossMs)
    }

    @Test
    fun `字号档位映射`() {
        assertEquals(listOf(12f, 15f, 19f), DanmakuFontTier.entries.map { it.sp })
    }

    @Test
    fun `不透明度档位映射`() {
        assertEquals(listOf(0.50f, 0.75f, 1f), DanmakuAlphaTier.entries.map { it.alphaPct })
    }

    @Test
    fun `显示区域档位映射`() {
        assertEquals(listOf(0.25f, 0.5f, 0.75f, 1f), DanmakuAreaTier.entries.map { it.factor })
    }

    @Test
    fun `速度档位映射`() {
        assertEquals(listOf(12_000L, 8_000L, 5_000L), DanmakuSpeedTier.entries.map { it.crossMs })
    }

    @Test
    fun `存储串往返`() {
        // store 落盘的是枚举 name：name 解析必须回自身（改枚举名会破坏老用户持久值，此处钉死）
        for (t in DanmakuFontTier.entries) assertEquals(t, DanmakuFontTier.fromStored(t.name))
        for (t in DanmakuAlphaTier.entries) assertEquals(t, DanmakuAlphaTier.fromStored(t.name))
        for (t in DanmakuAreaTier.entries) assertEquals(t, DanmakuAreaTier.fromStored(t.name))
        for (t in DanmakuSpeedTier.entries) assertEquals(t, DanmakuSpeedTier.fromStored(t.name))
    }

    @Test
    fun `未知与缺失存储值回落默认`() {
        // 未来版本新增档位被老版本读到：不崩、回落默认档
        assertEquals(DanmakuFontTier.DEFAULT, DanmakuFontTier.fromStored("HUGE"))
        assertEquals(DanmakuAlphaTier.DEFAULT, DanmakuAlphaTier.fromStored(null))
        assertEquals(DanmakuAreaTier.DEFAULT, DanmakuAreaTier.fromStored(""))
        assertEquals(DanmakuSpeedTier.DEFAULT, DanmakuSpeedTier.fromStored("TURBO"))
    }

    @Test
    fun `stepTier两端clamp不循环`() {
        val opts = DanmakuFontTier.entries
        assertEquals(DanmakuFontTier.SMALL, stepTier(opts, DanmakuFontTier.SMALL, -1))
        assertEquals(DanmakuFontTier.LARGE, stepTier(opts, DanmakuFontTier.LARGE, 1))
        assertEquals(DanmakuFontTier.LARGE, stepTier(opts, DanmakuFontTier.SMALL, 99))
        assertEquals(DanmakuFontTier.STANDARD, stepTier(opts, DanmakuFontTier.SMALL, 1))
        assertEquals(DanmakuFontTier.STANDARD, stepTier(opts, DanmakuFontTier.LARGE, -1))
    }
}
