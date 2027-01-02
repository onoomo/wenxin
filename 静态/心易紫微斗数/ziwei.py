from __future__ import annotations
import json
from datetime import date
from . import base as B
from . import cal
from .cal import When
from .lunar import lunar_from_jdn, months_of_year
from . import settings
from .settings import SIHUA_ALT
from .ziwei_miao import FUZA, MING, QUAN
Z = B.Z
PALACES = '命宫 兄弟 夫妻 子女 财帛 疾厄 迁移 交友 官禄 田宅 福德 父母'.split()
JU = {'水': 2, '木': 3, '金': 4, '土': 5, '火': 6}
JU_NAME = {2: '水二局', 3: '木三局', 4: '金四局', 5: '土五局', 6: '火六局'}
MAIN = '紫微 天机 太阳 武曲 天同 廉贞 天府 太阴 贪狼 巨门 天相 天梁 七杀 破军'.split()
FU = '左辅 右弼 文昌 文曲 天魁 天钺 禄存 天马 擎羊 陀罗 火星 铃星 地空 地劫'.split()
SHA6 = '擎羊 陀罗 火星 铃星 地空 地劫'.split()
ZA = '红鸾 天喜 天刑 天姚 龙池 凤阁 三台 八座 恩光 天贵 台辅 封诰 天才 天寿 天官 天福 天厨 天月 天巫 解神 年解 阴煞 天空 孤辰 寡宿 旬空 截空 副旬 副截 天伤 天使 天哭 天虚 破碎 蜚廉 大耗 华盖 劫煞 咸池 龙德 天德 月德'.split()

def _lv(t: dict) -> dict:
    return {k: v.split() for k, v in t.items()}
settings.after('zw_lv_fuza', settings.S('zw_miao_on', '紫微 · 安星方法', '用自定庙旺', False, note='打开后照下面自己改过的表标，没改过的照上面选的本子'), settings.Opt('zw_miao_zi', '紫微 · 安星方法', '自定庙旺表', '', kind='table', data=dict(groups=[['主星', MAIN], ['辅星', FU], ['杂曜', [*ZA, *(x for x in ('截空', '旬空', '副截', '副旬', '天伤', '天使') if x not in ZA)]]], quan=_lv(QUAN), ming=_lv(MING), fuza=_lv(FUZA))))
ABBR = dict(zip('紫机阳武同廉府阴贪巨相梁杀破辅右昌曲', MAIN + '左辅 右弼 文昌 文曲'.split()))
BOSHI = '博士 力士 青龙 小耗 将军 奏书 飞廉 喜神 病符 大耗 伏兵 官符'.split()
JIANGQIAN = '将星 攀鞍 岁驿 息神 华盖 劫煞 灾煞 天煞 指背 咸池 月煞 亡神'.split()
SUIQIAN = '岁建 晦气 丧门 贯索 官符 小耗 岁破 龙德 白虎 天德 吊客 病符'.split()
MINGZHU = '贪狼 巨门 禄存 文曲 廉贞 武曲 破军 武曲 廉贞 文曲 禄存 巨门'.split()
SHENZHU = '火星 天相 天梁 天同 文昌 天机 火星 天相 天梁 天同 文昌 天机'.split()
FANGWEI = '正北 北偏东 东偏北 正东 东偏南 南偏东 正南 南偏西 西偏南 正西 西偏北 北偏西'.split()

def _z(s: str) -> list[int]:
    return [B.z(c) for c in s]
KUIYUE = (_z('丑子亥亥丑子丑寅卯卯'), _z('未申酉酉未申未午巳巳'))
KUIYUE_ALT = {'xin_hu': {}, 'xin_ma': {7: (6, 2)}, 'gx_hu': {6: (2, 6), 7: (2, 6)}, 'gx_ma': {6: (6, 2), 7: (6, 2)}}
MA = [2, 11, 8, 5]
HUOLING = [(2, 10), (3, 10), (1, 3), (9, 10)]
GUAN, FU2, CHU = (_z('未辰巳寅卯酉亥酉戌午'), _z('酉申子亥卯寅午巳午巳'), _z('巳午子巳午申寅午酉亥'))
YUE, WU, YIN, JIE = (_z('戌巳辰寅未卯亥未寅午戌寅'), _z('巳申寅亥'), _z('寅子戌申午辰'), _z('申申戌戌子子寅寅辰辰午午'))
FEI, HAO = (_z('申酉戌巳午未寅卯辰亥子丑'), _z('未午酉申亥戌丑子卯寅巳辰'))
JIEKONG = [(8, 9), (6, 7), (4, 5), (2, 3), (0, 1)]
LIUCHANG, LIUQU = (_z('巳午申酉申酉亥子寅卯'), _z('酉申午巳午巳卯寅子亥'))

def sihua(s: dict) -> dict[str, list[str]]:
    return {k: [ABBR[c] for c in s.get(f'sh_{i}', SIHUA_ALT[k][0])] for i, k in enumerate(B.G)}

def kuiyue(yg: int, s: dict) -> tuple[int, int]:
    return KUIYUE_ALT[s['zw_kuiyue']].get(yg, (KUIYUE[0][yg], KUIYUE[1][yg]))

def huoling(yz: int, h: int, s: dict) -> tuple[int, int]:
    a, b = HUOLING[yz % 4]
    k = h if s['zw_huoling'] == 'hour' else 0
    return ((a + k) % 12, (b + k) % 12)

def ziwei_at(ju: int, d: int) -> int:
    q = -(-d // ju)
    r = q * ju - d
    return (2 + q - 1 + (r if r % 2 == 0 else -r)) % 12

def main_stars(ju: int, d: int) -> dict[str, int]:
    zw = ziwei_at(ju, d)
    fu = (4 - zw) % 12
    out = {n: (zw - k) % 12 for n, k in zip(MAIN[:6], (0, 1, 3, 4, 5, 8))}
    out |= {n: (fu + k) % 12 for n, k in zip(MAIN[6:], (0, 1, 2, 3, 4, 5, 6, 10))}
    return out

class Birth:

    def __init__(self, w: When, s: dict, male: bool):
        L = w.lunar
        self.male, self.s, self.h, self.d = (male, s, w.hour, L.day)
        self.year = L.year
        if s['zw_year'] == 'lichun' and (not w.own):
            i = B.i60(*w.pillars[0])
            self.year = next((y for y in (L.year - 1, L.year, L.year + 1) if (y - 4) % 60 == i))
        self.yg, self.yz = w.nong[0] if w.own else B.of60((self.year - 4) % 60)
        self.m, self.leap_note = (L.month, '')
        if L.leap:
            up = s['zw_run'] == 'next' or (s['zw_run'] == 'mid' and L.day > 15)
            self.m = L.month % 12 + 1 if up else L.month
            self.leap_note = f"闰月生，按{('下' if up else '本')}月（{(cal.lunar_dict(L)['month_name'].replace('闰', '') if not up else '正二三四五六七八九十冬腊'[self.m - 1] + '月')}）安命"
        if s['zw_month'] == 'jie':
            self.m, self.leap_note = ((w.mb - 2) % 12 + 1, '')
        self.yang = self.yg % 2 == 0
        self.fwd = self.yang == male
        self.tai = [(x['age'], Z.index(x['gz'][1])) for x in sui_list(w, L.year, L.year + 59)] if w.own else []
        self.ming = (2 + self.m - 1 - self.h) % 12
        self.shen = (2 + self.m - 1 + self.h) % 12

    def gan(self, b: int) -> int:
        return B.hu(self.yg, b)

def minor_stars(b: Birth) -> tuple[dict, dict]:
    s, m, d, h, yg, yz = (b.s, b.m, b.d, b.h, b.yg, b.yz)
    F: dict[str, int] = {}
    F['左辅'], F['右弼'] = ((4 + m - 1) % 12, (10 - m + 1) % 12)
    F['文昌'], F['文曲'] = ((10 - h) % 12, (4 + h) % 12)
    F['天魁'], F['天钺'] = kuiyue(yg, s)
    lu = B.LU[yg]
    F['禄存'], F['擎羊'], F['陀罗'] = (lu, (lu + 1) % 12, (lu - 1) % 12)
    F['天马'] = MA[(yz if s['zw_tianma'] == 'year' else (m + 1) % 12) % 4]
    F['火星'], F['铃星'] = huoling(yz, h, s)
    F['地劫'], F['地空'] = ((11 + h) % 12, (11 - h) % 12)
    C: dict[str, int] = {}
    C['红鸾'], C['天喜'] = ((3 - yz) % 12, (9 - yz) % 12)
    C['天刑'], C['天姚'] = ((9 + m - 1) % 12, (1 + m - 1) % 12)
    C['龙池'], C['凤阁'], C['年解'] = ((4 + yz) % 12, (10 - yz) % 12, (10 - yz) % 12)
    C['三台'], C['八座'] = ((F['左辅'] + d - 1) % 12, (F['右弼'] - d + 1) % 12)
    C['恩光'], C['天贵'] = ((F['文昌'] + d - 2) % 12, (F['文曲'] + d - 2) % 12)
    C['台辅'], C['封诰'] = ((6 + h) % 12, (2 + h) % 12)
    C['天寿'] = (b.shen + yz) % 12
    C['天官'], C['天福'], C['天厨'] = (GUAN[yg], FU2[yg], CHU[yg])
    C['天月'], C['天巫'], C['解神'], C['阴煞'] = (YUE[m - 1], WU[(m - 1) % 4], JIE[m - 1], YIN[(m - 1) % 6])
    C['天空'], C['龙德'], C['天德'] = ((yz + 1) % 12, (yz + 7) % 12, (9 + yz) % 12)
    C['月德'] = ((5 if s['zw_yuede'] == 'si' else 0) + yz) % 12
    C['孤辰'], C['寡宿'] = [(2, 10), (5, 1), (8, 4), (11, 7)][(yz + 1) % 12 // 3]
    C['天哭'], C['天虚'] = ((6 - yz) % 12, (6 + yz) % 12)
    C['咸池'], C['华盖'], C['劫煞'] = [(9, 4, 5), (6, 1, 2), (3, 10, 11), (0, 7, 8)][yz % 4]
    C['破碎'], C['蜚廉'], C['大耗'] = ([5, 1, 9][yz % 3], FEI[yz], HAO[yz])
    jk = JIEKONG[yg % 5]
    xk = B.kong((yg, yz))
    k = 0 if b.yang else 1
    C['截空'], C['旬空'] = (jk[k], xk[k])
    if s['zw_kong'] == 'both':
        C['副截'], C['副旬'] = (jk[1 - k], xk[1 - k])
    return (F, C)

def cs_start(ju: int, s: dict) -> int:
    return {6: 2, 3: 11, 4: 5, 2: 8, 5: 8 if s['zw_tu'] == 'shui' else 2}[ju]

def bo_at(lu: int, z: int, fwd: bool) -> str:
    return BOSHI[(z - lu) * (1 if fwd else -1) % 12]
WAYS: dict = {}
TURN = SAY = None
XIAO = HALF = None

def last_day(year: int, month: int | None=None, leap: bool=False, day: int | None=None, today: str | None=None) -> int:
    ms = months_of_year(year)
    lm = next((m for m in ms if m.month == month and m.leap == leap), None)
    if lm:
        return lm.start + min(day or lm.days, lm.days) - 1
    end, now = (ms[-1].start + ms[-1].days - 1, cal.jdn(date.fromisoformat(today)) if today else 0)
    return now if ms[0].start <= now <= end else end

def _own(w: When, jd: float) -> tuple[tuple[int, int], float, int]:
    p, t = cal.OWN(jd, w.own['gan'])
    return (p, t, cal.jdn(cal.local_of(t, w.tz).date()))

def sui_list(w: When, ya: int, yb: int) -> list[dict]:
    out, birth, y0, top = ([], cal.jdn(w.clock.date()), w.lunar.year, min(yb, cal.YEARS[1]))
    if ya <= top:
        p, t, a = _own(w, cal.end_of(max(birth, months_of_year(ya)[0].start), w.tz))
        while (y := max(y0, lunar_from_jdn(a).year)) <= top:
            if y >= ya:
                out.append(dict(year=y, gz=B.gz(p), age=y - y0 + 1, lab=cal.from_jdn(a).year, at=str(cal.from_jdn(a))))
            p, t, a = _own(w, t + 420)
    return out + [dict(year=y, gz=B.gz(B.of60((y - 4) % 60)), age=y - y0 + 1) for y in range(max(ya, top + 1), yb + 1)]

def sui_day(w: When, year: int, since: str | None=None, today: str | None=None) -> int:
    birth, now = (cal.jdn(w.clock.date()), cal.jdn(date.fromisoformat(today)) if today else 0)
    if since:
        _, t, a = _own(w, cal.end_of(cal.jdn(date.fromisoformat(since)), w.tz))
        return now if a <= now < _own(w, t + 420)[2] else max(a, birth)
    ms = months_of_year(year)
    lo, hi = (ms[0].start, ms[-1].start + ms[-1].days - 1)
    return now if lo <= now <= hi else hi if hi < birth else max(lo, birth, _own(w, cal.end_of(hi, w.tz))[2])

def sui_months(w: When, n: int) -> list[tuple]:
    _, t, a = _own(w, cal.end_of(n, w.tz))
    e, lo = (_own(w, t + 420)[2], max(a, cal.jdn(w.clock.date())))
    return [(y, m) for y in range(lunar_from_jdn(lo).year, lunar_from_jdn(e).year + 1) for m in months_of_year(y) if lo <= m.start + m.days - 1 < e]

def aged(L, year: int, end: int) -> tuple[int, int]:
    age = year - L.year + 1
    day0 = TURN(L, max(1, age))
    return (age - (age > 1 and end < day0), day0)

def steps(s: dict, ming: int, ju: int, male: bool, sg: int) -> list[tuple[int, int, int]]:
    if s['zw_daxian'] in WAYS:
        return WAYS[s['zw_daxian']](male, ju)
    d0 = ming if s['zw_daxian'] == 'ming' else (ming + sg) % 12
    return [((d0 + sg * k) % 12, ju + 10 * k, 10) for k in range(12)]

def xiao_from(b: 'Birth') -> tuple[int, int]:
    return ([10, 7, 4, 1][b.yz % 4], 1 if b.male else -1)

def plate(b: Birth, F: dict, C: dict, ming: int) -> dict:
    s = b.s
    ny = B.nayin((b.gan(ming), ming))
    ju = JU[ny[-1]]
    A = main_stars(ju, b.d)
    C = dict(C, 天才=(ming + b.yz) % 12)
    shang, shi = ((ming - 7) % 12, (ming - 5) % 12)
    if s['zw_shangshi'] == 'zhongzhou' and (not b.fwd):
        shang, shi = (shi, shang)
    C['天伤'], C['天使'] = (shang, shi)
    miao = {'quan': QUAN, 'ming': MING, 'none': {}}[s['zw_liangdu']]
    if miao and s['zw_lv_fuza']:
        miao = FUZA | miao
    miao = {k: v.split() for k, v in miao.items()}
    if s['zw_miao_on'] and s['zw_miao_zi']:
        for n, row in json.loads(s['zw_miao_zi']).items():
            miao[n] = list(miao.get(n) or ['·'] * 12)
            for k, lv in row.items():
                miao[n][int(k)] = lv
    pos = {**A, **F, **C}
    hua = sihua(s)
    born = hua[B.G[b.yg]]
    sg = 1 if b.fwd else -1
    csg = sg if s['zw_cs'] == 'yinyang' else 1 if b.male else -1
    c0, j0, (x0, xd) = (cs_start(ju, s), B.SANHE['水金火木'[b.yz % 4]][1], xiao_from(b))
    ring = XIAO and XIAO(s, b.male)
    dx = steps(s, ming, ju, b.male, sg)
    cells, zihua = ([], [])
    for z in range(12):
        stars = []
        for kind, names in (('A', MAIN), ('B', FU), ('C', ZA)):
            for n in names:
                if pos.get(n) == z:
                    lv = miao[n][z] if n in miao else ''
                    stars.append(dict(n=n, k='D' if n in ('副截', '副旬') else kind, lv='' if lv == '·' else lv, hua=born.index(n) if n in born else None))
        k = next((i for i, x in enumerate(dx) if x[0] == z))
        cells.append(dict(z=Z[z], g=B.G[b.gan(z)], name=PALACES[(ming - z) % 12], shen=z == b.shen, laiyin=z > 1 and b.gan(z) == b.yg, stars=stars, bo=bo_at(F['禄存'], z, b.fwd), jq=JIANGQIAN[(z - j0) % 12], sq=SUIQIAN[(z - b.yz) % 12], cs=B.CS[(z - c0) * csg % 12], order=k, dx=[dx[k][1], dx[k][1] + dx[k][2] - 1], nian=[a for a, y in b.tai if y == z] if b.tai else (z - b.yz) % 12 + 1, xiao=[i + 1 + len(ring) * k for k in range(15) for i, p in enumerate(ring) if z in p] if ring else (z - x0) * xd % 12 + 1))
        for i, n in enumerate(hua[B.G[b.gan(z)]]):
            if pos.get(n) == z:
                zihua.append(dict(z=z, way='out', i=i, star=n))
            elif pos.get(n) == B.CHONG(z):
                zihua.append(dict(z=z, way='in', i=i, star=n))
    return dict(ming=ming, ju=ju, ju_name=JU_NAME[ju], ny=ny, cells=cells, zihua=zihua, pos=pos)

def cast(w: When, s: dict, male: bool) -> dict:
    b = Birth(w, s, male)
    F, C = minor_stars(b)
    fude = (b.ming - 10) % 12
    plates = {'tian': plate(b, F, C, b.ming), 'di': plate(b, F, C, b.shen), 'ren': plate(b, F, C, fude)}
    part = cal._part(w.used) if s['part_tip'] else ''
    tip = {'头': '生在时头十五分钟内，可参看地盘', '尾': '生在时尾十五分钟内，可参看人盘', '': ''}[part]
    return dict(kind='ziwei', male=male, yy=('阳' if b.yang else '阴') + ('男' if male else '女'), year=b.year, year_gz=B.gz((b.yg, b.yz)), month=b.m, hour=b.h, fwd=b.fwd, mingzhu=MINGZHU[b.ming if s['zw_mingzhu'] == 'gong' else b.yz], shenzhu=SHENZHU[b.yz], dou=Z[(b.h - (b.m - 1)) % 12], day_g=B.G[w.pillars[2][0]], hua=sihua(s), plates=plates, fangwei=FANGWEI, notes=[x for x in (b.leap_note, tip) if x])
HEADS = {'dx': '大', 'nian': '年', 'xiao': '小', 'yue': '月', 'ri': '日', 'shi': '时'}
_STAR = {'dx': '运', 'nian': '流', 'xiao': '小', 'yue': '月', 'ri': '日', 'shi': '时'}
SANSHA = [(5, 9, 1), (2, 6, 10), (11, 3, 7), (8, 0, 4)]

def flow_stars(key: str, g: int, z: int, h: int, s: dict) -> list[dict]:
    if not s['c3_liuyao']:
        return []
    lu = B.LU[g]
    ku, yu = kuiyue(g, s)
    L = [('禄', lu), ('羊', (lu + 1) % 12), ('陀', (lu - 1) % 12), ('魁', ku), ('钺', yu)]
    if s['c3_ly_changqu']:
        L += [('昌', LIUCHANG[g]), ('曲', LIUQU[g])]
    if s['c3_ly_ma']:
        L += [('马', MA[z % 4])]
    if s['c3_ly_luanxi']:
        L += [('鸾', (3 - z) % 12), ('喜', (9 - z) % 12)]
    if s['c3_ly_huoling']:
        a, b = huoling(z, h, s)
        L += [('火', a), ('铃', b)]
    return [dict(n=_STAR[key] + n, z=p) for n, p in L]

def flow(w: When, s: dict, male: bool, plate_key: str='tian', dx: int | None=None, year: int | None=None, month: int | None=None, leap: bool=False, day: int | None=None, hour: int | None=None, today: str | None=None, since: str | None=None) -> dict:
    b = Birth(w, s, male)
    ming = {'tian': b.ming, 'di': b.shen, 'ren': (b.ming - 10) % 12}[plate_key]
    ju = JU[B.nayin((b.gan(ming), ming))[-1]]
    hua, sg = (sihua(s), 1 if b.fwd else -1)
    st = steps(s, ming, ju, male, sg)
    turn = (lambda a: TURN(w.lunar, a)) if TURN and s['zw_daxian'] in WAYS else None
    y0 = w.lunar.year if turn else b.year
    layers: list[dict] = []

    def put(key: str, at: int, g: int, title: str, star_z: int | None=None, hua_g: int | None=None) -> None:
        z = at if star_z is None else star_z
        layers.append(dict(key=key, head=HEADS[key], at=at, g=B.G[g], gz=B.G[g] + Z[z], title=title, hua=hua[B.G[g if hua_g is None else hua_g]], stars=flow_stars(key, g, z, b.h, s)))
    first = st[0][1]
    dxs = [dict(k=0, text='起限前', sub='童限', at=ming, ages=[1, first - 1], years=[y0, y0 + first - 2])] if first > 1 else []
    for k, (z, a, n) in enumerate(st, 1):
        dxs.append(dict(k=k, text=f'{a}~{a + n - 1}', sub=B.G[b.gan(z)] + Z[z] + '限', at=z, ages=[a, a + n - 1], years=[y0 + a - 1, y0 + a + n - 2], **dict(since=str(cal.from_jdn(turn(a)))) if turn and y0 + a <= cal.YEARS[1] else {}))
    out = dict(dxs=dxs, layers=layers, years=[], months=[], days=[], hours=[], twelve=None)

    def follow(g: int, z: int) -> None:
        j0 = B.SANHE['水金火木'[z % 4]][1]
        tw = {}
        if s['c3_boshi']:
            tw['bo'] = [bo_at(B.LU[g], k, b.fwd) for k in range(12)]
        if s['c3_jiangqian']:
            tw['jq'] = [JIANGQIAN[(k - j0) % 12] for k in range(12)]
        if s['c3_suijian']:
            tw['sq'] = [SUIQIAN[(k - z) % 12] for k in range(12)]
        out['twelve'] = tw or None
    own = bool(w.own) and year is not None and (year <= cal.YEARS[1])
    if own and month is None:
        n = sui_day(w, year, since, today)
        year = lunar_from_jdn(n).year
    elif year is not None:
        n = last_day(year, month, leap, day, today)
    if XIAO and (year is not None or today):
        out['upto'] = str(cal.from_jdn(n)) if year is not None else today
    age = row = None
    if turn:
        out['turn'] = dict(say=SAY(w.lunar, None))
    if year is not None:
        age = year - y0 + 1
        if turn:
            row = sum((a <= age for _, a, _ in st))
            age, day0 = aged(w.lunar, year, n)
            out['turn'] = dict(age=age, say=SAY(w.lunar, day0))
        if turn or dx is None:
            dx = sum((a <= age for _, a, _ in st))
    if dx is None:
        return out
    dx = max(dxs[0]['k'], min(dx, len(st)))
    if dx:
        z = st[dx - 1][0]
        put('dx', z, b.gan(z), '大限')
        follow(b.gan(z), z)
    row = dx if row is None else max(dxs[0]['k'], min(row, len(st)))
    ya, yb = next((x for x in dxs if x['k'] == row))['years']
    out['dx'] = dx
    out['years'] = sui_list(w, ya, yb) if w.own else [dict(year=y, gz=B.gz(B.of60((y - 4) % 60)), age=y - y0 + 1) for y in range(ya, yb + 1)]
    if year is None:
        return out
    if age < 1:
        raise ValueError('这一年还没有出生')
    yg, yz = cal.year_at(w, year, n)
    if own:
        out['own'], out['age'] = (cal.OWN_SAY(w, n), age)
        if all((x.get('at') != out['own']['at'] for x in out['years'])):
            out['years'][:0] = [x for x in sui_list(w, year - 2, year) if x.get('at') == out['own']['at']]
    if dx == 0:
        if age > 6:
            raise ValueError('这一年已经起限了，请选大限')
        t = [0, 4, 5, 2, 10, 8][age - 1]
        at = (ming - t) % 12
        layers.append(dict(key='dx', head='童', at=at, g=B.G[b.gan(at)], gz=B.G[b.gan(at)] + Z[at], title='童限', hua=[], stars=[]))
    x0, xd = xiao_from(b)
    xz, ring = ((x0 + (age - 1) * xd) % 12, XIAO and XIAO(s, male))
    if ring:
        out['xa'] = xa = aged(w.lunar, year, n)[0]
        p = ring[(xa - 1) % len(ring)]
        xz = p[-1 if n >= HALF(w.lunar, xa) else 0]
    put('xiao', xz, b.gan(xz), '小限')
    put('nian', yz, yg, f"{(int(out['own']['at'][:4]) if own else year)}年", hua_g=None if s['zw_liuhua'] == 'nian' else b.gan(yz))
    follow(yg, yz)
    dou = {'nian': yz, 'yin': 2}.get(s['zw_liuyue'], (yz - (b.m - 1) + b.h) % 12)
    if s['c3_liuyao'] and s['c3_ly_sansha']:
        layers[-1]['stars'] += [dict(n=n, z=z) for n, z in zip(('飞奏', '飞将', '飞符'), SANSHA[yz % 4])]
        layers[-1]['stars'].append(dict(n='斗君', z=dou))
    out['dou'] = Z[dou]
    ms = months_of_year(year)
    list_ = sui_months(w, n) if own else [(year, m) for m in ms]
    list_ += [(year, m) for m in ms if (m.month, m.leap) == (month, leap) and (year, m) not in list_]
    out['months'] = [dict(year=y, m=m.month, leap=m.leap, name=m.name, days=m.days, gz=B.gz((cal.month_gan(w, yg, (m.month + 1) % 12, B.hu((y - 4) % 10, (m.month + 1) % 12)), (m.month + 1) % 12)), start=str(cal.from_jdn(m.start))) for y, m in list_]
    if month is None:
        return out
    lm = next((m for m in ms if m.month == month and m.leap == leap), None)
    if lm is None:
        raise ValueError(f'{year} 年没有这个月')
    shift = leap and (s['zw_liurun'] == 'next' or (s['zw_liurun'] == 'mid' and (day or 1) > 15))
    mz = (month + 1 + shift) % 12
    mat = (dou + month - 1 + shift) % 12
    carry = int(shift and month == 12)
    mgan = cal.month_gan(w, (yg + carry) % 10, mz, B.hu((year + carry - 4) % 10, mz))
    put('yue', mat, mgan, lm.name, star_z=mz)
    follow(mgan, mz)
    out['days'] = [dict(d=k + 1, name=cal.day_name(k + 1), gz=B.gz(cal.day_gz(lm.start + k)), date=str(cal.from_jdn(lm.start + k))) for k in range(lm.days)]
    if day is None:
        return out
    if not 1 <= day <= lm.days:
        raise ValueError('这个月没有这一天')
    dg = cal.day_gz(lm.start + day - 1)
    dat = (mat + day - 1) % 12
    put('ri', dat, dg[0], cal.day_name(day), star_z=dg[1])
    follow(dg[0], dg[1])
    out['hours'] = [dict(h=k, name=Z[k] + '时', gz=B.gz((B.shu(dg[0], k), k))) for k in range(12)]
    if hour is None:
        return out
    put('shi', (dat + hour) % 12, B.shu(dg[0], hour), Z[hour] + '时', star_z=hour)
    follow(B.shu(dg[0], hour), hour)
    return out

def today(w: When, s: dict, male: bool, now: When) -> dict:
    L = now.lunar
    return dict(year=L.year, month=L.month, leap=L.leap, day=L.day, hour=now.hour)
