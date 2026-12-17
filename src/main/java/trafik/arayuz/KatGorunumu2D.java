package trafik.arayuz;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import trafik.model.Otopark;
import trafik.model.ParkYeri;

/**
 * Katların düz görünümü: her kat karşılıklı iki sıra kutudur, arası koridordur. Dolu yerin içi aracın renginde,
 * rezerve yerin kenarı amber olur.
 */
class KatGorunumu2D extends KatGorunumu {
    private static final Color BOS_YER = Color.web("#3a4450");
    private static final double YER_ENI = 30;
    private static final double YER_BOYU = 34;
    private static final double ARALIK = 5;
    /** İki sıranın arasındaki koridor. */
    private static final double KORIDOR = 16;
    private static final double KENAR_KALINLIGI = 3;

    private final GridPane katlar = new GridPane();

    KatGorunumu2D(Otopark otopark) {
        super(otopark);
        katlar.setHgap(ARALIK);
        katlar.setVgap(ARALIK);
        katlar.setAlignment(Pos.CENTER);
        getChildren().add(katlar);
    }

    @Override
    void guncelle() {
        katlar.getChildren().clear();
        for (int kat = 0; kat < otopark.getKatSayisi(); kat++) {
            katlar.add(new Label(Otopark.katAdi(kat)), 0, satir(kat), 1, 2);
            if (kat + 1 < otopark.getKatSayisi()) {
                katlar.add(new Label("rampa ↑"), 1 + otopark.siraBoyu(), satir(kat), 1, 2);
            }
            if (kat > 0) {
                katlar.add(new Label("rampa ↓"), 2 + otopark.siraBoyu(), satir(kat), 1, 2);
            }
        }
        for (int i = 0; i < otopark.getKapasite(); i++) {
            Rectangle kutu = yerKutusu(otopark.getYer(i));
            if (otopark.uzakSiradaMi(i)) {
                GridPane.setMargin(kutu, new Insets(0, 0, KORIDOR, 0));
            }
            katlar.add(kutu, 1 + i % otopark.getKatKapasitesi() % otopark.siraBoyu(),
                    satir(otopark.katNo(i)) + (otopark.uzakSiradaMi(i) ? 0 : 1));
        }
    }

    /** Katın üst satırı; zemin kat en altta görünsün diye katlar aşağıdan yukarı sayılır. */
    private int satir(int kat) {
        return 2 * (otopark.getKatSayisi() - 1 - kat);
    }

    private static Rectangle yerKutusu(ParkYeri yer) {
        Color zemin = switch (yer.getTip()) {
            case NORMAL -> BOS_YER;
            case ENGELLI -> Cizim.ENGELLI_MAVISI;
            case SARJ -> Cizim.SARJ_YESILI;
        };
        Rectangle kutu = new Rectangle(YER_ENI, YER_BOYU, zemin);
        kutu.setStrokeWidth(KENAR_KALINLIGI);
        kutu.setStroke(yer.rezerveMi() ? Cizim.AMBER : zemin);
        if (yer.getArac() != null && !yer.rezerveMi()) {
            kutu.setFill(Color.web(yer.getArac().getRenk()));
        }
        return kutu;
    }
}
