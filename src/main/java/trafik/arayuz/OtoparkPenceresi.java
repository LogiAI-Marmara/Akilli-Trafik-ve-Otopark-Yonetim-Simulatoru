package trafik.arayuz;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import trafik.model.Otopark;
import trafik.model.OtoparkKaydi;
import trafik.model.Simulasyon;
import trafik.model.Takvim;

/** Haritada tıklanan otoparkın penceresi: doluluk, kapat/aç düğmesi ve giriş-çıkış defteri. */
class OtoparkPenceresi extends Stage {
    private static final double GENISLIK = 520;
    private static final double YUKSEKLIK = 520;

    private final Otopark otopark;
    private final Label durum = new Label();
    private final Button kapatAc = new Button();
    private final TableView<OtoparkKaydi> defter = new TableView<>();

    OtoparkPenceresi(Stage sahip, Simulasyon simulasyon, Otopark otopark) {
        this.otopark = otopark;
        initOwner(sahip);
        setTitle(otopark.getAd() + " Otoparkı");

        durum.getStyleClass().add("kart-deger");
        durum.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(durum, Priority.ALWAYS);
        kapatAc.getStyleClass().add("dugme");
        kapatAc.setOnAction(e -> {
            simulasyon.otoparkDurumDegistir(otopark);
            guncelle();
        });

        Label baslik = new Label("GİRİŞ - ÇIKIŞ DEFTERİ");
        baslik.getStyleClass().add("bolum-basligi");
        defter.getColumns().add(sutun("Araç"));
        defter.getColumns().add(sutun("Giriş"));
        defter.getColumns().add(sutun("Çıkış"));
        defter.getColumns().add(sutun("Ücret"));
        defter.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        defter.setPlaceholder(new Label("Henüz giren araç yok."));
        VBox.setVgrow(defter, Priority.ALWAYS);

        VBox icerik = new VBox(10, new HBox(8, durum, kapatAc), baslik, defter);
        icerik.getStyleClass().add("panel");
        icerik.setPadding(new Insets(16));
        Scene sahne = new Scene(icerik, GENISLIK, YUKSEKLIK);
        sahne.getStylesheets().setAll(sahip.getScene().getStylesheets());
        setScene(sahne);
        guncelle();
    }

    /** Defterin bir sütunu; hücre yazısını sütunun adına göre hucre() verir. */
    private static TableColumn<OtoparkKaydi, String> sutun(String ad) {
        TableColumn<OtoparkKaydi, String> s = new TableColumn<>(ad);
        s.setCellValueFactory(satir -> new ReadOnlyStringWrapper(hucre(ad, satir.getValue())));
        return s;
    }

    private static String hucre(String sutun, OtoparkKaydi k) {
        return switch (sutun) {
            case "Araç" -> k.getArac();
            case "Giriş" -> Takvim.kisaYazi(k.getGiris());
            case "Çıkış" -> k.isIceride() ? "içeride" : Takvim.kisaYazi(k.getCikis());
            default -> String.format("%.0f ₺", k.getUcret());
        };
    }

    /** Saniyede birkaç kez çağrılır: pencere açıkken otoparktaki değişiklikleri gösterir. */
    void guncelle() {
        int iceride = otopark.iceridekiAraclar().size();
        durum.setText(iceride + " araç, " + (otopark.doluYerSayisi() - iceride) + " rezerve / " + otopark.getKapasite() + " yer"
                + (otopark.isKapali() ? "  (kapalı)" : "") + String.format("  ·  kasa %,.0f ₺", otopark.getGelir()));
        kapatAc.setText(otopark.isKapali() ? "Otoparkı aç" : "Otoparkı kapat");
        if (!defter.getItems().equals(otopark.getDefter())) {
            defter.getItems().setAll(otopark.getDefter());
        }
        defter.refresh();      // içerideki araç çıkınca satırın çıkış sütunu değişir
    }
}
