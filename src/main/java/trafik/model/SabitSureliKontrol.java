package trafik.model;

/** Klasik ışık: her gelen şerit sırayla sabit süre yeşil yanar, trafiğe bakılmaz. İstek varsa tur sonunda yayalar geçer. */
public class SabitSureliKontrol implements IsikKontrolcusu {
    /** Her şeridin yeşil süresi (sn). */
    public static final double YESIL_SURESI = 6;

    @Override
    public boolean yesilBitsinMi(Kavsak kavsak, double yesilSuresi) {
        return yesilSuresi >= YESIL_SURESI;
    }

    @Override
    public int sonrakiYesil(Kavsak kavsak) {
        return (kavsak.getYesilIndeks() + 1) % kavsak.getGelenSeritler().size();
    }

    /** Yayaların sırası, son şeritten sonra gelir. */
    @Override
    public boolean yayalarGecsinMi(Kavsak kavsak, YayaGecidi gecit) {
        return gecit.istekVarMi() && kavsak.getYesilIndeks() == kavsak.getGelenSeritler().size() - 1;
    }

    @Override
    public String getAd() {
        return "Sabit süreli";
    }
}
