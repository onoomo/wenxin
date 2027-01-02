# 灵棋经 —— 原版反编译归档

> 📌 状态：🔶 部分 — 界面资料齐全；125 卦断语表未抓


来源：易学工具 2.0.1（DCloud/uni-app，`__UNI__F316A0E`），作者授权反编译（见原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳 | 逻辑 | 视图 render | scoped id |
|---|---|---|---|---|---|
| 输入（掷棋） | `pages_tuiYan/lingqijing/lqj` | `c74f` | `aef3` | `1b9d` | `5a08fddc` |
| 结果 | `pages_tuiYan/lingqijing/lqjRes` | `dc19` | `e84e` | `e38c` | `65ccbdcc` |

- 辅助：`45b4`（QueueToast 组件）、`d808`（FloatHomeButton）、`9fc1`（regenerator runtime）、样式见 `90_样式_data-v.css`。

## 接口依赖（修正：非纯前端）

- 掷棋/手动点数**本地完成**；卦辞来自服务端查表：
  `GET /lingqijing?shang=<0..4>&zhong=<0..4>&xia=<0..4>`
- 另调 `GET /index/index`（panType=lingqijing 权限检查）。

## 排盘逻辑概要

- 上/中/下三爻，两种模式：
  - `throw`（掷棋）：每爻 4 枚棋子随机落子，落子数为爻数（0–4）。
  - `manual`（手动）：直接选 0–4。
- 服务端返回：`code`（卦序号）、`title`（卦名）、`gua`（卦象）、`xiang`（象辞）+ 六段断语文本：**象曰 / 言曰 / 合曰 / 谶曰 / 流曰 / 释曰**（`sections` 计算属性）。
- 5³ = **125 种组合**，正好对应灵棋经 125 卦 → 输出空间有限，**可用归藏易同款小流量方式抓全表**（或先抓数个样本确认字段再定枚举次数）。

## 移植提示

第 2 档：掷棋引擎改 Kotlin + 125 卦表离线内置；掷棋动画与四棋九点阵 render 逻辑在 `aef3`/`1b9d`。
