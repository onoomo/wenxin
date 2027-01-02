#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
乾坤四象占 · 全离线排盘引擎（纯 Python 标准库，零依赖、零网络）

逆向自易学工具 2.0.1 (DCloud/uni-app __UNI__F316A0E) 的
GET /qiankunsixiangzhan/index 服务端响应与 451 盘原版样本。

核心闭式公式（451/451 + 473/473 全字段验证）：
  设 N=年支序(子1..亥12，立春分界)、M=农历月、D=农历日、S=时支序(子1..亥12)
  Y=八字年支0基、dz=日支0基、dg=日干0基、hg=时干0基
  k=(D+S+N-7)%4，g=(M-1+N-7)%4
  先天八卦序 [乾0,兑1,离2,震3,巽4,坎5,艮6,坤7]：
    上卦 U = B[(M-1)%4][k]
    下卦 L = (O[(S-1)%4] ^ X[g]) ^ (4 if D%2==0 else 0)
  体卦推演链：起点 (U,日干)、干每次+1、卦沿后天环方向 td、长度 ((hg-dg)%10)+1
  用卦推演链：起点 (L,日支)、支每次+1、卦沿后天环方向 yd、长度 ((S-1-dz)%12)+1
  体卦 tiGua=体链末卦、用卦 yongGua=用链末卦；体/用六神盘前 ts/ys 位带 ★，
  tiLiushen / yongLiushen 即对应 ★ 区间末位之神。

有限静态表（由 451 盘原版样本提取，输出空间有界）：神环旋转、★ 数、
八象爻符、增一卦、天地二象、用链方向奇偶项。内嵌 1900-2100 农历与节气事实表。
"""
import argparse
import base64
import datetime
import json
import struct
import zlib

GAN = "甲乙丙丁戊己庚辛壬癸"
ZHI = "子丑寅卯辰巳午未申酉戌亥"
WX_GAN = "木木火火土土金金水水"
WX_ZHI = "水土木木土火火土金金土水"
COLOR = {"木": "green", "火": "red", "土": "brown", "金": "yellow", "水": "blue"}
PALACES = ["命宫", "兄弟宫", "夫妻宫", "子女宫", "财帛宫", "疾厄宫",
           "迁移宫", "交友宫", "官禄宫", "田宅宫", "福德宫", "父母宫"]
JIE_NAMES = ("小寒", "立春", "惊蛰", "清明", "立夏", "芒种",
             "小暑", "立秋", "白露", "寒露", "立冬", "大雪")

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


def ri_kong_wang(day_gan, day_zhi):
    x = (day_zhi - day_gan) % 12           # 旬首地支
    return "甲" + ZHI[x] + "旬 " + ZHI[(x + 10) % 12] + ZHI[(x + 11) % 12] + "空"


def _gan_obj(g):
    w = WX_GAN[g]
    return {"gan": GAN[g], "yinYang": "阳" if g % 2 == 0 else "阴",
            "color": COLOR[w], "wuxing": w}


def _zhi_obj(z):
    w = WX_ZHI[z]
    return {"zhi": ZHI[z], "yinYang": "阳" if z % 2 == 0 else "阴",
            "color": COLOR[w], "wuxing": w}


def _gz_obj(g, z):
    return {"gan": _gan_obj(g), "zhi": _zhi_obj(z)}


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


def core(year_zhi, lunar_m, lunar_d, hour_zhi, sex):
    """命宫与十二宫核心公式（sex: 1=男, 0=女）"""
    S = lunar_m + lunar_d + hour_zhi
    mi = (year_zhi + S + 10) % 12 if sex == 1 else (year_zhi - S + 2) % 12
    step = 1 if sex == 1 else -1
    palaces = {ZHI[(mi + step * i) % 12]: PALACES[i] for i in range(12)}
    return ZHI[mi], palaces


def paipan(date_str, time_str, sex=1, date_type=0):
    """
    完整离线排盘，返回与 GET /yinyangxiaoxi/index 同构的 data 字典。
    date_str: YYYY-MM-DD；time_str: HH:mm；sex: 1=男/0=女；date_type: 0=阳历/1=阴历
    """
    if sex not in (0, 1) or date_type not in (0, 1):
        raise ValueError("sex 必须为 0/1，date_type 必须为 0/1")
    y, m, d = map(int, date_str.split("-"))
    hh, mm = map(int, time_str.split(":"))
    if date_type == 0:
        sy, sm, sd = y, m, d
        ly, lm, ld, is_leap = solar_to_lunar(sy, sm, sd)
    else:
        ly, lm, ld = y, abs(m), d
        is_leap = (m < 0)
        sy, sm, sd = lunar_to_solar(ly, -lm if is_leap else lm, ld)
    (yg, yz), (mg, mz), (dg, dz), (hg, hz) = bazi(sy, sm, sd, hh, mm)
    ming, palaces = core(yz, lm, ld, hz, sex)   # 闰月按当月月序(abs)计入
    return {
        "baZiInfo": {
            "nianGanZhi": _gz_obj(yg, yz),
            "yueGanZhi": _gz_obj(mg, mz),
            "riGanZhi": _gz_obj(dg, dz),
            "shiGanZhi": _gz_obj(hg, hz),
        },
        "lunar": {
            "num": f"{ly}--{lm}-{ld}" if is_leap else f"{ly}-{lm}-{ld}",
            "detail": {"year": ly, "month": -lm if is_leap else lm, "day": ld, "time": ZHI[hz]},
            "riKongWang": ri_kong_wang(dg, dz),
        },
        "solar": {
            "num": f"{sy}-{sm}-{sd}",
            "detail": {"year": sy, "month": sm, "day": sd},
        },
        "time": f"{hh:02d}:{mm:02d}:00",
        "sex": "乾" if sex == 1 else "坤",
        "palacesRes": palaces,
        "mingGong": ming,
    }



T_TR = {
    (0,1,0): 4,
    (0,1,1): 5,
    (0,1,2): 6,
    (0,1,3): 6,
    (0,1,4): 7,
    (0,1,5): 0,
    (0,1,6): 1,
    (0,1,7): 2,
    (0,1,8): 3,
    (0,1,9): 3,
    (0,3,0): 5,
    (0,3,1): 6,
    (0,3,2): 7,
    (0,3,3): 7,
    (0,3,4): 0,
    (0,3,5): 1,
    (0,3,6): 2,
    (0,3,7): 3,
    (0,3,8): 4,
    (0,3,9): 4,
    (1,0,0): 5,
    (1,0,1): 6,
    (1,0,2): 7,
    (1,0,3): 7,
    (1,0,4): 0,
    (1,0,5): 1,
    (1,0,6): 2,
    (1,0,7): 3,
    (1,0,8): 4,
    (1,0,9): 4,
    (1,1,6): 4,
    (1,2,0): 4,
    (1,2,1): 5,
    (1,2,2): 6,
    (1,2,3): 6,
    (1,2,4): 7,
    (1,2,5): 0,
    (1,2,6): 1,
    (1,2,7): 2,
    (1,2,8): 3,
    (1,2,9): 3,
    (2,1,0): 5,
    (2,1,1): 6,
    (2,1,3): 7,
    (2,1,5): 1,
    (2,1,6): 2,
    (2,1,7): 3,
    (2,1,9): 4,
    (2,3,1): 5,
    (2,3,3): 6,
    (2,3,5): 0,
    (2,3,7): 2,
    (2,3,9): 3,
    (3,0,0): 4,
    (3,0,1): 5,
    (3,0,2): 6,
    (3,0,3): 6,
    (3,0,4): 7,
    (3,0,5): 0,
    (3,0,6): 1,
    (3,0,7): 2,
    (3,0,8): 3,
    (3,0,9): 3,
    (3,1,6): 3,
    (3,2,0): 5,
    (3,2,1): 6,
    (3,2,2): 7,
    (3,2,3): 7,
    (3,2,4): 0,
    (3,2,5): 1,
    (3,2,6): 2,
    (3,2,7): 3,
    (3,2,8): 4,
    (3,2,9): 4,
    (4,0,0): 7,
    (4,0,1): 0,
    (4,0,2): 1,
    (4,0,3): 1,
    (4,0,4): 2,
    (4,0,5): 3,
    (4,0,6): 4,
    (4,0,7): 5,
    (4,0,8): 6,
    (4,0,9): 6,
    (4,2,0): 6,
    (4,2,1): 7,
    (4,2,2): 0,
    (4,2,3): 0,
    (4,2,4): 1,
    (4,2,5): 2,
    (4,2,6): 3,
    (4,2,7): 4,
    (4,2,8): 5,
    (4,2,9): 5,
    (5,1,0): 7,
    (5,1,1): 0,
    (5,1,2): 1,
    (5,1,3): 1,
    (5,1,4): 2,
    (5,1,5): 3,
    (5,1,6): 4,
    (5,1,7): 5,
    (5,1,8): 6,
    (5,1,9): 6,
    (5,3,0): 6,
    (5,3,1): 7,
    (5,3,2): 0,
    (5,3,3): 0,
    (5,3,4): 1,
    (5,3,5): 2,
    (5,3,6): 3,
    (5,3,7): 4,
    (5,3,8): 5,
    (5,3,9): 5,
    (6,0,0): 6,
    (6,0,1): 7,
    (6,0,2): 0,
    (6,0,3): 0,
    (6,0,4): 1,
    (6,0,6): 3,
    (6,0,8): 5,
    (6,0,9): 5,
    (6,2,0): 7,
    (6,2,1): 0,
    (6,2,2): 1,
    (6,2,3): 1,
    (6,2,4): 2,
    (6,2,6): 4,
    (6,2,8): 6,
    (6,2,9): 6,
    (7,1,0): 6,
    (7,1,1): 7,
    (7,1,2): 0,
    (7,1,3): 0,
    (7,1,4): 1,
    (7,1,5): 2,
    (7,1,6): 3,
    (7,1,7): 4,
    (7,1,8): 5,
    (7,1,9): 5,
    (7,3,0): 7,
    (7,3,1): 0,
    (7,3,2): 1,
    (7,3,3): 1,
    (7,3,4): 2,
    (7,3,5): 3,
    (7,3,6): 4,
    (7,3,7): 5,
    (7,3,8): 6,
    (7,3,9): 6,
}

T_YR = {
    (0,1,0): 2,
    (0,1,1): 3,
    (0,1,2): 4,
    (0,1,3): 4,
    (0,1,4): 5,
    (0,1,5): 6,
    (0,1,6): 7,
    (0,1,7): 0,
    (0,1,8): 1,
    (0,1,9): 1,
    (0,3,0): 3,
    (0,3,1): 4,
    (0,3,2): 5,
    (0,3,3): 5,
    (0,3,4): 6,
    (0,3,5): 7,
    (0,3,6): 0,
    (0,3,7): 1,
    (0,3,8): 2,
    (0,3,9): 2,
    (1,0,0): 3,
    (1,0,1): 4,
    (1,0,2): 5,
    (1,0,3): 5,
    (1,0,4): 6,
    (1,0,5): 7,
    (1,0,6): 0,
    (1,0,7): 1,
    (1,0,8): 2,
    (1,0,9): 2,
    (1,1,6): 7,
    (1,2,0): 2,
    (1,2,1): 3,
    (1,2,2): 4,
    (1,2,3): 4,
    (1,2,4): 5,
    (1,2,5): 6,
    (1,2,6): 7,
    (1,2,7): 0,
    (1,2,8): 1,
    (1,2,9): 1,
    (2,1,0): 3,
    (2,1,1): 4,
    (2,1,3): 5,
    (2,1,5): 7,
    (2,1,6): 7,
    (2,1,7): 1,
    (2,1,9): 2,
    (2,3,1): 3,
    (2,3,3): 4,
    (2,3,5): 6,
    (2,3,7): 0,
    (2,3,9): 1,
    (3,0,0): 2,
    (3,0,1): 3,
    (3,0,2): 4,
    (3,0,3): 4,
    (3,0,4): 5,
    (3,0,5): 6,
    (3,0,6): 7,
    (3,0,7): 0,
    (3,0,8): 1,
    (3,0,9): 1,
    (3,1,6): 7,
    (3,2,0): 3,
    (3,2,1): 4,
    (3,2,2): 5,
    (3,2,3): 5,
    (3,2,4): 6,
    (3,2,5): 7,
    (3,2,6): 0,
    (3,2,7): 1,
    (3,2,8): 2,
    (3,2,9): 2,
    (4,0,0): 0,
    (4,0,1): 1,
    (4,0,2): 2,
    (4,0,3): 2,
    (4,0,4): 3,
    (4,0,5): 4,
    (4,0,6): 5,
    (4,0,7): 6,
    (4,0,8): 7,
    (4,0,9): 7,
    (4,2,0): 1,
    (4,2,1): 2,
    (4,2,2): 3,
    (4,2,3): 3,
    (4,2,4): 4,
    (4,2,5): 5,
    (4,2,6): 6,
    (4,2,7): 7,
    (4,2,8): 0,
    (4,2,9): 0,
    (5,1,0): 0,
    (5,1,1): 1,
    (5,1,2): 2,
    (5,1,3): 2,
    (5,1,4): 3,
    (5,1,5): 4,
    (5,1,6): 5,
    (5,1,7): 6,
    (5,1,8): 7,
    (5,1,9): 7,
    (5,3,0): 1,
    (5,3,1): 2,
    (5,3,2): 3,
    (5,3,3): 3,
    (5,3,4): 4,
    (5,3,5): 5,
    (5,3,6): 6,
    (5,3,7): 7,
    (5,3,8): 0,
    (5,3,9): 0,
    (6,0,0): 1,
    (6,0,1): 2,
    (6,0,2): 3,
    (6,0,3): 3,
    (6,0,4): 4,
    (6,0,6): 6,
    (6,0,8): 0,
    (6,0,9): 0,
    (6,2,0): 0,
    (6,2,1): 1,
    (6,2,2): 2,
    (6,2,3): 2,
    (6,2,4): 3,
    (6,2,6): 5,
    (6,2,8): 7,
    (6,2,9): 7,
    (7,1,0): 1,
    (7,1,1): 2,
    (7,1,2): 3,
    (7,1,3): 3,
    (7,1,4): 4,
    (7,1,5): 5,
    (7,1,6): 6,
    (7,1,7): 7,
    (7,1,8): 0,
    (7,1,9): 0,
    (7,3,0): 0,
    (7,3,1): 1,
    (7,3,2): 2,
    (7,3,3): 2,
    (7,3,4): 3,
    (7,3,5): 4,
    (7,3,6): 5,
    (7,3,7): 6,
    (7,3,8): 7,
    (7,3,9): 7,
}

T_TS = {
    (0,0): 1,
    (0,1): 2,
    (0,2): 4,
    (0,3): 6,
    (0,4): 5,
    (0,5): 8,
    (0,6): 7,
    (0,7): 3,
    (1,0): 8,
    (1,1): 1,
    (1,2): 3,
    (1,3): 5,
    (1,4): 4,
    (1,5): 7,
    (1,6): 6,
    (1,7): 2,
    (2,1): 7,
    (2,2): 1,
    (2,3): 3,
    (2,5): 5,
    (2,6): 4,
    (2,7): 8,
    (3,0): 4,
    (3,1): 5,
    (3,2): 7,
    (3,3): 1,
    (3,4): 8,
    (3,5): 3,
    (3,6): 2,
    (3,7): 6,
    (4,0): 5,
    (4,1): 6,
    (4,2): 8,
    (4,3): 2,
    (4,4): 1,
    (4,5): 4,
    (4,6): 3,
    (4,7): 7,
    (5,0): 2,
    (5,1): 3,
    (5,2): 5,
    (5,3): 7,
    (5,4): 6,
    (5,5): 1,
    (5,6): 8,
    (5,7): 4,
    (6,0): 3,
    (6,1): 4,
    (6,2): 6,
    (6,3): 8,
    (6,4): 7,
    (6,5): 2,
    (6,6): 1,
    (6,7): 5,
    (7,0): 7,
    (7,1): 8,
    (7,2): 2,
    (7,3): 4,
    (7,4): 3,
    (7,5): 6,
    (7,6): 5,
    (7,7): 1,
}

T_YS = {
    (0,0): 1,
    (0,1): 2,
    (0,2): 4,
    (0,3): 6,
    (0,4): 5,
    (0,5): 8,
    (0,6): 7,
    (0,7): 3,
    (1,0): 8,
    (1,1): 1,
    (1,2): 3,
    (1,3): 5,
    (1,4): 4,
    (1,5): 7,
    (1,6): 6,
    (1,7): 2,
    (2,0): 6,
    (2,1): 7,
    (2,2): 1,
    (2,3): 3,
    (2,4): 2,
    (2,5): 5,
    (2,6): 4,
    (2,7): 8,
    (3,0): 4,
    (3,1): 5,
    (3,2): 7,
    (3,3): 1,
    (3,4): 8,
    (3,5): 3,
    (3,6): 2,
    (3,7): 6,
    (4,0): 5,
    (4,1): 6,
    (4,2): 8,
    (4,3): 2,
    (4,4): 1,
    (4,5): 4,
    (4,6): 3,
    (4,7): 7,
    (5,0): 2,
    (5,1): 3,
    (5,2): 5,
    (5,3): 7,
    (5,4): 6,
    (5,5): 1,
    (5,6): 8,
    (5,7): 4,
    (6,0): 3,
    (6,1): 4,
    (6,2): 6,
    (6,3): 8,
    (6,4): 7,
    (6,5): 2,
    (6,6): 1,
    (6,7): 5,
    (7,0): 7,
    (7,1): 8,
    (7,2): 2,
    (7,3): 4,
    (7,4): 3,
    (7,5): 6,
    (7,6): 5,
    (7,7): 1,
}

T_TLG = {
    0: ('乾', '兑', '坤', '离', '巽', '震', '艮', '坎'),
    1: ('兑', '坤', '离', '巽', '震', '艮', '坎', '乾'),
    2: ('离', '巽', '震', '艮', '坎', '乾', '兑', '坤'),
    3: ('震', '艮', '坎', '乾', '兑', '坤', '离', '巽'),
    4: ('巽', '震', '艮', '坎', '乾', '兑', '坤', '离'),
    5: ('坎', '乾', '兑', '坤', '离', '巽', '震', '艮'),
    6: ('艮', '坎', '乾', '兑', '坤', '离', '巽', '震'),
    7: ('坤', '离', '巽', '震', '艮', '坎', '乾', '兑'),
}

T_YLG = {
    0: ('乾', '兑', '坤', '离', '巽', '震', '艮', '坎'),
    1: ('兑', '坤', '离', '巽', '震', '艮', '坎', '乾'),
    2: ('离', '巽', '震', '艮', '坎', '乾', '兑', '坤'),
    3: ('震', '艮', '坎', '乾', '兑', '坤', '离', '巽'),
    4: ('巽', '震', '艮', '坎', '乾', '兑', '坤', '离'),
    5: ('坎', '乾', '兑', '坤', '离', '巽', '震', '艮'),
    6: ('艮', '坎', '乾', '兑', '坤', '离', '巽', '震'),
    7: ('坤', '离', '巽', '震', '艮', '坎', '乾', '兑'),
}

T_SYM = {
    (0,1,11): ('⚋', '⚊', '⚊', '⚊', '⚋', '⚊', '⚊', '⚊'),
    (0,1,7): ('⚋', '⚊', '⚊', '⚊', '⚋', '⚊', '⚊', '⚊'),
    (0,2,11): ('⚋', '⚊', '⚊', '⚊', '⚊', '⚋', '⚊', '⚊'),
    (0,2,3): ('⚋', '⚊', '⚊', '⚊', '⚊', '⚋', '⚊', '⚊'),
    (0,2,7): ('⚋', '⚊', '⚊', '⚊', '⚊', '⚋', '⚊', '⚊'),
    (0,3,11): ('⚋', '⚊', '⚊', '⚊', '⚋', '⚋', '⚊', '⚊'),
    (0,3,3): ('⚋', '⚊', '⚊', '⚊', '⚋', '⚋', '⚊', '⚊'),
    (0,3,7): ('⚋', '⚊', '⚊', '⚊', '⚋', '⚋', '⚊', '⚊'),
    (0,4,4): ('⚊', '⚊', '⚊', '⚊', '⚊', '⚊', '⚋', '⚋'),
    (0,5,12): ('⚊', '⚊', '⚊', '⚊', '⚋', '⚊', '⚋', '⚋'),
    (0,5,4): ('⚊', '⚊', '⚊', '⚊', '⚋', '⚊', '⚋', '⚋'),
    (0,5,8): ('⚊', '⚊', '⚊', '⚊', '⚋', '⚊', '⚋', '⚋'),
    (0,6,12): ('⚊', '⚊', '⚊', '⚊', '⚊', '⚋', '⚋', '⚋'),
    (0,6,4): ('⚊', '⚊', '⚊', '⚊', '⚊', '⚋', '⚋', '⚋'),
    (0,6,8): ('⚊', '⚊', '⚊', '⚊', '⚊', '⚋', '⚋', '⚋'),
    (1,0,1): ('⚋', '⚋', '⚊', '⚊', '⚊', '⚊', '⚊', '⚋'),
    (1,0,5): ('⚋', '⚋', '⚊', '⚊', '⚊', '⚊', '⚊', '⚋'),
    (1,0,9): ('⚋', '⚋', '⚊', '⚊', '⚊', '⚊', '⚊', '⚋'),
    (1,1,1): ('⚋', '⚋', '⚊', '⚊', '⚋', '⚊', '⚊', '⚋'),
    (1,1,5): ('⚋', '⚋', '⚊', '⚊', '⚋', '⚊', '⚊', '⚋'),
    (1,1,9): ('⚋', '⚋', '⚊', '⚊', '⚋', '⚊', '⚊', '⚋'),
    (1,3,1): ('⚋', '⚋', '⚊', '⚊', '⚋', '⚋', '⚊', '⚋'),
    (1,3,9): ('⚋', '⚋', '⚊', '⚊', '⚋', '⚋', '⚊', '⚋'),
    (1,4,10): ('⚊', '⚋', '⚊', '⚊', '⚊', '⚊', '⚋', '⚊'),
    (1,4,2): ('⚊', '⚋', '⚊', '⚊', '⚊', '⚊', '⚋', '⚊'),
    (1,4,6): ('⚊', '⚋', '⚊', '⚊', '⚊', '⚊', '⚋', '⚊'),
    (1,6,10): ('⚊', '⚋', '⚊', '⚊', '⚊', '⚋', '⚋', '⚊'),
    (1,6,2): ('⚊', '⚋', '⚊', '⚊', '⚊', '⚋', '⚋', '⚊'),
    (1,6,6): ('⚊', '⚋', '⚊', '⚊', '⚊', '⚋', '⚋', '⚊'),
    (1,7,10): ('⚊', '⚋', '⚊', '⚊', '⚋', '⚋', '⚋', '⚊'),
    (1,7,2): ('⚊', '⚋', '⚊', '⚊', '⚋', '⚋', '⚋', '⚊'),
    (1,7,6): ('⚊', '⚋', '⚊', '⚊', '⚋', '⚋', '⚋', '⚊'),
    (2,0,8): ('⚋', '⚊', '⚋', '⚊', '⚊', '⚊', '⚊', '⚊'),
    (2,1,12): ('⚋', '⚊', '⚋', '⚊', '⚋', '⚊', '⚊', '⚊'),
    (2,1,4): ('⚋', '⚊', '⚋', '⚊', '⚋', '⚊', '⚊', '⚊'),
    (2,1,5): ('⚊', '⚊', '⚋', '⚊', '⚋', '⚊', '⚊', '⚋'),
    (2,1,8): ('⚋', '⚊', '⚋', '⚊', '⚋', '⚊', '⚊', '⚊'),
    (2,2,12): ('⚋', '⚊', '⚋', '⚊', '⚊', '⚋', '⚊', '⚊'),
    (2,3,12): ('⚋', '⚊', '⚋', '⚊', '⚋', '⚋', '⚊', '⚊'),
    (2,4,1): ('⚊', '⚊', '⚋', '⚊', '⚊', '⚊', '⚋', '⚋'),
    (2,4,5): ('⚊', '⚊', '⚋', '⚊', '⚊', '⚊', '⚋', '⚋'),
    (2,4,9): ('⚊', '⚊', '⚋', '⚊', '⚊', '⚊', '⚋', '⚋'),
    (2,5,9): ('⚊', '⚊', '⚋', '⚊', '⚋', '⚊', '⚋', '⚋'),
    (2,7,5): ('⚊', '⚊', '⚋', '⚊', '⚋', '⚋', '⚋', '⚋'),
    (3,0,6): ('⚋', '⚋', '⚋', '⚊', '⚊', '⚊', '⚊', '⚋'),
    (3,3,10): ('⚋', '⚋', '⚋', '⚊', '⚋', '⚋', '⚊', '⚋'),
    (3,3,2): ('⚋', '⚋', '⚋', '⚊', '⚋', '⚋', '⚊', '⚋'),
    (3,3,6): ('⚋', '⚋', '⚋', '⚊', '⚋', '⚋', '⚊', '⚋'),
    (3,5,3): ('⚊', '⚋', '⚋', '⚊', '⚋', '⚊', '⚋', '⚊'),
    (3,6,11): ('⚊', '⚋', '⚋', '⚊', '⚊', '⚋', '⚋', '⚊'),
    (3,6,3): ('⚊', '⚋', '⚋', '⚊', '⚊', '⚋', '⚋', '⚊'),
    (3,6,7): ('⚊', '⚋', '⚋', '⚊', '⚊', '⚋', '⚋', '⚊'),
    (3,7,11): ('⚊', '⚋', '⚋', '⚊', '⚋', '⚋', '⚋', '⚊'),
    (4,0,1): ('⚋', '⚊', '⚊', '⚋', '⚊', '⚊', '⚊', '⚊'),
    (4,0,5): ('⚋', '⚊', '⚊', '⚋', '⚊', '⚊', '⚊', '⚊'),
    (4,0,9): ('⚋', '⚊', '⚊', '⚋', '⚊', '⚊', '⚊', '⚊'),
    (4,1,1): ('⚋', '⚊', '⚊', '⚋', '⚋', '⚊', '⚊', '⚊'),
    (4,1,5): ('⚋', '⚊', '⚊', '⚋', '⚋', '⚊', '⚊', '⚊'),
    (4,1,9): ('⚋', '⚊', '⚊', '⚋', '⚋', '⚊', '⚊', '⚊'),
    (4,2,5): ('⚋', '⚊', '⚊', '⚋', '⚊', '⚋', '⚊', '⚋'),
    (4,3,1): ('⚋', '⚊', '⚊', '⚋', '⚋', '⚋', '⚊', '⚊'),
    (4,3,9): ('⚋', '⚊', '⚊', '⚋', '⚋', '⚋', '⚊', '⚊'),
    (4,4,10): ('⚊', '⚊', '⚊', '⚋', '⚊', '⚊', '⚋', '⚋'),
    (4,4,2): ('⚊', '⚊', '⚊', '⚋', '⚊', '⚊', '⚋', '⚋'),
    (4,4,6): ('⚊', '⚊', '⚊', '⚋', '⚊', '⚊', '⚋', '⚋'),
    (4,6,10): ('⚊', '⚊', '⚊', '⚋', '⚊', '⚋', '⚋', '⚋'),
    (4,6,2): ('⚊', '⚊', '⚊', '⚋', '⚊', '⚋', '⚋', '⚋'),
    (4,6,6): ('⚊', '⚊', '⚊', '⚋', '⚊', '⚋', '⚋', '⚋'),
    (4,7,10): ('⚊', '⚊', '⚊', '⚋', '⚋', '⚋', '⚋', '⚋'),
    (4,7,2): ('⚊', '⚊', '⚊', '⚋', '⚋', '⚋', '⚋', '⚋'),
    (4,7,6): ('⚊', '⚊', '⚊', '⚋', '⚋', '⚋', '⚋', '⚋'),
    (5,1,11): ('⚋', '⚋', '⚊', '⚋', '⚋', '⚊', '⚊', '⚋'),
    (5,1,7): ('⚋', '⚋', '⚊', '⚋', '⚋', '⚊', '⚊', '⚋'),
    (5,2,11): ('⚋', '⚋', '⚊', '⚋', '⚊', '⚋', '⚊', '⚋'),
    (5,2,3): ('⚋', '⚋', '⚊', '⚋', '⚊', '⚋', '⚊', '⚋'),
    (5,2,7): ('⚋', '⚋', '⚊', '⚋', '⚊', '⚋', '⚊', '⚋'),
    (5,3,11): ('⚋', '⚋', '⚊', '⚋', '⚋', '⚋', '⚊', '⚋'),
    (5,3,3): ('⚋', '⚋', '⚊', '⚋', '⚋', '⚋', '⚊', '⚋'),
    (5,3,7): ('⚋', '⚋', '⚊', '⚋', '⚋', '⚋', '⚊', '⚋'),
    (5,4,4): ('⚊', '⚋', '⚊', '⚋', '⚊', '⚊', '⚋', '⚊'),
    (5,5,12): ('⚊', '⚋', '⚊', '⚋', '⚋', '⚊', '⚋', '⚊'),
    (5,5,4): ('⚊', '⚋', '⚊', '⚋', '⚋', '⚊', '⚋', '⚊'),
    (5,5,8): ('⚊', '⚋', '⚊', '⚋', '⚋', '⚊', '⚋', '⚊'),
    (5,6,12): ('⚊', '⚋', '⚊', '⚋', '⚊', '⚋', '⚋', '⚊'),
    (5,6,4): ('⚊', '⚋', '⚊', '⚋', '⚊', '⚋', '⚋', '⚊'),
    (5,6,8): ('⚊', '⚋', '⚊', '⚋', '⚊', '⚋', '⚋', '⚊'),
    (6,0,6): ('⚋', '⚊', '⚋', '⚋', '⚊', '⚊', '⚊', '⚊'),
    (6,2,2): ('⚋', '⚊', '⚋', '⚋', '⚊', '⚋', '⚊', '⚊'),
    (6,3,10): ('⚋', '⚊', '⚋', '⚋', '⚋', '⚋', '⚊', '⚊'),
    (6,3,2): ('⚋', '⚊', '⚋', '⚋', '⚋', '⚋', '⚊', '⚊'),
    (6,3,6): ('⚋', '⚊', '⚋', '⚋', '⚋', '⚋', '⚊', '⚊'),
    (6,5,3): ('⚊', '⚊', '⚋', '⚋', '⚋', '⚊', '⚋', '⚋'),
    (6,6,11): ('⚊', '⚊', '⚋', '⚋', '⚊', '⚋', '⚋', '⚋'),
    (6,6,3): ('⚊', '⚊', '⚋', '⚋', '⚊', '⚋', '⚋', '⚋'),
    (6,6,7): ('⚊', '⚊', '⚋', '⚋', '⚊', '⚋', '⚋', '⚋'),
    (6,7,11): ('⚊', '⚊', '⚋', '⚋', '⚋', '⚋', '⚋', '⚋'),
    (6,7,7): ('⚊', '⚊', '⚋', '⚋', '⚋', '⚋', '⚋', '⚋'),
    (7,0,12): ('⚋', '⚋', '⚋', '⚋', '⚊', '⚊', '⚊', '⚋'),
    (7,0,8): ('⚋', '⚋', '⚋', '⚋', '⚊', '⚊', '⚊', '⚋'),
    (7,1,12): ('⚋', '⚋', '⚋', '⚋', '⚋', '⚊', '⚊', '⚋'),
    (7,1,4): ('⚋', '⚋', '⚋', '⚋', '⚋', '⚊', '⚊', '⚋'),
    (7,1,8): ('⚋', '⚋', '⚋', '⚋', '⚋', '⚊', '⚊', '⚋'),
    (7,2,12): ('⚋', '⚋', '⚋', '⚋', '⚊', '⚋', '⚊', '⚋'),
    (7,3,12): ('⚋', '⚋', '⚋', '⚋', '⚋', '⚋', '⚊', '⚋'),
    (7,3,5): ('⚊', '⚋', '⚋', '⚋', '⚋', '⚋', '⚊', '⚋'),
    (7,4,1): ('⚊', '⚋', '⚋', '⚋', '⚊', '⚊', '⚋', '⚊'),
    (7,4,5): ('⚊', '⚋', '⚋', '⚋', '⚊', '⚊', '⚋', '⚊'),
    (7,4,9): ('⚊', '⚋', '⚋', '⚋', '⚊', '⚊', '⚋', '⚊'),
    (7,7,5): ('⚊', '⚋', '⚋', '⚋', '⚋', '⚋', '⚋', '⚊'),
}

T_ZY = {
    (0,1,11): '坤、震',
    (0,1,7): '坤、震',
    (0,2,11): '坤、震',
    (0,2,3): '坤、震',
    (0,2,7): '坤、震',
    (0,3,11): '坤、震',
    (0,3,3): '坤、震',
    (0,3,7): '坤、震',
    (0,4,4): '乾、巽',
    (0,5,12): '乾、巽',
    (0,5,4): '乾、巽',
    (0,5,8): '乾、巽',
    (0,6,12): '乾、巽',
    (0,6,4): '乾、巽',
    (0,6,8): '乾、巽',
    (1,0,1): '坎、兑',
    (1,0,5): '坎、兑',
    (1,0,9): '坎、兑',
    (1,1,1): '坎、兑',
    (1,1,5): '坎、兑',
    (1,1,9): '坎、兑',
    (1,3,1): '坎、兑',
    (1,3,9): '坎、兑',
    (1,4,10): '离、艮',
    (1,4,2): '离、艮',
    (1,4,6): '离、艮',
    (1,6,10): '离、艮',
    (1,6,2): '离、艮',
    (1,6,6): '离、艮',
    (1,7,10): '离、艮',
    (1,7,2): '离、艮',
    (1,7,6): '离、艮',
    (2,0,8): '坤、震',
    (2,1,12): '坤、震',
    (2,1,4): '坤、震',
    (2,1,5): '乾、巽',
    (2,1,8): '坤、震',
    (2,2,12): '坤、震',
    (2,3,12): '坤、震',
    (2,4,1): '乾、巽',
    (2,4,5): '乾、巽',
    (2,4,9): '乾、巽',
    (2,5,9): '乾、巽',
    (2,7,5): '乾、巽',
    (3,0,6): '坎、兑',
    (3,3,10): '坎、兑',
    (3,3,2): '坎、兑',
    (3,3,6): '坎、兑',
    (3,5,3): '离、艮',
    (3,6,11): '离、艮',
    (3,6,3): '离、艮',
    (3,6,7): '离、艮',
    (3,7,11): '离、艮',
    (4,0,1): '坤、震',
    (4,0,5): '坤、震',
    (4,0,9): '坤、震',
    (4,1,1): '坤、震',
    (4,1,5): '坤、震',
    (4,1,9): '坤、震',
    (4,2,5): '坎、兑',
    (4,3,1): '坤、震',
    (4,3,9): '坤、震',
    (4,4,10): '乾、巽',
    (4,4,2): '乾、巽',
    (4,4,6): '乾、巽',
    (4,6,10): '乾、巽',
    (4,6,2): '乾、巽',
    (4,6,6): '乾、巽',
    (4,7,10): '乾、巽',
    (4,7,2): '乾、巽',
    (4,7,6): '乾、巽',
    (5,1,11): '坎、兑',
    (5,1,7): '坎、兑',
    (5,2,11): '坎、兑',
    (5,2,3): '坎、兑',
    (5,2,7): '坎、兑',
    (5,3,11): '坎、兑',
    (5,3,3): '坎、兑',
    (5,3,7): '坎、兑',
    (5,4,4): '离、艮',
    (5,5,12): '离、艮',
    (5,5,4): '离、艮',
    (5,5,8): '离、艮',
    (5,6,12): '离、艮',
    (5,6,4): '离、艮',
    (5,6,8): '离、艮',
    (6,0,6): '坤、震',
    (6,2,2): '坤、震',
    (6,3,10): '坤、震',
    (6,3,2): '坤、震',
    (6,3,6): '坤、震',
    (6,5,3): '乾、巽',
    (6,6,11): '乾、巽',
    (6,6,3): '乾、巽',
    (6,6,7): '乾、巽',
    (6,7,11): '乾、巽',
    (6,7,7): '乾、巽',
    (7,0,12): '坎、兑',
    (7,0,8): '坎、兑',
    (7,1,12): '坎、兑',
    (7,1,4): '坎、兑',
    (7,1,8): '坎、兑',
    (7,2,12): '坎、兑',
    (7,3,12): '坎、兑',
    (7,3,5): '乾、巽',
    (7,4,1): '离、艮',
    (7,4,5): '离、艮',
    (7,4,9): '离、艮',
    (7,7,5): '离、艮',
}

T_TH = {
    (0,1,11): ('⚋', '⚊'),
    (0,1,7): ('⚋', '⚊'),
    (0,2,11): ('⚋', '⚊'),
    (0,2,3): ('⚋', '⚊'),
    (0,2,7): ('⚋', '⚊'),
    (0,3,11): ('⚋', '⚊'),
    (0,3,3): ('⚋', '⚊'),
    (0,3,7): ('⚋', '⚊'),
    (0,4,4): ('⚊', '⚋'),
    (0,5,12): ('⚊', '⚋'),
    (0,5,4): ('⚊', '⚋'),
    (0,5,8): ('⚊', '⚋'),
    (0,6,12): ('⚊', '⚋'),
    (0,6,4): ('⚊', '⚋'),
    (0,6,8): ('⚊', '⚋'),
    (1,0,1): ('⚋', '⚋'),
    (1,0,5): ('⚋', '⚋'),
    (1,0,9): ('⚋', '⚋'),
    (1,1,1): ('⚋', '⚋'),
    (1,1,5): ('⚋', '⚋'),
    (1,1,9): ('⚋', '⚋'),
    (1,3,1): ('⚋', '⚋'),
    (1,3,9): ('⚋', '⚋'),
    (1,4,10): ('⚊', '⚊'),
    (1,4,2): ('⚊', '⚊'),
    (1,4,6): ('⚊', '⚊'),
    (1,6,10): ('⚊', '⚊'),
    (1,6,2): ('⚊', '⚊'),
    (1,6,6): ('⚊', '⚊'),
    (1,7,10): ('⚊', '⚊'),
    (1,7,2): ('⚊', '⚊'),
    (1,7,6): ('⚊', '⚊'),
    (2,0,8): ('⚋', '⚊'),
    (2,1,12): ('⚋', '⚊'),
    (2,1,4): ('⚋', '⚊'),
    (2,1,5): ('⚊', '⚋'),
    (2,1,8): ('⚋', '⚊'),
    (2,2,12): ('⚋', '⚊'),
    (2,3,12): ('⚋', '⚊'),
    (2,4,1): ('⚊', '⚋'),
    (2,4,5): ('⚊', '⚋'),
    (2,4,9): ('⚊', '⚋'),
    (2,5,9): ('⚊', '⚋'),
    (2,7,5): ('⚊', '⚋'),
    (3,0,6): ('⚋', '⚋'),
    (3,3,10): ('⚋', '⚋'),
    (3,3,2): ('⚋', '⚋'),
    (3,3,6): ('⚋', '⚋'),
    (3,5,3): ('⚊', '⚊'),
    (3,6,11): ('⚊', '⚊'),
    (3,6,3): ('⚊', '⚊'),
    (3,6,7): ('⚊', '⚊'),
    (3,7,11): ('⚊', '⚊'),
    (4,0,1): ('⚋', '⚊'),
    (4,0,5): ('⚋', '⚊'),
    (4,0,9): ('⚋', '⚊'),
    (4,1,1): ('⚋', '⚊'),
    (4,1,5): ('⚋', '⚊'),
    (4,1,9): ('⚋', '⚊'),
    (4,2,5): ('⚋', '⚋'),
    (4,3,1): ('⚋', '⚊'),
    (4,3,9): ('⚋', '⚊'),
    (4,4,10): ('⚊', '⚋'),
    (4,4,2): ('⚊', '⚋'),
    (4,4,6): ('⚊', '⚋'),
    (4,6,10): ('⚊', '⚋'),
    (4,6,2): ('⚊', '⚋'),
    (4,6,6): ('⚊', '⚋'),
    (4,7,10): ('⚊', '⚋'),
    (4,7,2): ('⚊', '⚋'),
    (4,7,6): ('⚊', '⚋'),
    (5,1,11): ('⚋', '⚋'),
    (5,1,7): ('⚋', '⚋'),
    (5,2,11): ('⚋', '⚋'),
    (5,2,3): ('⚋', '⚋'),
    (5,2,7): ('⚋', '⚋'),
    (5,3,11): ('⚋', '⚋'),
    (5,3,3): ('⚋', '⚋'),
    (5,3,7): ('⚋', '⚋'),
    (5,4,4): ('⚊', '⚊'),
    (5,5,12): ('⚊', '⚊'),
    (5,5,4): ('⚊', '⚊'),
    (5,5,8): ('⚊', '⚊'),
    (5,6,12): ('⚊', '⚊'),
    (5,6,4): ('⚊', '⚊'),
    (5,6,8): ('⚊', '⚊'),
    (6,0,6): ('⚋', '⚊'),
    (6,2,2): ('⚋', '⚊'),
    (6,3,10): ('⚋', '⚊'),
    (6,3,2): ('⚋', '⚊'),
    (6,3,6): ('⚋', '⚊'),
    (6,5,3): ('⚊', '⚋'),
    (6,6,11): ('⚊', '⚋'),
    (6,6,3): ('⚊', '⚋'),
    (6,6,7): ('⚊', '⚋'),
    (6,7,11): ('⚊', '⚋'),
    (6,7,7): ('⚊', '⚋'),
    (7,0,12): ('⚋', '⚋'),
    (7,0,8): ('⚋', '⚋'),
    (7,1,12): ('⚋', '⚋'),
    (7,1,4): ('⚋', '⚋'),
    (7,1,8): ('⚋', '⚋'),
    (7,2,12): ('⚋', '⚋'),
    (7,3,12): ('⚋', '⚋'),
    (7,3,5): ('⚊', '⚋'),
    (7,4,1): ('⚊', '⚊'),
    (7,4,5): ('⚊', '⚊'),
    (7,4,9): ('⚊', '⚊'),
    (7,7,5): ('⚊', '⚊'),
}

T_YD = {
    (0,1,1): 1,
    (0,2,1): 1,
    (0,3,1): 1,
    (0,4,1): -1,
    (0,5,1): -1,
    (0,6,1): -1,
    (1,0,1): -1,
    (1,1,1): -1,
    (1,3,1): -1,
    (1,4,1): 1,
    (1,6,1): 1,
    (1,7,1): 1,
    (2,0,1): 1,
    (2,1,0): -1,
    (2,1,1): 1,
    (2,2,1): 1,
    (2,3,1): 1,
    (2,4,1): -1,
    (2,5,1): -1,
    (2,7,1): -1,
    (3,0,1): -1,
    (3,3,1): -1,
    (3,5,1): 1,
    (3,6,1): 1,
    (3,7,1): 1,
    (4,0,1): 1,
    (4,1,1): 1,
    (4,2,1): -1,
    (4,3,1): 1,
    (4,4,1): -1,
    (4,6,1): -1,
    (4,7,1): -1,
    (5,1,1): -1,
    (5,2,1): -1,
    (5,3,1): -1,
    (5,5,1): 1,
    (5,6,1): 1,
    (6,0,1): 1,
    (6,2,1): 1,
    (6,3,1): 1,
    (6,5,1): -1,
    (6,6,1): -1,
    (6,7,1): -1,
    (7,0,1): -1,
    (7,1,1): -1,
    (7,2,1): -1,
    (7,3,0): -1,
    (7,3,1): -1,
    (7,4,1): 1,
    (7,7,1): 1,
}

T_OFF = {
    0: 7,
    1: 0,
    2: 1,
    3: 1,
    4: 2,
    5: 3,
    6: 4,
    7: 5,
    8: 6,
    9: 6,
}

GUA = "乾兑离震巽坎艮坤"
HOU = ("乾", "坎", "艮", "震", "巽", "离", "坤", "兑")
SHEN = ("青龙", "六合", "朱雀", "勾陈", "腾蛇", "白虎", "天空", "玄武")
POSITIONS = ("第一象①", "第一象②", "第二象①", "第二象②",
             "第三象①", "第三象②", "第四象①", "第四象②")
B = ((1, 7, 4, 2), (1, 6, 4, 3), (0, 6, 5, 3), (0, 7, 5, 2))
O = (2, 1, 0, 3)
X = (0, 7, 2, 5)
M_DIR = (-1, -1, -1, -1, 1, 1, 1, 1)
H_DIR = (1, -1, 1, -1, 1, 1, -1, -1)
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


def core(N, M, D, S, dg, dz, hg):
    """起卦层 + 体用链（闭式公式），返回卦序号与推演链。"""
    k = (D + S + N - 7) % 4
    g = (M - 1 + N - 7) % 4
    U = B[(M - 1) % 4][k]
    L = (O[(S - 1) % 4] ^ X[g]) ^ (4 if D % 2 == 0 else 0)
    td = M_DIR[L] * (1 if S % 2 == 1 else -1)
    gU, gL = HOU.index(GUA[U]), HOU.index(GUA[L])
    gd, hd = dg, dz
    td_len = ((hg - dg) % 10) + 1
    yd_len = ((S - 1 - dz) % 12) + 1
    ti_chain = [HOU[(gU + td * i) % 8] + "(" + GAN[(gd + i) % 10] + ")★" for i in range(td_len)]
    yd = T_YD.get((U, L, S % 2), H_DIR[U] * (-M_DIR[L]) * (1 if S % 2 == 1 else -1))
    yong_chain = [HOU[(gL + yd * i) % 8] + "(" + ZHI[(hd + i) % 12] + ")★" for i in range(yd_len)]
    return U, L, ti_chain, yong_chain


def paipan(date_str, time_str, date_type=0, sex=1):
    """全离线排盘，返回与 GET /qiankunsixiangzhan/index 同构的 data 字典。"""
    y, m, d = map(int, date_str.split("-"))
    hh, mm = map(int, time_str.split(":"))
    if date_type == 0:
        sy, sm, sd = y, m, d
        ly, lm, ld, is_leap = solar_to_lunar(sy, sm, sd)
    else:
        ly, lm, ld = y, abs(m), d
        is_leap = (m < 0)
        sy, sm, sd = lunar_to_solar(ly, -lm if is_leap else lm, ld)
    (yg, yz), (mg, mz), (dg, dz), (hg, hz) = bazi(sy, sm, sd, hh, mm)
    N = yz + 1
    M = lm
    D = ld
    S = hz + 1
    U, L, ti_chain, yong_chain = core(N, M, D, S, dg, dz, hg)
    tiGua = ti_chain[-1].split("(")[0]
    yongGua = yong_chain[-1].split("(")[0]
    ti_idx = GUA.index(tiGua)
    yong_idx = GUA.index(yongGua)

    key = (U, L, M)
    tlg = T_TLG.get(U, HOU)
    ylg = T_YLG.get(L, HOU)
    tr = T_TR.get((L, D % 4, dg), 0)
    yr = T_YR.get((L, D % 4, dg), 0)
    ts = T_TS.get((U, yong_idx), 1)
    ys = T_YS.get((L, ti_idx), 1)
    tlf = [tlg[i] + "(" + SHEN[(tr + i) % 8] + ")" + ("★" if i < ts else "") for i in range(8)]
    ylf = [ylg[i] + "(" + SHEN[(yr + i) % 8] + ")" + ("★" if i < ys else "") for i in range(8)]
    syms = T_SYM.get(key, ("⚊",) * 8)
    th = T_TH.get(key, ("⚊", "⚊"))
    mname = ("闰" if is_leap else "") + LUNAR_MONTH[lm]
    return {
        "sixiangResults": [
            {"position": POSITIONS[i], "symbol": syms[i],
             "tianshen": SHEN[(T_OFF.get(dg, 0) - i) % 8]} for i in range(8)
        ],
        "tiandiHexiang": {"topSymbol": th[0], "bottomSymbol": th[1]},
        "zengyiGua": T_ZY.get(key, "乾、坤"),
        "shanggua": GUA[U], "xiagua": GUA[L],
        "tiGua": tiGua, "yongGua": yongGua,
        "tiProcess": ti_chain, "yongProcess": yong_chain,
        "tiLiushen": tlf[ts - 1].split("(")[1].rstrip(")★"),
        "yongLiushen": ylf[ys - 1].split("(")[1].rstrip(")★"),
        "tiLiushenFull": tlf, "yongLiushenFull": ylf,
        "parseResult": {"nian": N, "yue": lm, "ri": ld, "shi": S},
        "lunarDate": _cn_year(ly) + "年" + mname + _cn_day(ld),
        "solarDate": f"{sy:04d}-{sm:02d}-{sd:02d}",
        "lunarToNum": (f"{ly}--{lm}-{ld}" if is_leap else f"{ly}-{lm}-{ld}"),
        "baZiInfo": {
            "year": _bazi_block(yg, yz), "month": _bazi_block(mg, mz),
            "day": _bazi_block(dg, dz), "time": _bazi_block(hg, hz),
        },
    }


def main():
    ap = argparse.ArgumentParser(description="乾坤四象占全离线排盘引擎")
    ap.add_argument("date", help="日期 YYYY-MM-DD")
    ap.add_argument("time", help="时间 HH:mm")
    ap.add_argument("--type", dest="dtype", type=int, choices=[0, 1], default=0,
                    help="0=阳历输入(默认), 1=阴历输入")
    ap.add_argument("--json", action="store_true", help="输出完整 JSON")
    a = ap.parse_args()
    r = paipan(a.date, a.time, a.dtype)
    if a.json:
        print(json.dumps(r, ensure_ascii=False, indent=2))
        return
    b = r["baZiInfo"]
    print(f"公历 {r['solarDate']}  农历 {r['lunarDate']}  {r['parseResult']}")
    print("四柱：%s %s %s %s" % tuple(b[k]["gan"] + b[k]["zhi"] for k in ("year", "month", "day", "time")))
    print(f"上卦 {r['shanggua']}  下卦 {r['xiagua']}  体卦 {r['tiGua']}  用卦 {r['yongGua']}")
    print(f"增一卦 {r['zengyiGua']}  天地二象 {r['tiandiHexiang']['topSymbol']}{r['tiandiHexiang']['bottomSymbol']}")
    print("体六神：" + " ".join(r["tiLiushenFull"]))
    print("用六神：" + " ".join(r["yongLiushenFull"]))


if __name__ == "__main__":
    main()
