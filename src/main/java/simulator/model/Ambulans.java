package simulator.model;

// Öncelikli geçiş hakkına sahip ve otoparka girmeyen acil durum aracı.
public class Ambulans extends Arac {

    public Ambulans(int gelisAdimi, int parkSuresi) {
        super(gelisAdimi, parkSuresi);
    }

    @Override
    public double ucretHesapla(int sure) {
        return 0;
    }

    @Override
    public String tipAdi() {
        return "Ambulans";
    }

    @Override
    public boolean oncelikliMi() {
        return true;
    }

    @Override
    public boolean otoparkaGirerMi() {
        return false;
    }
}
