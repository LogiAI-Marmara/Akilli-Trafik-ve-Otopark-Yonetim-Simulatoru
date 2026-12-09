package simulator.model;

public class Ayarlar {
    private final long seed;
    private final int otoparkSayisi;
    private final int parkYeriSayisi;
    private final int yesilSuresi;
    private final int gecisKapasitesi;
    private final double gelmeOlasiligi;
    private final int minParkSuresi;
    private final int maxParkSuresi;
    private final int toplamAdim;

    public Ayarlar() {
        this(42, 1, 20, 5, 2, 0.4, 5, 30, 100);
    }

    public Ayarlar(long seed, int otoparkSayisi, int parkYeriSayisi, int yesilSuresi,
                   int gecisKapasitesi, double gelmeOlasiligi, int minParkSuresi,
                   int maxParkSuresi, int toplamAdim) {
        aralikKontrol("Otopark sayısı", otoparkSayisi, 1, 5);
        aralikKontrol("Park yeri sayısı", parkYeriSayisi, 1, 100);
        aralikKontrol("Yeşil süresi", yesilSuresi, 1, 30);
        aralikKontrol("Geçiş kapasitesi", gecisKapasitesi, 1, 10);
        if (gelmeOlasiligi < 0.0 || gelmeOlasiligi > 1.0) {
            throw new IllegalArgumentException("Gelme olasılığı 0.0 ile 1.0 arasında olmalı: " + gelmeOlasiligi);
        }
        if (minParkSuresi < 1) {
            throw new IllegalArgumentException("Min park süresi en az 1 olmalı: " + minParkSuresi);
        }
        if (maxParkSuresi < minParkSuresi) {
            throw new IllegalArgumentException("Max park süresi, min park süresinden küçük olamaz: " + maxParkSuresi);
        }
        aralikKontrol("Toplam adım", toplamAdim, 10, 1000);
        this.seed = seed;
        this.otoparkSayisi = otoparkSayisi;
        this.parkYeriSayisi = parkYeriSayisi;
        this.yesilSuresi = yesilSuresi;
        this.gecisKapasitesi = gecisKapasitesi;
        this.gelmeOlasiligi = gelmeOlasiligi;
        this.minParkSuresi = minParkSuresi;
        this.maxParkSuresi = maxParkSuresi;
        this.toplamAdim = toplamAdim;
    }

    private static void aralikKontrol(String ad, int deger, int min, int max) {
        if (deger < min || deger > max) {
            throw new IllegalArgumentException(ad + " " + min + " ile " + max + " arasında olmalı: " + deger);
        }
    }

    public long getSeed() { return seed; }
    public int getOtoparkSayisi() { return otoparkSayisi; }
    public int getParkYeriSayisi() { return parkYeriSayisi; }
    public int getYesilSuresi() { return yesilSuresi; }
    public int getGecisKapasitesi() { return gecisKapasitesi; }
    public double getGelmeOlasiligi() { return gelmeOlasiligi; }
    public int getMinParkSuresi() { return minParkSuresi; }
    public int getMaxParkSuresi() { return maxParkSuresi; }
    public int getToplamAdim() { return toplamAdim; }
}
