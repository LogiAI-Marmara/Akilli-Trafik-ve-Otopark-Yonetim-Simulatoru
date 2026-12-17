package trafik.model;

import java.util.List;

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

    /** Köşeleri verilen kırık çizginin uzunluğu. */
    public static double yolUzunlugu(List<Nokta> yol) {
        double toplam = 0;
        for (int i = 1; i < yol.size(); i++) {
            toplam += yol.get(i - 1).uzaklik(yol.get(i));
        }
        return toplam;
    }

    /** Köşeleri verilen kırık çizginin başından mesafe kadar ilerideki nokta; çizgi biterse son köşe. */
    public static Nokta yolUzerinde(List<Nokta> yol, double mesafe) {
        for (int i = 1; i < yol.size(); i++) {
            double parca = yol.get(i - 1).uzaklik(yol.get(i));
            if (mesafe < parca) {
                return yol.get(i - 1).arasinda(yol.get(i), mesafe / parca);
            }
            mesafe -= parca;
        }
        return yol.get(yol.size() - 1);
    }

    @Override
    public String toString() {
        return "(" + Math.round(x) + ", " + Math.round(y) + ")";
    }
}
