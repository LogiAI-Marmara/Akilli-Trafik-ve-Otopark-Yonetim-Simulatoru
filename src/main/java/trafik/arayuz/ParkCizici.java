package trafik.arayuz;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import trafik.model.Nokta;
import trafik.model.Park;

/** Modeldeki parkı çizer: çim, gölet, yürüyüş yolu, patikalar, banklar. Ağaçları da dikler; onlar süstür, modelde yoktur. */
class ParkCizici {
    private static final Color CIM = Color.web("#5d8a45");
    private static final Color YURUYUS_YOLU = Color.web("#d8c7a0");
    private static final Color GOLET = Color.web("#4f93b8");
    private static final Color GOLET_PARILTISI = Color.web("#8cc3dc", 0.6);
    private static final Color GOLET_KENARI = Color.web("#8d8a78");
    private static final Color BANK = Color.web("#7a4b2a");
    private static final Color BANK_ARKASI = Color.web("#4f2f1a");

    private static final double KOSE = 12;
    /** Gölet elipstir; yarıçapları parkın bu oranıdır. */
    private static final double GOLET_ORANI = 0.2;
    private static final double YOL_ENI = 10;
    private static final double BANK_BOYU = 11;
    private static final double BANK_ENI = 3.5;

    private static final int AGAC_DENEMESI = 110;
    private static final double AGAC_EN_KUCUK = 5;
    private static final double AGAC_EN_BUYUK = 10;
    /** Ağaçlar yürüyüş yoluna ve parkın kenarına bu kadar yaklaşmaz. */
    private static final double AGAC_PAYI = 9;

    private final Park park;
    private final Rectangle2D alan;
    private final List<Agac> agaclar = new ArrayList<>();

    ParkCizici(Park park, Random r) {
        this.park = park;
        this.alan = new Rectangle2D(park.getOrta().getX() - park.getGenislik() / 2, park.getOrta().getY() - park.getYukseklik() / 2,
                park.getGenislik(), park.getYukseklik());
        agacDik(r);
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
        Nokta orta = park.getOrta();
        double dx = (p.getX() - orta.getX()) / (alan.getWidth() * Park.HALKA_ORANI + Park.BANK_UZAKLIGI + AGAC_PAYI);
        double dy = (p.getY() - orta.getY()) / (alan.getHeight() * Park.HALKA_ORANI + Park.BANK_UZAKLIGI + AGAC_PAYI);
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
        for (Nokta kapi : park.getKapilar()) {
            Cizim.cizgi(g, kapi, park.patikaSonu(kapi), YOL_ENI, YURUYUS_YOLU);
        }
        elipsCiz(g, Park.HALKA_ORANI, YURUYUS_YOLU, YOL_ENI, null);
        elipsCiz(g, GOLET_ORANI, GOLET_KENARI, 3, GOLET);
        g.setStroke(GOLET_PARILTISI);
        g.setLineWidth(1.5);
        double rx = alan.getWidth() * GOLET_ORANI * 0.6;
        double ry = alan.getHeight() * GOLET_ORANI * 0.6;
        g.strokeArc(park.getOrta().getX() - rx, park.getOrta().getY() - ry, 2 * rx, 2 * ry, 100, 70, ArcType.OPEN);

        for (int i = 0; i < Park.BANK_SAYISI; i++) {
            bankCiz(g, park.bankYeri(i), park.bankAcisi(i));
        }
        for (Agac a : agaclar) {
            a.ciz(g);
        }
    }

    private void elipsCiz(GraphicsContext g, double oran, Color kenar, double kalinlik, Color dolgu) {
        double rx = alan.getWidth() * oran;
        double ry = alan.getHeight() * oran;
        double x = park.getOrta().getX() - rx;
        double y = park.getOrta().getY() - ry;
        if (dolgu != null) {
            g.setFill(dolgu);
            g.fillOval(x, y, 2 * rx, 2 * ry);
        }
        g.setStroke(kenar);
        g.setLineWidth(kalinlik);
        g.strokeOval(x, y, 2 * rx, 2 * ry);
    }

    /** Yolun dışında, gölete bakan bank; arkalığı dış tarafındadır. */
    private static void bankCiz(GraphicsContext g, Nokta p, double aci) {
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
    }
}
