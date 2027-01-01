package m1;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

public final class c {

        public static final String[] f3731u = {"冬至", "小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨", "立夏", "小满", "芒种", "夏至", "小暑", "大暑", "立秋", "处暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪"};

        public static final String[] f3732v = {"DA_XUE", "冬至", "小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨", "立夏", "小满", "芒种", "夏至", "小暑", "大暑", "立秋", "处暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "DONG_ZHI", "XIAO_HAN", "DA_HAN", "LI_CHUN", "YU_SHUI", "JING_ZHE"};

        public int f3733a;
    public int b;

        public int f3734c;

        public final f f3735d;

        public final int f3736e;
    public final int f;

        public final int f3737g;

        public final int f3738h;

        public final int f3739i;

        public final int f3740j;

        public final int f3741k;

        public final int f3742l;

        public final int f3743m;

        public final int f3744n;

        public int f3745o;

        public int f3746p;

        public final int f3747q;

        public final int f3748r;

        public b f3749s;

        public final LinkedHashMap f3750t = new LinkedHashMap();

    /* JADX WARN: Code duplicated, block: B:50:0x012a  */
    public c(f fVar) {
        e eVar;
        int i2;
        int i3;
        int i4;
        int i5;
        int iA;
        int i6 = fVar.f3760a;
        synchronized (e.class) {
            try {
                eVar = e.f3756g;
                if (eVar == null || eVar.f3757a != i6) {
                    eVar = new e(i6);
                    e.f3756g = eVar;
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        ArrayList arrayList = eVar.b;
        int size = arrayList.size();
        int i7 = 0;
        while (true) {
            i2 = 1;
            if (i7 >= size) {
                break;
            }
            Object obj = arrayList.get(i7);
            i7++;
            d dVar = (d) obj;
            f fVar2 = new f(dVar.f3753d);
            int i8 = fVar2.f3760a;
            int i9 = fVar2.b;
            int i10 = fVar2.f3761c;
            int i11 = fVar.f3760a;
            int i12 = fVar.b;
            int i13 = fVar.f3761c;
            if (i8 == i11) {
                iA = n1.c.a(i11, i12, i13) - n1.c.a(i8, i9, i10);
            } else if (i8 > i11) {
                int iC = n1.c.c(i11) - n1.c.a(i11, i12, i13);
                while (true) {
                    i11++;
                    if (i11 >= i8) {
                        break;
                    } else {
                        iC += n1.c.c(i11);
                    }
                }
                iA = -(n1.c.a(i8, i9, i10) + iC);
            } else {
                int iC2 = n1.c.c(i8) - n1.c.a(i8, i9, i10);
                while (true) {
                    i8++;
                    if (i8 >= i11) {
                        break;
                    } else {
                        iC2 += n1.c.c(i8);
                    }
                }
                iA = n1.c.a(i11, i12, i13) + iC2;
            }
            if (iA < dVar.f3752c) {
                this.f3733a = dVar.f3751a;
                this.b = dVar.b;
                this.f3734c = iA + 1;
                break;
            }
        }
        int i14 = fVar.f3762d;
        int i15 = fVar.f3763e;
        this.f3735d = fVar;
        String[] strArr = f3732v;
        LinkedHashMap linkedHashMap = this.f3750t;
        ArrayList arrayList2 = eVar.f3758c;
        int i16 = 0;
        while (i16 < 31) {
            linkedHashMap.put(strArr[i16], new f(((Double) arrayList2.get(i16)).doubleValue()));
            i16++;
            i2 = i2;
        }
        int i17 = i2;
        int i18 = this.f3733a;
        int i19 = i18 - 4;
        int i20 = i19 % 10;
        this.f3745o = i20;
        int i21 = i19 % 12;
        this.f3746p = i21;
        if (i20 < 0) {
            this.f3745o = i20 + 10;
        }
        if (i21 < 0) {
            this.f3746p = i21 + 12;
        }
        int i22 = this.f3745o;
        int i23 = this.f3746p;
        int i24 = fVar.f3760a;
        String strA = fVar.a();
        String strB = fVar.b();
        f fVar3 = (f) linkedHashMap.get("立春");
        fVar3 = fVar3.f3760a != i24 ? (f) linkedHashMap.get("LI_CHUN") : fVar3;
        String strA2 = fVar3.a();
        String strB2 = fVar3.b();
        if (i18 == i24) {
            strA.compareTo(strA2);
            if (strB.compareTo(strB2) < 0) {
                i3 = i22 - 1;
                i23--;
            } else {
                i3 = i22;
            }
        } else if (i18 < i24) {
            strA.compareTo(strA2);
            if (strB.compareTo(strB2) >= 0) {
                i3 = i22 + 1;
                i23++;
            } else {
                i3 = i22;
            }
        } else {
            i3 = i22;
        }
        this.f3747q = (i3 < 0 ? i3 + 10 : i3) % 10;
        this.f3748r = (i23 < 0 ? i23 + 12 : i23) % 12;
        String strA3 = fVar.a();
        String strB3 = fVar.b();
        f fVar4 = null;
        f fVar5 = null;
        int i25 = 0;
        while (i25 < 31) {
            f fVar6 = (f) linkedHashMap.get(strArr[i25]);
            if (strA3.compareTo(fVar5 == null ? strA3 : fVar5.a()) >= 0 && strA3.compareTo(fVar6.a()) < 0) {
                break;
            }
            i25 += 2;
            fVar5 = fVar6;
        }
        int i26 = -3;
        int i27 = 0;
        while (i27 < 31) {
            f fVar7 = (f) linkedHashMap.get(strArr[i27]);
            if (strB3.compareTo(fVar4 == null ? strB3 : fVar4.b()) >= 0 && strB3.compareTo(fVar7.b()) < 0) {
                break;
            }
            i26++;
            i27 += 2;
            fVar4 = fVar7;
        }
        this.f3743m = ((i26 < 0 ? i26 + 10 : i26) + (((((this.f3747q + (i26 < 0 ? i17 : 0)) % 5) + 1) * 2) % 10)) % 10;
        this.f3744n = ((i26 < 0 ? i26 + 12 : i26) + 2) % 12;
        f fVar8 = new f(fVar.f3760a, fVar.b, fVar.f3761c, 12, 0);
        int i28 = fVar8.f3760a;
        int i29 = fVar8.b;
        double d2 = ((((((((double) 0) * 1.0d) / 60.0d) + ((double) fVar8.f3763e)) / 60.0d) + ((double) fVar8.f3762d)) / 24.0d) + ((double) fVar8.f3761c);
        int i30 = ((i29 * 31) + (i28 * 372)) + ((int) d2) >= 588829 ? i17 : 0;
        if (i29 <= 2) {
            i29 += 12;
            i28--;
        }
        if (i30 != 0) {
            int i31 = (int) ((((double) i28) * 1.0d) / 100.0d);
            i4 = (2 - i31) + ((int) ((((double) i31) * 1.0d) / 4.0d));
        } else {
            i4 = 0;
        }
        int i32 = ((int) (((((double) (((int) (((double) (i28 + 4716)) * 365.25d)) + ((int) (((double) (i29 + 1)) * 30.6001d)))) + d2) + ((double) i4)) - 1524.5d)) - 11;
        int i33 = i32 % 10;
        this.f3737g = i33;
        int i34 = i32 % 12;
        this.f3738h = i34;
        this.f3741k = i33;
        this.f3742l = i34;
        StringBuilder sb = new StringBuilder();
        sb.append(i14 < 10 ? "0" : "");
        sb.append(i14);
        sb.append(":");
        sb.append(i15 < 10 ? "0" : "");
        sb.append(i15);
        String string = sb.toString();
        if (string.compareTo("23:00") >= 0 && string.compareTo("23:59") <= 0) {
            int i35 = i33 + 1;
            i33 = i35 >= 10 ? i33 - 9 : i35;
            int i36 = i34 + 1;
            i34 = i36 >= 12 ? i34 - 11 : i36;
        }
        this.f3739i = i33;
        this.f3740j = i34;
        StringBuilder sb2 = new StringBuilder();
        sb2.append(i14 < 10 ? "0" : "");
        sb2.append(i14);
        sb2.append(":");
        sb2.append(i15 < 10 ? "0" : "");
        sb2.append(i15);
        String string2 = sb2.toString();
        String[] strArr2 = n1.a.f3787a;
        i5 = 0;
        if (string2 != null) {
            string2 = string2.length() > 5 ? string2.substring(0, 5) : string2;
            int i37 = 1;
            int iShi = 1;
            while (i37 < 22) {
                StringBuilder sb3 = new StringBuilder();
                sb3.append(i37 < 10 ? "0" : "");
                sb3.append(i37);
                sb3.append(":00");
                if (string2.compareTo(sb3.toString()) >= 0) {
                    StringBuilder sb4 = new StringBuilder();
                    int i38 = i37 + 1;
                    sb4.append(i38 < 10 ? "0" : "");
                    sb4.append(i38);
                    sb4.append(":59");
                    if (string2.compareTo(sb4.toString()) <= 0) {
                        i5 = iShi;
                        break;
                    }
                }
                iShi++;
                i37 += 2;
            }
        }
        this.f = i5;
        this.f3736e = (((this.f3739i % 5) * 2) + i5) % 10;
    }

    public final String a() {
        return n1.a.f3790e[this.f3734c];
    }

    public final String b() {
        StringBuilder sb = new StringBuilder();
        int i2 = this.b;
        sb.append(i2 < 0 ? "闰" : "");
        sb.append(n1.a.f3789d[Math.abs(i2)]);
        return sb.toString();
    }

    public final String d() {
        String str = this.f3733a + "";
        StringBuilder sb = new StringBuilder();
        int length = str.length();
        for (int i2 = 0; i2 < length; i2++) {
            sb.append(n1.a.f3788c[str.charAt(i2) - '0']);
        }
        return sb.toString();
    }

    public final String toString() {
        return d() + "年" + b() + "月" + a();
    }
}
