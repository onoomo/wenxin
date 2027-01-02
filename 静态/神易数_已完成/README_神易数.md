# 神易数 —— 原版反编译归档

> 📌 状态：✅ 完整（引擎已破解）— center=ΣSYnum%1000 → 卦阵 P[center%9]；元用忌=center 三位数字；旺衰/长生/神煞查表；参考实现 `一掌经引擎_参考实现.py`（227/227 回归全中）


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/date/date` | `6488` | 报数/时刻输入 |
| `pages_tuiYan/shenyishu/sysStyle1` | `1fa9` | 样式选择 |
| `pages_tuiYan/sys/sys` | `82cc` | 结果 |
| `pages_tuiYan/result/result` | `9137` | 通用结果页（与一掌经共用） |

- 归档模块共 **91** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-995833fe` 提取）；`91_补充样式.css` 为该卡专属 class 规则（1408 条）；`static/` 原版图片资源 2 个文件。

## 排盘接口

```
GET /shenyishu/index?date=&time=&type=&year=   —— 排盘主体
GET /index/index?panType=shenyishu&token=         —— 权限校验
GET /applet/getEnablePan                          —— 权限清单
GET /applet/savePan / getPanResultByPanSavedId    —— 卦账存取
```

一掌经与冲天妙数共用同一 `/shenyishu/index` 服务端排盘，靠 `type` 区分。

## 返回字段与盘面内容

- 结果页字段来自服务端 `data`：`shishu`（属数）、`yunshi`、`gong`、`shi`/`ze`（世/应）、四柱与纳音等；未授权时相关字段被替换为 `X`（`existBuy` 遮罩）。

## 界面结构（视图 render + 样式）

输入页为「报数 + 日期时间 + 样式选择」，结果页用 `sysr` 系 class 排布：卦象大图居中、报数/应期/归属行分列，四柱与旬空以横向卡片展示。样式以 `tn-*` 通用工具类为主，结果页主体沿用 `result/result` 通用版式。

## 离线可行性

**中等**：报数→属数/世应的推导规则公开可重写；断语文本随服务端返回，需按报数与类型枚举抓表（报数为 1–99、类型有限，规模可控）。

## 移植提示

沿用飞宫小奇门模式：先用本地万年历出四柱旬空，报数起卦算法改写 Kotlin，断语表按 `num × type` 抓取后内置。
