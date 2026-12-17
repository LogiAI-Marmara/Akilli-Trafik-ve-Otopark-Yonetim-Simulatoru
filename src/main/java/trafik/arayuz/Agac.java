package trafik.arayuz;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Nokta;

/** Süs ağacı: gölge, yeşil taç ve tacın ışık alan tarafında açık yeşil bir parıltı. */
class Agac {
    private static final Color[] TACLAR = {Color.web("#3f6e35"), Color.web("#4b7d3b"), Color.web("#35633a"), Color.web("#5a8440")};
    /** Gölge ağacın bu oranda sağına ve altına düşer. */
    private static final double GOLGE_KAYMASI = 0.35;
    private static final double PARILTI_ORANI = 0.55;
    private static final double PARILTI_KAYMASI = 0.25;

    private final Nokta merkez;
    private final double yaricap;
    private final Color tac;

    /** ton: 0 ile 1 arası; hangi yeşil olduğunu seçer. */
    Agac(Nokta merkez, double yaricap, double ton) {
        this.merkez = merkez;
        this.yaricap = yaricap;
        this.tac = TACLAR[(int) (ton * TACLAR.length)];
    }

    void ciz(GraphicsContext g) {
        Cizim.daire(g, kaydir(GOLGE_KAYMASI), yaricap, Cizim.GOLGE);
        Cizim.daire(g, merkez, yaricap, tac);
        Cizim.daire(g, kaydir(-PARILTI_KAYMASI), yaricap * PARILTI_ORANI, tac.brighter());
    }

    private Nokta kaydir(double oran) {
        return new Nokta(merkez.getX() + yaricap * oran, merkez.getY() + yaricap * oran);
    }

    Nokta getMerkez() { return merkez; }
}
