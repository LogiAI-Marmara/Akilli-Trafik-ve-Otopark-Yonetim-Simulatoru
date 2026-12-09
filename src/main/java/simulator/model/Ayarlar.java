package simulator.model;

// Simülasyonun tüm parametrelerini ve doğrulama kurallarını tutar.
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

    // Varsayılan ayarlarla oluşturur.
    public Ayarlar() {
        this(42, 1, 20, 5, 2, 0.4, 5, 30, 100);
    }

    // Verilen değerleri geçerli aralıklara göre kontrol ederek oluşturur.
    public Ayarlar(long seed, int otoparkSayisi, int parkYeriSayisi, int yesilSuresi,
            int gecisKapasitesi, double gelmeOlasiligi, int minParkSuresi,
            int maxParkSuresi, int toplamAdim) {
        if (otoparkSayisi < 1 || otoparkSayisi > 5) {
            throw new IllegalArgumentException("Otopark sayısı 1 ile 5 arasında olmalıdır.");
        }
        if (parkYeriSayisi < 1 || parkYeriSayisi > 100) {
            throw new IllegalArgumentException("Park yeri sayısı 1 ile 100 arasında olmalıdır.");
        }
        if (yesilSuresi < 1 || yesilSuresi > 30) {
            throw new IllegalArgumentException("Yeşil süresi 1 ile 30 arasında olmalıdır.");
        }
        if (gecisKapasitesi < 1 || gecisKapasitesi > 10) {
            throw new IllegalArgumentException("Geçiş kapasitesi 1 ile 10 arasında olmalıdır.");
        }
        if (gelmeOlasiligi < 0.0 || gelmeOlasiligi > 1.0) {
            throw new IllegalArgumentException("Gelme olasılığı 0.0 ile 1.0 arasında olmalıdır.");
        }
        if (minParkSuresi < 1) {
            throw new IllegalArgumentException("Minimum park süresi en az 1 olmalıdır.");
        }
        if (maxParkSuresi < minParkSuresi) {
            throw new IllegalArgumentException("Maksimum park süresi minimum park süresinden küçük olamaz.");
        }
        if (toplamAdim < 10 || toplamAdim > 1000) {
            throw new IllegalArgumentException("Toplam adım 10 ile 1000 arasında olmalıdır.");
        }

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

    public long getSeed() {
        return seed;
    }

    public int getOtoparkSayisi() {
        return otoparkSayisi;
    }

    public int getParkYeriSayisi() {
        return parkYeriSayisi;
    }

    public int getYesilSuresi() {
        return yesilSuresi;
    }

    public int getGecisKapasitesi() {
        return gecisKapasitesi;
    }

    public double getGelmeOlasiligi() {
        return gelmeOlasiligi;
    }

    public int getMinParkSuresi() {
        return minParkSuresi;
    }

    public int getMaxParkSuresi() {
        return maxParkSuresi;
    }

    public int getToplamAdim() {
        return toplamAdim;
    }
}
