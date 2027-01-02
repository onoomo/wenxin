from __future__ import annotations
import re
from functools import lru_cache
from .luming import NOTES
from .paths import ROOT
DOC = ROOT / 'docs' / '起例与出处.md'
BOOK = {'全': '《紫微斗数全书》卷二', '明': '《紫微斗数全书》明刻本', '三': '《三命通会》', '大': '《星学大成》', '果': '《张果星宗》', '渊': '《渊海子平》', '协': '《协纪辨方书》', '中州': '中州派陆斌兆《紫微斗数讲义》', '通行': '通行，未核原典'}

def _clean(s: str) -> str:
    s = re.sub('\\[([^\\]]+)\\]\\([^)]+\\)', '\\1', s).replace('**', '')
    return re.sub('〔([^〕]+)〕', lambda m: BOOK.get(m[1], m[1]), s).strip()

def _rows(sec: str) -> list[list[str]]:
    out = []
    for ln in sec.splitlines():
        if ln.startswith('|') and (not re.match('\\|[-| ]+\\|$', ln)):
            out.append([c.strip() for c in ln.strip('|').split('|')])
    return out

def _part(t: str, a: str, b: str) -> str:
    i = t.index(a)
    return t[i:t.index(b, i + len(a))]

@lru_cache(maxsize=1)
def load() -> dict:
    t = DOC.read_text(encoding='utf8')
    zw: dict[str, dict] = {}
    main = _part(t, '### 2. 十四主星', '### 3.')
    for ln in main.splitlines():
        m = re.match('- \\*\\*(紫微一系|天府一系|紫微|天府)\\*\\*(.*)', ln)
        if not m:
            continue
        names = {'紫微': ['紫微'], '天府': ['天府'], '紫微一系': '天机 太阳 武曲 天同 廉贞'.split(), '天府一系': '太阴 贪狼 巨门 天相 天梁 七杀 破军'.split()}[m[1]]
        how, _, src = m[2].lstrip('：').partition('〔全〕')
        for n in names:
            zw[n] = dict(how=_clean(how if m[1] in ('紫微', '天府') else ('自紫微' if m[1] == '紫微一系' else '自天府') + how), src=BOOK['全'] + _clean(src) if src else BOOK['全'])
    for a, b, src0 in (('### 3. 有诀的辅星', '### 4.', ''), ('### 5. 杂曜', '### 6.', BOOK['全']), ('### 6. 杂曜', '### 7.', '')):
        for r in _rows(_part(t, a, b)):
            for n in re.split('[、，]', re.sub('（.*?）', '', r[0])):
                if len(n) == 2 and n != '出处':
                    zw[n] = dict(how=_clean(r[1]), src=_clean(r[2]) if len(r) > 2 else src0)
    ss: dict[str, dict] = {}
    table: dict[str, str] = {}
    head: list[str] = []
    for ln in _part(t, '### 神煞速查', '### 神煞的出处').splitlines():
        if not ln.startswith('|'):
            head = []
        elif not re.match('\\|[-| ]+\\|$', ln):
            r = [c.strip() for c in ln.strip('|').split('|')]
            if not head:
                head = r
                continue
            by: dict[str, str] = {}
            for k, v in zip(head[1:], r[1:]):
                if v and v != '—':
                    by[v] = by.get(v, '') + ('' if len(k) == 1 else '、' if v in by else '') + k
            table[re.sub('（.*?）', '', r[0])] = '；'.join((f'{k}见{v}' for v, k in by.items()))
    for a, b in (('### 神煞的出处', '### 设置里可以另开'), ('### 设置里可以另开', '### 干支关系')):
        for r in _rows(_part(t, a, b)):
            for n in re.split('[、，]', re.sub('（.*?）', '', r[0])):
                how = _clean(r[1])
                ss[n] = dict(how=how.replace('见表', table[n]) if '见表' in how else how, src=_clean(r[2]) if len(r) > 2 else '')
    return dict(ziwei=zw, shensha=ss, luming=NOTES)
