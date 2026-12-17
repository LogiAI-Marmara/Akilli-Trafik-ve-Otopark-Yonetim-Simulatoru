package trafik.arayuz;

import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Süs binası: modelde yoktur, yalnızca çizilir. Kuşbakışından biraz güneyden bakılır: arkada çatı, önde (altta) cephe
 * görünür. Gölgeyi ve pencereleri bu sınıf çizer; çatı ve cephe her türde farklıdır.
 */
abstract class SusBinasi {
    private static final Color ISIKLI_PENCERE = Color.web("#ffdf8e");
    private static final Color CAM = Color.web("#6f95b3");
    private static final Color KARANLIK_PENCERE = Color.web("#252d37");
    /** Pencerelerin bu kadarında ışık yanar. */
    private static final double ISIK_ORANI = 0.35;
    /** Gölgenin sağa ve aşağı uzunluğu cephe boyunun bu oranıdır: yüksek binanın gölgesi uzundur. */
    private static final double GOLGE_ORANI = 0.45;

    private final Rectangle2D alan;
    private final double cepheBoyu;
    private final long pencereTohumu;     // hangi pencerelerin ışıklı olduğu her karede aynı kalsın

    protected SusBinasi(Rectangle2D alan, double cepheBoyu, Random r) {
        this.alan = alan;
        this.cepheBoyu = cepheBoyu;
        this.pencereTohumu = r.nextLong();
    }

    protected abstract void catiCiz(GraphicsContext g, Rectangle2D cati);

    protected abstract void cepheCiz(GraphicsContext g, Rectangle2D cephe, boolean elektrikVar);

    final void ciz(GraphicsContext g, boolean elektrikVar) {
        double golge = cepheBoyu * GOLGE_ORANI;
        g.setFill(Cizim.GOLGE);
        g.fillPolygon(new double[] {alan.getMinX(), alan.getMaxX(), alan.getMaxX() + golge, alan.getMaxX() + golge, alan.getMinX() + golge},
                new double[] {alan.getMaxY(), alan.getMinY(), alan.getMinY() + golge, alan.getMaxY() + golge, alan.getMaxY() + golge}, 5);
        double catiBoyu = alan.getHeight() - cepheBoyu;
        catiCiz(g, new Rectangle2D(alan.getMinX(), alan.getMinY(), alan.getWidth(), catiBoyu));
        cepheCiz(g, new Rectangle2D(alan.getMinX(), alan.getMinY() + catiBoyu, alan.getWidth(), cepheBoyu), elektrikVar);
    }

    /** Cepheye satir x sutun düzenli pencere çizer; pencereler hücrelerinin doluluk oranı kadar yer kaplar. */
    protected void pencereleriCiz(GraphicsContext g, Rectangle2D cephe, int satir, int sutun, double doluluk, boolean elektrikVar) {
        Random r = new Random(pencereTohumu);
        double en = cephe.getWidth() / sutun;
        double boy = cephe.getHeight() / satir;
        for (int i = 0; i < satir; i++) {
            for (int j = 0; j < sutun; j++) {
                boolean isikli = r.nextDouble() < ISIK_ORANI;
                g.setFill(!elektrikVar ? KARANLIK_PENCERE : isikli ? ISIKLI_PENCERE : CAM);
                g.fillRect(cephe.getMinX() + (j + (1 - doluluk) / 2) * en, cephe.getMinY() + (i + (1 - doluluk) / 2) * boy,
                        en * doluluk, boy * doluluk);
            }
        }
    }

    Rectangle2D getAlan() { return alan; }
}
