package trafik.model;

/** Otoparkın haritada kısa süre gösterdiği haber: "Otomobil #5 girdi", "Dolu" gibi. */
public class Bildirim {
    private final String mesaj;
    private final boolean uyari;
    private final double zaman;

    /** uyari: araç geri çevrildiyse true (kırmızı gösterilir). zaman: simülasyon süresi. */
    public Bildirim(String mesaj, boolean uyari, double zaman) {
        this.mesaj = mesaj;
        this.uyari = uyari;
        this.zaman = zaman;
    }

    public String getMesaj() { return mesaj; }
    public boolean isUyari() { return uyari; }
    public double getZaman() { return zaman; }
}
