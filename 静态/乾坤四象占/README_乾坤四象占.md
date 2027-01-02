# 乾坤四象占 —— 原版反编译归档

> 📌 状态：🔶 部分 — 界面齐全；天神旬空表待抓


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/qiankunsixiangzhan/qksxz` | `43f7` | 输入 |
| `pages_tuiYan/qiankunsixiangzhan/qksxzRes` | `681b` | 结果 |

- 归档模块共 **43** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-067a6847` 提取）；`91_补充样式.css` 为该卡专属 class 规则（131 条）。

## 排盘接口

```
GET /qiankunsixiangzhan/index?date=&time=&type=&sex=   —— 排盘主体
GET /index/index?panType=qiankunsixiangzhan&token=
```

输入页含「当前日期时间」校验与「您未获取此排盘部分功能」权限提示。

## 返回字段与盘面内容

- 返回字段：`sixiangResults`（四象结果数组）、`tiandiHexiang`（天地hexiang 上下卦）、`zengyiGua`（增一卦）、`shanggua`/`xiagua`（上卦/下卦）、`tiGua`/`yongGua`（体卦/用卦）、`tiProcess`（体卦生克过程）。

## 界面结构（视图 render + 样式）

结果页以 `selectedGong` 交互：点击某宫展开 `showDetails`，宫位网格 + 详情面板两段式；卦象以符号文字（`topSymbol`/`bottomSymbol`）呈现。

## 离线可行性

**中等偏高**：卦象组合有限（上下卦 8×8 + 增一卦 64），断语文本按组合枚举可抓；日期只影响四柱部分。

## 移植提示

卦象规则（天地否泰、增一卦、六十四卦）公开可重写，断语按卦对抓取。
