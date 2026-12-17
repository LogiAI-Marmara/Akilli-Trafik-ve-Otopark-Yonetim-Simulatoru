package trafik.arayuz;

import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Ofis: yüksek cephede kat kat camlar, kenarı parapetli düz çatı ve üstünde klima üniteleri. */
class Ofis extends SusBinasi {
    /** Bir katın cephedeki yüksekliği ve bir pencereye düşen cephe genişliği. */
    private static final double KAT_BOYU = 5.5;
    private static final double PENCERE_ARALIGI = 6;
    private static final int EN_AZ_KAT = 3;
    private static final int EN_FAZLA_KAT = 6;
    private static final Color[] CATILAR = {Color.web("#b9bfc4"), Color.web("#a3abb3"), Color.web("#c9c6be")};
    private static final Color[] CEPHELER = {Color.web("#4d6577"), Color.web("#5b6670"), Color.web("#3f5568")};
    private static final Color KLIMA = Color.web("#7d868e");
    private static final double PARAPET = 2;
    private static final double KLIMA_BOYU = 6;

    private final int kat;
    private final Color cati;
    private final Color cephe;

    Ofis(Rectangle2D alan, Random r) {
        this(alan, EN_AZ_KAT + r.nextInt(EN_FAZLA_KAT - EN_AZ_KAT + 1), r);
    }

    private Ofis(Rectangle2D alan, int kat, Random r) {
        super(alan, Math.min(kat * KAT_BOYU, alan.getHeight() / 2), r);
        this.kat = kat;
        cati = CATILAR[r.nextInt(CATILAR.length)];
        cephe = CEPHELER[r.nextInt(CEPHELER.length)];
    }

    @Override
    protected void catiCiz(GraphicsContext g, Rectangle2D k) {
        Cizim.kutu(g, k, cati.brighter());
        Cizim.kutu(g, Cizim.genislet(k, -PARAPET), cati);
        for (double x = k.getMinX() + KLIMA_BOYU; x + 2 * KLIMA_BOYU < k.getMaxX(); x += 2.5 * KLIMA_BOYU) {
            double y = k.getMinY() + k.getHeight() / 2 - KLIMA_BOYU / 2;
            g.setFill(Cizim.GOLGE);
            g.fillRect(x + 1, y + 1, KLIMA_BOYU, KLIMA_BOYU);
            g.setFill(KLIMA);
            g.fillRect(x, y, KLIMA_BOYU, KLIMA_BOYU);
        }
    }

    @Override
    protected void cepheCiz(GraphicsContext g, Rectangle2D k, boolean elektrikVar) {
        Cizim.kutu(g, k, cephe);
        pencereleriCiz(g, k, kat, (int) (k.getWidth() / PENCERE_ARALIGI), 0.7, elektrikVar);
    }
}
