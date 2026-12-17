package trafik.model;

import java.util.Random;

/** Elektrikli otomobil: gittikçe bataryası azalır; azalınca şarj yeri olan otopark arar ve park ederken şarj olur. */
public class ElektrikliOtomobil extends Otomobil {
    /** Batarya kapasitesi (kWh). */
    public static final double KAPASITE = 50;
    /** Gidilen her birim yolda harcanan enerji (kWh). */
    public static final double TUKETIM = 0.002;
    /** Şarj yerinde bir saniyede alınan enerji (kWh). */
    public static final double SARJ_HIZI = 0.8;
    /** Batarya doluluğu bunun altına inince araç şarj olmak ister. */
    public static final double SARJ_ESIGI = 0.4;
    /** Şehre giren aracın batarya doluluğu bu aralıktan rastgele seçilir. */
    public static final double ILK_DOLULUK_EN_AZ = 0.15;
    public static final double ILK_DOLULUK_EN_FAZLA = 0.95;

    private double batarya;         // kWh
    private double alinanEnerji;    // bu parkta şarjla alınan (kWh)

    public ElektrikliOtomobil(int id, Random rastgele) {
        this(id, rastgele, KAPASITE * (ILK_DOLULUK_EN_AZ
                + rastgele.nextDouble() * (ILK_DOLULUK_EN_FAZLA - ILK_DOLULUK_EN_AZ)), 0);
    }

    /** Bataryası belli araç (kayıttan yüklerken). */
    public ElektrikliOtomobil(int id, Random rastgele, double batarya, double alinanEnerji) {
        super(id, rastgele);
        this.batarya = batarya;
        this.alinanEnerji = alinanEnerji;
    }

    /** Normal araç gibi ilerler, gittiği yol kadar enerji harcar. */
    @Override
    public void ilerle(double dt, double bosluk) {
        super.ilerle(dt, bosluk);
        batarya = Math.max(0, batarya - getHiz() * dt * TUKETIM);
    }

    @Override
    public boolean sarjIstiyorMu() {
        return doluluk() < SARJ_ESIGI;
    }

    /** Şarj yerinde dt saniye bekler; batarya dolunca enerji almaz. */
    void sarjOl(double dt) {
        double enerji = Math.min(SARJ_HIZI * dt, KAPASITE - batarya);
        batarya += enerji;
        alinanEnerji += enerji;
    }

    /** Harcama günlüğe yazıldı; sonraki park için sayaç sıfırlanır. */
    void sarjBitti() {
        alinanEnerji = 0;
    }

    public double doluluk() { return batarya / KAPASITE; }
    public double getBatarya() { return batarya; }
    public double getAlinanEnerji() { return alinanEnerji; }

    @Override
    public String getTurAdi() {
        return "Elektrikli";
    }
}
