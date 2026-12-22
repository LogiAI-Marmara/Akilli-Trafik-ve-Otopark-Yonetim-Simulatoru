package trafik.model;

import java.util.List;

/**
 * Park etmek isteyen araca hangi otoparka gideceğini söyler.
 * Bataryası azalan elektrikli araç için önce şarj yeri olan otoparklara bakar.
 * Parası yeten otoparklar arasından puanı en düşük olan seçilir: puan = yol + ücret * YOL_BIRIMI_PER_LIRA.
 * Klasik mod: doluluğa bakılmaz (araç dolu otoparka gidip dönebilir).
 * Akıllı mod: yalnızca araca uygun boş yeri olanlar (engelli yeri yalnızca engelli aracına uygundur); araca orada bir yer rezerve edilir.
 */
public class OtoparkYonetimi {
    /** 1 ₺ ucuza park etmek için bu kadar birim fazla yol göze alınır (20 ₺ fark yaklaşık bir buçuk blok). */
    public static final double YOL_BIRIMI_PER_LIRA = 15;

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
            secilen = enUygun(a, enFazlaMesafe, true);
        }
        if (secilen == null) {                      // şarj gerekmiyor ya da uygun şarj yeri yok
            secilen = enUygun(a, enFazlaMesafe, false);
        }
        if (secilen != null && akilli) {
            secilen.rezerveEt(a);
        }
        return secilen;
    }

    /** Gidilebilen ve parası yeten otoparklardan puanı en düşük olan; sarjGerek ise yalnızca şarj yeri olanlar. Yoksa null. */
    private Otopark enUygun(Arac a, double enFazlaMesafe, boolean sarjGerek) {
        Otopark enIyi = null;
        double enDusuk = Double.MAX_VALUE;
        for (Otopark o : harita.getOtoparklar()) {
            // klasik modda sürücü doluluğu bilmez: tabeladaki taban ücrete bakar, gerçek ücreti girişte öğrenir
            double ucret = akilli ? o.ucretFor(a) : o.getTabanUcret();
            if (o.isKapali() || a.getDenenenOtoparklar().contains(o) || !a.odeyebilirMi(ucret)) {
                continue;
            }
            if (akilli && !o.uygunYerVarMi(a)) {
                continue;
            }
            if (sarjGerek && !o.sarjYeriVarMi(akilli)) {
                continue;
            }
            double mesafe = mesafe(a, o);
            double puan = mesafe + ucret * YOL_BIRIMI_PER_LIRA;
            if (mesafe >= 0 && puan < enDusuk && mesafe <= enFazlaMesafe) {
                enDusuk = puan;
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
