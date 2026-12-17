package trafik.arayuz;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Insan;
import trafik.model.Nokta;

/** Bir insanı üstten görünüşle çizer: kıyafetinin renginde omuzlar ve üstünde başı. */
class InsanCizici {
    private static final Color TEN = Color.web("#f0c9a4");
    private static final Color GOLGE = Color.web("#000000", 0.5);
    private static final double OMUZ_YARICAPI = 2.6;
    private static final double BAS_YARICAPI = 1.4;
    private static final double GOLGE_PAYI = 0.8;

    static void ciz(GraphicsContext g, Insan i, Nokta p) {
        daire(g, p, OMUZ_YARICAPI + GOLGE_PAYI, GOLGE);
        daire(g, p, OMUZ_YARICAPI, Color.web(i.getRenk()));
        daire(g, p, BAS_YARICAPI, TEN);
    }

    private static void daire(GraphicsContext g, Nokta p, double r, Color renk) {
        g.setFill(renk);
        g.fillOval(p.getX() - r, p.getY() - r, 2 * r, 2 * r);
    }
}
