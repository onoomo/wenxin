# 问心处 · FortuneStall (Android)

夜市尽头的一张算卦小摊 —— 自托管占卜 App 的 Android 原生版。**小六壬 / 六爻 / 塔罗**三味齐备，纯黑简约界面，卦面即印章。

> 界面与玩法参考 [wave2234/fortune-stall](https://github.com/wave2234/fortune-stall)，占卜内核移植自 [wave2234/divination-skills](https://github.com/wave2234/divination-skills)（MIT）。

## 技术栈（指定版本）

| 组件 | 版本 |
|---|---|
| Kotlin | 2.4.20 |
| Compose Compiler | 2.4.20（`org.jetbrains.kotlin.plugin.compose`） |
| Android Gradle Plugin | 9.5.0 |
| Gradle | 9.9.1 |
| Compose BOM | 2026.06.01 |
| minSdk / targetSdk / compileSdk | 24 / 37 / 37 |

全部依赖通过 `gradle/libs.versions.toml`（version catalog）集中管理。

## 核心特性

### 全屏沉浸 + 挖孔屏适配（API 24–37）
- 隐藏状态栏与导航栏，`WindowCompat` + `WindowInsetsControllerCompat` 实现 edge-to-edge
- 手势导航下从边缘滑动可临时唤出系统栏（`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`）
- **API 27+**：主题 `windowLayoutInDisplayCutoutMode=shortEdges`，内容延伸到刘海/挖孔短边区域
- **API 29+**：关闭 `enforceStatusBar/NavigationBarContrast`，避免系统叠加灰遮罩
- 分版本资源：`values/`（24–26）、`values-v27/`、`values-v29/`

### 三法起卦（卦面即印章）
所有随机只在本地引擎发生，落定即锁，写入 SQLite 卦账；UI 只呈现结果与动画。

- **小六壬**：按时 / 农历 / 报数 / 掷骰（三宫掐指，含体用、旺衰、十二长生、活六神、地支择法、六亲、转太极）
- **六爻**：按时 / 报数 / 摇铜钱（八宫六十四卦自动生成，纳甲纳支、世应、六亲六神、旬空月破、伏神、动变关系）
- **牌卡占卜（塔罗 / 雷诺曼）**：一页切换两套牌系。
  - 塔罗：单牌 / 三牌 / 凯尔特十字 / 自定张数 / 自报牌名（RWS 78 张，正逆位、元素分布与互动）
  - 雷诺曼：单牌 / 三牌 / 九宫 / 大桌等牌阵，随机抽牌 / 逐张点抽 / 手录牌号，含两牌组合与布局证据
- **飞宫小奇门**：移植自授权公开的「易学工具 2.0.0」APK。公历/农历起课、四柱旬空、按时支取 12 张九宫盘图、全屏预览，并保留乾白时灵数字起宫与流年飞宫古法。反编译资料与 JS 参考引擎见 `静态/飞宫小奇门_已完成/`
- **归藏易（九宫归藏易）**：9 位数字起九宫，字诀/旺衰/吉凶/断语 90 宫全量离线内置（无需联网），配四柱旬空纳音与 12 年流年翻页；数据取自「易学工具 2.0.1」官方试用接口，分析文档与数据表见 `静态/归藏易_已完成/` 及 `assets/guizangyi/`
- **鬼谷神算掌**：命宫/十二宫按 `S=农历月+农历日+时支` 线性模 12 排布（男顺行、女逆行），配立春/十二节精确时刻四柱、旬空与 1900–2100 农历离线换算；核心公式 62/62 命中，参考实现与验证见 `静态/鬼谷神算掌_已完成/`
- 农历/干支换算为自实现算法（`LunarCalendar`），已与 cnlunar 交叉校验

### 界面
- 深空星幕：Canvas 绘制双层漂移星尘 + 闪烁 + 偶发流星
- 问心处首页、三大摊位、卦账、心法（技能包资料）四个页面
- 仪式动画：骰子摇动落定、方孔铜钱逐爻显现（铸「元亨利貞」）、塔罗 3D 翻牌 + 逆位倒转
- 结果卡片：印章落款、卦面全文折叠、一键复制卦面给 AI 断

### 资料内嵌
`assets/skills/` 内置三套技能包的 `SKILL.md`、`references/` 与 `scripts/` 原文，App 内「心法」页可直接查阅。

## 静态逆向归档（2027-01-02 收口）

`静态/` 收录「易学工具 2.0.0 / 2.0.1」（作者授权反编译）全部 23 张卡片：**22 张 ✅ 完整**（静态表或离线引擎已落地并回归验证），**1 张 🔶 部分**（乾坤四象占：六神旋转 451/451、推演链 96/80 表已破，起卦层完整索引式未落定）。

- 第一档 5 张：[`静态/README_第一档.md`](静态/README_第一档.md)（时刻天机、响马卦、卡牌小六壬、灵棋经、焦氏易林）
- 第二档 18 张：[`静态/README_第二档.md`](静态/README_第二档.md)（含完整度总表、抓表清单、逐卡结论）
- 已落地离线引擎：`鬼谷双盘八门_已完成/`、`鬼谷神算掌_已完成/`、`清华简筮法_已完成/`、`一掌经_已完成/`（神易数同引擎）、`范围数_已完成/`、`气孕数_已完成/`、`天罡掌_已完成/`、`宿曜道_已完成/`

命名约定：完成收口的卡片目录带 `_已完成` 后缀，唯一未加后缀的是 `静态/乾坤四象占/`（🔶 部分）。

## 构建

```bash
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

需要 Android SDK Platform 37.0 + Build Tools 37.0.0，JDK 17+。

## 目录结构

```
app/src/main/
├── java/com/fortune/stall/
│   ├── MainActivity.kt              # 导航 + 全屏沉浸入口
│   ├── engine/                      # 三套起卦引擎 + 统一门面
│   │   ├── XiaoLiuRen.kt / LiuYao.kt / Tarot.kt / FortuneEngine.kt
│   ├── data/                        # SQLite 卦账 + 技能包资料库
│   ├── util/                        # 农历干支换算 + 全屏工具
│   ├── ui/theme/                    # 深空配色 + 字体 + 主题
│   ├── ui/components/               # 星幕/骰子/铜钱/塔罗牌/结果卡片
│   └── ui/screen/                   # 首页/起卦/卦账/心法
├── res/                             # 主题(分版本)/图标/字符串
├── assets/skills/                   # divination-skills 原文
├── assets/xiaoqimen/                # 飞宫小奇门反编译模块、本地引擎、说明与 24 张盘图
└── assets/guizangyi/                # 归藏易 90 宫全量离线数据表与分析说明
```

## 免责
占卜是文化实践与自省工具，不构成医疗、法律、投资或任何专业建议。请勿据此做重大决策。

## 许可
MIT
