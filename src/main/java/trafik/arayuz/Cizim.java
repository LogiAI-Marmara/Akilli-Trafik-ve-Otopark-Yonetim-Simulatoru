package trafik.arayuz;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import trafik.model.Nokta;
import trafik.model.Serit;

/** Bütün çizicilerin kullandığı küçük çizim işleri ve ortak renkler. */
class Cizim {
    static final Color AMBER = Color.web("#f2a93b");
    static final Color KIRMIZI = Color.web("#e5534b");
    static final Color YESIL = Color.web("#3fd07f");
    static final Color SARI = Color.web("#ffd23f");
    static final Color ENGELLI_MAVISI = Color.web("#2467c9");
    static final Color SARJ_YESILI = Color.web("#1f8f5f");
    static final Color ASFALT = Color.web("#3d4249");
    static final Color KALDIRIM = Color.web("#a7a9a6");
    static final Color GOLGE = Color.web("#000000", 0.28);

    static void cizgi(GraphicsContext g, Nokta a, Nokta b, double kalinlik, Color renk) {
        g.setStroke(renk);
        g.setLineWidth(kalinlik);
        g.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
    }

    static void daire(GraphicsContext g, Nokta m, double r, Color renk) {
        g.setFill(renk);
        g.fillOval(m.getX() - r, m.getY() - r, 2 * r, 2 * r);
    }

    static void cember(GraphicsContext g, Nokta m, double r, double kalinlik, Color renk) {
        g.setStroke(renk);
        g.setLineWidth(kalinlik);
        g.strokeOval(m.getX() - r, m.getY() - r, 2 * r, 2 * r);
    }

    static void kutu(GraphicsContext g, Rectangle2D k, Color renk) {
        g.setFill(renk);
        g.fillRect(k.getMinX(), k.getMinY(), k.getWidth(), k.getHeight());
    }

    /** Şeridin yanındaki dikdörtgen alan: şerit boyunca [bas, son], şeridin sağına doğru [ic, dis] aralığında. */
    static Rectangle2D seritKutusu(Serit s, double bas, double son, double ic, double dis) {
        Nokta a = s.kenarNoktasi(bas, ic);
        Nokta b = s.kenarNoktasi(son, dis);
        return new Rectangle2D(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()),
                Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
    }

    /** Kutunun her yandan pay kadar genişletilmişi (pay eksiyse daraltılmışı). */
    static Rectangle2D genislet(Rectangle2D k, double pay) {
        return new Rectangle2D(k.getMinX() - pay, k.getMinY() - pay, k.getWidth() + 2 * pay, k.getHeight() + 2 * pay);
    }
}
