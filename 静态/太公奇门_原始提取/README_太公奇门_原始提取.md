# 太公奇门 — 前端原始提取

来源：新 APK（2027-01-02 版，`assets/apps/__UNI__F316A0E/www/app-service.js`），按依赖闭包完整提取。
该术法不在原 25 张收口清单内，为软件全量 30 个 panType 补齐的第 1 批。

## 入口与页面

- 页面路径：`pages_tuiYan/taiGongResult/taiGongResult(deb8) + taigongShiKongRes(d04e)`
- 入口模块 id：`deb8`, `d04e`

## 规模

- 模块文件：66 个（429KB）
- 分类：壳×2、视图render×12、转发×26、逻辑×26

## 依赖闭合核查

- 引用外部模块 id：无缺失，全部闭合
- 合并包裹 `{"id":function(...),...}` 后 node --check 语法通过。
- `1ff9`（公共农历八字大库）与 `时刻天机_已完成/04_逻辑_1ff9.js` 为同一模块，本目录存副本。

## 服务器接口现状

服务器无 /taigongqimen/index（404），排盘在前端本地完成

## 后续

- [ ] 静态表拟合（真值样本采集）
- [ ] 离线参考实现引擎
