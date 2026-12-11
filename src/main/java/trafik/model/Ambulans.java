package trafik.model;

/** Ambulans: daha uzun ve hızlıdır, park etmez; kavşaklar ona öncelik (yeşil) verir. */
public class Ambulans extends Arac {

    public Ambulans(int id) {
        super(id, "#f4f4f2", 22);
    }

    @Override
    public double getMaxHiz() {
        return 100;
    }

    @Override
    public String getTurAdi() {
        return "Ambulans";
    }

    @Override
    public boolean oncelikliMi() {
        return true;
    }
}
