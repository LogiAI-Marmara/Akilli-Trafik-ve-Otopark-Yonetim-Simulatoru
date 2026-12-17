package trafik.arayuz;

import javafx.geometry.Point3D;
import javafx.scene.AmbientLight;
import javafx.scene.DirectionalLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import trafik.model.Otopark;
import trafik.model.ParkYeri;
import trafik.model.YerTipi;

/**
 * Otoparkın 3D görünümü: beton katlar üst üste, her katta koridorun iki yanında karşılıklı park yerleri, katların iki ucunda
 * rampalar. Fareyle döndürülür.
 * Yerleşim ve bütün ölçüler modeldeki otoparktan (yer ve kat sayısından) gelir; kamera yapıyı dolduracak kadar yaklaşır.
 * Eksenler: x şerit boyunca, y aşağı (üst kat eksi yöndedir), z yoldan otoparkın içine doğru. Ortası (0, 0, 0)'dır.
 */
class KatGorunumu3D extends KatGorunumu {
    private static final double GENISLIK = 620;
    private static final double YUKSEKLIK = 400;
    private static final Color ARKA = Color.web("#b9c4cf");
    private static final Color ZEMIN = Color.web("#8d9690");
    private static final Color BETON = Color.web("#55595e");
    private static final Color DUVAR = Color.web("#6b7076");
    private static final Color RAMPA = Color.web("#8a8378");
    private static final Color KOLON = Color.web("#787d83");
    private static final Color CIZGI = Color.web("#f4f4f0");
    private static final Color YAZI = Color.web("#ffffff");
    private static final Color ORTAM_ISIGI = Color.web("#8b8f96");
    private static final Color GUNES = Color.web("#c4bfb2");
    private static final Point3D GUNES_YONU = new Point3D(0.5, 1, 0.7);

    // ---- Yapı (harita birimiyle) ----
    private static final double KAT_YUKSEKLIGI = 34;
    private static final double DOSEME_KALINLIGI = 4;
    /** Döşeme yerlerin dışına bu kadar taşar; duvar ve kolonlar bu payda durur. */
    private static final double KENAR_PAYI = 4;
    private static final double DUVAR_YUKSEKLIGI = 5;
    private static final double DUVAR_KALINLIGI = 1.6;
    private static final double KOLON_KALINLIGI = 3.6;
    private static final double CIZGI_ENI = 0.8;
    /** Çizgi ve boyalar döşemenin bu kadar üstündedir (döşemeyle aynı düzlemde titremesinler). */
    private static final double BOYA_KALINLIGI = 0.25;
    private static final double KESIK_BOYU = 6;
    private static final double ZEMIN_PAYI = 40;
    private static final Font KAT_YAZISI_FONTU = Font.font("Segoe UI", FontWeight.BOLD, 7);
    private static final double KAT_YAZISI_PAYI = 5;

    // ---- Kamera ----
    private static final double GORUS_ACISI = 30;
    private static final double GORUS_SONU = 5000;
    private static final double ILK_EGIM = 24;
    private static final double ILK_DONUS = 32;
    /** Yapı görüntünün kenarlarına değmesin diye bırakılan pay. */
    private static final double KAMERA_PAYI = 1.08;
    /** Fare bir piksel gidince yapının kaç derece döneceği. */
    private static final double FARE_HASSASIYETI = 0.5;
    /** Eğim 0 iken yapıya yandan, EN_DIK_EGIM iken tam tepeden bakılır; altına geçilmez. */
    private static final double EN_DIK_EGIM = 90;

    private final double en;             // döşemenin x ve z yönündeki boyu
    private final double tamEn;          // rampalarla birlikte x yönündeki boy
    private final double derinlik;
    private final Group yapi = new Group();      // döşemeler, duvarlar, çizgiler ve yazılar: hiç değişmez
    private final Group araclar = new Group();   // her güncellemede yeniden kurulur
    private final Rotate egim = new Rotate(ILK_EGIM, Rotate.X_AXIS);
    private final Rotate donus = new Rotate(ILK_DONUS, Rotate.Y_AXIS);
    private final PerspectiveCamera kamera = new PerspectiveCamera(true);
    private double fareX;
    private double fareY;

    KatGorunumu3D(Otopark otopark) {
        super(otopark);
        en = otopark.alanUzunlugu() + 2 * KENAR_PAYI;
        derinlik = Otopark.DERINLIK + 2 * KENAR_PAYI;
        tamEn = otopark.rampaVarMi() ? en + 2 * Otopark.RAMPA_BOYU : en;
        for (int kat = 0; kat < otopark.getKatSayisi(); kat++) {
            katKur(kat);
        }
        for (int i = 0; i < otopark.getKapasite(); i++) {
            yerCiz(i);
        }
        ekle(kutu(tamEn + 2 * ZEMIN_PAYI, 1, derinlik + 2 * ZEMIN_PAYI, ZEMIN, 0, katY(0) + DOSEME_KALINLIGI, 0));

        Group dunya = new Group(yapi, araclar);
        dunya.getTransforms().addAll(egim, donus);
        DirectionalLight gunes = new DirectionalLight(GUNES);
        gunes.setDirection(GUNES_YONU);

        kamera.setFieldOfView(GORUS_ACISI);
        kamera.setFarClip(GORUS_SONU);
        // true: yakındaki kutu uzaktakini örtsün (derinlik tamponu)
        SubScene sahne = new SubScene(new Group(dunya, gunes, new AmbientLight(ORTAM_ISIGI)),
                GENISLIK, YUKSEKLIK, true, SceneAntialiasing.BALANCED);
        sahne.setFill(ARKA);
        sahne.setCamera(kamera);
        getChildren().add(sahne);
        kamerayiYaklastir();

        setOnMousePressed(this::fareyiHatirla);
        setOnMouseDragged(e -> {
            donus.setAngle(donus.getAngle() - (e.getSceneX() - fareX) * FARE_HASSASIYETI);
            double yeniEgim = egim.getAngle() + (e.getSceneY() - fareY) * FARE_HASSASIYETI;
            egim.setAngle(Math.max(0, Math.min(EN_DIK_EGIM, yeniEgim)));
            kamerayiYaklastir();
            fareyiHatirla(e);
        });
    }

    private void fareyiHatirla(MouseEvent e) {
        fareX = e.getSceneX();
        fareY = e.getSceneY();
    }

    /**
     * Kamerayı, dönmüş yapının tam sığdığı en yakın yere koyar. Yapının sekiz köşesi döndürülür; her köşenin görüş
     * açısının içinde kalması için gereken uzaklıkların en büyüğü alınır.
     */
    private void kamerayiYaklastir() {
        double aciTanjanti = Math.tan(Math.toRadians(GORUS_ACISI / 2));
        double yariBoy = katY(0) + DOSEME_KALINLIGI;
        double uzaklik = 0;
        for (int kose = 0; kose < 8; kose++) {
            double x = (kose & 1) == 0 ? -tamEn / 2 : tamEn / 2;
            double y = (kose & 2) == 0 ? -yariBoy : yariBoy;
            double z = (kose & 4) == 0 ? -derinlik / 2 : derinlik / 2;
            Point3D p = egim.transform(donus.transform(x, y, z));
            double yatay = Math.abs(p.getX()) * YUKSEKLIK / GENISLIK;
            uzaklik = Math.max(uzaklik, Math.max(Math.abs(p.getY()), yatay) / aciTanjanti - p.getZ());
        }
        kamera.setTranslateZ(-uzaklik * KAMERA_PAYI);
    }

    // ---------------- Yapı ----------------

    /** Katın döşemesi, kenar duvarları, koridor çizgisi, adı ve üstündeki katı taşıyan kolonlar. */
    private void katKur(int kat) {
        double ust = katY(kat);
        ekle(kutu(en, DOSEME_KALINLIGI, derinlik, BETON, 0, ust + DOSEME_KALINLIGI / 2, 0));
        double duvarY = ust - DUVAR_YUKSEKLIGI / 2;
        double kenarX = en / 2 - DUVAR_KALINLIGI / 2;
        double kenarZ = derinlik / 2 - DUVAR_KALINLIGI / 2;
        boolean yukariRampa = kat + 1 < otopark.getKatSayisi();
        boolean asagiRampa = kat > 0;
        double duvarBoyu = (derinlik - Otopark.KORIDOR) / 2;
        for (int yan = -1; yan <= 1; yan += 2) {
            // iki uçtaki duvarda koridorun önü, oraya rampa kolu bağlanıyorsa açıktır: alt kol z > 0, üst kol z < 0 tarafındadır
            for (int uc = -1; uc <= 1; uc += 2) {
                ekle(kutu(DUVAR_KALINLIGI, DUVAR_YUKSEKLIGI, duvarBoyu, DUVAR, uc * kenarX, duvarY, yan * (derinlik - duvarBoyu) / 2));
                if (!(yan > 0 ? yukariRampa : asagiRampa)) {
                    ekle(kutu(DUVAR_KALINLIGI, DUVAR_YUKSEKLIGI, Otopark.KORIDOR / 2, DUVAR, uc * kenarX, duvarY, yan * Otopark.RAMPA_KOLU));
                }
                if (yan > 0 && yukariRampa) {
                    rampaKur(uc, ust);
                }
            }
        }
        // zemin katta yola bakan ve arkadaki duvarda giriş boşluğu vardır; girişin ortası x = girisX
        double bosluk = kat == 0 ? Otopark.GIRIS_GENISLIGI : 0;
        for (int yan = -1; yan <= 1; yan += 2) {
            double solBoy = girisX() - bosluk / 2 + en / 2;
            double sagBoy = en / 2 - girisX() - bosluk / 2;
            ekle(kutu(solBoy, DUVAR_YUKSEKLIGI, DUVAR_KALINLIGI, DUVAR, -en / 2 + solBoy / 2, duvarY, yan * kenarZ));
            ekle(kutu(sagBoy, DUVAR_YUKSEKLIGI, DUVAR_KALINLIGI, DUVAR, en / 2 - sagBoy / 2, duvarY, yan * kenarZ));
        }
        for (double x = -en / 2 + KENAR_PAYI + KESIK_BOYU; x < en / 2 - KENAR_PAYI; x += 2 * KESIK_BOYU) {
            ekle(boya(KESIK_BOYU, CIZGI_ENI, CIZGI, x, ust, 0));
        }
        // katın adı yola bakan duvarın yüzüne yazılır
        Text ad = new Text(-en / 2 + KAT_YAZISI_PAYI, ust + DOSEME_KALINLIGI / 2, Otopark.katAdi(kat));
        ad.setFont(KAT_YAZISI_FONTU);
        ad.setFill(YAZI);
        ad.setTranslateZ(-derinlik / 2 - BOYA_KALINLIGI);
        ekle(ad);
        if (kat + 1 < otopark.getKatSayisi()) {
            kolonlariKur(ust);
        }
    }

    /**
     * altY yüksekliğindeki kattan bir üsttekine giden rampa, yapının uc (1 ya da -1) tarafında: alt kol dışarı doğru yarım kat
     * yükselir, düzlükte dönülür, üst kol geri gelirken kalan yarım katı çıkar.
     */
    private void rampaKur(int uc, double altY) {
        double egim = Otopark.RAMPA_BOYU - Otopark.RAMPA_DUZLUGU;
        double yarimKat = KAT_YUKSEKLIGI / 2;
        double kolEni = Otopark.KORIDOR / 2;
        rampaKoluKur(uc, altY, altY - yarimKat, Otopark.RAMPA_KOLU);
        rampaKoluKur(uc, altY - KAT_YUKSEKLIGI, altY - yarimKat, -Otopark.RAMPA_KOLU);
        double duzlukX = uc * (en / 2 + egim + Otopark.RAMPA_DUZLUGU / 2);
        double duzlukY = altY - yarimKat;
        ekle(kutu(Otopark.RAMPA_DUZLUGU, DOSEME_KALINLIGI, Otopark.KORIDOR, RAMPA, duzlukX, duzlukY + DOSEME_KALINLIGI / 2, 0));
        ekle(kutu(DUVAR_KALINLIGI, DUVAR_YUKSEKLIGI, Otopark.KORIDOR, DUVAR,
                uc * (en / 2 + Otopark.RAMPA_BOYU - DUVAR_KALINLIGI / 2), duzlukY - DUVAR_YUKSEKLIGI / 2, 0));
        // düzlüğü yere bağlayan ayak
        double yer = katY(0) + DOSEME_KALINLIGI;
        double ayakUstu = duzlukY + DOSEME_KALINLIGI;
        ekle(kutu(KOLON_KALINLIGI, yer - ayakUstu, kolEni, KOLON, duzlukX, (yer + ayakUstu) / 2, 0));
    }

    /** Rampanın bir kolu: yapının kenarında icY, düzlükte disY yüksekliğinde olan eğik döşeme ve dış kenarındaki duvar. */
    private void rampaKoluKur(int uc, double icY, double disY, double z) {
        double egim = Otopark.RAMPA_BOYU - Otopark.RAMPA_DUZLUGU;
        double boy = Math.hypot(egim, disY - icY);
        double ortaX = uc * (en / 2 + egim / 2);
        double ortaY = (icY + disY) / 2;
        double aci = Math.toDegrees(Math.atan2(disY - icY, uc * egim));
        double kolEni = Otopark.KORIDOR / 2;
        Box doseme = kutu(boy, DOSEME_KALINLIGI, kolEni, RAMPA, ortaX, ortaY + DOSEME_KALINLIGI / 2, z);
        Box duvar = kutu(boy, DUVAR_YUKSEKLIGI, DUVAR_KALINLIGI, DUVAR, ortaX, ortaY - DUVAR_YUKSEKLIGI / 2,
                z + Math.signum(z) * (kolEni - DUVAR_KALINLIGI) / 2);
        for (Box b : new Box[] {doseme, duvar}) {
            b.setRotationAxis(Rotate.Z_AXIS);
            b.setRotate(aci);
            ekle(b);
        }
    }

    /** Kolonlar iki uzun kenarda: köşelerde ve giriş boşluğunun iki yanında. */
    private void kolonlariKur(double altY) {
        double boy = KAT_YUKSEKLIGI - DOSEME_KALINLIGI;
        double kenar = en / 2 - KOLON_KALINLIGI / 2;
        double yariGiris = Otopark.GIRIS_GENISLIGI / 2;
        for (double x : new double[] {-kenar, girisX() - yariGiris, girisX() + yariGiris, kenar}) {
            for (int yan = -1; yan <= 1; yan += 2) {
                ekle(kutu(KOLON_KALINLIGI, boy, KOLON_KALINLIGI, KOLON, x, altY - boy / 2,
                        yan * (derinlik - KOLON_KALINLIGI) / 2));
            }
        }
    }

    /** Yerin iki yanındaki beyaz çizgi; özel yerse mavi ya da yeşil boyalı zemini. */
    private void yerCiz(int i) {
        double y = katY(otopark.katNo(i));
        YerTipi tip = otopark.getYer(i).getTip();
        if (tip != YerTipi.NORMAL) {
            ekle(boya(Otopark.YER_GENISLIGI - 2 * CIZGI_ENI, Otopark.YER_BOYU,
                    tip == YerTipi.SARJ ? Cizim.SARJ_YESILI : Cizim.ENGELLI_MAVISI, yerX(i), y, yerZ(i)));
        }
        for (int yan = -1; yan <= 1; yan += 2) {
            ekle(boya(CIZGI_ENI, Otopark.YER_BOYU, CIZGI, yerX(i) + yan * Otopark.YER_GENISLIGI / 2, y, yerZ(i)));
        }
    }

    @Override
    void guncelle() {
        araclar.getChildren().clear();
        for (int i = 0; i < otopark.getKapasite(); i++) {
            ParkYeri yer = otopark.getYer(i);
            if (yer.getArac() == null) {
                continue;
            }
            Node arac = yer.rezerveMi() ? Arac3D.rezerveKutusu() : new Arac3D(Color.web(yer.getArac().getRenk()));
            Group yerinde = new Group(arac);
            yerinde.setTranslateX(yerX(i));
            yerinde.setTranslateY(katY(otopark.katNo(i)));
            yerinde.setTranslateZ(yerZ(i));
            yerinde.setRotationAxis(Rotate.Y_AXIS);
            yerinde.setRotate(otopark.uzakSiradaMi(i) ? 0 : 180);       // burnu koridorun tersine bakar
            araclar.getChildren().add(yerinde);
        }
    }

    // ---------------- Yardımcılar ----------------

    private void ekle(Node n) {
        yapi.getChildren().add(n);
    }

    /** Katın üstüne basılan yüzeyin yüksekliği; yapı ortalansın diye alt katlar artı, üst katlar eksi. */
    private double katY(int kat) {
        return ((otopark.getKatSayisi() - 1) / 2.0 - kat) * KAT_YUKSEKLIGI;
    }

    /** Girişin x'i: sıradaki yer sayısı tekse giriş tam ortada değildir. */
    private double girisX() {
        return otopark.getSeritKonumu() - otopark.alanBaslangici() - otopark.alanUzunlugu() / 2;
    }

    private double yerX(int i) {
        return girisX() + otopark.yerIleri(i);
    }

    private double yerZ(int i) {
        return otopark.yerIceri(i) - Otopark.DERINLIK / 2;
    }

    /** y yüksekliğindeki döşemenin üstüne sürülmüş ince boya. */
    private static Box boya(double en, double derinlik, Color renk, double x, double y, double z) {
        return kutu(en, BOYA_KALINLIGI, derinlik, renk, x, y - BOYA_KALINLIGI / 2, z);
    }

    /** Ortası (x, y, z) olan, verilen boyda, mat renkte kutu. */
    static Box kutu(double en, double boy, double derinlik, Color renk, double x, double y, double z) {
        Box b = new Box(en, boy, derinlik);
        b.setMaterial(mat(renk));
        b.setTranslateX(x);
        b.setTranslateY(y);
        b.setTranslateZ(z);
        return b;
    }

    /** Parlama rengi verilmeyen malzeme mattır. */
    static PhongMaterial mat(Color renk) {
        return new PhongMaterial(renk);
    }
}
