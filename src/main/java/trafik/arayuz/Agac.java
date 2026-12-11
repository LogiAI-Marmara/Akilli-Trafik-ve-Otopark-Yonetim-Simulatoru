package trafik.arayuz;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Nokta;

/** Şehir parkındaki süs ağacı: gölge, koyu yeşil taç ve tacın üstünde açık yeşil bir parıltı. */
class Agac {
    private static final Color GOLGE = Color.web("#000000", 0.3);
    private static final Color TAC = Color.web("#1c3a28");
    private static final Color PARILTI = Color.web("#27503a");
    /** Gölge ağacın bu kadar sağına ve altına düşer. */
    private static final double GOLGE_KAYMASI = 2;
    /** Parıltının yarıçapı, tacın yarıçapının bu oranıdır. */
    private static final double PARILTI_ORANI = 0.55;
    /** Parıltı tacın ortasından yarıçapın bu oranı kadar yukarıdadır (ışık yukarıdan gelir). */
    private static final double PARILTI_YUKARI_KAYMASI = 0.15;

    private final Nokta merkez;
    private final double yaricap;

    Agac(Nokta merkez, double yaricap) {
        this.merkez = merkez;
        this.yaricap = yaricap;
    }

    void ciz(GraphicsContext g) {
        daire(g, GOLGE, merkez.getX() + GOLGE_KAYMASI, merkez.getY() + GOLGE_KAYMASI, yaricap);
        daire(g, TAC, merkez.getX(), merkez.getY(), yaricap);
        daire(g, PARILTI, merkez.getX(), merkez.getY() - yaricap * PARILTI_YUKARI_KAYMASI, yaricap * PARILTI_ORANI);
    }

    private static void daire(GraphicsContext g, Color renk, double x, double y, double r) {
        g.setFill(renk);
        g.fillOval(x - r, y - r, 2 * r, 2 * r);
    }
}
