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
    }

    /** Ziyareti ilerletir. İnsanlar, aracın park süresi dolduğunda araçta olacak kadar önce binadan çıkar. */
    void ilerlet(double dt) {
        if (asama == ZiyaretAsamasi.BINADA) {
            if (arac.getParkKalanSure() <= yurumeMesafesi() / YURUME_HIZI) {
                bina.ciktilar(insanlar);
                yurunen = 0;
                asama = ZiyaretAsamasi.ARACA_DONUYOR;
            }
            return;
        }
        yurunen += YURUME_HIZI * dt;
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

    /** En arkadaki insan da varana kadar öndekinin yürümesi gereken mesafe. */
    private double yurumeMesafesi() {
        return yolUzunlugu + (insanlar.size() - 1) * YURUME_ARALIGI;
    }

    /** i. insanın haritadaki yeri; yürümüyorsa (araçta ya da binada) null. */
    public Nokta yuruyenKonumu(int i) {
        double mesafe = yurunen - i * YURUME_ARALIGI;
        if (asama == ZiyaretAsamasi.BINADA || asama == ZiyaretAsamasi.BITTI || mesafe <= 0 || mesafe >= yolUzunlugu) {
            return null;
        }
        if (asama == ZiyaretAsamasi.ARACA_DONUYOR) {
            mesafe = yolUzunlugu - mesafe;
        }
        return Nokta.yolUzerinde(yol, mesafe);
    }

    public ZiyaretAsamasi getAsama() { return asama; }
    public Bina getBina() { return bina; }
    public List<Insan> getInsanlar() { return insanlar; }
}
