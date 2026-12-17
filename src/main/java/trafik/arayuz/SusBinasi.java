package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Nokta;

/** Süs binası: gölgeli bir dikdörtgen ve üzerinde birkaç yanan pencere. Modelde yoktur, yalnızca çizilir. */
class SusBinasi {
    private static final Color KOYU = Color.web("#202833");
    private static final Color ACIK = Color.web("#2e3947");
    private static final Color GOLGE = Color.web("#000000", 0.35);
    private static final Color SICAK_PENCERE = Color.web("#f2c46b", 0.75);
    private static final Color SOGUK_PENCERE = Color.web("#9fc3e8", 0.5);
    /** Gölge binanın bu kadar sağına ve altına düşer. */
    private static final double GOLGE_KAYMASI = 3;
    /** Çatının kenarındaki açık renkli çerçevenin kalınlığı. */
    private static final double CATI_KENARI = 2;
    /** Kare pencerenin bir kenarı. */
    static final double PENCERE_BOYU = 2.2;

    private final Rectangle2D alan;
    private final Color renk;
    private final List<Nokta> sicakPencereler = new ArrayList<>();
    private final List<Nokta> sogukPencereler = new ArrayList<>();

    /** ton: 0 ise en koyu, 1 ise en açık renk. */
    SusBinasi(Rectangle2D alan, double ton) {
        this.alan = alan;
        this.renk = KOYU.interpolate(ACIK, ton);
    }

    /** Pencereyi sol üst köşesi p olacak şekilde ekler; sıcak pencere sarı, soğuk pencere mavi yanar. */
    void pencereEkle(Nokta p, boolean sicak) {
        if (sicak) {
            sicakPencereler.add(p);
        } else {
            sogukPencereler.add(p);
        }
    }

    void ciz(GraphicsContext g, boolean elektrikVar) {
        g.setFill(GOLGE);
        g.fillRect(alan.getMinX() + GOLGE_KAYMASI, alan.getMinY() + GOLGE_KAYMASI, alan.getWidth(), alan.getHeight());
        g.setFill(renk);
        g.fillRect(alan.getMinX(), alan.getMinY(), alan.getWidth(), alan.getHeight());
        g.setFill(renk.brighter().deriveColor(0, 1, 1, 0.25));
        g.fillRect(alan.getMinX() + CATI_KENARI, alan.getMinY() + CATI_KENARI,
                alan.getWidth() - 2 * CATI_KENARI, alan.getHeight() - 2 * CATI_KENARI);
        if (elektrikVar) {
            pencereleriCiz(g, sicakPencereler, SICAK_PENCERE);
            pencereleriCiz(g, sogukPencereler, SOGUK_PENCERE);
        }
    }

    private void pencereleriCiz(GraphicsContext g, List<Nokta> pencereler, Color renk) {
        g.setFill(renk);
        for (Nokta p : pencereler) {
            g.fillRect(p.getX(), p.getY(), PENCERE_BOYU, PENCERE_BOYU);
        }
    }

    Rectangle2D getAlan() { return alan; }
}
