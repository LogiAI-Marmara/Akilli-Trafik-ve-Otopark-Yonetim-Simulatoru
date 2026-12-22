package trafik.model;

import java.util.List;

/**
 * Bir şeritteki kaza. Şerit kapanır; ekip (polis ve ambulans, araç yanıyorsa itfaiye de) kazalı aracın arkasına varınca müdahale başlar,
 * süre dolunca araç kaldırılır ve şerit açılır. Ekip için bir hedeftir: rotasını ona göre bulur.
 */
public class Kaza implements Hedef {
    /** Ekibin hepsi vardıktan sonra müdahale bu kadar sürer (sn). */
    public static final double MUDAHALE_SURESI = 12;

    private final Arac arac;
    private final Serit serit;
    private final List<AcilArac> ekip;
    private double kalanSure = MUDAHALE_SURESI;

    Kaza(Arac arac, List<AcilArac> ekip) {
        this.arac = arac;
        this.serit = arac.getSerit();
        this.ekip = ekip;
    }

    /** Ekibin hepsi geldi mi (aynı şeritte, kazanın arkasındaki kuyrukta duruyor mu)? */
    public boolean ekipVardiMi() {
        double kuyruk = kuyrukBoyu();
        for (AcilArac a : ekip) {
            if (a.getSerit() != serit || a.getHiz() >= Arac.BEKLEME_HIZI
                    || getSeritKonumu() - a.getKonum() > kuyruk) {
                return false;
            }
        }
        return true;
    }

    /** Ekip arka arkaya durunca kapladığı yer: sıra nasıl olursa olsun en arkadaki de bunun içinde durur. */
    private double kuyrukBoyu() {
        double boy = 0;
        for (AcilArac a : ekip) {
            boy += a.getUzunluk() + Serit.GUVENLI_MESAFE;
        }
        return boy;
    }

    /** Ekip vardıysa müdahaleyi dt saniye ilerletir; bittiyse true. */
    boolean mudahaleyiIlerlet(double dt) {
        if (ekipVardiMi()) {
            kalanSure -= dt;
        }
        return kalanSure <= 0;
    }

    @Override
    public String getAd() { return "Kaza yeri " + serit; }
    @Override
    public Serit getSerit() { return serit; }
    /** Ekip kazalı aracın arkasında, güvenli mesafede durur. */
    @Override
    public double getSeritKonumu() { return arac.getKonum() - arac.getUzunluk() - Serit.GUVENLI_MESAFE; }
    @Override
    public boolean durulurMu() { return true; }

    /** Ekibin duracağı yer. */
    public Nokta getYer() { return serit.konumHesapla(getSeritKonumu()); }
    public Arac getArac() { return arac; }
    public List<AcilArac> getEkip() { return ekip; }
    public double getKalanSure() { return kalanSure; }
}
