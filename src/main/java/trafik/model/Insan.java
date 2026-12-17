package trafik.model;

import java.util.Random;

/** Şehirdeki bir insan: adı ve kıyafetinin rengi. */
public class Insan {
    private static final String[] ADLAR = {
        "Ayşe", "Mehmet", "Zeynep", "Ali", "Elif", "Mustafa", "Fatma", "Emre", "Merve", "Burak", "Selin", "Hasan"
    };
    private static final String[] RENKLER = {"#e8b34a", "#4f8fd6", "#e05a47", "#5fb08a", "#c8ccd2", "#d98ac0"};

    private final String ad;
    private final String renk;

    /** Adı ve rengi listelerden rastgele seçer. */
    public Insan(Random rastgele) {
        this.ad = ADLAR[rastgele.nextInt(ADLAR.length)];
        this.renk = RENKLER[rastgele.nextInt(RENKLER.length)];
    }

    public String getAd() { return ad; }
    public String getRenk() { return renk; }
}
