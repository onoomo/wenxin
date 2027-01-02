G, Z = ('甲乙丙丁戊己庚辛壬癸', '子丑寅卯辰巳午未申酉戌亥')
WX = '木火土金水'
GWX = [i // 2 for i in range(10)]
ZWX = [4, 2, 0, 0, 2, 1, 1, 2, 3, 3, 2, 4]
SHENGXIAO = '鼠牛虎兔龙蛇马羊猴鸡狗猪'
g, z = (G.index, Z.index)

def i60(a: int, b: int) -> int:
    if (a - b) % 2:
        raise ValueError(f'{G[a]}{Z[b]} 不成干支')
    return (6 * a - 5 * b) % 60

def of60(i: int) -> tuple[int, int]:
    return (i % 10, i % 12)

def i120(a: int, b: int) -> int:
    return 60 + i60(a, (b - 1) % 12) if (a - b) % 2 else i60(a, b)

def of120(i: int) -> tuple[int, int]:
    return of60(i) if i < 60 else ((i - 60) % 10, ((i - 60) % 12 + 1) % 12)

def gz(p) -> str:
    a, b = of60(p) if isinstance(p, int) else p
    return G[a] + Z[b]

def parse(s: str) -> tuple[int, int]:
    return (g(s[0]), z(s[1]))
NAYIN = '海中金 炉中火 大林木 路旁土 剑锋金 山头火 涧下水 城头土 白蜡金 杨柳木 泉中水 屋上土 霹雳火 松柏木 长流水 沙中金 山下火 平地木 壁上土 金箔金 覆灯火 天河水 大驿土 钗钏金 桑柘木 大溪水 沙中土 天上火 石榴木 大海水'.split()

def nayin(p) -> str:
    if isinstance(p, int):
        return NAYIN[p // 2]
    a, b = p
    if (a - b) % 2:
        return '土木金水火'[(a // 2 + 1 + b % 6 // 2 + 1) % 5]
    return NAYIN[i60(a, b) // 2]
CS = '长生 沐浴 冠带 临官 帝旺 衰 病 死 墓 绝 胎 养'.split()
SHENG = [z(c) for c in '亥午寅酉寅酉巳子申卯']

def changsheng(a: int, b: int) -> str:
    return CS[(b - SHENG[a]) * (1 if a % 2 == 0 else -1) % 12]
CANG = [[g(c) for c in x] for x in '癸 己癸辛 甲丙戊 乙 戊乙癸 丙庚戊 丁己 己丁乙 庚壬戊 辛 戊辛丁 壬甲'.split()]
_SS = ['比肩 劫财', '食神 伤官', '偏财 正财', '七杀 正官', '偏印 正印']

def shishen(a: int, b: int, wx=GWX) -> str:
    return _SS[(wx[b] - wx[a]) % 5].split()[0 if a % 2 == b % 2 else 1]

def kong(i) -> tuple[int, int]:
    a, b = of60(i) if isinstance(i, int) else i
    x = (b - a - 2) % 12
    return (x, (x + 1) % 12)

def hu(yg: int, b: int) -> int:
    return (yg % 5 * 2 + 2 + (b - 2) % 12) % 10

def shu(dg: int, b: int) -> int:
    return (dg % 5 * 2 + b) % 10

def rel(me: int, other: int) -> str:
    return ['同', '我生', '我克', '克我', '生我'][(other - me) % 5]
CHONG = lambda b: (b + 6) % 12
HE6 = [z(c) for c in '丑子亥戌酉申未午巳辰卯寅']
HE5 = lambda a: (a + 5) % 10
HAI = [z(c) for c in '未午巳辰卯寅丑子亥戌酉申']
SANHE = {'水': (8, 0, 4), '木': (11, 3, 7), '火': (2, 6, 10), '金': (5, 9, 1)}
XING = {0: 3, 3: 0, 2: 5, 5: 8, 8: 2, 1: 10, 10: 7, 7: 1, 4: 4, 6: 6, 9: 9, 11: 11}
MENG, ZHONG, JI = ((2, 5, 8, 11), (0, 3, 6, 9), (1, 4, 7, 10))
LU = [z(c) for c in '寅卯巳午巳午申酉亥子']
