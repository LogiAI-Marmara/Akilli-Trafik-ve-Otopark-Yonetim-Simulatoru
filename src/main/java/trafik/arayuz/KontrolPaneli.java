package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Slider;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import trafik.model.Ambulans;
import trafik.model.Arac;
import trafik.model.AracDurumu;
import trafik.model.HavaDurumu;
import trafik.model.Istatistik;
import trafik.model.Itfaiye;
import trafik.model.Otopark;
import trafik.model.Polis;
import trafik.model.Simulasyon;
import trafik.model.Takvim;

/** Sağdaki kontrol paneli: düğmeler, mod seçimleri, kaydırıcılar, istatistikler, grafik, otoparklar, olaylar. */
public class KontrolPaneli extends VBox {
    private static final int GRAFIK_NOKTA_SAYISI = 120;
    /** Hızlı sarmada simülasyon gerçek zamanın bu kadar katı akar: takvimde bir gün 24 saniye sürer. */
    private static final double HIZLI_SARMA = 60;

    private final Uygulama uygulama;

    private final Label saat = new Label();
    private final Label tarih = new Label();
    private final Button baslatDurdur = new Button("Duraklat");
    private final ToggleButton sabitIsik = new ToggleButton("Sabit süreli");
    private final ToggleButton akilliIsik = new ToggleButton("Akıllı");
    private final ToggleButton klasikOtopark = new ToggleButton("Klasik");
    private final ToggleButton akilliOtopark = new ToggleButton("Akıllı");
    private final ToggleButton[] havaDugmeleri = new ToggleButton[HavaDurumu.values().length];
    private final ToggleButton hizliSar = new ToggleButton("Hızlı sar");
    private final Button elektrik = new Button();
    private final Slider yogunluk = new Slider(10, 150, Simulasyon.BASLANGIC_YOGUNLUGU);
    private final Slider hiz = new Slider(0.5, 4, 1);
    private final Label yogunlukYazisi = new Label();
    private final Label hizYazisi = new Label();

    private final Label sehirdeki = new Label();
    private final Label bekleyen = new Label();
    private final Label ortalamaBekleme = new Label();
    private final Label parkEden = new Label();
    private final Label bulamayan = new Label();
    private final Label donen = new Label();
    private final Label gelir = new Label();

    private final XYChart.Series<Number, Number> bekleyenSerisi = new XYChart.Series<>();
    private final NumberAxis zamanEkseni = new NumberAxis();
    private int sonGrafikSaniyesi = -1;

    private final VBox otoparkKutusu = new VBox(8);
    private final List<ProgressBar> dolulukCubuklari = new ArrayList<>();
    private final List<Label> otoparkYazilari = new ArrayList<>();
    private final VBox olayKutusu = new VBox(3);
    private final Label kayitDurumu = new Label();

    public KontrolPaneli(Uygulama uygulama) {
        super(10);
        this.uygulama = uygulama;
        getStyleClass().add("panel");
        setPadding(new Insets(18, 18, 18, 18));
        setPrefWidth(330);

        Label ust = new Label("AKILLI ŞEHİR SİMÜLATÖRÜ");
        ust.getStyleClass().add("ust-etiket");
        Label baslik = new Label("Trafik ve Otopark Yönetimi");
        baslik.getStyleClass().add("baslik");
        saat.getStyleClass().add("saat");
        tarih.getStyleClass().add("aciklama");
        Button saatIleri = dugme("+1 saat");
        saatIleri.setOnAction(e -> uygulama.getSimulasyon().saatiIleriAl());

        baslatDurdur.getStyleClass().addAll("dugme", "dugme-vurgu");
        baslatDurdur.setOnAction(e -> uygulama.baslatDurdur());
        Button yeniden = dugme("Yeniden başlat");
        yeniden.setOnAction(e -> uygulama.yenidenBaslat());
        Button ambulans = acilDugme("Ambulans");
        ambulans.setOnAction(e -> uygulama.acilAracGonder(new Ambulans(uygulama.getSimulasyon().yeniId())));
        Button polis = acilDugme("Polis");
        polis.setOnAction(e -> uygulama.acilAracGonder(new Polis(uygulama.getSimulasyon().yeniId())));
        Button itfaiye = acilDugme("İtfaiye");
        itfaiye.setOnAction(e -> uygulama.acilAracGonder(new Itfaiye(uygulama.getSimulasyon().yeniId())));

        Button kaza = dugme("Kaza oluştur");
        kaza.setOnAction(e -> uygulama.kazaOlustur());

        elektrik.getStyleClass().add("dugme");
        elektrik.setOnAction(e -> {
            Simulasyon sim = uygulama.getSimulasyon();
            sim.setElektrikKesik(!sim.isElektrikKesik());
            elektrikYazisi();
        });

        Button rapor = dugme("Şarj harcama raporu");
        rapor.setOnAction(e -> uygulama.raporuAc());
        hizliSar.getStyleClass().add("dugme");
        hizliSar.setOnAction(e -> hiziUygula());

        akilliIsik.getStyleClass().add("akilli");
        akilliOtopark.getStyleClass().add("akilli");
        HBox isikSecici = modSecici(sabitIsik, akilliIsik);
        sabitIsik.setOnAction(e -> modlariUygula());
        akilliIsik.setOnAction(e -> modlariUygula());
        HBox otoparkSecici = modSecici(klasikOtopark, akilliOtopark);
        klasikOtopark.setOnAction(e -> modlariUygula());
        akilliOtopark.setOnAction(e -> modlariUygula());

        for (HavaDurumu h : HavaDurumu.values()) {
            ToggleButton b = new ToggleButton(h.getAd());
            b.setOnAction(e -> uygulama.getSimulasyon().setHava(h));
            havaDugmeleri[h.ordinal()] = b;
        }

        yogunluk.valueProperty().addListener((o, eski, yeni) -> {
            uygulama.getSimulasyon().setYogunluk(yeni.doubleValue());
            kaydiriciYazilari();
        });
        hiz.valueProperty().addListener((o, eski, yeni) -> hiziUygula());

        GridPane kartlar = new GridPane();
        kartlar.setHgap(8);
        kartlar.setVgap(8);
        kartlar.add(kart(sehirdeki, "şehirdeki araç"), 0, 0);
        kartlar.add(kart(bekleyen, "şu an bekleyen"), 1, 0);
        kartlar.add(kart(ortalamaBekleme, "ortalama bekleme"), 0, 1);
        kartlar.add(kart(parkEden, "park eden"), 1, 1);
        kartlar.add(kart(donen, "dolu otoparktan dönen"), 0, 2);
        kartlar.add(kart(bulamayan, "park yeri bulamayan"), 1, 2);
        kartlar.add(kart(gelir, "otopark geliri"), 0, 3, 2, 1);

        kayitDurumu.getStyleClass().add("aciklama");
        kayitDurumu.setWrapText(true);
        Button kaydet = dugme("Kaydet");
        kaydet.setOnAction(e -> uygulama.kaydet());
        Button yukle = dugme("Yükle");
        yukle.setOnAction(e -> uygulama.yukle());

        VBox kontrol = sekmeIcerigi(
                bolum("ACİL ARAÇ GÖNDER"), satir(ambulans, polis, itfaiye),
                bolum("OLAY ÇIKAR"), satir(kaza, elektrik),
                bolum("TRAFİK IŞIKLARI"), isikSecici,
                aciklama("Akıllı: yeşil, en çok aracın beklediği yöne yanar; araçlar kalabalık yoldan kaçar."),
                bolum("OTOPARK YÖNETİMİ"), otoparkSecici,
                aciklama("Akıllı: yol ve ücrete göre en uygun otoparkta yer ayrılır, araç boşuna dolaşmaz."),
                bolum("HAVA DURUMU"), modSecici(havaDugmeleri),
                bolum("TRAFİK YOĞUNLUĞU"), yogunlukYazisi, yogunluk,
                bolum("SİMÜLASYON HIZI"), satir(hizYazisi, hizliSar), hiz,
                bolum("KAYIT"), satir(kaydet, yukle), kayitDurumu);
        VBox istatistikler = sekmeIcerigi(
                kartlar,
                bolum("BEKLEYEN ARAÇ (SON 2 SAAT)"), grafik(),
                bolum("OTOPARKLAR"), otoparkKutusu,
                bolum("ELEKTRİKLİ ARAÇLAR"), satir(rapor));
        VBox olaylar = sekmeIcerigi(olayKutusu);

        TabPane sekmeler = new TabPane(new Tab("Kontrol", kontrol), new Tab("İstatistik", istatistikler), new Tab("Olaylar", olaylar));
        sekmeler.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        getChildren().addAll(ust, baslik, satir(saat, tarih, saatIleri), satir(baslatDurdur, yeniden), sekmeler);

        simulasyonDegisti();
    }

    // ---------------- Kurulum yardımcıları ----------------

    private Button dugme(String yazi) {
        Button b = new Button(yazi);
        b.getStyleClass().add("dugme");
        return b;
    }

    private Button acilDugme(String yazi) {
        Button b = dugme(yazi);
        b.getStyleClass().add("dugme-acil");
        return b;
    }

    private VBox sekmeIcerigi(Node... ogeler) {
        VBox v = new VBox(10, ogeler);
        v.setPadding(new Insets(8, 0, 0, 0));
        return v;
    }

    private static HBox satir(Region... ogeler) {
        HBox h = new HBox(8, ogeler);
        for (Region r : ogeler) {
            r.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(r, Priority.ALWAYS);
        }
        return h;
    }

    /** Yan yana düğmelerden biri hep seçili; son düğme vurgu renginde (akıllı modlar sondadır). */
    static HBox modSecici(ToggleButton... dugmeler) {
        ToggleGroup grup = new ToggleGroup();
        grup.getToggles().addAll(dugmeler);
        // seçili düğmeye yeniden tıklanınca seçim kalkmasın
        grup.selectedToggleProperty().addListener((o, eski, yeni) -> {
            if (yeni == null) {
                grup.selectToggle(eski);
            }
        });
        HBox h = satir(dugmeler);
        h.getStyleClass().add("mod-secici");
        return h;
    }

    static Label bolum(String yazi) {
        Label l = new Label(yazi);
        l.getStyleClass().add("bolum-basligi");
        return l;
    }

    private Label aciklama(String yazi) {
        Label l = new Label(yazi);
        l.getStyleClass().add("aciklama");
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);      // panel dolunca yazı kırpılmasın, panel kaysın
        return l;
    }

    private VBox kart(Label deger, String ad) {
        deger.getStyleClass().add("kart-deger");
        Label l = new Label(ad);
        l.getStyleClass().add("kart-ad");
        VBox v = new VBox(1, deger, l);
        v.getStyleClass().add("kart");
        v.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(v, Priority.ALWAYS);
        return v;
    }

    private AreaChart<Number, Number> grafik() {
        zamanEkseni.setAutoRanging(false);
        zamanEkseni.setTickUnit(30);
        zamanEkseni.setMinorTickVisible(false);
        zamanEkseni.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number sure) {
                return Takvim.saatYazisi(sure.doubleValue());
            }

            @Override
            public Number fromString(String yazi) {
                throw new UnsupportedOperationException("Eksen yazısı okunmaz, yalnızca gösterilir");
            }
        });
        NumberAxis aracEkseni = new NumberAxis();
        aracEkseni.setForceZeroInRange(true);
        aracEkseni.setMinorTickVisible(false);
        AreaChart<Number, Number> g = new AreaChart<>(zamanEkseni, aracEkseni);
        g.getData().add(bekleyenSerisi);
        g.setAnimated(false);
        g.setLegendVisible(false);
        g.setCreateSymbols(false);
        g.setPrefHeight(150);
        g.setMinHeight(150);
        return g;
    }

    // ---------------- Olaylar ----------------

    private void modlariUygula() {
        Simulasyon sim = uygulama.getSimulasyon();
        sim.setAkilliTrafik(akilliIsik.isSelected());
        sim.setAkilliOtopark(akilliOtopark.isSelected());
    }

    /** "Hızlı sar" basılıysa takvim çok hızlı akar (haftalık ve aylık rapor için); değilse kaydırıcıdaki hız geçerlidir. */
    private void hiziUygula() {
        uygulama.setHizCarpani(hizliSar.isSelected() ? HIZLI_SARMA : hiz.getValue());
        kaydiriciYazilari();
    }

    private void elektrikYazisi() {
        elektrik.setText(uygulama.getSimulasyon().isElektrikKesik() ? "Elektriği ver" : "Elektriği kes");
    }

    private void kaydiriciYazilari() {
        Simulasyon sim = uygulama.getSimulasyon();
        double carpan = Takvim.yogunlukCarpani(sim.getSure());
        String saatDurumu = carpan > 1 ? "yoğun saat" : carpan < 1 ? "gece" : "gündüz";
        yogunlukYazisi.setText(String.format("%.0f x %.1f (%s) = %.0f araç / dakika",
                yogunluk.getValue(), carpan, saatDurumu, sim.suAnkiYogunluk()));
        hizYazisi.setText(String.format("%.1fx", hizliSar.isSelected() ? HIZLI_SARMA : hiz.getValue()));
    }

    /** Yeni simülasyon kuruldu (yeniden başlatma ya da yükleme): kontrolleri onun durumuna getir. */
    public void simulasyonDegisti() {
        Simulasyon sim = uygulama.getSimulasyon();
        (sim.isAkilliTrafik() ? akilliIsik : sabitIsik).setSelected(true);
        (sim.isAkilliOtopark() ? akilliOtopark : klasikOtopark).setSelected(true);
        havaDugmeleri[sim.getHava().ordinal()].setSelected(true);
        yogunluk.setValue(sim.getYogunluk());
        kaydiriciYazilari();
        elektrikYazisi();
        bekleyenSerisi.getData().clear();
        sonGrafikSaniyesi = -1;

        otoparkKutusu.getChildren().clear();
        dolulukCubuklari.clear();
        otoparkYazilari.clear();
        for (Otopark o : sim.getHarita().getOtoparklar()) {
            Label yazi = new Label();
            ProgressBar cubuk = new ProgressBar(0);
            cubuk.setMaxWidth(Double.MAX_VALUE);
            cubuk.setPrefHeight(8);
            otoparkYazilari.add(yazi);
            dolulukCubuklari.add(cubuk);
            otoparkKutusu.getChildren().add(new VBox(3, yazi, cubuk));
        }
    }

    public void setCalisiyor(boolean calisiyor) {
        baslatDurdur.setText(calisiyor ? "Duraklat" : "Devam et");
    }

    public void setKayitDurumu(String yazi) {
        kayitDurumu.setText(yazi);
    }

    /** Her karede değil, saniyede birkaç kez çağrılır. */
    public void guncelle() {
        Simulasyon sim = uygulama.getSimulasyon();
        Istatistik ist = sim.getIstatistik();
        saat.setText(Takvim.saatYazisi(sim.getSure()));
        tarih.setText(Takvim.tarihYazisi(sim.getSure()));
        kaydiriciYazilari();

        int yoldaki = 0;
        for (Arac a : sim.getAraclar()) {
            if (a.getDurum() == AracDurumu.YOLDA) {
                yoldaki++;
            }
        }
        sehirdeki.setText(yoldaki + " / " + sim.getAraclar().size());
        bekleyen.setText(String.valueOf(sim.bekleyenAracSayisi()));
        ortalamaBekleme.setText(String.format("%.1f sn", ist.ortalamaBekleme()));
        parkEden.setText(String.valueOf(ist.getParkEden()));
        donen.setText(String.valueOf(ist.getYenidenYonlendirme()));
        bulamayan.setText(String.valueOf(ist.getParkBulamayan()));
        gelir.setText(String.format("%,.0f ₺", ist.getGelir()));

        int saniye = (int) sim.getSure();
        if (saniye != sonGrafikSaniyesi) {
            sonGrafikSaniyesi = saniye;
            bekleyenSerisi.getData().add(new XYChart.Data<>(saniye, sim.bekleyenAracSayisi()));
            if (bekleyenSerisi.getData().size() > GRAFIK_NOKTA_SAYISI) {
                bekleyenSerisi.getData().remove(0);
            }
            zamanEkseni.setLowerBound(Math.max(0, saniye - GRAFIK_NOKTA_SAYISI));
            zamanEkseni.setUpperBound(Math.max(GRAFIK_NOKTA_SAYISI, saniye));
        }

        List<Otopark> otoparklar = sim.getHarita().getOtoparklar();
        for (int i = 0; i < otoparklar.size() && i < dolulukCubuklari.size(); i++) {
            Otopark o = otoparklar.get(i);
            otoparkYazilari.get(i).setText(o.getAd() + (o.isKapali() ? "  (kapalı)" : "") + "   "
                    + o.doluYerSayisi() + "/" + o.getKapasite() + "   ·   " + (int) o.guncelUcret() + " ₺ giriş   ·   kasa "
                    + (int) o.getGelir() + " ₺");
            ProgressBar cubuk = dolulukCubuklari.get(i);
            cubuk.setProgress(o.doluluk());
            cubuk.getStyleClass().removeAll("doluluk-yesil", "doluluk-sari", "doluluk-kirmizi");
            cubuk.getStyleClass().add(o.doluluk() >= 1 ? "doluluk-kirmizi" : o.doluluk() >= 0.7 ? "doluluk-sari" : "doluluk-yesil");
        }

        olayKutusu.getChildren().clear();
        int n = 0;
        for (String olay : sim.getOlaylar()) {
            if (n++ == 7) break;
            Label l = new Label(olay);
            l.getStyleClass().add("olay");
            l.setWrapText(true);
            olayKutusu.getChildren().add(l);
        }
        if (olayKutusu.getChildren().isEmpty()) {
            olayKutusu.getChildren().add(aciklama("Henüz olay yok."));
        }
    }
}
