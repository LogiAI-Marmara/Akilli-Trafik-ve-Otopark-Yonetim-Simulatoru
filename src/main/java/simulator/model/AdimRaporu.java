package simulator.model;

import java.util.ArrayList;

public class AdimRaporu {
    private int adimNo;
    private ArrayList<Arac> gelenler = new ArrayList<Arac>();
    private ArrayList<Arac> gecenler = new ArrayList<Arac>();
    private ArrayList<Arac> parkEdenler = new ArrayList<Arac>();
    private ArrayList<Arac> geriCevrilenler = new ArrayList<Arac>();
    private ArrayList<Arac> cikanlar = new ArrayList<Arac>();
    private double buAdimGelir;

    public AdimRaporu(int adimNo) {
        this.adimNo = adimNo;
    }

    public void gelenEkle(Arac a) { gelenler.add(a); }
    public void gecenEkle(Arac a) { gecenler.add(a); }
    public void parkEdenEkle(Arac a) { parkEdenler.add(a); }
    public void geriCevrilenEkle(Arac a) { geriCevrilenler.add(a); }
    public void cikanEkle(Arac a) { cikanlar.add(a); }
    public void gelirEkle(double miktar) { buAdimGelir += miktar; }

    public int getAdimNo() { return adimNo; }
    public ArrayList<Arac> getGelenler() { return gelenler; }
    public ArrayList<Arac> getGecenler() { return gecenler; }
    public ArrayList<Arac> getParkEdenler() { return parkEdenler; }
    public ArrayList<Arac> getGeriCevrilenler() { return geriCevrilenler; }
    public ArrayList<Arac> getCikanlar() { return cikanlar; }
    public double getBuAdimGelir() { return buAdimGelir; }
}
