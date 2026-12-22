package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Bina;
import trafik.model.Harita;
import trafik.model.Kavsak;
import trafik.model.Nokta;
import trafik.model.Otopark;

/**
 * Haritanın süsleri: yolların arasında kalan bloklar. Ortadaki blok şehir parkıdır; ona yakın bloklar ofis, sonrakiler
 * dükkan, şehrin kenarı bahçeli evlerdir. Modelde yoktur, yalnızca çizilir. Yerleri bir kez hesaplanır.
 */
class SehirSusleri {
    private static final Color BAHCE = Color.web("#6d8f55");
    private static final Color MEYDAN = Color.web("#989b9b");
    private static final Color CARSI_ZEMINI = Color.web("#a3998a");

    /** Süsler her açılışta aynı görünsün diye rastgelelik hep aynı tohumla başlar. */
    private static final long TOHUM = 7;

    /** Blok, kaldırımın bu kadar gerisinden başlar. */
    private static final double BLOK_ARALIGI = 1;
    private static final double BLOK_KOSESI = 8;
    /** Merkeze uzaklığı (kavşak aralığı sayısı) bundan küçük blok ofis, sonrakinden küçük blok dükkan bölgesidir. */
    private static final double OFIS_UZAKLIGI = 1.6;
    private static final double DUKKAN_UZAKLIGI = 2.6;

    /** Dükkanların arasına serpiştirilen ofislerin oranı. */
    private static final double CARSIDA_OFIS_ORANI = 0.3;

    private static final double BINA_BLOK_PAYI = 6;
    private static final double EN_KUCUK_BINA = 22;
    /** Otoparkların, modeldeki binaların ve yürüme yollarının çevresinde bu genişlikte süs binası dikilmez. */
    private static final double DOLU_ALAN_PAYI = 7;
    /** Evlerin arasındaki boşluğa bu olasılıkla ağaç dikilir. */
    private static final double BAHCE_AGACI_ORANI = 0.7;
    private static final double BAHCE_AGACI_YARICAPI = 5;

    private final List<Rectangle2D> bloklar = new ArrayList<>();
    private final List<Color> blokRenkleri = new ArrayList<>();
    private final List<SusBinasi> binalar = new ArrayList<>();
    private final List<Agac> agaclar = new ArrayList<>();
    private final List<Rectangle2D> doluAlanlar = new ArrayList<>();
    private final Random r = new Random(TOHUM);
    private final ParkCizici park;

    SehirSusleri(Harita harita) {
        park = new ParkCizici(harita.getPark(), r);
        for (Otopark o : harita.getOtoparklar()) {
            doluAlanlar.add(Cizim.genislet(OtoparkCizici.kutu(o), DOLU_ALAN_PAYI));
            doluAlanlar.add(Cizim.genislet(OtoparkCizici.rampaKutusu(o), DOLU_ALAN_PAYI));
            doluAlanlar.add(ikiNoktaKutusu(o.arkaOrta(), o.getBina().getKapi()));
        }
        for (Bina b : harita.getBinalar()) {
            doluAlanlar.add(Cizim.genislet(BinaCizici.kutu(b), DOLU_ALAN_PAYI));
        }
        // ızgara çizgileri: haritanın iki kenarı ve kavşakların x (ya da y) değerleri
        List<Double> xler = new ArrayList<>(List.of(0.0, harita.getGenislik()));
        List<Double> yler = new ArrayList<>(List.of(0.0, harita.getYukseklik()));
        for (Kavsak k : harita.getKavsaklar()) {
            if (!xler.contains(k.getKonum().getX())) {
                xler.add(k.getKonum().getX());
            }
            if (!yler.contains(k.getKonum().getY())) {
                yler.add(k.getKonum().getY());
            }
        }
        xler.sort(null);
        yler.sort(null);
        for (int i = 0; i + 1 < xler.size(); i++) {
            for (int j = 0; j + 1 < yler.size(); j++) {
                double x1 = xler.get(i) + blokPayi(i == 0);
                double x2 = xler.get(i + 1) - blokPayi(i + 2 == xler.size());
                double y1 = yler.get(j) + blokPayi(j == 0);
                double y2 = yler.get(j + 1) - blokPayi(j + 2 == yler.size());
                double uzaklik = Math.hypot(i - (xler.size() - 2) / 2, j - (yler.size() - 2) / 2);
                blokKur(new Rectangle2D(x1, y1, x2 - x1, y2 - y1), uzaklik);
            }
        }
    }

    /** Izgara çizgisi ile blok kenarı arasındaki boşluk: yolsa kaldırımın ötesi, haritanın kenarıysa yok. */
    private static double blokPayi(boolean haritaKenari) {
        return haritaKenari ? 0 : YolCizici.KALDIRIMLI_YOL_GENISLIGI / 2 + BLOK_ARALIGI;
    }

    /** uzaklik: bloğun şehrin ortasındaki bloktan kaç blok uzakta olduğu. */
    private void blokKur(Rectangle2D blok, double uzaklik) {
        if (uzaklik == 0) {
            return;                 // ortadaki blok parktır
        }
        if (uzaklik < OFIS_UZAKLIGI) {
            blokDoldur(blok, MEYDAN, 56, 80, 50, 70);
        } else if (uzaklik < DUKKAN_UZAKLIGI) {
            blokDoldur(blok, CARSI_ZEMINI, 38, 58, 34, 44);
        } else {
            blokDoldur(blok, BAHCE, 38, 52, 38, 46);
        }
    }

    /** Bloğu satır satır, verilen aralıklarda rastgele boyda parsellere böler; her parsele bölgenin türünde bina diker. */
    private void blokDoldur(Rectangle2D blok, Color zemin, int enAzEn, int enCokEn, int enAzBoy, int enCokBoy) {
        bloklar.add(blok);
        blokRenkleri.add(zemin);
        double y = blok.getMinY() + BINA_BLOK_PAYI;
        while (y + EN_KUCUK_BINA < blok.getMaxY()) {
            double boy = parselBoyu(enAzBoy, enCokBoy, blok.getMaxY() - BINA_BLOK_PAYI - y);
            double x = blok.getMinX() + BINA_BLOK_PAYI;
            while (x + EN_KUCUK_BINA < blok.getMaxX()) {
                double en = parselBoyu(enAzEn, enCokEn, blok.getMaxX() - BINA_BLOK_PAYI - x);
                parselKur(new Rectangle2D(x, y, en, boy), zemin);
                x += en;
            }
            y += boy;
        }
    }

    /** enAz ile enCok arasında rastgele; geriye bir parsellik yer kalmayacaksa kalanın tamamı. */
    private double parselBoyu(int enAz, int enCok, double kalan) {
        double boy = enAz + r.nextInt(enCok - enAz + 1);
        return kalan - boy < enAz ? kalan : boy;
    }

    private void parselKur(Rectangle2D parsel, Color zemin) {
        double bosluk = zemin == BAHCE ? 7 : zemin == MEYDAN ? 5 : 2;
        Rectangle2D alan = Cizim.genislet(parsel, -bosluk);
        if (zemin == BAHCE && r.nextDouble() < BAHCE_AGACI_ORANI) {
            Nokta kose = new Nokta(parsel.getMaxX() - 2, parsel.getMaxY() - 3);
            if (bosMu(Cizim.genislet(new Rectangle2D(kose.getX(), kose.getY(), 0, 0), BAHCE_AGACI_YARICAPI))) {
                agaclar.add(new Agac(kose, BAHCE_AGACI_YARICAPI, r.nextDouble()));
            }
        }
        if (alan.getWidth() < EN_KUCUK_BINA || alan.getHeight() < EN_KUCUK_BINA || !bosMu(alan)) {
            return;
        }
        if (zemin == MEYDAN || zemin == CARSI_ZEMINI && r.nextDouble() < CARSIDA_OFIS_ORANI) {
            binalar.add(new Ofis(alan, r));
        } else if (zemin == CARSI_ZEMINI) {
            binalar.add(new Dukkan(alan, r));
        } else {
            binalar.add(new Konut(alan, r));
        }
    }

    private boolean bosMu(Rectangle2D alan) {
        for (Rectangle2D dolu : doluAlanlar) {
            if (alan.intersects(dolu)) {
                return false;
            }
        }
        return true;
    }

    private static Rectangle2D ikiNoktaKutusu(Nokta a, Nokta b) {
        return Cizim.genislet(new Rectangle2D(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()),
                Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())), DOLU_ALAN_PAYI);
    }

    /** Görünen süs binalarının ışığı yanan pencereleri. */
    void isiklariCiz(GraphicsContext g, Rectangle2D gorunen) {
        for (SusBinasi b : binalar) {
            if (b.getAlan().intersects(gorunen)) {
                b.isiklariCiz(g);
            }
        }
    }

    /** Yalnızca görünen alandakileri çizer. */
    void ciz(GraphicsContext g, Rectangle2D gorunen) {
        for (int i = 0; i < bloklar.size(); i++) {
            Rectangle2D b = bloklar.get(i);
            if (b.intersects(gorunen)) {
                g.setFill(blokRenkleri.get(i));
                g.fillRoundRect(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight(), BLOK_KOSESI, BLOK_KOSESI);
            }
        }
        park.ciz(g);
        for (SusBinasi b : binalar) {
            if (b.getAlan().intersects(gorunen)) {
                b.ciz(g);
            }
        }
        for (Agac a : agaclar) {
            if (gorunen.contains(a.getMerkez().getX(), a.getMerkez().getY())) {
                a.ciz(g);
            }
        }
    }
}
