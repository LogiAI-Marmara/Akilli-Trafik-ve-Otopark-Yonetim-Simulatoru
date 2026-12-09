package simulator.model;

// Otomobil tipi araç; adım başına 10 TL park ücreti öder.
public class Otomobil extends Arac {
    private static final double ADIM_UCRETI = 10.0;

    public Otomobil(int gelisAdimi, int parkSuresi) {
        super(gelisAdimi, parkSuresi);
    }

    @Override
    public double ucretHesapla(int sure) {
        return sure * ADIM_UCRETI;
    }

    @Override
    public String tipAdi() {
        return "Otomobil";
    }
}
