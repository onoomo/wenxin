# 易学工具 2.0.0 ——「飞宫小奇门」反编译解析

> 依据 APK 内 `assets/AUTHORIZ.txt` 授权声明：「允许任意反编译、修改、二次分发」。
> 包名 `uni.app.UNIF316A0E`，应用 ID `__UNI__F316A0E`，版本 2.0.0。

## 结论

**能完整解析出来。**「小奇门」在应用内全称 **飞宫小奇门**，其逻辑、数据表、页面模板、样式以及全部盘图都已从 APK 中还原并导出到本目录。

关键结论：**小奇门没有任何登录/购买遮罩**。它的结果页与输入页代码中不含 `existBuy`、`blur-content`、`tgz-auth-bar`、`showDevPermissionPopup` 等权限控制字段（这些遮罩只出现在其他排盘页，如天罡掌、太公奇门、神易数等）。因此不需要做任何去遮罩修改即可完整使用。

## 模块地图

uni-app（DCloud）以 webpack 打包为 `app-service.js`（逻辑）与 `app-view.js`（视图/样式），本目录已按模块 ID 拆出：

| 文件 | 模块 ID | 作用 |
|---|---|---|
| `01_起卦输入页_4433_入口.js` | `4433` | 页面 `pages_tuiYan/xqdate/xqdate` 入口 |
| `02_起卦输入页_8e61_逻辑.js` | `8e61` | 公历/农历、日期、时辰选择器与跳转 |
| `03_起卦输入页_c227_渲染与样式.js` | `c227` | 输入页 wxml 渲染函数 + CSS |
| `04_结果页_46d5_入口.js` | `46d5` | 页面 `pages_tuiYan/xq/xq` 入口 |
| `05_结果页_df6b_完整逻辑.js` | `df6b` | **核心**：日期换算、四柱、旬空、选盘、起宫算法 |
| `06_结果页_9fd0_渲染与样式.js` | `9fd0` | 结果页渲染函数 + CSS |
| `07_结果页样式_3ffd_css.js` | `3ffd` | 结果页 scoped CSS（`data-v-e56f87d8`） |
| `08_共享数据表与权限_9fcf.js` | `9fcf` | 全局 mixin：`SYnum`/`cznum`/`LSYnum`/`tgsslist`/`dzsslist` 等数据表 |
| `09_内嵌农历八字库_1ff9.js` | `1ff9` | 内嵌 `lunar-javascript`（Solar/Lunar/EightChar 等，约 290 KB） |
| `static/xq/` | — | 24 张静态盘图：`1.png`–`12.png`（现用）、`0.jpg`–`11.jpg`（旧版） |

## 运行流程与算法

### 1. 起卦输入页 `pages_tuiYan/xqdate/xqdate`

三个 picker：
- `dataSelect = ["公历", "农历"]` → `dataType`
- 日期 → `date`（默认当天 `YYYY-MM-DD`）
- `tzArrTime = ["23点","0点","1点",…,"22点"]`，`tzArrTimeNumber = ["23","00","01",…,"22"]` → `tzArrIndex`

点击推演执行：

```js
uni.navigateTo({
  url: "/pages_tuiYan/xq/xq?type=" + this.dataType
     + "&date=" + this.date
     + "&time=" + this.tzArrTimeNumber[this.tzArrIndex]
})
```

同时首页还有入口 `/pages_tuiYan/index/index` 中的统一推演函数，向小奇门传 `type`（公历 `"0"` / 农历 `"1"`）、`date`、`time`、`Pyear`（起卦年公元年）。

### 2. 结果页 `pages_tuiYan/xq/xq` 的 `onLoad(t)`

1. **时间归一化**：`time` 若不含 `:` 则拼成 `time + ":18:00"`，再与 `date` 拼成 `new Date("YYYY-MM-DD HH:18:00")`。即「19点」→ `19:18:00`，固定分钟 18 用于稳定落入对应时辰。
2. **农历/八字换算**（内嵌 `lunar-javascript`）：
   - `type === "0"`（公历）：`Lunar.fromDate(date)` 与 `Solar.fromDate(date)`
   - 否则（农历）：`Lunar.fromYmdHms(...)` 与 `Solar.fromYmdHms(...)`（用同一组数字构造，属原程序既定行为）
   - 由 `Lunar.getEightChar()` 得四柱 `year/month/day/hour`，并取 `getYearWuXing()` 等五行、生肖 `getYearShengXiao()`、十神 `getYearShiShenGan()` 等、星期 `Solar.getWeekInChinese()`。
   - 年命干支：`"甲乙丙丁戊己庚辛壬癸"[(Pyear-4)%10] + "子丑寅卯辰巳午未申酉戌亥"[(Pyear-4)%12]`
3. **旬空**：`xunkong("day", 日柱)`、`xunkong("year", 年柱)`，用 6 组「日/年支对 → 10 个旬首干支」映射表反查得 `"戌亥空"` / `"申酉空"` / … / `"子丑空"`。
4. **飞宫盘选图（核心）**：

```js
var p = "子丑寅卯辰巳午未申酉戌亥".indexOf(this.hour[1]); // 八字时柱地支
this.setData({ pic: "/static/pages/xq/" + (1 * p + 1) + ".png" });
```

  即 **子→1.png、丑→2.png、…、亥→12.png**。九宫盘（八门/八神/建除/天干/九星等排布）并非 JS 实时计算，而是 12 张预渲染 PNG，点击图片 `previewPic` 可全屏预览（`previewVisible` 遮罩）。
5. **网络请求**：仅 `GET /index/index?panType=xiaoqimen&token=...`，用于访问计数/统计，**不返回排盘结果**；全部排盘在本地完成。

### 3. 组件内的数字起宫遗留逻辑

`df6b` 还保留了一套完整本地算法（`baixiao`、`liuyeargzFun`、`findMatch`、`qianss/baiss/shiss/lingss` 等），依赖 `9fcf` 中的 `SYnum`（九宫数字表）、`cznum`、`LSYnum`（大安/留连/速喜/赤口/小吉/空亡数字表）、`tgsslist`/`dzsslist`（十神表）：

- `baixiao`：取年、月、日、时四柱及月柱干支，映射到 `SYnum`/`cznum` 的数字求和 → 得 `mgNum`（4 位或 3 位数字串）→ 逐位查 `LSYnum` 得「乾 / 白 / 时 / 灵」四宫 → 按 `tgsslist`/`dzsslist` 推四柱十神 → `findMatch(月支, 五行属性)` 判「旺、相、休、囚、死」。
- `liuyeargzFun`：`流年干支 = 天干[(year-4)%10] + 地支[(year-4)%12]`，以 `mgNum + SYnum[流年干支]` 起四宫。

当前结果页模板（`9fd0`）只渲染日期栏、四柱旬空栏和盘图，未渲染这些字段，属于历史版本保留逻辑，但代码和数据表均可完整还原。

## 复现要点

本目录 `xiaqimen_reconstruct.js` / `本地引擎.js` 给出与 `df6b` 等价的精简 JS 复现（输入公历/农历日期 + 时辰，输出四柱、旬空、对应盘图路径）。完整农历/八字换算可直接引用 `09_内嵌农历八字库_1ff9.js`（即 `lunar-javascript` 的 `Solar`/`Lunar`/`EightChar`）。

## 移植到「问心处 · FortuneStall」(wenxin) 的对应关系

| APK 原件 | wenxin 移植件 |
|---|---|
| `df6b`（onLoad / xunkong / baixiao / liuyeargzFun / findMatch） | `app/src/main/java/com/fortune/stall/engine/xiaoqimen/FeiGongXiaoQiMen.kt` |
| `9fcf`（SYnum / cznum / LSYnum） | 同上内置数据表 |
| `1ff9`（lunar-javascript） | `util/LunarCalendar.kt` + `util/SolarTerm.kt` + `engine/jishiyu/BaziChart.kt` |
| `static/pages/xq/1.png`–`12.png` | `res/drawable-nodpi/xq_1.png`–`xq_12.png` |
| `pages_tuiYan/xqdate/xqdate` + `pages_tuiYan/xq/xq` | `ui/screen/XiaoQiMenScreen.kt`（首页「飞宫小奇门」入口） |

移植时的三处修正与对齐：
1. **晚子时换日柱**：原库 `EightChar` 默认 `sect=2`，23 点后日柱取次日；Kotlin 引擎在 `BaziChart.fourPillars` 基础上补该规则。
2. **阴历输入**：原程序 `type="1"` 把农历年月日数字直接传给 `Solar.fromYmdHms`，相当于把农历当公历；wenxin 先经 `LunarCalendar.lunarToSolar` 正确换算到公历再排盘。
3. **旬空原表笔误**：原「申酉」组第 9 项写作「壬戊」（应为「壬午」），wenxin 按甲子旬序反查，避免个别日柱落空。

可见结果页与原版一致：公历、农历、五行、四柱（含年/日旬空）与按八字时支地支选取的九宫盘图（点击全屏预览）；另提供可折叠的「数字起宫（乾·白·时·灵）」与流年起宫，供查看原 APK 保留的完整古法算法。

## 可运行样例（2027-01-02 补齐）

- **脚本**：`运行示例_生成样例.js`（`node 运行示例_生成样例.js > samples/01_基准样例.json`）
- **依赖**：`本地引擎.js` + 完整 1ff9 农历库（借用 `../时刻天机_已完成/04_逻辑_1ff9.js`；本目录 `09_内嵌农历八字库_1ff9.js` 是残缺 chunk 不能独立 eval）。
- **样例**：`samples/01_基准样例.json` 含 3 组输入（2027-01-02 08、2026-06-15 12、2027-03-05 19）的 `xiaoqimenOnLoad` 输出（四柱 / 五行 / 生肖 / 十神 / 旬空 / 盘图）。页面实际展示只用这些字段；`baixiao`/`liuyeargzFun` 为未渲染的历史遗留逻辑。
