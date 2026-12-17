package trafik.model;

/** Şehirdeki bina türleri. Her acil aracın bir üssü vardır: ambulans hastaneden, polis karakoldan, itfaiye kendi binasından çıkar. */
public enum BinaTuru {
    HASTANE("Hastane", Eylem.HASTANEYE_GIDIYOR), KARAKOL("Karakol", Eylem.KARAKOLA_GIDIYOR),
    ITFAIYE("İtfaiye", Eylem.GEZIYOR),        // otoparkı yoktur, ziyaretçisi de olmaz
    AVM("AVM", Eylem.ALISVERISE_GIDIYOR), OKUL("Okul", Eylem.OKULA_GIDIYOR);

    private final String ad;
    private final Eylem ziyaret;

    BinaTuru(String ad, Eylem ziyaret) {
        this.ad = ad;
        this.ziyaret = ziyaret;
    }

    /** Bu binaya gelenlerin işi. */
    public Eylem getZiyaret() { return ziyaret; }
    public String getAd() { return ad; }
}
