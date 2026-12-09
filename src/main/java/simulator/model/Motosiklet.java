package simulator.model;

public class Motosiklet extends Arac {
    public Motosiklet(int gelisAdimi, int parkSuresi) {
        super(gelisAdimi, parkSuresi);
    }

    public double ucretHesapla(int sure) {
        return sure * 5;
    }

    public String tipAdi() {
        return "Motosiklet";
    }
}
