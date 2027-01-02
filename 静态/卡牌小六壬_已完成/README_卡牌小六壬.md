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


## 离线引擎（2027-01-02 收口）

`卡牌小六壬引擎_参考实现.py`：复刻前端页面逻辑（992b + 内嵌 lunar-javascript 1ff9），
输出与前端最终数据模型同构（solarDate/lunarDate/time/baZiInfo/cards/slots/selectedCount）。

- 验证：反编译 JS 库（1ff9 lunar-javascript，Node 直接加载）20 组真值 0 差异 +
  服务器 /applet/bazi 8 组盲测 0 差异（除引擎按前端构造保留的 baZiInfo.bazi 数组键——
  服务器原始响应中四柱字符串在顶层，前端 split(' ') 后塞入）；
- 本卡为**纯本地排盘**：36 牌堆 = 12 牌面 × 3 副（牌 id t → cardData[t % 12]），
  用户自由点选 3 张入槽（无随机抽牌算法，picked 参数指定牌 id）；
- cardData 12 牌面：大安寅/卯(亥卯未)、留连戌(寅卯戌)/辰(寅午戌)、速喜巳/午(寅午戌)、
  赤口申/酉(巳酉丑)、小吉子/亥(申子辰)、空亡丑/未(申子辰)；
- 四柱：EightChar sect=1（23 时换日），纳音/旬空/干支色齐（旬空无「空」后缀，
  与 /applet/bazi 主口径一致；前端服务器失败才 fallback 本地 lunar-javascript，
  该库 getXunKong 自带「空」——口径差异已记录）；
- lunarDate = lunar.toString()（干支纪年中文数字）。
- 真值文件：`10_真值_applet_bazi_8组.json`、`11_真值_反编译JS库_20组.json`。
