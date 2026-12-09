package simulator.model;

// Simülasyondaki tüm araç tiplerinin ortak soyut üst sınıfı.
public abstract class Arac {
    private static int sayac = 0;

    private int id;
    private String plaka;
    private int gelisAdimi;
    private int gecisAdimi = -1;
    private int parkGirisAdimi = -1;
    private int parkCikisAdimi = -1;
    private int parkSuresi;
    private String otoparkAdi;
    private double odenenUcret;

    public Arac(int gelisAdimi, int parkSuresi) {
        sayac++;
        this.id = sayac;
        this.plaka = "34 TRF " + id;
        this.gelisAdimi = gelisAdimi;
        this.parkSuresi = parkSuresi;
    }

    // Her yeni simülasyonda araç numaralandırmasını sıfırlar.
    public static void sayaciSifirla() {
        sayac = 0;
    }

    public abstract double ucretHesapla(int sure);

    public abstract String tipAdi();

    public boolean oncelikliMi() {
        return false;
    }

    public boolean otoparkaGirerMi() {
        return true;
    }

    @Override
    public String toString() {
        return tipAdi() + " " + plaka;
    }

    public int getId() {
        return id;
    }

    public String getPlaka() {
        return plaka;
    }

    public int getGelisAdimi() {
        return gelisAdimi;
    }

    public void setGelisAdimi(int gelisAdimi) {
        this.gelisAdimi = gelisAdimi;
    }

    public int getGecisAdimi() {
        return gecisAdimi;
    }

    public void setGecisAdimi(int gecisAdimi) {
        this.gecisAdimi = gecisAdimi;
    }

    public int getParkGirisAdimi() {
        return parkGirisAdimi;
    }

    public void setParkGirisAdimi(int parkGirisAdimi) {
        this.parkGirisAdimi = parkGirisAdimi;
    }

    public int getParkCikisAdimi() {
        return parkCikisAdimi;
    }

    public void setParkCikisAdimi(int parkCikisAdimi) {
        this.parkCikisAdimi = parkCikisAdimi;
    }

    public int getParkSuresi() {
        return parkSuresi;
    }

    public void setParkSuresi(int parkSuresi) {
        this.parkSuresi = parkSuresi;
    }

    public String getOtoparkAdi() {
        return otoparkAdi;
    }

    public void setOtoparkAdi(String otoparkAdi) {
        this.otoparkAdi = otoparkAdi;
    }

    public double getOdenenUcret() {
        return odenenUcret;
    }

    public void setOdenenUcret(double odenenUcret) {
        this.odenenUcret = odenenUcret;
    }
}
