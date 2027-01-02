# 鬼谷双盘八门 —— 原版反编译归档

> 📌 状态：✅ 完整（引擎已破解）— 阴阳遁/门向/局数/天盘门 j/地盘门 a 全公式落定，参考实现 `八门双盘引擎_参考实现.py`，1407 盘 26733 项 + 500 实时盘（男女各 250）全字段回归 0 差异


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/guigushuangpanbamen/ggspbm` | `9300` | 输入 |
| `pages_tuiYan/guigushuangpanbamen/ggspbmRes` | `a516` | 结果 |

- 归档模块共 **48** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-51a8cfec` 提取）；`91_补充样式.css` 为该卡专属 class 规则（15 条）。

## 排盘接口

```
GET /guigushuangpanbamen/index?date=&time=&type=&sex=   —— 排盘主体
GET /index/index?panType=...&token=
```

`sex` 参与排盘。

## 返回字段与盘面内容

- 返回双盘结构：九宫（`jiugong`）、八门（`doors`）、八神（`shen`）、天盘/地盘（`xian`/`hou`）、长生十二宫（`changsheng`）等。

## 界面结构（视图 render + 样式）

结果页为双层盘面：外圈九宫八门、内圈八神天盘，`jiugong`/`doors`/`shen`/`xian`/`hou`/`changsheng` 专属 class 分区着色。


## 引擎实现要点（2027-01-02 复检修正）

- `paipan(bazi, sex=1)`：`sex` 必须传入（1=男 / 2=女）；天盘门 `xianDoor` 与性别无关。
- 地盘门 `houDoor`：女命直接用 `BASE_YANG/BASE_YIN[r9]`；**男命且局数 `r9 == 5`** 时额外修正 `+3`（阳遁）或 `+5`（阴遁），其余局数男女一致。
- 验证：500 个实时盘（随机日期×全时辰×男女）与 1407 盘历史样本的 `houDoor/xianDoor` 全中。

## 离线可行性

**高**：盘面随日期时辰完整变化，建议只抓神煞/门吉凶静态表，主体盘用本地算法（八门/八神排布规则公开）。

## 移植提示

可与归藏易经验复用：先确认哪些字段与日期无关。
