package trafik.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Park eden araçtan inen insanların bina ziyareti: araçtan iner, binaya yürür, içeride kalır, dönüp aynı araca biner.
 * İnsanlar hep aynı nesnelerdir; yalnızca aracın listesinden binanın listesine, oradan yine araca geçerler.
 */
public class Ziyaret {
    /** Yürüme hızı (birim/sn). */
    public static final double YURUME_HIZI = 10;
    /** Arka arkaya yürüyen iki insanın arası. */
    private static final double YURUME_ARALIGI = 6;

    private final Arac arac;
    private final Bina bina;
    private final List<Insan> insanlar;
    private final List<Nokta> yol;       // park yerinden bina kapısına yürüme yolunun köşeleri
    private final double yolUzunlugu;
    private ZiyaretAsamasi asama = ZiyaretAsamasi.BINAYA_GIDIYOR;
    private double yurunen = 0;          // en öndeki insanın bu gidişte (ya da dönüşte) yürüdüğü mesafe

    /** Aracın içindeki herkes iner ve otoparkın yanındaki binaya yürümeye başlar. */
    Ziyaret(Arac arac, Otopark otopark) {
        this.arac = arac;
        this.bina = otopark.getBina();
        this.insanlar = new ArrayList<>(arac.getInsanlar());
        arac.getInsanlar().clear();
        this.yol = new ArrayList<>(otopark.yurumeYolu(otopark.yerIndeksi(arac)));
        yol.add(bina.getKapi());
        this.yolUzunlugu = Nokta.yolUzunlugu(yol);
        for (Insan i : insanlar) {
            i.setEylem(bina.getTur().getZiyaret());
        }
        yerlestir();
    }

    /** Ziyareti ilerletir. İnsanlar, aracın park süresi dolduğunda araçta olacak kadar önce binadan çıkar. */
    void ilerlet(double dt) {
        if (asama == ZiyaretAsamasi.BINADA) {
            if (arac.getParkKalanSure() <= yurumeMesafesi() / YURUME_HIZI) {
                bina.ciktilar(insanlar);
                for (Insan i : insanlar) {
                    i.setEylem(Eylem.EVE_DONUYOR);
                }
                yurunen = 0;
                asama = ZiyaretAsamasi.ARACA_DONUYOR;
            }
            return;
        }
        yurunen += YURUME_HIZI * dt;
        yerlestir();
        if (yurunen < yurumeMesafesi()) {
            return;
        }
        if (asama == ZiyaretAsamasi.BINAYA_GIDIYOR) {
            bina.girdiler(insanlar);
            asama = ZiyaretAsamasi.BINADA;
        } else if (asama == ZiyaretAsamasi.ARACA_DONUYOR) {
            for (Insan i : insanlar) {
                arac.bindir(i);
            }
            asama = ZiyaretAsamasi.BITTI;
        }
    }

    /** Herkesi yürüme yolunda sırasına göre yerine koyar; henüz yola çıkmayan ya da varan görünmez. */
    private void yerlestir() {
        for (int i = 0; i < insanlar.size(); i++) {
            double mesafe = yurunen - i * YURUME_ARALIGI;
            boolean yolda = mesafe > 0 && mesafe < yolUzunlugu;
            if (asama == ZiyaretAsamasi.ARACA_DONUYOR) {
                mesafe = yolUzunlugu - mesafe;
            }
            insanlar.get(i).setKonum(yolda ? Nokta.yolUzerinde(yol, mesafe) : null);
        }
    }

    /** En arkadaki insan da varana kadar öndekinin yürümesi gereken mesafe. */
    private double yurumeMesafesi() {
        return yolUzunlugu + (insanlar.size() - 1) * YURUME_ARALIGI;
    }

    public ZiyaretAsamasi getAsama() { return asama; }
    public Bina getBina() { return bina; }
    public List<Insan> getInsanlar() { return insanlar; }
}
