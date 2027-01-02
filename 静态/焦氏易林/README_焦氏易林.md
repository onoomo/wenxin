# 焦氏易林 —— 原版反编译归档

> 📌 状态：🔶 部分 — 界面资料齐全；4096 诗占断语表未抓


来源：易学工具 2.0.1（DCloud/uni-app，`__UNI__F316A0E`），作者授权反编译（见原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳 | 逻辑 | 视图 render | scoped id |
|---|---|---|---|---|---|
| 输入 | `pages_tuiYan/jiaoshiyilin/jiaoshiyilin` | `aec7` | `67aa`（约 5.5 KB） | `8338` | `25fdc097` |
| 结果 | `pages_tuiYan/jiaoshiyilin/jiaoshiyilinRes` | `50b0` | `db4a`（约 4.2 KB） | `9406` | `805a3bbc` |

- 辅助：`45b4`（QueueToast）、`d808`、`9fc1`（regenerator）；样式见 `90_样式_data-v.css`。

## 接口依赖（修正：非纯前端）

- 起卦**本地完成**（四爻变：`1=少阳 2=少阴 3=老阳 4=老阴`，`u=[1,2,3,4]` 映射表内嵌）；
- 卦辞来自：`GET /jiaoshiyilin?yao=<四爻序列>&order=<bottom|top>`
- `GET /index/index`（panType=jiaoshiyilin 权限检查）。
- 结果页通过 URL 参数 `yao/order/key` 传递，输入页把响应缓存到 `uni.setStorageSync("jyl_last")`。

## 排盘逻辑概要

- 用户逐爻选定少阳/少阴/老阳/老阴 → 得本卦与变卦（焦氏易林 64×64 = 4096 诗占）。
- `order` 参数控制变卦取法（自下而上/自上而下）。
- 服务端按 yao 序列返回对应焦林诗占文本。

## 移植提示

- 卦象推导（少阳→—，老阳→O 变爻等）是标准易学规则，可直接改写；
- 4096 条诗占表太大，**不建议全量抓取**：要么按需缓存（用户查过的存本地），要么接入本地《焦氏易林》全文数据源（公开语料）。属于第 2 档中的大表特例。
