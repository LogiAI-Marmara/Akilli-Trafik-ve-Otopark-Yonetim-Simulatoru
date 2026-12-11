package trafik.model;

import java.util.List;

/**
 * Akıllı ışık: kavşağa gelen şeritlerdeki bekleyen araçları sayar.
 * Yeşili en çok aracın beklediği yöne verir; kimse beklemiyorsa yeşili boşuna değiştirmez.
 */
public class AkilliKontrol implements IsikKontrolcusu {
    /** Yeşil en az bu kadar saniye yanar, araç gelmese de. */
    public static final double EN_AZ_YESIL = 3;
    /** Yeşil en fazla bu kadar saniye yanar, araç gelmeye devam etse de. */
    public static final double EN_FAZLA_YESIL = 15;
    /** Durma çizgisine bu kadar yakın araç varsa yeşil uzatılır. */
    public static final double YAKLASMA_MESAFESI = 80;

    @Override
    public boolean yesilBitsinMi(Kavsak kavsak, double yesilSuresi) {
        if (yesilSuresi < EN_AZ_YESIL) {
            return false;
        }
        if (enCokBekleyenSerit(kavsak) < 0) {
            return false;                     // başka yönde bekleyen yok: yeşil devam
        }
        if (yesilSuresi >= EN_FAZLA_YESIL) {
            return true;                      // diğerleri çok beklemesin
        }
        // yeşil yöne yaklaşan araç kalmadıysa erken bitir
        return !kavsak.getYesilSerit().kavsagaYaklasanVar(YAKLASMA_MESAFESI);
    }

    @Override
    public int sonrakiYesil(Kavsak kavsak) {
        int secilen = enCokBekleyenSerit(kavsak);
        if (secilen < 0) {
            secilen = (kavsak.getYesilIndeks() + 1) % kavsak.getGelenSeritler().size();
        }
        return secilen;
    }

    /**
     * Yeşil olmayan şeritler içinde en çok bekleyen aracı olanın sırası; kimse beklemiyorsa -1.
     * Eşitlikte, yeşilden sonra sırada ilk gelen seçilir.
     */
    private int enCokBekleyenSerit(Kavsak kavsak) {
        List<Serit> seritler = kavsak.getGelenSeritler();
        int n = seritler.size();
        int enIyi = -1;
        int enCok = 0;
        for (int adim = 1; adim < n; adim++) {
            int i = (kavsak.getYesilIndeks() + adim) % n;
            int bekleyen = seritler.get(i).bekleyenAracSayisi();
            if (bekleyen > enCok) {
                enCok = bekleyen;
                enIyi = i;
            }
        }
        return enIyi;
    }

    @Override
    public String getAd() {
        return "Akıllı";
    }
}
