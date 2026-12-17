package trafik.arayuz;

import java.util.Random;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.HavaDurumu;

/** Ekranın üstüne yağmur ya da kar çizer (yakınlaştırmadan etkilenmez). Damlaların yeri bir kez seçilir, zamanla aşağı kayar. */
class HavaCizici {
    private static final long TOHUM = 11;
    private static final int TANE_SAYISI = 420;
    private static final Color YAGMUR = Color.web("#dcebfa", 0.55);
    private static final Color ISLAK_ZEMIN = Color.web("#14283c", 0.38);
    private static final Color KAR = Color.web("#ffffff", 0.95);
    private static final Color KARLI_ZEMIN = Color.web("#eef3f9", 0.42);
    /** Düşme hızı (piksel/sn) ve damlanın boyu, kar tanesinin çapı. */
    private static final double YAGMUR_HIZI = 620;
    private static final double DAMLA_BOYU = 12;
    private static final double DAMLA_EGIMI = 3;
    private static final double KAR_HIZI = 55;
    private static final double TANE_CAPI = 3;
    /** Kar tanesi düşerken iki yana bu kadar salınır. */
    private static final double SALINIM = 6;

    private final double[] x = new double[TANE_SAYISI];      // ekranın oranı olarak (0-1)
    private final double[] y = new double[TANE_SAYISI];

    HavaCizici() {
        Random r = new Random(TOHUM);
        for (int i = 0; i < TANE_SAYISI; i++) {
            x[i] = r.nextDouble();
            y[i] = r.nextDouble();
        }
    }

    void ciz(GraphicsContext g, HavaDurumu hava, double genislik, double yukseklik, double zaman) {
        if (hava == HavaDurumu.ACIK) {
            return;
        }
        boolean yagmur = hava == HavaDurumu.YAGMURLU;
        g.setFill(yagmur ? ISLAK_ZEMIN : KARLI_ZEMIN);
        g.fillRect(0, 0, genislik, yukseklik);
        g.setStroke(YAGMUR);
        g.setLineWidth(1);
        g.setFill(KAR);
        for (int i = 0; i < TANE_SAYISI; i++) {
            double xx = x[i] * genislik;
            double yy = (y[i] * yukseklik + zaman * (yagmur ? YAGMUR_HIZI : KAR_HIZI)) % yukseklik;
            if (yagmur) {
                g.strokeLine(xx, yy, xx - DAMLA_EGIMI, yy + DAMLA_BOYU);
            } else {
                g.fillOval(xx + Math.sin(zaman + i) * SALINIM, yy, TANE_CAPI, TANE_CAPI);
            }
        }
    }
}
