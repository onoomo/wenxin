# 八神法 · 服务端结果抓取样本

- 接口：`GET /bashen/index`
- 参数：`date,time,type,jieQi,gan,zhi`
- 抓取时间：2027-01-02（账号试用权限内，小流量：本卡 2 次请求）
- 样本清单：
  - `01_基准_20270102_0830.json`（1033 字节）
  - `02_换日期_20260615_1200.json`（1032 字节）

## 字段分析（A/B 交叉对比）

info.zhu 的 gan28guaText/bashen/wuxing 随年干固定（两样本同年柱时不变）；zhu.wangshuai、ke.*、jiXiong、zhangsheng 随日/时柱变

## 离线结论

⚠️ 干支→28gua/八神映射需扩样（10 年干）

## 备注

- 样本为纯服务端响应 JSON，不含账号/token 明文；
- `baZiInfo` 类字段随日期变化，离线化用本地万年历（问心处 `LunarCalendar`）替代；
- 抓取策略：先 1 次探测结构，再换日期/换离散参数交叉验证，仅对判定为固定表的字段做小规模枚举。