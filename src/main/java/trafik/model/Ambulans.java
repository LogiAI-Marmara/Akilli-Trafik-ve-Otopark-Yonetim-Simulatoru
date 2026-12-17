package trafik.model;

/** Ambulans: beyaz gövdeli, kırmızı şeritli. */
public class Ambulans extends AcilArac {
    public static final double UZUNLUK = 22;
    /** En yüksek hızı (birim/sn). */
    public static final double MAX_HIZ = 100;
    private static final String RENK = "#f4f4f2";
    private static final String SERIT_RENGI = "#e5534b";

    public Ambulans(int id) {
        super(id, RENK, SERIT_RENGI, UZUNLUK, BinaTuru.HASTANE, Eylem.HASTAYA_GIDIYOR);
    }

    @Override
    public double getMaxHiz() {
        return MAX_HIZ;
    }

    @Override
    public String getTurAdi() {
        return "Ambulans";
    }
}
