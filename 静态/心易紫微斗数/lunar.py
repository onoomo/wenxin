import json
import math
import zlib
from bisect import bisect_right
from dataclasses import dataclass, field
from datetime import date, timedelta
from functools import lru_cache
from pathlib import Path
from .lunar_hist import HIST
from .sky.planets import position
from .sky.time import deltat, julday
BEIJING = 8 / 24
BOUNDARY_SECONDS = 120
_JDN_ORDINAL = 1721425

def jdn(d: date) -> int:
    return d.toordinal() + _JDN_ORDINAL

def from_jdn(n: int) -> date:
    return date.fromordinal(n - _JDN_ORDINAL)

def _lon(body: str, tt: float) -> float:
    return position(body, tt, speed=False)[0]

def _wrap(x: float) -> float:
    return (x + 180) % 360 - 180

def _beijing(tt: float) -> float:
    return tt - deltat(tt) + BEIJING

def _day(tt: float) -> int:
    return math.floor(_beijing(tt) + 0.5)

def seconds_to_midnight(tt: float) -> float:
    f = (_beijing(tt) + 0.5) % 1
    return min(f, 1 - f) * 86400

@lru_cache(maxsize=1024)
def new_moon_near(tt: float) -> float:
    prev_t = prev_d = None
    for _ in range(30):
        d = _wrap(_lon('moon', tt) - _lon('sun', tt))
        if abs(d) < 1e-06:
            break
        if prev_t is not None and abs(d - prev_d) > 1e-12 and (abs(tt - prev_t) > 1e-12):
            rate = (d - prev_d) / (tt - prev_t)
            if 8.0 < rate < 17.0:
                step = d / rate
            else:
                step = d / 12.190749
        else:
            step = d / 12.190749
        prev_t, prev_d = (tt, d)
        tt -= step
        if abs(step) < 1e-07:
            break
    return tt

def solar_term_near(target: float, tt: float) -> float:
    prev_t = prev_d = None
    for _ in range(30):
        d = _wrap(_lon('sun', tt) - target)
        if abs(d) < 1e-07:
            break
        if prev_t is not None and abs(d - prev_d) > 1e-12 and (abs(tt - prev_t) > 1e-12):
            rate = (d - prev_d) / (tt - prev_t)
            if 0.85 < rate < 1.15:
                step = d / rate
            else:
                step = d / 0.98564736
        else:
            step = d / 0.98564736
        prev_t, prev_d = (tt, d)
        tt -= step
        if abs(step) < 1e-07:
            break
    return tt

@dataclass(frozen=True)
class LunarMonth:
    start: int
    days: int
    year: int
    month: int
    leap: bool
    new_moon_tt: float
    boundary: bool

    @property
    def name(self) -> str:
        return ('闰' if self.leap else '') + '正二三四五六七八九十冬腊'[self.month - 1] + '月'

def _solstice(y: int) -> float:
    return solar_term_near(270.0, julday(y, 12, 21, 12.0))

@lru_cache(maxsize=2048)
def _sui(y: int) -> tuple[LunarMonth, ...]:
    ws0, ws1 = (_solstice(y - 1), _solstice(y))
    ws0_day, ws1_day = (_day(ws0), _day(ws1))
    nm = new_moon_near(ws0)
    while _day(nm) > ws0_day:
        nm = new_moon_near(nm - 29.53)
    nxt = new_moon_near(nm + 29.53)
    while _day(nxt) <= ws0_day:
        nm = nxt
        nxt = new_moon_near(nm + 29.53)
    moons = [nm, nxt]
    while _day(moons[-1]) <= ws1_day:
        moons.append(new_moon_near(moons[-1] + 29.53))
    n = len(moons) - 2
    starts = [_day(m) for m in moons]
    if n == 13:
        terms = [_day(solar_term_near((270 + 30 * k) % 360, ws0 + 30.4369 * k)) for k in range(13)]
        has = [any((starts[i] <= t < starts[i + 1] for t in terms)) for i in range(n)]
        leap_i = next((i for i in range(1, n) if not has[i]), None)
    else:
        leap_i = None
    out, num, yr = ([], 11, y - 1)
    for i in range(n):
        leap = i == leap_i
        if i > 0 and (not leap):
            num += 1
            if num == 13:
                num, yr = (1, y)
        out.append(LunarMonth(starts[i], starts[i + 1] - starts[i], yr, num, leap, moons[i], seconds_to_midnight(moons[i]) < BOUNDARY_SECONDS))
    return tuple(out)

@lru_cache(maxsize=1)
def _calendar() -> dict:
    path = Path(__file__).with_name('calendar.zlib')
    if not path.is_file():
        return {}
    try:
        return json.loads(zlib.decompress(path.read_bytes()))
    except (OSError, zlib.error, ValueError):
        return {}

@lru_cache(maxsize=2048)
def months_of_year(y: int) -> tuple[LunarMonth, ...]:
    if (rows := _calendar().get(str(y))):
        return tuple((LunarMonth(*row) for row in rows))
    if y in HIST:
        n, out = (HIST[y][0], [])
        for w in HIST[y][1].split():
            m, days = map(int, w.split(':'))
            out.append(LunarMonth(n, days, y, abs(m), m < 0, new_moon_near(n + 0.17), False))
            n += days
        return tuple(out)
    return tuple((m for m in _sui(y) + _sui(y + 1) if m.year == y))

@lru_cache(maxsize=4096)
def spring_festival(y: int) -> int:
    return months_of_year(y)[0].start

def year_midpoint(y: int) -> int:
    a, b = (spring_festival(y), spring_festival(y + 1))
    return a + (b - a) // 2

@dataclass(frozen=True)
class LunarDate:
    jdn: int
    year: int
    month: int
    leap: bool
    day: int
    notes: tuple[str, ...] = field(default=())

    def __str__(self) -> str:
        m = ('闰' if self.leap else '') + '正二三四五六七八九十冬腊'[self.month - 1] + '月'
        d = self.day
        if d == 10:
            ds = '初十'
        elif d in (20, 30):
            ds = ('二' if d == 20 else '三') + '十'
        else:
            ds = ('初', '十', '廿')[d // 10] + '一二三四五六七八九'[d % 10 - 1]
        return f'{self.year}年{m}{ds}'

@lru_cache(maxsize=1024)
def _month_notes(m: LunarMonth) -> tuple[str, ...]:
    table = _calendar()
    if str(m.year) in table:
        return tuple(table['notes'].get(str(m.start), ()))
    notes = []
    nxt = new_moon_near(m.new_moon_tt + 29.53)
    if m.boundary or seconds_to_midnight(nxt) < BOUNDARY_SECONDS:
        notes.append('边界：合朔距子夜不足 2 分钟')
    sun = _lon('sun', m.new_moon_tt)
    for k in range(12):
        t = solar_term_near(30.0 * k, m.new_moon_tt + _wrap(30.0 * k - sun) / 0.9856)
        if m.start <= _day(t) < m.start + m.days and seconds_to_midnight(t) < BOUNDARY_SECONDS:
            notes.append('边界：中气距子夜不足 2 分钟')
    return tuple(notes)

@lru_cache(maxsize=1024)
def lunar_from_jdn(n: int) -> LunarDate:
    y = from_jdn(n).year
    if n < spring_festival(y):
        y -= 1
    ms = months_of_year(y)
    m = ms[bisect_right([x.start for x in ms], n) - 1]
    return LunarDate(n, m.year, m.month, m.leap, n - m.start + 1, _month_notes(m))

def lunar_to_jdn(year: int, month: int, day: int, leap: bool=False) -> int:
    ms = months_of_year(year)
    m = next((x for x in ms if x.month == month and x.leap == leap), None) or next((x for x in ms if x.month == month and (not x.leap)))
    return m.start + min(day, m.days) - 1
