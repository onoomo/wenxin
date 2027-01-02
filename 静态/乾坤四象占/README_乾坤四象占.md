# 乾坤四象占 —— 原版反编译归档

> 📌 状态：🔶 **部分** — 六神旋转 451/451、推演链 96/80 表 100% 破解；起卦层已定位为农历月分段 4/2 周期主表，完整索引式未落定

> 🆕 2027-01-02 第七轮（451 逐日 + 72 正交）：六神旋转 451/451、yongProcess/tiProcess 96/80 元素表结构 100% 确认；起卦层定位为「农历月分段 4/2 周期主表」（逐日左移 1 位、偶日下卦 +4），但主表随 (年支序,农历月,日序) 切换且含相位跳变，完整索引式仍需较大流量，见 `逆向破解进展.json`。

> 🆕 2027-01-02 逆向结论（22 样本，详见 `逆向破解进展.json`）：parseResult 语义已破（nian=年支序/yue=农历月/ri=农历日/shi=时支序）；性别不影响排盘；六神盘为八卦环×神环双取窗；行宫过程为后天八卦环支序递进。但上/下卦、体用卦均已证非任何 mod4/8/12 仿射（辛巳 12 时辰呈周期 4、己酉/癸巳/乙卯 6/6 反例否证），需 720+ 请求抓表或按公开筮法体系重写引擎，不符小流量约束。


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/qiankunsixiangzhan/qksxz` | `43f7` | 输入 |
| `pages_tuiYan/qiankunsixiangzhan/qksxzRes` | `681b` | 结果 |

- 归档模块共 **43** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-067a6847` 提取）；`91_补充样式.css` 为该卡专属 class 规则（131 条）。

## 排盘接口

```
GET /qiankunsixiangzhan/index?date=&time=&type=&sex=   —— 排盘主体
GET /index/index?panType=qiankunsixiangzhan&token=
```

输入页含「当前日期时间」校验与「您未获取此排盘部分功能」权限提示。

## 返回字段与盘面内容

- 返回字段：`sixiangResults`（四象结果数组）、`tiandiHexiang`（天地hexiang 上下卦）、`zengyiGua`（增一卦）、`shanggua`/`xiagua`（上卦/下卦）、`tiGua`/`yongGua`（体卦/用卦）、`tiProcess`（体卦生克过程）。

## 界面结构（视图 render + 样式）

结果页以 `selectedGong` 交互：点击某宫展开 `showDetails`，宫位网格 + 详情面板两段式；卦象以符号文字（`topSymbol`/`bottomSymbol`）呈现。

## 离线可行性

**中等偏高**：卦象组合有限（上下卦 8×8 + 增一卦 64），断语文本按组合枚举可抓；日期只影响四柱部分。

## 移植提示

卦象规则（天地否泰、增一卦、六十四卦）公开可重写，断语按卦对抓取。
