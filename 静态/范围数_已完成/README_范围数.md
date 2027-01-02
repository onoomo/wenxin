# 范围数 —— 原版反编译归档

> 📌 状态：✅ **完整（引擎已破解）** — 《命学范围数》全公式逆向，23 样本 184 项回归全中、神煞表 122 条，见 `逆向破解进展.json`


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/fanweishu/fanweishu` | `e890` | 输入+结果同页 |

- 归档模块共 **62** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-6679bac1、995833fe` 提取）；`91_补充样式.css` 为该卡专属 class 规则（206 条）。

## 排盘接口

```
GET /fanweishu/index?date=&time=&type=（+可选 dayun）   —— 排盘主体
GET /shenyishu/index?date=&time=&type=&year=
GET /index/index?panType=...&token=
```

请求体可带 `dayun`（大运参数）覆盖默认推算。

## 返回字段与盘面内容

- 返回 `data` 为范围数结果：起数、范围区间、应期与断语段落。

## 界面结构（视图 render + 样式）

单页式：顶部日期时间与报数表单，中部结果卡（`errMsg` 错误态、loading 态均已实现），底部 AI 解读。

## 离线可行性

**中等**：报数+范围参数，输出空间有限，可抓表。

## 移植提示

沿用通用结果卡版式，注意错误/加载态与原版保持一致。
