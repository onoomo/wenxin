# 焦氏易林 —— 原版反编译归档

> 📌 状态：✅ 完整 — 4096 诗占静态表已建（开源公开语料，服务端抽查逐字一致）

> 🆕 2027-01-02 收口：`10_静态表_四千零九十六诗占.json`（349KB）——键为「本卦6位bits自下而上 > 变卦6位bits」。数据源为开源人工校对版 shaoyu12138/CodeOracle `assets/64_Gua_Data_4096.json`，**0 次接口流量**；已与服务端抽查验证：乾之乾、乾之坤、井之损（011010>110001）、旅之旅（001101>001101）四条逐字一致。爻值编码 7少阳/8少阴/9老阳/6老阴（服务端亦接受 app 内部 1-4 编码）。服务端白话翻译字段不在公开语料内，离线表含古文 ci，白话可在 app 内按需联网缓存。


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


## 离线引擎（2027-01-02 收口）

`焦氏易林引擎_参考实现.py`：复刻 /jiaoshiyilin，输出与 data 同构
（yao/movingLines/benGua/bianGua/yiLin）。

- 验证：9 组盲测（含 order=top 反转、全动爻、6-9 编码混用）除
  yiLin.id/translation 外全字段 0 差异；
- id 为服务端语料行号（不可离线推导）、translation 白话不在公开语料，
  均置 None；ci 查 4096 诗占静态表（键 本卦bits>变卦bits，自下而上）；
- yao 编码 1-4 与 6-9 双轨；order=top 时输入序先反转；卦名按
  上卦/下卦三爻 bits 查内置 64 卦表（乾兑离震巽坎艮坤序）。
