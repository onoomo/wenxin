package com.fortune.stall.engine.jishiyu

/** 大六壬公共基础表。 */
object JishiyuBase {
    val JIAZHI = arrayOf("甲子", "乙丑", "丙寅", "丁卯", "戊辰", "己巳", "庚午", "辛未", "壬申", "癸酉", "甲戌", "乙亥", "丙子", "丁丑", "戊寅", "己卯", "庚辰", "辛巳", "壬午", "癸未", "甲申", "乙酉", "丙戌", "丁亥", "戊子", "己丑", "庚寅", "辛卯", "壬辰", "癸巳", "甲午", "乙未", "丙申", "丁酉", "戊戌", "己亥", "庚子", "辛丑", "壬寅", "癸卯", "甲辰", "乙巳", "丙午", "丁未", "戊申", "己酉", "庚戌", "辛亥", "壬子", "癸丑", "甲寅", "乙卯", "丙辰", "丁巳", "戊午", "己未", "庚申", "辛酉", "壬戌", "癸亥")
    val JIAZHI_KONGWANG = arrayOf("戌亥", "申酉", "午未", "辰巳", "寅卯", "子丑")
    val GAN_WUXING = mapOf("甲" to "木","乙" to "木","丙" to "火","丁" to "火","戊" to "土","己" to "土","庚" to "金","辛" to "金","壬" to "水","癸" to "水")
    val ZHI_WUXING = mapOf("子" to "水","丑" to "土","寅" to "木","卯" to "木","辰" to "土","巳" to "火","午" to "火","未" to "土","申" to "金","酉" to "金","戌" to "土","亥" to "水")
    fun jiaziIndex(gz: String): Int = JIAZHI.indexOf(gz)
    fun queryKongwang(gz: String): String { val i=jiaziIndex(gz); return if(i<0) "" else JIAZHI_KONGWANG[i/10] }
}
