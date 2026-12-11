package simulator.arayuz;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Locale;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import simulator.model.AdimRaporu;
import simulator.model.AkilliKontrolcu;
import simulator.model.Ayarlar;
import simulator.model.Kavsak;
import simulator.model.Otopark;
import simulator.model.IsikKontrolcusu;
import simulator.model.SabitKontrolcu;
import simulator.model.Simulasyon;
import simulator.model.SimulasyonSonucu;
import simulator.veri.KavsakKaydi;
import simulator.veri.VeriErisimException;
import simulator.veri.VeritabaniYoneticisi;

public class UygulamaFx extends Application {
    private static final Locale TR = Locale.forLanguageTag("tr-TR");
    private static final String[] AYAR_ETIKETLERI = {
        "Seed", "Otopark sayısı", "Park yeri", "Yeşil süresi", "Geçiş kapasitesi",
        "Gelme olasılığı", "Min park süresi", "Max park süresi", "Toplam adım"
    };
    private static final int EN_FAZLA_KAVSAK = 4;
    private static final double KAVSAK_EN_AZ_GENISLIK = 440;
    private static final String[] ISTATISTIK_ETIKETLERI = {
        "Gelen araç", "Park eden", "Geri çevrilen", "Toplam gelir", "Ort. bekleme", "Anlık doluluk"
    };

    private VeritabaniYoneticisi vt;
    private Simulasyon sim;
    private Ayarlar ayarlar;
    private Timeline zamanlayici;
    private boolean oynuyor = false;
    private String bitisMetni = null;

    private ArrayList<Double> ekKavsakOlasiliklari = new ArrayList<Double>();
    private ArrayList<KavsakGorunumu> kavsakGorunumleri = new ArrayList<KavsakGorunumu>();
    private HBox kavsakSirasi = new HBox(16);
    private OtoparkGorunumu otoparkGorunumu = new OtoparkGorunumu();
    private GrafikGorunumu grafikGorunumu = new GrafikGorunumu();
    private GecmisGorunumu gecmisGorunumu;

    private Label sagBaslik = new Label();
    private Button birAdimButonu = new Button("1 Adım");
    private Button onAdimButonu = new Button("10 Adım");
    private Button oynatButonu = new Button("Oynat");
    private Button sifirlaButonu = new Button("Sıfırla");
    private Button karsilastirButonu = new Button("Karşılaştır");
    private Button kavsakEkleButonu = new Button("Kavşak Ekle");
    private Button kavsakKaldirButonu = new Button("Kavşağı Kaldır");
    private Button uygulaButonu = new Button("Uygula");
    private ComboBox<String> isikTipiKutusu = new ComboBox<String>();
    private TextField[] ayarKutulari = new TextField[9];
    private Slider[] kaydiricilar = new Slider[9];
    private Scene scene;
    private boolean koyuTema = false;
    private Button temaButonu = new Button("Koyu tema");
    private Label[] istatistikDegerleri = new Label[6];
    private ListView<String> gunluk = new ListView<String>();

    public void start(Stage sahne) {
        try {
            Path klasor = Paths.get(System.getProperty("user.home"), "AkilliTrafik");
            Files.createDirectories(klasor);
            vt = new VeritabaniYoneticisi(klasor.resolve("simulator.db").toString());
            ayarlar = vt.sonAyarlariGetir();
            ArrayList<KavsakKaydi> kayitlar = vt.kavsaklariGetir();
            for (int i = 0; i < kayitlar.size() && i < EN_FAZLA_KAVSAK - 1; i++) {
                double olasilik = kayitlar.get(i).getGelmeOlasiligi();
                if (olasilik >= 0.0 && olasilik <= 1.0) {
                    ekKavsakOlasiliklari.add(olasilik);
                }
            }
        } catch (Exception e) {
            hataGoster("Veritabanı açılamadı: " + e.getMessage());
            vt = null;
        }
        if (ayarlar == null) {
            ayarlar = new Ayarlar();
        }

        gecmisGorunumu = new GecmisGorunumu(vt);
        gecmisGorunumu.yenile();

        zamanlayici = new Timeline(new KeyFrame(Duration.millis(500), e -> birAdim()));
        zamanlayici.setCycleCount(Timeline.INDEFINITE);

        BorderPane kok = new BorderPane();
        kok.setTop(baslikCubugu());
        kok.setCenter(sekmeler());

        yeniSimulasyon(ayarlar);

        scene = new Scene(kok, 1280, 800);
        scene.getStylesheets().add(getClass().getResource("/simulator/arayuz/stil.css").toExternalForm());
        sahne.setTitle("Akıllı Trafik ve Otopark Simülatörü");
        sahne.setMinWidth(1100);
        sahne.setMinHeight(700);
        sahne.setScene(scene);
        sahne.show();
    }

    public void stop() {
        zamanlayici.stop();
        if (vt != null) {
            vt.kapat();
        }
    }

    // ---------- Pencere kurulumu ----------

    private HBox baslikCubugu() {
        Label ad = new Label("Akıllı Trafik ve Otopark Simülatörü");
        ad.setId("baslik-yazisi");
        sagBaslik.setId("baslik-bilgi");
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);

        temaButonu.getStyleClass().add("buton-ikincil");
        temaButonu.setOnAction(e -> temaDegistir());

        HBox cubuk = new HBox(16, ad, bosluk, temaButonu, sagBaslik);
        cubuk.getStyleClass().add("baslik-cubugu");
        cubuk.setMinHeight(48);
        cubuk.setPrefHeight(48);
        cubuk.setMaxHeight(48);
        return cubuk;
    }

    private void temaDegistir() {
        String koyuDosya = getClass().getResource("/simulator/arayuz/stil-koyu.css").toExternalForm();
        koyuTema = !koyuTema;
        if (koyuTema) {
            scene.getStylesheets().add(koyuDosya);
        } else {
            scene.getStylesheets().remove(koyuDosya);
        }
        temaButonu.setText(koyuTema ? "Açık tema" : "Koyu tema");
    }

    private TabPane sekmeler() {
        Tab simulasyonSekmesi = new Tab("Simülasyon", simulasyonSekmesi());
        Tab grafikSekmesi = new Tab("Grafikler", grafikGorunumu);
        Tab gecmisSekmesi = new Tab("Geçmiş", gecmisGorunumu);
        simulasyonSekmesi.setClosable(false);
        grafikSekmesi.setClosable(false);
        gecmisSekmesi.setClosable(false);
        return new TabPane(simulasyonSekmesi, grafikSekmesi, gecmisSekmesi);
    }

    private BorderPane simulasyonSekmesi() {
        VBox simAlani = new VBox();
        // Kavşaklar yan yana dizilir; sığmazsa otopark kartlarındaki gibi yatay kaydırma çıkar.
        ScrollPane kavsakAlani = new ScrollPane(kavsakSirasi);
        kavsakAlani.setFitToWidth(true);
        kavsakAlani.setFitToHeight(true);
        kavsakAlani.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        kavsakAlani.setMinSize(0, 0);
        otoparkGorunumu.setMinSize(0, 0);
        kavsakAlani.prefHeightProperty().bind(simAlani.heightProperty().multiply(0.55));
        otoparkGorunumu.prefHeightProperty().bind(simAlani.heightProperty().multiply(0.45));
        simAlani.getChildren().addAll(kavsakAlani, otoparkGorunumu);

        BorderPane sekme = new BorderPane();
        sekme.setCenter(simAlani);
        sekme.setRight(sagPanel());
        sekme.setBottom(gunlukBolgesi());
        return sekme;
    }

    private ScrollPane sagPanel() {
        VBox icerik = new VBox(8);
        icerik.getStyleClass().add("panel");
        icerik.getChildren().addAll(
                bolumBasligi("KONTROL"), kontrolBolgesi(),
                bolumBasligi("AYARLAR"), ayarBolgesi(), uygulaButonu,
                bolumBasligi("İSTATİSTİK"), istatistikBolgesi());

        uygulaButonu.getStyleClass().add("buton-birincil");
        uygulaButonu.setMaxWidth(Double.MAX_VALUE);
        uygulaButonu.setOnAction(e -> ayarlariUygula());

        ScrollPane kaydirma = new ScrollPane(icerik);
        kaydirma.setFitToWidth(true);
        kaydirma.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        kaydirma.setMinWidth(320);
        kaydirma.setPrefWidth(320);
        kaydirma.setMaxWidth(320);
        return kaydirma;
    }

    private GridPane kontrolBolgesi() {
        birAdimButonu.getStyleClass().add("buton-birincil");
        onAdimButonu.getStyleClass().add("buton-birincil");
        oynatButonu.getStyleClass().add("buton-vurgu");
        sifirlaButonu.getStyleClass().add("buton-ikincil");
        birAdimButonu.setOnAction(e -> birAdim());
        onAdimButonu.setOnAction(e -> onAdim());
        oynatButonu.setOnAction(e -> oynatDuraklat());
        sifirlaButonu.setOnAction(e -> yeniSimulasyon(ayarlar));
        karsilastirButonu.getStyleClass().add("buton-ikincil");
        karsilastirButonu.setMaxWidth(Double.MAX_VALUE);
        karsilastirButonu.setOnAction(e -> karsilastir());
        kavsakEkleButonu.getStyleClass().add("buton-ikincil");
        kavsakKaldirButonu.getStyleClass().add("buton-ikincil");
        kavsakEkleButonu.setMaxWidth(Double.MAX_VALUE);
        kavsakKaldirButonu.setMaxWidth(Double.MAX_VALUE);
        kavsakEkleButonu.setOnAction(e -> kavsakEkle());
        kavsakKaldirButonu.setOnAction(e -> kavsakKaldir());

        GridPane izgara = new GridPane();
        izgara.setHgap(8);
        izgara.setVgap(8);
        Button[] butonlar = {birAdimButonu, onAdimButonu, oynatButonu, sifirlaButonu};
        for (int i = 0; i < butonlar.length; i++) {
            butonlar[i].setMaxWidth(Double.MAX_VALUE);
            izgara.add(butonlar[i], i % 2, i / 2);
        }
        izgara.add(karsilastirButonu, 0, 2, 2, 1);
        izgara.add(kavsakEkleButonu, 0, 3);
        izgara.add(kavsakKaldirButonu, 1, 3);
        ColumnConstraints yarim = new ColumnConstraints();
        yarim.setPercentWidth(50);
        izgara.getColumnConstraints().addAll(yarim, yarim);
        return izgara;
    }

    private GridPane ayarBolgesi() {
        GridPane izgara = new GridPane();
        izgara.setHgap(8);
        izgara.setVgap(0);
        isikTipiKutusu.getItems().addAll("Sabit", "Akıllı");
        isikTipiKutusu.setValue("Sabit");
        isikTipiKutusu.setMaxWidth(Double.MAX_VALUE);
        isikTipiKutusu.setOnAction(e -> yeniSimulasyon(ayarlar));
        izgara.add(new Label("Işık tipi"), 0, 0);
        izgara.add(isikTipiKutusu, 1, 0);
        for (int i = 0; i < AYAR_ETIKETLERI.length; i++) {
            ayarKutulari[i] = new TextField();
            ayarKutulari[i].setPrefWidth(100);
            Label etiket = new Label(AYAR_ETIKETLERI[i]);
            izgara.add(etiket, 0, i + 1);
            if (i == 2 || i == 3 || i == 5) {
                GridPane.setValignment(etiket, VPos.TOP);
                GridPane.setMargin(etiket, new Insets(5, 0, 0, 0));
            }
            if (i == 2) {
                izgara.add(kaydiriciliKutu(i, 1, 100, 1), 1, i + 1);
            } else if (i == 3) {
                izgara.add(kaydiriciliKutu(i, 1, 30, 1), 1, i + 1);
            } else if (i == 5) {
                izgara.add(kaydiriciliKutu(i, 0, 1, 0.05), 1, i + 1);
            } else {
                izgara.add(ayarKutulari[i], 1, i + 1);
            }
        }
        ColumnConstraints etiketSutunu = new ColumnConstraints();
        etiketSutunu.setHgrow(Priority.ALWAYS);
        izgara.getColumnConstraints().add(etiketSutunu);
        return izgara;
    }

    // Giriş kutusunun altına, kutuyla eşleşen bir kaydırıcı koyar.
    private VBox kaydiriciliKutu(int sira, double min, double max, double adim) {
        Slider kaydirici = new Slider(min, max, min);
        kaydirici.setBlockIncrement(adim);
        kaydiricilar[sira] = kaydirici;
        kaydirici.valueProperty().addListener((gozlenen, eski, yeni) -> {
            double deger = Math.round(yeni.doubleValue() / adim) * adim;
            if (sira == 5) {
                ayarKutulari[sira].setText(String.valueOf(Math.round(deger * 100) / 100.0));
            } else {
                ayarKutulari[sira].setText(String.valueOf((int) Math.round(deger)));
            }
        });
        ayarKutulari[sira].setOnAction(e -> {
            try {
                kaydirici.setValue(Double.parseDouble(ayarKutulari[sira].getText().trim().replace(',', '.')));
            } catch (NumberFormatException ex) {
                ayarKutulari[sira].setText(String.valueOf(kaydirici.getValue()));
            }
        });
        return new VBox(2, ayarKutulari[sira], kaydirici);
    }

    private GridPane istatistikBolgesi() {
        GridPane izgara = new GridPane();
        izgara.setHgap(8);
        izgara.setVgap(0);
        for (int i = 0; i < ISTATISTIK_ETIKETLERI.length; i++) {
            Label etiket = new Label(ISTATISTIK_ETIKETLERI[i]);
            etiket.getStyleClass().add("istatistik-etiket");
            istatistikDegerleri[i] = new Label();
            istatistikDegerleri[i].getStyleClass().add("istatistik-deger");
            izgara.add(etiket, 0, i);
            izgara.add(istatistikDegerleri[i], 1, i);
            GridPane.setHgrow(etiket, Priority.ALWAYS);
            GridPane.setHalignment(istatistikDegerleri[i], HPos.RIGHT);
        }
        return izgara;
    }

    private VBox gunlukBolgesi() {
        gunluk.getStyleClass().add("gunluk");
        VBox.setVgrow(gunluk, Priority.ALWAYS);
        VBox bolge = new VBox(8, bolumBasligi("OLAY GÜNLÜĞÜ"), gunluk);
        bolge.setPadding(new Insets(8, 16, 8, 16));
        bolge.setMinHeight(140);
        bolge.setPrefHeight(140);
        bolge.setMaxHeight(140);
        return bolge;
    }

    private Label bolumBasligi(String metin) {
        Label etiket = new Label(metin);
        etiket.getStyleClass().add("bolum-basligi");
        return etiket;
    }

    // ---------- Davranışlar (TASARIM 5.7) ----------

    private void yeniSimulasyon(Ayarlar yeniAyarlar) {
        zamanlayici.stop();
        oynuyor = false;
        bitisMetni = null;
        ayarlar = yeniAyarlar;
        sim = simulasyonOlustur(isikTipiKutusu.getValue());
        gunluk.getItems().clear();
        ayarKutulariniDoldur();
        ekraniYenile();
    }

    private void birAdim() {
        if (sim.bittiMi()) {
            return;
        }
        gunlugeYaz(sim.adim());
        adimSonrasi();
    }

    private void onAdim() {
        ArrayList<AdimRaporu> raporlar = sim.adim(10);
        for (int i = 0; i < raporlar.size(); i++) {
            gunlugeYaz(raporlar.get(i));
        }
        adimSonrasi();
    }

    private void adimSonrasi() {
        if (sim.bittiMi()) {
            zamanlayici.stop();
            oynuyor = false;
            sonucuKaydet();
        }
        ekraniYenile();
    }

    private void oynatDuraklat() {
        oynuyor = !oynuyor;
        if (oynuyor) {
            zamanlayici.play();
        } else {
            zamanlayici.stop();
        }
        butonlariGuncelle();
    }

    private void sonucuKaydet() {
        bitisMetni = "Simülasyon bitti · kaydedildi";
        if (vt == null) {
            bitisMetni = "Simülasyon bitti · kaydedilemedi";
            return;
        }
        try {
            SimulasyonSonucu sonuc = sim.sonucuAl();
            int id = vt.simulasyonKaydet(sonuc, ayarlar);
            vt.parkKayitlariniKaydet(id, sim.getParkEdenler());
            gecmisGorunumu.yenile();
        } catch (VeriErisimException e) {
            bitisMetni = "Simülasyon bitti · kaydedilemedi";
            hataGoster(e.getMessage());
        }
    }

    private void ayarlariUygula() {
        Ayarlar yeni;
        try {
            yeni = new Ayarlar(
                    Long.parseLong(ayarKutulari[0].getText().trim()),
                    Integer.parseInt(ayarKutulari[1].getText().trim()),
                    Integer.parseInt(ayarKutulari[2].getText().trim()),
                    Integer.parseInt(ayarKutulari[3].getText().trim()),
                    Integer.parseInt(ayarKutulari[4].getText().trim()),
                    Double.parseDouble(ayarKutulari[5].getText().trim().replace(',', '.')),
                    Integer.parseInt(ayarKutulari[6].getText().trim()),
                    Integer.parseInt(ayarKutulari[7].getText().trim()),
                    Integer.parseInt(ayarKutulari[8].getText().trim()));
        } catch (NumberFormatException e) {
            hataGoster("Ayar kutularına geçerli sayılar girin.");
            return;
        } catch (IllegalArgumentException e) {
            hataGoster(e.getMessage());
            return;
        }
        if (vt != null) {
            try {
                vt.ayarlariKaydet(yeni);
            } catch (VeriErisimException e) {
                hataGoster(e.getMessage());
            }
        }
        yeniSimulasyon(yeni);
    }

    private IsikKontrolcusu kontrolcuOlustur(String tip) {
        if (tip.equals("Akıllı")) {
            return new AkilliKontrolcu(3, 10);
        }
        return new SabitKontrolcu(ayarlar.getYesilSuresi());
    }

    // Ayarlardaki ilk kavşakla simülasyonu kurar, kullanıcının eklediği kavşakları sırayla ekler.
    private Simulasyon simulasyonOlustur(String isikTipi) {
        Simulasyon s = new Simulasyon(ayarlar, kontrolcuOlustur(isikTipi));
        for (int i = 0; i < ekKavsakOlasiliklari.size(); i++) {
            s.kavsakEkle(new Kavsak("Kavşak " + (i + 2), kontrolcuOlustur(isikTipi),
                    ayarlar.getGecisKapasitesi(), ekKavsakOlasiliklari.get(i)));
        }
        return s;
    }

    // Yarıda kalmış bir simülasyon varsa sıfırlanmadan önce kullanıcıya sorar.
    private boolean sifirlamaOnayi(String islem) {
        if (sim.getAdimNo() == 0 || sim.bittiMi()) {
            return true;
        }
        Alert onay = new Alert(Alert.AlertType.CONFIRMATION,
                islem + " sonrası ekrandaki simülasyon sıfırlanacak. Devam edilsin mi?");
        onay.setHeaderText(null);
        temayiUygula(onay.getDialogPane());
        onay.showAndWait();
        return onay.getResult() == ButtonType.OK;
    }

    private void kavsakEkle() {
        int yeniSira = sim.getKavsaklar().size() + 1;
        TextInputDialog giris = new TextInputDialog(String.valueOf(ayarlar.getGelmeOlasiligi()));
        giris.setTitle("Kavşak Ekle");
        giris.setHeaderText("Kavşak " + yeniSira + " için araç gelme olasılığı (0.0 – 1.0)");
        giris.setContentText("Gelme olasılığı:");
        temayiUygula(giris.getDialogPane());
        giris.showAndWait();
        String metin = giris.getResult();
        if (metin == null) {
            return;
        }
        double olasilik;
        try {
            olasilik = Double.parseDouble(metin.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            hataGoster("Gelme olasılığı için 0.0 ile 1.0 arasında bir sayı girin.");
            return;
        }
        if (olasilik < 0.0 || olasilik > 1.0) {
            hataGoster("Gelme olasılığı 0.0 ile 1.0 arasında olmalı.");
            return;
        }
        if (!sifirlamaOnayi("Kavşak eklendikten")) {
            return;
        }
        ekKavsakOlasiliklari.add(olasilik);
        yeniSimulasyon(ayarlar);
        kavsakDuzeniniKaydet();
    }

    private void kavsakKaldir() {
        if (ekKavsakOlasiliklari.isEmpty() || !sifirlamaOnayi("Kavşak kaldırıldıktan")) {
            return;
        }
        ekKavsakOlasiliklari.remove(ekKavsakOlasiliklari.size() - 1);
        yeniSimulasyon(ayarlar);
        kavsakDuzeniniKaydet();
    }

    // İlk kavşak ayarlardan gelir; veritabanına yalnızca kullanıcının eklediği kavşaklar yazılır.
    private void kavsakDuzeniniKaydet() {
        if (vt == null) {
            return;
        }
        ArrayList<Kavsak> eklenenler = new ArrayList<Kavsak>();
        for (int i = 1; i < sim.getKavsaklar().size(); i++) {
            eklenenler.add(sim.getKavsaklar().get(i));
        }
        try {
            vt.kavsaklariKaydet(eklenenler);
        } catch (VeriErisimException e) {
            hataGoster(e.getMessage());
        }
    }

    // Aynı ayar ve seed ile sabit ve akıllı simülasyonu ekranda göstermeden bitirir.
    private void karsilastir() {
        if (!sifirlamaOnayi("Karşılaştırma")) {
            return;
        }
        Simulasyon sabit = simulasyonOlustur("Sabit");
        sabit.adim(ayarlar.getToplamAdim());
        Simulasyon akilli = simulasyonOlustur("Akıllı");
        akilli.adim(ayarlar.getToplamAdim());
        SimulasyonSonucu a = sabit.sonucuAl();
        SimulasyonSonucu b = akilli.sonucuAl();

        if (vt != null) {
            try {
                int idA = vt.simulasyonKaydet(a, ayarlar);
                vt.parkKayitlariniKaydet(idA, sabit.getParkEdenler());
                int idB = vt.simulasyonKaydet(b, ayarlar);
                vt.parkKayitlariniKaydet(idB, akilli.getParkEdenler());
                gecmisGorunumu.yenile();
            } catch (VeriErisimException e) {
                hataGoster(e.getMessage());
            }
        }

        GridPane tablo = new GridPane();
        tablo.setHgap(24);
        tablo.setVgap(8);
        String[] baslik = {"", "Sabit", "Akıllı"};
        String[] satirlar = {"Gelen araç", "Park eden", "Geri çevrilen", "Toplam gelir", "Ort. bekleme", "Ort. doluluk"};
        for (int i = 0; i < 3; i++) {
            tablo.add(bolumBasligi(baslik[i]), i, 0);
        }
        for (int i = 0; i < satirlar.length; i++) {
            tablo.add(new Label(satirlar[i]), 0, i + 1);
            tablo.add(new Label(sonucDegeri(a, i)), 1, i + 1);
            tablo.add(new Label(sonucDegeri(b, i)), 2, i + 1);
        }

        Alert pencere = new Alert(Alert.AlertType.INFORMATION);
        pencere.setTitle("Karşılaştırma");
        pencere.setHeaderText("Sabit ve akıllı ışık, aynı ayar ve seed");
        pencere.getDialogPane().setContent(tablo);
        temayiUygula(pencere.getDialogPane());
        pencere.showAndWait();
        yeniSimulasyon(ayarlar);
    }

    private String sonucDegeri(SimulasyonSonucu s, int satir) {
        switch (satir) {
            case 0: return String.valueOf(s.getGelenArac());
            case 1: return String.valueOf(s.getParkEden());
            case 2: return String.valueOf(s.getGeriCevrilen());
            case 3: return String.format(TR, "%,.0f TL", s.getToplamGelir());
            case 4: return String.format(TR, "%.2f adım", s.getOrtalamaBekleme());
            default: return String.format(TR, "%%%.0f", 100.0 * s.getOrtalamaDoluluk());
        }
    }

    // ---------- Ekranı yenileme ----------

    private void ekraniYenile() {
        ArrayList<Kavsak> kavsaklar = sim.getKavsaklar();
        if (kavsakGorunumleri.size() != kavsaklar.size()) {
            kavsakGorunumleriniKur(kavsaklar.size());
        }
        for (int i = 0; i < kavsaklar.size(); i++) {
            kavsakGorunumleri.get(i).guncelle(kavsaklar.get(i));
        }
        otoparkGorunumu.guncelle(sim.getOtoparklar());
        grafikGorunumu.guncelle(sim);
        baslikYaz();
        istatistikYaz();
        butonlariGuncelle();
    }

    // Kavşak sayısı kadar görünüm oluşturur; lejant yalnızca ilk kavşakta çizilir.
    private void kavsakGorunumleriniKur(int sayi) {
        while (kavsakGorunumleri.size() < sayi) {
            KavsakGorunumu gorunum = new KavsakGorunumu();
            gorunum.setMinWidth(KAVSAK_EN_AZ_GENISLIK);
            gorunum.setPrefWidth(KAVSAK_EN_AZ_GENISLIK);
            gorunum.setMinHeight(0);
            HBox.setHgrow(gorunum, Priority.ALWAYS);
            gorunum.setLejantGoster(kavsakGorunumleri.isEmpty());
            kavsakGorunumleri.add(gorunum);
        }
        while (kavsakGorunumleri.size() > sayi) {
            kavsakGorunumleri.remove(kavsakGorunumleri.size() - 1);
        }
        kavsakSirasi.getChildren().setAll(kavsakGorunumleri);
    }

    private void baslikYaz() {
        if (bitisMetni != null) {
            sagBaslik.setText(bitisMetni);
            return;
        }
        int dakika = sim.getAdimNo() * 5;
        String isik = sim.sonucuAl().getIsikTipi();
        sagBaslik.setText(String.format("Adım %d/%d · %02d:%02d · Işık: %s",
                sim.getAdimNo(), ayarlar.getToplamAdim(), dakika / 60, dakika % 60, isik));
    }

    private void istatistikYaz() {
        SimulasyonSonucu s = sim.sonucuAl();
        int dolu = 0;
        int kapasite = 0;
        ArrayList<Otopark> otoparklar = sim.getOtoparklar();
        for (int i = 0; i < otoparklar.size(); i++) {
            dolu += otoparklar.get(i).doluYerSayisi();
            kapasite += otoparklar.get(i).getKapasite();
        }
        istatistikDegerleri[0].setText(String.valueOf(s.getGelenArac()));
        istatistikDegerleri[1].setText(String.valueOf(s.getParkEden()));
        istatistikDegerleri[2].setText(String.valueOf(s.getGeriCevrilen()));
        istatistikDegerleri[3].setText(String.format(TR, "%,.0f TL", s.getToplamGelir()));
        istatistikDegerleri[4].setText(String.format(TR, "%.1f adım", s.getOrtalamaBekleme()));
        istatistikDegerleri[5].setText(String.format(TR, "%%%.0f", 100.0 * dolu / kapasite));
    }

    private void butonlariGuncelle() {
        boolean bitti = sim.bittiMi();
        birAdimButonu.setDisable(oynuyor || bitti);
        onAdimButonu.setDisable(oynuyor || bitti);
        oynatButonu.setDisable(bitti);
        oynatButonu.setText(oynuyor ? "Duraklat" : "Oynat");
        uygulaButonu.setDisable(oynuyor);
        karsilastirButonu.setDisable(oynuyor);
        kavsakEkleButonu.setDisable(oynuyor || sim.getKavsaklar().size() >= EN_FAZLA_KAVSAK);
        kavsakKaldirButonu.setDisable(oynuyor || ekKavsakOlasiliklari.isEmpty());
        isikTipiKutusu.setDisable(oynuyor);
        for (int i = 0; i < ayarKutulari.length; i++) {
            ayarKutulari[i].setDisable(oynuyor);
            if (kaydiricilar[i] != null) {
                kaydiricilar[i].setDisable(oynuyor);
            }
        }
    }

    private void ayarKutulariniDoldur() {
        ayarKutulari[0].setText(String.valueOf(ayarlar.getSeed()));
        ayarKutulari[1].setText(String.valueOf(ayarlar.getOtoparkSayisi()));
        ayarKutulari[2].setText(String.valueOf(ayarlar.getParkYeriSayisi()));
        ayarKutulari[3].setText(String.valueOf(ayarlar.getYesilSuresi()));
        ayarKutulari[4].setText(String.valueOf(ayarlar.getGecisKapasitesi()));
        ayarKutulari[5].setText(String.valueOf(ayarlar.getGelmeOlasiligi()));
        ayarKutulari[6].setText(String.valueOf(ayarlar.getMinParkSuresi()));
        ayarKutulari[7].setText(String.valueOf(ayarlar.getMaxParkSuresi()));
        ayarKutulari[8].setText(String.valueOf(ayarlar.getToplamAdim()));
        kaydiricilar[2].setValue(ayarlar.getParkYeriSayisi());
        kaydiricilar[3].setValue(ayarlar.getYesilSuresi());
        kaydiricilar[5].setValue(ayarlar.getGelmeOlasiligi());
    }

    private void gunlugeYaz(AdimRaporu r) {
        String satir = String.format(TR,
                "Adım %d · %d geldi · %d geçti · %d park etti · %d geri çevrildi · %d çıktı (+%,.0f TL)",
                r.getAdimNo(), r.getGelenler().size(), r.getGecenler().size(),
                r.getParkEdenler().size(), r.getGeriCevrilenler().size(),
                r.getCikanlar().size(), r.getBuAdimGelir());
        gunluk.getItems().add(0, satir);
        while (gunluk.getItems().size() > 500) {
            gunluk.getItems().remove(gunluk.getItems().size() - 1);
        }
    }

    private void hataGoster(String mesaj) {
        Alert uyari = new Alert(Alert.AlertType.ERROR, mesaj);
        uyari.setHeaderText(null);
        temayiUygula(uyari.getDialogPane());
        uyari.showAndWait();
    }

    // Diyaloglar ayrı bir pencerede açıldığı için ana sahnenin stil dosyalarını onlara da ekler.
    private void temayiUygula(DialogPane diyalog) {
        if (scene != null) {
            diyalog.getStylesheets().addAll(scene.getStylesheets());
        }
    }
}
