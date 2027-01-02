# 心易紫微斗数（前端引擎源码）

来源：心易网页版（xinyi.moonviewstars.com）pyodide 前端包解出，明文 Python 源码。
心易注释明示"算法就是电脑版那一份"，即文墨口径。

## 文件
- ziwei.py —— 紫微完整安星：安紫微诀/十四主星/六吉六煞/42 颗杂曜/博士·将前·岁前十二神/命主身主/方位/四化
- ziwei_miao.py —— 庙旺利陷全表（QUAN）+ 得数表（MING）+ 杂曜表（FUZA）
- cal.py / lunar.py / almanac.py / base.py —— 历法底座（节气分/历史朔闰/干支）
- settings.py —— 口径开关实现（闰月分界默认"照文墨"：月中分界、四化派别、火铃、魁钺等）
- boot_口径选项.json —— 全部排盘选项的原始配置（含默认值与出处注记）
- notes.py —— 星曜注解

依赖：guoxue 包内其余模块按需补（sky/、store.py 等为通用支撑）。
