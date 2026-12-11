package trafik.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Haritadaki bir düğüm: yolların birleştiği yer.
 * Kavşak ve şehir girişi bu sınıftan türer; araç şeridin sonuna gelince
 * geçip geçemeyeceğine düğümün kendisi karar verir.
 */
public abstract class Dugum {
    private final String ad;
    private final Nokta konum;
    private final List<Serit> gelenSeritler = new ArrayList<>();
    private final List<Serit> cikanSeritler = new ArrayList<>();

    protected Dugum(String ad, Nokta konum) {
        this.ad = ad;
        this.konum = konum;
    }

    /** Şeritler düğüme bu kadar yaklaşınca biter (kavşak kutusunun yarı genişliği). */
    public abstract double getYaricap();

    /** Gelen şeridin sonundaki araç düğüme girebilir mi? */
    public abstract boolean gecisIzniVar(Serit gelen, Arac arac);

    // Şeritler yalnızca Yol oluşturulurken eklenir (paket içi).
    void gelenSeritEkle(Serit s) { gelenSeritler.add(s); }
    void cikanSeritEkle(Serit s) { cikanSeritler.add(s); }

    public String getAd() { return ad; }
    public Nokta getKonum() { return konum; }
    public List<Serit> getGelenSeritler() { return gelenSeritler; }
    public List<Serit> getCikanSeritler() { return cikanSeritler; }

    @Override
    public String toString() { return ad; }
}
