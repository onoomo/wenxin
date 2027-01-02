# -*- coding: utf-8 -*-
"""鬼谷神算掌（阴阳消长）排盘引擎参考实现（2027-01-02 破解）

接口: GET /yinyangxiaoxi/index?date=&time=&sex=&type=
输出: 四柱干支 / 农历 / 旬空 / 命宫 / 十二宫名分配

核心规则（实测拟合）：
  命宫支 = (base + dir × 时支序) mod 12
    男(sex=1): base = (9 + 农历月) mod 12, dir = +1（顺）
    女(sex=0): base = (3 − 农历月) mod 12, dir = −1（逆）
  十二宫名自命宫起沿地支顺行固定排列:
    命, 父母, 福德, 田宅, 官禄, 交友, 迁移, 疾厄, 财帛, 子女, 夫妻, 兄弟
"""
ZHI = "子丑寅卯辰巳午未申酉戌亥"
GONG_NAMES = ["命宫", "父母宫", "福德宫", "田宅宫", "官禄宫", "交友宫",
               "迁移宫", "疾厄宫", "财帛宫", "子女宫", "夫妻宫", "兄弟宫"]
# 旬空: 由日柱所在旬推出（甲寅旬 空 子丑 等）
XUN_KONG = {
    '甲子': '戌亥', '甲戌': '申酉', '甲申': '午未', '甲午': '辰巳',
    '甲辰': '寅卯', '甲寅': '子丑',
}
GAN = "甲乙丙丁戊己庚辛壬癸"


def ming_gong(lunar_month, hour_zhi, sex):
    """lunar_month: 1-12; hour_zhi: '子'..'亥'; sex: '0'=女 '1'=男"""
    h = ZHI.index(hour_zhi)
    if sex == '1':
        return (9 + lunar_month + h) % 12
    return (3 - lunar_month - h) % 12


def palaces(ming_idx, sex='0'):
    """返回 {支: 宫名}。自命宫起：女盘顺行、男盘逆行（实测）"""
    step = 1 if sex == '0' else -1
    out = {}
    for z in ZHI:
        out[z] = GONG_NAMES[((ZHI.index(z) - ming_idx) * step) % 12]
    return out


def xun_kong(day_ganzhi):
    """日柱 → (旬名, 空亡二支)"""
    g = GAN.index(day_ganzhi[0]); z = ZHI.index(day_ganzhi[1])
    for k in range(60):
        if k % 10 == g and k % 12 == z:
            base = (k // 10) * 10          # 该旬的甲子序起点
            break
    xun_name = GAN[0] + ZHI[base % 12]
    zi = base % 12
    kong = (zi + 10) % 12, (zi + 11) % 12   # 旬空: 旬首往后两位
    return xun_name + '旬', ''.join(ZHI[i] for i in kong)
