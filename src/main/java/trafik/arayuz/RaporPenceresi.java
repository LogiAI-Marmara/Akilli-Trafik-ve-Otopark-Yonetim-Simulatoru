package trafik.arayuz;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import trafik.model.Donem;
import trafik.model.SarjKaydi;
import trafik.model.Simulasyon;
import trafik.model.Takvim;

/** Elektrikli araçların şarj harcama raporu: dönem seçimi, toplam, çubuk grafik ve harcama listesi. */
class RaporPenceresi extends Stage {
    private static final double GENISLIK = 720;
    private static final double YUKSEKLIK = 620;
    private static final double GRAFIK_YUKSEKLIGI = 260;
    private static final double CUBUK_ARALIGI = 4;

    private final Simulasyon simulasyon;
    private Donem donem;
    private final Label toplam = new Label();
    private final CategoryAxis dilimEkseni = new CategoryAxis();
    private final XYChart.Series<String, Number> harcama = new XYChart.Series<>();
    private final TableView<SarjKaydi> liste = new TableView<>();

    RaporPenceresi(Stage sahip, Simulasyon simulasyon) {
        this.simulasyon = simulasyon;
        initOwner(sahip);
        setTitle("Elektrikli Araç Şarj Raporu");

        ToggleButton[] donemler = new ToggleButton[Donem.values().length];
        for (Donem d : Donem.values()) {
            donemler[d.ordinal()] = new ToggleButton(d.getAd());
            donemler[d.ordinal()].setOnAction(e -> donemSec(d));
        }
        donemler[Donem.GUNLUK.ordinal()].setSelected(true);

        toplam.getStyleClass().add("kart-deger");
        BarChart<String, Number> grafik = new BarChart<>(dilimEkseni, new NumberAxis());
        grafik.setAnimated(false);
        grafik.setLegendVisible(false);
        grafik.setCategoryGap(CUBUK_ARALIGI);
        grafik.setMinHeight(GRAFIK_YUKSEKLIGI);
        grafik.setPrefHeight(GRAFIK_YUKSEKLIGI);
        dilimEkseni.setAnimated(false);
        grafik.getData().add(harcama);

        liste.getColumns().add(sutun("Zaman"));
        liste.getColumns().add(sutun("Araç"));
        liste.getColumns().add(sutun("Otopark"));
        liste.getColumns().add(sutun("Enerji"));
        liste.getColumns().add(sutun("Tutar"));
        liste.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        liste.setPlaceholder(new Label("Bu dönemde şarj olan araç yok."));
        VBox.setVgrow(liste, Priority.ALWAYS);

        VBox icerik = new VBox(10, KontrolPaneli.modSecici(donemler), toplam, grafik, liste);
        icerik.getStyleClass().add("panel");
        icerik.setPadding(new Insets(16));
        Scene sahne = new Scene(icerik, GENISLIK, YUKSEKLIK);
        sahne.getStylesheets().setAll(sahip.getScene().getStylesheets());
        setScene(sahne);
        donemSec(Donem.GUNLUK);
    }

    private static TableColumn<SarjKaydi, String> sutun(String ad) {
        TableColumn<SarjKaydi, String> s = new TableColumn<>(ad);
        s.setCellValueFactory(satir -> new ReadOnlyStringWrapper(hucre(ad, satir.getValue())));
        return s;
    }

    private static String hucre(String sutun, SarjKaydi k) {
        return switch (sutun) {
            case "Zaman" -> Takvim.kisaYazi(k.getZaman());
            case "Araç" -> k.getArac();
            case "Otopark" -> k.getOtopark();
            case "Enerji" -> String.format("%.1f kWh", k.getEnerji());
            default -> String.format("%.0f ₺", k.getTutar());
        };
    }

    private void donemSec(Donem d) {
        donem = d;
        guncelle();
    }

    /** Saniyede birkaç kez çağrılır: yeni harcamaları grafiğe ve listeye yansıtır. */
    void guncelle() {
        double sure = simulasyon.getSure();
        double[] toplamlar = simulasyon.getSarjGunlugu().dilimToplamlari(donem, sure);
        if (harcama.getData().size() != toplamlar.length) {          // dönem değişti ya da yeni ay başladı
            harcama.getData().clear();
            dilimEkseni.getCategories().clear();
            for (int i = 0; i < toplamlar.length; i++) {
                dilimEkseni.getCategories().add(donem.dilimAdi(i));
                harcama.getData().add(new XYChart.Data<>(donem.dilimAdi(i), 0));
            }
        }
        double tutar = 0;
        for (int i = 0; i < toplamlar.length; i++) {
            harcama.getData().get(i).setYValue(toplamlar[i]);
            tutar += toplamlar[i];
        }
        liste.getItems().setAll(simulasyon.getSarjGunlugu().donemdekiler(donem, sure));
        toplam.setText(String.format("%s: %,.0f ₺  ·  %.0f kWh  ·  %d şarj", donem.getAd(),
                tutar, tutar / SarjKaydi.BIRIM_UCRET, liste.getItems().size()));
    }
}
