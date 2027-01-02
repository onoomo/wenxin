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

## 目录结构（每张卡一致）

- `01_壳_xxxx.js` —— `__definePage` 壳模块（含 scoped id 与 normalize 调用）
- `xx_转发_xxxx.js` —— 176/178 字节转发壳（指向真逻辑模块）
- `xx_逻辑_xxxx.js` —— 页面逻辑（data / computed / methods / 请求与字段映射）
- `xx_视图render_xxxx.js` —— render 函数（盘面模板与结构）
- `90_样式_data-v.css` —— 从 `app-view.js` 按 `data-v-<scopedid>` 提取的页面样式
- `91_补充样式.css` —— 该卡专属 class 规则（跨卡词频剔除公共类后抽取）
- `static/` —— 原版图片资源（神易数 `sys`、五兆卜法 `5zhao`、清华简筮法 `qhj`）
- `README_<卡片>.md` —— 路由/壳模块表、接口与参数、返回字段、界面结构、离线结论、移植提示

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
