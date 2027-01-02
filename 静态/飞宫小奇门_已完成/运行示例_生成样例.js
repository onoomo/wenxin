// 运行 本地引擎.js 生成样例（加载同源完整的 1ff9 农历库：借用 ../时刻天机_已完成/04_逻辑_1ff9.js；
// 本目录 09_内嵌农历八字库_1ff9.js 为残缺 chunk，无法独立 eval）
// 用法：node 运行示例_生成样例.js > samples/01_基准样例.json
const fs = require('fs');
const path = require('path');
const vm = require('vm');

function loadLunar() {
  const src = fs.readFileSync(path.join(__dirname, '..', '时刻天机_已完成', '04_逻辑_1ff9.js'), 'utf8');
  const body = src.slice(src.indexOf('function')).replace(/,\s*$/, '');
  const fn = vm.runInThisContext('(' + body + ')');
  const mods = {};
  const req = (id) => {
    if (id === '1ff9') return mods['1ff9'];
    if (mods[id]) return mods[id];
    throw new Error('missing module ' + id);
  };
  const s = { exports: {} };
  const t = { exports: s.exports };
  fn(t, s.exports, req);
  mods['1ff9'] = t.exports;
  return t.exports;
}

const lib = loadLunar();
const engine = require('./本地引擎.js');
const cases = [
  { date: '2027-01-02', time: '08', type: '0', Pyear: 2027 },
  { date: '2026-06-15', time: '12', type: '0', Pyear: 2026 },
  { date: '2027-03-05', time: '19', type: '0', Pyear: 2027 }
];
const out = {};
for (const c of cases) {
  const state = engine.xiaoqimenOnLoad(c, lib);
  out[c.date + ' ' + c.time] = { input: c, state };
}
console.log(JSON.stringify(out, null, 1));
