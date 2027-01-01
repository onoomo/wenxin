package com.fortune.stall.engine.jishiyu

import com.fortune.stall.util.TextPack

/** 六爻「世爻持世」解读：正文不内置 APK，由设置页导入文本包后离线读取。 */
object LiuyaoInfo {
    fun of(liuQin: String): String {
        val key = when {
            liuQin.contains("兄") -> "兄"
            liuQin.contains("父") -> "父"
            liuQin.contains("财") -> "财"
            liuQin.contains("官") -> "官"
            liuQin.contains("孙") -> "孙"
            else -> ""
        }
        return if (key.isEmpty()) "" else TextPack.liuyaoInfo(key)
    }
}
