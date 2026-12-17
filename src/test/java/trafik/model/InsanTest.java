package trafik.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** İnsan: profili rastgele ama değişmez, sözü yaptığı işe uyar; parkta, geçitte ve araçta aynı sınıftır. */
class InsanTest {
    private static final double DT = 1.0 / 30;

    @Test
    void sozYapilanIseUyar_profilDegismez() {
        Insan i = new Insan(new Random(3), Eylem.HASTANEYE_GIDIYOR);
        String ad = i.getAd();
        assertTrue(sozu(Eylem.HASTANEYE_GIDIYOR, i.getSoz()));
        String hastaneSozu = i.getSoz();
        i.setEylem(Eylem.EVE_DONUYOR);
        assertTrue(sozu(Eylem.EVE_DONUYOR, i.getSoz()));
        i.setEylem(Eylem.HASTANEYE_GIDIYOR);
        assertEquals(hastaneSozu, i.getSoz(), "aynı işe dönünce sözü değişmez");
        assertEquals(ad, i.getAd());
    }

    private static boolean sozu(Eylem e, String soz) {
        for (int i = 0; i < Eylem.SOZ_SAYISI; i++) {
            if (e.soz(i).equals(soz)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void aracinIsi_hedefineVeDurumunaBagli() {
        Harita h = Harita.sehirKur(new AkilliKontrol());
        Otomobil a = new Otomobil(1, "#ffffff", 60);
        a.setAmac(Eylem.ISE_GIDIYOR);
        a.setHedef(h.getGirisler().get(0));
        assertEquals(Eylem.ISE_GIDIYOR, a.getEylem(), "geçip giden aracın işi kendi amacıdır");
        a.setParkEtmekIstiyor(true);
        assertEquals(Eylem.YER_ARIYOR, a.getEylem());
        a.setHedef(h.otoparkBul("Hastane"));
        assertEquals(Eylem.HASTANEYE_GIDIYOR, a.getEylem());
        a.setHedef(h.otoparkBul("Kampüs"));
        assertEquals(Eylem.OKULA_GIDIYOR, a.getEylem());
        a.kazaYap();
        assertEquals(Eylem.KAZA_YAPTI, a.getEylem());

        Ambulans ambulans = new Ambulans(2);
        assertEquals(Eylem.HASTAYA_GIDIYOR, ambulans.getEylem());
    }

    @Test
    void ayniAractakiler_farkliSozSoyler_veGorunenHerkesTiklanabilir() {
        Simulasyon sim = new Simulasyon(Harita.sehirKur(new AkilliKontrol()), 8);
        int yuruyen = sim.gorunenInsanlar().size();
        assertTrue(yuruyen > 20, "park baştan doludur");
        Nokta ilk = sim.getHarita().getPark().getInsanlar().get(0).getKonum();
        for (double t = 0; t < 60; t += DT) {
            sim.adim(DT);
        }
        assertTrue(sim.getHarita().getPark().getInsanlar().get(0).getKonum().uzaklik(ilk) > 1, "parkta yürür");
        assertTrue(sim.gorunenInsanlar().size() > yuruyen, "geçitlere yaya gelir");
        for (Insan i : sim.gorunenInsanlar()) {
            assertNotNull(sim.insanBul(i.getKonum()));
        }
        for (Arac a : sim.getAraclar()) {
            Set<String> sozler = new HashSet<>();
            for (Insan i : a.getInsanlar()) {
                assertEquals(a.getEylem(), i.getEylem());
                assertTrue(sozler.add(i.getSoz()), a + " içinde iki kişi aynı şeyi söylüyor");
            }
        }
    }

    @Test
    void herIsinSozleriTamVeFarkli() {
        for (Eylem e : Eylem.values()) {
            Set<String> sozler = new HashSet<>();
            for (int i = 0; i < Eylem.SOZ_SAYISI; i++) {
                assertTrue(sozler.add(e.soz(i)), e + ": " + e.soz(i));
            }
            assertThrows(ArrayIndexOutOfBoundsException.class, () -> e.soz(Eylem.SOZ_SAYISI), e + " için fazla söz var");
        }
    }
}
