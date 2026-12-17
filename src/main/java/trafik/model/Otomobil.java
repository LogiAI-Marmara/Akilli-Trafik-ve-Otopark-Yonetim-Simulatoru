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

    private final double maxHiz;

    public Otomobil(int id, String renk, double maxHiz) {
        super(id, renk, UZUNLUK);
        this.maxHiz = maxHiz;
    }

    /** Rengi listeden, hızı EN_AZ_HIZ ile EN_FAZLA_HIZ arasından rastgele seçer. */
    public Otomobil(int id, Random rastgele) {
        this(id, RENKLER[rastgele.nextInt(RENKLER.length)], EN_AZ_HIZ + rastgele.nextInt(EN_FAZLA_HIZ - EN_AZ_HIZ + 1));
    }

    @Override
    public double getMaxHiz() {
        return maxHiz;
    }

    @Override
    public String getTurAdi() {
        return "Otomobil";
    }
}
