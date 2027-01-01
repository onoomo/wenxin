package com.fortune.stall.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

/**
 * 可导入的解读文本包：APK 不内置 64 卦典籍解读与六爻持世解读正文，
 * 用户在「设置 → 导入解读文本」选择 text zip 后写入本机 filesDir 离线读取。
 * 本机存储格式沿用 GB18030 + NUL 分隔的「键\0正文\0」，压缩率高且解码快。
 */
object TextPack {
    private val GB: Charset = Charset.forName("GB18030")
    private const val GUA_FILE = "gua64.dat"
    private const val LIUYAO_FILE = "liuyao_info.dat"
    private const val NO_TEXT = "（未导入解读文本，请在「设置 → 导入解读文本」中选择文本包）"

    private var app: Context? = null
    private var guaCache: Map<String, String>? = null
    private var liuyaoCache: Map<String, String>? = null

    fun init(context: Context) {
        app = context.applicationContext
    }

    fun hasImported(): Boolean {
        val c = app ?: return false
        return File(c.filesDir, GUA_FILE).exists() || File(c.filesDir, LIUYAO_FILE).exists()
    }

    fun gua64Text(bits: String): String {
        val c = app ?: return NO_TEXT
        val map = guaCache ?: readNul(File(c.filesDir, GUA_FILE)).also { guaCache = it }
        return map[bits] ?: "（暂无此卦解读文本）"
    }

    fun liuyaoInfo(liuQin: String): String {
        val c = app ?: return ""
        val map = liuyaoCache ?: readNul(File(c.filesDir, LIUYAO_FILE)).also { liuyaoCache = it }
        return map[liuQin] ?: ""
    }

    /** 从用户选择的 zip 导入 gua64 目录下的 txt 与 liuyao_info.txt，覆盖已有导入 */
    fun importZip(context: Context, uri: Uri): Result<String> = runCatching {
        val gua = HashMap<String, String>()
        val liuyao = StringBuilder()
        var entries = 0
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "无法读取所选文件" }
            ZipInputStream(input).use { zis ->
                var e = zis.nextEntry
                while (e != null) {
                    require(++entries <= 200) { "文本包条目过多" }
                    val name = e.name.substringAfterLast('/')
                    if (!e.isDirectory && name.endsWith(".txt", ignoreCase = true)) {
                        val bytes = zis.readBytes()
                        require(bytes.size <= 2_000_000) { "单个文本过大：$name" }
                        val text = String(bytes, Charsets.UTF_8)
                        val code = name.removeSuffix(".txt")
                        if (code.length == 6 && code.all { it == '0' || it == '1' }) {
                            gua[code] = text
                        } else if (name.equals("liuyao_info.txt", ignoreCase = true)) {
                            liuyao.append(text)
                        }
                    }
                    e = zis.nextEntry
                }
            }
        }
        require(gua.isNotEmpty() || liuyao.isNotEmpty()) { "未找到 gua64/*.txt 或 liuyao_info.txt" }
        val c = app ?: context.applicationContext.also { app = it }
        guaCache = null
        liuyaoCache = null
        if (gua.isNotEmpty()) {
            val buf = StringBuilder()
            for (k in gua.keys.sorted()) {
                buf.append(k).append('\u0000').append(gua[k]?.replace("\u0000", "")).append('\u0000')
            }
            File(c.filesDir, GUA_FILE).writeText(buf.toString(), GB)
        }
        val ly = parseLiuyao(liuyao.toString())
        if (ly.isNotEmpty()) {
            val buf = StringBuilder()
            for (k in listOf("兄", "父", "财", "官", "孙")) {
                ly[k]?.let { buf.append(k).append('\u0000').append(it.replace("\u0000", "")).append('\u0000') }
            }
            File(c.filesDir, LIUYAO_FILE).writeText(buf.toString(), GB)
        }
        "已导入 ${gua.size} 卦解读" + if (ly.isNotEmpty()) " + ${ly.size} 段六爻解读" else ""
    }

    private fun readNul(file: File): Map<String, String> {
        if (!file.exists()) return emptyMap()
        val parts = file.readText(GB).split(Char(0))
        val map = HashMap<String, String>()
        var i = 0
        while (i + 1 < parts.size) {
            map[parts[i]] = parts[i + 1]
            i += 2
        }
        return map
    }

    private fun parseLiuyao(text: String): Map<String, String> {
        val marks = Regex("【([兄父财官孙])】").findAll(text).toList()
        val map = LinkedHashMap<String, String>()
        for (i in marks.indices) {
            val start = marks[i].range.last + 1
            val end = if (i + 1 < marks.size) marks[i + 1].range.first else text.length
            map[marks[i].groupValues[1]] = text.substring(start, end).trim('\n')
        }
        return map
    }
}
