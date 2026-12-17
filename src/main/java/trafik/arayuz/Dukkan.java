package trafik.arayuz;

import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Dükkan: tek katlı, düz çatılı; cephesinde renkli çizgili tente ve altında geniş vitrin. */
class Dukkan extends SusBinasi {
    private static final double CEPHE_BOYU = 13;
    private static final Color[] CATILAR = {Color.web("#cdbb9b"), Color.web("#b9a78c"), Color.web("#c9c2b4"), Color.web("#a99a88")};
    private static final Color[] TENTELER = {
        Color.web("#c8402f"), Color.web("#2f7d5a"), Color.web("#2c62a8"), Color.web("#d98a1f"), Color.web("#8a3f7c")
    };
    private static final Color CEPHE = Color.web("#6a5b4e");
    private static final Color TENTE_BEYAZI = Color.web("#f4efe4");
    private static final double PARAPET = 1.5;
    /** Tentenin cephedeki payı ve bir çizgisinin genişliği. */
    private static final double TENTE_ORANI = 0.45;
    private static final double TENTE_CIZGISI = 4;
    private static final double VITRIN_ARALIGI = 12;

    private final Color cati;
    private final Color tente;

    Dukkan(Rectangle2D alan, Random r) {
        super(alan, CEPHE_BOYU, r);
        cati = CATILAR[r.nextInt(CATILAR.length)];
        tente = TENTELER[r.nextInt(TENTELER.length)];
    }

    @Override
    protected void catiCiz(GraphicsContext g, Rectangle2D k) {
        Cizim.kutu(g, k, cati.darker());
        Cizim.kutu(g, Cizim.genislet(k, -PARAPET), cati);
        // çatının yola yakın kenarında tente renginde tabela
        g.setFill(tente);
        g.fillRect(k.getMinX() + k.getWidth() * 0.2, k.getMaxY() - 4, k.getWidth() * 0.6, 3);
    }

    @Override
    protected void cepheCiz(GraphicsContext g, Rectangle2D k, boolean elektrikVar) {
        Cizim.kutu(g, k, CEPHE);
        double tenteBoyu = k.getHeight() * TENTE_ORANI;
        pencereleriCiz(g, new Rectangle2D(k.getMinX(), k.getMinY() + tenteBoyu, k.getWidth(), k.getHeight() - tenteBoyu),
                1, Math.max(1, (int) (k.getWidth() / VITRIN_ARALIGI)), 0.8, elektrikVar);
        boolean renkli = true;
        for (double x = k.getMinX(); x < k.getMaxX(); x += TENTE_CIZGISI) {
            g.setFill(renkli ? tente : TENTE_BEYAZI);
            g.fillRect(x, k.getMinY(), Math.min(TENTE_CIZGISI, k.getMaxX() - x), tenteBoyu);
            renkli = !renkli;
        }
    }
}
