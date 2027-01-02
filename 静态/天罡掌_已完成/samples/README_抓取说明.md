# 天罡掌 · 服务端结果抓取样本

- 接口：`GET /tiangangzhang/index`
- 参数：`date,time,type,askId,zongTab,dayChange`
- 抓取时间：2027-01-02（账号试用权限内，小流量）
- 样本清单：
  - `01_基准_20270102_0830.json`（15958 字节）
  - `02_换日期_20260615_1200.json`（15887 字节）
  - `诗门_tg0.json`（16931 字节）
  - `诗门_tg21.json`（17287 字节）
  - `诗门_tg42.json`（17589 字节）

- 接口：`GET /tiangangzhang/index`
- 参数：`date,time,type,askId,zongTab,dayChange`
- 抓取时间：2027-01-02（账号试用权限内，小流量：本卡 89 次请求）

## 已解出的规则

1. **诗赋目录内嵌在响应里**：`poemCatalog`（86 门，`tg0`–`tg85` 编号连续）+ `poemGroups`（14 个占事分组）
   + `monthRhyme`（月韵口诀）**无需额外请求**，随排盘响应直接返回。
2. **诗诀正文用 `askId` 取**：`askId=tgN` 时返回 `poemView.poem`，含
   `meng` / `zhong` / `ji` 三句（加孟/加仲/加季）与 `lines`（全诗，含「【又作】」异文与 `note` 残缺说明）。
   - 86 门已全部抓齐，共 203 行诗文。
3. **十二将总诀**：`pan.gua`（本局将）与 `zongGuaCur`（三将总断）内嵌，含
   `guaName` / `jiang` / `jiangOrder` / `wx` / `sanhe` / `yingQiNum` / `yingQiText` /
   `shengXiao` / `jueTitle` / `juePoem`（4 句总诀）。
4. **十二宫将序**：`pan.jiangOrder`（天罡→太乙→胜光→小吉→传送→从魁→河魁→登明→…共 12 将，含各将地支与本宫）。

## 离线结论

✅ **可完全离线**：86 门诗诀、十二将总诀、十二宫将序、目录与月韵全部入库；
排盘（时罡加将）算法需按原版 `pan` 字段重写，诗文查表即可。

## 备注

- 样本为纯服务端响应 JSON，不含账号/token 明文；
- 抓取策略：先用少量样本定位输出字段的真实依赖维度（避免盲目枚举），
  再针对「依赖的唯一离散输入」做定向全量枚举，最后用跨样本交叉验证确认零冲突。