# 清华简筮法 —— 原版反编译归档

> 📌 状态：✅ **完整**（离线引擎已落地：`清华简筮法离线引擎.py`，见 `规则解析与验证.md`）
>
> 关键结论：服务端**每次请求均随机起卦**（非确定性排盘）；全部确定性衍生规则已 100% 还原（卦名/辰爻/日卦/辰卦/吉凶/肴象），28 条格局全部精确：22 条公式 + 5 条按四卦组合（8⁴=4096，仅依赖四卦名）全量真值表，4096/4096 + 2400 随机盘 0 差异。


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/qinghuajian/qhj` | `e2f8` | 输入 |
| `pages_tuiYan/qinghuajian/qhjRes` | `1574` | 结果 |

- 归档模块共 **44** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-c1c158e0、880b5f02` 提取）；`91_补充样式.css` 为该卡专属 class 规则（312 条）；`static/` 原版图片资源 6 个文件。

## 排盘接口

```
GET /qinghuajian/index2?date=&time=&type=&liFaType=（+手动起卦 a/b/c/d）   —— 优先
GET /qinghuajian/index?（同上参数）                                            —— 回退
GET /index/index?panType=qinghuajian&token=
```

`liFaType` 为起卦方式；手动起卦时追加 `a`、`b`、`c`、`d`（A/B/C/D 四卦的上下爻值）。

## 返回字段与盘面内容

- 返回：`trigrams`（经卦）、`baZiInfo`（四柱）、`yaoXiang`（爻象）、`patterns`（卦象组合）、`calendarType`；输入页另内嵌大量象辞文本（"为飞鸟、为肿胀、为鱼…"）。

## 界面结构（视图 render + 样式）

输入页为 A/B/C/D 手动起卦矩阵（每卦可点选上下爻）；结果页展示经卦图、爻象列表与 `patterns` 释义，含 `trigram`/`yao` 专属 class。

## 离线可行性

**中等偏高**：象辞文本已部分内嵌于前端（可先离线这部分），卦象组合与四柱相关部分可抓表。

## 移植提示

注意接口有 index2/index 双版本，抓表前先确认目标版本返回结构一致。

## 引擎自包含说明（2027-01-02 复检）

- 早期版本的 `_calendar()` 依赖同仓 `00_公共/四柱排盘引擎.py`（仓库中不存在），实际回退到 235 KB 的样本日期表 + 默认四柱，导致非样本日期（如 2027-01-02）历法字段偏移一天。
- 现已将 1900–2100 农历编码、十二节精确时刻（zlib+base64 压缩表）与四柱推演并入引擎本体，删除样本回退表；`baZiInfo`/`lunarDate`/`lunarToNum`/`monthBranch`/`dayGan`/`dayZhi`/`dayInterval` 与服务器逐字段一致（双基准点 79/79 全中）。
