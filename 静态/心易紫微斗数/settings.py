from __future__ import annotations
import json
from dataclasses import asdict, dataclass, replace
from .base import G

@dataclass(frozen=True)
class Opt:
    key: str
    group: str
    label: str
    default: object
    options: tuple = ()
    note: str = ''
    multi: bool = False
    kind: str = ''
    data: object = None

def P(key, group, label, options, default=None, note=''):
    opts = tuple(options)
    return Opt(key, group, label, opts[0][0] if default is None else default, opts, note)

def S(key, group, label, default, note=''):
    return Opt(key, group, label, default, (), note)
T, A, H, C3, F, C4, M = ('时间', '紫微 · 安星方法', '紫微 · 四化表', '紫微 · 三合盘', '紫微 · 飞星盘', '紫微 · 四化盘', '其他')
BZ, ZK = ('八字', '占课时间')
SIHUA_ALT = {'甲': ['廉破武阳', '廉破曲阳'], '乙': ['机梁紫阴'], '丙': ['同机昌廉'], '丁': ['阴同机巨'], '戊': ['贪阴右机', '贪阴阳机'], '己': ['武贪梁曲'], '庚': ['阳武阴同', '阳武同阴', '阳武府同', '阳武府相', '阳武同相'], '辛': ['巨阳曲昌', '巨阳武昌'], '壬': ['梁紫辅武', '梁紫府武', '梁紫相武'], '癸': ['破巨阴贪', '破巨阳贪']}
_SH_NOTE = {'庚': '明刻本《紫微斗数全书》作阳武同相', '壬': '《紫微斗数全书》通行本与明刻本作梁紫府武'}
OPTS: list[Opt] = [P('dingshi', T, '定时辰', [('solar', '真太阳时'), ('clock', '钟表时间（扣夏令时）'), ('raw', '钟表时间照用')]), P('pan_face', M, '盘上的字', [('kai', '楷体'), ('hei', '黑体'), ('song', '宋体')]), P('wanzi', T, '晚子时（23:00–00:00）', [('next', '视为次日'), ('same', '视为当日')], note='视为当日的，时干仍从次日起'), P('sui_shou', T, '岁首', [('yin', '立春（建寅）'), ('zi', '大雪（建子）'), ('dz', '冬至（建子）')], note='年柱从哪天换。各门、万年历共用；月柱、日柱、时柱三种都一样'), P('zk_dingshi', ZK, '定时辰', [('clock', '钟表时间'), ('solar', '真太阳时')], note='起课、起卦用；奇门、六壬、金口诀、太乙、六爻、梅花、小六壬都照这一项。钟表时间会扣掉夏令时'), P('zs_ren', '占课神煞', '日刃', [('all', '阴干也有'), ('yang', '只有阳干')], note='《六壬大全》十干都取禄前一位；《渊海子平》说五阴干没有刃'), P('zw_run', A, '闰月（本命盘）', [('mid', '月中分界'), ('next', '视为下月'), ('this', '视为本月')], note='《全书》：闰月生的算下一个月；默认照文墨天机，十五以前算本月、十六起算下月'), P('zw_month', A, '生月', [('nong', '农历月'), ('jie', '节气月')], note='安命身宫和月系星用。《全书》用农历月；按节气月排的是少数今人'), P('zw_liuyue', A, '流月', [('dou', '斗君起'), ('nian', '流年命宫起'), ('yin', '寅宫起')], note='正月落在哪一宫。《全书》用斗君；后两种是今人网文里的用法'), P('zw_liurun', A, '流月遇闰月', [('this', '同本月'), ('next', '同下月'), ('mid', '月中分界')], note='闰月走哪一宫，书里没有写'), P('zw_year', A, '换年', [('nong', '正月初一'), ('lichun', '立春')]), P('zw_tianma', A, '天马', [('year', '按年支安'), ('month', '按月支安')], note='《全书》按年支'), P('zw_liangdu', A, '亮度', [('quan', '《全书》'), ('ming', '明刻本'), ('none', '不显示')], note='这一项管十四主星、昌曲、禄存、羊陀火铃。文墨天机另有中州派、现代修订两种，表没有查到出处，不列'), S('zw_lv_fuza', A, '其余辅星和杂曜也标亮度', True, note='两本《全书》都没有列，照文墨天机盘上所标'), P('zw_kong', A, '截空旬空', [('both', '正副双星'), ('one', '单星')]), P('zw_shangshi', A, '天使天伤', [('normal', '常规'), ('zhongzhou', '中州派')], note='常规：交友天伤，疾厄天使；中州派：阴男阳女对调'), P('zw_kuiyue', A, '天魁天钺', [('xin_hu', '六辛逢虎马'), ('gx_ma', '庚辛逢马虎'), ('gx_hu', '庚辛逢虎马'), ('xin_ma', '六辛逢马虎')], note='前一字是天魁，后一字是天钺。明刻本《全书》作六辛逢马虎'), P('zw_mingzhu', A, '命主', [('gong', '《全书》'), ('nian', '中州派')], note='《全书》看命宫地支，中州派看生年地支'), P('zw_liuhua', A, '流年四化', [('nian', '用流年天干'), ('gong', '用流年命宫天干')]), P('zw_cs', A, '长生十二神顺逆', [('yinyang', '分阴阳'), ('nannv', '男顺女逆')], note='分阴阳：阳男阴女顺，阴男阳女逆；《全书》原文是男顺女逆'), P('zw_tu', A, '长生十二神起例', [('shui', '水土共长生'), ('huo', '火土共长生')], note='水土共长生，土局从申起；火土共长生，土局从寅起'), P('zw_daxian', A, '大限起宫', [('ming', '命宫'), ('fumu', '《全书》')], note='《全书》原文：顺行从父母宫起，逆行从兄弟宫起'), P('zw_huoling', A, '火星铃星', [('hour', '年支加生时'), ('year', '只看年支')], note='《全书》原文只看年支'), P('zw_yuede', A, '月德', [('si', '巳上起子'), ('zi', '子上起子')], note='《全书》原文是子上起子'), *[P(f'sh_{i}', H, f'{k}干', [(v, v) for v in SIHUA_ALT[k]], note=_SH_NOTE.get(k, '')) for i, k in enumerate(G) if len(SIHUA_ALT[k]) > 1], S('c3_xiao', C3, '小限', False, note='开了才有：盘下多一行小限，宫里写小限的宫名、四化、小星和虚岁。关着只看流年。三种盘共用'), S('c3_bayun', C3, '中宫显示八字大运', True), S('zw_bayun', C3, '盘下列八字大运', True, note='三种盘共用。中宫的八字大运另有开关'), P('c3_two', C3, '一宫星太多时', [('auto', '看屏幕'), ('one', '排一行'), ('two', '折两行')], note='排一行：杂曜跟主星同一排，那一宫的字横着收窄；折两行：字不收窄，多出的杂曜排到下面，手机上格子会高一点；看屏幕：手机排一行，平板和电脑折两行'), P('c3_open', C3, '打开时', [('year', '翻到今年'), ('natal', '只看本命')], note='翻到今年，盘上就有大限、流年的星；只对电脑和平板'), P('c3_panel', C3, '限流面板', [('flat', '平铺型'), ('tight', '紧凑型')]), S('c3_liunian', C3, '十二宫内显示流年虚岁', True), S('c3_liu_nian', C3, '限流盘显示流年', True), S('c3_sanfang', C3, '中宫显示三方四正线', True), S('c3_nong', C3, '中宫显示非节气四柱', True), S('c3_taiji', C3, '显示太极点转换标签', True), S('c3_zihua', C3, '显示自化箭头', True), S('c3_zihua_color', C3, '自化箭头用彩色', True), S('c3_zihua_bold', C3, '自化箭头加粗', True), S('c3_hgjsxc', C3, '显示华盖劫煞咸池', True), S('c3_de', C3, '显示天德月德龙德', True), S('c3_boshi', C3, '博士十二神随限流变化', False), S('c3_suijian', C3, '岁建十二神随限流变化', True), S('c3_jiangqian', C3, '将前十二神随限流变化', True), S('c3_blacksha', C3, '用黑字标六煞星', False), S('c3_boldstar', C3, '主星和辅星文字加粗', False), S('c3_liuyao', C3, '显示运曜和流曜', True), S('c3_ly_ma', C3, '\u3000限流天马', True), S('c3_ly_huoling', C3, '\u3000限流火星铃星', True), S('c3_ly_luanxi', C3, '\u3000限流红鸾天喜', True), S('c3_ly_changqu', C3, '\u3000限流文昌文曲', True), S('c3_ly_sansha', C3, '\u3000流年飞天三杀与斗君', True, note='飞奏、飞将、飞符即奏书、将军、直符，见《全书》「安飞天三杀诀」。原文只说飞入某三宫，三颗照原文次序一一对应'), S('cf_shensha', F, '显示神煞', True), S('cf_small', F, '显示小星', False), S('cf_shen', F, '显示身宫', True), S('cf_laiyin', F, '显示来因宫', True), S('cf_minghua', F, '显示命宫四化', True), S('cf_ding', F, '中宫显示定盘按钮', False), S('cf_bazi', F, '中宫显示八字和大运', False), S('cf_color', F, '用彩色多箭头标自化', True), S('cf_sanfang', F, '中宫显示三方四正线', False), S('c4_shensha', C4, '显示神煞', True), S('c4_rigan', C4, '显示日干四化', False), S('c4_taizuo', C4, '显示三台八座恩光天贵', False), S('c4_color', C4, '用彩色标四化和自化', False), S('c4_nian', C4, '显示流年和虚岁年龄', True), S('c4_bazi', C4, '中宫显示八字和大运', False), S('c4_ding', C4, '中宫显示定盘按钮', False), P('bz_fa', BZ, '排盘方式', [('zi', '子平'), ('lu', '禄命')], note='子平以日干为主；禄命是更早的古法，以生年为主，干为禄、支为命、纳音为身。起盘页上选'), P('bz_cols', BZ, '排好先列哪几柱', [('none', '只列四柱'), ('tms', '加胎命身'), ('yun', '加大运流年'), ('both', '全列')], note='盘上右上角随时能加、能收；手机上一次加一样'), P('bz_qiyun', BZ, '起运所用时刻', [('same', '同种时间相减'), ('wenmo', '文墨天机')], note='同种时间相减：出生与交节化成同一种时间再减；文墨天机：排盘时刻直接减北京时间的交节'), P('bz_base', BZ, '神煞以哪柱查', [('年日', '年柱和日柱'), ('日', '日柱'), ('年', '年柱')]), P('bz_taiyuan', BZ, '胎元', [('300', '三百日前'), ('gz', '干进一支进三')], note='三百日前：生日往前数三百日，看在哪个月（《三命通会》）；干进一支进三：由月柱推'), P('bz_ming', BZ, '命宫身宫的生月', [('jie', '节气月'), ('nong', '农历月'), ('zhong', '过中气算下月')], note='《三命通会》只说「何月生人」，没有写按哪一种。节气月就是月柱的月；过中气算下月，是照太阳过宫'), P('bz_dexiu', BZ, '德秀', [('both', '德秀都见'), ('any', '见一样就列')], note='书里只列了各月的德与秀，没有说缺一样算不算'), P('bz_kong', BZ, '空亡以哪柱查', [('年日', '年柱和日柱'), ('日', '日柱'), ('年', '年柱')], note='只管神煞那一行的空亡'), S('bz_tongzi', BZ, '童子煞', True, '通行的口诀，没有核到古籍'), P('bz_xiaoyun', BZ, '小运', [('shi', '从时柱起'), ('gu', '男丙寅女壬申'), ('none', '不显示')], note='从时柱起，逐年一位；男丙寅女壬申：男从丙寅顺数，女从壬申逆数'), P('bz_wenchang', BZ, '文昌的辛干', [('戌', '戌'), ('子', '子')], note='《张果星宗》作戌，今天通行作子'), P('bz_hongyan', BZ, '红艳', [('大', '《星学大成》'), ('三', '《三命通会》')], note='今天通行《星学大成》的歌'), S('bz_xianchi', BZ, '咸池只取与查柱纳音同类的', False, '《三命通会》卷二注：天干纳音于地同类方是'), S('bz_tiande', BZ, '天德只取天干', False, '《协纪辨方书》：天德不用地支'), Opt('bz_more', BZ, '另开的神煞', (), tuple(((x, x) for x in '阴刃 六厄 破碎 丧门 官符 死符 吊客 病符 天罗地网 月空 四废 日德 日贵 日刃 截路空亡'.split())), '默认不列的十五种', True), P('view', M, '默认盘式', [('sanhe', '三合'), ('sihua', '四化'), ('feixing', '飞星')]), S('fangwei', M, '盘上显示地理方位', True), S('part_tip', M, '时头时尾提示可参看地盘、人盘', True), S('sound', M, '点宫发音', True), P('timbre', M, '音色', [('ling', '清铃'), ('pure', '纯音'), ('string', '拨弦')]), S('touch', M, '触感反馈', True), S('anim', M, '盘上动画', False)]

def add(*opts: Opt) -> None:
    OPTS.extend(opts)

def after(key: str, *opts: Opt) -> None:
    i = next((i for i, o in enumerate(OPTS) if o.key == key)) + 1
    OPTS[i:i] = opts

def more(key: str, *opts: tuple) -> None:
    i = next((i for i, o in enumerate(OPTS) if o.key == key))
    OPTS[i] = replace(OPTS[i], options=OPTS[i].options + opts)

def defaults() -> dict:
    return {o.key: list(o.default) if o.multi else o.default for o in OPTS}
LEVELS = '庙旺得利平不陷·'

def table(v: object) -> str:
    try:
        t = json.loads(v) if isinstance(v, str) and len(v) < 20000 else {}
        out = {str(n)[:8]: {str(z): lv for z, lv in sorted(row.items(), key=lambda x: int(x[0])) if str(z) in map(str, range(12)) and len(lv) == 1 and (lv in LEVELS)} for n, row in sorted(t.items())[:200]}
    except (ValueError, TypeError, AttributeError):
        return ''
    out = {n: r for n, r in out.items() if r}
    return json.dumps(out, ensure_ascii=False, separators=(',', ':')) if out else ''

def merge(s: dict | None) -> dict:
    out = defaults()
    for o in OPTS:
        if s is None or o.key not in s:
            continue
        v, ok = (s[o.key], [x[0] for x in o.options])
        if o.kind == 'table':
            out[o.key] = table(v)
        elif o.multi:
            out[o.key] = [x for x in ok if isinstance(v, (list, tuple)) and x in v]
        elif ok:
            out[o.key] = v if v in ok else o.default
        elif isinstance(o.default, bool):
            out[o.key] = bool(v)
    return out

def schema() -> list[dict]:
    return [asdict(o) for o in OPTS]
