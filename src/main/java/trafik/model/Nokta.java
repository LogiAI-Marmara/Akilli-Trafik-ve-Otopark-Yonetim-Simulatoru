package trafik.model;

/** Haritadaki bir nokta (x sağa, y aşağı doğru büyür). Değiştirilemez. */
public class Nokta {
    private final double x;
    private final double y;

    public Nokta(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() { return x; }
    public double getY() { return y; }

    public double uzaklik(Nokta diger) {
        return Math.hypot(diger.x - x, diger.y - y);
    }

    /** Bu noktadan digerine doğru t oranında (0 = bu nokta, 1 = diğer nokta) giden ara nokta. */
    public Nokta arasinda(Nokta diger, double t) {
        return new Nokta(x + (diger.x - x) * t, y + (diger.y - y) * t);
    }

    /** İkinci dereceden Bezier eğrisi: a'dan b'ye, kontrol noktasına doğru bükülerek gider. */
    public static Nokta egri(Nokta a, Nokta kontrol, Nokta b, double t) {
        Nokta ilk = a.arasinda(kontrol, t);
        Nokta ikinci = kontrol.arasinda(b, t);
        return ilk.arasinda(ikinci, t);
    }

    @Override
    public String toString() {
        return "(" + Math.round(x) + ", " + Math.round(y) + ")";
    }
}
