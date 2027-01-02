# 天罡掌 —— 原版反编译归档

> 📌 状态：🔶 部分 — 诗诀 86 门已入表；盘算法待重写


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/tianGangZhang/tgz` | `b558` | 输入+结果同页 |

- 归档模块共 **30** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-5cead042、b3549d04` 提取）；`91_补充样式.css` 为该卡专属 class 规则（481 条）。

## 排盘接口

```
GET /tiangangzhang/index?date=&time=   —— 排盘主体
GET /index/index?panType=...&token=
```

返回 `pan`（盘）、`monthRhyme`（月韵）、`poemCatalog`（诗目数组）、`poemGroups`（分组）。

## 返回字段与盘面内容

- 返回：掌盘结构 + 诗赋目录（`poemCatalog` 每项含标题与正文）。

## 界面结构（视图 render + 样式）

`tgz-*` 专属 class：掌形手绘盘 + 诗赋卡片列表（可提问 AI，基于 `poemCatalog` 检索）。

## 离线可行性

**中等偏高**：`poemCatalog` 为固定语料（可整包抓），盘面部分随日期变化需本地算法。

## 移植提示

诗赋目录是「一次抓全」的固定文本集合，性价比高。
