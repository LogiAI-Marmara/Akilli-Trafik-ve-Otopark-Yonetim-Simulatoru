package trafik.model;

/** Ambulans: daha uzun ve hızlıdır, park etmez; kavşaklar ona öncelik (yeşil) verir. */
public class Ambulans extends Arac {
    /** Ambulansın boyu; otomobilden uzundur. */
    public static final double UZUNLUK = 22;
    /** Ambulansın en yüksek hızı (birim/sn); otomobillerin hepsinden hızlıdır. */
    public static final double MAX_HIZ = 100;
    private static final String RENK = "#f4f4f2";
    /** Yol verilirken ambulans şerit ortasından orta çizgiye kayar; iki yandaki araçlar kenara çekilmiştir. */
    public static final double ORTAYA_KAYMA = -Serit.YOL_ORTASINA_UZAKLIK;

    public Ambulans(int id) {
        super(id, RENK, UZUNLUK);
    }

    @Override
    public double kenarKaydirmasi() {
        return ORTAYA_KAYMA;
    }

    @Override
    public double getMaxHiz() {
        return MAX_HIZ;
    }

    @Override
    public String getTurAdi() {
        return "Ambulans";
    }

    @Override
    public boolean oncelikliMi() {
        return true;
    }
}
