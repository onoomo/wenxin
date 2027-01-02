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
