package trafik.model;

/** Harcama günlüğünün bir satırı: hangi araç, nerede, ne zaman, kaç kWh aldı ve ne ödedi. */
public class SarjKaydi {
    /** Bir kWh enerjinin ücreti (₺). */
    public static final double BIRIM_UCRET = 9;

    private final String arac;
    private final String otopark;
    private final double zaman;     // simülasyon süresi (sn)
    private final double enerji;    // kWh

    public SarjKaydi(String arac, String otopark, double zaman, double enerji) {
        this.arac = arac;
        this.otopark = otopark;
        this.zaman = zaman;
        this.enerji = enerji;
    }

    public String getArac() { return arac; }
    public String getOtopark() { return otopark; }
    public double getZaman() { return zaman; }
    public double getEnerji() { return enerji; }
    public double getTutar() { return enerji * BIRIM_UCRET; }
}
