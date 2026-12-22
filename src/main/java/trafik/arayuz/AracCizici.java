package trafik.arayuz;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import trafik.model.AcilArac;
import trafik.model.Arac;
import trafik.model.AracDurumu;
import trafik.model.Cekici;
import trafik.model.ElektrikliOtomobil;
import trafik.model.Itfaiye;
import trafik.model.Nokta;

/**
 * Bir aracı üstten görünüşle çizer: gövde, camlar, farlar, fren ve sinyal lambaları, kazada alev, acil araçların şeridi ve çakarı, çekicinin kasası.
 * Çizim aracın kendi koordinatında yapılır: orta nokta (0, 0), +x aracın önü, +y aracın sağı.
 * Aracın uzunluğu modelden gelir; aşağıdaki ölçüler gövdenin içindeki parçalarındır.
 */
class AracCizici {
    // ---- Renkler ----
    private static final Color GOLGE = Color.web("#000000", 0.4);
    /** Koyu araçlar asfaltta, açık araçlar kaldırımda kaybolmasın diye gövdenin kenar çizgisi. */
    private static final Color KENAR = Color.web("#eef1f4", 0.55);
    private static final double KENAR_KALINLIGI = 0.6;
    private static final Color CAM = Color.web("#121821", 0.9);
    private static final Color FAR = Color.web("#fff3c4");
    private static final Color FAR_ISIGI = Color.web("#ffe6aa", 0.07);
    private static final Color FREN = Color.web("#ff3b30");
    private static final Color SINYAL = Color.web("#ffae1a");
    private static final Color CAKAR_KIRMIZI = Color.web("#ff3b3b");
    private static final Color CAKAR_MAVI = Color.web("#1f5bff");
    /** Lambanın çevresine yayılan ışık, lambanın bu kadar saydam hâlidir. */
    private static final double PARILTI_OPAKLIGI = 0.4;

    // ---- Gövde ----
    private static final double OTOMOBIL_GENISLIGI = 9;
    private static final double ACIL_ARAC_GENISLIGI = 10;
    private static final double GOVDE_KOSESI = 4;
    /** Kaza yapan araç yola bu kadar çapraz durur (derece). */
    private static final double KAZA_SAVRULMASI = 14;
    /** Gölge gövdenin bu kadar sağına ve arkasına düşer. */
    private static final double GOLGE_KAYMASI = 1.5;
    /** Tavan ve camlar gövde kenarından bu kadar içeridedir. */
    private static final double IC_PAY = 1.5;
    private static final double ON_CAM_GERISI = 7;
    private static final double ON_CAM_KALINLIGI = 3.2;
    private static final double ARKA_CAM_GERISI = 2.2;
    private static final double ARKA_CAM_KALINLIGI = 2.2;

    /** Tavandaki engelli ve elektrikli işaretinin kenarı. */
    private static final double ISARET_BOYU = 4;

    // ---- Işıklar ----
    private static final double LAMBA_CAPI = 2;
    /** Fren ve sinyal lambasının çevresindeki parıltının çapı. */
    private static final double PARILTI_CAPI = 7;
    /** Farların yola düşen ışığı: önde bu uzunlukta, iki yana bu kadar açılarak. */
    private static final double FAR_ISIGI_BOYU = 30;
    private static final double FAR_ISIGI_ACILMASI = 7;
    /** Sinyal bu kadar saniyede bir yanıp söner. */
    private static final double SINYAL_PERIYODU = 0.7;

    // ---- Alev ----
    private static final Color ALEV_DISI = Color.web("#ff5a1f", 0.85);
    private static final Color ALEV_ICI = Color.web("#ffd23f", 0.95);
    private static final double ALEV_ISIGI_YARICAPI = 24;
    private static final double ALEV_YARICAPI = 5;
    /** Alevler kaputtan geriye doğru bu aralıkla dizilir. */
    private static final double ALEV_ARALIGI = 4;
    private static final int ALEV_SAYISI = 4;
    /** Alevin büyüyüp küçülme hızı (radyan/sn). */
    private static final double ALEV_TITREMESI = 11;

    // ---- Acil araçlar ----
    /** Çakar kırmızı ile mavi arasında bu kadar saniyede bir döner. */
    private static final double CAKAR_PERIYODU = 0.5;
    private static final double CAKAR_ISIGI_YARICAPI = 26;
    private static final double CAKAR_GENISLIGI = 3;
    private static final double SERIT_KALINLIGI = 2;
    private static final Color MERDIVEN = Color.web("#d9dde2");
    private static final double MERDIVEN_YARI_ENI = 2.4;
    private static final double MERDIVEN_KALINLIGI = 0.8;
    private static final double BASAMAK_ARALIGI = 2.5;

    // ---- Çekici ----
    private static final Color KASA = Color.web("#4a5058");
    private static final double KABIN_BOYU = 9;
    /** Kasadaki araç gerçek boyunun bu kadarıdır: kenarlarından kasa görünsün. */
    private static final double YUK_OLCEGI = 0.85;

    void ciz(GraphicsContext g, Arac a, double zaman) {
        Nokta m = a.getMerkez();
        double l = a.getUzunluk();
        double w = (a instanceof AcilArac) ? ACIL_ARAC_GENISLIGI : OTOMOBIL_GENISLIGI;
        boolean yolda = a.getDurum() == AracDurumu.YOLDA;

        g.save();
        g.translate(m.getX(), m.getY());
        g.rotate(Math.toDegrees(a.getAci()) + (a.isKazali() ? KAZA_SAVRULMASI : 0));

        if (yolda) {
            farIsigiCiz(g, l, w);
        }
        if (a.oncelikliMi()) {
            cakarIsigiCiz(g, zaman);
        }
        govdeCiz(g, Color.web(a.getRenk()), l, w);
        if (a.isKazali() && yanikMi(zaman, SINYAL_PERIYODU)) {       // dörtlüler
            sinyalCiz(g, l, w, 1);
            sinyalCiz(g, l, w, -1);
        }
        if (yolda && a.isFrenliyor()) {
            frenLambalariCiz(g, l, w);
        }
        int sinyal = a.sinyal();
        if (sinyal != 0 && yanikMi(zaman, SINYAL_PERIYODU)) {
            sinyalCiz(g, l, w, sinyal);
        }
        if (a.isEngelli()) {
            tavanIsaretiCiz(g, 0, Cizim.ENGELLI_MAVISI);
        }
        if (a instanceof ElektrikliOtomobil) {
            tavanIsaretiCiz(g, -ISARET_BOYU, Cizim.SARJ_YESILI);
        }
        if (a instanceof AcilArac acil) {
            acilIsaretleriCiz(g, acil, l, w, zaman);
        }
        if (a instanceof Cekici cekici) {
            kasaCiz(g, cekici, l, w);
        }
        if (a.isYaniyor()) {
            alevCiz(g, l, zaman);
        }
        g.restore();
    }

    /** Periyodun ilk yarısında true: yanıp sönen ışıklar için. */
    private static boolean yanikMi(double zaman, double periyot) {
        return zaman % periyot < periyot / 2;
    }

    private void farIsigiCiz(GraphicsContext g, double l, double w) {
        double on = l / 2;
        g.setFill(FAR_ISIGI);
        g.fillPolygon(new double[] {on, on + FAR_ISIGI_BOYU, on + FAR_ISIGI_BOYU, on},
                new double[] {-w / 2 + IC_PAY, -w / 2 - FAR_ISIGI_ACILMASI, w / 2 + FAR_ISIGI_ACILMASI, w / 2 - IC_PAY}, 4);
    }

    private void cakarIsigiCiz(GraphicsContext g, double zaman) {
        isikHalesiCiz(g, yanikMi(zaman, CAKAR_PERIYODU) ? CAKAR_KIRMIZI : CAKAR_MAVI, CAKAR_ISIGI_YARICAPI);
    }

    /** Aracın çevresine yayılan, dışa doğru sönen ışık. */
    private static void isikHalesiCiz(GraphicsContext g, Color renk, double r) {
        g.setFill(new RadialGradient(0, 0, 0, 0, r, false, CycleMethod.NO_CYCLE,
                new Stop(0, renk.deriveColor(0, 1, 1, PARILTI_OPAKLIGI)), new Stop(1, Color.TRANSPARENT)));
        g.fillOval(-r, -r, 2 * r, 2 * r);
    }

    /** Kaputtan geriye dizili alevler: her biri ayrı anda büyüyüp küçülür; dışı turuncu, içi sarıdır. */
    private void alevCiz(GraphicsContext g, double l, double zaman) {
        isikHalesiCiz(g, ALEV_DISI, ALEV_ISIGI_YARICAPI);
        for (int i = 0; i < ALEV_SAYISI; i++) {
            double dalga = Math.sin(zaman * ALEV_TITREMESI + 2 * i);      // -1 ile 1 arası
            double r = ALEV_YARICAPI * (0.8 + 0.2 * dalga);
            double x = l / 2 - ALEV_ARALIGI * (i + 0.5);
            double y = 1.5 * dalga;
            g.setFill(ALEV_DISI);
            g.fillOval(x - r, y - r, 2 * r, 2 * r);
            g.setFill(ALEV_ICI);
            g.fillOval(x - r / 2, y - r / 2, r, r);
        }
    }

    private void govdeCiz(GraphicsContext g, Color renk, double l, double w) {
        double arka = -l / 2;
        double on = l / 2;
        g.setFill(GOLGE);
        g.fillRoundRect(arka + GOLGE_KAYMASI, -w / 2 + GOLGE_KAYMASI, l, w, GOVDE_KOSESI, GOVDE_KOSESI);
        g.setFill(renk);
        g.fillRoundRect(arka, -w / 2, l, w, GOVDE_KOSESI, GOVDE_KOSESI);
        g.setStroke(KENAR);
        g.setLineWidth(KENAR_KALINLIGI);
        g.strokeRoundRect(arka, -w / 2, l, w, GOVDE_KOSESI, GOVDE_KOSESI);

        // tavan: arka camdan ön cama kadar, gövdeden biraz açık renkte
        double tavanBasi = arka + ARKA_CAM_GERISI + ARKA_CAM_KALINLIGI;
        double tavanSonu = on - ON_CAM_GERISI;
        g.setFill(renk.brighter().deriveColor(0, 0.9, 1, 0.55));
        g.fillRect(tavanBasi, -w / 2 + IC_PAY, tavanSonu - tavanBasi, w - 2 * IC_PAY);

        g.setFill(CAM);
        g.fillRect(on - ON_CAM_GERISI, -w / 2 + IC_PAY, ON_CAM_KALINLIGI, w - 2 * IC_PAY);
        g.fillRect(arka + ARKA_CAM_GERISI, -w / 2 + IC_PAY, ARKA_CAM_KALINLIGI, w - 2 * IC_PAY);

        // iki far, ön tamponun iki köşesinde
        g.setFill(FAR);
        lamba(g, on - LAMBA_CAPI / 2, -w / 2 + LAMBA_CAPI / 2);
        lamba(g, on - LAMBA_CAPI / 2, w / 2 - LAMBA_CAPI / 2);
    }

    private void frenLambalariCiz(GraphicsContext g, double l, double w) {
        double arka = -l / 2;
        for (double y : new double[] {-w / 2 + LAMBA_CAPI / 2, w / 2 - LAMBA_CAPI / 2}) {
            g.setFill(FREN.deriveColor(0, 1, 1, PARILTI_OPAKLIGI));
            parilti(g, arka, y);
            g.setFill(FREN);
            lamba(g, arka + LAMBA_CAPI / 2, y);
        }
    }

    /** yon: +1 sağ, -1 sol. Lambalar o taraftaki ön ve arka köşede yanar. */
    private void sinyalCiz(GraphicsContext g, double l, double w, int yon) {
        double y = yon > 0 ? w / 2 - LAMBA_CAPI / 2 : -w / 2 + LAMBA_CAPI / 2;
        for (double x : new double[] {l / 2 - LAMBA_CAPI / 2, -l / 2 + LAMBA_CAPI / 2}) {
            g.setFill(SINYAL.deriveColor(0, 1, 1, PARILTI_OPAKLIGI));
            parilti(g, x, y);
            g.setFill(SINYAL);
            lamba(g, x, y);
        }
    }

    /** Tavandaki beyaz kenarlı kare işaret: engelli aracında mavi, elektriklide yeşil. x: ortasının yeri. */
    private void tavanIsaretiCiz(GraphicsContext g, double x, Color renk) {
        double yari = ISARET_BOYU / 2;
        g.setFill(Color.WHITE);
        g.fillRect(x - yari - 1, -yari - 1, ISARET_BOYU + 2, ISARET_BOYU + 2);
        g.setFill(renk);
        g.fillRect(x - yari, -yari, ISARET_BOYU, ISARET_BOYU);
    }

    /** Acil aracın ortasındaki renkli şerit (itfaiyede merdiven) ve tavandaki iki renkli çakar. */
    private void acilIsaretleriCiz(GraphicsContext g, AcilArac a, double l, double w, double zaman) {
        g.setFill(Color.web(a.getSeritRengi()));
        g.fillRect(-l / 2 + IC_PAY, -SERIT_KALINLIGI / 2, l - 2 * IC_PAY, SERIT_KALINLIGI);
        if (a instanceof Itfaiye) {
            merdivenCiz(g, l);
        }
        if (!a.oncelikliMi()) {
            return;                       // görevden dönüyor, çakar kapalı
        }
        boolean kirmizi = yanikMi(zaman, CAKAR_PERIYODU);
        double yariGenislik = w / 2 - IC_PAY;
        g.setFill(kirmizi ? CAKAR_KIRMIZI : CAKAR_MAVI);
        g.fillRect(-CAKAR_GENISLIGI / 2, -yariGenislik, CAKAR_GENISLIGI, yariGenislik);
        g.setFill(kirmizi ? CAKAR_MAVI : CAKAR_KIRMIZI);
        g.fillRect(-CAKAR_GENISLIGI / 2, 0, CAKAR_GENISLIGI, yariGenislik);
    }

    /** Kabinin arkasındaki düz kasa ve üstünde yüklenen araç. */
    private void kasaCiz(GraphicsContext g, Cekici c, double l, double w) {
        double kasaBoyu = l - KABIN_BOYU;
        g.setFill(KASA);
        g.fillRect(-l / 2, -w / 2, kasaBoyu, w);
        Arac yuk = c.getYuk();
        if (yuk != null) {
            g.translate(-l / 2 + kasaBoyu / 2, 0);
            g.scale(YUK_OLCEGI, YUK_OLCEGI);
            govdeCiz(g, Color.web(yuk.getRenk()), yuk.getUzunluk(), OTOMOBIL_GENISLIGI);
        }
    }

    /** Çakarın arkasında kalan merdiven: boyuna iki çubuk ve aralarında basamaklar. */
    private void merdivenCiz(GraphicsContext g, double l) {
        double arka = -l / 2 + IC_PAY;
        double on = -CAKAR_GENISLIGI;
        g.setStroke(MERDIVEN);
        g.setLineWidth(MERDIVEN_KALINLIGI);
        g.strokeLine(arka, -MERDIVEN_YARI_ENI, on, -MERDIVEN_YARI_ENI);
        g.strokeLine(arka, MERDIVEN_YARI_ENI, on, MERDIVEN_YARI_ENI);
        for (double x = arka; x <= on; x += BASAMAK_ARALIGI) {
            g.strokeLine(x, -MERDIVEN_YARI_ENI, x, MERDIVEN_YARI_ENI);
        }
    }

    /** Ortası (x, y) olan küçük yuvarlak lamba (renk önceden seçilir). */
    private static void lamba(GraphicsContext g, double x, double y) {
        g.fillOval(x - LAMBA_CAPI / 2, y - LAMBA_CAPI / 2, LAMBA_CAPI, LAMBA_CAPI);
    }

    private static void parilti(GraphicsContext g, double x, double y) {
        g.fillOval(x - PARILTI_CAPI / 2, y - PARILTI_CAPI / 2, PARILTI_CAPI, PARILTI_CAPI);
    }
}
