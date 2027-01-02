# 小金口 —— 原版反编译归档

> 📌 状态：✅ 完整 — num→报数表 9/9（同数换日期一致）


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/xiaojinkou/xjk` | `2616` | 输入 |
| `pages_tuiYan/xiaojinkou/xjkRes` | `d96f` | 结果 |

- 归档模块共 **33** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-7d7aa6dc` 提取）；`91_补充样式.css` 为该卡专属 class 规则（36 条）。

## 排盘接口

```
GET /xiaojinkou/index?date=&time=&type=&num=   —— 排盘主体
GET /index/index?panType=...&token=
```

`num` 为报数，`date`/`time` 决定四柱与旬空。

## 返回字段与盘面内容

- 返回小金口四课三传格局：干支、贵神、旺衰与断语。

## 界面结构（视图 render + 样式）

结果页 `xjk-*` 专属 class 排布：四课三传横向对照 + 释义列表，风格紧凑。

## 离线可行性

**中等偏高**：报数 + 四柱维度大；课体规则公开可重写，断语按格局抓取。

## 移植提示

注意与问心处已有金口诀模块区分：原版小金口为服务端版。
