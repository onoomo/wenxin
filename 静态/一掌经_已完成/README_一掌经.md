# 一掌经 —— 原版反编译归档

> 📌 状态：✅ 完整（引擎已破解）— center=ΣSYnum%1000 → 卦阵 P[center%9]；元用忌=center 三位数字；旺衰/长生/神煞查表；参考实现 `一掌经引擎_参考实现.py`（227/227 回归全中）


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/yiZhangJing/yiZhangJing` | `9d17` | 输入 |
| `pages_tuiYan/yiZhangJing/yiZhangJingResult/yiZhangJingResult` | `9137` | 结果（复用 result/result 通用页） |

- 归档模块共 **66** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-995833fe` 提取）；`91_补充样式.css` 为该卡专属 class 规则（0 条）。

## 排盘接口

```
GET /shenyishu/index?date=&time=&type=&year=   —— 排盘主体（与神易数同一接口）
GET /index/index?panType=shenyishu&token=
```

一掌经结果页直接使用 `pages_tuiYan/result/result`（壳 `9137`），与神易数、冲天妙数、范围数、戚都翁共享。

## 返回字段与盘面内容

- 输入：报数（手指数/心数）与时刻；输出为「一掌经」卦象与断语，由服务端 `data` 给出。

## 界面结构（视图 render + 样式）

输入页为报数盘式（手掌计数示意）；结果页完全使用通用 `result` 版式（大图 + 字段列表 + AI 解读入口）。

## 离线可行性

**中等**：同为 `/shenyishu/index` 服务，若神易数已抓表，此卡可共用同一套数据结构。

## 移植提示

与神易数合并实现，共用引擎与结果页，仅输入方式与标题不同。
