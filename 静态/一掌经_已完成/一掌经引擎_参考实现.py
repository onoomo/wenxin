# -*- coding: utf-8 -*-
"""一掌经 / 神易数 共用排盘引擎参考实现（2027-01-02 全链路破解）
数据源: GET /shenyishu/index?date=&time=&type=&year=
规则来源: 客户端内嵌四表(静态表_客户端内嵌四表.json) + 36+ 样本实测回归
"""
import json, os

_HERE = os.path.dirname(os.path.abspath(__file__))
T = json.load(open(os.path.join(_HERE, 'samples', '静态表_客户端内嵌四表.json')))
SYNUM = {e['text']: e['num'] for e in T['SYnum']}          # 干支 → 太玄/纳音数
LSY   = {e['text']: e for e in T['LSYnum']}                 # 卦名 → 条目(num/model/cz/sh/month…)
BYNUM = {e['num']: e for e in T['LSYnum']}                  # 数字 0-9 → 卦条目
SSLIST = T['sslist']                                        # 干/支 → 卦 → 神煞名

# 9 个卦阵模式 P[q]，q = center % 9；8 格行优先[巽,离,坤/震,·,兑/艮,坎,乾]
P = {0:[7,8,5,1,6,0,4,3], 1:[8,9,6,2,7,1,5,4], 2:[0,1,2,6,1,7,3,4],
     3:[1,2,1,5,0,6,2,3], 4:[2,3,0,4,1,5,1,2], 5:[3,4,1,3,2,4,0,1],
     6:[4,5,2,2,3,3,1,0], 7:[5,6,3,1,4,2,2,1], 8:[6,7,4,0,5,1,3,2]}
WX = {'艮':'土','艮*':'土','坤':'土','兑':'金','乾':'金','坎':'水','离':'火','震':'木','巽':'木','巽*':'木'}
SEAX = {'寅':'木','卯':'木','辰':'土','巳':'火','午':'火','未':'土','申':'金','酉':'金','戌':'土','亥':'水','子':'水','丑':'土'}
SH = {'木':'火','火':'土','土':'金','金':'水','水':'木'}
KE = {'木':'土','土':'水','水':'火','火':'金','金':'木'}
ZS = {'木':{'亥':'长生','子':'沐浴','丑':'冠带','寅':'临官','卯':'帝旺','辰':'衰','巳':'病','午':'死','未':'墓','申':'绝','酉':'胎','戌':'养'},
      '火':{'寅':'长生','卯':'沐浴','辰':'冠带','巳':'临官','午':'帝旺','未':'衰','申':'病','酉':'死','戌':'墓','亥':'绝','子':'胎','丑':'养'},
      '金':{'巳':'长生','午':'沐浴','未':'冠带','申':'临官','酉':'帝旺','戌':'衰','亥':'病','子':'死','丑':'墓','寅':'绝','卯':'胎','辰':'养'},
      '水':{'申':'长生','酉':'沐浴','戌':'冠带','亥':'临官','子':'帝旺','丑':'衰','寅':'病','卯':'死','辰':'墓','巳':'绝','午':'胎','未':'养'}}
ZS['土'] = ZS['水']  # 土随水

def wangshuai(w, mz):
    X = SEAX[mz]
    if X == w: return '旺'
    if SH[X] == w: return '相'
    if SH[w] == X: return '休'
    if KE[w] == X: return '囚'
    if KE[X] == w: return '死'

def shensha(pillars, gong):
    g = gong[:-1] if gong.endswith('*') else gong   # 巽*/艮* 归一
    return [[SSLIST[p[0]].get(g, []) for p in pillars],
            [SSLIST[p[1]].get(g, []) for p in pillars]]

def paipan(pillars, liunian):
    """pillars: [年,月,日,时] 干支; liunian: 流年干支。返回中心数/卦阵/元用忌三神。"""
    total = sum(SYNUM[p] for p in pillars) + SYNUM[liunian]
    center = total % 1000                       # ← 关键: 取后三位
    q = center % 9
    g8 = P[q]
    N2G = ['艮*','艮','兑','坎','离','震','巽','巽*','坤','乾']
    grid = [[N2G[g8[0]], N2G[g8[1]], N2G[g8[2]]],
            [N2G[g8[3]], center, N2G[g8[4]]],
            [N2G[g8[5]], N2G[g8[6]], N2G[g8[7]]]]
    d = '%03d' % center
    gods = {}
    for role, dig in zip(('yuan','yong','ji'), d):
        e = BYNUM[int(dig)]
        gname = e['text']
        gods[role] = {
            'num': e['num'], 'text': gname, 'model': e['model'],
            'wangShuai': wangshuai(WX[gname], pillars[1][1]),
            'zhangSheng': ZS[WX[gname]][pillars[2][1]],
            'shenSha': shensha(pillars, gname)
        }
    return {'center': center, 'grid': grid, 'gods': gods}
