package trafik.model;

import java.util.Random;

/** Normal araç: şehirden geçer ya da otoparka gider. Rengi ve hızı rastgele seçilir. */
public class Otomobil extends Arac {
    /** Otomobillere rastgele verilen renkler. */
    private static final String[] RENKLER = {
        "#e05a47", "#4f8fd6", "#e8b34a", "#5fb08a", "#c8ccd2", "#8f6ad1", "#d9745f", "#3fa7a6", "#f0e4c8"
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
