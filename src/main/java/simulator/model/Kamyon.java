package simulator.model;

// Kamyon tipi araç; 50 TL giriş ücreti ve adım başına 20 TL park ücreti öder.
public class Kamyon extends Arac {
    private static final double GIRIS_UCRETI = 50.0;
    private static final double ADIM_UCRETI = 20.0;

    public Kamyon(int gelisAdimi, int parkSuresi) {
        super(gelisAdimi, parkSuresi);
    }

    @Override
    public double ucretHesapla(int sure) {
        return GIRIS_UCRETI + sure * ADIM_UCRETI;
    }

    @Override
    public String tipAdi() {
        return "Kamyon";
    }
}
