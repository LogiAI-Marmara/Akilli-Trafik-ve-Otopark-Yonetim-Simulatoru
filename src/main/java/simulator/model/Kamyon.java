package simulator.model;

public class Kamyon extends Arac {
    public Kamyon(int gelisAdimi, int parkSuresi) {
        super(gelisAdimi, parkSuresi);
    }

    public double ucretHesapla(int sure) {
        return 50 + sure * 20;
    }

    public String tipAdi() {
        return "Kamyon";
    }
}
