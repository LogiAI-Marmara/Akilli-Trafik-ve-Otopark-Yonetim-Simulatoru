package trafik.arayuz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import trafik.model.Insan;
import trafik.model.Nokta;

/**
 * Bir bloğu kaplayan park: ortada gölet, çevresinde yürüyüş yolu, dört kenardan yola bağlanan patikalar, banklar,
 * ağaçlar ve gezen insanlar. Süstür, modelde yoktur.
 */
class SehirParki {
    private static final Color CIM = Color.web("#5d8a45");
    private static final Color YURUYUS_YOLU = Color.web("#d8c7a0");
    private static final Color GOLET = Color.web("#4f93b8");
    private static final Color GOLET_PARILTISI = Color.web("#8cc3dc", 0.6);
    private static final Color GOLET_KENARI = Color.web("#8d8a78");
    private static final Color BANK = Color.web("#7a4b2a");
    private static final Color BANK_ARKASI = Color.web("#4f2f1a");

    private static final double KOSE = 12;
    /** Gölet ve çevresindeki yürüyüş yolu elipstir; yarıçapları bloğun bu oranlarıdır. */
    private static final double GOLET_ORANI = 0.2;
    private static final double HALKA_ORANI = 0.32;
    private static final double YOL_ENI = 10;
    /** Halka yolun köşe sayısı (gezginler köşeden köşeye yürür). */
    private static final int HALKA_KOSESI = 32;

    private static final int BANK_SAYISI = 12;
    private static final double BANK_BOYU = 11;
    private static final double BANK_ENI = 3.5;
    /** Banklar yürüyüş yolunun ortasından bu kadar dışarıdadır. */
    private static final double BANK_UZAKLIGI = 10;
    /** Bankların bu kadarında biri oturur. */
    private static final double DOLU_BANK_ORANI = 0.5;

    private static final int HALKADA_GEZEN = 14;
    private static final int PATIKADA_GEZEN = 8;
    private static final double EN_YAVAS = 5;
    private static final double EN_HIZLI = 10;

    private static final int AGAC_DENEMESI = 110;
    private static final double AGAC_EN_KUCUK = 5;
    private static final double AGAC_EN_BUYUK = 10;
    /** Ağaçlar yürüyüş yoluna ve bloğun kenarına bu kadar yaklaşmaz. */
    private static final double AGAC_PAYI = 9;

    private final Rectangle2D alan;
    private final Nokta orta;
    private final List<Nokta> halka = new ArrayList<>();
    private final List<Nokta> kapilar;                        // patikaların bloğun kenarındaki uçları
    private final List<Gezgin> gezginler = new ArrayList<>();
    private final List<Insan> bankta = new ArrayList<>();     // i. bankta oturan; boşsa null
    private final List<Agac> agaclar = new ArrayList<>();

    SehirParki(Rectangle2D alan, Random r) {
        this.alan = alan;
        this.orta = new Nokta(alan.getMinX() + alan.getWidth() / 2, alan.getMinY() + alan.getHeight() / 2);
        for (int i = 0; i <= HALKA_KOSESI; i++) {
            halka.add(elips(2 * Math.PI * i / HALKA_KOSESI, HALKA_ORANI, 0));
        }
        kapilar = List.of(new Nokta(orta.getX(), alan.getMinY()), new Nokta(orta.getX(), alan.getMaxY()),
                new Nokta(alan.getMinX(), orta.getY()), new Nokta(alan.getMaxX(), orta.getY()));
        for (int i = 0; i < BANK_SAYISI; i++) {
            bankta.add(r.nextDouble() < DOLU_BANK_ORANI ? new Insan(r) : null);
        }
        gezginleriYerlestir(r);
        agacDik(r);
    }

    /** Parkın ortasından aci yönünde, yarıçapları alanın oranı kadar (artı pay) olan elipsin noktası. */
    private Nokta elips(double aci, double oran, double pay) {
        return new Nokta(orta.getX() + Math.cos(aci) * (alan.getWidth() * oran + pay),
                orta.getY() + Math.sin(aci) * (alan.getHeight() * oran + pay));
    }

    private void gezginleriYerlestir(Random r) {
        List<Nokta> tersHalka = new ArrayList<>(halka);
        Collections.reverse(tersHalka);
        for (int i = 0; i < HALKADA_GEZEN; i++) {
            gezginEkle(r, i % 2 == 0 ? halka : tersHalka);
        }
        for (int i = 0; i < PATIKADA_GEZEN; i++) {
            // patikadan gelir, göletin çevresini dolaşır, aynı patikadan çıkar
            Nokta kapi = kapilar.get(i % kapilar.size());
            int bas = enYakinHalkaKosesi(kapi);
            List<Nokta> yol = new ArrayList<>();
            yol.add(kapi);
            for (int j = 0; j <= HALKA_KOSESI; j++) {
                yol.add(halka.get((bas + j) % HALKA_KOSESI));
            }
            yol.add(kapi);
            gezginEkle(r, yol);
        }
    }

    private void gezginEkle(Random r, List<Nokta> yol) {
        double hiz = EN_YAVAS + r.nextDouble() * (EN_HIZLI - EN_YAVAS);
        gezginler.add(new Gezgin(new Insan(r), yol, hiz, r.nextDouble() * Nokta.yolUzunlugu(yol)));
    }

    private int enYakinHalkaKosesi(Nokta p) {
        int enYakin = 0;
        for (int i = 1; i < halka.size(); i++) {
            if (halka.get(i).uzaklik(p) < halka.get(enYakin).uzaklik(p)) {
                enYakin = i;
            }
        }
        return enYakin;
    }

    private void agacDik(Random r) {
        for (int i = 0; i < AGAC_DENEMESI; i++) {
            double yaricap = AGAC_EN_KUCUK + r.nextDouble() * (AGAC_EN_BUYUK - AGAC_EN_KUCUK);
            Nokta p = new Nokta(alan.getMinX() + AGAC_PAYI + r.nextDouble() * (alan.getWidth() - 2 * AGAC_PAYI),
                    alan.getMinY() + AGAC_PAYI + r.nextDouble() * (alan.getHeight() - 2 * AGAC_PAYI));
            if (agacaUygun(p, yaricap)) {
                agaclar.add(new Agac(p, yaricap, r.nextDouble()));
            }
        }
    }

    /** Göletin, yürüyüş yolunun, bankların ve başka bir ağacın üstünde değilse. */
    private boolean agacaUygun(Nokta p, double yaricap) {
        double dx = (p.getX() - orta.getX()) / (alan.getWidth() * HALKA_ORANI + BANK_UZAKLIGI + AGAC_PAYI);
        double dy = (p.getY() - orta.getY()) / (alan.getHeight() * HALKA_ORANI + BANK_UZAKLIGI + AGAC_PAYI);
        boolean patikada = Math.min(Math.abs(p.getX() - orta.getX()), Math.abs(p.getY() - orta.getY())) < yaricap + YOL_ENI / 2;
        if (dx * dx + dy * dy < 1 || patikada) {
            return false;
        }
        for (Agac a : agaclar) {
            if (a.getMerkez().uzaklik(p) < yaricap * 2) {
                return false;
            }
        }
        return true;
    }

    void ciz(GraphicsContext g) {
        g.setFill(CIM);
        g.fillRoundRect(alan.getMinX(), alan.getMinY(), alan.getWidth(), alan.getHeight(), KOSE, KOSE);
        for (Nokta kapi : kapilar) {
            Cizim.cizgi(g, kapi, halka.get(enYakinHalkaKosesi(kapi)), YOL_ENI, YURUYUS_YOLU);
        }
        elipsCiz(g, HALKA_ORANI, YURUYUS_YOLU, YOL_ENI, null);
        elipsCiz(g, GOLET_ORANI, GOLET_KENARI, 3, GOLET);
        g.setStroke(GOLET_PARILTISI);
        g.setLineWidth(1.5);
        double rx = alan.getWidth() * GOLET_ORANI * 0.6;
        double ry = alan.getHeight() * GOLET_ORANI * 0.6;
        g.strokeArc(orta.getX() - rx, orta.getY() - ry, 2 * rx, 2 * ry, 100, 70, ArcType.OPEN);

        for (int i = 0; i < BANK_SAYISI; i++) {
            bankCiz(g, 2 * Math.PI * (i + 0.5) / BANK_SAYISI, bankta.get(i));
        }
        for (Agac a : agaclar) {
            a.ciz(g);
        }
    }

    void gezginleriCiz(GraphicsContext g, double sure) {
        for (Gezgin gezgin : gezginler) {
            gezgin.ciz(g, sure);
        }
    }

    private void elipsCiz(GraphicsContext g, double oran, Color kenar, double kalinlik, Color dolgu) {
        double rx = alan.getWidth() * oran;
        double ry = alan.getHeight() * oran;
        if (dolgu != null) {
            g.setFill(dolgu);
            g.fillOval(orta.getX() - rx, orta.getY() - ry, 2 * rx, 2 * ry);
        }
        g.setStroke(kenar);
        g.setLineWidth(kalinlik);
        g.strokeOval(orta.getX() - rx, orta.getY() - ry, 2 * rx, 2 * ry);
    }

    /** Yolun dışında, gölete bakan bank; arkalığı dış tarafındadır. */
    private void bankCiz(GraphicsContext g, double aci, Insan oturan) {
        Nokta p = elips(aci, HALKA_ORANI, BANK_UZAKLIGI);
        g.save();
        g.translate(p.getX(), p.getY());
        g.rotate(Math.toDegrees(aci) - 90);        // +y parkın dışına bakar
        g.setFill(Cizim.GOLGE);
        g.fillRect(-BANK_BOYU / 2 + 1, -BANK_ENI / 2 + 1, BANK_BOYU, BANK_ENI + 1);
        g.setFill(BANK);
        g.fillRect(-BANK_BOYU / 2, -BANK_ENI / 2, BANK_BOYU, BANK_ENI);
        g.setFill(BANK_ARKASI);
        g.fillRect(-BANK_BOYU / 2, BANK_ENI / 2, BANK_BOYU, 1);
        g.restore();
        if (oturan != null) {
            InsanCizici.ciz(g, oturan, p);
        }
    }

    Nokta getOrta() { return orta; }
}
