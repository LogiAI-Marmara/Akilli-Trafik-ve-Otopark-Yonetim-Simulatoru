package trafik.model;

/** İtfaiye: en uzun ve en yavaş acil araçtır. */
public class Itfaiye extends AcilArac {
    public static final double UZUNLUK = 28;
    /** En yüksek hızı (birim/sn). */
    public static final double MAX_HIZ = 85;
    private static final String RENK = "#c8281e";
    private static final String SERIT_RENGI = "#f2c94c";

    public Itfaiye(int id) {
        super(id, RENK, SERIT_RENGI, UZUNLUK, BinaTuru.ITFAIYE, Eylem.YANGINA_GIDIYOR);
    }

    @Override
    public double getMaxHiz() {
        return MAX_HIZ;
    }

    @Override
    public String getTurAdi() {
        return "İtfaiye";
    }
}
