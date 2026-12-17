package trafik.arayuz;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import trafik.model.Harita;
import trafik.model.Nokta;

/** Haritanın ekrandaki görünümü: ne kadar yakından ve neresinden bakıldığı. Yakınlaştırma ve kaydırma burada hesaplanır. */
class Gorunum {
    /** En yakın görünümde bir harita birimi bu kadar pikseldir. */
    private static final double EN_BUYUK_OLCEK = 5;

    private Harita harita;
    private double genislik;        // görünüm alanı (piksel)
    private double yukseklik;
    private double olcek;           // bir harita biriminin piksel karşılığı
    private double kaymaX;          // haritanın sol üst köşesinin ekrandaki yeri
    private double kaymaY;
    private int surum = 0;          // görünüm her değiştiğinde artar

    /** Her karede çağrılır: harita değiştiyse tamamını gösterir, pencere boyu değiştiyse görünümü ona uydurur. */
    void ayarla(Harita h, double genislik, double yukseklik) {
        if (h == harita && genislik == this.genislik && yukseklik == this.yukseklik) {
            return;
        }
        boolean tamamiGorunuyor = h != harita || olcek <= tamOlcek();
        this.harita = h;
        this.genislik = genislik;
        this.yukseklik = yukseklik;
        if (tamamiGorunuyor) {
            olcek = tamOlcek();
        }
        sinirla();
    }

    /** Bütün haritanın ekrana sığdığı ölçek. */
    private double tamOlcek() {
        return Math.min(genislik / harita.getGenislik(), yukseklik / harita.getYukseklik());
    }

    /** Ekrandaki (x, y) noktasını yerinde tutarak görünümü kat kadar büyütür. */
    void yakinlastir(double x, double y, double kat) {
        double yeni = Math.max(tamOlcek(), Math.min(EN_BUYUK_OLCEK, olcek * kat));
        kaymaX = x - (x - kaymaX) * yeni / olcek;
        kaymaY = y - (y - kaymaY) * yeni / olcek;
        olcek = yeni;
        sinirla();
    }

    void kaydir(double dx, double dy) {
        kaymaX += dx;
        kaymaY += dy;
        sinirla();
    }

    private void sinirla() {
        kaymaX = sinirla(kaymaX, genislik, harita.getGenislik() * olcek);
        kaymaY = sinirla(kaymaY, yukseklik, harita.getYukseklik() * olcek);
        surum++;
    }

    /** Harita ekrandan küçükse ortalanır; büyükse kenarında boşluk kalmayacak kadar kayabilir. */
    private static double sinirla(double kayma, double ekran, double haritaBoyu) {
        if (haritaBoyu <= ekran) {
            return (ekran - haritaBoyu) / 2;
        }
        return Math.max(ekran - haritaBoyu, Math.min(0, kayma));
    }

    Nokta haritaya(double x, double y) {
        return new Nokta((x - kaymaX) / olcek, (y - kaymaY) / olcek);
    }

    Point2D ekrana(Nokta p) {
        return new Point2D(p.getX() * olcek + kaymaX, p.getY() * olcek + kaymaY);
    }

    /** Haritanın şu anda ekranda görünen bölümü. */
    Rectangle2D gorunenAlan() {
        return new Rectangle2D(-kaymaX / olcek, -kaymaY / olcek, genislik / olcek, yukseklik / olcek);
    }

    boolean ekrandaMi(Point2D p) {
        return p.getX() >= 0 && p.getX() <= genislik && p.getY() >= 0 && p.getY() <= yukseklik;
    }

    /** Görünümün değişip değişmediğini anlamak için: değer aynıysa görünüm de aynıdır. */
    int getSurum() { return surum; }
    double getOlcek() { return olcek; }
    double getKaymaX() { return kaymaX; }
    double getKaymaY() { return kaymaY; }
    double getGenislik() { return genislik; }
    double getYukseklik() { return yukseklik; }
}
