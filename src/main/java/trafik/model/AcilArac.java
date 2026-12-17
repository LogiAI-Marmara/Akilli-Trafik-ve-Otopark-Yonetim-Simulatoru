package trafik.model;

/**
 * Göreve giden acil araç (ambulans, polis, itfaiye): park etmez, kavşaklar ona yeşil yakar,
 * önündeki araçlar kenara çekilir ve o yolun ortasından geçer. Türler yalnızca boy, hız ve renkte ayrılır.
 */
public abstract class AcilArac extends Arac {
    private final String seritRengi;

    protected AcilArac(int id, String renk, String seritRengi, double uzunluk) {
        super(id, renk, uzunluk);
        this.seritRengi = seritRengi;
    }

    @Override
    public boolean oncelikliMi() {
        return true;
    }

    /** Gövdenin ortasındaki şeridin rengi. */
    public String getSeritRengi() { return seritRengi; }
}
