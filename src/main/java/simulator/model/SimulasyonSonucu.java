package simulator.model;

public class SimulasyonSonucu {
    private int id;
    private String tarih;
    private String isikTipi;
    private int gelenArac;
    private int parkEden;
    private int geriCevrilen;
    private double toplamGelir;
    private double ortalamaBekleme;
    private double ortalamaDoluluk;

    public SimulasyonSonucu(int id, String tarih, String isikTipi, int gelenArac, int parkEden,
                            int geriCevrilen, double toplamGelir, double ortalamaBekleme,
                            double ortalamaDoluluk) {
        this.id = id;
        this.tarih = tarih;
        this.isikTipi = isikTipi;
        this.gelenArac = gelenArac;
        this.parkEden = parkEden;
        this.geriCevrilen = geriCevrilen;
        this.toplamGelir = toplamGelir;
        this.ortalamaBekleme = ortalamaBekleme;
        this.ortalamaDoluluk = ortalamaDoluluk;
    }

    public int getId() { return id; }
    public String getTarih() { return tarih; }
    public String getIsikTipi() { return isikTipi; }
    public int getGelenArac() { return gelenArac; }
    public int getParkEden() { return parkEden; }
    public int getGeriCevrilen() { return geriCevrilen; }
    public double getToplamGelir() { return toplamGelir; }
    public double getOrtalamaBekleme() { return ortalamaBekleme; }
    public double getOrtalamaDoluluk() { return ortalamaDoluluk; }
}
