package trafik.model;

/**
 * Otoparktaki tek bir yer. Ya boştur (araç null), ya rezervedir (aracı henüz yolda), ya da doludur.
 * İçindeki aracı yalnızca Otopark değiştirir.
 */
public class ParkYeri {
    private final YerTipi tip;
    private Arac arac;
    private double ayrilanUcret;      // yer ayrılırken söylenen ücret; yolda doluluk artsa da değişmez

    ParkYeri(YerTipi tip) {
        this.tip = tip;
    }

    /** Boş mu ve bu araç buraya park edebilir mi? */
    boolean uygunMu(Arac a) {
        if (arac != null) {
            return false;
        }
        return switch (tip) {
            case NORMAL -> true;
            case ENGELLI -> a.isEngelli();
            case SARJ -> a.sarjIstiyorMu();
        };
    }

    /** Sahibi henüz yolda mı? */
    public boolean rezerveMi() {
        return arac != null && arac.getDurum() == AracDurumu.YOLDA;
    }

    void setArac(Arac a) { arac = a; }
    void setAyrilanUcret(double u) { ayrilanUcret = u; }
    double getAyrilanUcret() { return ayrilanUcret; }
    public Arac getArac() { return arac; }
    public YerTipi getTip() { return tip; }
}
