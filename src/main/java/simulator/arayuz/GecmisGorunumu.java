package simulator.arayuz;

import java.util.ArrayList;
import java.util.Locale;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import simulator.model.SimulasyonSonucu;
import simulator.veri.ParkKaydi;
import simulator.veri.VeriErisimException;
import simulator.veri.VeritabaniYoneticisi;

public class GecmisGorunumu extends VBox {
    private static final String YOK = "—";
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    private VeritabaniYoneticisi vt;
    private ArrayList<SimulasyonSonucu> sonuclar;
    private TableView<String[]> simulasyonTablosu;
    private TableView<String[]> parkTablosu;
    private Label parkBasligi;

    // Tablo satırı String dizisidir; sütun, dizinin kaçıncı elemanını göstereceğini bilir.
    private static class DiziSutunu implements Callback<TableColumn.CellDataFeatures<String[], String>, ObservableValue<String>> {
        private int sira;

        public DiziSutunu(int sira) {
            this.sira = sira;
        }

        public ObservableValue<String> call(TableColumn.CellDataFeatures<String[], String> veri) {
            return new SimpleStringProperty(veri.getValue()[sira]);
        }
    }

    public GecmisGorunumu(VeritabaniYoneticisi vt) {
        this.vt = vt;
        this.sonuclar = new ArrayList<SimulasyonSonucu>();
        setSpacing(16);

        simulasyonTablosu = tabloOlustur("Henüz kayıtlı simülasyon yok.",
                new String[] { "#", "Tarih", "Işık", "Gelen", "Park", "Geri", "Gelir (TL)", "Ort. bekleme", "Ort. doluluk" });
        parkTablosu = tabloOlustur("Bir simülasyon seçin.",
                new String[] { "Plaka", "Tip", "Otopark", "Giriş", "Çıkış", "Ücret (TL)" });

        Label baslik = new Label("KAYITLI SİMÜLASYONLAR");
        baslik.getStyleClass().add("bolum-basligi");
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        Button yenile = new Button("Yenile");
        yenile.getStyleClass().add("buton-ikincil");
        yenile.setOnAction(e -> yenile());
        HBox ust = new HBox(8, baslik, bosluk, yenile);
        ust.setAlignment(Pos.CENTER_LEFT);

        parkBasligi = new Label("PARK KAYITLARI");
        parkBasligi.getStyleClass().add("bolum-basligi");

        VBox simulasyonKarti = kartOlustur(ust, simulasyonTablosu);
        VBox parkKarti = kartOlustur(parkBasligi, parkTablosu);
        simulasyonKarti.prefHeightProperty().bind(heightProperty().multiply(0.55));
        parkKarti.prefHeightProperty().bind(heightProperty().multiply(0.45));
        getChildren().addAll(simulasyonKarti, parkKarti);

        simulasyonTablosu.getSelectionModel().selectedIndexProperty().addListener((gozlem, eski, yeni) -> parkKayitlariniGoster());
        yenile();
    }

    private VBox kartOlustur(Node baslik, TableView<String[]> tablo) {
        VBox.setVgrow(tablo, Priority.ALWAYS);
        VBox kart = new VBox(8, baslik, tablo);
        kart.getStyleClass().add("kart");
        return kart;
    }

    private TableView<String[]> tabloOlustur(String bosMesaj, String[] basliklar) {
        TableView<String[]> tablo = new TableView<String[]>();
        tablo.setPlaceholder(new Label(bosMesaj));
        tablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        for (int i = 0; i < basliklar.length; i++) {
            TableColumn<String[], String> sutun = new TableColumn<String[], String>(basliklar[i]);
            sutun.setCellValueFactory(new DiziSutunu(i));
            sutun.setSortable(false);
            tablo.getColumns().add(sutun);
        }
        return tablo;
    }

    // Tabloyu veritabanından yeniden okur.
    public void yenile() {
        if (vt == null) {
            return;
        }
        try {
            sonuclar = vt.gecmisiGetir();
        } catch (VeriErisimException e) {
            hataGoster(e);
            return;
        }
        simulasyonTablosu.getItems().clear();
        for (int i = 0; i < sonuclar.size(); i++) {
            SimulasyonSonucu s = sonuclar.get(i);
            simulasyonTablosu.getItems().add(new String[] {
                    String.valueOf(s.getId()),
                    s.getTarih(),
                    s.getIsikTipi(),
                    String.valueOf(s.getGelenArac()),
                    String.valueOf(s.getParkEden()),
                    String.valueOf(s.getGeriCevrilen()),
                    String.format(TR, "%,.0f", s.getToplamGelir()),
                    String.format(TR, "%.1f", s.getOrtalamaBekleme()),
                    "%" + Math.round(s.getOrtalamaDoluluk() * 100) });
        }
        parkKayitlariniGoster();
    }

    // H'de seçili simülasyonun park kayıtlarını I'ya yazar; seçim yoksa I boş kalır.
    private void parkKayitlariniGoster() {
        parkTablosu.getItems().clear();
        int secili = simulasyonTablosu.getSelectionModel().getSelectedIndex();
        if (secili < 0 || secili >= sonuclar.size()) {
            parkBasligi.setText("PARK KAYITLARI");
            return;
        }
        int id = sonuclar.get(secili).getId();
        parkBasligi.setText("PARK KAYITLARI — Simülasyon #" + id);
        ArrayList<ParkKaydi> kayitlar;
        try {
            kayitlar = vt.parkKayitlariniGetir(id);
        } catch (VeriErisimException e) {
            hataGoster(e);
            return;
        }
        for (int i = 0; i < kayitlar.size(); i++) {
            ParkKaydi k = kayitlar.get(i);
            String cikis = YOK;
            if (k.getCikisAdimi() != null) {
                cikis = String.valueOf(k.getCikisAdimi());
            }
            String ucret = YOK;
            if (k.getUcret() != null) {
                ucret = String.format(TR, "%,.0f", k.getUcret());
            }
            parkTablosu.getItems().add(new String[] {
                    k.getPlaka(), k.getAracTipi(), k.getOtopark(),
                    String.valueOf(k.getGirisAdimi()), cikis, ucret });
        }
    }

    private void hataGoster(VeriErisimException e) {
        Alert uyari = new Alert(Alert.AlertType.ERROR, e.getMessage());
        uyari.setHeaderText("Veritabanı hatası");
        uyari.showAndWait();
    }
}
