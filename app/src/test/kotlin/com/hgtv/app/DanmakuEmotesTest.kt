package com.hgtv.app

import com.hgtv.app.domain.Danmaku
import com.hgtv.app.ui.danmakuEmoteCodes
import com.hgtv.app.ui.mapEmotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 票23 ②⑤：表情码映射纯函数离线测。口径（票面拍板 Q5-A/Q6-A）：
 * [..] 形且在码表内 → 替换为等义 Unicode emoji；不在表内 → 原文保留并把码
 * 回调出去（生产侧打 Log.d 收集语料）；无码文本不动；domain 垫层零改动。
 */
class DanmakuEmotesTest {

    private fun map(vararg texts: String, onUnknown: (String) -> Unit = {}) =
        mapEmotes(texts.mapIndexed { i, t -> Danmaku(t, i * 1_000L) }, onUnknown)

    @Test
    fun `已知码替换为emoji`() {
        val out = map("这剧情[笑哭]绝了")
        assertEquals("这剧情😂绝了", out[0].text)
    }

    @Test
    fun `未知码原文保留且回调码名`() {
        val unknowns = mutableListOf<String>()
        val out = map("[非存在表情]", onUnknown = { unknowns += it })
        assertEquals("[非存在表情]", out[0].text)
        assertEquals(listOf("非存在表情"), unknowns)
    }

    @Test
    fun `同集同码未知回调去重`() {
        val unknowns = mutableListOf<String>()
        val out = map("[神秘码]开头", "[神秘码]结尾", onUnknown = { unknowns += it })
        assertEquals("[神秘码]开头", out[0].text)
        assertEquals("[神秘码]结尾", out[1].text)
        assertEquals(1, unknowns.size) // 同集去重：同码只收集一次防 logcat 刷屏
    }

    @Test
    fun `超长码形也收集（票面口径不限码长）`() {
        val long = "这是一句伪装成表情码的长句"
        val unknowns = mutableListOf<String>()
        val out = map("[$long]", onUnknown = { unknowns += it })
        assertEquals("[$long]", out[0].text)
        assertEquals(listOf(long), unknowns)
    }

    @Test
    fun `无码文本原对象透传`() {
        val plain = listOf(Danmaku("普通弹幕", 42L))
        val out = mapEmotes(plain)
        assertEquals(1, out.size)
        assertSame("无替换时透传原对象（省拷贝）", plain[0], out[0])
    }

    @Test
    fun `多码连排全替换`() {
        assertEquals("😂🐶🍉", map("[笑哭][狗头][吃瓜]")[0].text)
    }

    @Test
    fun `码与文字混排`() {
        assertEquals("男主😂女主🤦两人😭", map("男主[笑哭]女主[捂脸]两人[流泪]")[0].text)
    }

    @Test
    fun `空码与未闭合方括号不变`() {
        val texts = listOf("", "[]", "[", "]", "[未闭合", "]反向[", "正常话")
        val out = mapEmotes(texts.mapIndexed { i, t -> Danmaku(t, i.toLong()) })
        texts.forEachIndexed { i, t -> assertEquals("case[$t]", t, out[i].text) }
    }

    @Test
    fun `嵌套方括号取内层码`() {
        // 正则排除码内 [ 后，外层 [[笑哭]] 匹配到内层 [笑哭] → "[😂]"
        assertEquals("[😂]", map("[[笑哭]]")[0].text)
    }

    @Test
    fun `offsetMs与条数保持不变`() {
        val src = listOf(Danmaku("a[笑哭]b", 7L), Danmaku("c[未知码x]d", 9L))
        val out = mapEmotes(src)
        assertEquals(2, out.size)
        assertEquals(7L, out[0].offsetMs)
        assertEquals(9L, out[1].offsetMs)
    }

    @Test
    fun `纯码整条全替换`() {
        assertEquals("😂", map("[笑哭]")[0].text)
    }

    @Test
    fun `码表基础卫生`() {
        // 下界防码表意外清空；无上界——logcat 迭代回填本来就要长
        assertTrue("码表 40+ 起步口径", danmakuEmoteCodes.size >= 40)
        danmakuEmoteCodes.forEach { (code, emoji) ->
            assertFalse("码名非空：$code", code.isEmpty())
            assertFalse("码名不含方括号：$code", code.any { it == '[' || it == ']' })
            assertTrue("映射目标非空：$code", emoji.isNotEmpty())
        }
    }

    @Test
    fun `拍板例举四码在表`() {
        assertEquals("😂", danmakuEmoteCodes["笑哭"])
        assertEquals("🤦", danmakuEmoteCodes["捂脸"])
        assertEquals("😭", danmakuEmoteCodes["流泪"])
        assertEquals("🐶", danmakuEmoteCodes["狗头"])
    }
}
