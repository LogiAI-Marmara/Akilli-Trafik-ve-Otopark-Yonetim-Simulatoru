package trafik.model;

import java.util.Random;

/** Normal araç: şehirden geçer ya da otoparka gider. Rengi ve hızı rastgele seçilir. */
public class Otomobil extends Arac {
    private static final String[] RENKLER = {
        "#e05a47", "#4f8fd6", "#e8b34a", "#5fb08a", "#c8ccd2", "#8f6ad1", "#d9745f", "#3fa7a6", "#f0e4c8"
    };

    private final double maxHiz;

    public Otomobil(int id, String renk, double maxHiz) {
        super(id, renk, 18);
        this.maxHiz = maxHiz;
    }

    /** Rengi listeden, hızı 55-75 arasından rastgele seçer. */
    public Otomobil(int id, Random rastgele) {
        this(id, RENKLER[rastgele.nextInt(RENKLER.length)], 55 + rastgele.nextInt(21));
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
