# -*- coding: utf-8 -*-
"""鬼谷双盘八门 排盘引擎参考实现（2027-01-02 完整破解；1407 盘 + 500 实时男女盘全中）

输入: 四柱干支 bazi (如 "甲辰丙子庚午壬午")、sex(1=男/2=女，影响地盘门起点)
输出: 天盘门(xianDoor) / 地盘门(houDoor) 布局 + 门向 + 值使宫等
数据源: GET /guigushuangpanbamen/index?date=&time=&type=0&sex=
"""
GAN = "甲乙丙丁戊己庚辛壬癸"
ZHI = "子丑寅卯辰巳午未申酉戌亥"

# 地理环(后天) 与 先天环: 门轮「休生伤杜景死惊开」落宫顺序
R = [1, 8, 3, 4, 9, 2, 7, 6]     # 地盘环: 坎艮震巽离坤兑乾
C = [3, 8, 2, 7, 6, 1, 9, 4]     # 先天环: 震艮坤兑乾坎离巽
RIDX = {v: i for i, v in enumerate(R)}
CIDX = {v: i for i, v in enumerate(C)}
DOOR = ['休门', '生门', '伤门', '杜门', '景门', '死门', '惊门', '开门']

# 地盘起点基数表: 阳遁 / 阴遁 各按局数(1-9)
BASE_YANG = [3, 0, 6, 3, 3, 3, 2, 4, 3]   # 索引 = 局数 mod 9
BASE_YIN  = [3, 6, 6, 7, 5, 1, 6, 6, 1]
CORR     = [0, 0, 2, 4, 6, 2, 6, 4, 2]   # 门向为逆时针时的修正量(按局数)


def _ord(p):
    """干支 → 60 甲子序"""
    g, z = GAN.index(p[0]), ZHI.index(p[1])
    for k in range(60):
        if k % 10 == g and k % 12 == z:
            return k
    raise ValueError(p)


def _branch_month(z):
    """地支月序: 寅=1 … 丑=12"""
    return (ZHI.index(z) - 2) % 12 + 1


def paipan(bazi, sex=1):
    """bazi: 四柱干支串(8字)；sex: 1=男 2=女。返回完整八门布局。"""
    p = [bazi.replace(' ', '')[i * 2:i * 2 + 2] for i in range(4)]
    year, month, day, hour = p

    # ── 服务端 calculatons 对应量 ──────────────────────────
    z_sum = sum(_branch_month(x[1]) for x in p)        # zhishiSum: 四支月序和
    s_sum = sum(GAN.index(x[0]) + 1 for x in p)        # shenSum:   四干序和
    total = z_sum + s_sum                             # total
    r9 = total % 9                                   # 局数(1-9 编号)

    h_ord = _ord(hour)
    xun, k = h_ord // 10, h_ord % 10                # 旬首序, 旬内序号
    xun_gan = '戊己庚辛壬癸'[xun]                   # 旬首所遁之仪

    # 阴阳遁: 月支 寅..未 为阳遁, 申..丑 为阴遁
    yy = 1 if ZHI.index(month[1]) in range(2, 8) else -1

    # 门向: 旬首地支阳(子寅辰)顺行, 阴(午申戌)逆行
    #   旬序 0=甲子(子) 4=甲辰(辰) 5=甲寅(寅) → 顺
    #       旬序 1=甲戌(戌) 2=甲申(申) 3=甲午(午) → 逆
    xun_zhi = ZHI[(xun * 10) % 12]
    s = -1 if xun in (1, 2, 3) else 1

    # ── 天盘门起点 j (C 环索引) ───────────────────────────
    j = (5 - 2 * xun + k) % 8 if yy == 1 else (7 + 2 * xun + k) % 8

    # ── 地盘门起点 a (R 环索引) ───────────────────────────
    base = (BASE_YANG if yy == 1 else BASE_YIN)[r9]
    corr = CORR[r9] if s == -1 else 0
    a = (base + (k if yy == 1 else -k) - 2 * xun + corr) % 8
    # 男命在局数 r9 == 5 时地盘门起点特殊修正（阳遁 +3 / 阴遁 +5），女命无此修正
    if sex == 1 and r9 == 5:
        a = (a + (3 if yy == 1 else 5)) % 8

    # ── 布门 ──────────────────────────────────────────────
    xsign = -1 if yy == 1 else 1
    grid = {}
    for pal in range(1, 10):
        if pal == 5:                      # 中五宫无门
            grid[pal] = {'houDoor': '', 'xianDoor': ''}
            continue
        hou = DOOR[(s * (RIDX[pal] - a)) % 8]
        xian = DOOR[(xsign * (CIDX[pal] - j)) % 8]
        grid[pal] = {'houDoor': hou, 'xianDoor': xian}

    return {
        'bazi': bazi,
        'calculations': {'zhishiSum': z_sum, 'shenSum': s_sum, 'total': total,
                         'mod9': ((total - 1) % 9) + 1, 'mod8': ((total - 1) % 8) + 1,
                         'shenMod8': ((s_sum - 1) % 8) + 1,
                         'zhishiMod9': ((z_sum - 1) % 9) + 1},
        'yinyang': '阳遁' if yy == 1 else '阴遁',
        'xunshou': GAN[0] + xun_zhi,
        'doorDirection': '顺时针' if s == 1 else '逆时针',
        'xianStart': {'palace': C[j], 'index': j},
        'houStart': {'palace': R[a], 'index': a},
        'grid': grid,
    }
