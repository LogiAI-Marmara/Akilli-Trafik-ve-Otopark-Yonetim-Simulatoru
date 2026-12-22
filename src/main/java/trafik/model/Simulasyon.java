package trafik.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

/**
 * Bütün modeli bir arada tutar ve adim(dt) ile zamanı ilerletir.
 * Kullanıcının komutları (yol/otopark kapatma, mod değiştirme, acil araç) da buradan uygulanır.
 */
public class Simulasyon {
    /** Başlangıç yoğunluğu (araç/dk). */
    public static final double BASLANGIC_YOGUNLUGU = 90;
    /** Yeni araçların park etmek isteme olasılığı. */
    public static final double PARK_ISTEME_ORANI = 0.65;
    /** Yeni araçların engelli aracı olma olasılığı. */
    public static final double ENGELLI_ORANI = 0.1;
    /** Yeni araçların elektrikli olma olasılığı. */
    public static final double ELEKTRIKLI_ORANI = 0.25;
    /** Her yaya geçidine gündüz dakikada gelen yaya; yoğun saatte artar, gece azalır. */
    public static final double YAYA_YOGUNLUGU = 10;
    /** İşe ve okula gidiş bu saatte biter. */
    private static final int OGLEDEN_ONCE = 11;
    /** Araçlarda 1 ile bu sayı arasında insan olur. */
    public static final int ARACTAKI_EN_FAZLA_INSAN = 4;
    /** Yeşilde bu kadar saniye ilerleyemeyen araç başka yöne döner. */
    public static final double SIKISMA_SURESI = 15;
    /** Park eden aracın otoparkta kalma süresi bu aralıktan rastgele seçilir (sn): takvimde 1-2 saat. */
    public static final double PARK_SURESI_EN_AZ = 60;
    public static final double PARK_SURESI_EN_FAZLA = 120;
    /** Kayıttan yüklenen park etmiş araçların kalan süresi bu aralıktan seçilir (sn). */
    public static final double YUKLENEN_PARK_SURESI_EN_AZ = 10;
    public static final double YUKLENEN_PARK_SURESI_EN_FAZLA = 100;
    /** Otoparktan çıkan araç, girişin arkasında bu kadar boş yol yoksa şeride çıkmaz (arkadan gelen araç için). */
    public static final double CIKIS_PAYI = 40;
    /** Çıkan aracın gövde ortası şeride bu kadar kala durur; burnu yola taşmaz, geçenler ona değmez. */
    private static final double CIKIS_BEKLEME_UZAKLIGI = 20;
    /** Sıkışma sayılması için aracın durma çizgisine en fazla bu kadar uzak olması gerekir. */
    public static final double DURMA_CIZGISI_PAYI = 1;
    /**
     * Yolda otopark arayan araç yalnızca bu kadar yakındaki (yol boyunca) bir yeri alır. Yoksa uzaktaki araç,
     * boşalan yeri yakındaki araçtan önce kapar ve yer o gelene kadar boş bekler.
     */
    public static final double YOLDA_ARAMA_MESAFESI = 400;
    /** Kavşağın içindeki araç öndekine bu kadar daha uzak durur. */
    private static final double DONUS_PAYI = 4;
    /** Kazada aracın alev alma olasılığı. */
    public static final double YANMA_ORANI = 0.3;
    /** Kazada yaralı olma olasılığı. */
    public static final double YARALI_ORANI = 0.5;
    /** Kazalı araç ve arkasında sıralanan en kalabalık ekip (polis, ambulans, itfaiye) kavşağa taşmasın diye kaza en az bu kadar ileride olur. */
    public static final double KAZA_EN_AZ_KONUM = Otomobil.UZUNLUK + Polis.UZUNLUK + Ambulans.UZUNLUK + Itfaiye.UZUNLUK
            + 3 * Serit.GUVENLI_MESAFE;
    /** Yol çalışmasının süresi (sn): takvimde iki saat. */
    public static final double YOL_CALISMASI_SURESI = 2 * Takvim.BIR_SAAT;
    /** Tıklanan noktaya bu kadar yakın araç seçilir. */
    public static final double ARAC_SECME_UZAKLIGI = 12;
    /** Tıklanan noktaya bu kadar yakın insan seçilir. */
    public static final double INSAN_SECME_UZAKLIGI = 6;
    /** Panelde gösterilen son olay sayısı. */
    private static final int OLAY_SAYISI = 12;

    /** Kaza şeridin sonuna bundan yakın olmaz: yanından geçen, ışıkta beklemeden önce şeridine dönebilsin. */
    public static final double KAZA_SON_PAYI = Otomobil.UZUNLUK + 2 * Serit.GUVENLI_MESAFE;

    private final Harita harita;
    private final OtoparkYonetimi otoparkYonetimi;
    private Istatistik istatistik = new Istatistik();
    private final SarjGunlugu sarjGunlugu = new SarjGunlugu();
    private final List<Arac> araclar = new ArrayList<>();
    private final YolVerme yolVerme = new YolVerme(araclar);
    private final List<Kaza> kazalar = new ArrayList<>();
    private final Random rastgele;
    private final IsikKontrolcusu sabitKontrol = new SabitSureliKontrol();
    private final IsikKontrolcusu akilliKontrol = new AkilliKontrol();
    private final LinkedList<String> olaylar = new LinkedList<>();   // en yenisi başta

    private boolean akilliTrafik;
    private HavaDurumu hava = HavaDurumu.ACIK;
    private boolean elektrikKesik = false;
    private double sure = 0;
    private LocalDate gun = Takvim.an(0).toLocalDate();   // bakiyelerin en son yenilendiği gün
    private double yogunluk = BASLANGIC_YOGUNLUGU;      // gündüz dakikada şehre giren araç; yoğun saatte artar, gece azalır
    private double uretimSayaci = 0;
    private int sonrakiId = 1;

    /** Her seferinde farklı rastgelelikle başlar. */
    public Simulasyon() {
        this(Harita.sehirKur(new AkilliKontrol()), System.nanoTime());
    }

    /** Verilen harita ve rastgelelik tohumuyla başlar (testlerde aynı sonucu almak için). */
    public Simulasyon(Harita harita, long tohum) {
        this.harita = harita;
        this.rastgele = new Random(tohum);
        this.otoparkYonetimi = new OtoparkYonetimi(harita);
        setAkilliTrafik(true);
        if (harita.getPark() != null) {
            harita.getPark().insanlariYerlestir(rastgele);
        }
    }

    /** Simülasyonu dt saniye ilerletir. TASARIM.md bölüm 4. */
    public void adim(double dt) {
        sure += dt;
        LocalDate bugun = Takvim.an(sure).toLocalDate();
        if (!bugun.equals(gun)) {
            gun = bugun;
            for (Arac a : araclar) {
                a.bakiyeYenile();
            }
        }

        uretimSayaci += dt * suAnkiYogunluk() / 60;
        while (uretimSayaci >= 1) {
            uretimSayaci -= 1;
            aracUret();
        }

        double yayaOlasiligi = YAYA_YOGUNLUGU * Takvim.yogunlukCarpani(sure) * dt / 60;    // bu adımda yaya gelme olasılığı
        for (YayaGecidi g : harita.getYayaGecitleri()) {
            if (rastgele.nextDouble() < yayaOlasiligi) {
                yayaEkle(g);
            }
        }

        if (harita.getPark() != null) {
            harita.getPark().ilerlet(dt);
        }

        for (Yol y : harita.getYollar()) {
            if (y.calismayiIlerlet(dt)) {
                olayEkle(y.getAd() + " yol çalışması bitti, yol açıldı");
                yonleriYenile();
            }
        }

        for (Kavsak k : harita.getKavsaklar()) {
            k.guncelle(dt);
        }

        for (Kaza k : new ArrayList<>(kazalar)) {
            kazayiIlerlet(k, dt);
        }

        for (Bina b : harita.getBinalar()) {
            acilAracCikar(b);
        }
        yolVerme.acilleriBul();

        for (Arac a : new ArrayList<>(araclar)) {
            if (a.getDurum() == AracDurumu.YOLDA) {
                yoldaIlerlet(a, dt);
            } else {
                otoparkIslemleri(a, dt);
            }
            for (Insan i : a.getInsanlar()) {
                i.setEylem(a.getEylem());
            }
        }

        for (int i = araclar.size() - 1; i >= 0; i--) {
            if (araclar.get(i).getDurum() == AracDurumu.AYRILDI) {
                araclar.remove(i);
            }
        }
    }

    // ---------------- Araç üretimi ----------------

    /** Rastgele bir kapıdan yeni otomobil çıkarır; kapının yolu kapalıysa ya da girişte yer yoksa bu sefer çıkarmaz. */
    private void aracUret() {
        SehirGirisi giris = harita.getGirisler().get(rastgele.nextInt(harita.getGirisler().size()));
        Otomobil a = rastgele.nextDouble() < ELEKTRIKLI_ORANI
                ? new ElektrikliOtomobil(yeniId(), rastgele) : new Otomobil(yeniId(), rastgele);
        a.setAmac(gununEylemi());
        if (!sehreSok(a, giris)) {
            return;
        }
        a.setEngelli(rastgele.nextDouble() < ENGELLI_ORANI);
        a.setHedef(rastgeleKapi(giris));
        if (rastgele.nextDouble() < PARK_ISTEME_ORANI || a.sarjIstiyorMu()) {
            a.setParkEtmekIstiyor(true);
            Otopark o = otoparkYonetimi.otoparkSec(a);
            if (o != null) {
                a.setHedef(o);
            } else {
                olayEkle(a + " park etmek istiyor, uygun otopark yok, yolda arayacak");
            }
        }
        yonSec(a);
    }

    /** Aracı kapının şeridine koyar (yol kapalıysa, giriş doluysa ya da acil araç yaklaşıyorsa koymaz). Başarılıysa true. */
    private boolean sehreSok(Arac a, SehirGirisi giris) {
        Serit s = giris.getCikanSeritler().get(0);
        if (!s.girilebilirMi(a) || !s.bosMu(-a.getUzunluk(), 0) || yolVerme.yolVermesiGerekir(s, 0, a.getUzunluk())) {
            return false;
        }
        yolaCikar(a, s, 0);
        return true;
    }

    private void yolaCikar(Arac a, Serit s, double konum) {
        insanlariBindir(a);
        a.seriteGir(s, konum);
        araclar.add(a);
        istatistik.aracGirdi();
    }

    /** Yeni araca rastgele sayıda insan bindirir; ilk binen sürücüdür. Sözler karıştırılıp dağıtılır: her biri başka söz söyler. */
    private void insanlariBindir(Arac a) {
        int sayi = 1 + rastgele.nextInt(ARACTAKI_EN_FAZLA_INSAN);
        List<Integer> sozSiralari = new ArrayList<>();
        for (int i = 0; i < Eylem.SOZ_SAYISI; i++) {
            sozSiralari.add(i);
        }
        Collections.shuffle(sozSiralari, rastgele);
        for (int i = 0; i < sayi; i++) {
            a.bindir(new Insan(rastgele, a.getEylem(), sozSiralari.get(i)));
        }
    }

    /** Park etmeden geçenlerin ve yayaların işi günün saatine uyar: sabah işe ve okula, gündüz alışverişe, akşam eve. */
    private Eylem gununEylemi() {
        int saat = Takvim.an(sure).getHour();
        boolean ilki = rastgele.nextBoolean();
        if (saat >= Takvim.GECE_SONU - 1 && saat < OGLEDEN_ONCE) {
            return ilki ? Eylem.ISE_GIDIYOR : Eylem.OKULA_GIDIYOR;
        }
        if (saat >= OGLEDEN_ONCE && saat < Takvim.AKSAM_BASI) {
            return ilki ? Eylem.ALISVERISE_GIDIYOR : Eylem.GEZIYOR;
        }
        return ilki ? Eylem.GEZIYOR : Eylem.EVE_DONUYOR;
    }

    /** Acil aracı üssünden (ambulans: hastane, polis: karakol...) üssüne en uzak kapıya gönderir. */
    public void acilAracGonder(AcilArac a) {
        Bina us = harita.binaBul(a.getUs());
        a.setHedef(enUzakKapi(us.getOrta()));
        us.cikisBekle(a);
    }

    /** Binanın sıradaki acil aracını, önü boşsa (arkadan gelen araç için CIKIS_PAYI kadar da yer varsa) yola çıkarır. */
    private void acilAracCikar(Bina b) {
        AcilArac a = b.siradakiAcil();
        Serit s = b.getSerit();
        double konum = b.getSeritKonumu();
        if (a != null && s.bosMu(konum - a.getUzunluk() - CIKIS_PAYI, konum) && !yolVerme.yolVermesiGerekir(s, konum, a.getUzunluk())) {
            b.siradakiCikti();
            yolaCikar(a, s, konum);
            yonSec(a);
            olayEkle(a + " yola çıktı: " + b.getAd() + " → " + a.getHedef().getAd());
        }
    }

    private SehirGirisi enUzakKapi(Nokta p) {
        SehirGirisi enUzak = harita.getGirisler().get(0);
        for (SehirGirisi g : harita.getGirisler()) {
            if (g.getKonum().uzaklik(p) > enUzak.getKonum().uzaklik(p)) {
                enUzak = g;
            }
        }
        return enUzak;
    }

    /** Şehre girecek yeni aracın numarası. */
    public int yeniId() {
        return sonrakiId++;
    }

    public int getSonrakiId() { return sonrakiId; }

    // ---------------- Yoldaki araç ----------------

    private void yoldaIlerlet(Arac a, double dt) {
        if (a.isKazali()) {
            return;                         // çekici alana kadar yerinde durur
        }
        Serit s = a.getSerit();
        sikismayiCoz(a);
        a.setHava(hava);
        a.yanaKay(dt, yolVerme.yanHedefi(a));
        // arkadan acil araç gelen kenarda durur; karşıdan gelene yol veren kenardan yoluna devam eder
        boolean yolVeriyor = yolVerme.durmali(a);
        a.ilerle(dt, yolVeriyor ? 0 : boslukHesapla(a));
        if (a.oncelikliMi() || a.kazayiGecebilir()) {
            // kenardaki aracın yanından geçen onun önüne çıkar: şeritteki sırası yeniden dizilir
            s.aracCikar(a);
            s.aracEkle(a);
        }

        Otopark o = a.getHedefOtopark();
        if (o != null && a.onunde(o) && a.getKonum() >= o.getSeritKonumu() - Arac.VARIS_PAYI) {
            if (!a.isKenarda() && a.getYanKayma() == 0) {      // önce acil aracın geçmesini bekler, dönerken ona değmesin
                parkEtmeyiDene(a, o);
            }
        } else if (a.getHedef() instanceof Bina && a.duragiOnunde()
                && a.getKonum() >= a.getHedef().getSeritKonumu() - Arac.VARIS_PAYI) {
            a.sehirdenAyril();                  // görevden dönen acil araç üssüne girdi
            istatistik.aracCikti(a);
        } else if (a.getKonum() >= s.getUzunluk() && !yolVeriyor && s.getBitis().gecisIzniVar(s, a)) {
            // durma çizgisine tam gelmek geçmek demek değildir: izin de olmalı; acil araca yol veren araç önce onu bekler
            if (s.getBitis() instanceof SehirGirisi) {
                if (a.isParkEtmekIstiyor()) {
                    istatistik.parkBulunamadi();
                    olayEkle(a + " park yeri bulamadan şehirden çıktı");
                }
                a.sehirdenAyril();
                istatistik.aracCikti(a);
            } else {
                a.kavsaktanGec();
                if (a.isParkEtmekIstiyor() && a.getHedefOtopark() == null) {
                    yoldaOtoparkAra(a);
                }
                yonSec(a);
            }
        }
    }

    /**
     * Aracın ön tamponunun bu adımda en fazla gidebileceği mesafe:
     * öndeki araca (yoksa sonraki şeridin son aracına) güvenli mesafe kalana kadar, kavşakta başka yöne dönen
     * öncüye kadar, otopark girişine kadar, çıkacak acil aracı olan binanın önüne kadar,
     * geçiş izni yoksa durma çizgisine kadar.
     */
    double boslukHesapla(Arac a) {
        Serit s = a.getSerit();
        double bosluk = Double.MAX_VALUE;

        Arac on = ilkEngel(a, s.ondekiArac(a));
        Serit sonraki = a.getSonrakiSerit();
        if (on != null) {
            bosluk = on.getKonum() - on.getUzunluk() - takipPayi(a) - a.getKonum();
        } else if (sonraki != null && ilkEngel(a, sonraki.sonArac()) != null) {
            Arac son = ilkEngel(a, sonraki.sonArac());
            bosluk = (s.getUzunluk() - a.getKonum()) + s.gecisUzunlugu(sonraki)
                    + (son.getKonum() - son.getUzunluk()) - Serit.GUVENLI_MESAFE;
        }
        bosluk = Math.min(bosluk, kavsaktakiOncuyeBosluk(a));
        // ortadan geçmekte olan acil aracın yanında duran (çekici gibi ondan uzun) araç da unutulmaz
        Arac yanindaki = on;
        while (yanindaki != null && yanindaki.oncelikliMi() && !a.oncelikliMi()) {
            yanindaki = s.ondekiArac(yanindaki);
        }
        if (yanindaki != null && yanindaki != on) {
            bosluk = Math.min(bosluk, yanindaki.getKonum() - yanindaki.getUzunluk() - takipPayi(a) - a.getKonum());
        }

        if (a.duragiOnunde()) {
            bosluk = Math.min(bosluk, a.getHedef().getSeritKonumu() - a.getKonum());
        }

        Bina bina = s.getBina();
        if (bina != null && bina.siradakiAcil() != null && !a.oncelikliMi()) {
            // acil araç çıkabilsin diye binanın önü boş bırakılır; önüne gelmiş araç yoluna devam eder
            double durak = bina.getSeritKonumu() - bina.siradakiAcil().getUzunluk() - CIKIS_PAYI - Serit.GUVENLI_MESAFE;
            if (a.getKonum() <= durak) {
                bosluk = Math.min(bosluk, durak - a.getKonum());
            }
        }

        if (!s.getBitis().gecisIzniVar(s, a)) {
            bosluk = Math.min(bosluk, s.getUzunluk() - a.getKonum());
        }
        return bosluk;
    }

    /** Öndeki araca bırakılan boşluk. Kavşakta dönen aracın köşesi ön tamponundan öne taşar, orada pay daha büyüktür. */
    private static double takipPayi(Arac a) {
        return a.getKonum() < 0 ? Serit.GUVENLI_MESAFE + DONUS_PAYI : Serit.GUVENLI_MESAFE;
    }

    /**
     * Ortadan giden acil araç tam kenara çekilmiş otomobili, sola kaymış araç da kazalı aracı engel saymaz, yanından geçer;
     * başka her araç engeldir.
     */
    private boolean engelMi(Arac a, Arac on) {
        if (on.isKazali() && a.kazayiGecebilir()) {
            return false;
        }
        return !(a.oncelikliMi() && a.tamOrtada() && !on.oncelikliMi() && on.tamKenarda());
    }

    /** on'dan başlayarak öne doğru, a için engel olan ilk araç; yoksa null. */
    private Arac ilkEngel(Arac a, Arac on) {
        while (on != null && !engelMi(a, on)) {
            on = on.getSerit().ondekiArac(on);
        }
        return on;
    }

    /**
     * Aynı şeritten kavşağa benden önce giren araç (öncü) başka yöne dönse de, arka tamponu kavşaktan çıkana kadar
     * hâlâ önümdedir; başka şeride geçtiği için "öndeki araç" olarak görünmez. İkimizin yolu da kavşak girişinde
     * (geldiğimiz şeridin sonunda) başlar, bu yüzden iki konum da o noktadan ölçülür. Öncü yoksa çok büyük döner.
     */
    private double kavsaktakiOncuyeBosluk(Arac a) {
        Serit giris;
        Arac oncu;
        double benimOnum;                      // kavşak girişine göre: şeritteyken eksi, kavşaktayken artı
        if (a.getKonum() >= 0) {               // henüz kavşağa girmedim: öncüm şeridimden en son giren araç
            giris = a.getSerit();
            oncu = giris.getKavsagaSonGiren();
            benimOnum = a.getKonum() - giris.getUzunluk();
        } else {                               // kavşaktayım: öncüm girerken hatırladığım araç
            giris = a.getGecisEskiSerit();
            oncu = a.getKavsaktakiOncu();
            benimOnum = a.getKonum() + a.getGecisUzunlugu();
        }
        if (oncu == null || oncu.getDurum() != AracDurumu.YOLDA || oncu.getGecisEskiSerit() != giris
                || oncu.getKonum() >= oncu.getUzunluk() || !engelMi(a, oncu)) {
            return Double.MAX_VALUE;           // öncü yok, park etti, başka kavşağa geçti, kavşaktan çıktı ya da engel değil
        }
        double onunOnu = oncu.getKonum() + oncu.getGecisUzunlugu();
        if (onunOnu <= benimOnum) {
            return Double.MAX_VALUE;           // önümde değil (ör. bir tur atıp aynı şeritten yeniden girdim)
        }
        return onunOnu - oncu.getUzunluk() - benimOnum - takipPayi(a);
    }

    /**
     * Aracın rotasını hesaplar: hedefine (otoparka ya da kapıya) giden en kısa şerit dizisi.
     * Araç kavşakta rotanın ilk şeridine geçer. Araç bir şeride girince ve yollar değişince çağrılır.
     */
    void yonSec(Arac a) {
        Serit s = a.getSerit();
        a.setRota(List.of());
        if (s.getBitis() instanceof SehirGirisi || a.duragiOnunde()) {
            return;                                   // şeridin sonunda şehirden çıkacak ya da durağı bu şeritte
        }
        List<Serit> rota = harita.rotaBul(s, a.getHedef(), a);
        if (rota != null) {
            a.setRota(rota);
            return;
        }
        if (a.getHedefOtopark() != null) {
            baskaOtoparkaYonlendir(a, a.getHedefOtopark());   // otoparka yol kalmadı (yol kapalı)
            return;
        }
        // hedef kapıya yol kalmadı: yolu olan başka bir kapı seç (kazaya giden ekip hedefini değiştirmez)
        if (a.getHedef() instanceof SehirGirisi) {
            for (SehirGirisi g : harita.getGirisler()) {
                rota = harita.rotaBul(s, g, a);
                if (rota != null) {
                    a.setHedef(g);
                    a.setRota(rota);
                    return;
                }
            }
        }
        // hiçbir yere yol yok: açık herhangi bir yöne dön (kapıya değil: kazaya giden ekip şehirden çıkmasın)
        List<Serit> acik = new ArrayList<>();
        for (Serit d : harita.devamSeritleri(s)) {
            if (d.girilebilirMi(a) && d.getBitis() instanceof Kavsak) {
                acik.add(d);
            }
        }
        if (!acik.isEmpty()) {
            a.setRota(List.of(acik.get(rastgele.nextInt(acik.size()))));
        }
    }

    /**
     * Sıkışma çözümü: durma çizgisinde yeşil (ya da sönük) ışıkta SIKISMA_SURESI'nden uzun bekleyen araç, gideceği şerit
     * doluysa yer olan başka bir şeride döner (gerekirse U dönüşü). Yoksa bir bloğu çevreleyen dolu şeritler
     * birbirini sonsuza kadar bekleyebilir. Rota, dönülen şeritten hedefe devam eder.
     */
    private void sikismayiCoz(Arac a) {
        Serit s = a.getSerit();
        if (a.getDurusSuresi() < SIKISMA_SURESI || a.getKonum() < s.getUzunluk() - DURMA_CIZGISI_PAYI
                || !(s.getBitis() instanceof Kavsak kavsak)
                || kavsak.isikRengi(s) == IsikRengi.KIRMIZI || kavsak.isikRengi(s) == IsikRengi.SARI) {
            return;
        }
        Serit sonraki = a.getSonrakiSerit();
        if (sonraki != null && sonraki.yerVarMi(a.getUzunluk())) {
            return;
        }
        Serit secilen = null;
        for (Serit d : kavsak.getCikanSeritler()) {
            // kapıya giden şeride yalnızca zaten şehirden çıkacak araç sapabilir
            boolean cikmaz = d.getBitis() instanceof SehirGirisi && !(a.getHedef() instanceof SehirGirisi);
            if (d != sonraki && !cikmaz && d.girilebilirMi(a) && d.yerVarMi(a.getUzunluk())) {
                // U dönüşünü yalnızca başka seçenek yoksa kullan
                if (secilen == null || secilen.getBitis() == s.getBaslangic()) {
                    secilen = d;
                }
            }
        }
        if (secilen != null) {
            List<Serit> yeniRota = new ArrayList<>();
            yeniRota.add(secilen);
            List<Serit> devam = harita.rotaBul(secilen, a.getHedef(), a);
            if (devam != null) {
                yeniRota.addAll(devam);
            }
            a.setRota(yeniRota);
            olayEkle(a + " sıkıştı, " + secilen + " yönüne döndü");
        }
    }

    // ---------------- Kaza ----------------

    /**
     * Araç burada kaza yapabilir mi? Ekip şeride arkadan gireceği için şeridin başında yer olmalı ve şerit
     * bir kavşaktan başlamalı (kapıdan giren şeride şehrin içinden ulaşılamaz). Bina ve otopark olan şeritte de kaza olmaz:
     * arkasında sıkışan araçlar çıkışlarını kapatırdı. Yolun öbür şeridinde de kaza olmamalı: iki yönden kazanın yanından geçenler çarpışırdı.
     */
    public boolean kazaYapabilirMi(Arac a) {
        Serit s = a.getSerit();
        return a.getDurum() == AracDurumu.YOLDA && a instanceof Otomobil && s.getKaza() == null && s.karsiSerit().getKaza() == null
                && s.getBina() == null && !otoparkVarMi(s) && s.getBaslangic() instanceof Kavsak && a.getKonum() >= KAZA_EN_AZ_KONUM
                && a.getKonum() <= s.getUzunluk() - KAZA_SON_PAYI;
    }

    private boolean otoparkVarMi(Serit s) {
        for (Otopark o : harita.getOtoparklar()) {
            if (o.getSerit() == s) {
                return true;
            }
        }
        return false;
    }

    /** Yoldaki uygun araçlardan rastgele biri kaza yapar. Uygun araç yoksa false. */
    public boolean kazaOlustur() {
        return kazaOlustur(araclar);
    }

    /** Verilen yoldaki uygun araçlardan rastgele biri kaza yapar. Uygun araç yoksa false. */
    public boolean kazaOlustur(Yol y) {
        List<Arac> yoldakiler = new ArrayList<>(y.getGidis().getAraclar());
        yoldakiler.addAll(y.getDonus().getAraclar());
        return kazaOlustur(yoldakiler);
    }

    private boolean kazaOlustur(List<Arac> adaylar) {
        List<Arac> uygunlar = new ArrayList<>();
        for (Arac a : adaylar) {
            if (kazaYapabilirMi(a)) {
                uygunlar.add(a);
            }
        }
        if (uygunlar.isEmpty()) {
            return false;
        }
        Arac kazali = uygunlar.get(rastgele.nextInt(uygunlar.size()));
        kazaYaptir(kazali, rastgele.nextDouble() < YARALI_ORANI, rastgele.nextDouble() < YANMA_ORANI);
        return true;
    }

    /** Araç durur, şeridi kapanır, polis, yaralı varsa ambulans, araç yanıyorsa itfaiye çağrılır; diğer araçlar başka yoldan gider. */
    void kazaYaptir(Arac a, boolean yarali, boolean yanan) {
        a.kazaYap();
        a.setYaniyor(yanan);
        if (a.getHedefOtopark() != null) {
            a.getHedefOtopark().rezervasyonIptal(a);
        }
        List<AcilArac> ekip = new ArrayList<>();
        ekip.add(new Polis(yeniId()));
        if (yarali) {
            ekip.add(new Ambulans(yeniId()));
        }
        if (yanan) {
            ekip.add(new Itfaiye(yeniId()));
        }
        Kaza k = new Kaza(a, ekip);
        a.getSerit().setKaza(k);
        kazalar.add(k);
        for (AcilArac e : k.getEkip()) {
            e.setHedef(k);
            harita.binaBul(e.getUs(), k.getYer()).cikisBekle(e);
        }
        olayEkle(a + " kaza yaptı" + (yanan ? " ve alev aldı" : "") + (yarali ? ", yaralı var, " : ", yaralı yok, ") + a.getSerit() + " şeridi kapandı");
        yonleriYenile();
    }

    private void kazayiIlerlet(Kaza k, double dt) {
        if (k.mudahaleBittiMi()) {
            cekiciyiIlerlet(k, k.getCekici());
        } else if (k.mudahaleyiIlerlet(dt)) {
            k.getArac().setYaniyor(false);
            for (AcilArac e : k.getEkip()) {
                e.gorevBitti();
                e.setHedef(harita.binaBul(e.getUs(), k.getYer()));
                yonSec(e);
            }
            k.setCekici(new Cekici(yeniId()));
            k.getCekici().setHedef(k);
            olayEkle("Müdahale bitti, " + k.getSerit() + " şeridi çekiciyi bekliyor");
        }
    }

    /** Çekici önce kazaya en yakın açık kapıdan şehre girer (girişte yer yoksa bekler); kazaya varınca aracı alır, şerit açılır. */
    private void cekiciyiIlerlet(Kaza k, Cekici c) {
        if (c.getSerit() == null) {
            SehirGirisi kapi = enYakinAcikKapi(k.getYer());
            if (kapi != null && sehreSok(c, kapi)) {
                yonSec(c);
                olayEkle(c + " " + kapi.getAd() + " kapısından girdi → " + k.getAd());
            }
        } else if (c.kazayaVardiMi()) {
            c.yukle(k.getArac());
            k.getSerit().setKaza(null);
            kazalar.remove(k);
            c.setHedef(rastgeleKapi(null));
            olayEkle(c + " " + k.getArac() + " aracını aldı, " + k.getSerit() + " şeridi açıldı");
            yonleriYenile();
        }
    }

    /** Yolu açık kapılardan p'ye en yakını; hepsi kapalıysa null. */
    private SehirGirisi enYakinAcikKapi(Nokta p) {
        SehirGirisi enYakin = null;
        for (SehirGirisi g : harita.getGirisler()) {
            if (!g.getSerit().isKapali() && (enYakin == null || g.getKonum().uzaklik(p) < enYakin.getKonum().uzaklik(p))) {
                enYakin = g;
            }
        }
        return enYakin;
    }

    // ---------------- Otopark ----------------

    private void parkEtmeyiDene(Arac a, Otopark o) {
        if (!a.odeyebilirMi(o.ucretFor(a))) {          // yer ayırmadan gelen, yolda fiyatın arttığını girişte görür
            o.bildir(new Bildirim("Pahalı! " + a + " döndü", true, sure));
            istatistik.yenidenYonlendirildi();
            olayEkle(a + " parası " + o.getAd() + " otoparkına yetmedi, başka otopark arıyor");
            baskaOtoparkaYonlendir(a, o);
            return;
        }
        try {
            double ucret = o.parkEt(a, sure);
            a.parkaGir();
            istatistik.parkEdildi(ucret);
            o.bildir(new Bildirim(String.format("%s girdi: %.0f ₺", a, ucret), false, sure));
            if (o.bosYerSayisi() == 0) {
                o.bildir(new Bildirim("Son yer de doldu", false, sure));
            }
        } catch (OtoparkDoluHatasi hata) {
            o.bildir(new Bildirim((o.isKapali() ? "Kapalı! " : "Dolu! ") + a + " döndü", true, sure));
            istatistik.yenidenYonlendirildi();
            olayEkle(hata.getMessage() + "! " + a + " başka otopark arıyor");
            baskaOtoparkaYonlendir(a, o);
        }
    }

    /**
     * Araç eski otoparktan vazgeçer, yönetimden yenisini ister.
     * Yoksa bir çıkış kapısına doğru yola devam eder ve kavşaklarda aramayı sürdürür.
     */
    private void baskaOtoparkaYonlendir(Arac a, Otopark eski) {
        eski.rezervasyonIptal(a);
        a.otoparkDenendi(eski);
        Otopark yeni = otoparkYonetimi.otoparkSec(a);
        if (yeni != null) {
            a.setHedef(yeni);
        } else {
            a.setHedef(rastgeleKapi(null));
            olayEkle(a + " uygun otopark bulamadı, yolda aramaya devam ediyor");
        }
        yonSec(a);
    }

    /** Park etmek isteyip hedefi olmayan araç kavşaktan geçerken yönetime yeniden sorar (yalnızca yakın otoparkları). */
    private void yoldaOtoparkAra(Arac a) {
        Otopark o = otoparkYonetimi.otoparkSec(a, YOLDA_ARAMA_MESAFESI);
        if (o != null) {
            a.setHedef(o);
            olayEkle(a + " yolda " + o.getAd() + " otoparkında yer buldu");
        }
    }

    private void otoparkIslemleri(Arac a, double dt) {
        if (a.getDurum() == AracDurumu.PARKA_GIRIYOR) {
            if (a.parkYolundaIlerle(dt)) {
                parkEttir(a, rastgeleSure(PARK_SURESI_EN_AZ, PARK_SURESI_EN_FAZLA));
            }
        } else if (a.getDurum() == AracDurumu.PARKTA) {
            if (!elektrikKesik && a instanceof ElektrikliOtomobil e && sarjYerindeMi(e)) {
                e.sarjOl(dt);
            }
            boolean sureDoldu = a.parkSuresiniAzalt(dt);
            Ziyaret z = a.getZiyaret();
            if (z != null) {
                z.ilerlet(dt);
            }
            if (sureDoldu && (z == null || z.getAsama() == ZiyaretAsamasi.BITTI)     // inenler dönmeden gidilmez
                    && !a.getHedefOtopark().cikanVarMi()) {
                a.setZiyaret(null);
                a.parktanCikmayaBasla();
            }
        } else if (a.getDurum() == AracDurumu.PARKTAN_CIKIYOR) {
            Otopark o = a.getHedefOtopark();
            Serit s = o.getSerit();
            double on = o.cikisKonumu() + a.getUzunluk() / 2;      // şeride çıkınca ön tamponunun yeri
            // girişte bekler; şeritte yer varsa, önü boşsa (arkadan gelen araç için CIKIS_PAYI kadar) ve acil araç yaklaşmıyorsa çıkar
            boolean yolaGirdi = a.parkYolundaKalan() < CIKIS_BEKLEME_UZAKLIGI;
            boolean yolAcik = yolaGirdi || s.yerVarMi(a.getUzunluk()) && s.bosMu(on - a.getUzunluk() - CIKIS_PAYI, on)
                    && !yolVerme.yolVermesiGerekir(s, on, a.getUzunluk());
            boolean girisePayiVar = a.parkYolundaKalan() - Arac.PARK_HIZI * dt > CIKIS_BEKLEME_UZAKLIGI;
            if ((yolAcik || girisePayiVar) && a.parkYolundaIlerle(dt)) {
                if (a instanceof ElektrikliOtomobil e && e.getAlinanEnerji() > 0) {
                    sarjiKaydet(e, o);
                }
                o.cik(a, sure);
                o.bildir(new Bildirim(a + " çıktı", false, sure));
                a.setHedef(rastgeleKapi(null));
                a.seriteGir(s, on);
                yonSec(a);
            }
        }
    }

    /** Araç yerine park etti: otoparkın yanında bina varsa içindekiler inip oraya gider. */
    private void parkEttir(Arac a, double sure) {
        a.parkEt(sure);
        Otopark o = a.getHedefOtopark();
        if (o.getBina() != null && !a.getInsanlar().isEmpty()) {
            a.setZiyaret(new Ziyaret(a, o));
        }
    }

    private static boolean sarjYerindeMi(ElektrikliOtomobil e) {
        Otopark o = e.getHedefOtopark();
        return o.getYer(o.yerIndeksi(e)).getTip() == YerTipi.SARJ;
    }

    private void sarjiKaydet(ElektrikliOtomobil e, Otopark o) {
        SarjKaydi k = new SarjKaydi(e.toString(), o.getAd(), sure, e.getAlinanEnerji());
        sarjGunlugu.ekle(k);
        e.sarjBitti();
        olayEkle(String.format("%s %s otoparkında şarj oldu: %.1f kWh, %.0f ₺", e, o.getAd(), k.getEnerji(), k.getTutar()));
    }

    // ---------------- Kullanıcı komutları ----------------

    /** Yollar değişti (kapandı ya da açıldı): yoldaki bütün araçlar yön seçimini yeniler. */
    private void yonleriYenile() {
        for (Arac a : araclar) {
            if (a.getDurum() == AracDurumu.YOLDA) {
                yonSec(a);
            }
        }
    }

    /** Yolu kapatır ya da açar (yol çalışması varsa bitirir). */
    public void yolDurumDegistir(Yol y) {
        y.setKapali(!y.isKapali());
        olayEkle(y.getAd() + " yolu " + (y.isKapali() ? "kapatıldı" : "açıldı"));
        yonleriYenile();
    }

    /** Yolda, kalanSure sonunda kendiliğinden biten bir çalışma başlatır; o süre yol kapalıdır. */
    public void yolCalismasiBaslat(Yol y, double kalanSure) {
        y.calismaBaslat(kalanSure);
        olayEkle(y.getAd() + " yolunda çalışma başladı");
        yonleriYenile();
    }

    /** Otoparkı kapatır ya da açar; kapanınca oraya giden araçlar başka otoparka yönlendirilir. */
    public void otoparkDurumDegistir(Otopark o) {
        o.setKapali(!o.isKapali());
        olayEkle(o.getAd() + " otoparkı " + (o.isKapali() ? "kapatıldı" : "açıldı"));
        o.bildir(new Bildirim(o.isKapali() ? "Otopark kapatıldı" : "Otopark açıldı", o.isKapali(), sure));
        if (o.isKapali()) {
            for (Arac a : new ArrayList<>(araclar)) {
                if (a.getDurum() == AracDurumu.YOLDA && a.getHedefOtopark() == o) {
                    baskaOtoparkaYonlendir(a, o);
                }
            }
        }
    }

    public void setAkilliTrafik(boolean akilli) {
        akilliTrafik = akilli;
        for (Kavsak k : harita.getKavsaklar()) {
            k.setKontrolcu(akilli ? akilliKontrol : sabitKontrol);
        }
        harita.setYogunlugaGoreRota(akilli);
    }

    /** Şehrin elektriğini keser ya da verir: kesikken ışıklar söner, kavşakta ilk duran ilk geçer. */
    public void setElektrikKesik(boolean kesik) {
        elektrikKesik = kesik;
        for (Kavsak k : harita.getKavsaklar()) {
            k.setElektrikKesik(kesik);
        }
        olayEkle(kesik ? "Elektrik kesildi, ışıklar söndü" : "Elektrik geldi, ışıklar yandı");
    }

    public void setAkilliOtopark(boolean akilli) {
        otoparkYonetimi.setAkilli(akilli);
    }

    /** Kullanıcı bu aracın hedefini değiştirebilir mi? Yalnızca yolda giden otomobiller için. */
    public boolean hedefiDegisebilirMi(Arac a) {
        return a instanceof Otomobil && a.getDurum() == AracDurumu.YOLDA && !a.isKazali();
    }

    /**
     * Kullanıcının seçtiği yeni hedef: bir kapı ya da otopark. Otopark kapalıysa ya da (akıllı modda) araca ayrılacak
     * yer yoksa false döner, araç eski hedefine gider. Klasik modda doluluğa bakılmaz, araç gidip görür.
     */
    public boolean hedefDegistir(Arac a, Hedef yeni) {
        if (yeni instanceof Otopark o && (o.isKapali() || !a.odeyebilirMi(o.ucretFor(a)) || isAkilliOtopark() && !o.rezerveEt(a))) {
            return false;
        }
        Otopark eski = a.getHedefOtopark();
        if (eski != null && eski != yeni) {
            eski.rezervasyonIptal(a);
        }
        a.setParkEtmekIstiyor(yeni instanceof Otopark);
        a.setHedef(yeni);
        yonSec(a);
        olayEkle(a + " için yeni hedef: " + yeni.getAd());
        return true;
    }

    /** Geçide karşıya geçmek isteyen bir yaya gelir (kendiliğinden ya da kullanıcı geçide tıklayınca). */
    public void yayaEkle(YayaGecidi g) {
        Eylem e = gununEylemi();
        g.yayaGeldi(new Insan(rastgele, e == Eylem.GEZIYOR ? Eylem.PARKA_GIDIYOR : e));
    }

    /** Takvimi bir saat ileri alır (yoğun saati beklemeden görmek için); araçlar yerinde kalır. */
    public void saatiIleriAl() {
        sure += Takvim.BIR_SAAT;
    }

    public void setHava(HavaDurumu hava) {
        if (hava != this.hava) {
            olayEkle("Hava: " + hava.getAd());
        }
        this.hava = hava;
    }

    public void setYogunluk(double yogunluk) {
        this.yogunluk = yogunluk;
    }

    /** Tıklanan noktaya en yakın, haritada görünen araç (ARAC_SECME_UZAKLIGI içinde); yoksa null. */
    public Arac aracBul(Nokta p) {
        Arac enYakin = null;
        double enKisa = ARAC_SECME_UZAKLIGI;
        for (Arac a : araclar) {
            double d = a.getMerkez().uzaklik(p);
            if (d < enKisa && !a.ustKattaMi()) {
                enKisa = d;
                enYakin = a;
            }
        }
        return enYakin;
    }

    /** Haritada görünen bütün insanlar: parktakiler, yaya geçidindekiler ve araçtan inip yürüyenler. */
    public List<Insan> gorunenInsanlar() {
        List<Insan> hepsi = new ArrayList<>();
        if (harita.getPark() != null) {
            hepsi.addAll(harita.getPark().getInsanlar());
        }
        for (YayaGecidi g : harita.getYayaGecitleri()) {
            hepsi.addAll(g.getBekleyenler());
            hepsi.addAll(g.getGecenler());
        }
        for (Arac a : araclar) {
            if (a.getZiyaret() != null) {
                for (Insan i : a.getZiyaret().getInsanlar()) {
                    if (i.getKonum() != null) {
                        hepsi.add(i);
                    }
                }
            }
        }
        return hepsi;
    }

    /** Tıklanan noktaya en yakın insan (INSAN_SECME_UZAKLIGI içinde); yoksa null. */
    public Insan insanBul(Nokta p) {
        Insan enYakin = null;
        double enKisa = INSAN_SECME_UZAKLIGI;
        for (Insan i : gorunenInsanlar()) {
            double d = i.getKonum().uzaklik(p);
            if (d < enKisa) {
                enKisa = d;
                enYakin = i;
            }
        }
        return enYakin;
    }

    // ---------------- Kayıttan geri yükleme (KayitYoneticisi kullanır) ----------------

    public void setSure(double sure) {
        this.sure = sure;
        gun = Takvim.an(sure).toLocalDate();
    }

    public void istatistigiYukle(Istatistik istatistik) {
        this.istatistik = istatistik;
    }

    public void sonrakiIdYukle(int id) {
        sonrakiId = id;
    }

    /** Kayıtta araç taşıyarak çıkışa giden çekiciyi yoluna koyar. Şehre yeniden girmiş sayılmaz. */
    public void cekiciyiYukle(int id, Serit s, double konum, SehirGirisi kapi, Arac yuk) {
        Cekici c = new Cekici(id);
        c.yukle(yuk);
        c.setHedef(kapi);
        insanlariBindir(c);
        c.seriteGir(s, Math.max(konum, 0));       // kavşak ortasında kaydedildiyse şeridin başından sürer
        araclar.add(c);
        yonSec(c);
    }

    /** Kayıtta otoparkta görünen otomobili yerine koyar (kalan park süresi rastgele). Öyle bir yer yoksa ya da doluysa false. */
    public boolean parktakiAraciYukle(Otopark o, int yer, Otomobil a, double giris, double ucret) {
        if (yer < 0 || yer >= o.getKapasite() || o.getYer(yer).getArac() != null) {
            return false;
        }
        a.setHedef(o);
        insanlariBindir(a);
        o.parktakiniYukle(a, yer, giris, ucret);
        parkEttir(a, rastgeleSure(YUKLENEN_PARK_SURESI_EN_AZ, YUKLENEN_PARK_SURESI_EN_FAZLA));
        araclar.add(a);
        return true;
    }

    public void otoparkDurumunuYukle(Otopark o, double gelir, boolean kapali) {
        o.setGelir(gelir);
        o.setKapali(kapali);
    }

    // ---------------- Yardımcılar ----------------

    /** enAz ile enFazla arasında rastgele bir süre. */
    private double rastgeleSure(double enAz, double enFazla) {
        return enAz + rastgele.nextDouble() * (enFazla - enAz);
    }

    private SehirGirisi rastgeleKapi(SehirGirisi haric) {
        List<SehirGirisi> kapilar = harita.getGirisler();
        SehirGirisi g;
        do {
            g = kapilar.get(rastgele.nextInt(kapilar.size()));
        } while (g == haric);
        return g;
    }

    private void olayEkle(String mesaj) {
        olaylar.addFirst(Takvim.saatYazisi(sure) + "  " + mesaj);
        if (olaylar.size() > OLAY_SAYISI) {
            olaylar.removeLast();
        }
    }

    /** Yolda neredeyse duran araç sayısı. */
    public int bekleyenAracSayisi() {
        int sayi = 0;
        for (Arac a : araclar) {
            if (a.getDurum() == AracDurumu.YOLDA && a.getHiz() < Arac.BEKLEME_HIZI) {
                sayi++;
            }
        }
        return sayi;
    }

    public Harita getHarita() { return harita; }
    public SarjGunlugu getSarjGunlugu() { return sarjGunlugu; }
    public Istatistik getIstatistik() { return istatistik; }
    public List<Arac> getAraclar() { return araclar; }
    public List<String> getOlaylar() { return olaylar; }
    public boolean isElektrikKesik() { return elektrikKesik; }
    public HavaDurumu getHava() { return hava; }
    public double getSure() { return sure; }
    public double getYogunluk() { return yogunluk; }
    /** Günün saatine göre şu anda dakikada şehre giren araç. */
    public double suAnkiYogunluk() { return yogunluk * Takvim.yogunlukCarpani(sure); }
    public boolean isAkilliTrafik() { return akilliTrafik; }
    public boolean isAkilliOtopark() { return otoparkYonetimi.isAkilli(); }
    public OtoparkYonetimi getOtoparkYonetimi() { return otoparkYonetimi; }
}
