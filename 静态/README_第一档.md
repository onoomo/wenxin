# 第一档卡片归档（原版反编译 · 2027-01-02）

> ## 📌 完整度标记（2027-01-02 收口）
>
> | 状态 | 卡片 | 说明 |
> |---|---|---|
> | ✅ **完整** | **时刻天机、响马卦、卡牌小六壬** | 反编译资料齐全（壳/逻辑/render/样式/图片），断语全在包内或可由本地万年历替代，**可直接移植、零抓表** |
> | ✅ **完整**（断语表已抓） | **灵棋经** | 125 卦全量表 126 次请求抓齐（复抓校验一致），见 `10_静态表_一百二十五卦.json` |
| 🔶 **部分** | 焦氏易林 | 界面资料完整；断语在服务端（4096 诗占，规模过大未抓），需公开语料或按需缓存 |

来源：易学工具 2.0.1 APK（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

本目录收录原版五张「接近纯前端」卡片的完整反编译资料：页面壳、逻辑、视图 render、scoped 样式、静态资源，全部已解码 `\uXXXX`。

## 归档清单

| 卡片 | 路由 | 排盘位置 | 断语来源 | 离线结论 |
|---|---|---|---|---|
| [时刻天机](README_时刻天机.md) | `pages_tuiYan/shiKeTianJi/shiKeTianJi` | **全在 JS 内**（四柱+十神+纳音+掌生） | 无服务端断语 | ✅ 直接移植 |
| [响马卦](README_响马卦.md) | `pages_tuiYan/xiangmagua/xmg` | **全在 JS 内**（18 格 9 图×2 随机翻牌） | 无 | ✅ 直接移植 |
| [灵棋经](README_灵棋经.md) | `lingqijing/lqj + lqjRes` | 掷棋本地 | `GET /lingqijing?shang&zhong&xia`（**125 卦**，六段断语） | ⚠️ 抓 125 卦表后离线 |
| [焦氏易林](README_焦氏易林.md) | `jiaoshiyilin/*` | 起卦本地（四爻少阴少阳老阴老阳） | `GET /jiaoshiyilin?yao&order`（**4096 诗占**） | ⚠️ 大表，按需缓存或接公开语料 |
| [卡牌小六壬](README_卡牌小六壬.md) | `paixixiaoliuren/pxxlr` | 牌面+六神本地 | `GET /applet/bazi` 仅八字（可本地万年历替代） | ✅ 基本直接移植 |

> 相比早先「第一档 5 张都纯前端」的判断，本次逐文件核实后修正：**灵棋经与焦氏易林的断语仍来自服务端查表**（输出空间有限，可按归藏易模式小流量抓表）；时刻天机、响马卦、卡牌小六壬才是真正零断语接口。

## 目录结构（每张卡一致）

- `01_壳_xxxx.js` —— `__definePage` 壳模块（含 scoped id）
- `xx_转发_xxxx.js` —— 176/178 字节转发壳（指向真逻辑模块）
- `xx_逻辑_xxxx.js` —— 页面逻辑（data/methods/computed）
- `xx_视图render_xxxx.js` —— render 函数（盘面模板结构）
- `90_样式_data-v.css` —— 从 `app-view.js` 按 `data-v-<scopedid>` 提取的页面样式
- `static/` —— 仅响马卦、卡牌小六壬有，原版图片资源
- `README_<卡片>.md` —— 路由/模块映射、接口清单、排盘逻辑概要、移植提示

共享依赖说明：`1ff9`（约 291 KB）是内嵌 lunar-javascript 农历库，与飞宫小奇门归档 `09_内嵌农历八字库_1ff9.js` 同源；`45b4`(QueueToast)、`d808`(FloatHomeButton)、`9fc1`(regenerator)、`828b`(uni-app normalize) 为通用运行时组件。

## 提取方法备注

- 模块边界：`["\']?([0-9a-f]{4})["\']?:function\(t,s,e\)\{` 切分 `app-service.js`；
- 页面归属：按 `pages_tuiYan/<目录>/<页面>.vue` 字符串出现位置反查所属模块；
- 页面映射：`__definePage("<route>")` 后第一个 `e("<mid>")` 即壳模块；
- 样式提取：`app-view.js` 中 `i.push([t.i,'...'])` 单/双引号两种格式，按 `data-v-<scopedid>` 过滤；
- 依赖链闭包深度 4，解码 `\uXXXX` 后落盘。
