package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import trafik.model.Arac;
import trafik.model.AracDurumu;
import trafik.model.Bildirim;
import trafik.model.Bina;
import trafik.model.Harita;
import trafik.model.Insan;
import trafik.model.IsikRengi;
import trafik.model.Kavsak;
import trafik.model.Kaza;
import trafik.model.Nokta;
import trafik.model.Otopark;
import trafik.model.SehirGirisi;
import trafik.model.Serit;
import trafik.model.Simulasyon;
import trafik.model.Takvim;
import trafik.model.YerTipi;
import trafik.model.YayaGecidi;
import trafik.model.Yol;
import trafik.model.Ziyaret;

/**
 * Simülasyonu Canvas'a çizer. Model koordinatları (1140 x 740) pencereye sığacak şekilde ölçeklenir.
 * Yollar, ışıklar, otoparklar, seçili aracın rotası ve yazılar burada; binalar ve park SehirSusleri'nde,
 * araçlar AracCizici'de çizilir. Ölçüler modelden (şerit genişliği, otopark derinliği) türetilir.
 */
public class HaritaCizici {
    // ---- Renkler (gece şehir paleti: koyu zemin, açık gri, tek vurgu amber) ----
    static final Color ARKA = Color.web("#0d1116");
    static final Color AMBER = Color.web("#f2a93b");
    static final Color ENGELLI_MAVISI = Color.web("#2467c9");
    static final Color SARJ_YESILI = Color.web("#1f8f5f");
    static final Color KIRMIZI = Color.web("#e5534b");
    private static final Color ZEMIN = Color.web("#141a21");
    private static final Color KALDIRIM = Color.web("#222a33");
    private static final Color ASFALT = Color.web("#2b313a");
    private static final Color YAZI = Color.web("#d5dbe3");
    private static final Color SOLUK_YAZI = Color.web("#8b97a5");
    private static final Color YESIL = Color.web("#4cc38a");
    private static final Color SARI = Color.web("#f2c94c");
    private static final Color SONUK_LAMBA = Color.web("#4a5360");
    private static final Color ORTA_CIZGI = Color.web("#e0b450", 0.45);
    private static final Color DURMA_CIZGISI = Color.web("#ffffff", 0.55);
    private static final Color YAYA_GECIDI = Color.web("#ffffff", 0.16);
    private static final Color DUGMELI_GECIT = Color.web("#ffffff", 0.75);
    private static final Color PARK_CIZGISI = Color.web("#ffffff", 0.22);
    private static final Color KAPALI_YOL = Color.web("#3a1618", 0.55);
    private static final Color CUKUR = Color.web("#3b2c1c");
    private static final Color KONI = Color.web("#ff7a1a");
    private static final Color BARIYER_BEYAZ = Color.web("#f0f0f0");
    private static final Color KAPALI_ZEMIN = Color.web("#1a0b0c", 0.9);
    private static final Color KARARTMA = Color.web("#000000", 0.55);
    private static final Color OTOPARK_ZEMINI = Color.web("#1d232c");
    private static final Color BILDIRIM_ZEMINI = Color.web("#e8ecf1");
    private static final Color BILDIRIM_YAZISI = Color.web("#141a21");
    private static final Color ISIK_KUTUSU = Color.web("#0a0d11");
    private static final Color ETIKET_ZEMINI = ARKA.deriveColor(0, 1, 1, 0.85);
    private static final Color SOKAK_LAMBASI = AMBER.deriveColor(0, 1, 1, 0.11);
    private static final Color SAYI_KUTUSU = ISIK_KUTUSU.deriveColor(0, 1, 1, 0.85);
    private static final Color FREN_SERIDI = KIRMIZI.deriveColor(0, 1, 1, 0.55);
    private static final Color ROTA = AMBER.deriveColor(0, 1, 1, 0.9);
    /** Trafik ışığının çevresine yayılan parıltı, lambanın bu kadar saydam hâlidir. */
    private static final double ISIK_PARILTI_OPAKLIGI = 0.55;

    // ---- Yazı tipleri ----
    private static final Font ETIKET_FONTU = Font.font("Segoe UI", FontWeight.BOLD, 10);
    private static final Font SAYI_FONTU = Font.font("Segoe UI", FontWeight.BOLD, 9);
    private static final Font YER_ISARETI_FONTU = Font.font("Segoe UI Symbol", 14);
    private static final Font UST_BILGI_FONTU = Font.font("Segoe UI", FontWeight.BOLD, 11);
    private static final Font IPUCU_FONTU = Font.font("Segoe UI", 11);
    private static final Locale TURKCE = Locale.forLanguageTag("tr");

    // ---- Yol ölçüleri (iki şerit + iki yanda kaldırım) ----
    private static final double ASFALT_GENISLIGI = 2 * Serit.GENISLIK;
    private static final double KALDIRIM_KALINLIGI = 4;
    static final double KALDIRIMLI_YOL_GENISLIGI = ASFALT_GENISLIGI + 2 * KALDIRIM_KALINLIGI;
    /** Yol çizgilerinin şerit kenarına bıraktığı boşluk. */
    private static final double CIZGI_KENAR_PAYI = 0.5;
    private static final double ORTA_CIZGI_KALINLIGI = 1.2;
    private static final double ORTA_CIZGI_KESIGI = 9;
    private static final double ORTA_CIZGI_BOSLUGU = 7;
    private static final double DURMA_CIZGISI_KALINLIGI = 2;
    /** Yaya geçidi şeridin başlangıcından geriye, kavşağa doğru uzanır. */
    private static final double YAYA_GECIDI_BOYU = 6;
    private static final double YAYA_GECIDI_PAYI = 1.5;
    private static final double YAYA_CIZGISI_ARALIGI = 4;
    private static final double YAYA_CIZGISI_KALINLIGI = 2;
    /** Kapalı yolun iki ucundaki bariyerler: uçtan uzaklık, parça sayısı ve kalınlık. */
    private static final double BARIYER_UZAKLIGI = 6;
    private static final int BARIYER_PARCASI = 6;
    private static final double BARIYER_KALINLIGI = 4;
    /** Kaza etiketi şerit ortasından bu kadar sağda, yolun dışındadır. */
    private static final double KAZA_ETIKETI_UZAKLIGI = 24;
    /** Yol çalışması: yolun ortasındaki çukur ve çevresindeki koniler. */
    private static final double CUKUR_BOYU = 140;
    private static final double CUKUR_ENI = 14;
    private static final double KONI_ARALIGI = 20;
    private static final double KONI_PAYI = 4;
    private static final double KONI_YARICAPI = 2.4;
    private static final double SOKAK_LAMBASI_YARICAPI = 75;

    // ---- Işıklar ----
    /** Işık, durma çizgisinin bu kadar gerisinde ve şerit kenarının bu kadar dışında (kaldırımda) durur. */
    private static final double ISIK_GERISI = 2;
    private static final double ISIK_KALDIRIMDA = 6;
    private static final double ISIK_PARILTI_YARICAPI = 10;
    private static final double ISIK_KUTUSU_YARICAPI = 4.2;
    private static final double ISIK_LAMBA_YARICAPI = 2.9;
    /** Bekleyen araç sayısı kutusu: ışığın gerisinde ve dışında. */
    private static final double SAYI_GERISI = 16;
    private static final double SAYI_KALDIRIMDA = 15;
    private static final double SAYI_KUTU_ENI = 14;
    private static final double SAYI_KUTU_BOYU = 12;
    private static final double KUTU_KENAR_KALINLIGI = 1;
    /** Yaya ışığı bekleyenlerin kavşak tarafında, sayı kutusu öbür tarafındadır. */
    private static final double YAYA_ISIGI_GERISI = 7;
    private static final double YAYA_SAYISI_ILERISI = 24;

    // ---- Otoparklar ----
    private static final double OTOPARK_KENAR_KALINLIGI = 1.5;
    private static final double YER_CIZGISI_KALINLIGI = 1;
    /** Park yeri çizgileri yol tarafında ve dış kenarda bu kadar kısa kesilir. */
    private static final double YER_CIZGISI_IC_PAYI = 5;
    private static final double YER_CIZGISI_DIS_PAYI = 2;
    /** Rezerve yer çerçevesi park yerinin kenarlarından bu kadar içeride. */
    private static final double REZERVE_YAN_PAYI = 3;
    private static final double REZERVE_DIS_PAYI = 4;
    /** Otopark yazısı yatay otoparkta dış kenarın ötesinde, dikey otoparkta alanın önündedir. */
    private static final double YAZI_UZAKLIGI = 15;
    /** Dikey otoparkta yazı, yola taşmasın diye şeritten bu kadar sağda ortalanır. */
    private static final double DIKEY_YAZI_YANA = 96;
    /** Bildirim balonu bu kadar saniye görünür, son BILDIRIM_SONME_SURESI içinde söner. */
    private static final double BILDIRIM_SURESI = 5;
    private static final double BILDIRIM_SONME_SURESI = 1;
    /** Balon girişin karşısında, yolun öbür tarafındadır; dikey yolda yazı yola taşmasın diye daha uzakta durur. */
    private static final double BILDIRIM_UZAKLIGI = 40;
    private static final double BILDIRIM_DIKEY_UZAKLIGI = 110;
    private static final double BILDIRIM_ARALIGI = 18;
    private static final double KUYRUK_YARI_ENI = 5;
    /** Doluluk bu oranı geçince otopark sarı, tam dolunca kırmızı görünür. */
    private static final double DOLULUK_UYARI_ORANI = 0.7;

    // ---- Seçili araç ve rotası ----
    private static final double SECIM_HALKASI_YARICAPI = 15;
    private static final double SECIM_HALKASI_KALINLIGI = 1.6;
    private static final double ROTA_KALINLIGI = 2.4;
    private static final double ROTA_KESIGI = 7;
    private static final double ROTA_BOSLUGU = 6;
    /** Rota çizgisinin akma hızı (birim/sn). */
    private static final double ROTA_AKIS_HIZI = 24;
    /** Hedefteki halka saniyede bu kadar kez büyüyüp söner. */
    private static final double NABIZ_HIZI = 1.5;
    private static final double NABIZ_EN_KUCUK = 6;
    private static final double NABIZ_BUYUMESI = 5;
    private static final double NABIZ_KALINLIGI = 2;
    private static final double HEDEF_NOKTASI_YARICAPI = 3;
    /** Hedef seçerken seçeneklerin halkası rotanın ucundakinden bu kadar büyüktür. */
    private static final double SECENEK_HALKASI_KATI = 2.5;

    private static final double FREN_SERIDI_YARI_ENI = 4.5;

    // ---- Yazı kutuları ----
    private static final double ETIKET_YAN_PAYI = 6;
    private static final double ETIKET_BOYU = 16;
    /** Kapı etiketi kapıdan şehre giren şeridin bu kadar ilerisinde, yolun bu kadar solunda. */
    private static final double KAPI_ETIKETI_ILERISI = 46;
    private static final double KAPI_ETIKETI_SOLDA = 38;
    /** Ekranın sol üst ve sol alt köşesindeki bilgi kutuları. */
    private static final double KOSE_BOSLUGU = 12;
    private static final double BILGI_YAN_PAYI = 10;
    private static final double UST_BILGI_YUKSEKLIGI = 24;
    private static final double IPUCU_YUKSEKLIGI = 22;

    private final Canvas canvas;
    private final AracCizici aracCizici = new AracCizici();
    private final HavaCizici havaCizici = new HavaCizici();
    private SehirSusleri susler;
    private Harita susHaritasi;      // süsler bu harita için hazırlandı
    private double olcek = 1;
    private double kaymaX = 0;
    private double kaymaY = 0;

    public HaritaCizici(Canvas canvas) {
        this.canvas = canvas;
    }

    /** Fare koordinatını harita koordinatına çevirir. */
    public Nokta ekrandanHaritaya(double x, double y) {
        return new Nokta((x - kaymaX) / olcek, (y - kaymaY) / olcek);
    }

    /** Harita noktasının canvas üzerindeki yeri. */
    public Point2D haritadanEkrana(Nokta p) {
        return new Point2D(p.getX() * olcek + kaymaX, p.getY() * olcek + kaymaY);
    }

    /** hedefSeciliyor: seçili araca yeni hedef seçiliyor; seçilebilecek kapı ve otoparklar işaretlenir. */
    public void ciz(Simulasyon sim, Arac secili, boolean hedefSeciliyor, double zaman) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        g.setFill(ARKA);
        g.fillRect(0, 0, w, h);

        Harita harita = sim.getHarita();
        if (harita != susHaritasi) {
            susler = new SehirSusleri(harita);
            susHaritasi = harita;
        }
        olcek = Math.min(w / Harita.GENISLIK, h / Harita.YUKSEKLIK);
        kaymaX = (w - Harita.GENISLIK * olcek) / 2;
        kaymaY = (h - Harita.YUKSEKLIK * olcek) / 2;

        g.save();
        g.translate(kaymaX, kaymaY);
        g.scale(olcek, olcek);
        g.setFill(ZEMIN);
        g.fillRect(0, 0, Harita.GENISLIK, Harita.YUKSEKLIK);

        susler.ciz(g, !sim.isElektrikKesik());
        yollariCiz(g, harita);
        if (!sim.isElektrikKesik()) {
            sokakLambalariCiz(g, harita);
        }
        for (Otopark o : harita.getOtoparklar()) {
            BinaCizici.yurumeYoluCiz(g, o);
            otoparkCiz(g, o);
        }
        for (Bina b : harita.getBinalar()) {
            BinaCizici.ciz(g, b);
        }
        if (secili != null) {
            rotaCiz(g, secili, zaman);
            frenMesafesiCiz(g, secili);
        }
        for (Arac a : sim.getAraclar()) {
            if (!a.ustKattaMi()) {
                aracCizici.ciz(g, a, zaman);
            }
        }
        for (Arac a : sim.getAraclar()) {
            yuruyenleriCiz(g, a.getZiyaret());
        }
        if (secili != null) {
            Nokta m = secili.getMerkez();
            g.setStroke(AMBER);
            g.setLineWidth(SECIM_HALKASI_KALINLIGI);
            g.setLineDashes();
            cember(g, m, SECIM_HALKASI_YARICAPI);
        }
        isiklariCiz(g, harita, sim.isAkilliTrafik());
        for (YayaGecidi gecit : harita.getYayaGecitleri()) {
            yayaGecidiCiz(g, gecit, sim.isElektrikKesik());
        }
        for (Yol y : harita.getYollar()) {
            kazaEtiketiCiz(g, y.getGidis());
            kazaEtiketiCiz(g, y.getDonus());
        }
        for (Otopark o : harita.getOtoparklar()) {
            bildirimleriCiz(g, o, sim.getSure());
        }
        havaCizici.ciz(g, sim.getHava(), zaman);
        kapiEtiketleriCiz(g, harita);
        if (hedefSeciliyor) {
            hedefleriIsaretle(g, harita, zaman);
        }
        g.restore();

        ustBilgiCiz(g, sim);
        ipucuCiz(g, h, hedefSeciliyor ? secili + " nereye gitsin? Bir kapıya ya da otoparka tıkla (vazgeçmek için boş yere tıkla)"
                : "Araca tıkla: bilgisini ve rotasını gör   ·   Otoparka tıkla: penceresini aç   ·   Yaya geçidine tıkla: yaya ekle   ·   Yola tıkla: kapat, yol çalışması ya da kaza",
                hedefSeciliyor ? AMBER : SOLUK_YAZI);
    }

    // ---------------- Yollar ----------------

    private void yollariCiz(GraphicsContext g, Harita harita) {
        g.setLineCap(StrokeLineCap.BUTT);
        g.setLineDashes();
        // önce kaldırım, sonra üstüne daha dar asfalt: kenarda kaldırım görünür
        yolZemini(g, harita, KALDIRIMLI_YOL_GENISLIGI, KALDIRIM);
        yolZemini(g, harita, ASFALT_GENISLIGI, ASFALT);

        g.setLineDashes(ORTA_CIZGI_KESIGI, ORTA_CIZGI_BOSLUGU);
        for (Yol y : harita.getYollar()) {
            Serit s = y.getGidis();
            cizgi(g, yolOrtasi(s, 0), yolOrtasi(s, s.getUzunluk()), ORTA_CIZGI_KALINLIGI, ORTA_CIZGI);
        }
        g.setLineDashes();

        double seritYarisi = Serit.GENISLIK / 2 - CIZGI_KENAR_PAYI;
        double asfaltYarisi = ASFALT_GENISLIGI / 2 - YAYA_CIZGISI_ARALIGI / 2;
        for (Kavsak k : harita.getKavsaklar()) {
            for (Serit s : k.getGelenSeritler()) {
                double durma = s.getUzunluk() - DURMA_CIZGISI_KALINLIGI / 2;
                cizgi(g, s.kenarNoktasi(durma, -seritYarisi), s.kenarNoktasi(durma, seritYarisi),
                        DURMA_CIZGISI_KALINLIGI, DURMA_CIZGISI);
            }
            // kavşaktan çıkan her kolda, şeridin başlangıcının gerisinde yaya geçidi (yolun tam genişliğinde)
            for (Serit s : k.getCikanSeritler()) {
                // düğmeli geçidin çizgileri parlaktır
                boolean dugmeli = k.getYayaGecidi() != null && k.getYayaGecidi().getKol() == s;
                for (double t = -asfaltYarisi; t <= asfaltYarisi; t += YAYA_CIZGISI_ARALIGI) {
                    double yan = t - Serit.YOL_ORTASINA_UZAKLIK;
                    cizgi(g, s.kenarNoktasi(-YAYA_GECIDI_BOYU - YAYA_GECIDI_PAYI, yan), s.kenarNoktasi(-YAYA_GECIDI_PAYI, yan),
                            YAYA_CIZGISI_KALINLIGI, dugmeli ? DUGMELI_GECIT : YAYA_GECIDI);
                }
            }
        }
        for (Yol y : harita.getYollar()) {
            if (y.isKapali()) {
                kapaliYolCiz(g, y);
            }
            kazaCiz(g, y.getGidis());
            kazaCiz(g, y.getDonus());
        }
    }

    /** Kaza olan şeridi kırmızıya boyar ve başına bariyer koyar. */
    private void kazaCiz(GraphicsContext g, Serit s) {
        if (s.getKaza() != null) {
            double yari = Serit.GENISLIK / 2;
            dortgen(g, s, 0, s.getUzunluk(), -yari, yari, KAPALI_YOL, null, 0);
            bariyerCiz(g, s, BARIYER_UZAKLIGI, -yari, yari);
        }
    }

    /** Kaza yerinin karşısında, yolun dışında ne olduğunu yazan etiket. */
    private void kazaEtiketiCiz(GraphicsContext g, Serit s) {
        Kaza k = s.getKaza();
        if (k != null) {
            String yazi = k.ekipVardiMi() ? "KAZA  ·  müdahale " + (int) Math.ceil(k.getKalanSure()) + " sn" : "KAZA  ·  ekip yolda";
            etiket(g, yazi, s.kenarNoktasi(k.getArac().getKonum(), KAZA_ETIKETI_UZAKLIGI), Color.WHITE, KIRMIZI);
        }
    }

    /** Yolu enine kesen kırmızı-beyaz bariyer: şeridin konum noktasında, ic ile dis arasında. */
    private static void bariyerCiz(GraphicsContext g, Serit s, double konum, double ic, double dis) {
        double parca = (dis - ic) / BARIYER_PARCASI;
        for (int i = 0; i < BARIYER_PARCASI; i++) {
            cizgi(g, s.kenarNoktasi(konum, ic + i * parca), s.kenarNoktasi(konum, ic + (i + 1) * parca),
                    BARIYER_KALINLIGI, i % 2 == 0 ? KIRMIZI : BARIYER_BEYAZ);
        }
    }

    /** Bütün yolları verilen genişlikte, kavşakları da aynı genişlikte kare olarak boyar. */
    private void yolZemini(GraphicsContext g, Harita harita, double genislik, Color renk) {
        for (Yol y : harita.getYollar()) {
            cizgi(g, y.getA().getKonum(), y.getB().getKonum(), genislik, renk);
        }
        g.setFill(renk);
        for (Kavsak k : harita.getKavsaklar()) {
            g.fillRect(k.getKonum().getX() - genislik / 2, k.getKonum().getY() - genislik / 2, genislik, genislik);
        }
    }

    /** Şeridin başından mesafe kadar ilerideki yol ortası noktası (şeridin solundaki çizgi). */
    private static Nokta yolOrtasi(Serit s, double mesafe) {
        return s.kenarNoktasi(mesafe, -Serit.YOL_ORTASINA_UZAKLIK);
    }

    private void kapaliYolCiz(GraphicsContext g, Yol y) {
        Serit s = y.getGidis();
        cizgi(g, yolOrtasi(s, 0), yolOrtasi(s, s.getUzunluk()), ASFALT_GENISLIGI, KAPALI_YOL);
        // iki uçta, yolu boydan boya kesen kırmızı-beyaz bariyer
        double ic = -ASFALT_GENISLIGI / 2 - Serit.YOL_ORTASINA_UZAKLIK;
        bariyerCiz(g, s, BARIYER_UZAKLIGI, ic, ic + ASFALT_GENISLIGI);
        bariyerCiz(g, s, s.getUzunluk() - BARIYER_UZAKLIGI, ic, ic + ASFALT_GENISLIGI);
        Nokta orta = yolOrtasi(s, s.getUzunluk() / 2);
        if (y.isCalismaVar()) {
            calismaCiz(g, s);
            etiket(g, "YOL ÇALIŞMASI  " + (int) Math.ceil(y.getCalismaKalanSure()) + " dk", orta, AMBER, KAPALI_ZEMIN);
        } else {
            etiket(g, "KAPALI", orta, KIRMIZI, KAPALI_ZEMIN);
        }
    }

    /** Yol çalışması: yolun ortası boyunca kazılmış çukur ve iki yanında koniler. */
    private void calismaCiz(GraphicsContext g, Serit s) {
        double bas = s.getUzunluk() / 2 - CUKUR_BOYU / 2;
        double son = bas + CUKUR_BOYU;
        double ic = -Serit.YOL_ORTASINA_UZAKLIK - CUKUR_ENI / 2;
        dortgen(g, s, bas, son, ic, ic + CUKUR_ENI, CUKUR, AMBER, KUTU_KENAR_KALINLIGI);
        for (double d = bas; d <= son; d += KONI_ARALIGI) {
            for (double yan : new double[] {ic - KONI_PAYI, ic + CUKUR_ENI + KONI_PAYI}) {
                g.setFill(KONI);
                daire(g, s.kenarNoktasi(d, yan), KONI_YARICAPI);
                g.setFill(BARIYER_BEYAZ);
                daire(g, s.kenarNoktasi(d, yan), KONI_YARICAPI / 2);
            }
        }
    }

    private void sokakLambalariCiz(GraphicsContext g, Harita harita) {
        for (Kavsak k : harita.getKavsaklar()) {
            parilti(g, k.getKonum(), SOKAK_LAMBASI_YARICAPI, SOKAK_LAMBASI);
        }
    }

    // ---------------- Işıklar ----------------

    private void isiklariCiz(GraphicsContext g, Harita harita, boolean akilli) {
        double kaldirim = Serit.GENISLIK / 2;      // şerit ortasından kaldırıma uzaklık
        for (Kavsak k : harita.getKavsaklar()) {
            for (Serit s : k.getGelenSeritler()) {
                Nokta p = s.kenarNoktasi(s.getUzunluk() - ISIK_GERISI, kaldirim + ISIK_KALDIRIMDA);
                Color renk = isikRengi(k.isikRengi(s));
                parilti(g, p, ISIK_PARILTI_YARICAPI, renk.deriveColor(0, 1, 1, ISIK_PARILTI_OPAKLIGI));
                g.setFill(ISIK_KUTUSU);
                daire(g, p, ISIK_KUTUSU_YARICAPI);
                g.setFill(renk);
                daire(g, p, ISIK_LAMBA_YARICAPI);

                int bekleyen = s.bekleyenAracSayisi();
                if (bekleyen > 0) {
                    Nokta r = s.kenarNoktasi(s.getUzunluk() - SAYI_GERISI, kaldirim + SAYI_KALDIRIMDA);
                    kutu(g, r.getX() - SAYI_KUTU_ENI / 2, r.getY() - SAYI_KUTU_BOYU / 2, SAYI_KUTU_ENI, SAYI_KUTU_BOYU,
                            SAYI_KUTUSU, akilli ? AMBER : SOLUK_YAZI);
                    ortaliYazi(g, String.valueOf(bekleyen), r, SAYI_FONTU, YAZI);
                }
            }
        }
    }

    /** Düğmeli geçidin ışığı, bekleyen ve geçen yayalar. İstek gidince sayı kutusunun kenarı amber olur. */
    private void yayaGecidiCiz(GraphicsContext g, YayaGecidi gecit, boolean elektrikKesik) {
        Color renk = elektrikKesik ? SONUK_LAMBA : gecit.gecisVarMi() ? YESIL : KIRMIZI;
        for (int yon = -1; yon <= 1; yon += 2) {
            Nokta p = gecit.nokta(-YAYA_ISIGI_GERISI, yon * YayaGecidi.KALDIRIM_UZAKLIGI);
            g.setFill(ISIK_KUTUSU);
            g.fillRect(p.getX() - ISIK_LAMBA_YARICAPI, p.getY() - ISIK_LAMBA_YARICAPI, 2 * ISIK_LAMBA_YARICAPI, 2 * ISIK_LAMBA_YARICAPI);
            g.setFill(renk);
            daire(g, p, ISIK_LAMBA_YARICAPI * 0.8);
        }
        List<Insan> bekleyenler = gecit.getBekleyenler();
        for (int i = 0; i < bekleyenler.size(); i++) {
            InsanCizici.ciz(g, bekleyenler.get(i), gecit.bekleyenKonumu(i));
        }
        for (int i = 0; i < gecit.getGecenler().size(); i++) {
            InsanCizici.ciz(g, gecit.getGecenler().get(i), gecit.gecenKonumu(i));
        }
        if (!bekleyenler.isEmpty()) {
            Nokta r = gecit.nokta(YAYA_SAYISI_ILERISI, YayaGecidi.KALDIRIM_UZAKLIGI);
            kutu(g, r.getX() - SAYI_KUTU_ENI / 2, r.getY() - SAYI_KUTU_BOYU / 2, SAYI_KUTU_ENI, SAYI_KUTU_BOYU,
                    SAYI_KUTUSU, gecit.istekVarMi() ? AMBER : SOLUK_YAZI);
            ortaliYazi(g, String.valueOf(bekleyenler.size()), r, SAYI_FONTU, YAZI);
        }
    }

    /** Park eden araçtan inip binaya giden ya da araca dönen insanlar. */
    private static void yuruyenleriCiz(GraphicsContext g, Ziyaret z) {
        if (z == null) {
            return;
        }
        for (int i = 0; i < z.getInsanlar().size(); i++) {
            Nokta p = z.yuruyenKonumu(i);
            if (p != null) {
                InsanCizici.ciz(g, z.getInsanlar().get(i), p);
            }
        }
    }

    private static Color isikRengi(IsikRengi r) {
        if (r == IsikRengi.YESIL) {
            return YESIL;
        }
        if (r == IsikRengi.SARI) {
            return SARI;
        }
        if (r == IsikRengi.SONUK) {
            return SONUK_LAMBA;
        }
        return KIRMIZI;
    }

    // ---------------- Otoparklar ----------------

    /** Otoparkın zemin katı (üst katlar otopark penceresinde görünür) ve bütün katları sayan etiketi. */
    private void otoparkCiz(GraphicsContext g, Otopark o) {
        Serit s = o.getSerit();
        double ic = Otopark.YOLA_UZAKLIK;                       // otoparkın yola bakan kenarı
        double dis = Otopark.YOLA_UZAKLIK + Otopark.DERINLIK;   // otoparkın arka kenarı
        Color durumRengi = dolulukRengi(o);

        // şeritten otoparka giden, bir şerit genişliğinde kısa bağlantı yolu
        Nokta b1 = s.kenarNoktasi(o.getSeritKonumu() - Serit.GENISLIK / 2, Serit.GENISLIK / 2);
        Nokta b2 = s.kenarNoktasi(o.getSeritKonumu() + Serit.GENISLIK / 2, ic + CIZGI_KENAR_PAYI);
        g.setFill(ASFALT);
        g.fillRect(Math.min(b1.getX(), b2.getX()), Math.min(b1.getY(), b2.getY()),
                Math.abs(b1.getX() - b2.getX()), Math.abs(b1.getY() - b2.getY()));

        double bas = o.alanBaslangici();
        double son = bas + o.alanUzunlugu();
        dortgen(g, s, bas, son, ic, dis, OTOPARK_ZEMINI, durumRengi, OTOPARK_KENAR_KALINLIGI);

        // park yerlerini ayıran çizgiler
        for (int i = 1; i < o.getKatKapasitesi(); i++) {
            double d = bas + i * Otopark.YER_GENISLIGI;
            cizgi(g, s.kenarNoktasi(d, ic + YER_CIZGISI_IC_PAYI), s.kenarNoktasi(d, dis - YER_CIZGISI_DIS_PAYI),
                    YER_CIZGISI_KALINLIGI, PARK_CIZGISI);
        }
        // özel yerler: engelli yeri mavi, şarj yeri yeşil zeminde işaret
        for (int i = 0; i < o.getKatKapasitesi(); i++) {
            YerTipi tip = o.getYer(i).getTip();
            if (tip != YerTipi.NORMAL) {
                double d = bas + i * Otopark.YER_GENISLIGI;
                dortgen(g, s, d + YER_CIZGISI_IC_PAYI / 2, d + Otopark.YER_GENISLIGI - YER_CIZGISI_IC_PAYI / 2,
                        ic + YER_CIZGISI_DIS_PAYI, dis - YER_CIZGISI_DIS_PAYI, tip == YerTipi.SARJ ? SARJ_YESILI : ENGELLI_MAVISI, null, 0);
                ortaliYazi(g, tip == YerTipi.SARJ ? "⚡" : "♿", o.yerKonumu(i), YER_ISARETI_FONTU, Color.WHITE);
            }
        }
        // rezerve yerler: sahibinin renginde kesikli çerçeve
        g.setLineDashes(REZERVE_YAN_PAYI, REZERVE_YAN_PAYI);
        for (int i = 0; i < o.getKatKapasitesi(); i++) {
            if (o.getYer(i).rezerveMi()) {
                double d = bas + i * Otopark.YER_GENISLIGI;
                dortgen(g, s, d + REZERVE_YAN_PAYI, d + Otopark.YER_GENISLIGI - REZERVE_YAN_PAYI,
                        ic + YER_CIZGISI_IC_PAYI, dis - REZERVE_DIS_PAYI, null, Color.web(o.getYer(i).getArac().getRenk()), OTOPARK_KENAR_KALINLIGI);
            }
        }
        g.setLineDashes();

        Nokta yaziYeri = s.yatayMi()
                ? s.kenarNoktasi(o.getSeritKonumu(), dis + YAZI_UZAKLIGI)
                : s.kenarNoktasi(bas - YAZI_UZAKLIGI, DIKEY_YAZI_YANA);
        String yazi = o.getAd() + "   " + o.doluYerSayisi() + "/" + o.getKapasite() + "  ·  " + o.getKatSayisi() + " kat  ·  " + (int) o.guncelUcret() + " ₺";
        etiket(g, yazi, yaziYeri, durumRengi, ETIKET_ZEMINI);

        if (o.isKapali()) {
            dortgen(g, s, bas, son, ic, dis, KARARTMA, null, 0);
            etiket(g, "KAPALI", s.kenarNoktasi(o.getSeritKonumu(), (ic + dis) / 2), KIRMIZI, KAPALI_ZEMIN);
        }
    }

    /** Otoparkın son bildirimleri: girişin karşısında üst üste duran, zamanla sönen balonlar. En yenisinin kuyruğu girişi gösterir. */
    private void bildirimleriCiz(GraphicsContext g, Otopark o, double sure) {
        Nokta giris = o.girisNoktasi(0);
        int sira = 0;
        for (Bildirim b : o.getBildirimler()) {
            double gecen = sure - b.getZaman();
            if (gecen >= BILDIRIM_SURESI) {
                return;                       // en yenisi başta: kalanlar daha da eski
            }
            Serit s = o.getSerit();
            Nokta p = s.yatayMi() ? s.kenarNoktasi(o.getSeritKonumu(), -BILDIRIM_UZAKLIGI - sira * BILDIRIM_ARALIGI)
                    : s.kenarNoktasi(o.getSeritKonumu() - sira * BILDIRIM_ARALIGI, -BILDIRIM_DIKEY_UZAKLIGI);
            Color zemin = b.isUyari() ? KIRMIZI : BILDIRIM_ZEMINI;
            g.setGlobalAlpha(Math.min(1, (BILDIRIM_SURESI - gecen) / BILDIRIM_SONME_SURESI));
            if (sira == 0) {
                g.setFill(zemin);
                g.fillPolygon(new double[] {p.getX() - KUYRUK_YARI_ENI, p.getX() + KUYRUK_YARI_ENI, giris.getX()},
                        new double[] {p.getY() - KUYRUK_YARI_ENI, p.getY() + KUYRUK_YARI_ENI, giris.getY()}, 3);
            }
            etiket(g, b.getMesaj(), p, b.isUyari() ? Color.WHITE : BILDIRIM_YAZISI, zemin);
            g.setGlobalAlpha(1);
            sira++;
        }
    }

    /**
     * Şeridin yanındaki dörtgeni çizer: şerit boyunca [bas, son], şeridin sağına doğru [ic, dis] aralığında.
     * Dolgu ya da kenar rengi null ise o kısım çizilmez.
     */
    private static void dortgen(GraphicsContext g, Serit s, double bas, double son, double ic, double dis,
                                Color dolgu, Color kenar, double kenarKalinligi) {
        Nokta[] k = {s.kenarNoktasi(bas, ic), s.kenarNoktasi(son, ic), s.kenarNoktasi(son, dis), s.kenarNoktasi(bas, dis)};
        double[] xs = {k[0].getX(), k[1].getX(), k[2].getX(), k[3].getX()};
        double[] ys = {k[0].getY(), k[1].getY(), k[2].getY(), k[3].getY()};
        if (dolgu != null) {
            g.setFill(dolgu);
            g.fillPolygon(xs, ys, 4);
        }
        if (kenar != null) {
            g.setStroke(kenar);
            g.setLineWidth(kenarKalinligi);
            g.strokePolygon(xs, ys, 4);
        }
    }

    /** Otoparkın kapladığı alanı içine alan kutu, her yandan pay kadar genişletilmiş (süsler binaları buradan uzak tutar). */
    static Rectangle2D otoparkKutusu(Otopark o, double pay) {
        return kenarKutusu(o.getSerit(), o.alanBaslangici(), o.alanUzunlugu(), Otopark.YOLA_UZAKLIK, Otopark.DERINLIK, pay);
    }

    /** Şeridin sağındaki dikdörtgen alan: bas konumundan uzunluk kadar, yoldan uzaklık kadar ötede, derinlik kadar; her yandan pay kadar geniş. */
    static Rectangle2D kenarKutusu(Serit s, double bas, double uzunluk, double uzaklik, double derinlik, double pay) {
        Nokta a = s.kenarNoktasi(bas, uzaklik);
        Nokta b = s.kenarNoktasi(bas + uzunluk, uzaklik + derinlik);
        double minX = Math.min(a.getX(), b.getX());
        double minY = Math.min(a.getY(), b.getY());
        return new Rectangle2D(minX - pay, minY - pay,
                Math.abs(a.getX() - b.getX()) + 2 * pay, Math.abs(a.getY() - b.getY()) + 2 * pay);
    }

    private static Color dolulukRengi(Otopark o) {
        if (o.isKapali()) {
            return SOLUK_YAZI;
        }
        if (o.doluluk() >= 1) {
            return KIRMIZI;
        }
        if (o.doluluk() >= DOLULUK_UYARI_ORANI) {
            return SARI;
        }
        return YESIL;
    }

    // ---------------- Seçili aracın rotası ----------------

    /**
     * Seçili aracın izleyeceği rota (araçta saklanan rota): kayan kesikli çizgi ve hedefte nabız gibi atan halka.
     * Araç hedefine ulaşamıyorsa (yollar kapalı) rota hedefin şeridinde bitmez; o zaman son şeridin sonu gösterilir.
     */
    private void rotaCiz(GraphicsContext g, Arac a, double zaman) {
        if (a.getDurum() != AracDurumu.YOLDA) {
            return;
        }
        List<Nokta> noktalar = new ArrayList<>();
        noktalar.add(a.getMerkez());
        Serit son = a.getSerit();
        for (Serit r : a.getRota()) {
            noktalar.add(son.getBitisNoktasi());
            noktalar.add(r.getBaslangicNoktasi());
            son = r;
        }
        Nokta hedef = (a.getHedef().getSerit() == son)
                ? son.konumHesapla(a.getHedef().getSeritKonumu()) : son.getBitisNoktasi();
        noktalar.add(hedef);

        double[] xs = new double[noktalar.size()];
        double[] ys = new double[noktalar.size()];
        for (int i = 0; i < noktalar.size(); i++) {
            xs[i] = noktalar.get(i).getX();
            ys[i] = noktalar.get(i).getY();
        }
        g.setStroke(ROTA);
        g.setLineWidth(ROTA_KALINLIGI);
        g.setLineDashes(ROTA_KESIGI, ROTA_BOSLUGU);
        g.setLineDashOffset(-zaman * ROTA_AKIS_HIZI);
        g.strokePolyline(xs, ys, xs.length);
        g.setLineDashes();
        g.setLineDashOffset(0);

        hedefNoktasiCiz(g, hedef, 1, zaman);
    }

    /** Nabız gibi atan halka ve ortasında nokta; kat: normal boyunun kaç katı. */
    private static void hedefNoktasiCiz(GraphicsContext g, Nokta p, double kat, double zaman) {
        double nabiz = (zaman * NABIZ_HIZI) % 1;      // 0'dan 1'e büyür, sonra başa döner
        g.setStroke(AMBER.deriveColor(0, 1, 1, 1 - nabiz));
        g.setLineWidth(NABIZ_KALINLIGI);
        cember(g, p, kat * (NABIZ_EN_KUCUK + NABIZ_BUYUMESI * nabiz));
        g.setFill(AMBER);
        daire(g, p, HEDEF_NOKTASI_YARICAPI);
    }

    /** Kullanıcı hedef seçerken tıklayabileceği kapıları ve otoparkları gösterir. */
    private static void hedefleriIsaretle(GraphicsContext g, Harita harita, double zaman) {
        for (SehirGirisi kapi : harita.getGirisler()) {
            hedefNoktasiCiz(g, kapi.getKonum(), SECENEK_HALKASI_KATI, zaman);
        }
        for (Otopark o : harita.getOtoparklar()) {
            hedefNoktasiCiz(g, o.getSerit().kenarNoktasi(o.getSeritKonumu(), Otopark.YOLA_UZAKLIK + Otopark.DERINLIK / 2),
                    SECENEK_HALKASI_KATI, zaman);
        }
    }

    /** Seçili aracın önünde, şu anki hızıyla frene bassa duracağı yere kadar uzanan şerit: kötü havada uzar. */
    private void frenMesafesiCiz(GraphicsContext g, Arac a) {
        if (a.getDurum() == AracDurumu.YOLDA && a.getKonum() >= 0) {
            dortgen(g, a.getSerit(), a.getKonum(), a.getKonum() + a.durmaMesafesi(),
                    -FREN_SERIDI_YARI_ENI, FREN_SERIDI_YARI_ENI, FREN_SERIDI, null, 0);
        }
    }

    // ---------------- Yazılar ----------------

    private void kapiEtiketleriCiz(GraphicsContext g, Harita harita) {
        for (SehirGirisi kapi : harita.getGirisler()) {
            Serit giden = kapi.getCikanSeritler().get(0);
            Nokta p = giden.kenarNoktasi(KAPI_ETIKETI_ILERISI, -KAPI_ETIKETI_SOLDA);
            etiket(g, kapi.getAd().toUpperCase(TURKCE) + " GİRİŞİ", p, AMBER, ETIKET_ZEMINI);
        }
    }

    /** Sol üstte saat, iki modun durumu ve hava (ekran görüntülerinde de görünsün diye haritanın üzerinde). */
    private void ustBilgiCiz(GraphicsContext g, Simulasyon sim) {
        String isiklar = sim.isElektrikKesik() ? "SÖNÜK (İLK DURAN GEÇER)" : sim.isAkilliTrafik() ? "AKILLI" : "SABİT SÜRELİ";
        String yazi = Takvim.saatYazisi(sim.getSure())
                + (Takvim.yogunlukCarpani(sim.getSure()) > 1 ? "  YOĞUN SAAT" : "") + "     IŞIKLAR: " + isiklar
                + "     OTOPARK: " + (sim.isAkilliOtopark() ? "AKILLI" : "KLASİK")
                + "     HAVA: " + sim.getHava().getAd().toUpperCase(TURKCE);
        bilgiKutusu(g, yazi, KOSE_BOSLUGU, UST_BILGI_YUKSEKLIGI, UST_BILGI_FONTU, AMBER);
    }

    private void ipucuCiz(GraphicsContext g, double h, String yazi, Color renk) {
        bilgiKutusu(g, yazi, h - KOSE_BOSLUGU - IPUCU_YUKSEKLIGI, IPUCU_YUKSEKLIGI, IPUCU_FONTU, renk);
    }

    /** Ekranın sol kenarında, üstü y olan, yazıya göre genişleyen kutu. */
    private void bilgiKutusu(GraphicsContext g, String yazi, double y, double yukseklik, Font font, Color yaziRengi) {
        double gen = yaziGenisligi(yazi, font) + 2 * BILGI_YAN_PAYI;
        g.setFill(ETIKET_ZEMINI);
        g.fillRoundRect(KOSE_BOSLUGU, y, gen, yukseklik, yukseklik / 2, yukseklik / 2);
        g.setFont(font);
        g.setFill(yaziRengi);
        g.setTextAlign(TextAlignment.LEFT);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(yazi, KOSE_BOSLUGU + BILGI_YAN_PAYI, y + yukseklik / 2);
        g.setTextBaseline(VPos.BASELINE);
    }

    /** Ortası p olan, arka planlı, yazıya göre genişleyen küçük yazı kutusu. */
    private void etiket(GraphicsContext g, String yazi, Nokta p, Color yaziRengi, Color zemin) {
        double gen = yaziGenisligi(yazi, ETIKET_FONTU) + 2 * ETIKET_YAN_PAYI;
        kutu(g, p.getX() - gen / 2, p.getY() - ETIKET_BOYU / 2, gen, ETIKET_BOYU, zemin, null);
        ortaliYazi(g, yazi, p, ETIKET_FONTU, yaziRengi);
    }

    /** Köşeleri yuvarlak kutu; kenar rengi null ise yalnızca içi boyanır. */
    private static void kutu(GraphicsContext g, double x, double y, double gen, double yuk, Color dolgu, Color kenar) {
        g.setFill(dolgu);
        g.fillRoundRect(x, y, gen, yuk, yuk / 2, yuk / 2);
        if (kenar != null) {
            g.setStroke(kenar);
            g.setLineWidth(KUTU_KENAR_KALINLIGI);
            g.strokeRoundRect(x, y, gen, yuk, yuk / 2, yuk / 2);
        }
    }

    private static void ortaliYazi(GraphicsContext g, String yazi, Nokta p, Font font, Color renk) {
        g.setFont(font);
        g.setFill(renk);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(yazi, p.getX(), p.getY());
        g.setTextBaseline(VPos.BASELINE);
    }

    /** Yazının verilen yazı tipiyle ekranda kaplayacağı genişlik. */
    private static double yaziGenisligi(String yazi, Font font) {
        Text olcu = new Text(yazi);
        olcu.setFont(font);
        return olcu.getLayoutBounds().getWidth();
    }

    // ---------------- Küçük çizim yardımcıları ----------------

    static void cizgi(GraphicsContext g, Nokta a, Nokta b, double kalinlik, Color renk) {
        g.setStroke(renk);
        g.setLineWidth(kalinlik);
        g.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
    }

    private static void daire(GraphicsContext g, Nokta m, double r) {
        g.fillOval(m.getX() - r, m.getY() - r, 2 * r, 2 * r);
    }

    private static void cember(GraphicsContext g, Nokta m, double r) {
        g.strokeOval(m.getX() - r, m.getY() - r, 2 * r, 2 * r);
    }

    /** Ortadan dışa doğru sönen ışık halkası. */
    private static void parilti(GraphicsContext g, Nokta m, double r, Color renk) {
        g.setFill(new RadialGradient(0, 0, m.getX(), m.getY(), r, false, CycleMethod.NO_CYCLE,
                new Stop(0, renk), new Stop(1, Color.TRANSPARENT)));
        daire(g, m, r);
    }
}
