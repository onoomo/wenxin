# 指禽 —— 原版反编译归档

> 📌 状态：✅ 完整 — 日禽公式 + 禄表（450 字段全中）


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/zhiqin/zq` | `d51a` | 输入 |
| `pages_tuiYan/zhiqin/zqRes` | `d5a6` | 结果 |

- 归档模块共 **42** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-f902253c` 提取）；`91_补充样式.css` 为该卡专属 class 规则（43 条）。

## 排盘接口

```
GET /zhiqin/index?year=&month=&day=&hour=&minutes=&type=   —— 排盘主体
GET /index/index?panType=...&token=
```

按「年-月-日-时-分」分解传参，属时刻型起盘。

## 返回字段与盘面内容

- 返回指禽（鸟象）吉凶与断语，字段随日期与时辰变化。

## 界面结构（视图 render + 样式）

结果页为纵向条目列表 + 折叠详情（`collapsible` 系 class），配 `selectedGong` 类似的点击展开交互。

## 离线可行性

**较高**：日期×时辰维度大，建议只抓「象辞字典」（象→吉凶/类属），日期相关由本地历法与规则推导。

## 移植提示

指禽 64 象的象辞字典可公开语料替代服务端。
