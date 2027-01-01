var __JK_BUILD=function(dateStr,timeStr,type,sex,yueJiangNum,diFenNum){
  var ZHI="子丑寅卯辰巳午未申酉戌亥",GAN="甲乙丙丁戊己庚辛壬癸";
  var WXG={"甲":"木","乙":"木","丙":"火","丁":"火","戊":"土","己":"土","庚":"金","辛":"金","壬":"水","癸":"水"};
  var WXZ={"子":"水","丑":"土","寅":"木","卯":"木","辰":"土","巳":"火","午":"火","未":"土","申":"金","酉":"金","戌":"土","亥":"水"};
  var CM={"木":"green","火":"red","土":"brown","金":"yellow","水":"blue"};
  var GODS=["贵人","腾蛇","朱雀","六合","勾陈","青龙","天空","白虎","太常","玄武","太阴","天后"];
  var GODZHI="丑巳午卯辰寅戌申未子酉亥";
  var JNAMES={"子":"神后","丑":"大吉","寅":"功曹","卯":"太冲","辰":"天罡","巳":"太乙","午":"胜光","未":"小吉","申":"传送","酉":"从魁","戌":"河魁","亥":"登明"};
  var GUI={"甲":["丑","未"],"戊":["丑","未"],"庚":["丑","未"],"乙":["子","申"],"己":["子","申"],"丙":["亥","酉"],"丁":["亥","酉"],"壬":["巳","卯"],"癸":["巳","卯"],"辛":["午","寅"]};
  var DUN={"甲":"甲","己":"甲","乙":"丙","庚":"丙","丙":"戊","辛":"戊","丁":"庚","壬":"庚","戊":"壬","癸":"壬"};
  var L=__QDW_LUNAR;
  var pd=dateStr.split("-"),pq=timeStr.split(":");
  var H=parseInt(pq[0]);
  var h_i=(Math.floor((H+1)/2))%12;
  var solar;
  if(type===1){var ln=L.Lunar.fromYmd(parseInt(pd[0]),parseInt(pd[1]),parseInt(pd[2]));var sv=ln.getSolar();solar=L.Solar.fromYmdHms(sv.getYear(),sv.getMonth(),sv.getDay(),H,parseInt(pq[1])||0,0,0);}
  else{solar=L.Solar.fromYmdHms(parseInt(pd[0]),parseInt(pd[1]),parseInt(pd[2]),H,parseInt(pq[1])||0,0,0);}
  var lu=solar.getLunar();
  var bz=lu.getEightChar();
  var bzD=bz;
  if(H>=23){var nxt=L.Solar.fromYmd(solar.getYear(),solar.getMonth(),solar.getDay()).next(1);bzD=nxt.getLunar().getEightChar();}
  var dayGZ=bzD.getDay(),hourGZ=bzD.getTime();
  var rg=dayGZ.charAt(0);
  function gObj(g){return {gan:g,yinYang:GAN.indexOf(g)%2===0?"阳":"阴",color:CM[WXG[g]],wuxing:WXG[g]};}
  function zObj(z){return {zhi:z,yinYang:ZHI.indexOf(z)%2===0?"阳":"阴",color:CM[WXZ[z]],wuxing:WXZ[z]};}
  function pillar(gz){return {gan:gObj(gz.charAt(0)),zhi:zObj(gz.charAt(1))};}
  var mb=bz.getMonth().charAt(1),wt;
  if("辰未戌丑".indexOf(mb)>=0) wt={"土":"旺","金":"相","火":"休","木":"囚","水":"死"};
  else if("寅卯".indexOf(mb)>=0) wt={"木":"旺","火":"相","水":"休","金":"囚","土":"死"};
  else if("巳午".indexOf(mb)>=0) wt={"火":"旺","土":"相","木":"休","水":"囚","金":"死"};
  else if("申酉".indexOf(mb)>=0) wt={"金":"旺","水":"相","土":"休","火":"囚","木":"死"};
  else wt={"水":"旺","木":"相","金":"休","土":"囚","火":"死"};
function JK_TRIO(g){return (g==="腾蛇"||g==="六合"||g==="天后")?0:((g==="贵人"||g==="太常"||g==="太阴")?2:1);}
    var JK_A=(GUI[rg][0]==="子"||GUI[rg][0]==="午");
  var isDay=h_i>=3&&h_i<=8;
  var guiZhi=GUI[rg][isDay?0:1];
  var O=ZHI.indexOf(guiZhi);
  var shun=(O>=11||O<=4);
  var jkInv=(bzD.getDay()==="甲子");
  var fuYong=((h_i%2===1)!==jkInv);
  var yj=yueJiangNum-1,dfIdx=diFenNum-1;
  var riXun=bzD.getDayXun();
  var NAY=L.LunarUtil.NAYIN;
  function GZ(x,i){var gi=GAN.indexOf(x.charAt(0)),zi2=ZHI.indexOf(x.charAt(1));return GAN[(gi+i)%10]+ZHI[(zi2+i)%12];}
  var seen={},WXS="金木水火土";
  for(var i0=0;i0<10;i0++){var nv=NAY[GZ(riXun,i0)];if(nv)seen[nv.charAt(nv.length-1)]=1;
}
  var missing="";for(var i1=0;i1<5;i1++){if(!seen[WXS.charAt(i1)])missing=WXS.charAt(i1);}
  var startGan=GAN.indexOf(DUN[rg]);
  function dunZhi(z){return GAN[(startGan+ZHI.indexOf(z))%10];}
  var pan={};
  for(var pi=0;pi<12;pi++){
    var pZ=ZHI[pi];
    var k=shun?(pi-O+12)%12:(O-pi+12)%12;
    var gname=GODS[k],gzhi=GODZHI[k];
    var jz=((yj+pi-h_i)%12+12)%12;
    var jZ=ZHI[jz];
    var renGan=GAN[(startGan+pi)%10];
    pan[pZ]={renYuan:{gan:gObj(renGan),yongYao:false,wangShuai:wt[WXG[renGan]]},
      guiShenInfo:{ganZhi:{gan:gObj(dunZhi(gzhi)),zhi:zObj(gzhi)},guiShenName:gname,yongYao:(!fuYong)&&(JK_TRIO(gname)!==(JK_A?0:2)),wangShuai:wt[WXZ[gzhi]]},
      jiangShenInfo:{ganZhi:{gan:gObj(dunZhi(jZ)),zhi:zObj(jZ)},jiangShenName:JNAMES[jZ],yongYao:fuYong||((!fuYong)&&(JK_TRIO(gname)===(JK_A?0:2))),wangShuai:wt[WXZ[jZ]]},
      diFen:{zhi:zObj(pZ),yongYao:false,wangShuai:wt[WXZ[pZ]]}};
  }
  var sel=pan[ZHI[dfIdx]];
  var mPillar=bz.getMonth();
  var bzStr=bz.getYear()+" "+mPillar+" "+bzD.getDay()+" "+bzD.getTime();
  return {baZiInfo:{nianGanZhi:pillar(bz.getYear()),yueGanZhi:pillar(mPillar),riGanZhi:pillar(bzD.getDay()),shiGanZhi:pillar(bzD.getTime()),bazi:bzStr,lunarDate:lu.getYearInChinese()+"年"+lu.getMonthInChinese()+"月"+lu.getDayInChinese(),solarDate:solar.toYmd(),lunarToNum:lu.getYear()+"-"+lu.getMonth()+"-"+lu.getDay(),xunkong:bzD.getDayXunKong(),yearXunKong:bz.getYearXunKong(),riXun:riXun,siDaKongWang:missing},
    renYuan:sel.renYuan,guiShenInfo:sel.guiShenInfo,jiangShenInfo:sel.jiangShenInfo,diFen:sel.diFen,
    yueJiang:{zhi:zObj(ZHI[yj])},diFen12Pan:pan};
};
