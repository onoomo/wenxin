# 卡牌小六壬 —— 原版反编译归档

> 📌 状态：✅ 完整 — 八字由本地万年历替代，可直接移植


来源：易学工具 2.0.1（DCloud/uni-app，`__UNI__F316A0E`），作者授权反编译（见原包 `AUTHORIZ.txt`）。

## 页面路由与模块

- 路由：`pages_tuiYan/paixixiaoliuren/pxxlr`
- 壳：`6423`（scoped id `32c481b2`）
- 页面逻辑：`992b`（约 6.3 KB）+ `859c`（enablePan 同步模块，含 20 个结果页路径清单）、`88fb`、`dce5`、`d551`
- 视图 render：`6fc9`（约 5.8 KB）、`335e`、`d1fd`
- 样式：`90_样式_data-v.css`（按 `data-v-32c481b2` 提取）
- 静态资源：`static/`（13 个牌面图：back.jpg、ck-s/ck-y/da-m/da-y/kw-c/kw-cn/ll-w/ll-x/sx-s/sx-w/xj-h/xj-z）
- `03_逻辑_1ff9.js` 为内嵌 lunar-javascript 库（约 291 KB）

## 接口依赖

- `GET /applet/bazi?date=&time=&type=0` —— **只取八字四柱/纳音/旬空**（本地万年历可完全替代；页面其实已先用本地 `Solar` 算过一遍，服务端失败才兜底）。
- `GET /index/index`（权限检查）。
- **小六壬起课本身本地完成 —— 基本离线可行。**

## 排盘逻辑概要

- 输入：公历日期 + 时刻；本地算农历与四柱（`b1e9.Solar`）。
- 天干颜色表：甲乙绿/丙丁红/戊己棕/庚辛黄/壬癸蓝；地支颜色表内嵌。
- 四柱卡字段：每柱 `gan/zhi/ganColor/zhiColor/xunkong/naYin`（月旬空、日纳音/旬空、时纳音/旬空）。
- 牌面抽取与六神落位逻辑在页面逻辑内（配合 `static/` 牌图）。

## 移植提示

`/applet/bazi` 换成本地 `LunarCalendar` 四柱+纳音+旬空（问心处已具备），牌面图复制 `static/` 即可；属第 1 档最接近完成的一张。
