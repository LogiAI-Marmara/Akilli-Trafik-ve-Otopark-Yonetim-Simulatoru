package trafik.arayuz;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.event.EventTarget;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import trafik.kayit.KayitHatasi;
import trafik.kayit.KayitYoneticisi;
import trafik.model.AcilArac;
import trafik.model.Arac;
import trafik.model.AracDurumu;
import trafik.model.Harita;
import trafik.model.Hedef;
import trafik.model.Insan;
import trafik.model.Nokta;
import trafik.model.Otopark;
import trafik.model.Simulasyon;
import trafik.model.YayaGecidi;
import trafik.model.Yol;

/**
 * JavaFX uygulaması: pencereyi kurar, animasyon döngüsünü çalıştırır ve fare tıklamalarını modele iletir.
 * Solda harita (Canvas), sağda kontrol paneli.
 */
public class Uygulama extends Application {
    /** Bir simülasyon adımı en fazla bu kadar saniye olur; hız artınca bir karede birkaç adım atılır. */
    private static final double EN_BUYUK_ADIM = 1.0 / 30;

    /** Fare tekerinin bir çentiği görünümü bu kadar yakınlaştırır ya da uzaklaştırır. */
    private static final double YAKINLASMA_KATI = 1.15;

    private Simulasyon simulasyon;
    private final KayitYoneticisi kayit = new KayitYoneticisi(KayitYoneticisi.varsayilanDosya());
    private HaritaCizici cizici;
    private KontrolPaneli panel;
    private final SecimKutusu secimKutusu = new SecimKutusu(() -> hedefSeciliyor = true);
    private Stage pencere;
    private OtoparkPenceresi otoparkPenceresi;   // en son açılan; hiç açılmadıysa null
    private RaporPenceresi raporPenceresi;       // en son açılan; hiç açılmadıysa null
    private final ContextMenu menu = new ContextMenu();   // haritada tıklanan yerin seçenekleri
    private Alert uyari;                         // en son gösterilen uyarı; hiç gösterilmediyse null
    private Arac secili;                         // en çok biri doludur: araç ya da insan
    private Insan seciliInsan;
    private boolean hedefSeciliyor = false;      // sonraki tıklama seçili aracın yeni hedefini gösterir
    private boolean calisiyor = true;
    private double hizCarpani = 1;

    private double fareX;                        // sürüklerken farenin son yeri
    private double fareY;

    private long oncekiKare = 0;
    private double gercekZaman = 0;      // yanıp sönen ışıklar için (duraklatınca da akar)
    private double panelSayaci = 0;

    @Override
    public void start(Stage pencere) {
        this.pencere = pencere;
        simulasyon = new Simulasyon();

        Canvas sehirTuvali = new Canvas();
        Rectangle karanlik = new Rectangle();
        Canvas isikTuvali = new Canvas();
        Canvas canvas = new Canvas();          // üstteki tuval: hareket edenler, yazılar; fareyi de bu dinler
        Pane haritaAlani = new Pane(sehirTuvali, karanlik, isikTuvali, canvas, secimKutusu);
        haritaAlani.setMinSize(400, 300);
        canvas.widthProperty().bind(haritaAlani.widthProperty());
        canvas.heightProperty().bind(haritaAlani.heightProperty());
        sehirTuvali.widthProperty().bind(haritaAlani.widthProperty());
        sehirTuvali.heightProperty().bind(haritaAlani.heightProperty());
        karanlik.widthProperty().bind(haritaAlani.widthProperty());
        karanlik.heightProperty().bind(haritaAlani.heightProperty());
        isikTuvali.widthProperty().bind(haritaAlani.widthProperty());
        isikTuvali.heightProperty().bind(haritaAlani.heightProperty());
        cizici = new HaritaCizici(sehirTuvali, karanlik, isikTuvali, canvas);
        canvas.setOnMousePressed(this::fareyiHatirla);
        canvas.setOnMouseDragged(e -> {
            cizici.getGorunum().kaydir(e.getX() - fareX, e.getY() - fareY);
            fareyiHatirla(e);
        });
        canvas.setOnMouseClicked(e -> {
            if (e.isStillSincePress()) {          // haritayı sürüklemek tıklamak değildir
                tiklandi(e);
            }
        });
        canvas.setOnScroll(e -> {
            menu.hide();
            double kat = e.getDeltaY() > 0 ? YAKINLASMA_KATI : 1 / YAKINLASMA_KATI;
            if (e.getDeltaY() != 0) {
                cizici.getGorunum().yakinlastir(e.getX(), e.getY(), kat);
            }
        });
        canvas.setOnMouseMoved(e -> {
            Nokta p = cizici.getGorunum().haritaya(e.getX(), e.getY());
            Harita harita = simulasyon.getHarita();
            boolean tiklanabilir = hedefSeciliyor && harita.kapiBul(p) != null || simulasyon.insanBul(p) != null || simulasyon.aracBul(p) != null
                    || harita.otoparkBul(p) != null || harita.yayaGecidiBul(p) != null || harita.yolBul(p) != null;
            canvas.setCursor(tiklanabilir ? Cursor.HAND : Cursor.DEFAULT);
        });

        panel = new KontrolPaneli(this);
        ScrollPane kaydirma = new ScrollPane(panel);
        kaydirma.setFitToWidth(true);
        kaydirma.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        kaydirma.getStyleClass().add("panel-kaydirma");
        kaydirma.setMinWidth(350);

        BorderPane kok = new BorderPane();
        kok.setCenter(haritaAlani);
        kok.setRight(kaydirma);

        Scene sahne = new Scene(kok, 1500, 860);
        sahne.getStylesheets().add(getClass().getResource("stil.css").toExternalForm());
        // haritanın kendi tıklaması tiklandi'dedir (sürüklemek tıklamak sayılmasın diye); burası panel ve pencerenin kalanı
        sahne.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getTarget() != canvas && !secimKutusunda(e.getTarget())) {
                hedefSeciliyor = false;
                acikKutulariKapat();
            }
        });
        pencere.setTitle("Akıllı Trafik ve Otopark Yönetim Simülatörü");
        pencere.setScene(sahne);
        pencere.setMinWidth(1000);
        pencere.setMinHeight(640);
        pencere.show();

        new AnimationTimer() {
            @Override
            public void handle(long simdi) {
                kare(simdi);
            }
        }.start();
    }

    /** Her ekran karesinde: simülasyonu ilerlet, haritayı çiz, paneli arada bir güncelle. */
    private void kare(long simdi) {
        double dt = (oncekiKare == 0) ? 0 : Math.min(0.1, (simdi - oncekiKare) / 1e9);
        oncekiKare = simdi;
        gercekZaman += dt;
        if (calisiyor) {
            double kalan = dt * hizCarpani;
            while (kalan > 1e-9) {
                double adim = Math.min(kalan, EN_BUYUK_ADIM);
                simulasyon.adim(adim);
                kalan -= adim;
            }
        }
        if (secili != null && secili.getDurum() == AracDurumu.AYRILDI) {
            secili = null;
        }
        if (seciliInsan != null && seciliInsan.getKonum() == null) {
            seciliInsan = null;            // araca bindi, binaya girdi ya da karşıya geçip gitti
        }
        boolean hedefiDegisebilir = secili != null && simulasyon.hedefiDegisebilirMi(secili);
        hedefSeciliyor = hedefSeciliyor && hedefiDegisebilir;
        cizici.ciz(simulasyon, secili, seciliInsan, hedefSeciliyor, gercekZaman);
        secimKutusunuGuncelle(hedefiDegisebilir);
        panelSayaci += dt;
        if (panelSayaci > 0.2) {
            panelSayaci = 0;
            panel.guncelle();
            if (otoparkPenceresi != null && otoparkPenceresi.isShowing()) {
                otoparkPenceresi.guncelle();
            }
            if (raporPenceresi != null && raporPenceresi.isShowing()) {
                raporPenceresi.guncelle();
            }
        }
    }

    /** Seçili araç ya da insan ekrandaysa kutusu yanında durur. Hedef seçilirken kutu gizlenir, harita açık kalsın. */
    private void secimKutusunuGuncelle(boolean hedefiDegisebilir) {
        if (secili == null && seciliInsan == null || hedefSeciliyor) {
            secimKutusu.gizle();
            return;
        }
        Point2D yer = cizici.getGorunum().ekrana(secili != null ? secili.getMerkez() : seciliInsan.getKonum());
        if (!cizici.getGorunum().ekrandaMi(yer)) {
            secimKutusu.gizle();
        } else if (secili != null) {
            secimKutusu.aracGoster(secili, hedefiDegisebilir, yer);
        } else {
            secimKutusu.insanGoster(seciliInsan, yer);
        }
    }

    /** Tıklanan şey seçim kutusunun içinde mi? */
    private boolean secimKutusunda(EventTarget hedef) {
        Node n = hedef instanceof Node tiklanan ? tiklanan : null;
        while (n != null && n != secimKutusu) {
            n = n.getParent();
        }
        return n != null;
    }

    /** Dışına tıklanınca bütün açılır kutular kapanır: araç balonu, profil, yol menüsü, uyarı, otopark ve rapor pencereleri. */
    private void acikKutulariKapat() {
        secili = null;
        seciliInsan = null;
        menu.hide();
        otoparkPenceresiniKapat();
        raporuKapat();
        if (uyari != null) {
            uyari.close();
        }
    }

    private void fareyiHatirla(MouseEvent e) {
        fareX = e.getX();
        fareY = e.getY();
    }

    private void tiklandi(MouseEvent e) {
        Nokta p = cizici.getGorunum().haritaya(e.getX(), e.getY());
        if (hedefSeciliyor) {
            hedefiSec(p);
            return;
        }
        acikKutulariKapat();
        seciliInsan = simulasyon.insanBul(p);       // insan araçtan küçüktür: ikisi de yakınsa kastedilen odur
        if (seciliInsan != null) {
            return;
        }
        secili = simulasyon.aracBul(p);
        if (secili != null) {
            return;
        }
        Otopark o = simulasyon.getHarita().otoparkBul(p);
        if (o != null) {
            otoparkPenceresiniAc(o);
            return;
        }
        YayaGecidi gecit = simulasyon.getHarita().yayaGecidiBul(p);
        if (gecit != null) {
            simulasyon.yayaEkle(gecit);
            return;
        }
        Yol y = simulasyon.getHarita().yolBul(p);
        if (y != null) {
            yolMenusunuAc(y, e);
        }
    }

    /** Hedef seçilirken tıklanan kapı ya da otopark seçili aracın yeni hedefi olur; boş yere tıklamak vazgeçmektir, seçim de kalkar. */
    private void hedefiSec(Nokta p) {
        hedefSeciliyor = false;
        Hedef hedef = simulasyon.getHarita().otoparkBul(p);
        if (hedef == null) {
            hedef = simulasyon.getHarita().kapiBul(p);
        }
        if (hedef == null) {
            acikKutulariKapat();
        } else if (!simulasyon.hedefDegistir(secili, hedef)) {
            uyar(Alert.AlertType.INFORMATION, "Hedef değiştirilemedi",
                    hedef.getAd() + " otoparkı kapalı, " + secili + " için uygun boş yer yok ya da parası yetmiyor.");
        }
    }

    private void otoparkPenceresiniAc(Otopark o) {
        otoparkPenceresi = new OtoparkPenceresi(pencere, simulasyon, o);
        otoparkPenceresi.show();
    }

    public void raporuAc() {
        raporPenceresi = new RaporPenceresi(pencere, simulasyon);
        raporPenceresi.show();
    }

    private void raporuKapat() {
        if (raporPenceresi != null) {
            raporPenceresi.close();
        }
    }

    private void otoparkPenceresiniKapat() {
        if (otoparkPenceresi != null) {
            otoparkPenceresi.close();
        }
    }

    /** Tıklanan yol için seçenekler: kapat/aç ya da süreli yol çalışması. */
    private void yolMenusunuAc(Yol y, MouseEvent e) {
        MenuItem kapat = new MenuItem(y.isKapali() ? y + " yolunu aç" : y + " yolunu kapat");
        kapat.setOnAction(o -> simulasyon.yolDurumDegistir(y));
        MenuItem calisma = new MenuItem("Yol çalışması başlat (2 saat)");
        calisma.setDisable(y.isKapali());
        calisma.setOnAction(o -> simulasyon.yolCalismasiBaslat(y, Simulasyon.YOL_CALISMASI_SURESI));
        MenuItem kaza = new MenuItem("Bu yolda kaza oluştur");
        kaza.setOnAction(o -> {
            if (!simulasyon.kazaOlustur(y)) {
                uyar(Alert.AlertType.INFORMATION, "Kaza oluşturulamadı",
                        "Bu yolda uygun araç yok: araç kavşaktan çıkıp biraz ilerlemiş olmalı, yolda başka kaza, şeritte bina ya da otopark olmamalı.");
            }
        });
        menu.getItems().setAll(kapat, calisma, kaza);
        menu.show(pencere, e.getScreenX(), e.getScreenY());
    }

    // ---------------- Panelden gelen komutlar ----------------

    public void baslatDurdur() {
        calisiyor = !calisiyor;
        panel.setCalisiyor(calisiyor);
    }

    /** Aynı ayarlarla (modlar, yoğunluk) boş bir şehirle yeniden başlar. */
    public void yenidenBaslat() {
        Simulasyon yeni = new Simulasyon();
        yeni.setAkilliTrafik(simulasyon.isAkilliTrafik());
        yeni.setAkilliOtopark(simulasyon.isAkilliOtopark());
        yeni.setYogunluk(simulasyon.getYogunluk());
        yeni.setHava(simulasyon.getHava());
        simulasyonuDegistir(yeni);
    }

    public void acilAracGonder(AcilArac a) {
        simulasyon.acilAracGonder(a);
    }

    public void kazaOlustur() {
        if (!simulasyon.kazaOlustur()) {
            uyar(Alert.AlertType.INFORMATION, "Kaza oluşturulamadı", "Şu anda yolda uygun bir araç yok, biraz sonra yeniden deneyin.");
        }
    }

    public void kaydet() {
        try {
            kayit.kaydet(simulasyon);
            panel.setKayitDurumu("Kaydedildi: " + kayit.getSonKayitTarihi() + "\n" + kayit.getDosya());
        } catch (KayitHatasi e) {
            uyar(Alert.AlertType.ERROR, "Kaydedilemedi", e.getMessage());
        }
    }

    public void yukle() {
        try {
            simulasyonuDegistir(kayit.yukle());
            panel.setKayitDurumu("Yüklendi: " + kayit.getSonKayitTarihi() + " tarihli kayıt");
        } catch (KayitHatasi e) {
            // çalışan simülasyon olduğu gibi kalır
            uyar(Alert.AlertType.ERROR, "Kayıt yüklenemedi", e.getMessage());
        }
    }

    private void simulasyonuDegistir(Simulasyon yeni) {
        acikKutulariKapat();           // eski simülasyonu gösteriyorlardı
        simulasyon = yeni;
        panel.simulasyonDegisti();
        panel.guncelle();
    }

    private void uyar(Alert.AlertType tur, String baslik, String mesaj) {
        uyari = new Alert(tur, mesaj);
        uyari.setHeaderText(baslik);
        uyari.setTitle("Akıllı Trafik Simülatörü");
        uyari.initOwner(pencere);
        uyari.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);     // uzun mesaj kesilmesin
        uyari.initModality(Modality.NONE);     // ana pencere tıklanabilir kalır, tıklanınca uyarı kapanır
        uyari.show();
    }

    public Simulasyon getSimulasyon() { return simulasyon; }
    public void setHizCarpani(double hizCarpani) { this.hizCarpani = hizCarpani; }
}
