# 八神法 —— 原版反编译归档

来源：易学工具 2.0.1（DCloud/uni-app `__UNI__F316A0E`），作者授权反编译（原包 `AUTHORIZ.txt`）。

## 页面路由与模块

| 页面 | 路由 | 壳模块 | 说明 |
|---|---|---|---|
| `pages_tuiYan/bashen/8s` | `aeaa` | 输入 |
| `pages_tuiYan/bashen/8sRes` | `2107` | 结果 |

- 归档模块共 **46** 个（`01_壳_*.js` 页面壳 / `xx_转发_*.js` 转发壳 / `xx_逻辑_*.js` 页面逻辑 / `xx_视图render_*.js` 盘面模板），均已解码 `\uXXXX`；
- 样式：`90_样式_data-v.css`（按 `data-v-9019d9aa` 提取）；`91_补充样式.css` 为该卡专属 class 规则（20 条）。

## 排盘接口

```
GET /bashen/index?date=&time=&type=&jieQi=&gan=&zhi=   —— 排盘主体
GET /index/index?panType=...&token=
```

`jieQi`（节气）+ `gan`/`zhi`（干支）参与，校验提示「请选择完整的天干地支」。

## 返回字段与盘面内容

- 返回八神（吉凶神）盘面与相应断语；错误态「排盘数据返回异常」已在原码中实现。

## 界面结构（视图 render + 样式）

结果页以 `bs-cell` 网格铺排八神盘，`bs-info-row` 逐行展示信息，风格与五兆一致（`bs-*` 专属 class）。

## 离线可行性

**中等**：干支 + 节气维度有限（60×24），断语可枚举抓取。

## 移植提示

节气由本地 `SolarTerm` 提供（问心处已有），干支组合表抓取即可离线。
