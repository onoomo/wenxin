# shim: 用 libephemeris (Swiss Ephemeris 兼容, DE440 内嵌) 替换 JPL bsp 天文层 —— 离线无 bsp
import math
import libephemeris as swe

def _lon_of(name, jd_tt):
    body = {'sun': 0, 'moon': 1}.get(name, None)
    if body is None:
        return None
    flg = swe.FLG_SWIEPH | swe.FLG_SPEED
    r = swe.calc_ut(jd_tt - 2451545.0 + 2451545.0, body, flg)  # calc_ut 用 JD(TT 即可)
    lon = r[0][0] % 360.0
    return lon

def position(name, jd_tt, equatorial=False, speed=False):
    # 心易只用黄经（太阳/月亮），返回 [lon, 0, 0, 0]
    lon = _lon_of(name, jd_tt)
    if lon is None:
        return [0.0, 0.0, 0.0]
    return [lon, 0.0, 0.0, 0.0]
