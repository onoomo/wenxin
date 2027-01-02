# 响马卦 —— 原版反编译归档

> 📌 状态：✅ 完整 — 本地翻牌，无服务端断语，可直接移植


来源：易学工具 2.0.1（DCloud/uni-app，`__UNI__F316A0E`），作者授权反编译（见原包 `AUTHORIZ.txt`）。

## 页面路由与模块

- 路由：`pages_tuiYan/xiangmagua/xmg`
- 壳：`6748`（scoped id `23ab6f50`）
- 页面逻辑：`ac6b`（约 1.7 KB）+ `f419`、`0f5b`（FloatHomeButton 浮动按钮，共享组件）
- 视图 render：`7652`（约 11 KB，含全部盘面模板）、`4af8`、`d1fd`
- 样式：`90_样式_data-v.css`（按 `data-v-23ab6f50` 提取）
- 静态资源：`static/`（`1.webp`–`9.webp` 九张卦图 + `b-bg.png`/`w-bg.png` 黑白背景，共 11 个文件）

## 接口依赖

**仅 `GET /index/index`（panType=xiangmagua 权限检查），无排盘接口 —— 完全离线可行。**

## 排盘逻辑概要（摘自 ac6b）

- 3×6 = 18 张牌卡，全部本地随机翻牌：
  - 伪随机数生成器：`seed = (9301*seed + 49297) % 233280`，`index = seed % 候选数`（时间戳初始化）。
  - 9 张卦图（`/static/pages/xmg/{n}.webp`），每张**最多出现 2 次**（`imageUsageCount` 限额），18 格 = 9 图 × 2。
  - 限额用尽则重置计数重新洗牌。
- 翻牌动画状态机（flipping / flipped），已翻格再点弹重置确认框。

## 移植提示

最简单的一张：18 格翻牌 + 9 图配额随机即可，图片直接复用 `static/` 下 webp。无需任何抓表。
