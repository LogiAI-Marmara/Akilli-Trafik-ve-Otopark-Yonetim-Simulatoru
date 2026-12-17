package trafik.arayuz;

import java.util.List;

import javafx.scene.canvas.GraphicsContext;
import trafik.model.Insan;
import trafik.model.Nokta;

/** Parkta gezen insan: kapalı bir yolu (başladığı yere dönen köşeler) sabit hızla durmadan yürür. Süstür, modelde yoktur. */
class Gezgin {
    private final Insan insan;
    private final List<Nokta> yol;
    private final double yolBoyu;
    private final double hiz;
    private final double baslangic;      // yolun neresinden başladığı

    Gezgin(Insan insan, List<Nokta> yol, double hiz, double baslangic) {
        this.insan = insan;
        this.yol = yol;
        this.yolBoyu = Nokta.yolUzunlugu(yol);
        this.hiz = hiz;
        this.baslangic = baslangic;
    }

    /** sure: simülasyon süresi; simülasyon durunca gezgin de durur. */
    void ciz(GraphicsContext g, double sure) {
        InsanCizici.ciz(g, insan, Nokta.yolUzerinde(yol, (baslangic + hiz * sure) % yolBoyu));
    }
}
