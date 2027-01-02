# 天罡掌 —— 原版反编译归档

> 📌 状态：✅ 完整 — 盘算法已全字段破解（14/14 样本回归全中），86 门诗诀 100% 入表，完全离线


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## ✅ 盘算法破解（2027-01-02 收口）

由 `pan` 字段 14 样本全字段回归破解，14/14 全中（覆盖 10 个月份 × 6 种时辰，含闰月）。核心公式链：

```
月韵起宫: 正九丑、二八子、三七亥、四六戌、五酉、十腊寅、冬卯（闰月随本月）
dayDz  = (月韵[月] + 农历日 − 1) mod 12          # 日宫（pan.dayDz，非日柱地支）
gangDz = (dayDz + 时支 − 1) mod 12               # 天罡落宫
offset = gangDz − 辰本宫                          # 十将落宫 = 本宫 + offset
typeKey: 天罡落宫孟支→meng、仲支→ji、季支→zhong    # app 命名与传统错位
发用将:  meng→登明、ji→大吉、zhong→神后；临宫 = 本宫 + offset
hourGongDz = gangDz + 1                          # 占时宫
```

- 详见 `10_静态表_盘算法与验证.json`（含空亡 kongHits、宫格标记 isKeyJiang/isFaYongZhen/marks 全规则、诗诀取用）。
- 关键发现：`pan.dayDz` 不是日柱地支，而是「月韵宫顺数至农历日」的**日宫**；辰/巳宫格将名为空因十将缺太冲(卯)、功曹(寅)。
- 本轮仅耗约 15 次请求（此前历史 4 + 本轮 11）。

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


## 离线引擎（2027-01-02 收口）

`天罡掌引擎_参考实现.py`：全离线复刻 /tiangangzhang/index，输出与 data[0] 同构
（date/time/pan 全字段/askId/poemView/zongGuaCur/zongKey/poemGroups/monthRhyme/poemCatalog）。

- 验证：6 组排盘样本（基准/换日期/3 型补抓/盲测集）+ 15 组全字段盲测
  （含 23:xx 深夜、闰月、跨公历年）0 差异（诗门_tg*.json 为占问形态样本，
  属诗诀目录核对，不参与排盘回归）；
- 本轮新拟合规则：
  - **Zhen（阵）规则**：dengMingZhen/shenHouZhen/daJiZhen = 该将是否为当前
    typeKey 的发用将（meng→登明、ji→大吉、zhong→神后），与落宫位置无关；
  - **23 时口径**：日柱/日空亡/农历日全部按公历自然日（不跨日），唯时柱干支
    按跨日后日干五鼠遁（起点=(日干%5)×2，逐支顺推）；dayChange 恒 0；
  - 年柱显示=农历年干支（非立春界，2026-02-14 真值核实）；
  - 服务端口径怪癖：闰月名输出双「闰」前缀（闰闰六月）；
  - gua（本局将卦）三型对象为服务器真值提取（meng/ji/zhong）。
