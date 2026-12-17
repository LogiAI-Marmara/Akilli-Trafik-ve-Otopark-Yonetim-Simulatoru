package trafik.model;

/** Polis arabası: otomobil boyundadır, acil araçların en hızlısıdır. */
public class Polis extends AcilArac {
    public static final double UZUNLUK = 19;
    /** En yüksek hızı (birim/sn). */
    public static final double MAX_HIZ = 110;
    private static final String RENK = "#1d3f8f";
    private static final String SERIT_RENGI = "#f4f4f2";

    public Polis(int id) {
        super(id, RENK, SERIT_RENGI, UZUNLUK, BinaTuru.KARAKOL, Eylem.OLAYA_GIDIYOR);
    }

    @Override
    public double getMaxHiz() {
        return MAX_HIZ;
    }

    @Override
    public String getTurAdi() {
        return "Polis";
    }
}
