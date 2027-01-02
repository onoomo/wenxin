# 指禽 —— 原版反编译归档

> 📌 状态：✅ 完整 — 日禽公式 + 禄表（450 字段全中）；已统一服务端用字：二十八宿第 20 宿写作「翌」（古字「翼」），静态表与样本完全一致


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/zhiqin/zq` | `d51a` | 输入 |
| `pages_tuiYan/zhiqin/zqRes` | `d5a6` | 结果 |

- 归档模块共 **42** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-f902253c` 提取）；`91_补充样式.css` 为该卡专属 class 规则（43 条）。

## 排盘接口

```
GET /zhiqin/index?year=&month=&day=&hour=&minutes=&type=   —— 排盘主体
GET /index/index?panType=...&token=
```

按「年-月-日-时-分」分解传参，属时刻型起盘。

## 返回字段与盘面内容

- 返回指禽（鸟象）吉凶与断语，字段随日期与时辰变化。

## 界面结构（视图 render + 样式）

结果页为纵向条目列表 + 折叠详情（`collapsible` 系 class），配 `selectedGong` 类似的点击展开交互。

## 离线可行性

**较高**：日期×时辰维度大，建议只抓「象辞字典」（象→吉凶/类属），日期相关由本地历法与规则推导。

## 移植提示

指禽 64 象的象辞字典可公开语料替代服务端。


## 离线引擎（2027-01-02 收口）

`指禽引擎_参考实现.py`：全离线复刻 /zhiqin/index，输出与 data[0] 同构
（baZiInfo 含 week；zhiqinInfo 全字段）。

- 验证：30 样本（含 02 换日期）+ 16 组盲测（含 6 组 23:xx 深夜、2 组农历输入）全字段 0 差异；
- 已拟合规则：riQin=二十八宿[(公历 toordinal+18) mod 28]（箕=0，翼→翌）；
  **23:00 起 riQin 整体 +21（mod 28），时宿表锚点同步偏移**（4 组 23:xx 真值核实）；
  hourXingXiuMap[i]=[(时支+i)支, (riQin+i)宿]；riGanXingXiu=禄支项（戊/己同禄未）；
  riZhiXingXiu=日支项；week=isoweekday（周日=7）；solarDate 恒补零。
- 顺带修复其余引擎（五兆/时空神断/小金口）农历输入 solarDate 补零问题，回归均 0 差异。
