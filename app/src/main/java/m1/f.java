package m1;

import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

public final class f {

        public static final TimeZone f3759g = TimeZone.getTimeZone("GMT+8");

        public final int f3760a;
    public final int b;

        public final int f3761c;

        public final int f3762d;

        public final int f3763e;
    public final int f;

    public f(double d2) {
        int i2;
        int i3;
        double d3 = d2 + 0.5d;
        int i4 = (int) d3;
        double d4 = i4;
        double d5 = d3 - d4;
        if (i4 >= 2299161) {
            int i5 = (int) ((d4 - 1867216.25d) / 36524.25d);
            i4 += (i5 + 1) - ((int) ((((double) i5) * 1.0d) / 4.0d));
        }
        int i6 = i4 + 1524;
        int i7 = (int) ((((double) i6) - 122.1d) / 365.25d);
        int i8 = i6 - ((int) (((double) i7) * 365.25d));
        int i9 = (int) ((((double) i8) * 1.0d) / 30.601d);
        int i10 = i8 - ((int) (((double) i9) * 30.601d));
        if (i9 > 13) {
            i2 = i9 - 13;
            i3 = i7 - 4715;
        } else {
            i2 = i9 - 1;
            i3 = i7 - 4716;
        }
        double d6 = d5 * 24.0d;
        int i11 = (int) d6;
        double d7 = (d6 - ((double) i11)) * 60.0d;
        int i12 = (int) d7;
        int iRound = (int) Math.round((d7 - ((double) i12)) * 60.0d);
        if (iRound > 59) {
            iRound -= 60;
            i12++;
        }
        if (i12 > 59) {
            i12 -= 60;
            i11++;
        }
        if (i11 > 23) {
            i11 -= 24;
            i10++;
        }
        this.f3760a = i3;
        this.b = i2;
        this.f3761c = i10;
        this.f3762d = i11;
        this.f3763e = i12;
        this.f = iRound;
    }

    public f(int i2, int i3, int i4, int i5, int i6) {
        if (1582 == i2 && 10 == i3 && i4 > 4 && i4 < 15) {
            throw new IllegalArgumentException(String.format("wrong solar year %d month %d day %d", Integer.valueOf(i2), Integer.valueOf(i3), Integer.valueOf(i4)));
        }
        if (i3 < 1 || i3 > 12) {
            throw new IllegalArgumentException(String.format("wrong month %d", Integer.valueOf(i3)));
        }
        if (i4 < 1) {
            throw new IllegalArgumentException(String.format("wrong day %d", Integer.valueOf(i4)));
        }
        int iB = n1.c.b(i2, i3);
        if (i4 > iB) {
            throw new IllegalArgumentException(String.format("only %d days in solar year %d month %d", Integer.valueOf(iB), Integer.valueOf(i2), Integer.valueOf(i3)));
        }
        if (i5 < 0 || i5 > 23) {
            throw new IllegalArgumentException(String.format("wrong hour %d", Integer.valueOf(i5)));
        }
        if (i6 < 0 || i6 > 59) {
            throw new IllegalArgumentException(String.format("wrong minute %d", Integer.valueOf(i6)));
        }
        this.f3760a = i2;
        this.b = i3;
        this.f3761c = i4;
        this.f3762d = i5;
        this.f3763e = i6;
        this.f = 0;
    }

    public f(Date date) {
        Calendar calendar = Calendar.getInstance(f3759g);
        calendar.setTime(date);
        calendar.set(14, 0);
        this.f3760a = calendar.get(1);
        this.b = calendar.get(2) + 1;
        this.f3761c = calendar.get(5);
        this.f3762d = calendar.get(11);
        this.f3763e = calendar.get(12);
        this.f = calendar.get(13);
    }

    public final String a() {
        return String.format("%04d-%02d-%02d", Integer.valueOf(this.f3760a), Integer.valueOf(this.b), Integer.valueOf(this.f3761c));
    }

    public final String b() {
        return a() + " " + String.format("%02d:%02d:%02d", Integer.valueOf(this.f3762d), Integer.valueOf(this.f3763e), Integer.valueOf(this.f));
    }

    public final String toString() {
        return a();
    }
}
