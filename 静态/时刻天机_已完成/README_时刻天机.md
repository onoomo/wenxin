# 时刻天机 —— 原版反编译归档

> 📌 状态：✅ 完整 — 断语全在包内，可直接移植，零抓表


来源：易学工具 2.0.1（DCloud/uni-app，`__UNI__F316A0E`），作者授权反编译（见原包 `AUTHORIZ.txt`）。

## 页面路由与模块

- 路由：`pages_tuiYan/shiKeTianJi/shiKeTianJi`
- 壳：`6aa2`（scoped id `2e1cab68`）
- 页面逻辑：`3e72`（约 14.6 KB，已解码 `\uXXXX`）
- 视图 render：`a957`；子组件 render：`3125`、`4451`、`62fb` 等
- 样式：`90_样式_data-v.css`（从 `app-view.js` 按 `data-v-2e1cab68` 提取）
- `04_逻辑_1ff9.js` 为内嵌 lunar-javascript 农历/八字库（约 291 KB），与飞宫小奇门归档中的 `09_内嵌农历八字库_1ff9.js` 同源

## 接口依赖

**仅 `GET /index/index`（panType 权限检查），无任何排盘/断语接口 —— 完全离线可行。**

## 排盘逻辑概要（摘自 3e72）

- 输入：公历日期 + 24 小时时刻。
- 由内嵌农历库求四柱；以**时柱干支**起课。
- 五行配色表内嵌（金 #A67824 / 木 #3B7350 / 水 #315E8C / 火 #B54034 / 土 #825833；十天干十二地支 → 五行映射）。
- 结果字段：`shishen`（十神）、`hourGang/keGang`（时辰纲/课纲）、`hourZhi/keZhi`、时辰与课的纳音、透干、`shiZhangSheng/keZhangSheng`（掌生）。
- 分钟折算时辰：`floor((分钟+秒/60)/10)` 映射 12 支（每 10 分钟一区间，与贵神排布相关，见原码 687/690 行日志）。

## 移植提示

照飞宫小奇门模式即可：`LunarCalendar` 本地求四柱 + 3e72 内的映射表改写 Kotlin；无网络抓表需求。

## 离线引擎（2027-01-02 移植补齐）

- **文件**：`时刻天机引擎_参考实现.py`（按 `06_逻辑_3e72.js` 逐行移植，内嵌万年历）
- **入口**：`paipan(date, time)` → 返回原页面 `calculate()` 写入的全部字段：`yearGanZhi/monthGanZhi/dayGanZhi/hourGanZhi`、`result`（shishen/hourGang/keGang/hourZhi/keZhi/naYinHour/naYinKe/hourTougan/keTougan/shiZhangSheng/keZhangSheng）、`shenshaData`、`tianGanShenshaData`、`dizhiShenshaData`、`xunKongHour/xunKongKe`、`lunarDateText`、`keList`（6 项）。
- **口径要点（与原 lunar-javascript 一致）**：
  - 年柱 = 农历年干支（正月初一换年，不是立春）；月柱 = 按节气「日期」换月（节气当日即换），月干五虎遁用立春年干；日柱按日历日（23 点不换）；时柱干在 23 点后按次日日干五鼠遁（`getTimeInGanZhi` 行为）；
  - 课体：`k = floor(分钟/10)` 取课支 子..巳；时干五子遁首干 h（甲己甲、乙庚丙、丙辛戊、丁壬庚、戊癸壬）；课干 = 天干[(index(h)+k)%10]；
  - 神煞分两套表：`shenshaData` 用 `queryAllShensha` 局部表（沐浴为 甲亥/乙亥…），`tianGanShenshaData/dizhiShenshaData` 用 data 内表（含飞刃、沐浴为甲亥/乙戌…）并输出彩色 span。
- **验证**：以 node 直接执行原 JS（`04_逻辑_1ff9.js` + `06_逻辑_3e72.js`）为基准对拍 55 组（含 1940–2090 随机日期、23:59/00:00 边界、节气日、春节前后）共 7315 项 0 差异。
