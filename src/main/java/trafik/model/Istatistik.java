package trafik.model;

/** Simülasyon sayaçları. Sayaçlar dışarıdan değiştirilemez; yalnızca olay metotlarıyla artar. */
public class Istatistik {
    private int giren;
    private int cikan;
    private int parkEden;
    private int parkBulamayan;
    private int yenidenYonlendirme;
    private double gelir;
    private double toplamBekleme;
    private int beklemeOlculen;

    /** Sıfırdan başlayan istatistik. */
    public Istatistik() {
    }

    /** Kayıttan geri yüklenen istatistik. */
    public Istatistik(int giren, int cikan, int parkEden, int parkBulamayan, int yenidenYonlendirme,
                      double gelir, double toplamBekleme, int beklemeOlculen) {
        this.giren = giren;
        this.cikan = cikan;
        this.parkEden = parkEden;
        this.parkBulamayan = parkBulamayan;
        this.yenidenYonlendirme = yenidenYonlendirme;
        this.gelir = gelir;
        this.toplamBekleme = toplamBekleme;
        this.beklemeOlculen = beklemeOlculen;
    }

    void aracGirdi() { giren++; }

    /** Araç şehirden çıktı: bu yolculukta beklediği süre ortalamaya katılır. */
    void aracCikti(Arac a) {
        cikan++;
        toplamBekleme += a.getBeklemeSuresi();
        beklemeOlculen++;
    }

    void parkEdildi(double ucret) {
        parkEden++;
        gelir += ucret;
    }

    /** Park etmek isteyen araç park edemeden şehirden çıktı. */
    void parkBulunamadi() { parkBulamayan++; }

    void yenidenYonlendirildi() { yenidenYonlendirme++; }

    /** Şehirden çıkan araçların ortalama bekleme süresi (sn). */
    public double ortalamaBekleme() {
        return beklemeOlculen == 0 ? 0 : toplamBekleme / beklemeOlculen;
    }

    public int getGiren() { return giren; }
    public int getCikan() { return cikan; }
    public int getParkEden() { return parkEden; }
    public int getParkBulamayan() { return parkBulamayan; }
    public int getYenidenYonlendirme() { return yenidenYonlendirme; }
    public double getGelir() { return gelir; }
    public double getToplamBekleme() { return toplamBekleme; }
    public int getBeklemeOlculen() { return beklemeOlculen; }
}
