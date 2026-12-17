package trafik.model;

/** Hava durumu: kötü havada araçlar yavaş gider ve frenleri zayıflar, bu yüzden durmaları daha uzun sürer. */
public enum HavaDurumu {
    ACIK("Açık", 1, 1),
    YAGMURLU("Yağmurlu", 0.85, 0.6),
    KARLI("Karlı", 0.7, 0.35);

    private final String ad;
    private final double hizKatsayisi;
    private final double frenKatsayisi;

    HavaDurumu(String ad, double hizKatsayisi, double frenKatsayisi) {
        this.ad = ad;
        this.hizKatsayisi = hizKatsayisi;
        this.frenKatsayisi = frenKatsayisi;
    }

    public String getAd() { return ad; }
    /** Aracın en yüksek hızı bununla çarpılır. */
    public double getHizKatsayisi() { return hizKatsayisi; }
    /** Aracın fren gücü bununla çarpılır. */
    public double getFrenKatsayisi() { return frenKatsayisi; }
}
