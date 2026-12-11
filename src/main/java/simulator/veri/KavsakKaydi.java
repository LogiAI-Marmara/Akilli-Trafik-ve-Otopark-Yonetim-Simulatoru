package simulator.veri;

// Veritabanından okunan tek bir kavşak kaydıdır (kullanıcının eklediği kavşaklar).
public class KavsakKaydi {
    private String ad;
    private double gelmeOlasiligi;
    private int sira;

    public KavsakKaydi(String ad, double gelmeOlasiligi, int sira) {
        this.ad = ad;
        this.gelmeOlasiligi = gelmeOlasiligi;
        this.sira = sira;
    }

    public String getAd() {
        return ad;
    }

    public double getGelmeOlasiligi() {
        return gelmeOlasiligi;
    }

    public int getSira() {
        return sira;
    }
}
