package trafik.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Acil araca yol verme kuralları: kim kenara çekilir, acil araç ne zaman yolun ortasından gider.
 * Araçların yerine bakar, hiçbir şeyi değiştirmez; sonucu Simulasyon uygular.
 */
class YolVerme {
    /** Acil araç bu kadar yaklaşınca otomobil kenara çekilir (aynı şeritte arkadan ya da karşıdan gelirken). */
    static final double KENARA_CEKILME_MESAFESI = 120;

    /** Kavşaktan çıkan araç, arka tamponu kavşağı bu kadar geçmeden kenarda durmaz: acil araç arkasından dönerken ona değerdi. */
    static final double KAVSAKTAN_CIKMA_PAYI = 12;

    private final List<Arac> araclar;
    private final List<Arac> acilAraclar = new ArrayList<>();   // yalnızca görevdekiler: her araç bütün şehri taramasın
    private final List<Serit> isaretliler = new ArrayList<>();  // acil araçların yolu olarak işaretlenmiş şeritler

    /** araclar: şehirdeki araçların (Simulasyon'un tuttuğu) listesi. */
    YolVerme(List<Arac> araclar) {
        this.araclar = araclar;
    }

    /** Araçlar ilerlemeden önce her adımda çağrılır: görevdeki acil araçları bulur. */
    void acilleriBul() {
        acilAraclar.clear();
        for (Arac a : araclar) {
            if (goreveGidiyor(a)) {
                acilAraclar.add(a);
            }
        }
        yollariniIsaretle();
    }

    /** Acil araçların bulunduğu ve geçeceği şeritler işaretlenir; öbür acil araçlar rotalarını bunların karşısından geçirmez. */
    private void yollariniIsaretle() {
        for (Serit s : isaretliler) {
            s.setAcilYolu(false);
        }
        isaretliler.clear();
        for (Arac a : acilAraclar) {
            isaretliler.add(a.getSerit());
            isaretliler.addAll(a.getRota());
        }
        for (Serit s : isaretliler) {
            s.setAcilYolu(true);
        }
    }

    /**
     * Aracın şerit ortasından ne kadar yana kayması gerektiği: kenara çekilecekse KENARA_CEKILME_PAYI,
     * ortadan gidecek acil araçsa ORTAYA_KAYMA, değilse 0.
     */
    double yanHedefi(Arac a) {
        if (a.oncelikliMi()) {
            if (karsidanDahaOncelikliGeliyor(a) && !yanindaAracVar(a)) {
                return Arac.KENARA_CEKILME_PAYI;
            }
            return yolVerenVar(a) ? Arac.ORTAYA_KAYMA : 0;
        }
        boolean cekilir = arkadanGeliyor(a) || karsidanGeliyor(a.getSerit(), a.getKonum(), a.getUzunluk());
        return cekilir ? Arac.KENARA_CEKILME_PAYI : 0;
    }

    /**
     * Araca arkadan acil araç geliyor mu? Öyleyse kenara çekilir. Kavşağın içindeki araç çekilmez: önce kavşaktan çıkar.
     * Acil araç arkasındakine yol vermez, zaten önünden gidiyordur.
     */
    private boolean arkadanGeliyor(Arac a) {
        return !a.oncelikliMi() && a.getKonum() >= 0 && arkadanGeliyor(a.getSerit(), a.getKonum());
    }

    /** Araç, arkasındaki acil araç geçene kadar yerinde durmalı mı? Kavşağı yeterince geçmemişse kenardan ilerler. */
    boolean durmali(Arac a) {
        return a.getKonum() >= a.getUzunluk() + KAVSAKTAN_CIKMA_PAYI && arkadanGeliyor(a);
    }

    /**
     * Ön tamponu s şeridinde konum'da olacak araç orada acil araca yol vermek zorunda mı? Öyleyse otoparktan ya da
     * kapıdan yola çıkmaz: acil araç yaklaşırken yola çıkılmaz.
     */
    boolean yolVermesiGerekir(Serit s, double konum, double uzunluk) {
        return arkadanGeliyor(s, konum) || karsidanGeliyor(s, konum, uzunluk);
    }

    /**
     * s şeridinde, ön tamponu konum'da olan araca arkadan acil araç geliyor mu? KENARA_CEKILME_MESAFESI içindeyse
     * ve arka tamponu henüz aracın önünü geçmediyse evet.
     */
    private boolean arkadanGeliyor(Serit s, double konum) {
        for (Arac acil : acilAraclar) {
            if (!goreveGidiyor(acil) || acil.isKenarda()) {
                continue;                 // kendisi de kenara çekilmiş acil araç geçmeye çalışmıyordur; önü açılsın
            }
            double acilinOnu = seritteKonum(acil, s);
            if (!Double.isNaN(acilinOnu) && acilinOnu - acil.getUzunluk() < konum
                    && konum - acilinOnu <= KENARA_CEKILME_MESAFESI) {
                return true;
            }
        }
        return false;
    }

    /** s şeridinde, ön tamponu konum'da olan araca karşı şeritten acil araç geliyor mu? Öyleyse kenara kayar ama durmaz. */
    private boolean karsidanGeliyor(Serit s, double konum, double uzunluk) {
        for (Arac acil : acilAraclar) {
            if (goreveGidiyor(acil) && karsidanGeliyor(acil, s, konum, uzunluk, KENARA_CEKILME_MESAFESI)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Karşılaşan iki acil araç aynı anda ortadan geçemez: önce yola çıkan (numarası küçük) ortadan geçer,
     * öteki onu yolun öbür ucundan itibaren görüp kenara kayar.
     */
    private boolean karsidanDahaOncelikliGeliyor(Arac a) {
        for (Arac acil : acilAraclar) {
            if (goreveGidiyor(acil) && acil.getId() < a.getId()
                    && karsidanGeliyor(acil, a.getSerit(), a.getKonum(), a.getUzunluk(), Double.MAX_VALUE)) {
                return true;
            }
        }
        return false;
    }

    /** Acil aracın hemen sağında kenara çekilmiş araç var mı? Varken sağa kayarsa ona çarpar. */
    private boolean yanindaAracVar(Arac acil) {
        for (Arac a : araclar) {
            if (a == acil || a.getDurum() != AracDurumu.YOLDA) {
                continue;
            }
            double acilinOnu = seritteKonum(acil, a.getSerit());
            if (!Double.isNaN(acilinOnu) && acilinOnu + Serit.GUVENLI_MESAFE > a.getKonum() - a.getUzunluk()
                    && acilinOnu - acil.getUzunluk() - Serit.GUVENLI_MESAFE < a.getKonum()) {
                return true;
            }
        }
        return false;
    }

    /**
     * acil, s'nin karşı şeridinden (aynı yolun öbür yönünden) geliyor, mesafe kadar yaklaşmış ve henüz araçla yan yana
     * geçmemiş mi? Acilin ön ve arka tamponu s'nin konumuna çevrilir (iki şerit aynı uzunlukta, yönleri ters).
     */
    private static boolean karsidanGeliyor(Arac acil, Serit s, double konum, double uzunluk, double mesafe) {
        double acilinOnu = seritteKonum(acil, s.karsiSerit());
        if (Double.isNaN(acilinOnu)) {
            return false;
        }
        double onTampon = s.getUzunluk() - acilinOnu;
        double arkaTampon = onTampon + acil.getUzunluk();
        return arkaTampon > konum - uzunluk && onTampon - konum <= mesafe;
    }

    /**
     * Acil aracın bulunduğu yolda kenara çekilmiş (ya da çekilen) araç var mı? Varsa acil araç ortadan gider,
     * kalmayınca kendi şeridine döner.
     */
    private boolean yolVerenVar(Arac acil) {
        for (Arac a : araclar) {
            if (a != acil && a.isKenarda() && a.getDurum() == AracDurumu.YOLDA
                    && (!Double.isNaN(seritteKonum(acil, a.getSerit()))
                        || !Double.isNaN(seritteKonum(acil, a.getSerit().karsiSerit())))) {
                return true;
            }
        }
        return false;
    }

    private static boolean goreveGidiyor(Arac a) {
        return a.oncelikliMi() && a.getDurum() == AracDurumu.YOLDA;
    }

    /**
     * Aracın ön tamponunun s şeridine göre konumu; araç s'de yoksa NaN. Kavşağa giren araç, arka tamponu
     * s'den çıkana kadar s'de de vardır: o zaman konumu s'nin sonundan ileri doğru ölçülür.
     */
    private static double seritteKonum(Arac a, Serit s) {
        if (a.getSerit() == s) {
            return a.getKonum();
        }
        double egrideOnu = a.getKonum() + a.getGecisUzunlugu();    // kavşak girişinden (s'nin sonundan) itibaren
        if (a.getGecisEskiSerit() == s && egrideOnu - a.getUzunluk() < 0) {
            return s.getUzunluk() + egrideOnu;
        }
        return Double.NaN;
    }
}
