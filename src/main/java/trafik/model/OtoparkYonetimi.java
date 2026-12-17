package trafik.model;

import java.util.List;

/**
 * Park etmek isteyen araca hangi otoparka gideceğini söyler.
 * Bataryası azalan elektrikli araç için önce şarj yeri olan otoparklara bakar.
 * Klasik mod: doluluğa bakmadan en yakın otopark (araç dolu otoparka gidip dönebilir).
 * Akıllı mod: araca uygun boş yeri olan en yakın otopark (engelli yeri yalnızca engelli aracına uygundur); araca orada bir yer rezerve edilir.
 */
public class OtoparkYonetimi {
    private final Harita harita;
    private boolean akilli = true;

    public OtoparkYonetimi(Harita harita) {
        this.harita = harita;
    }

    /** Araç için otopark seçer (akıllı modda yer de ayırır). Uygun otopark yoksa null. */
    public Otopark otoparkSec(Arac a) {
        return otoparkSec(a, Double.MAX_VALUE);
    }

    /** Yalnızca yol boyunca enFazlaMesafe içindeki otoparklara bakar. */
    public Otopark otoparkSec(Arac a, double enFazlaMesafe) {
        Otopark secilen = null;
        if (a.sarjIstiyorMu()) {
            secilen = enYakin(a, enFazlaMesafe, true);
        }
        if (secilen == null) {                      // şarj gerekmiyor ya da uygun şarj yeri yok
            secilen = enYakin(a, enFazlaMesafe, false);
        }
        if (secilen != null && akilli) {
            secilen.rezerveEt(a);
        }
        return secilen;
    }

    /** Gidilebilecek en yakın otopark; sarjGerek ise yalnızca şarj yeri olanlar. Yoksa null. */
    private Otopark enYakin(Arac a, double enFazlaMesafe, boolean sarjGerek) {
        Otopark enIyi = null;
        double enKisa = Double.MAX_VALUE;
        for (Otopark o : harita.getOtoparklar()) {
            if (o.isKapali() || a.getDenenenOtoparklar().contains(o)) {
                continue;
            }
            if (akilli && !o.uygunYerVarMi(a)) {
                continue;
            }
            if (sarjGerek && !o.sarjYeriVarMi(akilli)) {
                continue;
            }
            double mesafe = mesafe(a, o);
            if (mesafe >= 0 && mesafe < enKisa && mesafe <= enFazlaMesafe) {
                enKisa = mesafe;
                enIyi = o;
            }
        }
        return enIyi;
    }

    /** Aracın otoparka yol boyunca uzaklığı; ulaşılamıyorsa -1. */
    private double mesafe(Arac a, Otopark o) {
        if (a.onunde(o)) {
            return Math.max(0, o.getSeritKonumu() - a.getKonum());
        }
        List<Serit> rota = harita.rotaBul(a.getSerit(), o, a);
        if (rota == null) {
            return -1;
        }
        return harita.rotaUzunlugu(rota);
    }

    public boolean isAkilli() { return akilli; }
    public void setAkilli(boolean akilli) { this.akilli = akilli; }
}
