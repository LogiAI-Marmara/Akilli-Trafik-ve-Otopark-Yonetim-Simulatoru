package trafik.model;

/**
 * Göreve giden acil araç (ambulans, polis, itfaiye): park etmez, kavşaklar ona yeşil yakar,
 * önündeki araçlar kenara çekilir ve o yolun ortasından geçer. Görevi bitince normal araç gibi döner.
 * Türler yalnızca boy, hız ve renkte ayrılır.
 */
public abstract class AcilArac extends Arac {
    private final String seritRengi;
    private final BinaTuru us;     // çıktığı ve görevden sonra döndüğü bina
    private final Eylem gorev;     // içindekilerin işi
    private boolean siren = true;
    private Serit gorevSeridi;     // görevinin bittiği şerit; görev sürüyorsa null

    protected AcilArac(int id, String renk, String seritRengi, double uzunluk, BinaTuru us, Eylem gorev) {
        super(id, renk, uzunluk);
        this.seritRengi = seritRengi;
        this.us = us;
        this.gorev = gorev;
    }

    @Override
    public boolean oncelikliMi() {
        return siren;
    }

    @Override
    public Eylem getEylem() {
        return gorevSeridi == null ? gorev : Eylem.USSE_DONUYOR;
    }

    /** Görev bitti. Siren hemen susmaz: bu şeritte kenarda duran araçların yanından ortadan geçmesi gerekir. */
    void gorevBitti() {
        gorevSeridi = getSerit();
    }

    /**
     * Görev şeridinden ve kavşaktan bütünüyle çıkınca, yolun ortasında değilse siren susar. Ortadayken susmaz:
     * yanında ona yol veren araç vardır, şeridine dönerse ona çarpar.
     */
    @Override
    public void ilerle(double dt, double bosluk) {
        super.ilerle(dt, bosluk);
        if (gorevSeridi != null && getSerit() != gorevSeridi && getKonum() >= getUzunluk() && getYanKayma() == 0) {
            siren = false;
        }
    }

    public BinaTuru getUs() { return us; }
    /** Gövdenin ortasındaki şeridin rengi. */
    public String getSeritRengi() { return seritRengi; }
}
