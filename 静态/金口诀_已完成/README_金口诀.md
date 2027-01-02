# 金口诀 —— 原版反编译归档

> 📌 状态：✅ 完整 — 问心处已有逐字段验证的离线引擎，样本仅作盘面对照


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/jinKouJue/jkj` | `fd5c` | 输入 |
| `pages_tuiYan/jinKouJue/jkjResult` | `940d` | 结果 |

- 归档模块共 **34** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（该页为全局样式，无 scoped id）；`91_补充样式.css` 为该卡专属 class 规则（60 条）。

## 排盘接口

```
GET /jinkoujue/index?date=&time=&type=&sex=&yueJiangNum=&diFenNum=   —— 排盘主体
GET /index/index?panType=...&token=
```

`yueJiangNum`（月将）、`diFenNum`（地分）由用户选定，二者决定盘式基础。

## 返回字段与盘面内容

- 返回月将/贵神/四课三传/旺衰与断语；字段含 `jiangShen`（将神）、`guiShen`（贵神）、`diFen`（地分）、`renYuan`（人元）。

## 界面结构（视图 render + 样式）

`jk-*` 专属 class：地分十二宫环盘 + 将神/贵神标注 + 三传排列，断语以 `jk-info-label` 等分组展示。

## 离线可行性

**高（但已有本地实现）**：问心处已有金口诀离线引擎（月将地分十二宫/昼夜贵人/四大空亡等 26 样本逐字段验证），本目录用于**原版界面与字段对照**。

## 移植提示

对照 `jk-*` 结构，把原版地分环盘与三传排布移植进问心处金口诀页。
