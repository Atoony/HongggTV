package com.hgtv.app.ui

import android.util.Log
import com.hgtv.app.domain.Danmaku

/**
 * 弹幕表情码映射（票23，拍板 Q5-A/Q6-A）：弹幕文本内嵌 [笑哭] 式表情码，数据源只给
 * 文本不给图（无官方素材，不复刻图片包）；渲染前在文本层把已收录码替换为等义
 * Unicode emoji，走系统彩色 emoji 字体（NotoColorEmoji，TV/模拟器均内置），绘制管线
 * 零改动。domain 垫层保持原文——映射是渲染关注点，不入 domain（CONTEXT.md 表情码词条）。
 *
 * 首版码表凭既有认知整理（微信/B站/抖音三系常见码归并）；无 Unicode 对应的自定义
 * 表情近义映射或不上表。未收录码原文显示不破功能，同时打 Log.d（tag=HgtvDanmaku）
 * 供日常 adb logcat 收集真实语料回填码表，迭代收敛。
 */

/** 表情码正则：[..] 形，码内不许出现方括号与换行（票面口径：[..] 形即收集，不限码长）。 */
private val bracketCode = Regex("""\[([^\[\]\n]+)]""")

/** logcat 收集语料的标签（票面钉死，adb logcat -s HgtvDanmaku 即可过滤）。 */
private const val TAG = "HgtvDanmaku"

/**
 * 首版码表：68 常见中文弹幕表情码（近义归并到同一 emoji 是有意为之）。
 * 覆盖口径：Android 12 真机 NotoColorEmoji 全支持的 Unicode 13 以内字形。
 * [送花]/[爱慕]/[爽] 为 2026-12-05 模拟器首轮 logcat 实收语料回填。
 */
internal val danmakuEmoteCodes: Map<String, String> = linkedMapOf(
    // 笑
    "微笑" to "🙂", "大笑" to "😄", "呲牙" to "😁", "笑哭" to "😂",
    "偷笑" to "🤭", "奸笑" to "😏", "滑稽" to "😏", "歪嘴" to "😏",
    "得意" to "😎", "墨镜" to "😎", "捂脸" to "🤦", "调皮" to "😜",
    // 哭丧
    "哭" to "😢", "流泪" to "😭", "大哭" to "😭", "泣不成声" to "😭",
    "难过" to "😢", "失望" to "😞", "委屈" to "🥺", "叹气" to "😔",
    // 惊疑
    "惊讶" to "😮", "震惊" to "😲", "疑问" to "🤨", "问号" to "❓",
    "思考" to "🤔", "暗中观察" to "🧐", "害怕" to "😨",
    // 无语负面
    "无语" to "😑", "尴尬" to "😅", "冷汗" to "😓", "流汗" to "😓",
    "鄙视" to "😒", "白眼" to "🙄", "翻白眼" to "🙄", "哼" to "😤",
    "吐" to "🤮", "呕吐" to "🤮", "晕" to "😵", "小丑" to "🤡", "骷髅" to "💀",
    // 怒倦
    "生气" to "😠", "愤怒" to "🤬", "抓狂" to "🤯", "困" to "🥱", "打哈欠" to "🥱",
    // 喜爱
    "馋" to "🤤", "流口水" to "🤤", "亲亲" to "😘", "色" to "😍",
    "可爱" to "🥰", "星星眼" to "🤩", "惊喜" to "🤩", "爱慕" to "😍",
    // 手势物件
    "赞" to "👍", "强" to "👍", "弱" to "👎", "ok" to "👌",
    "鼓掌" to "👏", "抱拳" to "🙏", "加油" to "💪",
    "爱心" to "❤️", "心碎" to "💔", "玫瑰" to "🌹", "送花" to "💐",
    "吃瓜" to "🍉", "狗头" to "🐶", "doge" to "🐶", "爽" to "😌",
)

/**
 * 弹幕列表的表情码映射（票面口径 mapEmotes；DanmakuCanvas 喂引擎前调用）。
 * 纯文本替换：命中码表→emoji；未命中→原文保留并经 [onUnknown] 上报码名，
 * 同集同码只报一次（防 logcat 刷屏）；无码条目透传原对象省拷贝。
 */
internal fun mapEmotes(
    items: List<Danmaku>,
    onUnknown: (String) -> Unit = ::logUnknownEmote,
): List<Danmaku> {
    val seen = HashSet<String>()
    return items.map { d ->
        if ('[' !in d.text) d
        else d.copy(text = bracketCode.replace(d.text) { m ->
            val code = m.groupValues[1]
            danmakuEmoteCodes[code] ?: m.value.also {
                if (seen.add(code)) onUnknown(code)
            }
        })
    }
}

/**
 * 生产侧未知码上报：日常观看 adb logcat -s HgtvDanmaku 收真实语料回填码表。
 * 进程级去重——映射挂在 remember(items, crossMs) 里，切速度档重建引擎会整批
 * 重映射，同码整会话只报一条（语料收集只关心"该码存在"，报一次即够）。
 */
private fun logUnknownEmote(code: String) {
    if (reportedUnknowns.add(code)) Log.d(TAG, "未知表情码: [$code]")
}

private val reportedUnknowns = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
