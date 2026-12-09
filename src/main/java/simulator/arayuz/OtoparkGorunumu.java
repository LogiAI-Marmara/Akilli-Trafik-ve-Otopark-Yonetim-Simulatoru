package simulator.arayuz;

import java.util.ArrayList;
import java.util.Locale;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import simulator.model.Arac;
import simulator.model.Otopark;

public class OtoparkGorunumu extends Pane {
    private static final int SATIRDAKI_YER = 10;
    private static final double YER_BOYUTU = 24;

    private ScrollPane kaydirma;
    private HBox kartlar;

    public OtoparkGorunumu() {
        kartlar = new HBox(16);
        kaydirma = new ScrollPane(kartlar);
        kaydirma.setFitToHeight(true);
        kaydirma.prefWidthProperty().bind(widthProperty());
        kaydirma.prefHeightProperty().bind(heightProperty());
        getChildren().add(kaydirma);
    }

    // Otopark kartlarını modeldeki duruma göre baştan çizer.
    public void guncelle(ArrayList<Otopark> otoparklar) {
        kartlar.getChildren().clear();
        for (int i = 0; i < otoparklar.size(); i++) {
            kartlar.getChildren().add(kartOlustur(otoparklar.get(i)));
        }
    }

    private VBox kartOlustur(Otopark o) {
        VBox kart = new VBox(8);
        kart.getStyleClass().add("kart");

        Label baslik = new Label(o.getAd());
        baslik.getStyleClass().add("bolum-basligi");

        GridPane izgara = new GridPane();
        izgara.setHgap(8);
        izgara.setVgap(8);
        for (int i = 0; i < o.getKapasite(); i++) {
            izgara.add(yerKutusu(o.getYer(i).getArac()), i % SATIRDAKI_YER, i / SATIRDAKI_YER);
        }

        int dolu = o.doluYerSayisi();
        int kapasite = o.getKapasite();
        double oran = (double) dolu / kapasite;

        ProgressBar cubuk = new ProgressBar(oran);
        cubuk.getStyleClass().add("doluluk-cubugu");
        cubuk.setMaxWidth(Double.MAX_VALUE);

        Label doluluk = new Label("Doluluk " + dolu + "/" + kapasite + " · %" + Math.round(oran * 100));
        Label gelir = new Label("Gelir " + String.format(Locale.forLanguageTag("tr-TR"), "%,.0f", o.getToplamGelir()) + " TL");
        HBox alt = new HBox(16, doluluk, gelir);
        alt.setAlignment(Pos.CENTER_LEFT);

        kart.getChildren().addAll(baslik, izgara, cubuk, alt);
        return kart;
    }

    // Boş yer içi boş kare; dolu yer araç tipinin sınıfıyla (arac-otomobil gibi) ve tip harfiyle çizilir.
    private Label yerKutusu(Arac a) {
        Label kutu = new Label();
        kutu.setMinSize(YER_BOYUTU, YER_BOYUTU);
        kutu.setPrefSize(YER_BOYUTU, YER_BOYUTU);
        kutu.setAlignment(Pos.CENTER);
        if (a == null) {
            kutu.getStyleClass().add("park-yeri-bos");
        } else {
            kutu.setText(a.tipAdi().substring(0, 1));
            kutu.getStyleClass().add("arac-" + a.tipAdi().toLowerCase(Locale.ENGLISH));
        }
        return kutu;
    }
}
