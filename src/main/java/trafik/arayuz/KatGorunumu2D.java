package trafik.arayuz;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import trafik.model.Otopark;
import trafik.model.ParkYeri;

/** Katların düz görünümü: her kat bir satır, her yer bir kutu. Dolu yerin içi, rezerve yerin kenarı aracın rengindedir. */
class KatGorunumu2D extends KatGorunumu {
    private static final double YER_ENI = 32;
    private static final double YER_BOYU = 44;
    private static final double ARALIK = 6;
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
            katlar.add(new Label(Otopark.katAdi(kat)), 0, satir(kat));
        }
        for (int i = 0; i < otopark.getKapasite(); i++) {
            katlar.add(yerKutusu(otopark.getYer(i)), 1 + i % otopark.getKatKapasitesi(), satir(otopark.katNo(i)));
        }
    }

    /** Zemin kat en altta görünsün diye satırlar yukarıdan aşağı, katlar aşağıdan yukarı sayılır. */
    private int satir(int kat) {
        return otopark.getKatSayisi() - 1 - kat;
    }

    private static Rectangle yerKutusu(ParkYeri yer) {
        Rectangle kutu = new Rectangle(YER_ENI, YER_BOYU, zeminRengi(yer));
        kutu.setStrokeWidth(KENAR_KALINLIGI);
        kutu.setStroke(zeminRengi(yer));
        if (yer.rezerveMi()) {
            kutu.setStroke(Color.web(yer.getArac().getRenk()));
        } else if (yer.getArac() != null) {
            kutu.setFill(Color.web(yer.getArac().getRenk()));
        }
        return kutu;
    }
}
