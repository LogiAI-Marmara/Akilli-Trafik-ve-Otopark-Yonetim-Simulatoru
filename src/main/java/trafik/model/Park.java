package trafik.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Bir bloğu kaplayan şehir parkı: ortadaki göletin çevresinde halka yürüyüş yolu, dört kenardan ona bağlanan patikalar
 * ve banklar. Yürüyen ve oturan insanlar buradadır; trafiği etkilemezler.
 */
public class Park {
    /** Park, çevresindeki yolların ortasından bu kadar içeride başlar. */
    public static final double YOLA_UZAKLIK = 20;
    /** Halka yol elipstir; yarıçapları parkın eninin ve boyunun bu oranıdır. */
    public static final double HALKA_ORANI = 0.32;
    /** Banklar halka yolun ortasından bu kadar dışarıdadır. */
    public static final double BANK_UZAKLIGI = 10;
    public static final int BANK_SAYISI = 12;
    /** Halka yolun köşe sayısı (insanlar köşeden köşeye yürür). */
    private static final int HALKA_KOSESI = 32;

    private static final int HALKADA_YURUYEN = 14;
    private static final int PATIKADA_YURUYEN = 8;
    private static final double EN_YAVAS = 5;
    private static final double EN_HIZLI = 10;
    /** Bankların bu kadarında biri oturur. */
    private static final double DOLU_BANK_ORANI = 0.5;

    private final Nokta orta;
    private final double genislik;
    private final double yukseklik;
    private final List<Nokta> halka = new ArrayList<>();
    private final List<Nokta> kapilar;          // patikaların parkın kenarındaki uçları
    private final List<Insan> insanlar = new ArrayList<>();

    /** Sol üst ve sağ alt köşesindeki yol ortaları verilen bloğa kurulur. */
    Park(Nokta solUst, Nokta sagAlt) {
        this.orta = solUst.arasinda(sagAlt, 0.5);
        this.genislik = sagAlt.getX() - solUst.getX() - 2 * YOLA_UZAKLIK;
        this.yukseklik = sagAlt.getY() - solUst.getY() - 2 * YOLA_UZAKLIK;
        for (int i = 0; i <= HALKA_KOSESI; i++) {
            halka.add(elips(2 * Math.PI * i / HALKA_KOSESI, 0));
        }
        kapilar = List.of(new Nokta(orta.getX(), orta.getY() - yukseklik / 2), new Nokta(orta.getX(), orta.getY() + yukseklik / 2),
                new Nokta(orta.getX() - genislik / 2, orta.getY()), new Nokta(orta.getX() + genislik / 2, orta.getY()));
    }

    /** Halka yolun aci yönündeki noktasından pay kadar dışarısı. */
    private Nokta elips(double aci, double pay) {
        return new Nokta(orta.getX() + Math.cos(aci) * (genislik * HALKA_ORANI + pay),
                orta.getY() + Math.sin(aci) * (yukseklik * HALKA_ORANI + pay));
    }

    /** Parkı insanlarla doldurur: kimi halkada döner, kimi patikadan gelip gider, kimi bankta oturur. */
    void insanlariYerlestir(Random rastgele) {
        List<Nokta> tersHalka = new ArrayList<>(halka);
        Collections.reverse(tersHalka);
        for (int i = 0; i < HALKADA_YURUYEN; i++) {
            yuruyenEkle(rastgele, i % 2 == 0 ? halka : tersHalka);
        }
        for (int i = 0; i < PATIKADA_YURUYEN; i++) {
            // patikadan gelir, göletin çevresini dolaşır, aynı patikadan çıkar
            Nokta kapi = kapilar.get(i % kapilar.size());
            int bas = halka.indexOf(patikaSonu(kapi));
            List<Nokta> yol = new ArrayList<>();
            yol.add(kapi);
            for (int j = 0; j <= HALKA_KOSESI; j++) {
                yol.add(halka.get((bas + j) % HALKA_KOSESI));
            }
            yol.add(kapi);
            yuruyenEkle(rastgele, yol);
        }
        for (int i = 0; i < BANK_SAYISI; i++) {
            if (rastgele.nextDouble() < DOLU_BANK_ORANI) {
                Insan oturan = new Insan(rastgele, Eylem.BANKTA_OTURUYOR);
                oturan.setKonum(bankYeri(i));
                insanlar.add(oturan);
            }
        }
    }

    private void yuruyenEkle(Random rastgele, List<Nokta> yol) {
        Insan i = new Insan(rastgele, Eylem.PARKTA_YURUYOR);
        i.gez(yol, EN_YAVAS + rastgele.nextDouble() * (EN_HIZLI - EN_YAVAS), rastgele.nextDouble() * Nokta.yolUzunlugu(yol));
        insanlar.add(i);
    }

    /** Patikanın halka yola bağlandığı yer: kapıya en yakın köşe. */
    public Nokta patikaSonu(Nokta kapi) {
        Nokta enYakin = halka.get(0);
        for (Nokta p : halka) {
            if (p.uzaklik(kapi) < enYakin.uzaklik(kapi)) {
                enYakin = p;
            }
        }
        return enYakin;
    }

    /** i. bankın göletin ortasından bakınca yönü (radyan) ve yeri. */
    public double bankAcisi(int i) {
        return 2 * Math.PI * (i + 0.5) / BANK_SAYISI;
    }

    public Nokta bankYeri(int i) {
        return elips(bankAcisi(i), BANK_UZAKLIGI);
    }

    void ilerlet(double dt) {
        for (Insan i : insanlar) {
            i.yuru(dt);
        }
    }

    public Nokta getOrta() { return orta; }
    public double getGenislik() { return genislik; }
    public double getYukseklik() { return yukseklik; }
    public List<Nokta> getKapilar() { return kapilar; }
    public List<Insan> getInsanlar() { return insanlar; }
}
