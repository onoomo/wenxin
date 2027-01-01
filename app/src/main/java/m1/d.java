package m1;

public final class d {

        public final int f3751a;
    public final int b;

        public final int f3752c;

        public final double f3753d;

    public d(int i2, int i3, int i4, double d2) {
        this.f3751a = i2;
        this.b = i3;
        this.f3752c = i4;
        this.f3753d = d2;
    }

    public final String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(this.f3751a);
        sb.append("年");
        int i2 = this.b;
        sb.append(i2 < 0 ? "闰" : "");
        sb.append(n1.a.f3789d[Math.abs(i2)]);
        sb.append("月(");
        sb.append(this.f3752c);
        sb.append("天)");
        return sb.toString();
    }
}
