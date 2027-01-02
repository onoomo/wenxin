# 冲天妙数 —— 原版反编译归档

> 📌 状态：✅ 完整 — 干支分值 60/60 + 总分断语 67/67（81/81 复算一致）


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/chongtianmiaoshu/chongtianmiaoshu` | `bdaa` | 输入（内含结果） |

- 归档模块共 **67** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-995833fe` 提取）；`91_补充样式.css` 为该卡专属 class 规则（51 条）。

## 排盘接口

```
GET /chongtianmiaoshu/index?date=&time=&sex=&type=   —— 排盘主体
GET /shenyishu/index?date=&time=&type=&year=            —— 共用服务
GET /index/index?panType=...&token=
```

输入页同页展示结果，`basicRequestArgs` 缓存请求参数供翻页复用。

## 返回字段与盘面内容

- 返回含四柱、纳音、性别对应卦象、运程段落（`dayun`/`yearsData` 类结构）。

## 界面结构（视图 render + 样式）

页面为单页式：输入区在上、结果卡在下，卡片内以 `tn-*` 工具类排布字段行；翻页/换性别即时重查。

## 离线可行性

**中等**：报数/性别/日期三维；固定断语可抓，日期相关用本地推算。

## 移植提示

同神易数体系，注意与 `/shenyishu/index` 复用字段结构。


## 离线引擎（2027-01-02 收口）

`冲天妙数引擎_参考实现.py`：全离线复刻 /chongtianmiaoshu/index，输出与 data[0] 同构
（baZi/baZiArray/scoreDetails/totalScore/closestScore/explanation）。

- 验证：3 存量样例 + 5 组盲测（含 23 时跨日、卯时、子夜）全字段 0 差异；
- 规则：四柱查 60 甲子分值表求和 → totalScore 查 67 档断语表，表外取最近档；
  sex/type 不影响输出；历法块复用（23 时换日、立春精确年柱）。
