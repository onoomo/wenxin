# -*- coding: utf-8 -*-
"""范围数引擎参考实现（2027-01-02 破解，23 样本全字段回归全中）
规则来源: 古典《命学范围数起例门》先天诗诀/后天诗诀 + 服务端实测拟合
"""
GAN="甲乙丙丁戊己庚辛壬癸"; ZHI="子丑寅卯辰巳午未申酉戌亥"
# 先天诗诀(太玄数): 甲己子午九 乙庚丑未八 丙辛寅申七 丁壬卯酉六 戊癸辰戌五 巳亥四
XT={'甲':9,'己':9,'乙':8,'庚':8,'丙':7,'辛':7,'丁':6,'壬':6,'戊':5,'癸':5,
    '子':9,'午':9,'丑':8,'未':8,'寅':7,'申':7,'卯':6,'酉':6,'辰':5,'戌':5,'巳':4,'亥':4}
# 后天诗诀: 壬1丁2甲3辛4戊5癸6丙7乙8庚9己10(干序第10位,实测己=10); 支: 子1巳2寅3酉4辰戌5亥6午7卯8申9丑未10
HT_G={'壬':1,'丁':2,'甲':3,'辛':4,'戊':5,'癸':6,'丙':7,'乙':8, '庚':9,'己':10}
HT_Z={'子':1,'巳':2,'寅':3,'酉':4,'辰':5,'戌':5,'亥':6,'午':7,'卯':8,'申':9,'丑':10,'未':10}
G30="金火木土金"+"火水土金木"+"水土火木水"+"金火木土金"+"火水土金木"+"水土火木水"
NAYIN=''.join(c*2 for c in G30)  # 60甲子纳音五行

def xs(p): return XT[p[0]]+XT[p[1]]          # 柱太玄数和
def ht(p): return HT_G[p[0]]*10+HT_Z[p[1]]   # 柱后天数

def paipan(bazi, dayun):
    bz=[bazi.replace(' ','')[i*2:(i+1)*2] for i in range(4)]  # 年月日时
    innate = xs(bz[3])*100 + xs(bz[2])*10 + xs(bz[1])         # 先天数: 三位逆打(时日月)
    acquired = 10*sum(HT_G[p[0]] for p in bz) + sum(HT_Z[p[1]] for p in bz)
    total = innate + acquired                                  # 元数
    meeting = total                                            # 会数=元数
    initial = total                                            # 初限=元数
    grand = total + ht(dayun)                                  # 大运数
    middle = total + 10*(XT[bz[1][1]]+XT[bz[2][1]]+XT[bz[3][1]]) + XT[bz[0][1]]  # 中限
    final = middle + 9*(XT[bz[0][1]]-XT[bz[3][1]])             # 末限
    return dict(innateNumber=innate, acquiredNumber=acquired, totalRangeNumber=total,
                meetingNumber=meeting, initialLimit=initial, middleLimit=middle,
                finalLimit=final, grandCycleNumber=grand)

def nayin(p):
    g=GAN.index(p[0]); z=ZHI.index(p[1])
    for k in range(60):
        if k%10==g and k%12==z: return NAYIN[k]
