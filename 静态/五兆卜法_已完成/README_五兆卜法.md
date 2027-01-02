# 五兆卜法 —— 原版反编译归档

> 📌 状态：✅ 完整 — 六亲矩阵 5×5 + 象转表，与标准公式 25/25 一致


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/5zhao/5z` | `cdec` | 旧版输入 |
| `pages_tuiYan/5zhao/5zNewStyle` | `7817` | 新版输入 |
| `pages_tuiYan/5zhao/5zRes` | `c9e4` | 结果版式一 |
| `pages_tuiYan/5zhao/5zResStyle2` | `c57d` | 结果版式二 |
| `pages_tuiYan/5zhao/5zResStyle3` | `fcd6` | 结果版式三 |
| `pages_tuiYan/5zhao/5zResult` | `5059` | 结果计算页 |

- 归档模块共 **70** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-7cb1472a、630c6921、b0ea43c2` 提取）；`91_补充样式.css` 为该卡专属 class 规则（377 条）；`static/` 原版图片资源 8 个文件。

## 排盘接口

```
GET /5zhao/index?date=&time=&type=&zhao=&huo=&mu=&tu=&jin=&shui=&shiGan6Shen=   —— 排盘主体
GET /index/index?panType=...&token=
```

参数为「五兆」本身（火/土/金/水 + 兆），外加四柱与时干六神，**完全由用户选兆决定，不含流年** → 属可枚举小表。

## 返回字段与盘面内容

- 返回含四柱干支、纳音、神煞（`shensha`）、六神（`shiGan6Shen`）与兆的断语。

## 界面结构（视图 render + 样式）

输入页为「六十四卦/五兆选择盘式」，结果页有三套版式（`5zRes` / `Style2` / `Style3`）：卦象大图居中、干支四柱横向排布、神煞以彩色标签阵列出，五行配色用 `gan`/`zhi`/`huo`/`mu`/`jin`/`shui`/`tu` 系 class。

## 离线可行性

**较易**：五兆（5）× 时辰（12）× 干支（约 60）规模可控，枚举抓表即可；神煞规则公开可本地算。

## 移植提示

推荐下一张实抓对象：参数离散、无日期依赖、字段清晰。
