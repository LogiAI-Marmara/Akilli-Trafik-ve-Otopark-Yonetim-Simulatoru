package trafik.arayuz;

import java.util.List;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import trafik.model.AcilArac;
import trafik.model.Arac;
import trafik.model.Eylem;
import trafik.model.Insan;

/** Seçilen insanın ya da araçtakilerin profil kartları: piksel resim, ad, yaptığı iş ve sözü. Araçta önce sürücü gelir. */
class ProfilKutusu extends VBox {
    private static final double YAZI_GENISLIGI = 200;

    private List<Insan> gosterilen = List.of();   // kartlar bunlar ve bu iş için kuruldu
    private Eylem gosterilenEylem;

    ProfilKutusu() {
        super(8);
        getStyleClass().add("balon");
        // boşken yer kaplamasın
        managedProperty().bind(visibleProperty());
    }

    /** Aracın içindekileri gösterir; araçta kimse yoksa (park edip indilerse) kutu görünmez. */
    void aracGoster(Arac a) {
        goster(a.getInsanlar(), a);
    }

    void insanGoster(Insan i) {
        goster(List.of(i), null);
    }

    /** Kartları yalnızca kişiler ya da yaptıkları iş değişince yeniden kurar. arac: içinde oldukları araç; yürüyorlarsa null. */
    private void goster(List<Insan> kisiler, Arac arac) {
        setVisible(!kisiler.isEmpty());
        if (kisiler.isEmpty() || kisiler.equals(gosterilen) && kisiler.get(0).getEylem() == gosterilenEylem) {
            return;
        }
        gosterilen = List.copyOf(kisiler);
        gosterilenEylem = kisiler.get(0).getEylem();
        getChildren().clear();
        for (Insan i : gosterilen) {
            String gorev = "";
            if (arac != null) {
                gorev = i == gosterilen.get(0) ? "Sürücü  ·  " : arac instanceof AcilArac ? "Görevli  ·  " : "Yolcu  ·  ";
            }
            getChildren().add(kart(i, gorev + i.getEylem().getAd()));
        }
    }

    private static HBox kart(Insan i, String altYazi) {
        Label ad = new Label(i.getAd());
        ad.getStyleClass().add("balon-baslik");
        Label alt = new Label(altYazi);
        alt.getStyleClass().add("profil-is");
        Label soz = new Label("“" + i.getSoz() + "”");
        soz.setWrapText(true);
        soz.setPrefWidth(YAZI_GENISLIGI);
        HBox kart = new HBox(10, new ProfilResmi(i), new VBox(1, ad, alt, soz));
        kart.setAlignment(Pos.CENTER_LEFT);
        return kart;
    }
}
