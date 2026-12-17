package trafik.arayuz;

import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.DrawMode;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import trafik.model.Arac;
import trafik.model.Otomobil;
import trafik.model.Otopark;
import trafik.model.ParkYeri;

/**
 * Otoparkın 3D görünümü: katlar üst üste, her araç kendi renginde bir kutu, rezerve yerde tel kutu. Fareyle döndürülür.
 * Eksenler: x yerlerin dizildiği yön, y aşağı (üst kat eksi yöndedir), z otoparkın derinliği. Ortası (0, 0, 0)'dır.
 */
class KatGorunumu3D extends KatGorunumu {
    private static final double GENISLIK = 520;
    private static final double YUKSEKLIK = 300;
    private static final Color ARKA = Color.web("#10151b");
    private static final Color DOSEME = Color.web("#59636f");
    private static final Color YAZI = Color.web("#d5dbe3");
    private static final Color ORTAM_ISIGI = Color.web("#8a8a8a");

    // ---- Yapı (harita birimiyle) ----
    private static final double KAT_YUKSEKLIGI = 34;
    private static final double DOSEME_KALINLIGI = 2;
    /** Döşeme yerlerin dışına bu kadar taşar. */
    private static final double DOSEME_PAYI = 4;
    private static final double YER_KALINLIGI = 0.6;
    private static final double YER_ARALIGI = 2;
    private static final double KOLON_KALINLIGI = 2.5;
    private static final double ARAC_ENI = 10;
    private static final double ARAC_YUKSEKLIGI = 5;
    /** Kabin gövdenin üstünde, ondan bu oranda küçüktür. */
    private static final double KABIN_ORANI = 0.6;
    private static final double KABIN_ENI_ORANI = 0.85;
    private static final Font KAT_YAZISI_FONTU = Font.font("Segoe UI", 9);
    private static final double KAT_YAZISI_UZAKLIGI = 56;

    // ---- Kamera ----
    private static final double KAMERA_UZAKLIGI = 330;
    private static final double GORUS_ACISI = 32;
    private static final double GORUS_SONU = 2000;
    private static final double ILK_EGIM = 16;
    private static final double ILK_DONUS = 28;
    /** Fare bir piksel gidince yapının kaç derece döneceği. */
    private static final double FARE_HASSASIYETI = 0.5;
    /** Eğim 0 iken yapıya yandan, EN_DIK_EGIM iken tam tepeden bakılır; altına geçilmez. */
    private static final double EN_DIK_EGIM = 90;

    private final Group yapi = new Group();      // döşemeler, kolonlar ve yazılar: hiç değişmez
    private final Group araclar = new Group();   // her güncellemede yeniden kurulur
    private final Rotate egim = new Rotate(ILK_EGIM, Rotate.X_AXIS);
    private final Rotate donus = new Rotate(ILK_DONUS, Rotate.Y_AXIS);
    private double fareX;
    private double fareY;

    KatGorunumu3D(Otopark otopark) {
        super(otopark);
        yapiyiKur();

        Group dunya = new Group(yapi, araclar);
        dunya.getTransforms().addAll(egim, donus);
        PointLight lamba = new PointLight(Color.WHITE);
        lamba.setTranslateY(-KAMERA_UZAKLIGI);
        lamba.setTranslateZ(-KAMERA_UZAKLIGI);

        PerspectiveCamera kamera = new PerspectiveCamera(true);
        kamera.setTranslateZ(-KAMERA_UZAKLIGI);
        kamera.setFieldOfView(GORUS_ACISI);
        kamera.setFarClip(GORUS_SONU);

        // true: yakındaki kutu uzaktakini örtsün (derinlik tamponu)
        SubScene sahne = new SubScene(new Group(dunya, lamba, new AmbientLight(ORTAM_ISIGI)),
                GENISLIK, YUKSEKLIK, true, SceneAntialiasing.BALANCED);
        sahne.setFill(ARKA);
        sahne.setCamera(kamera);
        getChildren().add(sahne);

        setOnMousePressed(this::fareyiHatirla);
        setOnMouseDragged(e -> {
            donus.setAngle(donus.getAngle() - (e.getSceneX() - fareX) * FARE_HASSASIYETI);
            double yeniEgim = egim.getAngle() + (e.getSceneY() - fareY) * FARE_HASSASIYETI;
            egim.setAngle(Math.max(0, Math.min(EN_DIK_EGIM, yeniEgim)));
            fareyiHatirla(e);
        });
    }

    private void fareyiHatirla(MouseEvent e) {
        fareX = e.getSceneX();
        fareY = e.getSceneY();
    }

    private void yapiyiKur() {
        double en = otopark.alanUzunlugu() + 2 * DOSEME_PAYI;
        double derinlik = Otopark.DERINLIK + 2 * DOSEME_PAYI;
        for (int kat = 0; kat < otopark.getKatSayisi(); kat++) {
            yapi.getChildren().add(kutu(en, DOSEME_KALINLIGI, derinlik, DOSEME, 0, katY(kat), 0));
            Text yazi = new Text(-en / 2 - KAT_YAZISI_UZAKLIGI, katY(kat), Otopark.katAdi(kat));
            yazi.setFont(KAT_YAZISI_FONTU);
            yazi.setFill(YAZI);
            yapi.getChildren().add(yazi);
        }
        for (int i = 0; i < otopark.getKapasite(); i++) {
            yapi.getChildren().add(kutu(Otopark.YER_GENISLIGI - YER_ARALIGI, YER_KALINLIGI, Otopark.DERINLIK,
                    zeminRengi(otopark.getYer(i)), yerX(i), yerY(i) - YER_KALINLIGI / 2, 0));
        }
        // zeminden en üst kata kadar dört köşede kolon
        double boy = katY(0) - katY(otopark.getKatSayisi() - 1);
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                yapi.getChildren().add(kutu(KOLON_KALINLIGI, boy, KOLON_KALINLIGI, DOSEME,
                        x * (en - KOLON_KALINLIGI) / 2, 0, z * (derinlik - KOLON_KALINLIGI) / 2));
            }
        }
    }

    @Override
    void guncelle() {
        araclar.getChildren().clear();
        for (int i = 0; i < otopark.getKapasite(); i++) {
            ParkYeri yer = otopark.getYer(i);
            if (yer.getArac() != null) {
                aracEkle(yer.getArac(), yer.rezerveMi(), yerX(i), yerY(i) - YER_KALINLIGI);
            }
        }
    }

    /** Aracın gövdesi ve kabini; altY: üzerinde durduğu yerin yüksekliği. Rezervasyonda yalnızca kenar çizgileri. */
    private void aracEkle(Arac a, boolean rezerve, double x, double altY) {
        Color renk = Color.web(a.getRenk());
        Box govde = kutu(ARAC_ENI, ARAC_YUKSEKLIGI, Otomobil.UZUNLUK, renk, x, altY - ARAC_YUKSEKLIGI / 2, 0);
        araclar.getChildren().add(govde);
        if (rezerve) {
            govde.setDrawMode(DrawMode.LINE);
            return;
        }
        double kabinBoyu = ARAC_YUKSEKLIGI * KABIN_ORANI;
        araclar.getChildren().add(kutu(ARAC_ENI * KABIN_ENI_ORANI, kabinBoyu, Otomobil.UZUNLUK * KABIN_ORANI,
                renk.darker(), x, altY - ARAC_YUKSEKLIGI - kabinBoyu / 2, 0));
    }

    /** Ortası (x, y, z) olan, verilen boyda ve renkte kutu. */
    private static Box kutu(double en, double boy, double derinlik, Color renk, double x, double y, double z) {
        Box b = new Box(en, boy, derinlik);
        b.setMaterial(new PhongMaterial(renk));
        b.setTranslateX(x);
        b.setTranslateY(y);
        b.setTranslateZ(z);
        return b;
    }

    /** Katın döşemesinin yüksekliği; yapı ortalansın diye alt katlar artı, üst katlar eksi. */
    private double katY(int kat) {
        return ((otopark.getKatSayisi() - 1) / 2.0 - kat) * KAT_YUKSEKLIGI;
    }

    private double yerX(int i) {
        return (i % otopark.getKatKapasitesi() + 0.5) * Otopark.YER_GENISLIGI - otopark.alanUzunlugu() / 2;
    }

    /** i. yerin bulunduğu döşemenin üst yüzü. */
    private double yerY(int i) {
        return katY(otopark.katNo(i)) - DOSEME_KALINLIGI / 2;
    }
}
