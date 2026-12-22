package trafik.model;

import java.util.Random;

/** Normal araç: şehirden geçer ya da otoparka gider. Rengi ve hızı rastgele seçilir. */
public class Otomobil extends Arac {
    /** Otomobil renkleri: beyaz (en sık), siyah, griler, koyu kırmızı, lacivert. */
    private static final String[] RENKLER = {
        "#f2f2ef", "#f2f2ef", "#1b1d21", "#9aa0a6", "#c9cdd1", "#5a6068", "#7c1a1f", "#1d2f55"
    };

    /** Otomobilin boyu. */
    public static final double UZUNLUK = 18;
    /** Her otomobilin en yüksek hızı bu aralıktan rastgele seçilir (birim/sn). */
    public static final int EN_AZ_HIZ = 55;
    public static final int EN_FAZLA_HIZ = 75;

    /** Her sürücünün park için günlük parası (₺); gece yarısı yeniden bu kadar olur. */
    public static final double GUNLUK_BAKIYE = 100;
    /** Şehre giren sürücünün o günden kalan parası en az bu kadardır (₺). */
    public static final int EN_AZ_BAKIYE = 10;

    private final double maxHiz;
    private double bakiye = GUNLUK_BAKIYE;

    public Otomobil(int id, String renk, double maxHiz) {
        super(id, renk, UZUNLUK);
        this.maxHiz = maxHiz;
    }

    /** Rengi listeden, hızı EN_AZ_HIZ ile EN_FAZLA_HIZ arasından rastgele seçer. */
    public Otomobil(int id, Random rastgele) {
        this(id, RENKLER[rastgele.nextInt(RENKLER.length)], EN_AZ_HIZ + rastgele.nextInt(EN_FAZLA_HIZ - EN_AZ_HIZ + 1));
        bakiye = EN_AZ_BAKIYE + rastgele.nextInt((int) GUNLUK_BAKIYE - EN_AZ_BAKIYE + 1);   // günün bir kısmını harcamış
    }

    @Override
    public boolean odeyebilirMi(double ucret) {
        return bakiye >= ucret;
    }

    @Override
    void ode(double ucret) {
        bakiye -= ucret;
    }

    @Override
    void bakiyeYenile() {
        bakiye = GUNLUK_BAKIYE;
    }

    public double getBakiye() { return bakiye; }
    public void setBakiye(double b) { bakiye = b; }

    @Override
    public double getMaxHiz() {
        return maxHiz;
    }

    @Override
    public String getTurAdi() {
        return "Otomobil";
    }
}
