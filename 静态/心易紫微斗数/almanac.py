from __future__ import annotations
from datetime import date, timedelta
from functools import lru_cache
from . import cal
from .base import CHONG, G, HE5, HE6, LU, SHENGXIAO, Z, gz, hu, i60, kong, nayin, of60, shu
from .cal import JIEQI, YEARS, beijing, day_gz, lunar_dict, term, year_month_gz
from .lunar import _day, _lon, _wrap, from_jdn, jdn, lunar_from_jdn
from .sky.time import deltat
from .settings import P, add
from .shensha import TIANDE, TIANSHE, YUEDE
add(P('al_mei', '万年历', '入梅出梅', [('bw', '逢丙入、逢未出'), ('rg', '逢壬入、逢庚出')], note='逢丙入、逢未出：芒种后第一个丙日入梅，小暑后第一个未日出梅；逢壬入、逢庚出：芒种后第一个壬日入，夏至后第一个庚日出'))
JIANCHU = '建除满平定执破危成收开闭'
HUANG = '青龙 明堂 天刑 朱雀 金匮 天德 白虎 玉堂 天牢 玄武 司命 勾陈'.split()
GOOD = {0, 1, 4, 5, 7, 10}
XIU = '角亢氐房心尾箕斗牛女虚危室壁奎娄胃昴毕觜参井鬼柳星张翼轸'
XIU_FULL = '角木蛟 亢金龙 氐土貉 房日兔 心月狐 尾火虎 箕水豹 斗木獬 牛金牛 女土蝠 虚日鼠 危月燕 室火猪 壁水貐 奎木狼 娄金狗 胃土雉 昴日鸡 毕月乌 觜火猴 参水猿 井木犴 鬼金羊 柳土獐 星日马 张月鹿 翼火蛇 轸水蚓'.split()
GUI = '丑未 子申 亥酉 亥酉 丑未 子申 丑未 午寅 巳卯 巳卯'.split()
XISHEN = '东北 西北 西南 南 东南'.split()
SHA = {8: '南', 0: '南', 4: '南', 2: '北', 6: '北', 10: '北', 5: '东', 9: '东', 1: '东', 11: '西', 3: '西', 7: '西'}
FEST_L = {(1, 1): '春节', (1, 15): '元宵', (2, 2): '龙抬头', (3, 3): '上巳', (5, 5): '端午', (7, 7): '七夕', (7, 15): '中元', (8, 15): '中秋', (9, 9): '重阳', (10, 1): '寒衣节', (10, 15): '下元', (12, 8): '腊八'}
FEST_S = {(1, 1): '元旦', (3, 8): '妇女节', (5, 1): '劳动节', (5, 4): '青年节', (6, 1): '儿童节', (7, 1): '建党节', (8, 1): '建军节', (9, 10): '教师节', (10, 1): '国庆节'}
_SINCE = {'妇女节': 1911, '劳动节': 1890, '青年节': 1949, '儿童节': 1950, '建党节': 1941, '建军节': 1933, '教师节': 1985, '国庆节': 1949, '元旦': 1912}

def qinglong(b: int) -> int:
    return (b - 2) % 6 * 2

def huangdao(month: int, b: int) -> int:
    return (b - qinglong(month)) % 12

def xiu(n: int) -> int:
    return (n + 11) % 28

def phase_near(target: float, tt: float) -> float:
    for _ in range(12):
        d = _wrap(_lon('moon', tt) - _lon('sun', tt) - target)
        tt -= d / 12.190749
        if abs(d) < 1e-06:
            break
    return tt

def _phases(a: int, b: int) -> dict[int, tuple[str, float]]:
    out, seen = ({}, set())
    for k, nm in enumerate(('朔', '上弦', '望', '下弦')):
        t = a - 32.0
        while t < b + 32:
            x = phase_near(90.0 * k, t)
            n = _day(x)
            if (nm, n) not in seen and a <= n < b:
                seen.add((nm, n))
                out[n] = (nm, x)
            t += 14
    return out

def _nth_stem(start: int, stem: int, k: int) -> int:
    return start + (stem - day_gz(start)[0]) % 10 + 10 * (k - 1)

@lru_cache(maxsize=64)
def specials(y: int, mei: str='bw') -> dict[int, list[str]]:
    T = lambda i, yy=y: jdn(beijing(term(yy, i)).date())
    out: dict[int, list[str]] = {}

    def put(n, s):
        out.setdefault(n, []).append(s)
    xz, lq = (T(11), T(14))
    (put(_nth_stem(xz, 6, 3), '初伏'), put(_nth_stem(xz, 6, 4), '中伏'), put(_nth_stem(lq, 6, 1), '末伏'))
    for i, nm in ((5, '春社'), (17, '秋社')):
        n = T(i)
        d = (4 - day_gz(n)[0]) % 10
        put(n + d if d <= 5 else n + d - 10, nm)
    n = T(10)
    put(n + ((2 if mei == 'bw' else 8) - day_gz(n)[0]) % 10, '入梅')
    n = T(12 if mei == 'bw' else 11)
    put(n + ((7 - day_gz(n)[1]) % 12 if mei == 'bw' else (6 - day_gz(n)[0]) % 10), '出梅')
    for yy in (y - 1, y):
        d0 = T(23, yy)
        for k in range(9):
            if from_jdn(d0 + 9 * k).year == y:
                put(d0 + 9 * k, '一二三四五六七八九'[k] + '九')
    return out

def _next_day_is_newyear(n: int) -> bool:
    L = lunar_from_jdn(n + 1)
    return L.month == 1 and L.day == 1

def day(n: int, terms: dict, phases: dict, mei: str='bw', own=None, shou: str='yin') -> dict:
    d = from_jdn(n)
    L, dg = (lunar_from_jdn(n), day_gz(n))
    end = n + 0.5 - 1 / 3 - 1e-06
    yg, mg = year_month_gz(end)
    if own is not None:
        yg = cal.OWN(end, own[0])[0]
        mg = (cal.OWN_YUE(dict(gan=own[0], yue=own[1]), yg[0], mg[1], mg[0]), mg[1])
    elif shou != 'yin':
        yg = cal.B.of60((cal.sui_year(end, shou) - 4) % 60)
    b, m = (dg[1], mg[1])
    fest = []
    if (L.month, L.day) in FEST_L and (not L.leap):
        fest.append(FEST_L[L.month, L.day])
    if _next_day_is_newyear(n):
        fest.append('除夕')
    nm = FEST_S.get((d.month, d.day))
    if nm and d.year >= _SINCE[nm]:
        fest.append(nm)
    sp = specials(d.year, mei).get(n, [])
    shen, td, yd = ([], TIANDE[Z[m]], YUEDE[m % 4])
    if td in G and dg[0] == G.index(td) or (td in Z and b == Z.index(td)):
        shen.append('天德')
    if dg[0] == G.index(yd):
        shen.append('月德')
    if td in G and dg[0] == HE5(G.index(td)) or (td in Z and b == HE6[Z.index(td)]):
        shen.append('天德合')
    if dg[0] == HE5(G.index(yd)):
        shen.append('月德合')
    if gz(dg) == TIANSHE[(m - 2) % 12 // 3]:
        shen.append('天赦')
    if gz(dg) in '甲子 乙丑 丙寅 丁卯 戊辰 己卯 庚辰 辛巳 壬午 癸未 己酉 庚戌 辛亥 壬子 癸丑'.split():
        shen.append('天恩')
    t1 = terms.get(n + 1)
    if t1 and t1[0] in (23, 11, 5, 17):
        shen.append('四离')
    if t1 and t1[0] in (2, 8, 14, 20):
        shen.append('四绝')
    if b == CHONG(yg[1]):
        shen.append('岁破')
    if b == CHONG(m):
        shen.append('月破')
    h = huangdao(m, b)
    q = qinglong(b)
    tm, ph = (terms.get(n), phases.get(n))
    c = CHONG(b)
    hours = [dict(gz=gz((shu(dg[0], k), k)), shen=HUANG[(k - q) % 12], good=(k - q) % 12 in GOOD) for k in range(12)]
    return dict(date=d.isoformat(), d=d.day, wk=d.weekday(), lunar=lunar_dict(L), gz=[gz(yg), gz(mg), gz(dg)], nayin=nayin(dg), term=dict(name=JIEQI[tm[0]], at=tm[1]) if tm else None, phase=dict(name=ph[0], at=ph[1]) if ph else None, fest=fest, special=sp, jian=JIANCHU[(b - m) % 12], huang=HUANG[h], good=h in GOOD, xiu=XIU_FULL[xiu(n)], shen=shen, chong=f'冲{SHENGXIAO[c]}（{G[(dg[0] + 6) % 10]}{Z[c]}）', sha='煞' + SHA[b], kong=''.join((Z[x] for x in kong(i60(*dg)))), xi=XISHEN[dg[0] % 5], gui=GUI[dg[0]], lu=Z[LU[dg[0]]], hours=hours, notes=list(L.notes))

@lru_cache(maxsize=48)
def month(y: int, m: int, mei: str='bw', own=None, shou: str='yin') -> dict:
    if not (YEARS[0] <= y <= YEARS[1] and 1 <= m <= 12):
        raise ValueError(f'只能查 {YEARS[0]}–{YEARS[1]} 年')
    a = jdn(date(y, m, 1))
    b = jdn(date(y + (m == 12), m % 12 + 1, 1))
    terms = {}
    for yy, i in ((y, (m - 1) * 2), (y, (m - 1) * 2 + 1), (y + (m == 12), m % 12 * 2)):
        t = beijing(term(yy, i))
        terms[jdn(t.date())] = (i, (t + timedelta(seconds=30)).strftime('%H:%M'))
    ph = {n: (nm, (beijing(x - deltat(x)) + timedelta(seconds=30)).strftime('%H:%M')) for n, (nm, x) in _phases(a, b).items()}
    return dict(year=y, month=m, days=[day(n, terms, ph, mei, own, shou) for n in range(a, b)])
