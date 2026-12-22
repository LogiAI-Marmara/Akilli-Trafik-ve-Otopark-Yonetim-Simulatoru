package trafik.model;

import java.util.List;

/**
 * Bir şeritteki kaza. Şerit kapanır; ekip (polis, yaralı varsa ambulans, araç yanıyorsa itfaiye) kazalı aracın arkasına varınca
 * müdahale başlar, süre dolunca çekici çağrılır; o aracı alınca şerit açılır. Ekip ve çekici için bir hedeftir: rotalarını ona göre bulurlar.
 */
public class Kaza implements Hedef {
    /** Ekibin hepsi vardıktan sonra müdahale bu kadar sürer (sn). */
    public static final double MUDAHALE_SURESI = 12;

    private final Arac arac;
    private final Serit serit;
    private final List<AcilArac> ekip;
    private double kalanSure = MUDAHALE_SURESI;
    private Cekici cekici;            // müdahale bitince çağrılır, o zamana kadar null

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
        return mudahaleBittiMi();
    }

    public boolean mudahaleBittiMi() {
        return kalanSure <= 0;
    }

    @Override
    public String getAd() { return "Kaza yeri " + serit; }
    @Override
    public Serit getSerit() { return serit; }
    /** Ekip ve çekici kazalı aracın arkasında, güvenli mesafede durur. */
    @Override
    public double getSeritKonumu() { return arac.getKonum() - arac.getUzunluk() - Serit.GUVENLI_MESAFE; }
    @Override
    public boolean durulurMu() { return true; }

    /** Ekibin duracağı yer. */
    public Nokta getYer() { return serit.konumHesapla(getSeritKonumu()); }
    void setCekici(Cekici c) { cekici = c; }
    public Cekici getCekici() { return cekici; }
    public Arac getArac() { return arac; }
    public List<AcilArac> getEkip() { return ekip; }
    public double getKalanSure() { return kalanSure; }
}
