package trafik.model;

/**
 * Bir kavşağın ışıklarını yöneten karar verici.
 * Kavşak, hangi kontrolcünün (sabit ya da akıllı) takılı olduğunu bilmeden bu iki metodu çağırır.
 */
public interface IsikKontrolcusu {

    /** Şu anki yeşil, yesilSuresi saniyedir yanıyor. Sarıya geçilsin mi? */
    boolean yesilBitsinMi(Kavsak kavsak, double yesilSuresi);

    /** Sarı bitti: hangi gelen şeridin (indeks) yeşil yanacağı. */
    int sonrakiYesil(Kavsak kavsak);

    /** Ekranda gösterilecek ad. */
    String getAd();
}
