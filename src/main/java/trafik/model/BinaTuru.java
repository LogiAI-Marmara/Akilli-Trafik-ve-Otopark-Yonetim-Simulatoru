package trafik.model;

/** Şehirdeki bina türleri. Her acil aracın bir üssü vardır: ambulans hastaneden, polis karakoldan, itfaiye kendi binasından çıkar. */
public enum BinaTuru {
    HASTANE("Hastane"), KARAKOL("Karakol"), ITFAIYE("İtfaiye"), AVM("AVM"), OKUL("Okul");

    private final String ad;

    BinaTuru(String ad) {
        this.ad = ad;
    }

    public String getAd() { return ad; }
}
