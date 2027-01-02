# 气孕数 —— 原版反编译归档

> 📌 状态：❌ 仅界面 — 输出随日期连续变化，需重写引擎


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/qiYunShu/qys` | `1caf` | 输入 |
| `pages_tuiYan/qiYunShu/qysRes` | `c857` | 结果 |

- 归档模块共 **26** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-7bfc5a85` 提取）；`91_补充样式.css` 为该卡专属 class 规则（218 条）。

## 排盘接口

```
GET /qiyunshu/index?date=&time=&sex=&type=   —— 排盘主体
GET /index/index?panType=...&token=
```

`basicRequestArgs` 保存请求参数，结果页可按年份翻页（`updateYearTabs(0)`）。

## 返回字段与盘面内容

- 返回：`bazi`（四柱）、`gender`、`nayin`（纳音）、`yuan`（元运）、`ying`（应运）、`minggong`（命宫对象）、`dayun`（大运数组）、`yearsData`（流年数组）、`solarDate`/`lunarDate`。

## 界面结构（视图 render + 样式）

结果页以年份 Tab 切换（`updateYearTabs`）+ 大运/流年双栏列表，`qys-*` 专属 class 控制配色与栅格。

## 离线可行性

**中等偏高**：`dayun`/`yearsData` 随日期与流年变化，建议只抓固定命宫部分，流年用本地推算。

## 移植提示

大运/流年算法标准，可本地实现；断语文本按元运/应运抓取。
