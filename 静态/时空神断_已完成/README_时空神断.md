# 时空神断 —— 原版反编译归档

> 📌 状态：✅ 完整 — num→八卦表 9/9（同数换日期一致）


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/xiaomeihua/xmh` | `b9bd` | 输入 |
| `pages_tuiYan/xiaomeihua/xmhRes` | `a5a9` | 结果 |

- 归档模块共 **44** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-de540982` 提取）；`91_补充样式.css` 为该卡专属 class 规则（54 条）。

## 排盘接口

```
GET /xiaomeihua/index?date=&time=&type=&num=   —— 排盘主体
GET /index/index?panType=...&token=
```

与原版「梅花易数」同名接口。

## 返回字段与盘面内容

- 返回梅花易数式排盘：先天卦数、体用、互卦/变卦与断语。

## 界面结构（视图 render + 样式）

结果页 `xmh-*` 专属 class：卦象区居中、体用五行以彩色标签标注、下方为分段断语列表（`blur`/`collapsible` 折叠交互）。

## 离线可行性

**中等**：报数 + 日期；梅花算法公开可重写，断语按卦对抓。

## 移植提示

体用生克、五行配色与问心处既有五行占风格可复用。
