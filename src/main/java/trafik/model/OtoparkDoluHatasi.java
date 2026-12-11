package trafik.model;

/** Dolu ya da kapalı bir otoparka park etmeye çalışınca fırlatılır. */
public class OtoparkDoluHatasi extends Exception {
    private final Otopark otopark;

    public OtoparkDoluHatasi(Otopark otopark, String mesaj) {
        super(mesaj);
        this.otopark = otopark;
    }

    public Otopark getOtopark() {
        return otopark;
    }
}
