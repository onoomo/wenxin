# 戚都翁 —— 原版反编译归档

> 📌 状态：✅ 完整 — 问心处已有逐字段验证的离线引擎，样本仅作盘面对照


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/qiDuWeng/qdw` | `1fa9` | 输入（与神易数共用壳 1fa9） |
| `pages_tuiYan/qiDuWeng/qiDuWeng` | `5554` | 排盘页 |
| `pages_tuiYan/qiDuWeng/qdwResult` | `36f8` | 结果 |
| `pages_tuiYan/qiDuWeng/qdwSaved` | `cf30` | 卦账 |

- 归档模块共 **50** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（该页为全局样式，无 scoped id）；`91_补充样式.css` 为该卡专属 class 规则（77 条）。

## 排盘接口

```
GET /qiduweng/index?date=&time=&type=&currentTi=&currentYong=   —— 排盘主体
GET /applet/bazi?date=&time=&type=0                               —— 四柱
GET /ai                                                     —— AI 解读
GET /index/index?panType=...&token=
```

`currentTi`/`currentYong` 为体用（现用神）；问心处已有本地戚都翁引擎，可作为离线基准对照。

## 返回字段与盘面内容

- 返回体用、旺衰、六亲六神与分项断语；结果页含 markdown 渲染（`markdown-h1`~`markdown-bold`、`ji-good`/`ji-xiong` 吉凶着色）、AI 解读面板。

## 界面结构（视图 render + 样式）

`qdw-*` 专属 class：卦爻纵向排列、每爻可展开体用类象断语、吉凶以红（`ji-good`）/深色（`ji-xiong`）区分，右下角圆钮触发 AI 解读。

## 离线可行性

**高（但已有本地实现）**：问心处已含戚都翁离线引擎（体用类象断语），本目录价值在于**原版界面与字段对照**，无需抓表。

## 移植提示

用本目录 render/样式对齐问心处现有戚都翁页的盘面结构与配色。
