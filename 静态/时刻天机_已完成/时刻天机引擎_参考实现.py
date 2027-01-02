# -*- coding: utf-8 -*-
"""时刻天机 —— 全离线排盘引擎（依据反编译 3e72.js 逐行移植，与内嵌 lunar-javascript 口径一致）

输入：date(YYYY-MM-DD) + time(HH:mm)
输出：与原页面 calculate() 写入的字段一一对应：
  yearGanZhi / monthGanZhi / dayGanZhi / hourGanZhi、result(10 项)、
  shenshaData(18 项)、tianGanShenshaData(7 项，带 HTML color span)、
  dizhiShenshaData(11 项，带 HTML color span)、xunKongHour / xunKongKe、
  formattedDateTime / lunarDateText、keList(6 项)。

与原 JS 的一致性要点：
- 四柱：年柱立春、月柱十二节，日柱按日历日（不因 23 点换日）；
  时柱天干使用「23 点后按次日日干」五鼠遁（与 lunar-javascript getTimeInGanZhi 一致）。
- 课体：分钟 u=minutes(+秒/60)，k=floor(u/10)；
  时干五子遁首干 h（甲己→甲、乙庚→丙、丙辛→戊、丁壬→庚、戊癸→壬）；
  课干 = 天干[(index(h)+k)%10]，课支 = 地支[k]；十神、纳音、藏干、十二长生、
  18 种神煞按原表查询；xunKong 按六十甲子旬空。
- 本术法无服务端排盘接口，基准为反编译原 JS（node 直接执行 3e72.js 输出对拍）。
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


# ── 时刻天机：原 3e72.js 移植 ────────────────────────────────
FIVE_COLORS = {
    "甲": "#3B7350", "乙": "#3B7350", "丙": "#B54034", "丁": "#B54034",
    "戊": "#825833", "己": "#825833", "庚": "#A67824", "辛": "#A67824",
    "壬": "#315E8C", "癸": "#315E8C", "子": "#315E8C", "丑": "#825833",
    "寅": "#3B7350", "卯": "#3B7350", "辰": "#825833", "巳": "#B54034",
    "午": "#B54034", "未": "#825833", "申": "#A67824", "酉": "#A67824",
    "戌": "#825833", "亥": "#315E8C",
}

# 藏干（按地支序）
CANG_GAN = ("癸", "己、癸、辛", "甲、丙、戊", "乙", "戊、乙、癸", "丙、庚、戊",
            "丁、己", "己、丁、乙", "庚、壬、戊", "辛", "戊、辛、丁", "壬、甲")

# 纳音 60 甲子（原 JS 表，含「城墙土/佛灯火/大海水」等原字）
NAYIN_TTJ = {
    "甲子": "海中金", "乙丑": "海中金", "丙寅": "炉中火", "丁卯": "炉中火", "戊辰": "大林木", "己巳": "大林木",
    "庚午": "路旁土", "辛未": "路旁土", "壬申": "剑锋金", "癸酉": "剑锋金", "甲戌": "山头火", "乙亥": "山头火",
    "丙子": "涧下水", "丁丑": "涧下水", "戊寅": "城墙土", "己卯": "城墙土", "庚辰": "白蜡金", "辛巳": "白蜡金",
    "壬午": "杨柳木", "癸未": "杨柳木", "甲申": "泉中水", "乙酉": "泉中水", "丙戌": "屋上土", "丁亥": "屋上土",
    "戊子": "霹雳火", "己丑": "霹雳火", "庚寅": "松柏木", "辛卯": "松柏木", "壬辰": "长流水", "癸巳": "长流水",
    "甲午": "沙中金", "乙未": "沙中金", "丙申": "山下火", "丁酉": "山下火", "戊戌": "平地木", "己亥": "平地木",
    "庚子": "壁上土", "辛丑": "壁上土", "壬寅": "金箔金", "癸卯": "金箔金", "甲辰": "佛灯火", "乙巳": "佛灯火",
    "丙午": "天河水", "丁未": "天河水", "戊申": "大驿土", "己酉": "大驿土", "庚戌": "钗钏金", "辛亥": "钗钏金",
    "壬子": "大海水", "癸丑": "桑柘木", "甲寅": "大溪水", "乙卯": "大溪水", "丙辰": "沙中土", "丁巳": "沙中土",
    "戊午": "天上火", "己未": "天上火", "庚申": "石榴木", "辛酉": "石榴木", "壬戌": "大海水", "癸亥": "大海水",
}

# 十二长生表（原 queryLongevity）
LONGEVITY = {
    "甲": "亥子丑寅卯辰巳午未申酉戌", "乙": "亥子丑寅卯辰巳午未申酉戌",
    "丙": "寅卯辰巳午未申酉戌亥子丑", "丁": "寅卯辰巳午未申酉戌亥子丑",
    "戊": "申酉戌亥子丑寅卯辰巳午未", "己": "申酉戌亥子丑寅卯辰巳午未",
    "庚": "巳午未申酉戌亥子丑寅卯辰", "辛": "巳午未申酉戌亥子丑寅卯辰",
    "壬": "申酉戌亥子丑寅卯辰巳午未", "癸": "申酉戌亥子丑寅卯辰巳午未",
}
LONG_STAGES = ("长生", "沐浴", "冠带", "临官", "帝旺", "衰", "病", "死", "墓", "绝", "胎", "养")

# 局部 queryAllShensha 表（shenshaData 原始值用）
Q_ALL_TG = {
    "贵人": {"甲": "丑、未", "乙": "子、申", "丙": "亥、酉", "丁": "亥、酉", "戊": "丑、未",
           "己": "子、申", "庚": "丑、未", "辛": "寅、午", "壬": "卯、巳", "癸": "卯、巳"},
    "沐浴": {"甲": "亥", "乙": "亥", "丙": "卯", "丁": "卯", "戊": "酉", "己": "酉",
           "庚": "午", "辛": "午", "壬": "酉", "癸": "酉"},
    "干禄": {"甲": "寅", "乙": "卯", "丙": "巳", "丁": "午", "戊": "巳", "己": "午",
           "庚": "酉", "辛": "戌", "壬": "亥", "癸": "子"},
    "羊刃": {"甲": "卯", "乙": "寅", "丙": "午", "丁": "巳", "戊": "午", "己": "巳",
           "庚": "酉", "辛": "申", "壬": "子", "癸": "亥"},
    "红艳": {"甲": "午", "乙": "未", "丙": "申", "丁": "酉", "戊": "辰", "己": "巳",
           "庚": "子", "辛": "丑", "壬": "寅", "癸": "卯"},
    "金舆": {"甲": "辰", "乙": "未", "丙": "未", "丁": "未", "戊": "辰", "己": "辰",
           "庚": "未", "辛": "未", "壬": "戌", "癸": "戌"},
    "学堂": {"甲": "亥", "乙": "亥", "丙": "寅", "丁": "寅", "戊": "申", "己": "申",
           "庚": "巳", "辛": "巳", "壬": "申", "癸": "申"},
}

Q_ALL_DZ = {
    "驿马": {"子": "寅", "丑": "卯", "寅": "申", "卯": "巳", "辰": "寅", "巳": "亥",
           "午": "申", "未": "巳", "申": "寅", "酉": "亥", "戌": "申", "亥": "巳"},
    "华盖": {"子": "辰", "丑": "丑", "寅": "戌", "卯": "未", "辰": "辰", "巳": "丑",
           "午": "戌", "未": "未", "申": "辰", "酉": "丑", "戌": "戌", "亥": "未"},
    "桃花": {"子": "酉", "丑": "午", "寅": "卯", "卯": "子", "辰": "酉", "巳": "午",
           "午": "卯", "未": "子", "申": "酉", "酉": "午", "戌": "卯", "亥": "子"},
    "红鸾": {"子": "卯", "丑": "寅", "寅": "丑", "卯": "子", "辰": "亥", "巳": "戌",
           "午": "酉", "未": "申", "申": "未", "酉": "午", "戌": "巳", "亥": "辰"},
    "天喜": {"子": "酉", "丑": "申", "寅": "未", "卯": "午", "辰": "巳", "巳": "辰",
           "午": "卯", "未": "寅", "申": "丑", "酉": "子", "戌": "亥", "亥": "戌"},
    "孤辰": {"子": "寅", "丑": "寅", "寅": "巳", "卯": "巳", "辰": "巳", "巳": "申",
           "午": "申", "未": "申", "申": "亥", "酉": "亥", "戌": "亥", "亥": "寅"},
    "寡宿": {"子": "戌", "丑": "戌", "寅": "丑", "卯": "丑", "辰": "丑", "巳": "辰",
           "午": "辰", "未": "辰", "申": "未", "酉": "未", "戌": "未", "亥": "戌"},
    "亡神": {"寅": "巳", "午": "巳", "戌": "巳", "亥": "寅", "卯": "寅", "未": "寅",
           "巳": "申", "酉": "申", "丑": "申", "申": "亥", "子": "亥", "辰": "亥"},
    "劫煞": {"子": "巳", "丑": "寅", "寅": "亥", "卯": "申", "辰": "巳", "巳": "寅",
           "午": "巳", "未": "亥", "申": "巳", "酉": "寅", "戌": "亥", "亥": "申"},
    "丧门": {"子": "寅", "丑": "卯", "寅": "辰", "卯": "巳", "辰": "午", "巳": "未",
           "午": "申", "未": "酉", "申": "戌", "酉": "亥", "戌": "子", "亥": "丑"},
    "吊客": {"子": "戌", "丑": "亥", "寅": "子", "卯": "丑", "辰": "寅", "巳": "卯",
           "午": "辰", "未": "巳", "申": "午", "酉": "未", "戌": "申", "亥": "酉"},
}

# data 中的 tianganShensha（tianGanShenshaData 用；含飞刃与另一版沐浴）
DATA_TG_SHENSHA = {
    "贵人": {"甲": "丑、未", "乙": "子、申", "丙": "亥、酉", "丁": "亥、酉", "戊": "丑、未",
           "己": "子、申", "庚": "丑、未", "辛": "寅、午", "壬": "卯、巳", "癸": "卯、巳"},
    "沐浴": {"甲": "亥", "乙": "戌", "丙": "酉", "丁": "申", "戊": "未", "己": "午",
           "庚": "巳", "辛": "辰", "壬": "卯", "癸": "寅"},
    "干禄": {"甲": "寅", "乙": "卯", "丙": "巳", "丁": "午", "戊": "巳", "己": "午",
           "庚": "酉", "辛": "戌", "壬": "亥", "癸": "子"},
    "羊刃": {"甲": "卯", "乙": "寅", "丙": "午", "丁": "巳", "戊": "午", "己": "巳",
           "庚": "酉", "辛": "申", "壬": "子", "癸": "亥"},
    "飞刃": {"甲": "酉", "乙": "戌", "丙": "子", "丁": "丑", "戊": "子", "己": "丑",
           "庚": "卯", "辛": "辰", "壬": "午", "癸": "未"},
    "红艳": {"甲": "午", "乙": "未", "丙": "申", "丁": "酉", "戊": "辰", "己": "巳",
           "庚": "子", "辛": "丑", "壬": "寅", "癸": "卯"},
    "金舆": {"甲": "辰", "乙": "未", "丙": "未", "丁": "未", "戊": "辰", "己": "辰",
           "庚": "未", "辛": "未", "壬": "戌", "癸": "戌"},
    "学堂": {"甲": "亥", "乙": "亥", "丙": "寅", "丁": "寅", "戊": "申", "己": "申",
           "庚": "巳", "辛": "巳", "壬": "申", "癸": "申"},
}
TG_SHENSHA_LIST = ("贵人", "干禄", "羊刃", "飞刃", "红艳", "金舆", "学堂")
DZ_SHENSHA_LIST = ("驿马", "华盖", "桃花", "红鸾", "天喜", "孤辰", "寡宿", "亡神", "劫煞", "丧门", "吊客")
Q_ALL_ORDER = ("贵人", "沐浴", "干禄", "羊刃", "红艳", "金舆", "学堂") + DZ_SHENSHA_LIST


def _colorize(s):
    if not s:
        return ""
    parts = []
    for ch in s.replace(",", "、").split("、"):
        ch = ch.strip()
        if not ch:
            continue
        parts.append('<span style="color: %s">%s</span>' % (FIVE_COLORS.get(ch, "#000"), ch))
    return "、".join(parts)


def _ten_gods(day_gan, other_gan):
    wx = {"甲": "木", "乙": "木", "丙": "火", "丁": "火", "戊": "土", "己": "土",
          "庚": "金", "辛": "金", "壬": "水", "癸": "水"}
    yy = {"甲": "阳", "乙": "阴", "丙": "阳", "丁": "阴", "戊": "阳", "己": "阴",
          "庚": "阳", "辛": "阴", "壬": "阳", "癸": "阴"}
    i, n = wx[day_gan], wx[other_gan]
    same = yy[day_gan] == yy[other_gan]
    if i == n:
        return "比肩" if same else "劫财"
    rel = {("木", "火"): "食伤", ("木", "土"): "财", ("木", "金"): "杀官", ("木", "水"): "印",
           ("火", "土"): "食伤", ("火", "金"): "财", ("火", "水"): "杀官", ("火", "木"): "印",
           ("土", "金"): "食伤", ("土", "水"): "财", ("土", "木"): "杀官", ("土", "火"): "印",
           ("金", "水"): "食伤", ("金", "木"): "财", ("金", "火"): "杀官", ("金", "土"): "印",
           ("水", "木"): "食伤", ("水", "火"): "财", ("水", "土"): "杀官", ("水", "金"): "印"}[ (i, n) ]
    if rel == "食伤":
        return "食神" if same else "伤官"
    if rel == "财":
        return "偏财" if same else "正财"
    if rel == "杀官":
        return "七杀" if same else "正官"
    return "偏印" if same else "正印"


def _query_longevity(gan, zhi):
    if gan not in LONGEVITY:
        return "输入的天干不合法，请输入正确的天干（甲、乙、丙、丁、戊、己、庚、辛、壬、癸）。"
    s = LONGEVITY[gan]
    i = s.find(zhi)
    if i < 0:
        return "该天干（%s）在此地支（%s）上无对应的十二长生状态。" % (gan, zhi)
    return LONG_STAGES[i]


def _xun_kong(gz):
    for i in range(60):
        g, z = i % 10, i % 12
        if GAN[g] + ZHI[z] == gz:
            return ("戌、亥", "申、酉", "午、未", "辰、巳", "寅、卯", "子、丑")[i // 10]
    return "未知"


def _day_gz(sy, sm, sd, offset=0):
    idx = (datetime.date(sy, sm, sd) - _LUNAR_EPOCH).days + offset
    return (_DAY_EPOCH_GAN + idx) % 10, (_DAY_EPOCH_ZHI + idx) % 12


def paipan(date_str, time_str):
    """返回与原页面 calculate() 后字段同构的 dict。"""
    y, m, d = map(int, date_str.split("-"))
    hh, mm_ = map(int, time_str.split(":"))
    ly, lm, ld, is_leap = solar_to_lunar(y, m, d)
    (yg_lc, yz_lc), (mg_lc, mz_lc), _, _ = bazi(y, m, d, hh, mm_)
    # 年柱（显示）= 农历年干支（正月初一换年）；月柱 = 按「节气日期」换月（当日即换，
    # 不精确到时刻），月干五虎遁用立春年干——与 lunar-javascript plain getter 一致
    ly_g, lz_g = (ly - 4) % 10, (ly - 4) % 12
    jies = jie_minutes(y)
    cur_date = datetime.date(y, m, d)
    jan1_d = datetime.date(y, 1, 1)
    kk = -1
    for i2, v2 in enumerate(jies):
        if cur_date >= jan1_d + datetime.timedelta(days=v2 // 1440):
            kk = i2
        else:
            break
    if kk == -1:
        mz2 = 0
        yg_for_month = (y - 1 - 4) % 10
    else:
        mz2 = (kk + 1) % 12
        lichun_d = jan1_d + datetime.timedelta(days=jies[1] // 1440)
        yg_for_month = (y - 4) % 10 if cur_date >= lichun_d else (y - 1 - 4) % 10
    yin_gan2 = ((yg_for_month % 5) * 2 + 2) % 10
    mg2 = (yin_gan2 + (mz2 - 2) % 12) % 10
    # 日柱：日历日（不换日）；时柱：23 点后按次日日干起
    dg, dz = _day_gz(y, m, d, 0)
    dg_exact, _ = _day_gz(y, m, d, 1 if hh >= 23 else 0)
    hz = ((hh + 1) // 2) % 12
    hg = ((dg_exact % 5) * 2 + hz) % 10

    year_gz = GAN[ly_g] + ZHI[lz_g]
    month_gz = GAN[mg2] + ZHI[mz2]
    day_gz = GAN[dg] + ZHI[dz]
    hour_gz = GAN[hg] + ZHI[hz]

    c = GAN[hg]
    l = ZHI[hz]
    seconds = 0
    u = mm_ + seconds / 60
    k = int(u // 10)  # floor
    d_zhi = ZHI[k]
    h5 = {"甲": "甲", "己": "甲", "乙": "丙", "庚": "丙", "丙": "戊", "辛": "戊",
          "丁": "庚", "壬": "庚", "戊": "壬", "癸": "壬"}[c]
    f = GAN[(GAN.index(h5) + k) % 10]
    m_gz = c + l
    v_gz = f + d_zhi
    result = {
        "shishen": _ten_gods(c, f),
        "hourGang": c, "keGang": f, "hourZhi": l, "keZhi": d_zhi,
        "naYinHour": NAYIN_TTJ[m_gz], "naYinKe": NAYIN_TTJ[v_gz],
        "hourTougan": CANG_GAN[ZHI.index(l)], "keTougan": CANG_GAN[ZHI.index(d_zhi)],
        "shiZhangSheng": _query_longevity(c, l),
        "keZhangSheng": _query_longevity(f, d_zhi),
    }

    # shenshaData：局部 e/a 表
    shensha_data = {}
    for name, tb in Q_ALL_TG.items():
        shensha_data[name] = {"hour": tb.get(c, ""), "ke": tb.get(f, "")}
    for name, tb in Q_ALL_DZ.items():
        shensha_data[name] = {"hour": tb.get(l, ""), "ke": tb.get(d_zhi, "")}

    tian_gan_data = {}
    for name in TG_SHENSHA_LIST:
        tb = DATA_TG_SHENSHA.get(name, {})
        tian_gan_data[name] = {"hour": _colorize(tb.get(c, "")), "ke": _colorize(tb.get(f, ""))}

    di_zhi_data = {}
    for name in DZ_SHENSHA_LIST:
        tb = DATA_TG_SHENSHA.get(name) or Q_ALL_DZ[name]
        tb = Q_ALL_DZ[name]
        di_zhi_data[name] = {"hour": _colorize(tb.get(l, "")), "ke": _colorize(tb.get(d_zhi, ""))}

    ke_list = []
    for i in range(6):
        g = GAN[(GAN.index(h5) + i) % 10]
        z = ZHI[i]
        ke_list.append({
            "index": i, "gan": g, "zhi": z,
            "ganColor": FIVE_COLORS.get(g, "#262932"),
            "zhiColor": FIVE_COLORS.get(z, "#262932"),
            "minText": "%02d分" % (10 * i),
            "active": i == k,
        })

    return {
        "yearGanZhi": year_gz, "monthGanZhi": month_gz, "dayGanZhi": day_gz, "hourGanZhi": hour_gz,
        "result": result,
        "shenshaData": shensha_data,
        "tianGanShenshaData": tian_gan_data,
        "dizhiShenshaData": di_zhi_data,
        "xunKongHour": _xun_kong(m_gz),
        "xunKongKe": _xun_kong(v_gz),
        "formattedDateTime": f"{date_str} {time_str}",
        "lunarDateText": _cn_year(ly) + "年" + ("闰" if is_leap else "") + LUNAR_MONTH[lm] + _cn_day(ld),
        "keList": ke_list,
    }


def main():
    ap = argparse.ArgumentParser(description="时刻天机全离线排盘引擎")
    ap.add_argument("date")
    ap.add_argument("time")
    ap.add_argument("--json", action="store_true")
    a = ap.parse_args()
    r = paipan(a.date, a.time)
    if a.json:
        print(json.dumps(r, ensure_ascii=False, indent=2))
    else:
        x = r["result"]
        print(r["yearGanZhi"], r["monthGanZhi"], r["dayGanZhi"], r["hourGanZhi"],
              "| 时辰", x["hourGang"] + x["hourZhi"], "| 课", x["keGang"] + x["keZhi"],
              "|", x["shishen"], "|", r["xunKongHour"], r["xunKongKe"])


if __name__ == "__main__":
    main()
