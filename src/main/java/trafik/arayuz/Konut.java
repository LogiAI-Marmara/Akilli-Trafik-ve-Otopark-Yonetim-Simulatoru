package trafik.arayuz;

import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Ev: kiremit renkli beşik çatı, baca, açık renkli alçak cephe, birkaç pencere ve kapı. */
class Konut extends SusBinasi {
    static final double CEPHE_BOYU = 8;
    private static final Color[] CATILAR = {
        Color.web("#b4573f"), Color.web("#a04a37"), Color.web("#8a5a44"), Color.web("#c0714e"), Color.web("#75594f")
    };
    private static final Color[] CEPHELER = {
        Color.web("#e9dfc9"), Color.web("#dcd3c4"), Color.web("#e3c9a5"), Color.web("#d5dbd6")
    };
    private static final Color KAPI = Color.web("#5a3d2b");
    private static final Color BACA = Color.web("#6b4a3d");
    /** Çatının ışık alan arka yüzü ile öndeki koyu yüzü arasındaki ton farkı. */
    private static final double KOYU_YUZ = 0.82;
    private static final double SACAK = 1.2;
    private static final double BACA_BOYU = 3.5;
    private static final double KAPI_ENI = 3;
    /** Bir pencereye düşen cephe genişliği. */
    private static final double PENCERE_ARALIGI = 8;

    private final Color cati;
    private final Color cephe;
    private final boolean bacaSagda;

    Konut(Rectangle2D alan, Random r) {
        super(alan, CEPHE_BOYU, r);
        cati = CATILAR[r.nextInt(CATILAR.length)];
        cephe = CEPHELER[r.nextInt(CEPHELER.length)];
        bacaSagda = r.nextBoolean();
    }

    @Override
    protected void catiCiz(GraphicsContext g, Rectangle2D k) {
        double x = k.getMinX() - SACAK;
        double en = k.getWidth() + 2 * SACAK;
        double yari = k.getHeight() / 2;
        g.setFill(cati);
        g.fillRect(x, k.getMinY(), en, yari);
        g.setFill(cati.deriveColor(0, 1, KOYU_YUZ, 1));
        g.fillRect(x, k.getMinY() + yari, en, yari);
        g.setStroke(cati.brighter());
        g.setLineWidth(1);
        g.strokeLine(x, k.getMinY() + yari, x + en, k.getMinY() + yari);        // mahya
        g.setFill(BACA);
        double bacaX = bacaSagda ? k.getMaxX() - 2 * BACA_BOYU : k.getMinX() + BACA_BOYU;
        g.fillRect(bacaX, k.getMinY() + yari / 2 - BACA_BOYU / 2, BACA_BOYU, BACA_BOYU);
    }

    @Override
    protected void cepheCiz(GraphicsContext g, Rectangle2D k) {
        Cizim.kutu(g, k, cephe);
        // pencere sayısı çift olur: ortada kapı var
        pencereleriCiz(g, k, 1, 2 * Math.max(1, (int) (k.getWidth() / PENCERE_ARALIGI / 2)), 0.5);
        g.setFill(KAPI);
        g.fillRect(k.getMinX() + k.getWidth() / 2 - KAPI_ENI / 2, k.getMinY() + k.getHeight() * 0.3, KAPI_ENI, k.getHeight() * 0.7);
    }
}
