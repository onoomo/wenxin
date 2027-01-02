# 鬼谷神算掌 —— 原版反编译归档

> 📌 状态：❌ 仅界面 — 输出随日期连续变化，需重写引擎


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/guiGuShenSuanZhang/guiGuShenSuanZhang` | `eb6d` | 输入 |
| `pages_tuiYan/guiGuShenSuanZhang/guiGuShenSuanZhangResult/guiGuShenSuanZhangResult` | `4a0b` | 结果 |

- 归档模块共 **28** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（该页为全局样式，无 scoped id）；`91_补充样式.css` 为该卡专属 class 规则（107 条）。

## 排盘接口

```
GET /yinyangxiaoxi/index?date=&time=&sex=&type=   —— 排盘主体（阴阳消长）
GET /index/index?panType=guigushensuanzhang&token=
```

`sex`（性别）与 `type`（盘式）参与排盘；日期参与则输出含流年，需按需拆分「随日期」与「固定」两部分。

## 返回字段与盘面内容

- 返回含命盘式排布（十二宫/干支/五行）与对应断语文本；未授权时断语被替换为 `X`。

## 界面结构（视图 render + 样式）

结果页为竖排命盘：顶部标题栏 + 主体表格分栏（宫位/干支/神煞/断语），配套 markdown 风格文本渲染（`markdown-h1`~`markdown-bold` 等 class）。

## 离线可行性

**中等偏高**：`date+time+sex+type` 维度较大，建议只抓「随日期无关」的盘面骨架与固定断语，日期相关部分用本地万年历替代。

## 移植提示

先 1 次请求确认 `data` 结构与哪些字段随日期变化，再决定抓表范围。
