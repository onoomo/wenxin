# -*- coding: utf-8 -*-
"""
清华简《筮法》离线引擎（零外部依赖，Python 3.8+）

来源：易学工具 2.0.1 / etoolsapi.adniss.cn `/qinghuajian/index` 逆向。
本引擎还原服务端全部确定性衍生规则；起卦为随机蓍草模拟（服务端每次请求均随机），
因此无法按日期复现同一盘，但按经验概率分布本地随机起卦，输出结构与断语规则一致。

已验证：1838 盘历史样本 + 2400 盘随机爻值实时盘 + 4096 种四卦组合全量真值表。
- 卦名 / 辰爻 / 日卦 / 辰卦 / 吉凶 / 爻象：100% 精确公式或全量表
- 28 条卦象格局：22 条精确判据 + 5 条 4096 全量真值表；输出顺序与「上毁」重复均与服务端一致，0 误差
"""
import base64, json, random, datetime, re, itertools, struct, zlib

WX_GAN = "木木火火土土金金水水"
WX_ZHI = "水土木木土火火土金金土水"
COLOR = {"木": "green", "火": "red", "土": "brown", "金": "yellow", "水": "blue"}

# ── 内嵌 1900–2100 农历 / 十二节精确时刻 / 四柱干支（与乾坤四象占引擎同源）──
# 1900..2100 农历编码：bit16-19=闰月月份(0=无闰)，bit0..12=各月天数(1=30,0=29)
_LUNAR_INFO = (
    0x816d2, 0x752, 0xea5, 0x5164a, 0x64b, 0xa9b, 0x41556, 0x56a,
    0xb59, 0x21752, 0x752, 0x61b25, 0xb25, 0xa4b, 0x514ab, 0x2ad,
    0x56b, 0x20b69, 0xda9, 0x71d92, 0xe92, 0xd25, 0x51a4d, 0xa56,
    0x2b6, 0x415b5, 0x6d4, 0xea9, 0x21e92, 0xe92, 0x60d26, 0x52b,
    0xa57, 0x512b6, 0xb5a, 0x6d4, 0x30ec9, 0x749, 0x71693, 0xa93,
    0x52b, 0x60a5b, 0xaad, 0x56a, 0x41b55, 0xba4, 0xb49, 0x21a93,
    0xa95, 0x7152d, 0x536, 0xaad, 0x515aa, 0x5b2, 0xda5, 0x31d4a,
    0xd4a, 0x80a95, 0xa97, 0x556, 0x60ab5, 0xad5, 0x6d2, 0x40ea5,
    0xea5, 0x64a, 0x30c97, 0xa9b, 0x7155a, 0x56a, 0xb69, 0x51752,
    0xb52, 0xb25, 0x4164b, 0xa4b, 0x814ab, 0x2ad, 0x56d, 0x60b69,
    0xda9, 0xd92, 0x41d25, 0xd25, 0xa1a4d, 0xa56, 0x2b6, 0x605b5,
    0x6d5, 0xea9, 0x51e92, 0xe92, 0xd26, 0x30a56, 0xa57, 0x814d6,
    0x35a, 0x6d5, 0x516c9, 0x749, 0x693, 0x4152b, 0x52b, 0xa5b,
    0x2155a, 0x56a, 0x71b55, 0xba4, 0xb49, 0x51a93, 0xa95, 0x52d,
    0x40aad, 0xab5, 0x915aa, 0x5d2, 0xda5, 0x61d4a, 0xd4a, 0xc95,
    0x4152e, 0x556, 0xab5, 0x215b2, 0x6d2, 0x60ea5, 0x725, 0x64b,
    0x50c97, 0xcab, 0x55a, 0x30ad6, 0xb69, 0xb1752, 0xb52, 0xb25,
    0x61a4b, 0xa4b, 0x4ab, 0x5055b, 0x5ad, 0xb6a, 0x21b52, 0xd92,
    0x71d25, 0xd25, 0xa55, 0x514ad, 0x4b6, 0x5b5, 0x30daa, 0xec9,
    0x81e92, 0xe92, 0xd26, 0x60a56, 0xa57, 0x556, 0x406d5, 0x755,
    0x749, 0x30e93, 0x693, 0x7152b, 0x52b, 0xa5b, 0x5155a, 0x56a,
    0xb65, 0x4174a, 0xb4a, 0x81a95, 0xa95, 0x52d, 0x60aad, 0xab5,
    0x5aa, 0x40ba5, 0xda5, 0xd4a, 0x31c95, 0xc96, 0x7194e, 0x556,
    0xab5, 0x515b2, 0x6d2, 0xea5, 0x40e4a, 0x68b, 0x80c97, 0x4ab,
    0x55b, 0x60ad6, 0xb6a, 0x752, 0x41725, 0xb45, 0xa8b, 0x2149b,
    0x4ab,
)

# 1900..2100 十二节精确时刻（分钟偏移，zlib+struct '>2412I'）
_JIE_B64 = (
    "eNot2Gdc1uUeB+AbeICyVAQE2agpKu7M9rLytDtly4bZ0Rwo7nKgolnZ3nvaqWyZlWlDBR7AURnbXZZZtsuGWVmnztWn5wXv"
    "zC7/9/e3CCH30RBq5oW4sftCfHpciI/+HhImTQ+RjmeHSNNPIXHe7pDUq0tI2jwjJM8ZE0LebyHUfhDixg0J8e2Hh/iaYSFh"
    "8gch0ml5iLRcGBKvHRySet8QkrZsD8lz60IoGB7C2kEhbvybIT6jOsTXrgoJUweEyCFJIbJxcUhccH9I6rMtJG3rH5LndQ+h"
    "MBrCuqdC3ITMEN8hP8SvbR8Spt0RIl2uCpHNB4TE6/aHpH7HhaTt94Xk+beE0KljCG9HQtzEGSE+qzzEr5seEq7+IUS6vh0i"
    "W8aHxBuGhaT+i0LS+z+H5Gu/5P+Ifw3/UfyD+I/iX8Z/HX8X/gz+i/mX8j/FfyR/If+D/E/xP8rfPkQ6f85/I/8M/lX8afwH"
    "8j/BvyDElf4S4jP/CvFr9vGX8h8fIpt28jfzZ/JP4h8dQsf/hbD+I/7z+C/mP5t/Pf+j/Mfz9+Wfyv8uv2+Tt4L/If7W/O35"
    "2/LfzD+cPz4kzv+J/1D+m/jL+TNCWPM7/2T+6fzjQsKUnfyv8p/LP4j/+pC0dUdILt/EX8p/Hv96/jr+KP9A/gP5l/A/GZL6"
    "fs5/PP8A/vX8L/Dn8R/Cn8N/D/9Y/tb88fz/4n+C/x7+G/hHh7iSbfK2M8RXb+E/i78gRJqj/Mvk7Vf+8/hPCyHfe62p5h/A"
    "781q+/I/x1/Gn8efwn8R/2v8L/GfzN+F/17++/gXeq8/5K2Rfxr/WP5X+dvwH8C/iP9aeftB3n6Ut138F/L3kLeGkHj9Wv6D"
    "+UfxD+O/gP8o/pf4l/Ev5s9RL9/x382/kL+evzu/bOa/yf8Yfzt+71WbxK++Op/svT6Rty38hfzl/LP40+TtF/6x/KX86mtq"
    "E/+T/IP4j+CfL2875W07/2R+7zWhlt+brVVfV/fnT+Z/gf8JeVPD75/IfxR/f/50/uv5b+Kfrd7VS8da/hH8F/I/ot7Vy5w9"
    "/DfxT5C3XfL2mbxt49cbOnfkX8u/kj+O/3L+i+TtO/5G/hP41dea/vyL+WfxF/Jn8Y/gj/K/xX82f2/+R/kf47+dP17eNvHP"
    "5r+aP8qfx9+eX43VfMmvVtIv4Vcvk9bwP8SvXub7Pr0W8O/i/4B/Cr/vMy7KX8m/hD9f3rxXy538N6qXTfxH8B/O38S/jF/v"
    "yczmT+S/mn+wvH0tb75lX/W1Tf+Zdzd/Mf/B/DP51dfaEeqFvYuMbj6H/3R+PW677zn/hxByv+Kv4z+G/2j+bvwP8I/kT9Rv"
    "/+BXL5uf5X+a/3j+zvyy3N5PzQJ5+5E/yn8lv17V+xn+A/iT+eV57Xx5+07evpG37fyn82fzV/Cv4E/gl+d5I+VN/1m3g/80"
    "/sH8h/I/zT+NvwN/W/5L+Ffyv87/Mv9d5oXelvanefEd/5X8enrTdv4m/lz+Mv7p/Cnytpf/P7F5cQb/W/w38vfkP4R/snpp"
    "US++fUEJ/1n8K/lf51/E30bePuS/jn+evDXG5kUv/lr+J/n1ww4Hea9f+cfxHydvn8ub9+o3gP8Bfu+VeyP/KP5Gfv0tql4m"
    "FYdI4X7+x/gfCEk99bfNZ/CfLm+f8Nfy9+bvzp/Gv4B/iPf6Td728p/Cv4R/Kf+p/F35b+dXY7Wl8mY+dl7KfxG/+urzPH8K"
    "fzv+Jfy3ytteefuav5H/GP6D+V/j16v66aHbR/OP4jdPa8zTsUv5n+e/OyRM/Iu/gf8a/mn86/h78vfkX8f/PL/e0z5F3n7h"
    "916devLX87/Ln8+/kN88LSjiP4B/Kv84/nP5V/Ev5C/mL+KfJW+fyNtufjNm3RX8b/PX8KuvafrhId/w38N/p7x9zP8vft8m"
    "dxC/PI/1fdJu5J/Mv4P/Rf6z+O0PPe8LSZv2h+TZf/A/yD9bvXypXj7hf4f/MP4E/uf4n5K3n/kv5b9M3vapl838+k/GEfwF"
    "/LfwX8avvhYk8g/l13/KzdPCi/kH8j8emxf64dQv+N/gH8Z/Of8r/Jn8Zmlu6xCqv+a3/6SdyX8Y/1P86qUphz+bfyL/Vv5t"
    "/FP5z+V/g38J/13y9rt6eYd/Iv8E/jX8ffkH8jfzv8pv/8k4UN6+5D+XPz/Wb71tH/W11XuV38zflT+R31tlXsE/iH8J/xz+"
    "Iv4e/Gpm21fy9k0IOZ/xr+OX57Qu/AfwT+I/OkQaPwqJ5Tv4+/M/xv8k/7H8BfxmRbr9qvo//Owdzfjmw/kH8t8mb7/zB377"
    "5JpZ8vaRvLXwv85fEOu39/M/KG/fx+bFCHn7U94+iM2LQ/kz+OfxmzEb93ov+0zfU/mX8es/Ocv47wlxY/aH+NQ9Ib6qmf9Y"
    "fvXSuJx/OX8r/mn8M/jT5e1n/sv5/83fj/9Bfvtks/1kvv7WazT/RvVinuZfw38hfwX/y/x3yNveWL8dwz+e3xts1X/KD+Ov"
    "53+RX21lRuTtc37vdYj5uPE9fv2wby/+h/kf53+Afwr/Fv53+V/izwiRgk/47ZPlN4Wk4k/47T+zL5G3X/g38R/J34P/QP6J"
    "/N6raZe8+bO97MObX+Y3T/Mv5B8QmxcL+Ifzr+O/n/9Eft+y99P86fx5/Cv57ZPj/5C3r/jX8+sNnX/lX8Svvvr8j38cv10j"
    "ZwL/2fwr+J/lvyEkTPiKfwX/5fzD+e3Dm4r57Rq5vk/NUv40ft8nar+aZJZ2bMu/gv9N/vb88jxHf87vy9+Wfwr/lfzH8i/i"
    "t0+2tOVP5S9VL/bVufpPwbX8+s94vSfjVf475e0Xfv/mjeprgd25j31s27H8dsOcE/nleYxvk6rHVZ3Hr9YL7P+NPfiL+e3D"
    "G38KyWW/8z/ML89jP1Qv9fwv8Mta4Rb+ufzXytuH/Gfz2w3zzPha831cH/5c72UeTb6c34xp3ipvu/hP4l/Bv5rfe63ty38n"
    "/xz+ofyV/HrWxgH8R/M/zH8Qv90wR/+JfsFvXqcO5E/lt08WnBQiDd+GxLnqpXgI/9v8eknuJP4z+V/kl4noBHmzCxc+wn8K"
    "/1n8L/N35ZfnvM38r/Gneq/f+Bv4e3sv37T5SX6zq7f62mJfnav/FLjZ1ibzj+F3w9T2iPXbi/jdIwvszn0mxObFtyFkf83/"
    "Dn9PfvtV5V7+8/lz+Wv43+bvxv84/4v8Z/AXx+ZFGf8F/K/xz+TP5+/Ev+CfeTHHPp/3HP918vYpv/eqfpbf7dLRTtZczm/f"
    "6/UV/5X8slzge66xT44/lV//qT2YXz/sbAa37Ja3L/ntY1vtP+Vr+f1E3adjEkN8OzdD5Qb+XiGSr14afJ+5z/In8buXyxbw"
    "d+aP4x/Bfxb/IfyyVniOvO3nj/CP4v9AvXzBv5B/JH9tbF7Y9ybt4jcfm93X89VXr1p+++pcszR/B/8b/H/Pd/tYjXtqypH8"
    "ifzL+Cv5O/PrP+X2yWz3aXRGiBu9kd8+XPlASChlz7f/N7iX59q3e7jH3YbJZXaNXD29Wn8ea5am2YmrfuL/N38Wv/cq38Df"
    "h/95fv0nbyi//lPivdIn8ZtHk57gt5M1Z/F72152gi2t+DvE7iP9fNye2LxwT00x2zvV8c/gv07evMFW71XuvbL9RM/gf4H/"
    "bv5R/NX89pOGvvxH8bt5Nmbzy2bOO/yL+RPkzQ5RtSrWb+1kjTfw3+W99vNP55fnPDtTrf2nZCS/Gqt2z066ht+MaZKHeXv4"
    "L1AvjfK2k38+/2X8b/K7X2rsM5Pr+c2YlpP4z+Z/jb8X/zH85mk0i9+t0M5MqnQfld7BfzG/epmrXnpMCkkt5vWs/fzmaXWZ"
    "vG3nd8NU2fcmfMuvBhov4ze7iuv4T+V3f+Xaf2qa+NVXekqs39qFO6qBpjf53+F3v2x+hb+S/9LYvPBe7fXcmsH8z/CrgRb3"
    "9bX2h9738Lflz+cXiKp9/GZpOzd5ZTK/WZqvBur1tzn27R56SssGftnMsRRUD+XXm1Pv4r+C3/6vb0cavVf5CfxL+O2rs+U5"
    "V0+vce+X6A1p+k90LX+evO3md1/P+y+/b7T5Zv5H+H3PNR349fL25/N34i/jHyRve+TtL/4SeftC3n4LIctPlXk6ui9/eoiv"
    "2M3v++TLXP0Sfvdsjy78z/DLc46dsvoI/nv5r+E/hf8x/uH8yfxp/HPk7U/+VP7l/LfJ227+NbH93C5cuJx/OL+37WnH2mz/"
    "mWOe5uvptd/wn8zfWd5+5Lf7dMrkX8Nvf+h9JP8b/LKctYH/Wf64EJ/iJq94lb9ViOQ18Zfx2x+6/8A/gV82c/Sf6F/8Q/nV"
    "cFUC/1B+O1lDnbx9xO+9NjaoF7dO7nX8w/hfj80L+8NE87FwLr/9f96x/C/G7ovj1Is3rl3O7/ZKtz9Uv8GfIm/mY7N7bb7b"
    "t3di7L4wS7P8VNl/RrkXUhbzTw0J4zfw38V/LL966b6a/wR+u3m2+zS6ld++mtpK3jbyd/de9smGh/jNo+IMfv2tzG6YqwZq"
    "+vHfwO/ejBbxy0OhPDT+wK8395wub/bVOe6vPO9Ve7u8ea90O0T1rbF++zy/e23+WHnbyn8J/0T+Kfzu01F2nxT/jwr7w/hn"
    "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"
    "Vfaf0eZpyrv81/Cv4J8S67duhe7qq2Uav9s0ZzB/Lr99NbWYfwe/+sp3Xzfcwb+M/2j+v/dV3zPT91m9k79biG/t5l/5BP+H"
    "/Pfzu5dn6W9dv+VXL9Pf5LejVB7Lfx2/nrvK9xl3pLypgfee4X+b/9/ytoc/m19Pr3pY3uzaKf/lH8Lv7867gP8A/mJ+93jL"
    "OfweOMd+Ev2F/5jYvHhF3n7kf4X/P/zX8bfi13/K6kLI2Mq/NMSN2Me/mr+U35/NnsDfiX8wfz2/PE+X5w7yXNmO/wL+TH77"
    "3rgIf5R/Kv8j/EX88jzje/6H+OV5lFmXUspvfxhvPua5B+vca7PtD90X8HfiP0Pe9J9oLX9EveiHld6r1H2drwYaevPbH3qo"
    "+Y3X8tvlM97gv4nf27a+iV9/G6t+s4tD5N2/61c2u97O35f/Cv426uVTfrtbG/fmqpvVyzr+efyH8dv/i7xX0538Ffz2+arj"
    "+OU55Th5+5y/s7x9xH8vfyW/DLnNk2fl8OtZUe81+gN+/bByMP+1/Oq33j0yNzX2+xz7WJn7K0OIVp/Lfz+//rYywu+2y1Iv"
    "774UEme28A/nT+DvL28f878emxcr+M2jEvt/zpBYvzWri9z8TVfwq5UsNVCVxj+EP4X/zVi/fTnWb2/lz+JfJW9f8Os/Ue81"
    "2nu1G8+vvkrVV357/g3y9hP/PP5CfrdXxlD+3vx6Z+v+If6t9/kz+Bv45/E/y39YSGrYyp/Evzw2L+r4b+UfwC9rOd3+6bdl"
    "yfwPxeaFXpLVXt4+4+8qb5/y385fx++mqjuRv1Te3HjNT/M38/ue0TP5b+Z3v1R8z6+X533B/wj/Gn73Zsuv/HpPxkD+Vvx2"
    "gdZJ/EtDwhi3QtZi/kv5zaOudtAG3+ca92mmHlExif9l/tH85lGJfdJdH9nwmry5j4rMyKZsft+ng/2ksp6/Nb88rx7Lr3fm"
    "2v/r2vDrJd3UV7P+M/Mp/nP4O/GP4C/gX88fz+8GrtcP5zzK34d/E38ivyJftZvf9zlYnt+yX41xi2ddzX8Iv3nUxf3SsJB/"
    "Fb8dpeIE/vLYvPiAX+/MtqNvsE/OWszvfmncxW+X6WCfr7xPvZjvbW/h78c/jt8++Z57bbZe0o2peRD/VH4zuGovvyykuAEq"
    "7lQv/u4893u9e23OFfK2h//ev+fF/wF80BXf"
)


def _jie_table():
    raw = zlib.decompress(base64.b64decode(_JIE_B64))
    vals = struct.unpack(">2412I", raw)
    return [vals[i * 12:(i + 1) * 12] for i in range(201)]


_JIE_TABLE = _jie_table()
_LUNAR_EPOCH = datetime.date(1900, 1, 31)   # 农历 1900 年正月初一 = 甲辰日
_DAY_EPOCH_GAN, _DAY_EPOCH_ZHI = 0, 4       # 甲(0) 辰(4)


def _leap_month(ly):
    return (_LUNAR_INFO[ly - 1900] >> 16) & 0xF


def _month_days(ly, idx):
    return 30 if (_LUNAR_INFO[ly - 1900] >> idx) & 1 else 29


def _month_index(ly, lm, leap):
    lmp = _leap_month(ly)
    if leap:
        return lm                      # 闰月排在 lm 月之后，占 lm 位
    return lm - 1 + (1 if lmp and lm > lmp else 0)


def _next_month(ly, lm, leap):
    lmp = _leap_month(ly)
    if not leap and lm == lmp:
        return ly, lm, True
    if leap or lm < 12:
        return ly, lm + 1, False
    return ly + 1, 1, False


def solar_to_lunar(sy, sm, sd):
    """公历 -> (农历年, 农历月, 农历日, 是否闰月)"""
    target = datetime.date(sy, sm, sd)
    if target < _LUNAR_EPOCH:
        raise ValueError("仅支持 1900-01-31 之后的日期")
    cur = _LUNAR_EPOCH
    ly, lm, leap = 1900, 1, False
    while cur <= target:
        dim = _month_days(ly, _month_index(ly, lm, leap))
        nxt = cur + datetime.timedelta(days=dim)
        if target < nxt:
            return ly, lm, (target - cur).days + 1, leap
        cur = nxt
        ly, lm, leap = _next_month(ly, lm, leap)
    raise ValueError("日期超出数据表范围")


def lunar_to_solar(ly, lm, ld):
    """农历 -> 公历 (y, m, d)；负月号表示闰月（与 lunar.num 的 --M- 写法一致）"""
    if not (1900 <= ly <= 2100):
        raise ValueError("农历年超出 1900-2100 范围")
    leap = (lm < 0)
    lm = abs(lm)
    cur = _LUNAR_EPOCH
    y, m, lp = 1900, 1, False
    while (y, m, lp) != (ly, lm, leap):
        if y > ly:
            raise ValueError("无效农历日期")
        cur += datetime.timedelta(days=_month_days(y, _month_index(y, m, lp)))
        y, m, lp = _next_month(y, m, lp)
    cur += datetime.timedelta(days=ld - 1)
    return cur.year, cur.month, cur.day


def jie_minutes(year):
    """返回该年 12 个节距当年 1/1 00:00 北京时间的分钟数"""
    return _JIE_TABLE[year - 1900]


def hour_zhi_index(hh):
    """23:00-01:00 子(0), 01-03 丑(1), ..."""
    return ((hh + 1) // 2) % 12


def bazi(sy, sm, sd, hh, mm):
    """按服务端口径计算四柱干支序号：年/月/日/时 (gan_idx, zhi_idx)"""
    dt = datetime.datetime(sy, sm, sd, hh, mm)
    jan1 = datetime.datetime(sy, 1, 1)
    mins = int((dt - jan1).total_seconds() // 60)
    jies = jie_minutes(sy)
    k = -1
    for i, v in enumerate(jies):
        if mins >= v:
            k = i
        else:
            break
    # 年柱：立春（jies[1]）精确时刻分界
    year_gz = (sy - 4) % 60 if mins >= jies[1] else (sy - 1 - 4) % 60
    year_gan = year_gz % 10
    year_zhi = year_gz % 12
    # 月柱：十二节精确时刻分界，月干五虎遁
    if k == -1:
        month_zhi = 0                      # 大雪后、小寒前 -> 子月
        month_year_gan = (sy - 1 - 4) % 10
    else:
        month_zhi = (k + 1) % 12           # 小寒->丑, 立春->寅, ..., 大雪->子
        month_year_gan = year_gan
    yin_yue_gan = ((month_year_gan % 5) * 2 + 2) % 10
    month_gan = (yin_yue_gan + (month_zhi - 2) % 12) % 10
    # 日柱：23:00 换日，以 1900-01-31 甲辰日为基准
    day_idx = (datetime.date(sy, sm, sd) - _LUNAR_EPOCH).days + (1 if hh >= 23 else 0)
    day_gan = (_DAY_EPOCH_GAN + day_idx) % 10
    day_zhi = (_DAY_EPOCH_ZHI + day_idx) % 12
    # 时柱：五鼠遁（按换日后日干）
    hz = hour_zhi_index(hh)
    hg = ((day_gan % 5) * 2 + hz) % 10
    return ((year_gan, year_zhi), (month_gan, month_zhi),
            (day_gan, day_zhi), (hg, hz))


NAYIN = (
    "海中金", "炉中火", "大林木", "路旁土", "剑锋金", "山头火", "涧下水", "城头土", "白蜡金", "杨柳木",
    "泉中水", "屋上土", "霹雳火", "松柏木", "长流水", "沙中金", "山下火", "平地木", "壁上土", "金箔金",
    "覆灯火", "天河水", "大驿土", "钗钏金", "桑柘木", "大溪水", "沙中土", "天上火", "石榴木", "大海水",
)
CN_NUM = "〇一二三四五六七八九"
LUNAR_MONTH = ("", "正月", "二月", "三月", "四月", "五月", "六月",
               "七月", "八月", "九月", "十月", "冬月", "腊月")


def _cn_year(y):
    return "".join(CN_NUM[int(c)] for c in str(y))


def _cn_day(d):
    if d <= 10:
        return "初" + CN_NUM[d] if d < 10 else "初十"
    if d < 20:
        return "十" + CN_NUM[d - 10]
    if d == 20:
        return "二十"
    if d < 30:
        return "廿" + CN_NUM[d - 20]
    return "三十"


def _na_yin(g, z):
    n = (g + 10 * ((5 * ((z - g) // 2)) % 6)) % 60
    return NAYIN[n // 2]


def _xun_kong(g, z):
    x = (z - g) % 12
    return ZHI[(x + 10) % 12] + ZHI[(x + 11) % 12]


def _bazi_block(g, z):
    wg = WX_GAN[g]
    wz = WX_ZHI[z]
    return {"gan": GAN[g], "ganColor": COLOR[wg], "zhi": ZHI[z],
            "zhiColor": COLOR[wz], "naYin": _na_yin(g, z), "xunkong": _xun_kong(g, z)}

# 三爻奇偶 -> 卦名（清华简古名：劳=坎、罗=离），216/216 验证
PARITY2GUA = {(1,1,1):'乾', (1,1,0):'巽', (1,0,1):'罗', (1,0,0):'艮',
              (0,1,1):'兑', (0,1,0):'劳', (0,0,1):'震', (0,0,0):'坤'}
# 日干与卦（isDayTrigram），10/10 零冲突
DAY_GAN_GUA = {'甲':'乾','乙':'坤','丙':'艮','丁':'兑','戊':'劳','己':'罗',
               '庚':'震','辛':'巽','壬':'乾','癸':'坤'}
# 日支与卦（isChenTrigram），12/12 零冲突（六周期）
DAY_ZHI_GUA = {'子':'震','丑':'巽','寅':'劳','卯':'罗','辰':'艮','巳':'兑',
               '午':'震','未':'巽','申':'劳','酉':'罗','戌':'艮','亥':'兑'}
ZHI = '子丑寅卯辰巳午未申酉戌亥'
GAN = '甲乙丙丁戊己庚辛壬癸'
MONTH_SEASON = {z:('春' if i in (2,3,4) else '夏' if i in (5,6,7) else
                   '秋' if i in (8,9,10) else '冬') for i,z in enumerate(ZHI)}
SEASON_NUM = {'春':8,'夏':5,'秋':9,'冬':4}
SIX = ('兑','劳','巽','罗','艮','震')
MALE = {'乾','震','劳','艮'}
LEFT = {'罗','艮','震','巽'}
OPP = {'乾':'坤','坤':'乾','兑':'艮','艮':'兑','罗':'劳','劳':'罗','震':'巽','巽':'震'}
SHU = {'兑','艮'}  # "数"
UP_DESTROY_PAIRS = {('乾','巽'),('乾','兑'),('乾','罗'),
                    ('坤','震'),('坤','艮'),('坤','劳')}
YAOXIANG_TEXT = {int(k):v for k,v in {"4": "四之象为地，为圆，为鼓，为珥，为环，为踵，为雪，为露，为霰", "5": "五象为天，为日，为贵人，为兵，为血，为车，为方，为忧、惧，为饥", "8": "八象为风，为水，为言，为飞鸟，为肿胀，为鱼，为罐筒，在上为醪，下为汰", "9": "九象为大兽，为木，为备戒，为首，为足，为蛇，为曲，为玦，为弓、琥、璜"}.items()}
SIX_AUSPICIOUS = {"子|兑": "少吉", "子|艮": "大吉", "子|劳": "少凶", "子|震": "大凶", "子|巽": "大凶", "丑|兑": "少吉", "丑|劳": "少凶", "丑|震": "大凶", "丑|艮": "大吉", "丑|罗": "大吉", "丑|巽": "大凶", "寅|巽": "大吉", "寅|艮": "大凶", "寅|震": "大吉", "寅|劳": "少吉", "寅|兑": "少凶", "寅|罗": "大凶", "卯|兑": "少凶", "卯|震": "大吉", "卯|劳": "少吉", "卯|罗": "大凶", "卯|巽": "大吉", "卯|艮": "大凶", "辰|巽": "大吉", "辰|兑": "少凶", "辰|罗": "大凶", "辰|震": "大吉", "辰|劳": "少吉", "辰|艮": "大凶", "巳|巽": "少吉", "巳|艮": "少凶", "巳|劳": "大吉", "巳|罗": "少凶", "巳|兑": "大凶", "巳|震": "少吉", "午|罗": "少凶", "午|震": "少吉", "午|劳": "大吉", "午|巽": "少吉", "午|兑": "大凶", "午|艮": "少凶", "未|巽": "少吉", "未|艮": "少凶", "未|罗": "少凶", "未|震": "少吉", "未|兑": "大凶", "未|劳": "大吉", "申|艮": "少吉", "申|巽": "少凶", "申|震": "少凶", "申|兑": "大吉", "申|罗": "少吉", "申|劳": "大凶", "酉|劳": "大凶", "酉|艮": "少吉", "酉|巽": "少凶", "酉|罗": "少吉", "酉|震": "少凶", "酉|兑": "大吉", "戌|震": "少凶", "戌|兑": "大吉", "戌|艮": "少吉", "戌|劳": "大凶", "戌|罗": "少吉", "戌|巽": "少凶", "亥|震": "大凶", "亥|艮": "大吉", "亥|劳": "少凶", "亥|罗": "大吉", "亥|巽": "大凶", "亥|兑": "少吉", "子|罗": "大吉"}
QK_AUSPICIOUS = {"3|子|乾": "大凶", "3|子|坤": "大凶", "4|子|坤": "大吉", "4|丑|坤": "大吉", "5|丑|坤": "大凶", "5|丑|乾": "吉", "6|丑|坤": "大吉", "6|丑|乾": "吉", "1|丑|乾": "大凶", "1|丑|坤": "吉", "2|丑|乾": "大吉", "2|丑|坤": "吉", "3|丑|坤": "大凶", "4|寅|坤": "大凶", "4|寅|乾": "大凶", "5|寅|乾": "吉", "5|寅|坤": "大吉", "6|寅|乾": "吉", "6|寅|坤": "大凶", "1|寅|坤": "吉", "1|寅|乾": "大吉", "2|寅|坤": "吉", "3|寅|乾": "大吉", "3|寅|坤": "大吉", "4|卯|坤": "大凶", "4|卯|乾": "大凶", "5|卯|坤": "大吉", "5|卯|乾": "吉", "6|卯|坤": "大凶", "1|卯|乾": "大吉", "1|卯|坤": "吉", "2|卯|乾": "大凶", "2|卯|坤": "吉", "3|卯|坤": "大吉", "4|辰|乾": "大凶", "5|辰|乾": "吉", "5|辰|坤": "大吉", "6|辰|乾": "吉", "1|辰|乾": "大吉", "1|辰|坤": "吉", "2|辰|坤": "吉", "3|辰|坤": "大吉", "3|辰|乾": "大吉", "4|辰|坤": "大凶", "5|巳|坤": "少吉", "5|巳|乾": "吉", "6|巳|乾": "吉", "6|巳|坤": "少凶", "1|巳|乾": "少吉", "1|巳|坤": "吉", "2|巳|坤": "吉", "2|巳|乾": "少凶", "3|巳|乾": "少吉", "3|巳|坤": "少吉", "4|巳|坤": "少凶", "4|巳|乾": "少凶", "5|午|乾": "吉", "5|午|坤": "少吉", "6|午|坤": "少凶", "6|午|乾": "吉", "1|午|坤": "吉", "2|午|乾": "少凶", "2|午|坤": "吉", "3|午|坤": "少吉", "3|午|乾": "少吉", "4|午|乾": "少凶", "4|午|坤": "少凶", "6|未|乾": "吉", "6|未|坤": "少凶", "1|未|乾": "少吉", "2|未|乾": "少凶", "2|未|坤": "吉", "3|未|坤": "少吉", "3|未|乾": "少吉", "4|未|乾": "少凶", "4|未|坤": "少凶", "5|未|坤": "少吉", "5|未|乾": "吉", "6|申|乾": "吉", "6|申|坤": "少吉", "1|申|乾": "少凶", "1|申|坤": "吉", "2|申|坤": "吉", "2|申|乾": "少吉", "3|申|乾": "少凶", "3|申|坤": "少凶", "4|申|坤": "少吉", "4|申|乾": "少吉", "5|申|坤": "少凶", "5|申|乾": "吉", "6|酉|坤": "少吉", "6|酉|乾": "吉", "1|酉|乾": "少凶", "1|酉|坤": "吉", "2|酉|坤": "吉", "2|酉|乾": "少吉", "3|酉|坤": "少凶", "3|酉|乾": "少凶", "4|酉|乾": "少吉", "4|酉|坤": "少吉", "5|酉|乾": "吉", "5|酉|坤": "少凶", "6|戌|坤": "少吉", "1|戌|坤": "吉", "1|戌|乾": "少凶", "2|戌|坤": "吉", "2|戌|乾": "少吉", "3|戌|坤": "少凶", "3|戌|乾": "少凶", "4|戌|乾": "少吉", "5|戌|乾": "吉", "6|戌|乾": "吉", "1|亥|坤": "吉", "1|亥|乾": "大凶", "2|亥|坤": "吉", "2|亥|乾": "大吉", "3|亥|坤": "大凶", "3|亥|乾": "大凶", "4|亥|乾": "大吉", "4|亥|坤": "大吉", "5|亥|乾": "吉", "5|亥|坤": "大凶", "6|亥|坤": "大吉", "6|亥|乾": "吉", "6|子|坤": "大吉", "1|子|坤": "吉", "1|子|乾": "大凶", "2|子|坤": "吉", "4|子|乾": "大吉", "5|子|坤": "大凶", "1|午|乾": "少吉", "6|卯|乾": "吉", "6|辰|坤": "大凶", "1|未|坤": "吉", "5|戌|坤": "少凶", "4|戌|坤": "少吉", "6|子|乾": "吉", "2|辰|乾": "大凶", "2|子|乾": "大吉", "4|丑|乾": "大吉"}
YAO_PROB = {"7": 0.4227291409782162, "6": 0.3628579257432525, "8": 0.1535484312919578, "9": 0.017365392519523223, "5": 0.042231812577065354, "4": 0.0012672968899849295}

def auspicious(gua, month_zhi, interval):
    if gua in SIX:
        return SIX_AUSPICIOUS.get(month_zhi + '|' + gua, '吉')
    return QK_AUSPICIOUS.get(f'{interval}|{month_zhi}|{gua}',
                             SIX_AUSPICIOUS.get(month_zhi + '|' + (
                                 '乾' if gua=='乾' else '坤'), '吉'))

def yao_xiang(vals):
    """依 8/5/9/4 次序返回肴象；6/7 无肴象。"""
    s = {v for v in vals if v in (4,5,8,9)}
    if not s: return ['无']
    return [YAOXIANG_TEXT[v] for v in (8,5,9,4) if v in s]

def interval_from_lunar(lunar_day):
    """农历日 -> dayInterval (1..6)，每 5 日一段，三十归入第 1 段。"""
    m = re.search(r'(\d+)', str(lunar_day))
    n = int(m.group(1)) if m else 1
    return 1 if n in (29,30) else min(6, n//5 + 1)

def _feats_base(d):
    SEASON=MONTH_SEASON
    SPRING=SEASON_NUM
    t=d['trigrams']; bz=d['baZiInfo']
    s=SEASON[bz['month']['zhi']]; F={}
    for q in 'ABCD':
        x=t[q]; g=x['trigram']
        v=(x['top'],x['mid'],x['down'])
        F[q+'卦']=g
        F[q+'爻']=v
        F[q+'纯']=len(set(v))==1
        F[q+'纯7']=set(v)=={7}
        F[q+'纯6']=set(v)=={6}
        F[q+'肴']=any(z in (4,5,8,9) for z in v)
        F[q+'肴数']=sum(z in (4,5,8,9) for z in v)
        F[q+'阳7']=sum(z==7 for z in v)
        F[q+'左']=g in LEFT
        F[q+'男']=g in MALE
        F[q+'季数']=SPRING.get(s) in v
        F[q+'吉']=x['auspicious']
        F[q+'吉凶']='吉' if '吉' in x['auspicious'] else '凶'
        for p in ('top','mid','down'): F[q+'.'+p]=x[p]
        for z in (4,5,6,7,8,9): F[q+'有'+str(z)]=z in v
    for a,b in itertools.combinations('ABCD',2):
        ga,gb=t[a]['trigram'],t[b]['trigram']
        F[a+b+'同']=ga==gb
        F[a+b+'对']=OPP.get(ga)==gb
        F[a+b+'对偶']=(ga,gb)
    F['左数']=sum(F[q+'左'] for q in 'ABCD')
    F['男数']=sum(F[q+'男'] for q in 'ABCD')
    F['吉数']=sum(F[q+'吉凶']=='吉' for q in 'ABCD')
    F['纯数']=sum(F[q+'纯'] for q in 'ABCD')
    F['肴总数']=sum(F[q+'肴数'] for q in 'ABCD')
    F['阳7总数']=sum(F[q+'阳7'] for q in 'ABCD')
    F['季']=s; F['月支']=bz['month']['zhi']; F['dayInterval']=d['dayInterval']
    F['日干']=bz['day']['gan']; F['日支']=bz['day']['zhi']
    for z in (4,5,8,9): F['全有'+str(z)]=any(F[q+'有'+str(z)] for q in 'ABCD')
    F['季数命中']=sum(F[q+'季数'] for q in 'ABCD')
    return F

def _extra_base(d):
    t=d['trigrams']; F={}
    for g in ('乾','坤','兑','艮','劳','罗','震','巽'):
        F['卦数'+g]=sum(t[q]['trigram']==g for q in 'ABCD')
    for p in ('top','mid','down'):
        F['层7数.'+p]=sum(t[q][p]==7 for q in 'ABCD')
        F['层阳.'+p]=sum(t[q][p] in (7,9) for q in 'ABCD')
        F['层肴.'+p]=sum(t[q][p] in (4,5,8,9) for q in 'ABCD')
        for v in (4,5,6,7,8,9): F[f'层{p}={v}数']=sum(t[q][p]==v for q in 'ABCD')
    for a,b in (('A','C'),('B','D'),('A','B'),('C','D')):
        F[a+b+'7数']=sum(t[a][p]==7 or t[b][p]==7 for p in ('top','mid','down'))
        F[a+b+'同7层']=sum(t[a][p]==7 and t[b][p]==7 for p in ('top','mid','down'))
    F['总7']=sum(t[q][p]==7 for q in 'ABCD' for p in ('top','mid','down'))
    F['纯乾数']=sum(t[q]['trigram']=='乾' and len({t[q][p] for p in ('top','mid','down')})==1 for q in 'ABCD')
    F['纯坤数']=sum(t[q]['trigram']=='坤' and len({t[q][p] for p in ('top','mid','down')})==1 for q in 'ABCD')
    return F


def features(d):
    F=_feats_base(d)
    F.update(_extra_base(d))
    return F

# ---- 22 条 100% 精确格局判据 ----
def _exact_patterns(d, F):
    t=d['trigrams']; g=lambda q: t[q]['trigram']
    P=[]
    if F['吉数']==1: P.append('三凶同吉')
    if F['吉数']==3: P.append('三吉同凶')
    if F['男数']==3: P.append('三男同女')
    if F['男数']==1: P.append('三女同男')
    if F['男数']==4: P.append('纯牡')
    if F['男数']==0: P.append('纯牝')
    if F['左数']==3: P.append('三左同右')
    if F['左数']==1: P.append('三右同左')
    if F['卦数乾']>=2: P.append('乾之萃')
    if F['卦数坤']>=2: P.append('坤之萃')
    if OPP.get(g('B'))==g('D'): P.append('妻夫相见（左上、右上）')
    if OPP.get(g('A'))==g('C'): P.append('妻夫相见（左下、右下）')
    if g('A')=='乾' and g('C')=='坤': P.append('昭穆')
    if any(g(q) in SHU for q in 'AC'): P.append('数而入')
    if any(g(q) in SHU for q in 'BD'): P.append('数而出')
    if (g('A'),g('B')) in UP_DESTROY_PAIRS:
        P.append('上毁')
    if (g('C'),g('D')) in UP_DESTROY_PAIRS:
        P.append('上毁')
    if sum(t[q]['mid'] in (5,7,9) for q in 'ABCD') in (0,4): P.append('同次于四位之中')
    s=MONTH_SEASON[d['baZiInfo']['month']['zhi']]; n=SEASON_NUM[s]
    if n and any(t[q][p]==n for q in 'ABCD' for p in ('top','mid','down')):
        P.append({'春':'春见八','夏':'夏见五','秋':'秋见九','冬':'冬见四'}[s])
    if (g('A'),g('B')) in (('震','艮'),('巽','兑')): P.append('见覆数（右上、右下）')
    if (g('C'),g('D')) in (('震','艮'),('巽','兑')): P.append('见覆数（左上、左下）')
    return P
# ── 5 条格局精确真值表：4096 种四卦组合全量枚举，0 误差 ──
GUA_ORD = ('乾','坤','兑','艮','劳','罗','震','巽')
ML_NAMES = ('五虚同一虚','六虚','同和','妻夫同人','见遂日')
ML_MASK = (
    0x659a9a65659a659a813c3c81813c813c956a6a95956a956a21cccc2121cc21cc05f0f00505f005f0a95656a9a956a95601a4a40101a401a4ff0000ffff00ff009a0065656565009a3c0081818181003c6a0095959595006acc002121212100ccf0000505050500f05600a9a9a9a90056a4000101010100a40000ffffffff00009a65659a659a659a3c81813c813c813c6a95956a956a956acc2121cc21cc21ccf00505f005f005f056a9a956a956a956a40101a401a401a400ffff00ff00ff0065659a006565009a81813c008181003c95956a009595006a2121cc00212100cc0505f000050500f0a9a95600a9a900560101a400010100a4ffff0000ffff000065656565009a009a81818181003c003c95959595006a006a2121212100cc00cc0505050500f000f0a9a9a9a9005600560101010100a400a4ffffffff000000009a659a659a65659a3c813c813c81813c6a956a956a95956acc21cc21cc2121ccf005f005f00505f056a956a956a9a956a401a401a40101a400ff00ff00ffff00650065000065009a810081000081003c950095000095006a21002100002100cc05000500000500f0a900a90000a9005601000100000100a4ff00ff0000ff00009a9a9a9a9a9a9a9a3c3c3c3c3c3c3c3c6a6a6a6a6a6a6a6accccccccccccccccf0f0f0f0f0f0f0f05656565656565656a4a4a4a4a4a4a4a40000000000000000,
    0x65650000650065008181000081008100959500009500950021210000210021000505000005000500a9a90000a900a9000101000001000100ffff0000ff00ff65000000000000658100000000000081950000000000009521000000000000210500000000000005a9000000000000a90100000000000001ff000000000000ff65000065006500658100008100810081950000950095009521000021002100210500000500050005a90000a900a900a90100000100010001ff0000ff00ff00ff000065000000006500008100000000810000950000000095000021000000002100000500000000050000a900000000a900000100000000010000ff00000000ff000000000065006500000000008100810000000000950095000000000021002100000000000500050000000000a900a900000000000100010000000000ff00ff65006500650000658100810081000081950095009500009521002100210000210500050005000005a900a900a90000a90100010001000001ff00ff00ff0000ff0000000000000065000000000000008100000000000000950000000000000021000000000000000500000000000000a9000000000000000100000000000000ff65656565656565658181818181818181959595959595959521212121212121210505050505050505a9a9a9a9a9a9a9a90101010101010101ffffffffffffffff,
    0x6500650065000065650065006500006500000000000000000000000000000000650065006500006500000000000000006500650065000065009a009a009a9a0000000000000000000000000000000000009a009a009a9a00009a009a009a9a000000000000000000009a009a009a9a00000000000000000000000000000000006500650065000065650065006500006500000000000000000000000000000000650065006500006500000000000000006500650065000065009a009a009a9a0000000000000000000000000000000000009a009a009a9a00009a009a009a9a000000000000000000009a009a009a9a00000000000000000000000000000000006500650065000065650065006500006500000000000000000000000000000000650065006500006500000000000000006500650065000065009a009a009a9a0000000000000000000000000000000000009a009a009a9a00009a009a009a9a000000000000000000009a009a009a9a000000000000000000009a009a009a9a0000000000000000000000000000000000009a009a009a9a00009a009a009a9a000000000000000000009a009a009a9a00000000000000000000000000000000006500650065000065650065006500006500000000000000000000000000000000650065006500006500000000000000006500650065000065,
    0x3f4040404040403f3fc0c0c0c0c0c040c010300000000040c030200000000040c00000040c000040c000000c08000040c000000000010340c00000000003023f3fc0c0c0c0c0c03f00808080808080c080103000000000c080302000000000c0800000040c0000c08000000c080000c080000000000103c08000000000030240c0103000000000c080103000000000101000cf101010103030cfcf3030303000001030040c0000000010300c0800000000103000000103000010300000030240c0302000000000c0803020000000003030cfcf303030302020cf002020202000003020040c0000000030200c0800000000302000000103000030200000030240c00000040c0000c0800000040c000000001030040c000000003020040c00000404040400f304040c0c0c0cf3f30c0c00000000040c010300000000040c030240c000000c080000c08000000c080000000010300c080000000030200c0800000c0c0c0cf3f30c0c08080808f3000808000000000c080103000000000c08030240c0000000000103c0800000000001030000103000000103000030200000010300000000040c0103000000000c08010301010101010100fc030303030303fcfc40c0000000000302c0800000000003020000103000000302000030200000030200000000040c0302000000000c080302030303030303fcfc020202020202fc00,
    0x1215125071909ff21207024263829ff51705074565859ff25247424263c2dff07265626061e0fff1938583c1e1819ff0929592d0f1909ffffffffffffffffff0121ff25071909832120ff24263829a2ffffffffffffffff2524ff24263c2da60726ff26061e0f861938ff3c1e18199a0929ff2d0f19098b83a2ffa6869a8b8201ff51ff07190983ffffffffffffffff51ff50ff565859d2ffffffffffffffff07ff56ff061e0f8619ff58ff1e18199a09ff59ff0f19098b83ffd2ff869a8b820121ff2507ff09832120ff2426ff29a2ffffffffffffffff2524ff2426ff2da60726ff2606ff0f86ffffffffffffffff0929ff2d0fff098b83a2ffa686ff8b820121512507ffff832120702426ffffa25170507456ffffd22524742426ffffa60726562606ffff86ffffffffffffffffffffffffffffffff83a2d2a686ffff82012151ffff190983212070ffff3829a2517050ffff5859d2ffffffffffffffffffffffffffffffff193858ffff18199a092959ffff19098b83a2d2ffff9a8b8201215125ff1909ff21207024ff3829ff51705074ff5859ff25247424ff3c2dffffffffffffffffff1938583cff1819ff0929592dff1909ffffffffffffffffffffffffffffffffffff2070242638ffa2ff7050745658ffd2ff247424263cffa6ff265626061eff86ff38583c1e18ff9affffffffffffffffffa2d2a6869aff82,
)
ORDER = ['五虚同一虚', '六虚', '三凶同吉', '三吉同凶', '三右同左', '三左同右', '三女同男', '三男同女', '妻夫相见（左上、右上）', '妻夫相见（左下、右下）', '妻夫同人', '见覆数（右上、右下）', '见覆数（左上、左下）', '数而出', '数而入', '春见八', '夏见五', '秋见九', '冬见四', '昭穆', '纯牝', '纯牡', '乾之萃', '坤之萃', '同和', '同次于四位之中', '上毁', '见遂日']

def patterns(d):
    F=features(d)
    P=_exact_patterns(d,F)
    idx=0
    for q in 'ABCD': idx=idx*8+GUA_ORD.index(d['trigrams'][q]['trigram'])
    for name,mask in zip(ML_NAMES, ML_MASK):
        if (mask>>idx)&1: P.append(name)
    if not P: return ['无特殊格局']
    _pos={n:i for i,n in enumerate(ORDER)}
    return sorted(P,key=lambda x:_pos[x])

def paipan(yao, date='2026-06-15', time='12:00', liFaType='0'):
    """
    yao: {'A':(top,mid,down), 'B':..., 'C':..., 'D':...}，值域 4..9；
         若传 None 则按服务端经验分布随机起卦。
    date/time 用于四柱与农历（精确四柱逻辑见 00_公共_四柱排盘.py）。
    返回结构与 /qinghuajian/index 一致。
    """
    if yao is None: yao=random_paipan_yao()
    ymd=datetime.date.fromisoformat(date)
    # 四柱与农历由公共历法模块提供；此处给出受控场景可用的简化占位以便独立测试
    bz, lunar = _calendar(date, time)
    chen_val = 9 - (ZHI.index(bz['day']['zhi']) % 6)  # 当辰之筮数，22056/22056 验证
    trigrams={}
    for q in 'ABCD':
        v=yao[q]; t,m,dn=v
        g=PARITY2GUA[(t%2,m%2,dn%2)]
        trigrams[q]={'trigram':g,
                     'auspicious':auspicious(g,bz['month']['zhi'],lunar['interval']),
                     'top':t,'mid':m,'down':dn,
                     'topIsChenYao':t==chen_val,'midIsChenYao':m==chen_val,'downIsChenYao':dn==chen_val,
                     'isDayTrigram':g==DAY_GAN_GUA[bz['day']['gan']],
                     'isChenTrigram':g==DAY_ZHI_GUA[bz['day']['zhi']]}
    d={'calendarType':'现代历法' if liFaType=='0' else '楚历',
       'monthBranch':bz['month']['zhi'],'lunarDay':lunar['day'],
       'dayInterval':lunar['interval'],'dayGan':bz['day']['gan'],
       'dayZhi':bz['day']['zhi'],'trigrams':trigrams,
       'baZiInfo':bz,'lunarDate':lunar['date'],'solarDate':date,
       'lunarToNum':lunar['num']}
    d['yaoXiang']=yao_xiang([v for q in 'ABCD' for v in yao[q]])
    d['patterns']=patterns(d)
    return d

def random_paipan_yao(rng=None):
    rng=rng or random
    vals=list(YAO_PROB.keys()); w=[YAO_PROB[v] for v in vals]
    def one(): return tuple(int(rng.choices(vals,weights=w)[0]) for _ in range(3))
    return {q:one() for q in 'ABCD'}

def random_paipan(date='2026-06-15', time='12:00', liFaType='0', rng=None):
    return paipan(random_paipan_yao(rng), date, time, liFaType)

def _calendar(date, time):
    """由内嵌万年历计算四柱与农历（1900–2100 任意日期，零网络、零外部文件）。"""
    y, m, d = map(int, date.split('-'))
    hh, mm = map(int, time.split(':'))
    ly, lm, ld, is_leap = solar_to_lunar(y, m, d)
    (yg, yz), (mg, mz), (dg, dz), (hg, hz) = bazi(y, m, d, hh, mm)
    bz = {'year': _bazi_block(yg, yz), 'month': _bazi_block(mg, mz),
          'day': _bazi_block(dg, dz), 'time': _bazi_block(hg, hz)}
    lunar = {
        'interval': 1 if ld in (29, 30) else min(6, ld // 5 + 1),
        'day': _cn_day(ld),
        'date': _cn_year(ly) + '年' + ('闰' if is_leap else '') + LUNAR_MONTH[lm] + _cn_day(ld),
        'num': f'{ly}--{lm}-{ld}' if is_leap else f'{ly}-{lm}-{ld}',
    }
    return bz, lunar
