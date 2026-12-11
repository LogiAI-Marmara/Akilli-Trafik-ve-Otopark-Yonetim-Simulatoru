package trafik.kayit;

/** Kayıt dosyası yazılamadığında, bulunamadığında ya da bozuk olduğunda fırlatılır. */
public class KayitHatasi extends Exception {

    public KayitHatasi(String mesaj) {
        super(mesaj);
    }

    public KayitHatasi(String mesaj, Throwable neden) {
        super(mesaj, neden);
    }
}
