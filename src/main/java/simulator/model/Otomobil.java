package simulator.model;

public class Otomobil extends Arac {
    public Otomobil(int gelisAdimi, int parkSuresi) {
        super(gelisAdimi, parkSuresi);
    }

    public double ucretHesapla(int sure) {
        return sure * 10;
    }

    public String tipAdi() {
        return "Otomobil";
    }
}
