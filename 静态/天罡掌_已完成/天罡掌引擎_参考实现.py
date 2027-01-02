# -*- coding: utf-8 -*-
"""天罡掌 —— 全离线排盘引擎（依据服务端 /tiangangzhang/index 真值复刻）

输入：日期、时刻。
输出：与服务器 data[0] 同构 dict：date/time/pan/askId/poemView/zongGuaCur/
      zongKey/poemGroups/monthRhyme/poemCatalog。

已拟合规则（2027-01-02 收口，14 样本回归全中，详见盘算法静态表）：
- 月韵起宫：正九丑、二八子、三七亥、四六戌、五酉、十腊寅、冬卯（闰月随本月）；
- 日宫 dayDz = (月韵 + 农历日 − 1) mod 12；天罡落宫 gangDz = (dayDz + 时支 − 1) mod 12；
- 盘偏移 offset = gangDz − 辰本宫；十将落宫 = 本宫 + offset（缺太冲/功曹二将）；
- typeKey：天罡落宫 孟支寅申巳亥→meng / 仲支子午卯酉→ji / 季支辰戌丑未→zhong
  （app 命名与传统错位，label 孟/仲/季 分别对应 meng/ji/zhong）；
- 发用将：meng→登明、ji→大吉、zhong→神后；占时宫 = 天罡落宫 + 1；
- gua（本局将卦）为 3 套固定对象（服务器真值提取，含将总诀诗）；
- kongHits：依次查 天罡宫/占时宫/发用将临宫，值日空/时空各出一条；
- 23 时口径：日柱/日空亡/农历日均用自然日不跨日，唯时柱干支按跨日后日干五鼠遁；
  年柱显示=农历年干支（非立春界）；闰月名输出双「闰」前缀（闰闰六月）；dayChange 恒 0；
- palaceCells：12 宫格（掌图固定布局），jiang=落宫之将、标记位与 marks 按静态表规则；
- poemCatalog = 86 门诗诀目录（静态表），poemGroups 14 组。
"""
import json, datetime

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







# ── 天罡掌业务 ──────────────────────────────────────────────
YUE_YUN = {1: 1, 2: 0, 3: 11, 4: 10, 5: 9, 6: 10, 7: 11, 8: 0, 9: 1, 10: 2, 11: 3, 12: 2}
# 十将本宫索引（辰4 巳5 午6 未7 申8 酉9 戌10 亥11 子0 丑1），order 1-10
JIANG = [('天罡', 4), ('太乙', 5), ('胜光', 6), ('小吉', 7), ('传送', 8),
         ('从魁', 9), ('河魁', 10), ('登明', 11), ('神后', 0), ('大吉', 1)]
JIANG_NUM = {'天罡': '01', '太乙': '02', '胜光': '03', '小吉': '04', '传送': '05',
             '从魁': '06', '河魁': '07', '登明': '08', '神后': '09', '大吉': '10'}
FA_YONG = {'meng': ('登明', 11), 'ji': ('大吉', 1), 'zhong': ('神后', 0)}
TYPE_LABEL = {'meng': ('孟', '天罡加孟', '加孟'),
              'ji': ('季', '天罡加季', '加季'),
              'zhong': ('仲', '天罡加仲', '加仲')}
GUA = json.loads(r'''{"ji": {"key": "ji", "label": "季", "title": "天罡加季", "guaName": "大吉季卦", "jiang": "大吉", "jiangOrder": 10, "wx": "金", "sanhe": "巳酉丑", "yingQiNum": "三六九", "yingQiText": "求财三、六、九日应", "shengXiao": "辰戌丑未", "jueTitle": "大吉第十将总诀", "juePoem": ["遇十占官事不凶，文书吉利晚中营", "遗财失物求西北，商贾行人定起程", "家宅不安兼口舌，病人不吉见忧惊", "求财买卖全无利，只存婚姻百世春"]}, "meng": {"key": "meng", "label": "孟", "title": "天罡加孟", "guaName": "登明孟卦", "jiang": "登明", "jiangOrder": 8, "wx": "木", "sanhe": "亥卯未", "yingQiNum": "一五七", "yingQiText": "求财一、五、七日应", "shengXiao": "寅申巳亥", "jueTitle": "登明第八将总诀", "juePoem": ["遇八占官词进身，文书谋望主光荣", "行人未至应无恙，病者虚惊次太平", "家宅安宁财利少，经营未定后还成", "南方失物宜寻觅，若问婚姻说不成"]}, "zhong": {"key": "zhong", "label": "仲", "title": "天罡加仲", "guaName": "神后仲卦", "jiang": "神后", "jiangOrder": 9, "wx": "火", "sanhe": "寅午戌", "yingQiNum": "二四八", "yingQiText": "求财二、四、八日应", "shengXiao": "子午卯酉", "jueTitle": "神后第九将总诀", "juePoem": ["遇九占官多不利，文书谋望枉劳心", "行人路上魂应断，官讼时问患欲沉", "家宅安康营遇吉，逃亡失物在东寻", "经营买卖俱如意，惟有婚姻不遇春"]}}''')
MONTH_NAME = {1: '正', 2: '二', 3: '三', 4: '四', 5: '五', 6: '六',
              7: '七', 8: '八', 9: '九', 10: '十', 11: '冬', 12: '腊'}
ZHI_WX = {'子': '水', '丑': '土', '寅': '木', '卯': '木', '辰': '土', '巳': '火',
          '午': '火', '未': '土', '申': '金', '酉': '金', '戌': '土', '亥': '水'}
ZHI_COLOR = {'水': '#2E6FA8', '土': '#9C6B2E', '木': '#2B8A57',
             '火': '#C9382B', '金': '#B8860B'}
LAYOUT = {0: (4, 3), 1: (4, 2), 2: (4, 1), 3: (3, 1), 4: (2, 1), 5: (1, 1),
          6: (1, 2), 7: (1, 3), 8: (1, 4), 9: (2, 4), 10: (3, 4), 11: (4, 4)}
MONTH_RHYME = '正九寻牛五月鸡，二八须教鼠相叽；三七亥宫君须记，四六寻推便起戌；十月十二寅宫起，十一山中打兔归。'
POEM_GROUPS = ['行人音信', '宴饮食酒', '出行道路', '天时晴雨', '疾病医药', '人事杂占',
               '射覆杂占', '走失盗贼', '婚姻胎产', '官讼文书', '求财交易', '流年运势',
               '家宅灵异', '家宅迁居']
CATALOG = json.loads(r'''[{"id": "tg0", "name": "占行人", "group": "行人音信"}, {"id": "tg1", "name": "占人去否", "group": "行人音信"}, {"id": "tg2", "name": "占路上等行人", "group": "行人音信"}, {"id": "tg3", "name": "占请客来否", "group": "行人音信"}, {"id": "tg4", "name": "占人在家否", "group": "行人音信"}, {"id": "tg25", "name": "占报信真假", "group": "行人音信"}, {"id": "tg5", "name": "占往人家有酒无", "group": "宴饮食酒"}, {"id": "tg6", "name": "占酒好否", "group": "宴饮食酒"}, {"id": "tg8", "name": "占出行吉凶", "group": "出行道路"}, {"id": "tg9", "name": "占出行遇人", "group": "出行道路"}, {"id": "tg10", "name": "占合伴", "group": "出行道路"}, {"id": "tg11", "name": "占三叉路口", "group": "出行道路"}, {"id": "tg12", "name": "占过深山", "group": "出行道路"}, {"id": "tg13", "name": "占大水无渡", "group": "出行道路"}, {"id": "tg14", "name": "占渡船在岸否", "group": "出行道路"}, {"id": "tg15", "name": "占车船损害何处", "group": "出行道路"}, {"id": "tg16", "name": "占解店宿泊", "group": "出行道路"}, {"id": "tg17", "name": "占天时几时晴", "group": "天时晴雨"}, {"id": "tg18", "name": "占祈雨有无", "group": "天时晴雨"}, {"id": "tg19", "name": "占天晴雨", "group": "天时晴雨"}, {"id": "tg20", "name": "占久雨不晴", "group": "天时晴雨"}, {"id": "tg21", "name": "占病轻重", "group": "疾病医药"}, {"id": "tg22", "name": "占问病男女", "group": "疾病医药"}, {"id": "tg23", "name": "占病人生死", "group": "疾病医药"}, {"id": "tg24", "name": "占何方得病", "group": "疾病医药"}, {"id": "tg7", "name": "占借物肯否", "group": "人事杂占"}, {"id": "tg26", "name": "占手有物无物", "group": "射覆杂占"}, {"id": "tg27", "name": "占猜物虚实", "group": "射覆杂占"}, {"id": "tg28", "name": "占猜手中何物", "group": "射覆杂占"}, {"id": "tg29", "name": "占猜物单双", "group": "射覆杂占"}, {"id": "tg30", "name": "占碗中有水无", "group": "射覆杂占"}, {"id": "tg31", "name": "占使杖倒而不倒", "group": "射覆杂占"}, {"id": "tg32", "name": "占盂仰覆", "group": "射覆杂占"}, {"id": "tg33", "name": "占睡卧仰覆", "group": "射覆杂占"}, {"id": "tg34", "name": "占物在水沉浮", "group": "射覆杂占"}, {"id": "tg35", "name": "占物高低处所", "group": "射覆杂占"}, {"id": "tg36", "name": "占走失", "group": "走失盗贼"}, {"id": "tg37", "name": "占失物", "group": "走失盗贼"}, {"id": "tg38", "name": "占失物何方", "group": "走失盗贼"}, {"id": "tg39", "name": "占贼去", "group": "走失盗贼"}, {"id": "tg40", "name": "占盗贼", "group": "走失盗贼"}, {"id": "tg41", "name": "贼游方", "group": "走失盗贼"}, {"id": "tg42", "name": "占婚姻", "group": "婚姻胎产"}, {"id": "tg43", "name": "占女貌美丑", "group": "婚姻胎产"}, {"id": "tg44", "name": "占胎产迟速", "group": "婚姻胎产"}, {"id": "tg45", "name": "占生产男女吉凶", "group": "婚姻胎产"}, {"id": "tg46", "name": "占辨生产男女", "group": "婚姻胎产"}, {"id": "tg47", "name": "占拜谒贵人", "group": "官讼文书"}, {"id": "tg48", "name": "占文书", "group": "官讼文书"}, {"id": "tg49", "name": "占官事急慢", "group": "官讼文书"}, {"id": "tg50", "name": "占词讼吉凶", "group": "官讼文书"}, {"id": "tg51", "name": "占避罪", "group": "官讼文书"}, {"id": "tg52", "name": "占相知犯罪吉凶", "group": "官讼文书"}, {"id": "tg53", "name": "占漏税", "group": "官讼文书"}, {"id": "tg54", "name": "占对问有罪无", "group": "官讼文书"}, {"id": "tg55", "name": "占逃躲是非", "group": "官讼文书"}, {"id": "tg56", "name": "占求财有无", "group": "求财交易"}, {"id": "tg57", "name": "占讨债得否", "group": "求财交易"}, {"id": "tg58", "name": "占买卖利否", "group": "求财交易"}, {"id": "tg59", "name": "占交易成否", "group": "求财交易"}, {"id": "tg60", "name": "占买物", "group": "求财交易"}, {"id": "tg61", "name": "占赌博", "group": "求财交易"}, {"id": "tg62", "name": "占博弈立何方", "group": "求财交易"}, {"id": "tg63", "name": "占捕猎", "group": "求财交易"}, {"id": "tg64", "name": "占猎物左右", "group": "求财交易"}, {"id": "tg65", "name": "占捕鱼", "group": "求财交易"}, {"id": "tg66", "name": "占讨蚕种", "group": "求财交易"}, {"id": "tg67", "name": "占流年否泰", "group": "流年运势"}, {"id": "tg68", "name": "占财能", "group": "求财交易"}, {"id": "tg69", "name": "占祀神", "group": "家宅灵异"}, {"id": "tg70", "name": "占路见不详", "group": "家宅灵异"}, {"id": "tg71", "name": "占见怪异不祥", "group": "家宅灵异"}, {"id": "tg72", "name": "占雀噪", "group": "家宅灵异"}, {"id": "tg73", "name": "占鸦鸣", "group": "家宅灵异"}, {"id": "tg74", "name": "占鼠如鸭鸣", "group": "家宅灵异"}, {"id": "tg75", "name": "占甑鸣", "group": "家宅灵异"}, {"id": "tg76", "name": "占见蛇相会", "group": "家宅灵异"}, {"id": "tg77", "name": "占蛇入屋", "group": "家宅灵异"}, {"id": "tg78", "name": "占狐狸咬尾", "group": "家宅灵异"}, {"id": "tg79", "name": "占眼跳", "group": "家宅灵异"}, {"id": "tg80", "name": "占耳热", "group": "家宅灵异"}, {"id": "tg81", "name": "占事忧喜何人", "group": "流年运势"}, {"id": "tg82", "name": "占住屋吉凶", "group": "家宅灵异"}, {"id": "tg83", "name": "占迁居", "group": "家宅迁居"}, {"id": "tg84", "name": "占迁坟", "group": "家宅迁居"}, {"id": "tg85", "name": "占讨物（原题残缺）", "group": "家宅迁居"}]''')
CN_DAY = {1: '初一', 2: '初二', 3: '初三', 4: '初四', 5: '初五', 6: '初六', 7: '初七',
          8: '初八', 9: '初九', 10: '初十', 11: '十一', 12: '十二', 13: '十三', 14: '十四',
          15: '十五', 16: '十六', 17: '十七', 18: '十八', 19: '十九', 20: '二十',
          21: '廿一', 22: '廿二', 23: '廿三', 24: '廿四', 25: '廿五', 26: '廿六',
          27: '廿七', 28: '廿八', 29: '廿九', 30: '三十'}


def _type_key(gang_idx):
    if gang_idx in (2, 5, 8, 11):
        return 'meng'
    if gang_idx in (0, 3, 6, 9):
        return 'ji'
    return 'zhong'


def paipan(date_str, time_str):
    hh, mm = (int(x) for x in time_str.split(':'))
    y, m, d = (int(x) for x in date_str.split('-'))
    ly, lm, ld, is_leap = solar_to_lunar(y, m, d)
    # 天罡掌口径（盲测破译）：全部按公历自然日（农历日、日柱、日空亡均不因 23 时跨日），
    # 唯时柱干支按跨日后的日干五鼠遁；日柱显示=自然日柱；年柱显示=农历年干支（非立春界）。
    p4_nat = bazi(y, m, d, 12, 0)          # 自然日柱（取白天时刻避免 23 时换日）
    day_used_g = (p4_nat[2][0] + 1) % 10 if hh >= 23 else p4_nat[2][0]
    p4 = bazi(y, m, d, hh, mm)             # 时柱按 23 时换日口径（timeGanZhi 用）
    hour_idx = (hh + 1) // 2 % 12
    # 时柱干支：五鼠遁（跨日后日干）
    hz = hour_idx
    h_gan = ((day_used_g % 5) * 2 + hz) % 10   # 五鼠遁：起子干=(日干%5)*2，逐支顺推
    m_no = lm if lm <= 12 else lm - 12
    yun = YUE_YUN[m_no]
    day_idx = (yun + ld - 1) % 12
    gang_idx = (day_idx + hour_idx - 1) % 12
    offset = (gang_idx - 4) % 12
    hour_gong = (gang_idx + 1) % 12
    tk = _type_key(gang_idx)
    fa_name, fa_ben = FA_YONG[tk]
    fa_gong = (fa_ben + offset) % 12
    key_jiang = {'登明': (11 + offset) % 12, '神后': (0 + offset) % 12,
                 '大吉': (1 + offset) % 12}
    gua = json.loads(json.dumps(GUA[tk]))

    jiang_order = [{'name': nm, 'dz': ZHI[(ben + offset) % 12],
                    'benGong': ZHI[ben], 'order': i + 1}
                   for i, (nm, ben) in enumerate(JIANG)]
    fall = {(ben + offset) % 12: nm for nm, ben in JIANG}
    day_kong = _xun_kong(p4_nat[2][0], p4_nat[2][1])   # 自然日旬空
    time_kong = _xun_kong(h_gan % 10, hz)              # 时柱旬空
    kong_hits = []
    for label, gidx in (('天罡宫', gang_idx), ('占时宫', hour_gong),
                        ('发用将临宫', fa_gong)):
        if ZHI[gidx] in day_kong:
            kong_hits.append({'kind': 'day',
                              'text': f'{label}（{ZHI[gidx]}）值日上空亡'})
        if ZHI[gidx] in time_kong:
            kong_hits.append({'kind': 'time',
                              'text': f'{label}（{ZHI[gidx]}）值时上空亡'})
    cells = []
    for i in range(12):
        z = ZHI[i]
        marks = []
        if i == yun:
            marks.append({'k': '月', 'label': '初一'})
        if i == day_idx:
            marks.append({'k': '日', 'label': '日宫'})
        if i == hour_gong:
            marks.append({'k': '时', 'label': '时宫'})
        if i == gang_idx:
            marks.append({'k': '罡', 'label': '起罡'})
        row, col = LAYOUT[i]
        cells.append({'dzIdx': i, 'dz': z, 'wx': ZHI_WX[z],
                      'wxColor': ZHI_COLOR[ZHI_WX[z]],
                      'jiang': fall.get(i, ''),
                      'isSiZhong': i in (0, 3, 6, 9),
                      'isKeyJiang': i in key_jiang.values(),
                      'isMonthStart': i == yun, 'isDayGong': i == day_idx,
                      'isHourGong': i == hour_gong, 'isGangGong': i == gang_idx,
                      'isFaYongZhen': i == fa_gong, 'marks': marks,
                      'row': row, 'col': col})
    # 服务端口径怪癖：闰月输出双「闰」前缀（闰闰六月，真值核实）
    m_name = ('闰闰' if is_leap else '') + MONTH_NAME[m_no] + '月'
    y_gan, y_zhi = (ly - 4) % 10, (ly - 4) % 12   # 农历年干支
    pan = {
        'solarText': f'{date_str} {time_str}',
        'solarDate': date_str, 'timeStr': time_str,
        'lunarText': f'{GAN[y_gan]}{ZHI[y_zhi]}年 {m_name}{CN_DAY[ld]} · {ZHI[hour_idx]}时',
        'lunarMonth': lm, 'isLeapMonth': bool(is_leap),
        'lunarMonthName': m_name, 'lunarDay': ld, 'lunarDayCn': CN_DAY[ld],
        'hourDz': ZHI[hour_idx],
        'yearGanZhi': GAN[y_gan] + ZHI[y_zhi],
        'dayGanZhi': GAN[p4_nat[2][0]] + ZHI[p4_nat[2][1]],   # 自然日柱（23时不换）
        'timeGanZhi': GAN[h_gan % 10] + ZHI[hz],              # 跨日后日干五鼠遁
        'dayChange': 0,
        'monthStartDz': ZHI[yun], 'monthStartDzIdx': yun,
        'dayDz': ZHI[day_idx], 'dayDzIdx': day_idx,
        'hourGongDz': ZHI[hour_gong], 'hourGongDzIdx': hour_gong,
        'gangDz': ZHI[gang_idx], 'gangDzIdx': gang_idx,
        # Zhen（阵）规则（6 样本破译）：该将是否为当前 typeKey 的发用将
        # meng→登明阵 / ji→大吉阵 / zhong→神后阵，与其落宫位置无关
        'dengMingDz': ZHI[key_jiang['登明']], 'dengMingDzIdx': key_jiang['登明'],
        'dengMingZhen': tk == 'meng',
        'shenHouDz': ZHI[key_jiang['神后']], 'shenHouDzIdx': key_jiang['神后'],
        'shenHouZhen': tk == 'zhong',
        'daJiDz': ZHI[key_jiang['大吉']], 'daJiDzIdx': key_jiang['大吉'],
        'daJiZhen': tk == 'ji',
        'typeKey': tk, 'typeLabel': TYPE_LABEL[tk][1],
        'shortLabel': TYPE_LABEL[tk][2],
        'gua': gua, 'jiangOrder': jiang_order,
        'dayXunKong': day_kong, 'timeXunKong': time_kong,
        'kongHits': kong_hits, 'palaceCells': cells,
        'jiangNumMap': dict(JIANG_NUM),
    }
    return {'date': date_str, 'time': time_str, 'pan': pan, 'askId': '',
            'poemView': None, 'zongGuaCur': gua, 'zongKey': tk,
            'poemGroups': POEM_GROUPS, 'monthRhyme': MONTH_RHYME,
            'poemCatalog': CATALOG}


def main():
    import sys
    d = sys.argv[1] if len(sys.argv) > 1 else '2027-01-02'
    t = sys.argv[2] if len(sys.argv) > 2 else '08:30'
    print(json.dumps(paipan(d, t), ensure_ascii=False, indent=1))


if __name__ == '__main__':
    main()
