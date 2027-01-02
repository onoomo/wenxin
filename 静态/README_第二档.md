# 第二档卡片归档（原版反编译 · 2027-01-02）

来源：易学工具 2.0.1 APK（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

本目录收录**服务端查表出结果、但输出空间有限**的 18 张卡片：页面壳、逻辑、视图 render、scoped 样式、专属样式规则、原版图片资源，全部已解码 `\uXXXX`。

## 归档清单与抓表维度

| 卡片 | 排盘接口 | 关键参数 | 维度规模 | 离线结论 |
|---|---|---|---|---|
| [五兆卜法](README_五兆卜法.md) | `/5zhao/index` | date,time,type,zhao,huo,mu,tu,jin,shui,shiGan6Shen | 五兆×12 时辰×干支 | ✅ **最适合首抓**（无日期依赖） |
| [八神法](README_八神法.md) | `/bashen/index` | date,time,type,jieQi,gan,zhi | 干支 60×节气 24 | ✅ 可枚举 |
| [乾坤四象占](README_乾坤四象占.md) | `/qiankunsixiangzhan/index` | date,time,type,sex | 卦对 64×增一卦 | ✅ 卦象规则可重写 |
| [清华简筮法](README_清华简筮法.md) | `/qinghuajian/index2`（回退 `/index`） | date,time,type,liFaType(+a/b/c/d) | 卦象组合 | ⚠️ 象辞已部分内嵌 |
| [鬼谷神算掌](README_鬼谷神算掌.md) | `/yinyangxiaoxi/index` | date,time,sex,type | 日期×性别×盘式 | ⚠️ 需先探结构 |
| [气孕数](README_气孕数.md) | `/qiyunshu/index` | date,time,sex,type | 大运/流年随日期变 | ⚠️ 抓固定命宫部分 |
| [冲天妙数](README_冲天妙数.md) | `/chongtianmiaoshu/index` + `/shenyishu/index` | date,time,sex,type | 报数×性别 | ⚠️ 同神易数体系 |
| [范围数](README_范围数.md) | `/fanweishu/index` | date,time,type(,dayun) | 报数×范围 | ⚠️ 有限，可抓 |
| [神易数](README_神易数.md) | `/shenyishu/index` | date,time,type,year | 报数×类型 | ⚠️ 与一掌经共用 |
| [一掌经](README_一掌经.md) | `/shenyishu/index` | date,time,type,year | 同神易数 | ⚠️ 共用服务 |
| [小金口](README_小金口.md) | `/xiaojinkou/index` | date,time,type,num | 报数×四柱 | ❌ 需重写引擎 |
| [时空神断](README_时空神断.md) | `/xiaomeihua/index` | date,time,type,num | 报数×日期 | ❌ 梅花算法可重写 |
| [指禽](README_指禽.md) | `/zhiqin/index` | year,month,day,hour,minutes,type | 时刻型 | ❌ 象辞换公开语料 |
| [宿曜道](README_宿曜道.md) | `/suyaodao/index` + `/suyaodao/yueClick` | date,time / 月份 | 宿度历表 | ❌ 需另抓月宿表 |
| [鬼谷双盘八门](README_鬼谷双盘八门.md) | `/guigushuangpanbamen/index` | date,time,type,sex | 整盘随时辰变 | ❌ 重写引擎 |
| [天罡掌](README_天罡掌.md) | `/tiangangzhang/index` | date,time | 盘+诗赋目录 | ❌ 诗赋可整包抓 |
| [戚都翁](README_戚都翁.md) | `/qiduweng/index` + `/applet/bazi` + `/ai` | date,time,type,currentTi,currentYong | — | ✅ **问心处已有离线引擎**，本目录用于界面对照 |
| [金口诀](README_金口诀.md) | `/jinkoujue/index` | date,time,type,sex,yueJiangNum,diFenNum | — | ✅ **问心处已有离线引擎**，本目录用于界面对照 |

> 「首抓优先级」建议：**五兆卜法 → 八神法 → 乾坤四象占**。三者参数离散、不含流年依赖、返回字段清晰；其中五兆卜法还有原版图片资源（`static/5zhao`：卦图、五行图标、背景）可一并复用。
>
> 「无需抓表」：戚都翁、金口诀在问心处已有逐字段验证的本地引擎，本目录价值是原版 render/样式，用于盘面对齐。

## 服务端结果抓取（2027-01-02 · 小流量 60 次请求）

已在试用权限内完成 18 卡服务端结果抓取，样本存于各卡 `samples/` 目录（含 `README_抓取说明.md`）。
策略：每卡 1 次探测结构 → 换日期/换离散参数交叉验证 → 仅对判定为固定表的字段小规模枚举。

### 已全量提取的静态表（可直接离线）

| 卡片 | 表 | 规模 | 验证 |
|---|---|---|---|
| 小金口 | `10_静态表_报数映射.json` | num 1–9 → 地支/阴阳/颜色/五行 | 同数不同日期结果一致 |
| 时空神断 | `10_静态表_报数八卦映射.json` | num 1–9 → 八卦/卦符/性格/地支 | 同数不同日期结果一致 |
| 五兆卜法 | `10_静态表_六亲矩阵与象转.json` | 六亲矩阵 5×5 + 象转干支表 | 25/25 与标准六亲公式一致 |
| 冲天妙数 | `10_静态表_干支分值与总分断语.json` | 干支分值 60 + 总分断语 67 | 60/60 分值零冲突；真实历法可达总分恰 67 档，**81/81 样本复算一致** |
| 八神法 | `10_静态表_主客宫与旺衰葬.json` | 主/客宫 60 时柱 + 旺衰 25 格 + 葬 120 格 + 关系吉凶 25 格 | **612 样本 ×6 字段 = 3672/3672 一致** |
| 指禽 | `10_静态表_二十八宿禽星.json` | 日禽日期 28 循环 + 禄表 + 派生规则 | **450/450 字段一致**（30 样本） |
| 天罡掌 | `10_静态表_八十六门诗诀与十二将.json` | 86 门诗诀 + 12 将总诀 + 将序 + 目录/月韵 | 86/86 门有内容，203 行诗 |

### 本轮定位并纠正的三处误判

| 项 | 原判断 | 纠正后 |
|---|---|---|
| 冲天妙数 | 缺 470/480 极值档 | 真实历法（年月柱 720 种 × 日时柱 720 种）可达总分恰 67 档，最小 500；470/480 **不可达**，表已 67/67 完备 |
| 八神法 | 旺衰、葬需继续补样 | 旺衰 = 宫五行对月支五行的旺相休囚死（25 格）；葬 = 十二长生(日干, 时支)（120 格）；关系吉凶 = 主客五行真值表（25 格），612 样本全中 |
| 指禽 | 日禽 = 日柱序号 mod 28 | 日禽 = (公历日序 + 18) mod 28（按日期循环）；60 天后的同一日柱落点 +4，与 2026-06 / 2027-02 两个庚申样本吻合 |

### 逐卡抓取结论

| 卡片 | 样本 | 结论 |
|---|---|---|
| 五兆卜法 | 6 | ✅ 表+公式可完全离线（zhao.xiangZhuan 等动态字段可本地推算） |
| 小金口 | 12 | ✅ 数表已离线 |
| 时空神断 | 12 | ✅ 数表已离线 |
| 戚都翁 | 2 | ✅ 问心处已有离线引擎，样本供对照 |
| 金口诀 | 2 | ✅ 问心处已有离线引擎，样本供对照 |
| 冲天妙数 | 3 | ✅ 已完全离线（分值 60 + 断语 67；470/480 经真实历法证明不可达） |
| 指禽 | 2 | ✅ 已完全离线（日禽按公历日序 28 循环，非日柱 mod 28；其余字段可推导） |
| 宿曜道 | 2 | ⚠️ 星宿历表需配合 yueClick 另抓 |
| 天罡掌 | 2 | ✅ 诗诀 86 门已入表；盘算法（时罡加将）待重写 |
| 八神法 | 2 | ✅ 已完全离线（主客宫查表 + 旺衰/葬/关系为五行·十二长生公式） |
| 清华简筮法 | 2 | ⚠️ 算法可重写+象辞库（注：`index2` 端点 404，实际用 `/qinghuajian/index`） |
| 乾坤四象占 | 3 | ⚠️ 起卦公式可重写 |
| 神易数 | 2 | ❌ 需重写引擎 |
| 鬼谷神算掌 | 2 | ❌ 需重写引擎 |
| 范围数 | 2 | ❌ 需重写引擎 |
| 气孕数 | 2 | ❌ 需重写引擎 |
| 鬼谷双盘八门 | 2 | ❌ 需重写引擎 |

> 抓取合规：仅 60 次请求覆盖 18 卡；样本为纯响应 JSON，不含账号/token 明文；`baZiInfo` 类日期字段离线化用本地万年历替代。

## 目录结构（每张卡一致）

- `01_壳_xxxx.js` —— `__definePage` 壳模块（含 scoped id 与 normalize 调用）
- `xx_转发_xxxx.js` —— 176/178 字节转发壳（指向真逻辑模块）
- `xx_逻辑_xxxx.js` —— 页面逻辑（data / computed / methods / 请求与字段映射）
- `xx_视图render_xxxx.js` —— render 函数（盘面模板与结构）
- `90_样式_data-v.css` —— 从 `app-view.js` 按 `data-v-<scopedid>` 提取的页面样式
- `91_补充样式.css` —— 该卡专属 class 规则（跨卡词频剔除公共类后抽取）
- `static/` —— 原版图片资源（神易数 `sys`、五兆卜法 `5zhao`、清华简筮法 `qhj`）
- `README_<卡片>.md` —— 路由/壳模块表、接口与参数、返回字段、界面结构、离线结论、移植提示
- `samples/` —— 服务端结果抓取样本（2027-01-02）与 `README_抓取说明.md`
- `10_静态表_*.json` —— 已全量提取的可离线映射表（小金口/时空神断/五兆卜法）

## 共用页面说明

- `pages_tuiYan/result/result`（壳 `9137`）为**通用结果页**，被神易数、一掌经、冲天妙数、范围数、戚都翁共用；其模块与样式归档在 `神易数/` 目录。
- `pages_tuiYan/qiDuWeng/qdw`（壳 `1fa9`）与 `pages_tuiYan/shenyishu/sysStyle1` 同壳，即神易数与戚都翁共用输入页组件。
- 公共运行时依赖：`828b`（uni-app normalize）、`859c`（enablePan 权限同步，含 20 个结果页路径清单）、`0658`（卦账存取）、`45b4`（QueueToast）、`d808`（FloatHomeButton）、`9fc1`（regenerator runtime）。

## 提取方法备注

- 模块边界：`["\']?([0-9a-f]{4})["\']?:function\(t,s,e\)\{` 切分 `app-service.js`，依赖闭包深度 4；
- 路由映射：`__definePage("<route>")` 后第一个 `e("<mid>")` 即壳模块；
- 样式提取：`app-view.js` 中 `i.push([t.i,'…'])` 与 `i.push([t.i,"…"])` 两种格式，按 `data-v-<scopedid>` 过滤；
- 专属样式：以各卡逻辑模块中出现的 class token，按跨卡文档频率剔除公共类后在 app-view.js 全文检索 CSS 规则；
- 全部中文 `\uXXXX` 已解码。
