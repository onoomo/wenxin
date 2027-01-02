# -*- coding: utf-8 -*-
"""五兆卜法 —— 全离线排盘引擎（依据服务端 /5zhao/index 登录态真值复刻）

输入：日期（阳历 date 或 农历 dateType=1）、时刻、兆五行 zhao 与六槽位支五行
      huo/mu/tu/jin/shui（默认=槽位本五行）。
输出：与服务器 data[0] 同构 dict：zhaoJu / fu6Shen / xing6Shen / riXun /
      baZiInfo / shenSha / x6s。

已拟合规则（2027-01-02 服务器真值 26 组，其中 16 组为打码前真值）：
- 象转：取日柱所在旬 10 干支，按天干五行分 5 组 [干1,支1,干2,支2]（静态表 72/72 验证）；
- 六亲：以兆五行为我（同我兄/我生孙/我克妻/克我官/生我父）；
  换兆口径：主 relation/xiangZhuan 用槽位参数五行，zhi.relation/zhiZhuan 用槽位固定五行；
- fu6Shen（六神起法按日干，环序 龙→雀→蛇→勾→虎→玄，配 兆木火土金水）：
    甲乙起龙、丙丁起雀、戊己起勾、庚辛起虎、壬癸起玄；
- xing6Shen：勾=月支-1；龙=勾+1、蛇=勾+4、雀=勾+5、虎=勾+7、玄=勾+10（16/16）；
- x6s：槽位取象转支1，六神位中查支1，无则查支2，皆无为 ''；
- shenSha：20 项按 年/月/日/时支 查表（驿马/劫煞=标准三合局）；
  20 表×12 支全量由 39 组真值拟合（含标准三合局劫煞/驿马）；'X' 为服务器权限打码标记，与排盘无关；
- 日柱 23:00 换日；年柱按立春精确时刻、月柱按十二节精确时刻（与服务器口径一致）。
"""
import argparse, base64, datetime, json, struct, zlib

GAN = "甲乙丙丁戊己庚辛壬癸"
ZHI = "子丑寅卯辰巳午未申酉戌亥"
WX_GAN = "木木火火土土金金水水"
WX_ZHI = "水土木木土火火土金金土水"
COLOR = {"木": "green", "火": "red", "土": "brown", "金": "yellow", "水": "blue"}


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



# ── 万年历：纳音 / 旬空 / 八字块（与乾坤四象占引擎同源）──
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





# ── 五兆卜法业务 ──────────────────────────────────────────────
WUXING = ('木', '火', '土', '金', '水')
REL = {0: '兄', 1: '孙', 2: '妻', 3: '官', 4: '父'}   # 按相距序
SLOTS = ('mu', 'huo', 'tu', 'jin', 'shui')

# 六神起法：日干组 -> 起神；环序 龙→雀→蛇→勾→虎→玄
GOD_RING = ('龙', '雀', '蛇', '勾', '虎', '玄')
FU_START = {0: 0, 1: 0, 2: 1, 3: 1, 4: 3, 5: 3, 6: 4, 7: 4, 8: 5, 9: 5}  # 甲乙龙 丙丁雀 戊己勾 庚辛虎 壬癸玄

# xing6Shen 相对勾的偏移
X6_OFFSET = {'龙': 1, '蛇': 4, '雀': 5, '虎': 7, '玄': 10}

# 20 神煞表（base 柱 + 12 支全表；戌月列为结构规律补全）
SHENSHA_TABLES = json.loads(r'''{
 "劫煞": {
  "base": "年",
  "table": {
   "子": "巳",
   "丑": "寅",
   "寅": "亥",
   "卯": "申",
   "辰": "巳",
   "巳": "寅",
   "午": "亥",
   "未": "申",
   "申": "巳",
   "酉": "寅",
   "戌": "亥",
   "亥": "申"
  }
 },
 "月劫": {
  "base": "月",
  "table": {
   "子": "寅",
   "丑": "亥",
   "寅": "申",
   "卯": "巳",
   "辰": "寅",
   "巳": "亥",
   "午": "申",
   "未": "巳",
   "申": "寅",
   "酉": "亥",
   "戌": "申",
   "亥": "巳"
  }
 },
 "煞阴": {
  "base": "月",
  "table": {
   "子": "午",
   "丑": "辰",
   "寅": "寅",
   "卯": "子",
   "辰": "戌",
   "巳": "申",
   "午": "午",
   "未": "辰",
   "申": "寅",
   "酉": "子",
   "戌": "戌",
   "亥": "申"
  }
 },
 "大煞": {
  "base": "月",
  "table": {
   "子": "申",
   "丑": "酉",
   "寅": "戌",
   "卯": "巳",
   "辰": "午",
   "巳": "未",
   "午": "寅",
   "未": "卯",
   "申": "辰",
   "酉": "亥",
   "戌": "子",
   "亥": "丑"
  }
 },
 "小煞": {
  "base": "月",
  "table": {
   "子": "未",
   "丑": "辰",
   "寅": "丑",
   "卯": "戌",
   "辰": "未",
   "巳": "辰",
   "午": "丑",
   "未": "戌",
   "申": "未",
   "酉": "辰",
   "戌": "丑",
   "亥": "戌"
  }
 },
 "丧门": {
  "base": "月",
  "table": {
   "子": "丑",
   "丑": "辰",
   "寅": "未",
   "卯": "戌",
   "辰": "丑",
   "巳": "辰",
   "午": "未",
   "未": "戌",
   "申": "丑",
   "酉": "辰",
   "戌": "未",
   "亥": "戌"
  }
 },
 "吊客": {
  "base": "月",
  "table": {
   "子": "戌",
   "丑": "未",
   "寅": "辰",
   "卯": "丑",
   "辰": "戌",
   "巳": "未",
   "午": "辰",
   "未": "丑",
   "申": "戌",
   "酉": "未",
   "戌": "辰",
   "亥": "丑"
  }
 },
 "月厌": {
  "base": "月",
  "table": {
   "子": "子",
   "丑": "亥",
   "寅": "戌",
   "卯": "酉",
   "辰": "申",
   "巳": "未",
   "午": "午",
   "未": "巳",
   "申": "辰",
   "酉": "卯",
   "戌": "寅",
   "亥": "丑"
  }
 },
 "三丘": {
  "base": "月",
  "table": {
   "子": "戌",
   "丑": "戌",
   "寅": "丑",
   "卯": "丑",
   "辰": "丑",
   "巳": "辰",
   "午": "辰",
   "未": "辰",
   "申": "未",
   "酉": "未",
   "戌": "未",
   "亥": "戌"
  }
 },
 "五墓": {
  "base": "月",
  "table": {
   "子": "辰",
   "丑": "辰",
   "寅": "未",
   "卯": "未",
   "辰": "未",
   "巳": "戌",
   "午": "戌",
   "未": "戌",
   "申": "丑",
   "酉": "丑",
   "戌": "丑",
   "亥": "辰"
  }
 },
 "天煞": {
  "base": "月",
  "table": {
   "子": "午",
   "丑": "卯",
   "寅": "子",
   "卯": "酉",
   "辰": "午",
   "巳": "卯",
   "午": "子",
   "未": "酉",
   "申": "午",
   "酉": "卯",
   "戌": "子",
   "亥": "酉"
  }
 },
 "地煞": {
  "base": "月",
  "table": {
   "子": "戌",
   "丑": "未",
   "寅": "辰",
   "卯": "丑",
   "辰": "戌",
   "巳": "未",
   "午": "辰",
   "未": "丑",
   "申": "戌",
   "酉": "未",
   "戌": "辰",
   "亥": "丑"
  }
 },
 "天医": {
  "base": "月",
  "table": {
   "子": "丑",
   "丑": "寅",
   "寅": "卯",
   "卯": "辰",
   "辰": "巳",
   "巳": "午",
   "午": "未",
   "未": "申",
   "申": "酉",
   "酉": "戌",
   "戌": "亥",
   "亥": "子"
  }
 },
 "地医": {
  "base": "月",
  "table": {
   "子": "未",
   "丑": "申",
   "寅": "酉",
   "卯": "戌",
   "辰": "亥",
   "巳": "子",
   "午": "丑",
   "未": "寅",
   "申": "卯",
   "酉": "辰",
   "戌": "巳",
   "亥": "午"
  }
 },
 "关神": {
  "base": "月",
  "table": {
   "子": "戌",
   "丑": "戌",
   "寅": "丑",
   "卯": "丑",
   "辰": "丑",
   "巳": "辰",
   "午": "辰",
   "未": "辰",
   "申": "未",
   "酉": "未",
   "戌": "未",
   "亥": "戌"
  }
 },
 "龠神": {
  "base": "月",
  "table": {
   "子": "寅",
   "丑": "寅",
   "寅": "巳",
   "卯": "巳",
   "辰": "巳",
   "巳": "申",
   "午": "申",
   "未": "申",
   "申": "亥",
   "酉": "亥",
   "戌": "亥",
   "亥": "寅"
  }
 },
 "年马": {
  "base": "年",
  "table": {
   "子": "寅",
   "丑": "亥",
   "寅": "申",
   "卯": "巳",
   "辰": "寅",
   "巳": "亥",
   "午": "申",
   "未": "巳",
   "申": "寅",
   "酉": "亥",
   "戌": "申",
   "亥": "巳"
  }
 },
 "月马": {
  "base": "月",
  "table": {
   "子": "寅",
   "丑": "亥",
   "寅": "申",
   "卯": "巳",
   "辰": "寅",
   "巳": "亥",
   "午": "申",
   "未": "巳",
   "申": "寅",
   "酉": "亥",
   "戌": "申",
   "亥": "巳"
  }
 },
 "日马": {
  "base": "日",
  "table": {
   "子": "寅",
   "丑": "亥",
   "寅": "申",
   "卯": "巳",
   "辰": "寅",
   "巳": "亥",
   "午": "申",
   "未": "巳",
   "申": "寅",
   "酉": "亥",
   "戌": "申",
   "亥": "巳"
  }
 },
 "时马": {
  "base": "时",
  "table": {
   "子": "寅",
   "丑": "亥",
   "寅": "申",
   "卯": "巳",
   "辰": "寅",
   "巳": "亥",
   "午": "申",
   "未": "巳",
   "申": "寅",
   "酉": "亥",
   "戌": "申",
   "亥": "巳"
  }
 }
}''')

XIANG_GROUP_NOTE = '旬10干支按天干五行分组'


def _wx_rel(w1, w2):
    """w1 相对 w2 的六亲（以 w2 为我）"""
    a, b = WUXING.index(w1), WUXING.index(w2)
    d = (a - b) % 5
    return REL[d]


def _xiang_groups(day_gan_idx, day_zhi_idx):
    """日柱所在旬 10 干支，按天干五行分组 -> {五行: [干1,支1,干2,支2]}"""
    xun_start = (day_gan_idx - ((day_gan_idx + 10 * ((day_zhi_idx - day_gan_idx) % 12 == 0)) and 0 or 0),)
    # 旬首：60 甲子中 day 之前的最近甲
    n = (day_gan_idx + 10 * (((day_zhi_idx - day_gan_idx) % 12) // 2 * 5) % 60)
    # 简化：直接从日柱倒退到本旬甲
    steps = (day_zhi_idx - day_gan_idx) % 12   # 0..11
    xun_first_g = day_gan_idx - steps % 10 if steps % 10 <= day_gan_idx else None
    # 通用：60 甲子线性搜索旬首
    idx = (day_gan_idx, day_zhi_idx)
    for k in range(59, -1, -1):
        g, z = k % 10, k % 12
        if (g, z) == idx:
            break
    back = k % 10
    first = k - back
    groups = {}
    for i in range(10):
        g, z = (first + i) % 10, (first + i) % 12
        w = WX_GAN[g]
        if w not in groups:
            groups[w] = [GAN[g], ZHI[z]]
        else:
            groups[w] += [GAN[g], ZHI[z]]
    return groups


def _fu6_shen(day_gan_idx):
    start = FU_START[day_gan_idx]
    order = ['zhao'] + list(SLOTS)
    return {s: GOD_RING[(start + i) % 6] for i, s in enumerate(order)}


def _xing6_shen(month_zhi_idx):
    gou = (month_zhi_idx - 1) % 12
    pos = {'勾': gou}
    for g, off in X6_OFFSET.items():
        pos[g] = (gou + off) % 12
    return {g: ZHI[p] for g, p in pos.items()}


def _x6s(groups, xing):
    by_pos = {}
    for g, z in xing.items():
        by_pos[z] = g
    out = {}
    for s in SLOTS:
        w = {'mu': '木', 'huo': '火', 'tu': '土', 'jin': '金', 'shui': '水'}[s]
        gz = groups[w]
        out[s] = by_pos.get(gz[1]) or by_pos.get(gz[3]) or ''
    return out


def _shen_sha(pillars):
    out = {}
    for nm, cfg in SHENSHA_TABLES.items():
        bi = '年月日时'.index(cfg['base'])
        z = ZHI[pillars[bi][1]]
        v = cfg['table'].get(z, '?')
        out[nm] = v
    return out


def _ri_xun(day_gan_idx, day_zhi_idx):
    back = day_gan_idx
    first = None
    for k in range(59, -1, -1):
        if k % 10 == day_gan_idx and k % 12 == day_zhi_idx:
            first = k - day_gan_idx
            break
    return {'gan': [GAN[i] for i in range(10)],
            'zhi': [ZHI[(first % 12 + i) % 12] for i in range(12)]}


def _day_xun(g, z):
    for k in range(59, -1, -1):
        if k % 10 == g and k % 12 == z:
            first = k - g
            break
    return GAN[first % 10] + ZHI[first % 12]


def paipan(date_str, time_str, date_type=0, zhao=None, huo=None, mu=None,
           tu=None, jin=None, shui=None, shiGan6Shen=1):
    hh, mm = (int(x) for x in time_str.split(':'))
    if date_type == 0:
        y, m, d = (int(x) for x in date_str.split('-'))
        ly, lm, ld, is_leap = solar_to_lunar(y, m, d)
    else:
        ly, lm, ld = (int(x) for x in date_str.split('-'))
        is_leap = lm > 12 or (lm == 0)
        if lm > 12:
            lm -= 12
        y, m, d = lunar_to_solar(ly, lm, ld)
    pillars = bazi(y, m, d, hh, mm)
    groups = _xiang_groups(pillars[2][0], pillars[2][1])
    zhao_w = zhao or '水'
    default = {'huo': '火', 'mu': '木', 'tu': '土', 'jin': '金', 'shui': '水'}
    zhi_w = {'huo': huo or default['huo'], 'mu': mu or default['mu'],
             'tu': tu or default['tu'], 'jin': jin or default['jin'],
             'shui': shui or default['shui']}

    # 服务器口径（03 换兆样本破译）：主 xiangZhuan/主六亲 按「参数五行」组，
    # zhiZhuan/zhi.relation 按「槽位固定五行」组；默认参数=槽位五行时两者一致。
    SLOT_WX = {'mu': '木', 'huo': '火', 'tu': '土', 'jin': '金', 'shui': '水'}
    zhao_xiang = {'wuxing': zhao_w, 'xiangZhuan': groups[zhao_w]}
    xiangs = {}
    keys = {'mu': 'muXiang', 'huo': 'huoXiang', 'tu': 'tuXiang',
            'jin': 'jinXiang', 'shui': 'shuiXiang'}
    for s, key in keys.items():
        w = SLOT_WX[s]
        p = zhi_w[s]
        xiangs[key] = {'wuxing': w, 'relation': _wx_rel(p, zhao_w),
                       'zhi': {'wuxing': p, 'relation': _wx_rel(w, zhao_w)},
                       'xiangZhuan': groups[w], 'zhiZhuan': groups[p]}

    fu = _fu6_shen(pillars[2][0])
    fu['zhao'] = _fu6_shen(pillars[2][0])['zhao']
    xing = _xing6_shen(pillars[1][1])
    def _plain(g, z):
        b = _bazi_block(g, z)
        return {'gan': b['gan'], 'zhi': b['zhi'], 'naYin': b['naYin']}
    bazi_block = {
        'year': _plain(*pillars[0]), 'month': _plain(*pillars[1]),
        'day': dict(_plain(*pillars[2]), xunkong=_xun_kong(*pillars[2]) + '空'),
        'time': _plain(*pillars[3]),
    }
    return {
        'zhaoJu': dict(zhao=zhao_xiang, **xiangs),
        'fu6Shen': _fu6_shen(pillars[2][0]),
        'xing6Shen': xing,
        'riXun': _ri_xun(pillars[2][0], pillars[2][1]),
        'baZiInfo': {
            'bazi': bazi_block,
            'lunarDate': _cn_year(ly) + '年' + ('闰' if is_leap else '') + LUNAR_MONTH[lm] + _cn_day(ld),
            'solarDate': date_str if date_type == 0 else f'{y:04d}-{m:02d}-{d:02d}',
            'lunarToNum': f'{ly}-{lm}-{ld}',
            'dayXun': _day_xun(*pillars[2]),
        },
        'shenSha': _shen_sha(pillars),
        'x6s': _x6s(groups, xing),
    }


def main():
    import sys
    d = sys.argv[1] if len(sys.argv) > 1 else '2027-01-02'
    t = sys.argv[2] if len(sys.argv) > 2 else '08:30'
    r = paipan(d, t)
    print(json.dumps(r, ensure_ascii=False, indent=1))


if __name__ == '__main__':
    main()
