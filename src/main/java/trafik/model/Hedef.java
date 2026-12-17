package trafik.model;

/**
 * Aracın gidebileceği bir yer: bir şeridin üzerindeki bir nokta.
 * Kapı da otopark da böyle bir yerdir; rota bulma ve araç, hangisine gidildiğini bilmeden çalışır.
 */
public interface Hedef {
    /** Ekranda gösterilecek ad. */
    String getAd();

    /** Hedefe ulaştıran şerit. */
    Serit getSerit();

    /** Hedefin o şerit üzerindeki yeri (şeridin başından mesafe). */
    double getSeritKonumu();

    /** Araç buraya varınca durur mu? Kapıda durmaz, geçip şehirden çıkar. */
    boolean durulurMu();
}
