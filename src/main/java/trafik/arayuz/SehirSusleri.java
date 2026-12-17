package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import trafik.model.Bina;
import trafik.model.Harita;
import trafik.model.Kavsak;
import trafik.model.Nokta;
import trafik.model.Otopark;

/**
 * Haritanın süsleri: yolların arasında kalan bloklar, bloklardaki binalar ve ortadaki şehir parkı.
 * Modelde yoktur, yalnızca çizilir. Yerleri bir kez, haritanın kavşaklarına bakarak hesaplanır.
 */
class SehirSusleri {
    private static final Color BLOK = Color.web("#181f27");
    private static final Color PARK_ZEMINI = Color.web("#14231b");
    private static final Color GOLET = Color.web("#12283a");
    private static final Color GOLET_KENARI = Color.web("#1d3d55");
    private static final Color PARK_YAZISI = Color.web("#8b97a5", 0.5);
    private static final Font PARK_FONTU = Font.font(10);

    /** Süsler her açılışta aynı görünsün diye rastgelelik hep aynı tohumla başlar. */
    private static final long TOHUM = 7;

    // ---- Bloklar ----
    /** Blok, kaldırımın bu kadar gerisinden başlar. */
    private static final double BLOK_ARALIGI = 3;
    /** Haritanın kenarına (yol olmayan tarafa) bakan blok kenarının boşluğu. */
    private static final double HARITA_KENAR_PAYI = 6;
    private static final double BLOK_KOSESI = 10;
    private static final double PARK_KOSESI = 14;
    /** Şehir parkının yeri: soldan ve üstten sayılınca (0'dan başlar) bu sıradaki blok. */
    private static final int PARK_SUTUNU = 2;
    private static final int PARK_SATIRI = 2;

    // ---- Binalar ----
    /** SusBinasi sıraları blok kenarından bu kadar içeride başlar. */
    private static final double BINA_BLOK_PAYI = 3;
    /** Blokta bundan az yer kalınca yeni bina dikilmez. */
    private static final double EN_DAR_YER = 18;
    private static final int SATIR_EN_AZ = 30;
    private static final int SATIR_EN_FAZLA = 55;
    private static final int BINA_EN_AZ = 28;
    private static final int BINA_EN_FAZLA = 57;
    /** Yan yana iki bina arasında bu kadar boşluk kalır (her binadan yarısı). */
    private static final double BINA_ARALIGI = 4;
    /** Kenarı bundan kısa bina dikilmez. */
    private static final double EN_KUCUK_BINA = 10;
    /** Modeldeki binaların ve yürüme yollarının çevresinde bu genişlikte süs binası dikilmez. */
    private static final double BINA_CEVRESI = 8;
    /** Otoparkların çevresinde bu genişlikte bina dikilmez (otopark ve yazısı görünsün). */
    private static final double OTOPARK_CEVRESI = 30;
    private static final int EN_FAZLA_PENCERE = 4;
    /** Pencereler bina kenarına bu kadar yaklaşmaz. */
    private static final double PENCERE_PAYI = 3;
    /** Pencerelerin bu kadarı sarı (sıcak), kalanı mavi yanar. */
    private static final double SICAK_PENCERE_ORANI = 0.7;

    // ---- Şehir parkı ----
    private static final int AGAC_DENEMESI = 70;
    /** Ağaçlar park kenarına bu kadar yaklaşmaz. */
    private static final double AGAC_KENAR_PAYI = 8;
    private static final double AGAC_EN_KUCUK = 5;
    private static final double AGAC_EN_BUYUK = 10;
    /** Gölet bir elipstir: yatay ve dikey yarıçapı. */
    private static final double GOLET_YARI_ENI = 55;
    private static final double GOLET_YARI_BOYU = 33;
    /** Göletin bu kadar yakınına ağaç dikilmez. */
    private static final double GOLET_AGAC_PAYI = 7;
    private static final double GOLET_KENAR_KALINLIGI = 2;

    private final List<Rectangle2D> bloklar = new ArrayList<>();
    private final List<SusBinasi> binalar = new ArrayList<>();
    private final List<Agac> agaclar = new ArrayList<>();
    private Rectangle2D parkAlani;

    /** Kavşak ızgarasından blokları çıkarır; bloklara bina, park bloğuna ağaç yerleştirir. */
    SehirSusleri(Harita harita) {
        // ızgara çizgileri: haritanın iki kenarı ve kavşakların x (ya da y) değerleri
        List<Double> xler = new ArrayList<>(List.of(0.0, Harita.GENISLIK));
        List<Double> yler = new ArrayList<>(List.of(0.0, Harita.YUKSEKLIK));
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

        List<Rectangle2D> doluAlanlar = new ArrayList<>();
        for (Otopark o : harita.getOtoparklar()) {
            doluAlanlar.add(HaritaCizici.otoparkKutusu(o, OTOPARK_CEVRESI));
            doluAlanlar.add(yurumeYoluKutusu(o.arkaOrta(), o.getBina().getKapi()));
        }
        for (Bina b : harita.getBinalar()) {
            doluAlanlar.add(BinaCizici.kutu(b, BINA_CEVRESI));
        }

        Random r = new Random(TOHUM);
        for (int i = 0; i + 1 < xler.size(); i++) {
            for (int j = 0; j + 1 < yler.size(); j++) {
                double x1 = xler.get(i) + blokPayi(i == 0);
                double x2 = xler.get(i + 1) - blokPayi(i + 2 == xler.size());
                double y1 = yler.get(j) + blokPayi(j == 0);
                double y2 = yler.get(j + 1) - blokPayi(j + 2 == yler.size());
                Rectangle2D blok = new Rectangle2D(x1, y1, x2 - x1, y2 - y1);
                bloklar.add(blok);
                if (i == PARK_SUTUNU && j == PARK_SATIRI) {
                    parkAlani = blok;
                    agacDik(r, blok);
                } else {
                    binaDik(r, blok, doluAlanlar);
                }
            }
        }
    }

    /** İki ucu a ve b olan yürüme yolunu içine alan kutu. */
    private static Rectangle2D yurumeYoluKutusu(Nokta a, Nokta b) {
        double x = Math.min(a.getX(), b.getX()) - BINA_CEVRESI;
        double y = Math.min(a.getY(), b.getY()) - BINA_CEVRESI;
        return new Rectangle2D(x, y, Math.abs(a.getX() - b.getX()) + 2 * BINA_CEVRESI, Math.abs(a.getY() - b.getY()) + 2 * BINA_CEVRESI);
    }

    /** Izgara çizgisi ile blok kenarı arasındaki boşluk: haritanın kenarıysa küçük bir pay, yolsa kaldırımın ötesi. */
    private static double blokPayi(boolean haritaKenari) {
        if (haritaKenari) {
            return HARITA_KENAR_PAYI;
        }
        return HaritaCizici.KALDIRIMLI_YOL_GENISLIGI / 2 + BLOK_ARALIGI;
    }

    /** Bloğu satır satır rastgele boyda binalarla doldurur; otoparkların çevresini boş bırakır. */
    private void binaDik(Random r, Rectangle2D blok, List<Rectangle2D> engeller) {
        double y = blok.getMinY() + BINA_BLOK_PAYI;
        while (y < blok.getMaxY() - EN_DAR_YER) {
            double satir = Math.min(rastgeleTamsayi(r, SATIR_EN_AZ, SATIR_EN_FAZLA), blok.getMaxY() - BINA_BLOK_PAYI - y);
            double x = blok.getMinX() + BINA_BLOK_PAYI;
            while (x < blok.getMaxX() - EN_DAR_YER) {
                double gen = Math.min(rastgeleTamsayi(r, BINA_EN_AZ, BINA_EN_FAZLA), blok.getMaxX() - BINA_BLOK_PAYI - x);
                double yari = BINA_ARALIGI / 2;
                Rectangle2D alan = new Rectangle2D(x + yari, y + yari, gen - BINA_ARALIGI, satir - BINA_ARALIGI);
                SusBinasi bina = new SusBinasi(alan, r.nextDouble());
                if (!engeleDegiyor(alan, engeller) && alan.getWidth() > EN_KUCUK_BINA && alan.getHeight() > EN_KUCUK_BINA) {
                    pencereleriYerlestir(r, bina);
                    binalar.add(bina);
                }
                x += gen;
            }
            y += satir;
        }
    }

    private void pencereleriYerlestir(Random r, SusBinasi bina) {
        Rectangle2D alan = bina.getAlan();
        int sayi = r.nextInt(EN_FAZLA_PENCERE + 1);
        for (int i = 0; i < sayi; i++) {
            double x = alan.getMinX() + PENCERE_PAYI + r.nextDouble() * (alan.getWidth() - 2 * PENCERE_PAYI - SusBinasi.PENCERE_BOYU);
            double y = alan.getMinY() + PENCERE_PAYI + r.nextDouble() * (alan.getHeight() - 2 * PENCERE_PAYI - SusBinasi.PENCERE_BOYU);
            bina.pencereEkle(new Nokta(x, y), r.nextDouble() < SICAK_PENCERE_ORANI);
        }
    }

    private static boolean engeleDegiyor(Rectangle2D alan, List<Rectangle2D> engeller) {
        for (Rectangle2D e : engeller) {
            if (alan.intersects(e)) {
                return true;
            }
        }
        return false;
    }

    /** Parka rastgele ağaç diker; göletin üstüne gelenleri atlar. */
    private void agacDik(Random r, Rectangle2D park) {
        double cx = park.getMinX() + park.getWidth() / 2;
        double cy = park.getMinY() + park.getHeight() / 2;
        for (int i = 0; i < AGAC_DENEMESI; i++) {
            double x = park.getMinX() + AGAC_KENAR_PAYI + r.nextDouble() * (park.getWidth() - 2 * AGAC_KENAR_PAYI);
            double y = park.getMinY() + AGAC_KENAR_PAYI + r.nextDouble() * (park.getHeight() - 2 * AGAC_KENAR_PAYI);
            // nokta, göletten biraz büyük elipsin dışında mı?
            double dx = (x - cx) / (GOLET_YARI_ENI + GOLET_AGAC_PAYI);
            double dy = (y - cy) / (GOLET_YARI_BOYU + GOLET_AGAC_PAYI);
            if (dx * dx + dy * dy > 1) {
                agaclar.add(new Agac(new Nokta(x, y), AGAC_EN_KUCUK + r.nextDouble() * (AGAC_EN_BUYUK - AGAC_EN_KUCUK)));
            }
        }
    }

    /** en az ile en fazla arasında (ikisi de dahil) rastgele tam sayı. */
    private static int rastgeleTamsayi(Random r, int enAz, int enFazla) {
        return enAz + r.nextInt(enFazla - enAz + 1);
    }

    /** elektrikVar false ise binaların pencereleri yanmaz. */
    void ciz(GraphicsContext g, boolean elektrikVar) {
        g.setFill(BLOK);
        for (Rectangle2D b : bloklar) {
            g.fillRoundRect(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight(), BLOK_KOSESI, BLOK_KOSESI);
        }
        if (parkAlani != null) {
            parkCiz(g);
        }
        for (SusBinasi b : binalar) {
            b.ciz(g, elektrikVar);
        }
    }

    private void parkCiz(GraphicsContext g) {
        Rectangle2D p = parkAlani;
        g.setFill(PARK_ZEMINI);
        g.fillRoundRect(p.getMinX(), p.getMinY(), p.getWidth(), p.getHeight(), PARK_KOSESI, PARK_KOSESI);
        double cx = p.getMinX() + p.getWidth() / 2;
        double cy = p.getMinY() + p.getHeight() / 2;
        g.setFill(GOLET);
        g.fillOval(cx - GOLET_YARI_ENI, cy - GOLET_YARI_BOYU, 2 * GOLET_YARI_ENI, 2 * GOLET_YARI_BOYU);
        g.setStroke(GOLET_KENARI);
        g.setLineWidth(GOLET_KENAR_KALINLIGI);
        g.strokeOval(cx - GOLET_YARI_ENI, cy - GOLET_YARI_BOYU, 2 * GOLET_YARI_ENI, 2 * GOLET_YARI_BOYU);
        g.setFill(PARK_YAZISI);
        g.setFont(PARK_FONTU);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.fillText("Şehir Parkı", cx, cy);
        g.setTextBaseline(VPos.BASELINE);
        for (Agac a : agaclar) {
            a.ciz(g);
        }
    }
}
