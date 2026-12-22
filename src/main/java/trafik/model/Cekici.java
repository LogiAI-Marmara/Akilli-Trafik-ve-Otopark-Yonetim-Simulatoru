package trafik.model;

/** Çekici: kazalı aracı kasasına alıp şehirden çıkarır. Sireni yoktur, normal trafiğe uyar ve ona yol verilmez. */
public class Cekici extends Arac {
    public static final double UZUNLUK = 30;
    /** En yüksek hızı (birim/sn). */
    public static final double MAX_HIZ = 70;
    private static final String RENK = "#e0a526";

    private Arac yuk;      // kasadaki kazalı araç; boşsa null

    public Cekici(int id) {
        super(id, RENK, UZUNLUK);
        setAmac(Eylem.ARAC_CEKIYOR);
    }

    /** Hedefindeki kazaya vardı mı (kazalı aracın arkasında mı)? */
    boolean kazayaVardiMi() {
        return getSerit() == getHedef().getSerit() && getKonum() >= getHedef().getSeritKonumu() - VARIS_PAYI;
    }

    /** Kazalı araç şeritten kalkar; aynı nesne kasada durur. */
    void yukle(Arac kazali) {
        kazali.sehirdenAyril();
        yuk = kazali;
    }

    @Override
    public double getMaxHiz() {
        return MAX_HIZ;
    }

    @Override
    public String getTurAdi() {
        return "Çekici";
    }

    public Arac getYuk() { return yuk; }
}
