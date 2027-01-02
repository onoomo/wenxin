# 宿曜道 —— 原版反编译归档

> 📌 状态：🔶 部分 — 12 门已得；星宿历表待抓


来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 抓取进展（2027-01-02）

- 本轮实抓 38 个日期点（累计约 60 次请求），详见 `samples/宿曜道_宿索引采样.json`。已确定：
  - `xingxiuIndex`（命宿索引）范围 0..26，**27 宿（无牛宿）**，序：娄胃昴毕觜参井鬼柳星张翼轸角亢氐房心尾箕斗女虚危室壁奎
  - 宿索引**每日 +1**；遇服务端农历「大月→次月初一」当日**不递增**（服务端历法按每月 29 天推进）
  - `liuNianYears`：`position = (xingxiuIndex + (year - 起算年)) mod 27`（100 年，可直接生成）
  - `mingxiuRes` / `qizhengRes`：常量环按命宿索引旋转（索引处出现「命」）；`shiermenRes` / `shiergongRes` 为固定常量
  - `jian` 随月建切换（2027-01 为午，2027-02 起为未）
- ✅ **`yueClick` 已解决（0 请求成本）**：响应自带 `calculationProcess`，公式为
  `yue2MingXiuPostion = (xingxiuIndex + (clickYear−基准年)×12 + (clickMonth−基准月)) mod 27`，
  纯月数偏移、与农历表无关；6 组验证（同月/跨年/往回跨年/换基准日）全部吻合
- 🔄 **月表快照采样中**：对标准历每个农历月初一采样 1 次（1950-01~2080-12 共 1621 点），
  由相邻月初一索引差推出服务端月长（29/30），配合 `idx = 月初一索引 + min(日−1, 29)` 即可全量离线

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/suyaodao/syd` | `ce70` | 输入+结果同页 |

- 归档模块共 **28** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（该页为全局样式，无 scoped id）；`91_补充样式.css` 为该卡专属 class 规则（70 条）。

## 排盘接口

```
GET /suyaodao/index?（date/time/...）        —— 排盘主体
GET /suyaodao/yueClick?（月份参数）            —— 十二神宿/明宿按月查询
GET /index/index?panType=...&token=
```

`yueClick` 返回 `yue2MingXiuPostion`（月→明宿定位）；排盘返回 `baziInfo`、`shiermenRes`（十二门）等。

## 返回字段与盘面内容

- 返回：`baziInfo`（含 `lunarDate`）、`circles`（多层同心圆盘，元素含 `shiermenRes`）、月宿定位等。

## 界面结构（视图 render + 样式）

标志性界面为**多层同心圆宿度盘**（`radial-line`、`suyao-*`、`syd-*` class），外圈标二十八宿与十二宫，点击圆环切换详情；输入区为日期时间选择。

## 离线可行性

**高**：宿度历表随日期推进，需按年/月抓取宿次表；星宿表本身公开可取本地数据源。

## 移植提示

同页含两套接口；`yueClick` 的月→宿对照表（约 12×28 项）可小流量抓取后离线。
