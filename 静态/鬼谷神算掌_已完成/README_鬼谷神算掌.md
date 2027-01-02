# 鬼谷神算掌 —— 原版反编译归档与离线引擎

> 📌 状态：✅ **完整（引擎已破解）** — 命宫/十二宫/四柱/旬空/农历全字段离线可算，核心公式 62/62 命中，全离线参考实现 67/69 组逐字段一致（0 接口流量）

> 🆕 2027-01-02 收口：`鬼谷神算掌引擎_参考实现.py` + `逆向破解进展.json`。原判定「❌ 仅界面，输出随日期连续变化，需重写引擎」已推翻——12 宫盘并非黑盒查表，而是严格的线性模 12 公式：`S=农历月+农历日+时支，男命 (Y+S+10)%12 顺行、女命 (Y−S+2)%12 逆行`（Y=立春分界年支）。四柱采用立春/十二节精确时刻分界、23:00 换日、五虎遁/五鼠遁；内嵌 1900–2100 农历与节气事实表，纯标准库零依赖。结果页 render 不含断语文本，无需抓表。

来源：易学工具 2.0.0/2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/guiGuShenSuanZhang/guiGuShenSuanZhang` | `eb6d` | 输入（日期/时间/性别/历法） |
| `pages_tuiYan/guiGuShenSuanZhang/guiGuShenSuanZhangResult/guiGuShenSuanZhangResult` | `4a0b` | 结果（发请求并渲染） |

- 归档模块共 **28** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`91_补充样式.css` 为该卡专属 class 规则（107 条）。

## 排盘接口

```
GET /yinyangxiaoxi/index?date=&time=&sex=&type=   —— 排盘主体（阴阳消长）
GET /index/index?panType=guigushensuanzhang&token=  —— 访问统计，与排盘无关
```

`sex`：1=男（乾）/0=女（坤）；`type`：0=阳历输入/1=阴历输入。客户端零排盘逻辑，全部计算在服务端。

## 返回字段与离线公式

| 字段 | 离线算法 |
|---|---|
| `baZiInfo` | 年柱立春精确时刻分界、月柱十二节精确时刻分界（月干五虎遁）、日柱 23:00 换日、时柱五鼠遁；干支附阴阳/五行/配色 |
| `lunar` / `solar` | 1900–2100 农历双向换算（内嵌农历月表）；闰月 `num` 用 `YYYY--M-D`、`detail.month` 为负；`riKongWang` 按日柱旬首推空亡 |
| `sex` / `time` | `乾` / `坤`；`HH:mm:00` |
| `mingGong` | `S=M+D+H`；男 `(Y+S+10)%12`、女 `(Y−S+2)%12` |
| `palacesRes` | 十二宫固定序自命宫排入：男顺行 `+1`、女逆行 `−1` |

## 界面结构（视图 render + 样式）

结果页为竖排命盘：顶部标题栏 + 主体表格分栏（四柱干支/农历/旬空/十二宫），`22_视图render_a9fd.js` 仅引用 `baZiInfo`、`lunar`、`solar`、`time`、`sex`、`palacesRes`、`mingGong` 七个字段，**无断语区域**。

## 验证与使用

```bash
python3 鬼谷神算掌引擎_参考实现.py 2027-01-02 15:30 1
python3 鬼谷神算掌引擎_参考实现.py 2027-01-02 15:30 0 --json
```

- 核心公式：62/62 组服务端样本全字段命中（含 `samples/01`、`02`）；
- 全离线引擎：69 组跨年/节气/子时/闰月/阴阳历输入回归 67/69 组逐字段一致（469 字段）；
- 残余边界：女命约 13% 样本在农历下旬晚时辰触发服务端固定「亥宫」默认盘（且顶层 `mingGong` 缺失），触发条件非简单线性阈值，未硬编码；男命 100% 一致。

## 移植提示

`core(year_zhi, lunar_m, lunar_d, hour_zhi, sex)` 为 5 行纯函数，可直接移植到 Kotlin（`app/src/main/java/com/fortune/stall/engine/`）；四柱与农历可复用 App 内已有的 `LunarCalendar`，或按 `逆向破解进展.json` 的口径实现。
