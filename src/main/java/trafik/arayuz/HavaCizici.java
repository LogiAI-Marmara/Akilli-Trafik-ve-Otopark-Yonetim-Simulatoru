package trafik.arayuz;

import java.util.Random;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Harita;
import trafik.model.HavaDurumu;

/** Haritanın üstüne yağmur ya da kar çizer. Damlaların yeri bir kez rastgele seçilir, sonra zamanla aşağı kayar. */
class HavaCizici {
    private static final long TOHUM = 11;
    private static final int TANE_SAYISI = 320;
    private static final Color YAGMUR = Color.web("#9fc3e8", 0.45);
    private static final Color ISLAK_ZEMIN = Color.web("#0e2438", 0.28);
    private static final Color KAR = Color.web("#ffffff", 0.85);
    private static final Color KARLI_ZEMIN = Color.web("#dfe8f2", 0.16);
    /** Düşme hızı (birim/sn) ve damlanın boyu, kar tanesinin çapı. */
    private static final double YAGMUR_HIZI = 620;
    private static final double DAMLA_BOYU = 11;
    private static final double DAMLA_EGIMI = 3;
    private static final double KAR_HIZI = 55;
    private static final double TANE_CAPI = 2.6;
    /** Kar tanesi düşerken iki yana bu kadar salınır. */
    private static final double SALINIM = 6;

    private final double[] x = new double[TANE_SAYISI];
    private final double[] y = new double[TANE_SAYISI];

    HavaCizici() {
        Random r = new Random(TOHUM);
        for (int i = 0; i < TANE_SAYISI; i++) {
            x[i] = r.nextDouble() * Harita.GENISLIK;
            y[i] = r.nextDouble() * Harita.YUKSEKLIK;
        }
    }

    void ciz(GraphicsContext g, HavaDurumu hava, double zaman) {
        if (hava == HavaDurumu.YAGMURLU) {
            zeminiBoya(g, ISLAK_ZEMIN);
            g.setStroke(YAGMUR);
            g.setLineWidth(1);
            for (int i = 0; i < TANE_SAYISI; i++) {
                double yy = (y[i] + zaman * YAGMUR_HIZI) % Harita.YUKSEKLIK;
                g.strokeLine(x[i], yy, x[i] - DAMLA_EGIMI, yy + DAMLA_BOYU);
            }
        } else if (hava == HavaDurumu.KARLI) {
            zeminiBoya(g, KARLI_ZEMIN);
            g.setFill(KAR);
            for (int i = 0; i < TANE_SAYISI; i++) {
                double yy = (y[i] + zaman * KAR_HIZI) % Harita.YUKSEKLIK;
                g.fillOval(x[i] + Math.sin(zaman + i) * SALINIM, yy, TANE_CAPI, TANE_CAPI);
            }
        }
    }

    private static void zeminiBoya(GraphicsContext g, Color renk) {
        g.setFill(renk);
        g.fillRect(0, 0, Harita.GENISLIK, Harita.YUKSEKLIK);
    }
}
