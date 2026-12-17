package trafik.arayuz;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Insan;
import trafik.model.Nokta;
import trafik.model.SacSekli;

/** Bir insanı üstten görünüşle çizer: gölgesi, kıyafetinin renginde omuzları, başı ve saçı. Renkler profilindekilerdir. */
class InsanCizici {
    private static final Color KENAR = Color.web("#1b1f24", 0.7);
    private static final double OMUZ_YARICAPI = 2.6;
    private static final double BAS_YARICAPI = 1.5;
    private static final double SAC_YARICAPI = 1.1;
    private static final double KENAR_PAYI = 0.5;

    static void ciz(GraphicsContext g, Insan i) {
        Nokta p = i.getKonum();
        Cizim.daire(g, new Nokta(p.getX() + 1, p.getY() + 1), OMUZ_YARICAPI, Cizim.GOLGE);
        Cizim.daire(g, p, OMUZ_YARICAPI + KENAR_PAYI, KENAR);
        Cizim.daire(g, p, OMUZ_YARICAPI, Color.web(i.getKiyafetRengi()));
        Cizim.daire(g, p, BAS_YARICAPI, Color.web(i.getTen()));
        if (i.getSacSekli() != SacSekli.KEL) {
            Cizim.daire(g, p, SAC_YARICAPI, Color.web(i.getSacRengi()));
        }
    }
}
