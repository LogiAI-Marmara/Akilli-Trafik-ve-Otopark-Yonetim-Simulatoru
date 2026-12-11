package trafik.model;

/** Şehrin kenarındaki kapı: araçlar buradan şehre girer ve buradan çıkar. Işık yoktur. */
public class SehirGirisi extends Dugum {

    public SehirGirisi(String ad, Nokta konum) {
        super(ad, konum);
    }

    /** Kapı haritanın kenarında olduğu için şerit tam kenara kadar uzanır. */
    @Override
    public double getYaricap() {
        return 0;
    }

    /** Kapıya varan araç her zaman şehirden çıkabilir. */
    @Override
    public boolean gecisIzniVar(Serit gelen, Arac arac) {
        return true;
    }
}
