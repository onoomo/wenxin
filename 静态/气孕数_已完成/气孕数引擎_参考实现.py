import json
GAN="甲乙丙丁戊己庚辛壬癸"; ZHI="子丑寅卯辰巳午未申酉戌亥"
WX={1:'水',6:'水',2:'火',7:'火',3:'木',8:'木',4:'金',9:'金',5:'土',0:'土'}
PAL=['伦','己','雁','翡','乳','养','鬼','基']
# 标准十二长生: 长生起 木亥11 火寅2 金巳5 水土申8
STAGE_NAMES=['生','败','冠','官','旺','衰','病','死','墓','胞','胎','养']  # 长生沐浴冠带临官帝旺衰病死墓绝胎养
QISHI={'木':11,'火':2,'金':5,'水':8,'土':8}
def stage(wux, zhi): return STAGE_NAMES[(zhi - QISHI[wux]) % 12]
TRI={'○○○':'乾','○○●':'巽','○●○':'离','○●●':'艮','●○○':'兑','●○●':'坎','●●○':'震','●●●':'坤'}
BGT={'○○○○':('乾','本卦'),'○●○○':('乾','变卦'),'○○○●':('巽','本卦'),'○○●●':('巽','变卦'),
     '●○○●':('坎','本卦'),'●●○●':('坎','变卦'),'○●●○':('离','本卦'),'○○●○':('离','变卦'),
     '○●●●':('艮','本卦'),'○●○●':('艮','变卦'),'●●●●':('坤','本卦'),'●○●●':('坤','变卦'),
     '●●●○':('震','本卦'),'●●○○':('震','变卦'),'●○○○':('兑','本卦'),'●○●○':('兑','变卦')}

def core(bz):
    yuan=[((GAN.index(p[0])+1)%10) or 1 for p in bz]
    ying=[]
    for p in bz:
        z=(ZHI.index(p[1])+1)%10
        ying.append(z if z!=0 else 1)
    return yuan, ying

def palaces(yuan, ying):
    n=int(''.join(map(str,yuan)))*int(''.join(map(str,ying)))
    s=str(n)
    if len(s)<8: s=s+'0'
    digits=[int(c) for c in s[-8:]]
    four=[]; carry=0
    for i in (3,2,1,0):
        v=digits[2*i]+digits[2*i+1]+carry
        four.insert(0, v%10)
        carry=1 if v>=10 else 0
    if carry: four[0]=(four[0]+1)%10
    return digits, four

def liuchou(four, age):
    s=str(int(''.join(map(str,four)))*age).zfill(6)
    ds=[int(c) for c in s]
    p=ds[4]+ds[5]; carry=1 if p>=10 else 0; p%=10
    d4=(ds[3]+carry)%10
    return [(ds[0]+ds[1])%10, ds[2], d4, p]

def verify(fn):
    d=json.load(open(fn))['data']
    bz=[d['bazi'][i*2:(i+1)*2] for i in range(4)]
    yuan,ying=core(bz)
    ok=0; bad=[]
    def chk(n,e,g):
        nonlocal ok
        if e==g: ok+=1
        else: bad.append((n,e,g))
    chk('yuan',d['yuan'],int(''.join(map(str,yuan))))
    chk('ying',d['ying'],int(''.join(map(str,ying))))
    digits,four=palaces(yuan,ying)
    chk('palaceValues',d['palaceValues'],digits)
    chk('baseFourPositions',d['baseFourPositions'],four)
    total=sum(digits); mi=total%8 or 8
    chk('minggong',(d['minggong']['name'],d['minggong']['index'],d['minggong']['value']),(PAL[mi-1],mi-1,digits[mi-1]))
    dy=d['dayun']; idx=mi-1; start=1
    for k,rec in enumerate(dy):
        length=mi if k==0 else 10
        chk(f'dayun{k}',(rec['palace'],rec['value'],rec['wuxing'],rec['start'],rec['end']),
            (PAL[idx%8],digits[idx%8],WX[digits[idx%8]],start,start+length-1))
        idx+=1; start+=length
    for k,rec in enumerate(d['xiaoyun']):
        chk(f'xy{k}',(rec['palace'],rec['value'],rec['wuxing']),
            (PAL[(mi-1+k)%8],digits[(mi-1+k)%8],WX[digits[(mi-1+k)%8]]))
    ygan=GAN.index(bz[0][0]); yzhi=ZHI.index(bz[0][1])
    for rec in d['yearsData']:
        age=rec['age']; a=f'y{age}'
        lc=four if age==1 else liuchou(four,age)
        chk(a+'.yuanShiZhi',rec['yuanShiZhi'],lc)
        li=((ygan+age-1)%10,(yzhi+age-1)%12)
        chk(a+'.liunian',rec['liunian'],GAN[li[0]]+ZHI[li[1]])
        zs=''.join(stage(WX[x],li[1]) for x in lc)
        chk(a+'.allZhangSheng',rec['allZhangSheng'],zs)
        wz=WX[sum(lc)%10]
        chk(a+'.zhangsheng',rec['zhangsheng'],stage(wz,li[1]))
        chk(a+'.allWuXing',rec['allWuXing'],''.join(WX[x] for x in lc))
        chk(a+'.wuXing',rec['wuXing'],wz)
        chk(a+'.total',rec['total'],sum(lc))
        chk(a+'.num',rec['num'],sum(lc)%10)
        par=''.join('○' if x%2==1 else '●' for x in lc)
        chk(a+'.xianHouGua',(rec['xianHouGua'][0]['text'],rec['xianHouGua'][1]['text']),(TRI[par[0:3]],TRI[par[1:4]]))
        chk(a+'.baguaTimian',(rec['baguaTimian']['text'],rec['baguaTimian']['type']),BGT[par])
        chk(a+'.shangXiaShu',rec['shangXiaShu'],[(lc[0]+lc[1])%10,(lc[2]+lc[3])%10])
    print(f'{fn.split("/")[-1]}: {ok} 项吻合, {len(bad)} 项不符')
    for b in bad[:15]: print('  ✗',b)
    return bad

b1=verify('/workspace/wenxin/静态/气孕数/samples/01_基准_20270102_0830.json')
b2=verify('/workspace/wenxin/静态/气孕数/samples/02_换日期_20260615_1200.json')
