from __future__ import annotations
import math
from dataclasses import dataclass, field
from datetime import datetime, time, timedelta, timezone
from functools import lru_cache
from zoneinfo import ZoneInfo
from . import base as B
from .lunar import LunarDate, from_jdn, jdn, lunar_from_jdn, lunar_to_jdn, months_of_year, seconds_to_midnight, solar_term_near
from .sky import frame, planets
from .sky.time import deltat, julday, revjul
JIEQI = '小寒 大寒 立春 雨水 惊蛰 春分 清明 谷雨 立夏 小满 芒种 夏至 小暑 大暑 立秋 处暑 白露 秋分 寒露 霜降 立冬 小雪 大雪 冬至'.split()
YEARS = (1602, 2397)
_R2D = 180 / math.pi

def _naive(jd: float) -> datetime:
    y, mo, d, h = revjul(jd)
    return datetime(y, mo, d) + timedelta(hours=h)

def beijing(jd: float) -> datetime:
    return _naive(jd + 8 / 24)

@lru_cache(maxsize=8192)
def term(y: int, i: int) -> float:
    y, i = (y + i // 24, i % 24)
    guess = julday(y, 1, 5, 12.0) + i * 15.2184
    tt = solar_term_near((285 + 15 * i) % 360, guess)
    return tt - deltat(tt)

def term_before(jd: float) -> tuple[int, int, float]:
    y = _naive(jd).year
    i = min(23, max(0, int((jd - julday(y, 1, 5, 12.0)) / 15.2184) + 1))
    while term(y, i) > jd:
        y, i = (y, i - 1) if i else (y - 1, 23)
    while term(*_next(y, i)) <= jd:
        y, i = _next(y, i)
    return (y, i, term(y, i))

def coming(w: 'When', n: int=4) -> list[list[str]]:
    (y, i, _), out = (w.term, [])
    for _ in range(n):
        y, i = _next(y, i)
        out.append([JIEQI[i], _iso(local_of(term(y, i), w.tz))])
    return out

def _next(y: int, i: int) -> tuple[int, int]:
    return (y, i + 1) if i < 23 else (y + 1, 0)

def equation_of_time(jd: float) -> float:
    tt = jd + deltat(jd)
    ra = planets.position('sun', tt, equatorial=True, speed=False)[0]
    app = (frame.gast(jd, tt) * _R2D - ra) / 360
    return (app - (jd - math.floor(jd)) + 0.5) % 1.0 - 0.5

def solar_of(jd: float, lon: float) -> datetime:
    return _naive(jd + lon / 360 + equation_of_time(jd))

def jd_of(local: datetime, tz: str) -> float:
    u = local.replace(tzinfo=ZoneInfo(tz)).astimezone(timezone.utc)
    return julday(u.year, u.month, u.day, u.hour + u.minute / 60 + (u.second + u.microsecond / 1000000.0) / 3600)

def local_of(jd: float, tz: str) -> datetime:
    return _naive(jd).replace(tzinfo=timezone.utc).astimezone(ZoneInfo(tz)).replace(tzinfo=None)

def day_gz(n: int) -> tuple[int, int]:
    return B.of60((n + 49) % 60)

def hour_branch(t: datetime) -> int:
    return (t.hour + 1) // 2 % 12

def year_month_gz(jd: float) -> tuple[tuple[int, int], tuple[int, int]]:
    y, i, _ = term_before(jd)
    yg = B.of60(((y if i >= 2 else y - 1) - 4) % 60)
    mz = (i // 2 + 1) % 12
    return (yg, (B.hu(yg[0], mz), mz))

def sui_year(jd: float, shou: str='yin') -> int:
    y, i, _ = term_before(jd)
    if shou == 'yin':
        return y if i >= 2 else y - 1
    return y + (i >= (22 if shou == 'zi' else 23))

@dataclass
class When:
    clock: datetime
    tz: str
    lon: float
    lat: float
    jd: float
    dst: int
    solar: datetime
    used: datetime
    n: int
    lunar: LunarDate
    pillars: list
    nong: list
    term: tuple
    notes: list[str] = field(default_factory=list)
    shou: str = 'yin'
    early: int = 0
    own: dict | None = None

    @property
    def hour(self) -> int:
        return self.pillars[3][1]

    @property
    def mb(self) -> int:
        return self.own['mb'] if self.own else self.pillars[1][1]

    @property
    def gwx(self) -> list[int]:
        return [B.WX.index(c) for c in self.own['wx']] if self.own else B.GWX

    @property
    def sheng(self):
        return OWN_SHENG if self.own else B.changsheng

    def public(self) -> dict:
        y, i, t = self.term
        ny, ni = _next(y, i)
        f = '%H:%M'
        return dict(clock=_iso(self.clock), solar=_iso(self.solar), used=_iso(self.used), tz=self.tz, lon=self.lon, lat=self.lat, dst=self.dst, lunar=lunar_dict(self.lunar), pillars=[B.gz(p) for p in self.pillars], nong=[B.gz(p) for p in self.nong], term=dict(name=JIEQI[i], at=_iso(local_of(t, self.tz)), next=JIEQI[ni], next_at=_iso(local_of(term(ny, ni), self.tz))), notes=self.notes, part=_part(self.used), weekday='一二三四五六日'[self.clock.weekday()], f=self.clock.strftime(f), **{'shou': self.shou} if self.shou != 'yin' else {}, **{'own': self.own} if self.own else {})
OWN = JIAZI = OWN_SAY = OWN_ALMANAC = OWN_SHENG = OWN_YUE = None

def year_at(w: When, year: int, n: int) -> tuple[int, int]:
    return OWN(end_of(n, w.tz), w.own['gan'])[0] if w.own and YEARS[0] <= year <= YEARS[1] else B.of60((year - 4) % 60)

def end_of(n: int, tz: str) -> float:
    return jd_of(datetime.combine(from_jdn(n), time(23, 59)), tz)

def year_no(w: When) -> int:
    y, (a, b) = (w.used.year, w.pillars[0])
    if w.own:
        k = round(1.18 + (y - 1991) / 82.7)
        return y + (b - (y - 4) - k + 6) % 12 - 6 + k
    return y + (B.i60(a, b) - (y - 4) + 30) % 60 - 30

def month_gan(w: When, yg: int, b: int, base: int) -> int:
    return OWN_YUE(w.own, yg, b, base) if w.own else B.hu(yg, b)

def yue_at(w: When, jd: float) -> tuple[int, int]:
    p = year_month_gz(jd)[1]
    if w.own:
        p = (month_gan(w, OWN(jd, w.own['gan'])[0][0], p[1], p[0]), p[1])
        p = (p[0], (p[1] + 6) % 12) if w.own['nan'] else p
    return p

def _iso(t: datetime) -> str:
    return (t + timedelta(microseconds=500000)).replace(microsecond=0).isoformat(sep=' ')

def _part(t: datetime) -> str:
    m = (t.hour * 60 + t.minute + 60) % 120
    return '头' if m < 15 else '尾' if m >= 105 else ''

def lunar_dict(L: LunarDate) -> dict:
    yp = B.of60((L.year - 4) % 60)
    m = ('闰' if L.leap else '') + '正二三四五六七八九十冬腊'[L.month - 1] + '月'
    return dict(year=L.year, month=L.month, day=L.day, leap=L.leap, gz=B.gz(yp), text=f'{B.gz(yp)}年{m}{day_name(L.day)}', month_name=m, day_name=day_name(L.day))

def day_name(d: int) -> str:
    if d in (10, 20, 30):
        return {10: '初十', 20: '二十', 30: '三十'}[d]
    return ('初', '十', '廿')[d // 10] + '一二三四五六七八九'[d % 10 - 1]

def when(clock: datetime, tz: str='Asia/Shanghai', lon: float=116.41, lat: float=39.9, *, dingshi: str='solar', wanzi: str='next', shou: str='yin') -> When:
    if not YEARS[0] <= clock.year <= YEARS[1]:
        raise ValueError(f'只能排 {YEARS[0]}–{YEARS[1]} 年')
    zone, notes = (ZoneInfo(tz), [])
    aware = clock.replace(tzinfo=zone)
    dst = int((aware.dst() or timedelta(0)).total_seconds() // 60)
    back = aware.astimezone(timezone.utc).astimezone(zone).replace(tzinfo=None)
    if back != clock:
        notes.append('这个钟点不存在：当天拨快夏令时，跳过了这一段')
    elif clock.replace(tzinfo=zone, fold=1).utcoffset() != aware.utcoffset():
        notes.append('这个钟点当天出现两次：夏令时拨回，按前一次算')
    if dst:
        notes.append(f'当时行夏令时，钟表快 {dst} 分钟')
    jd = jd_of(clock, tz)
    solar = solar_of(jd, lon)
    used = {'solar': solar, 'clock': clock - timedelta(minutes=dst), 'raw': clock}[dingshi]
    late = used.hour >= 23
    n = jdn(used.date()) + (1 if late and wanzi == 'next' else 0)
    L = lunar_from_jdn(n)
    notes += L.notes
    yg, mg = year_month_gz(jd)
    early = sui_year(jd, shou) - sui_year(jd)
    if early:
        li, yg = (yg, B.of60((B.i60(*yg) + early) % 60))
        notes.append(f"年柱照建子，从{('大雪' if shou == 'zi' else '冬至')}起已是{B.gz(yg)}年；照立春还是{B.gz(li)}年")
    dg = day_gz(n)
    hz = hour_branch(used)
    hg = (B.shu(dg[0] + (1 if late and wanzi == 'same' else 0), hz), hz)
    ly = B.of60((L.year - 4) % 60)
    lz = (L.month + 1) % 12
    t = term_before(jd)
    for a, b, word in ((t[2], jd, '刚交'), (jd, term(*_next(t[0], t[1])), '将交')):
        if (b - a) * 1440 < 30:
            nm = JIEQI[t[1] if word == '刚交' else (t[1] + 1) % 24]
            notes.append(f'离{nm}交节只有 {max(1, round((b - a) * 1440))} 分钟，月柱请再核对出生时刻')
    if clock.year < 1929 and min(jd - t[2], term(*_next(t[0], t[1])) - jd) < 1.5:
        notes.append('1929 年以前历书的交节与今天推算的可能差一天，月柱请核对当年历书')
    m = (used.hour * 60 + used.minute + 60) % 120
    if min(m, 119 - m) < 3:
        notes.append('离换时辰不到三分钟')
    return When(clock, tz, lon, lat, jd, dst, solar, used, n, L, [yg, mg, dg, hg], [ly, (B.hu(ly[0], lz), lz), dg, hg], t, notes, shou, early)
FIND_YEARS = (1800, 2100)
OWN_FIND = None

def find(gz: list[tuple[int, int]], tz: str='Asia/Shanghai', lon: float=116.41, lat: float=39.9, *, dingshi: str='solar', wanzi: str='next', shou: str='yin', years: tuple[int, int]=FIND_YEARS, own: tuple | None=None) -> list[tuple[datetime, datetime, datetime]]:
    (yg, yz), (_, mz), (dg, dz), (_, hz) = gz
    day, out, maybe = (B.i60(dg, dz), {}, None)
    cast = lambda w: w.pillars
    if own:
        mz, maybe, cast = own
        shou = 'yin'
    else:
        year = B.i60(yg, yz)
        offs = {1: [1 if shou == 'yin' else 0], 0: {'yin': [0], 'zi': [-1], 'dz': [0, -1]}[shou]}.get(mz, [0])
    jie, minute = ((mz - 1) % 12 * 2, timedelta(minutes=1))
    kw = dict(tz=tz, lon=lon, lat=lat, dingshi=dingshi, wanzi=wanzi, shou=shou)
    for y in range(years[0] - 1, years[1] + 2):
        if not YEARS[0] < y < YEARS[1]:
            continue
        rough = julday(y, 1, 5, 12.0) + jie * 15.2184
        if not maybe and (not any(((y - o - 4) % 60 == year for o in offs))):
            continue
        first = int(rough) - 4
        if first + (day - (first + 49)) % 60 > int(rough) + 36 or (maybe and (not maybe(rough + 15))):
            continue
        a, b = (local_of(term(y, jie), tz), local_of(term(y, jie + 2), tz))
        first = jdn(a.date()) - 1
        n = first + (day - (first + 49)) % 60
        if n > jdn(b.date()) + 1:
            continue
        d = datetime.combine(from_jdn(n), time())
        spans = [(-1, 1), (23, 24)] if hz == 0 else [(2 * hz - 1, 2 * hz + 1)]
        for h0, h1 in spans:
            h0 = max(h0, 0) if wanzi == 'same' else h0
            s, e = (d + timedelta(hours=h0), d + timedelta(hours=h1))
            shift = when(s + (e - s) / 2, **kw)
            off = shift.used - shift.clock
            lo = max(s - off, a.replace(second=0, microsecond=0) + minute)
            hi = min(e - off, b.replace(second=0, microsecond=0))
            lo = lo.replace(second=0, microsecond=0) + (minute if lo.second or lo.microsecond else timedelta())
            hi = hi.replace(second=0, microsecond=0)
            if hi - lo < minute:
                continue
            last = hi - minute
            for t in ((lo + (hi - lo) / 2).replace(second=0, microsecond=0), lo, last):
                if years[0] <= t.year <= years[1] and cast(when(t, **kw)) == list(gz):
                    u, v = (lo if cast(when(lo, **kw)) == list(gz) else t, last if cast(when(last, **kw)) == list(gz) else t)
                    out[t] = (t, u, v)
                    break
    return [out[k] for k in sorted(out)]

def from_lunar(year: int, month: int, day: int, leap: bool=False) -> datetime:
    ms = [m for m in months_of_year(year) if m.month == month and m.leap == leap]
    if not ms:
        raise ValueError(f"农历 {year} 年没有{('闰' if leap else '')}{month}月")
    if not 1 <= day <= ms[0].days:
        raise ValueError(f'这个月只有 {ms[0].days} 天')
    d = from_jdn(lunar_to_jdn(year, month, day, leap))
    return datetime(d.year, d.month, d.day)
