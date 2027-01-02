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

## 离线引擎（2027-01-02 复检补齐）

- **文件**：`戚都翁引擎_参考实现.py`（内嵌 1900–2100 万年历，零网络、零外部依赖）
- **入口**：`paipan(date, time, date_type=0, current_ti=None, current_yong=None)` → 与 `/qiduweng/index` 返回同构（47 字段：`baZiInfo / tiInfo / yongInfo / tiXiangYi / yongXiangYi / relationship / finalJiXiong`）
- **规则要点**：
  - 体 `currentTi` 只认 12 地支；用 `currentYong` 只认五行字（其它值走服务端退化分支：无直接关系/平，或双无值=用生体/大吉）；
  - 缺省体用按前端 c923 公式推导：体=时支；用五行 = `[水,火,木,金,土][(时支寅起序 − ((农历月−1)%12 + 农历日−1)%12) % 12 % 5]`；
  - `state` = 五行在月支（节气月）的旺相休囚死（春木旺 / 夏火旺 / 秋金旺 / 冬水旺 / 四季土旺）；
  - `relationship` = 体用五行比和/生/克；`finalJiXiong`：比和→次吉、体生用→小凶、用生体→大吉、体克用→中吉、用克体→大凶（唯一特例：体水用土→中凶）；
  - 五行象意 4 段文本（xingti/xinqing/buwei/zhiye）按五行静态查表。
- **验证**：登录态双基准（2027-01-02 08:30 / 2026-06-15 12:00）47/47 0 差异；12 个随机日期 × 2 组参数 1128 项 0 差异；25 体用五行组合 + 5 季月令 × 12 地支旺衰全枚举 0 差异。
