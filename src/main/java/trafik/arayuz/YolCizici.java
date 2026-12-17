package trafik.arayuz;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import trafik.model.Harita;
import trafik.model.Insan;
import trafik.model.IsikRengi;
import trafik.model.Kavsak;
import trafik.model.Nokta;
import trafik.model.Serit;
import trafik.model.YayaGecidi;
import trafik.model.Yol;

/** Yollar ve üzerindekiler: kaldırım, asfalt, çizgiler, kapalı yol, kaza şeridi, trafik ışıkları, yaya geçitleri. */
class YolCizici {
    private static final Color ORTA_CIZGI = Color.web("#f2c24b", 0.9);
    private static final Color DURMA_CIZGISI = Color.web("#ffffff", 0.9);
    private static final Color YAYA_CIZGISI = Color.web("#ffffff", 0.4);
    private static final Color DUGMELI_YAYA_CIZGISI = Color.web("#ffffff", 0.95);
    private static final Color KAPALI_YOL = Color.web("#b3261e", 0.45);
    private static final Color CUKUR = Color.web("#5c4226");
    private static final Color KONI = Color.web("#ff7a1a");
    private static final Color BARIYER_BEYAZ = Color.web("#f0f0f0");
    private static final Color ISIK_KUTUSU = Color.web("#14181d");
    private static final Color SONUK_LAMBA = Color.web("#6b747f");

    // ---- Yol ölçüleri (iki şerit + iki yanda kaldırım) ----
    private static final double ASFALT_GENISLIGI = 2 * Serit.GENISLIK;
    private static final double KALDIRIM_KALINLIGI = 5;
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
    /** Yol çalışması: yolun ortasındaki çukur ve çevresindeki koniler. */
    private static final double CUKUR_BOYU = 140;
    private static final double CUKUR_ENI = 14;
    private static final double KONI_ARALIGI = 20;
    private static final double KONI_PAYI = 4;
    private static final double KONI_YARICAPI = 2.4;

    /** Işık, durma çizgisinin bu kadar gerisinde ve şerit kenarının bu kadar dışında (kaldırımda) durur. */
    private static final double ISIK_GERISI = 2;
    private static final double ISIK_KALDIRIMDA = 6;
    private static final double ISIK_PARILTI_YARICAPI = 8;
    private static final double ISIK_PARILTI_OPAKLIGI = 0.35;
    private static final double ISIK_KUTUSU_YARICAPI = 4.6;
    private static final double ISIK_LAMBA_YARICAPI = 3.4;
    /** Yaya ışığı bekleyenlerin kavşak tarafındadır. */
    private static final double YAYA_ISIGI_GERISI = 7;

    void yollariCiz(GraphicsContext g, Harita harita) {
        g.setLineCap(StrokeLineCap.BUTT);
        // önce kaldırım, sonra üstüne daha dar asfalt: kenarda kaldırım görünür
        yolZemini(g, harita, KALDIRIMLI_YOL_GENISLIGI, Cizim.KALDIRIM);
        yolZemini(g, harita, ASFALT_GENISLIGI, Cizim.ASFALT);
        g.setLineDashes(ORTA_CIZGI_KESIGI, ORTA_CIZGI_BOSLUGU);
        for (Yol y : harita.getYollar()) {
            Serit s = y.getGidis();
            Cizim.cizgi(g, yolOrtasi(s, 0), yolOrtasi(s, s.getUzunluk()), ORTA_CIZGI_KALINLIGI, ORTA_CIZGI);
        }
        g.setLineDashes();
        for (Kavsak k : harita.getKavsaklar()) {
            kavsakCizgileri(g, k);
        }
    }

    /** Kapalı yollar, yol çalışmaları ve kazalı şeritler. */
    void engelleriCiz(GraphicsContext g, Harita harita) {
        for (Yol y : harita.getYollar()) {
            if (y.isKapali()) {
                kapaliYolCiz(g, y);
            }
            kazaCiz(g, y.getGidis());
            kazaCiz(g, y.getDonus());
        }
    }

    /** Bütün yolları verilen genişlikte, kavşakları da aynı genişlikte kare olarak boyar. */
    private void yolZemini(GraphicsContext g, Harita harita, double genislik, Color renk) {
        for (Yol y : harita.getYollar()) {
            Cizim.cizgi(g, y.getA().getKonum(), y.getB().getKonum(), genislik, renk);
        }
        for (Kavsak k : harita.getKavsaklar()) {
            Nokta p = k.getKonum();
            Cizim.kutu(g, new Rectangle2D(p.getX() - genislik / 2, p.getY() - genislik / 2, genislik, genislik), renk);
        }
    }

    /** Kavşağa gelen şeritlerin durma çizgileri ve her kolda yaya geçidi; düğmeli geçidin çizgileri parlaktır. */
    private void kavsakCizgileri(GraphicsContext g, Kavsak k) {
        double seritYarisi = Serit.GENISLIK / 2 - CIZGI_KENAR_PAYI;
        double asfaltYarisi = ASFALT_GENISLIGI / 2 - YAYA_CIZGISI_ARALIGI / 2;
        for (Serit s : k.getGelenSeritler()) {
            double durma = s.getUzunluk() - DURMA_CIZGISI_KALINLIGI / 2;
            Cizim.cizgi(g, s.kenarNoktasi(durma, -seritYarisi), s.kenarNoktasi(durma, seritYarisi),
                    DURMA_CIZGISI_KALINLIGI, DURMA_CIZGISI);
        }
        for (Serit s : k.getCikanSeritler()) {
            boolean dugmeli = k.getYayaGecidi() != null && k.getYayaGecidi().getKol() == s;
            for (double t = -asfaltYarisi; t <= asfaltYarisi; t += YAYA_CIZGISI_ARALIGI) {
                double yan = t - Serit.YOL_ORTASINA_UZAKLIK;
                Cizim.cizgi(g, s.kenarNoktasi(-YAYA_GECIDI_BOYU - YAYA_GECIDI_PAYI, yan), s.kenarNoktasi(-YAYA_GECIDI_PAYI, yan),
                        YAYA_CIZGISI_KALINLIGI, dugmeli ? DUGMELI_YAYA_CIZGISI : YAYA_CIZGISI);
            }
        }
    }

    /** Şeridin başından mesafe kadar ilerideki yol ortası noktası (şeridin solundaki çizgi). */
    static Nokta yolOrtasi(Serit s, double mesafe) {
        return s.kenarNoktasi(mesafe, -Serit.YOL_ORTASINA_UZAKLIK);
    }

    private void kapaliYolCiz(GraphicsContext g, Yol y) {
        Serit s = y.getGidis();
        Cizim.cizgi(g, yolOrtasi(s, 0), yolOrtasi(s, s.getUzunluk()), ASFALT_GENISLIGI, KAPALI_YOL);
        // iki uçta, yolu boydan boya kesen kırmızı-beyaz bariyer
        double ic = -ASFALT_GENISLIGI / 2 - Serit.YOL_ORTASINA_UZAKLIK;
        bariyerCiz(g, s, BARIYER_UZAKLIGI, ic, ic + ASFALT_GENISLIGI);
        bariyerCiz(g, s, s.getUzunluk() - BARIYER_UZAKLIGI, ic, ic + ASFALT_GENISLIGI);
        if (y.isCalismaVar()) {
            calismaCiz(g, s);
        }
    }

    /** Kaza olan şeridi kırmızıya boyar ve başına bariyer koyar. */
    private void kazaCiz(GraphicsContext g, Serit s) {
        if (s.getKaza() != null) {
            double yari = Serit.GENISLIK / 2;
            Cizim.kutu(g, Cizim.seritKutusu(s, 0, s.getUzunluk(), -yari, yari), KAPALI_YOL);
            bariyerCiz(g, s, BARIYER_UZAKLIGI, -yari, yari);
        }
    }

    /** Yolu enine kesen kırmızı-beyaz bariyer: şeridin konum noktasında, ic ile dis arasında. */
    private void bariyerCiz(GraphicsContext g, Serit s, double konum, double ic, double dis) {
        double parca = (dis - ic) / BARIYER_PARCASI;
        for (int i = 0; i < BARIYER_PARCASI; i++) {
            Cizim.cizgi(g, s.kenarNoktasi(konum, ic + i * parca), s.kenarNoktasi(konum, ic + (i + 1) * parca),
                    BARIYER_KALINLIGI, i % 2 == 0 ? Cizim.KIRMIZI : BARIYER_BEYAZ);
        }
    }

    /** Yol çalışması: yolun ortası boyunca kazılmış çukur ve iki yanında koniler. */
    private void calismaCiz(GraphicsContext g, Serit s) {
        double bas = s.getUzunluk() / 2 - CUKUR_BOYU / 2;
        double son = bas + CUKUR_BOYU;
        double ic = -Serit.YOL_ORTASINA_UZAKLIK - CUKUR_ENI / 2;
        Cizim.kutu(g, Cizim.seritKutusu(s, bas, son, ic, ic + CUKUR_ENI), CUKUR);
        for (double d = bas; d <= son; d += KONI_ARALIGI) {
            for (double yan : new double[] {ic - KONI_PAYI, ic + CUKUR_ENI + KONI_PAYI}) {
                Cizim.daire(g, s.kenarNoktasi(d, yan), KONI_YARICAPI, KONI);
                Cizim.daire(g, s.kenarNoktasi(d, yan), KONI_YARICAPI / 2, BARIYER_BEYAZ);
            }
        }
    }

    // ---------------- Işıklar ve yayalar ----------------

    /** Görünen alandaki kavşakların ışıkları. */
    void isiklariCiz(GraphicsContext g, Harita harita, Rectangle2D gorunen) {
        Rectangle2D alan = Cizim.genislet(gorunen, KALDIRIMLI_YOL_GENISLIGI);
        for (Kavsak k : harita.getKavsaklar()) {
            if (!alan.contains(k.getKonum().getX(), k.getKonum().getY())) {
                continue;
            }
            for (Serit s : k.getGelenSeritler()) {
                Nokta p = s.kenarNoktasi(s.getUzunluk() - ISIK_GERISI, Serit.GENISLIK / 2 + ISIK_KALDIRIMDA);
                Color renk = isikRengi(k.isikRengi(s));
                Cizim.daire(g, p, ISIK_PARILTI_YARICAPI, renk.deriveColor(0, 1, 1, ISIK_PARILTI_OPAKLIGI));
                Cizim.daire(g, p, ISIK_KUTUSU_YARICAPI, ISIK_KUTUSU);
                Cizim.daire(g, p, ISIK_LAMBA_YARICAPI, renk);
            }
        }
    }

    private static Color isikRengi(IsikRengi r) {
        return switch (r) {
            case YESIL -> Cizim.YESIL;
            case SARI -> Cizim.SARI;
            case KIRMIZI -> Cizim.KIRMIZI;
            case SONUK -> SONUK_LAMBA;
        };
    }

    /** Düğmeli geçidin ışığı, bekleyen ve geçen yayalar. */
    void yayaGecidiCiz(GraphicsContext g, YayaGecidi gecit, boolean elektrikKesik) {
        Color renk = elektrikKesik ? SONUK_LAMBA : gecit.gecisVarMi() ? Cizim.YESIL : Cizim.KIRMIZI;
        double yari = ISIK_LAMBA_YARICAPI;
        for (int yon = -1; yon <= 1; yon += 2) {
            Nokta p = gecit.nokta(-YAYA_ISIGI_GERISI, yon * YayaGecidi.KALDIRIM_UZAKLIGI);
            Cizim.kutu(g, new Rectangle2D(p.getX() - yari, p.getY() - yari, 2 * yari, 2 * yari), ISIK_KUTUSU);
            Cizim.daire(g, p, yari * 0.8, renk);
        }
        int i = 0;
        for (Insan bekleyen : gecit.getBekleyenler()) {
            InsanCizici.ciz(g, bekleyen, gecit.bekleyenKonumu(i++));
        }
        i = 0;
        for (Insan gecen : gecit.getGecenler()) {
            InsanCizici.ciz(g, gecen, gecit.gecenKonumu(i++));
        }
    }
}
