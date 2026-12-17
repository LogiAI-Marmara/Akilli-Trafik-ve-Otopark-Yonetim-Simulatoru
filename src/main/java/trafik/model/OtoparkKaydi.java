package trafik.model;

/** Otopark defterinin bir satırı: hangi araç ne zaman girdi, ne zaman çıktı, ne kadar ödedi. */
public class OtoparkKaydi {
    private final String arac;
    private final double giris;      // simülasyon süresi (sn)
    private final double ucret;
    private double cikis;
    private boolean iceride = true;

    /** Araç şimdi girdi, henüz çıkmadı. */
    public OtoparkKaydi(String arac, double giris, double ucret) {
        this.arac = arac;
        this.giris = giris;
        this.ucret = ucret;
    }

    void cikti(double zaman) {
        cikis = zaman;
        iceride = false;
    }

    public String getArac() { return arac; }
    public double getGiris() { return giris; }
    public double getUcret() { return ucret; }
    /** Araç hâlâ içeride mi? İçerideyse çıkış zamanı yoktur. */
    public boolean isIceride() { return iceride; }
    public double getCikis() { return cikis; }
}
