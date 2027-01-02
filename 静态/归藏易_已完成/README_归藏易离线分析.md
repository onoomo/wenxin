# 归藏易离线分析与还原

结论：**已完成全离线还原**。v2.0.0 版本本身不含断语表，但 v2.0.1 上线官方「7 天免费试用」，通过合法试用权限以 **14 次小流量请求** 取回服务端 `/guizangyi/index` 全量 90 宫响应，形成完整离线表并内置进 App（`engine/guizangyi/`）。

## 1. APK 内的归藏易入口

| 页面 | 路由 | webpack 模块 | 作用 |
|---|---|---|---|
| 起课输入 | `pages_tuiYan/jiugongguizangyi/gzy` | `fb6e` | 三个 tab：归藏九宫易（9 位随机数 + 日期时间）、归藏八宅（门/主/灶方位）、归藏穿八字 |
| 九宫结果 | `pages_tuiYan/jiugongguizangyi/gzyRes` | `b771` | 联网取盘并渲染九宫、四柱、12 年窗口 |
| 八宅结果 | `pages_tuiYan/jiugongguizangyi/gzyZhaiRes` | `9d2a` | 仅接收 `men/zhu/zao` 参数，无任何排盘计算，是空壳 |

输入页 `calculate()` 只做跳转：`gzyRes?mainText=&num=<9位数字>&date=&time=`；`range()` 生成 9 个 `0-9` 随机数。

## 2. 服务端数据规律

结果页 `b771.tuiYan()` 调用：

```
GET https://etoolsapi.adniss.cn/guizangyi/index
    ?num9=<9位数字>&date=YYYY-MM-DD&time=HH:mm&type=0&pageDown=<前后12年偏移>
```

九宫数字公式：`num = 宫序(1..9) × 10 + num9 第 i 位`，范围 10..99 共 90 个。
例如 `num9=374829516` → `13, 27, 34, 48, 52, 69, 75, 81, 96`。

以 `num9 = ddddddddd`（d=0..9）共 10 次请求即可覆盖全部 90 个 `num`；另加 4 组随机 `num9` + 不同日期 + `pageDown=1` 交叉验证，确认：

- 九宫 `text / wangShuai / palace / zhi / luck / symbol / orgName / details` **只依赖 `num`**，与日期、时辰、月令无关；
- `details` 与 `luck` 由字诀唯一决定；空亡宫（个位 0）无吉凶，`num=50`（中宫）无卦符；
- 日期只决定四柱、旬空、纳音与 12 年流年窗口：窗口首项年份 = 起课公历年 + `pageDown × 12`，首项地支取**起课时刻的农历年太岁地支**（`basePair.zhi`），此后逐年顺推；故 2027-01-02（农历丙午年）首项为「午 2027」，而不是按公历 2027 丁未年配「未」。

## 3. 版本与权限差异

| 项目 | 2.0.0（授权去遮罩版） | 2.0.1（官方更新版） |
|---|---|---|
| `AUTHORIZ.txt` 作者反编译授权 | 有 | 无 |
| 归藏易内置样例断语 | 9 条 | 9 条（完全一致） |
| 试用机制 | 无 | `/applet/startPanTrial` + `panTrials`，7 天全课试用 |
| 归藏易权限 key | — | `9gongguizang` |
| 服务端 `/guizangyi/index` | 按 token 权限返回 `"X"` 或真实数据 | 相同 |

2.0.0 的 `getEnablePan()` 硬编码 `["all"]` 只是本地去遮罩，服务端仍按账号 `enablePan` 鉴权；2.0.1 提供合法试用开通途径后，即可正常获取真实数据。

## 4. wenxin 中的落点

| 文件 | 内容 |
|---|---|
| `app/src/main/java/com/fortune/stall/engine/guizangyi/GzyTable.kt` | 90 宫全量离线表（字诀、旺衰、宫位、地支、吉凶、卦符、本宫字、两条断语） |
| `app/src/main/java/com/fortune/stall/engine/guizangyi/GuiZangYi.kt` | 九宫起数、四柱/旬空/纳音、12 年流年窗口（全离线） |
| `app/src/main/java/com/fortune/stall/ui/screen/GuiZangYiScreen.kt` | 洛书九宫盘、点宫看断语、四柱卡、流年翻页、复制/存卦账/问 AI |
| `HOME_TILES` / `MainActivity` | 首页「归藏易」磁贴与 `Route.GUIZANGYI` |
| `app/src/main/assets/guizangyi/` | 随 APK 附带的全量 JSON 表与说明 |

## 5. 归档文件

- `01_输入页_fb6e.js`、`02_九宫结果页_b771.js`、`03_八宅结果页_9d2a.js`、`04_结果页视图配置_8797.js`
- `服务端样本_538672008.json`（未授权时的占位响应样本）
- `gzy_table90.json`（90 宫全量离线数据表，10 次小流量请求采集 + 4 组样本交叉验证 100% 一致）
- `samples/`（采集的 14 组原始响应，供复核）

## 6. 登录鉴权复测（2027-01-02）

- **接口必须带 `date/time/type`**：只传 `num9`（或只补 `pageDown`）会返回 `500 Internal Server Error`，表现为「服务端故障」；补全 `date=YYYY-MM-DD`、`time=HH:mm`、`type=0` 后稳定 200。这解释了早前直接探测被判为 500 的原因，算法本身未变。
- 登录态（`/applet/softLogin` 取 token）下带全参请求返回 171 个真实字段、无 `X` 占位。
- 同一 `num9=538672008` 下与 `samples/01_交叉验证_538672008_20260102.json` 逐字段比对：**卦/宫位类字段 0 差异**；仅 `baZiInfo.time.*`（时柱干支/纳音/旬空）不同——服务器时柱按请求时刻所在时辰重算，样本为另一时辰抓取。
- `gzy_table90.json` 九宫表按 `num=宫序×10+num9位` 复算与实时 4 组 `num9` 全部一致。


## 离线引擎（2027-01-02 收口）

`归藏易引擎_参考实现.py`：全离线复刻 /guizangyi/index，输出与 data 同构
（one..nine 查 90 宫表 + baZiInfo + branchYearWindow）。

- 验证：4 组存量交叉验证样本（除时柱重建噪声外 0 差异）+ 12 组全字段盲测
  （num9 离散、pageDown 0/±1、闰月、空亡宫、0 开头 num9）0 差异；
- 本轮新拟合规则：
  - branchYearWindow：window12[i] = {zhi: 太岁支+i, num: 起课公历年 + pageDown×12 + i}；
    太岁支 = 起课农历年支；**basePair 恒为 {太岁支, 起课年}，不随 pageDown 平移**
    （pageDown=0/1/−1 真值核实）；page=pageDown；
  - lunarToNum 服务端格式怪癖：**闰月在月份前多一个 '-'**
    （2025 闰六月廿一 → `2025--6-21`），非闰月为 `YYYY-M-D`；
  - num=50（中宫空亡）表项无 symbol 键，palace=' '、zhi=[]。
