// 飞宫小奇门核心逻辑复现（依据 app-service.js 模块 df6b / 9fcf / 1ff9 还原）
// 依赖：内嵌 lunar-javascript（见 09_内嵌农历八字库_1ff9.js，提供 Lunar / Solar / EightChar）

const GAN = "甲乙丙丁戊己庚辛壬癸";
const ZHI = "子丑寅卯辰巳午未申酉戌亥";

// 时支 -> 飞宫盘图（模块 df6b onLoad）
const PAN_IMAGE = {};
for (let i = 0; i < 12; i++) PAN_IMAGE[ZHI[i]] = `/static/pages/xq/${i + 1}.png`;

// 旬空表（模块 df6b xunkong）
const XUNKONG = {
  "戌亥": ["甲子","乙丑","丙寅","丁卯","戊辰","己巳","庚午","辛未","壬申","癸酉"],
  "申酉": ["甲戌","乙亥","丙子","丁丑","戊寅","己卯","庚辰","辛巳","壬戊","癸未"],
  "午未": ["甲申","乙酉","丙戌","丁亥","戊子","己丑","庚寅","辛卯","壬辰","癸巳"],
  "辰巳": ["甲午","乙未","丙申","丁酉","戊戌","己亥","庚子","辛丑","壬寅","癸卯"],
  "寅卯": ["甲辰","乙巳","丙午","丁未","戊申","己酉","庚戌","辛亥","壬子","癸丑"],
  "子丑": ["甲寅","乙卯","丙辰","丁巳","戊午","己未","庚申","辛酉","壬戌","癸亥"]
};
function xunkongOf(ganzhi) {
  for (const [k, arr] of Object.entries(XUNKONG)) if (arr.includes(ganzhi)) return k + "空";
  return "";
}

// 共享数据表（模块 9fcf）
const LSYnum = [{sh:"申,子,辰",month:"七、十一、三",color:"brown",text:"艮",num:1,model:"土",postion:"东北",cz:"寅,丑"},{sh:"巳,酉,丑",month:"四、八、十二",color:"yellow",text:"兑",num:2,model:"金",postion:"西",cz:"酉"},{sh:"申,子,辰",month:"七、十一、三",color:"blue",text:"坎",num:3,model:"水",postion:"北",cz:"子"},{sh:"寅,午,戌",month:"正、五、九",color:"red",text:"离",num:4,model:"火",postion:"南",cz:"午"},{sh:"亥,卯,未",month:"十、二、六",color:"green",text:"震",num:5,model:"木",postion:"东",cz:"卯"},{sh:"亥,卯,未",month:"十、二、六",color:"green",text:"巽",num:6,model:"木",postion:"东南",cz:"辰,巳"},{sh:"亥,卯,未",month:"十、二、六",color:"green",text:"巽*",num:7,model:"木",postion:"东南",cz:"辰,巳"},{sh:"申,子,辰",month:"七、十一、三",color:"brown",text:"坤",num:8,model:"土",postion:"西南",cz:"未,申"},{sh:"巳,酉,丑",month:"四、八、十二",color:"yellow",text:"乾",num:9,model:"金",postion:"西北",cz:"戌,亥"},{sh:"申,子,辰",month:"七、十一、三",color:"brown",text:"艮*",num:0,model:"土",postion:"东北",cz:"寅,丑"}];
const cznum = [{text:"子",num:720},{text:"寅",num:720},{text:"辰",num:720},{text:"未",num:720},{text:"酉",num:720},{text:"亥",num:720},{text:"午",num:360},{text:"申",num:360},{text:"戌",num:360},{text:"丑",num:360},{text:"卯",num:360},{text:"巳",num:360}];

const WANGXIANG = {
  "寅": "木旺、火相、水休、金囚、土死", "卯": "木旺、火相、水休、金囚、土死",
  "巳": "火旺、土相、木休、水囚、金死", "午": "火旺、土相、木休、水囚、金死",
  "申": "金旺、水相、土休、火囚、木死", "酉": "金旺、水相、土休、火囚、木死",
  "亥": "水旺、木相、金休、土囚、火死", "子": "水旺、木相、金休、土囚、火死",
  "辰": "土旺、金相、火休、木囚、水死", "未": "土旺、金相、火休、木囚、水死",
  "戌": "土旺、金相、火休、木囚、水死", "丑": "土旺、金相、火休、木囚、水死"
};
function findMatch(monthZhi, model) {
  const parts = (WANGXIANG[monthZhi] || "").split("、");
  for (const p of parts) if (p.includes(model)) return p;
  return "没有匹配项";
}

/**
 * 结果页 onLoad 等价实现
 * @param {object} q  { date: "YYYY-MM-DD", time: "19", type: "0"|"1", Pyear: 2026 }
 * @param {object} lib { Lunar, Solar } 来自 09_内嵌农历八字库_1ff9.js
 */
function xiaoqimenOnLoad(q, lib) {
  const { Lunar, Solar } = lib;
  const t = String(q.time || "00");
  const timeStr = t.includes(":") ? t + ":00" : t + ":18:00";
  const d = new Date(`${q.date || ""} ${timeStr}`);
  let lunar, solar;
  if (q.type === "0") {
    lunar = Lunar.fromDate(d); solar = Solar.fromDate(d);
  } else {
    lunar = Lunar.fromYmdHms(d.getFullYear(), d.getMonth() + 1, d.getDate(), d.getHours(), d.getMinutes(), d.getSeconds());
    solar = Solar.fromYmdHms(d.getFullYear(), d.getMonth() + 1, d.getDate(), d.getHours(), d.getMinutes(), d.getSeconds());
  }
  const ec = lunar.getEightChar();
  const year = ec.getYear(), month = ec.getMonth(), day = ec.getDay(), hour = ec.getTime();
  return {
    lunarDate: lunar.toString(),
    solarDate: lunar.getSolar().toString(),
    bazi: `${year} ${month} ${day} ${hour}`,
    wuxing: [ec.getYearWuXing(), ec.getMonthWuXing(), ec.getDayWuXing(), ec.getTimeWuXing()].join(" "),
    shengxiao: lunar.getYearShengXiao(),
    shishen: [ec.getYearShiShenGan(), ec.getMonthShiShenGan(), ec.getDayShiShenGan(), ec.getTimeShiShenGan()].join(" "),
    week: solar.getWeekInChinese(),
    yearNum: GAN[(q.Pyear - 4) % 10] + ZHI[(q.Pyear - 4) % 12],
    year, month, day, hour,
    xunkongDayText: xunkongOf(day),
    xunkongYearText: xunkongOf(year),
    pic: PAN_IMAGE[hour[1]] // 按八字时柱地支选静态盘图
  };
}

/** 组件内遗留的 baixiao 起四宫算法（模块 df6b baixiao） */
function baixiao(state) {
  const pillars = [state.year, state.month, state.day, state.hour];
  const nums = [];
  for (const row of LSYnum) for (const p of pillars) if (row.text === p) nums.push(row.num);
  for (const row of cznum) if (row.text === state.bazi.split(" ")[1]) nums.push(row.num);
  const sum = nums.reduce((a, b) => a + b, 0);
  const mgNum = sum < 1000 ? "0" + sum : sum + "/";
  const [qian, bai, shi, ling] = [0, 1, 2, 3].map(i => LSYnum.find(r => String(r.num) === mgNum[i]));
  return {
    mgNum, qian, bai, shi, ling,
    qianws: findMatch(state.month[1], qian.model),
    baiws: findMatch(state.month[1], bai.model),
    shiws: findMatch(state.month[1], shi.model),
    lingws: findMatch(state.month[1], ling.model)
  };
}

/** 流年起宫（模块 df6b liuyeargzFun） */
function liuyeargzFun(state, year) {
  const gz = GAN[(year - 4) % 10] + ZHI[(year - 4) % 12];
  const num = Number(LSYnum.find(r => r.text === gz).num) + Number(state.mgNum);
  const s = num < 1000 ? "0" + num : num + "/";
  return { liuyeargz: gz, lymgNum: s,
    palaces: [0,1,2,3].map(i => LSYnum.find(r => String(r.num) === s[i])) };
}

module.exports = { xiaoqimenOnLoad, baixiao, liuyeargzFun, xunkongOf, findMatch, PAN_IMAGE, XUNKONG, LSYnum, cznum };
