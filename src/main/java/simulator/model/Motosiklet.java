package simulator.model;

// Motosiklet tipi araç; adım başına 5 TL park ücreti öder.
public class Motosiklet extends Arac {
    private static final double ADIM_UCRETI = 5.0;

    public Motosiklet(int gelisAdimi, int parkSuresi) {
        super(gelisAdimi, parkSuresi);
    }

    @Override
    public double ucretHesapla(int sure) {
        return sure * ADIM_UCRETI;
    }

    @Override
    public String tipAdi() {
        return "Motosiklet";
    }
}
