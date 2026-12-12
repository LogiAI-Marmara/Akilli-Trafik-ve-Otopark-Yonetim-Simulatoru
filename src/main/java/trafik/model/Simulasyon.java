package trafik.model;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

/**
 * Bütün modeli bir arada tutar ve adim(dt) ile zamanı ilerletir.
 * Kullanıcının komutları (yol/otopark kapatma, mod değiştirme, ambulans) da buradan uygulanır.
 */
public class Simulasyon {
    /** Yeni araçların park etmek isteme olasılığı. */
    public static final double PARK_ISTEME_ORANI = 0.65;
    /** Yeşilde bu kadar saniye ilerleyemeyen araç başka yöne döner. */
    public static final double SIKISMA_SURESI = 15;
    /** Park eden aracın otoparkta kalma süresi bu aralıktan rastgele seçilir (sn). */
    public static final double PARK_SURESI_EN_AZ = 25;
    public static final double PARK_SURESI_EN_FAZLA = 55;
    /** Kayıttan yüklenen park etmiş araçların kalan süresi bu aralıktan seçilir (sn). */
    public static final double YUKLENEN_PARK_SURESI_EN_AZ = 5;
    public static final double YUKLENEN_PARK_SURESI_EN_FAZLA = 45;
    /** Otoparktan çıkan araç, girişin arkasında bu kadar boş yol yoksa şeride çıkmaz (arkadan gelen araç için). */
    public static final double CIKIS_PAYI = 40;
    /** Sıkışma sayılması için aracın durma çizgisine en fazla bu kadar uzak olması gerekir. */
    public static final double DURMA_CIZGISI_PAYI = 1;
    /**
     * Yolda otopark arayan araç yalnızca bu kadar yakındaki (yol boyunca) bir yeri alır. Yoksa uzaktaki araç,
     * boşalan yeri yakındaki araçtan önce kapar ve yer o gelene kadar boş bekler.
     */
    public static final double YOLDA_ARAMA_MESAFESI = 400;
    /** Aynı yoldaki ambulans bu kadar yaklaşınca otomobil kenara çekilir (aynı şeritte arkadan ya da karşıdan gelirken). */
    public static final double KENARA_CEKILME_MESAFESI = 120;
    /** Tıklanan noktaya bu kadar yakın araç seçilir. */
    public static final double ARAC_SECME_UZAKLIGI = 12;
    /** Panelde gösterilen son olay sayısı. */
    private static final int OLAY_SAYISI = 12;

    private final Harita harita;
    private final OtoparkYonetimi otoparkYonetimi;
    private Istatistik istatistik = new Istatistik();
    private final List<Arac> araclar = new ArrayList<>();
    private final Random rastgele;
    private final IsikKontrolcusu sabitKontrol = new SabitSureliKontrol();
    private final IsikKontrolcusu akilliKontrol = new AkilliKontrol();
    private final LinkedList<String> olaylar = new LinkedList<>();   // en yenisi başta

    private boolean akilliTrafik;
    private double sure = 0;
    private double yogunluk = 30;      // dakikada şehre giren araç
    private double uretimSayaci = 0;
    private int sonrakiId = 1;

    /** Örnek şehirle, her seferinde farklı rastgelelikle başlar. */
    public Simulasyon() {
        this(Harita.ornekSehir(new AkilliKontrol()), System.nanoTime());
    }

    /** Verilen harita ve rastgelelik tohumuyla başlar (testlerde aynı sonucu almak için). */
    public Simulasyon(Harita harita, long tohum) {
        this.harita = harita;
        this.rastgele = new Random(tohum);
        this.otoparkYonetimi = new OtoparkYonetimi(harita);
        setAkilliTrafik(true);
    }

    /** Simülasyonu dt saniye ilerletir. TASARIM.md bölüm 4. */
    public void adim(double dt) {
        sure += dt;

        uretimSayaci += dt * yogunluk / 60;
        while (uretimSayaci >= 1) {
            uretimSayaci -= 1;
            aracUret();
        }

        for (Kavsak k : harita.getKavsaklar()) {
            k.guncelle(dt);
        }

        for (Arac a : new ArrayList<>(araclar)) {
            if (a.getDurum() == AracDurumu.YOLDA) {
                yoldaIlerlet(a, dt);
            } else {
                otoparkIslemleri(a, dt);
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
        Otomobil a = new Otomobil(sonrakiId, rastgele);
        if (!sehreSok(a, giris)) {
            return;
        }
        if (rastgele.nextDouble() < PARK_ISTEME_ORANI) {
            a.setParkEtmekIstiyor(true);
            a.setHedefOtopark(otoparkYonetimi.otoparkSec(a));
            if (a.getHedefOtopark() == null) {
                olayEkle(a + " park etmek istiyor, uygun otopark yok, yolda arayacak");
            }
        }
        if (a.getHedefOtopark() == null) {
            a.setHedefGiris(rastgeleKapi(giris));
        }
        yonSec(a);
    }

    /** Aracı kapının şeridine koyar (yol kapalıysa, giriş doluysa ya da yolda ambulans varsa koymaz). Başarılıysa true. */
    private boolean sehreSok(Arac a, SehirGirisi giris) {
        Serit s = giris.getCikanSeritler().get(0);
        if (s.isKapali() || !s.bosMu(-a.getUzunluk(), 0) || yoldaAmbulansVar(s.getYol())) {
            return false;                             // ambulans o yoldan geçerken kapıdan araç girmez
        }
        sonrakiId++;
        a.seriteGir(s, 0);
        araclar.add(a);
        istatistik.aracGirdi();
        return true;
    }

    /**
     * Ambulansı rastgele bir kapıdan, ona en uzak kapıya gönderir. Gönderebildiyse true.
     * Şehirde aynı anda tek ambulans olur: karşılıklı gelen iki ambulans aynı orta çizgiden geçemez.
     */
    public boolean ambulansGonder() {
        if (ambulansYolda()) {
            return false;
        }
        List<SehirGirisi> kapilar = harita.getGirisler();
        int ilk = rastgele.nextInt(kapilar.size());
        for (int i = 0; i < kapilar.size(); i++) {
            SehirGirisi giris = kapilar.get((ilk + i) % kapilar.size());
            Ambulans a = new Ambulans(sonrakiId);
            if (sehreSok(a, giris)) {
                SehirGirisi hedef = giris;
                for (SehirGirisi g : kapilar) {
                    if (g.getKonum().uzaklik(giris.getKonum()) > hedef.getKonum().uzaklik(giris.getKonum())) {
                        hedef = g;
                    }
                }
                a.setHedefGiris(hedef);
                yonSec(a);
                olayEkle("Ambulans yola çıktı: " + giris.getAd() + " → " + hedef.getAd());
                return true;
            }
        }
        return false;
    }

    /** Bu yolun iki şeridinden birinde ambulans var mı? */
    private boolean yoldaAmbulansVar(Yol y) {
        for (Arac a : araclar) {
            if (a.oncelikliMi() && a.getDurum() == AracDurumu.YOLDA && a.getSerit().getYol() == y) {
                return true;
            }
        }
        return false;
    }

    /** Şehirde (yolda) bir ambulans var mı? */
    public boolean ambulansYolda() {
        for (Arac a : araclar) {
            if (a.oncelikliMi() && a.getDurum() == AracDurumu.YOLDA) {
                return true;
            }
        }
        return false;
    }

    // ---------------- Yoldaki araç ----------------

    private void yoldaIlerlet(Arac a, double dt) {
        Serit s = a.getSerit();
        sikismayiCoz(a);
        boolean arkadanAmbulans = false;
        if (a.oncelikliMi()) {
            a.kenarKaymasiniGuncelle(dt, ambulansOrtadaKalmali(a));
        } else {
            arkadanAmbulans = arkadanAmbulansGeliyor(a);
            a.kenarKaymasiniGuncelle(dt, arkadanAmbulans || karsidanAmbulansGeliyor(a));
        }
        // arkadan ambulans gelen araç kenarda durur; karşıdan gelen ambulansa yol veren araç kenardan yavaşça devam eder
        a.ilerle(dt, arkadanAmbulans ? 0 : boslukHesapla(a));
        if (a.oncelikliMi()) {
            // kenara çekilen aracın yanından geçen ambulans onun önüne çıkar: şeritteki sırası yeniden dizilir
            s.aracCikar(a);
            s.aracEkle(a);
        }

        Otopark o = a.getHedefOtopark();
        if (a.otoparkOnunde(o) && a.getKonum() >= o.getKonum() - Arac.OTOPARK_VARIS_PAYI) {
            parkEtmeyiDene(a, o);
        } else if (a.getKonum() >= s.getUzunluk() && !arkadanAmbulans && s.getBitis().gecisIzniVar(s, a)) {
            // durma çizgisine tam gelmek geçmek demek değildir: izin de olmalı; ambulansa yol veren araç önce onu bekler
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
     * öncüye kadar, otopark girişine kadar,
     * geçiş izni yoksa durma çizgisine kadar.
     */
    double boslukHesapla(Arac a) {
        Serit s = a.getSerit();
        double bosluk = Double.MAX_VALUE;

        Arac on = s.ondekiArac(a);
        // ortaya geçmiş ambulans, tam kenara çekilmiş araçları engel saymaz
        while (on != null && a.oncelikliMi() && a.getKenarKaymasi() >= 1 && !on.oncelikliMi() && on.getKenarKaymasi() >= 1) {
            on = s.ondekiArac(on);
        }
        if (on != null) {
            bosluk = on.getKonum() - on.getUzunluk() - Serit.GUVENLI_MESAFE - a.getKonum();
        } else if (a.getSonrakiSerit() != null && a.getSonrakiSerit().sonArac() != null) {
            Serit sonraki = a.getSonrakiSerit();
            Arac son = sonraki.sonArac();
            bosluk = (s.getUzunluk() - a.getKonum()) + s.gecisUzunlugu(sonraki)
                    + (son.getKonum() - son.getUzunluk()) - Serit.GUVENLI_MESAFE;
        }
        bosluk = Math.min(bosluk, kavsaktakiOncuyeBosluk(a));

        Otopark o = a.getHedefOtopark();
        if (a.otoparkOnunde(o)) {
            bosluk = Math.min(bosluk, o.getKonum() - a.getKonum());
        }

        if (!s.getBitis().gecisIzniVar(s, a)) {
            bosluk = Math.min(bosluk, s.getUzunluk() - a.getKonum());
        }
        return bosluk;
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
                || oncu.getKonum() >= oncu.getUzunluk()) {
            return Double.MAX_VALUE;           // öncü yok, park etti, başka kavşağa geçti ya da kavşaktan çıktı
        }
        double onunOnu = oncu.getKonum() + oncu.getGecisUzunlugu();
        if (onunOnu <= benimOnum) {
            return Double.MAX_VALUE;           // önümde değil (ör. bir tur atıp aynı şeritten yeniden girdim)
        }
        // yana kaymış araç (ortadaki ambulans) dönerken köşeyi farklı keser: kayması kadar fazladan pay bırakır
        double yanPayi = a.getKenarKaymasi() * Math.abs(a.kenarKaydirmasi());
        return onunOnu - oncu.getUzunluk() - benimOnum - Serit.GUVENLI_MESAFE - yanPayi;
    }

    /**
     * Aracın rotasını hesaplar: hedefine (otoparka ya da kapıya) giden en kısa şerit dizisi.
     * Araç kavşakta rotanın ilk şeridine geçer. Araç bir şeride girince ve yollar değişince çağrılır.
     */
    void yonSec(Arac a) {
        Serit s = a.getSerit();
        a.setRota(List.of());
        if (s.getBitis() instanceof SehirGirisi) {
            return;                                   // şeridin sonunda şehirden çıkacak
        }
        Otopark o = a.getHedefOtopark();
        if (a.otoparkOnunde(o)) {
            return;                                   // otopark bu şeritte, önünde
        }
        List<Serit> rota = hedefeRota(a, s);
        if (rota != null) {
            a.setRota(rota);
            return;
        }
        if (o != null) {
            baskaOtoparkaYonlendir(a, o);             // otoparka yol kalmadı (yol kapalı)
            return;
        }
        // hedef kapıya yol kalmadı: yolu olan başka bir kapı seç
        for (SehirGirisi g : harita.getGirisler()) {
            rota = harita.rotaBul(s, g);
            if (rota != null) {
                a.setHedefGiris(g);
                a.setRota(rota);
                return;
            }
        }
        // hiçbir kapıya yol yok: açık herhangi bir yöne dön
        List<Serit> acik = new ArrayList<>();
        for (Serit d : harita.devamSeritleri(s)) {
            if (!d.isKapali()) {
                acik.add(d);
            }
        }
        if (!acik.isEmpty()) {
            a.setRota(List.of(acik.get(rastgele.nextInt(acik.size()))));
        }
    }

    /** Başlangıç şeridinin sonundan aracın hedefine (otoparkına, yoksa kapısına) en kısa rota; yol yoksa null. */
    private List<Serit> hedefeRota(Arac a, Serit baslangic) {
        if (a.getHedefOtopark() != null) {
            return harita.rotaBul(baslangic, a.getHedefOtopark());
        }
        return harita.rotaBul(baslangic, a.getHedefGiris());
    }

    /**
     * Aynı şeritte arkadan ambulans geliyor mu? Ambulans şeride girmişse, KENARA_CEKILME_MESAFESI içindeyse ve arka tamponu
     * henüz aracın önünü geçmediyse evet: araç kenara çekilip durur. Kavşağın içindeki araç (konum < 0) çekilmez, önce kavşaktan çıkar.
     */
    private boolean arkadanAmbulansGeliyor(Arac c) {
        if (c.getKonum() < 0) {
            return false;
        }
        Serit s = c.getSerit();
        for (Arac a : s.getAraclar()) {
            // ambulans kavşaktan şeride girmiş olmalı: kavşakta durursa ortaya kayamaz, araç da onu sonsuza kadar bekler
            if (a.oncelikliMi() && a.getKonum() >= 0 && a.getKonum() - a.getUzunluk() < c.getKonum()
                    && c.getKonum() - a.getKonum() <= KENARA_CEKILME_MESAFESI) {
                return true;
            }
        }
        // ambulans bu şeritten kavşağa girdiyse arka tamponu hâlâ aracın yanında olabilir: geçene kadar kenarda kal
        Arac son = s.getKavsagaSonGiren();
        if (son != null && son.oncelikliMi() && son.getDurum() == AracDurumu.YOLDA && son.getGecisEskiSerit() == s) {
            double arkaTampon = s.getUzunluk() + son.getKonum() + son.getGecisUzunlugu() - son.getUzunluk();
            return arkaTampon < c.getKonum();
        }
        return false;
    }

    /**
     * Karşı şeritten (aynı yolun öbür yönünden) ambulans geliyor mu? Ambulansın ön ve arka tamponu bu şeridin
     * konumuna çevrilir (iki şerit aynı uzunlukta, yönleri ters). Yaklaşıyorsa ve henüz yanından geçmediyse evet.
     * Bu araç durmadığı için kavşağın içindeyken de kenara kaymaya başlar (kavşak çıkışında bekleyen ambulansa değmez).
     */
    private boolean karsidanAmbulansGeliyor(Arac c) {
        Serit s = c.getSerit();
        for (Arac a : araclar) {
            if (!a.oncelikliMi() || a.getDurum() != AracDurumu.YOLDA
                    || a.getSerit() == s || a.getSerit().getYol() != s.getYol()) {
                continue;
            }
            double onTampon = s.getUzunluk() - a.getKonum();
            double arkaTampon = onTampon + a.getUzunluk();
            if (arkaTampon > c.getKonum() - c.getUzunluk() && onTampon - c.getKonum() <= KENARA_CEKILME_MESAFESI) {
                return true;
            }
        }
        return false;
    }

    /**
     * Ambulans yolun ortasına kaymalı mı? Yolunda (iki şeritte) kenara çekilmiş ya da çekilen bir araç varsa evet.
     * Kavşağın içinde (konum < 0) kenara çekilen araç olmaz; ambulans arka tamponu eski şeritten çıkınca şerit ortasına döner,
     * böylece kavşakta başka yöne dönenlere değmez.
     */
    private boolean ambulansOrtadaKalmali(Arac ambulans) {
        if (ambulans.getKonum() < 0) {
            // arka tamponu eski şeritten çıkana kadar ortada kalır (orada kenara çekilmiş araçlar olabilir)
            return ambulans.getKonum() - ambulans.getUzunluk() + ambulans.getGecisUzunlugu() < 0 && ambulans.getKenarKaymasi() > 0;
        }
        for (Arac c : araclar) {
            // ambulansın kendisi sayılmaz: ortaya kayarken kendi "kenarda" bayrağı da açıktır
            if (!c.oncelikliMi() && c.isKenarda() && c.getDurum() == AracDurumu.YOLDA
                    && c.getSerit().getYol() == ambulans.getSerit().getYol()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Sıkışma çözümü: durma çizgisinde yeşil ışıkta SIKISMA_SURESI'nden uzun bekleyen araç, gideceği şerit
     * doluysa yer olan başka bir şeride döner (gerekirse U dönüşü). Yoksa bir bloğu çevreleyen dolu şeritler
     * birbirini sonsuza kadar bekleyebilir. Rota, dönülen şeritten hedefe devam eder.
     */
    private void sikismayiCoz(Arac a) {
        Serit s = a.getSerit();
        if (a.getDurusSuresi() < SIKISMA_SURESI || a.getKonum() < s.getUzunluk() - DURMA_CIZGISI_PAYI
                || !(s.getBitis() instanceof Kavsak kavsak) || kavsak.isikRengi(s) != IsikRengi.YESIL) {
            return;
        }
        Serit sonraki = a.getSonrakiSerit();
        if (sonraki != null && sonraki.yerVarMi(a.getUzunluk())) {
            return;
        }
        Serit secilen = null;
        for (Serit d : kavsak.getCikanSeritler()) {
            if (d != sonraki && !d.isKapali() && d.yerVarMi(a.getUzunluk())) {
                // U dönüşünü yalnızca başka seçenek yoksa kullan
                if (secilen == null || secilen.getBitis() == s.getBaslangic()) {
                    secilen = d;
                }
            }
        }
        if (secilen != null) {
            List<Serit> yeniRota = new ArrayList<>();
            yeniRota.add(secilen);
            List<Serit> devam = hedefeRota(a, secilen);
            if (devam != null) {
                yeniRota.addAll(devam);
            }
            a.setRota(yeniRota);
            olayEkle(a + " sıkıştı, " + secilen + " yönüne döndü");
        }
    }

    // ---------------- Otopark ----------------

    private void parkEtmeyiDene(Arac a, Otopark o) {
        try {
            double ucret = o.parkEt(a);
            a.parkaGir();
            istatistik.parkEdildi(ucret);
        } catch (OtoparkDoluHatasi hata) {
            o.geriCevirdi(sure);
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
        a.setHedefOtopark(yeni);
        if (yeni == null) {
            a.setHedefGiris(rastgeleKapi(null));
            olayEkle(a + " uygun otopark bulamadı, yolda aramaya devam ediyor");
        }
        yonSec(a);
    }

    /** Park etmek isteyip hedefi olmayan araç kavşaktan geçerken yönetime yeniden sorar (yalnızca yakın otoparkları). */
    private void yoldaOtoparkAra(Arac a) {
        Otopark o = otoparkYonetimi.otoparkSec(a, YOLDA_ARAMA_MESAFESI);
        if (o != null) {
            a.setHedefOtopark(o);
            olayEkle(a + " yolda " + o.getAd() + " otoparkında yer buldu");
        }
    }

    private void otoparkIslemleri(Arac a, double dt) {
        if (a.getDurum() == AracDurumu.PARKA_GIRIYOR) {
            if (a.kaymayiIlerlet(dt)) {
                a.parkEt(rastgeleSure(PARK_SURESI_EN_AZ, PARK_SURESI_EN_FAZLA));
            }
        } else if (a.getDurum() == AracDurumu.PARKTA) {
            if (a.parkSuresiniAzalt(dt)) {
                a.parktanCikmayaBasla(rastgeleKapi(null));
            }
        } else if (a.getDurum() == AracDurumu.PARKTAN_CIKIYOR) {
            Otopark o = a.getHedefOtopark();
            Serit s = o.getSerit();
            // şeritte yer varsa, otopark önü boşsa (arkadan gelen araç için CIKIS_PAYI kadar) ve yoldan ambulans
            // geçmiyorsa (ambulansın yanına çıkıp kenara çekilmeye vakit bulamaz) şeride çık
            if (a.kaymayiIlerlet(dt) && s.yerVarMi(a.getUzunluk())
                    && s.bosMu(o.getKonum() - a.getUzunluk() - CIKIS_PAYI, o.getKonum()) && !yoldaAmbulansVar(s.getYol())) {
                o.cik(a);
                a.setHedefOtopark(null);
                a.seriteGir(s, o.getKonum());
                yonSec(a);
            }
        }
    }

    // ---------------- Kullanıcı komutları ----------------

    /** Yolu kapatır ya da açar; bütün araçlar yön seçimini yeniler. */
    public void yolDurumDegistir(Yol y) {
        y.setKapali(!y.isKapali());
        olayEkle(y.getAd() + " yolu " + (y.isKapali() ? "kapatıldı" : "açıldı"));
        for (Arac a : araclar) {
            if (a.getDurum() == AracDurumu.YOLDA) {
                yonSec(a);
            }
        }
    }

    /** Otoparkı kapatır ya da açar; kapanınca oraya giden araçlar başka otoparka yönlendirilir. */
    public void otoparkDurumDegistir(Otopark o) {
        o.setKapali(!o.isKapali());
        olayEkle(o.getAd() + " otoparkı " + (o.isKapali() ? "kapatıldı" : "açıldı"));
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

    public void setAkilliOtopark(boolean akilli) {
        otoparkYonetimi.setAkilli(akilli);
    }

    public void setYogunluk(double yogunluk) {
        this.yogunluk = yogunluk;
    }

    /** Tıklanan noktaya en yakın araç (ARAC_SECME_UZAKLIGI içinde); yoksa null. */
    public Arac aracBul(Nokta p) {
        Arac enYakin = null;
        double enKisa = ARAC_SECME_UZAKLIGI;
        for (Arac a : araclar) {
            double d = a.getMerkez().uzaklik(p);
            if (d < enKisa) {
                enKisa = d;
                enYakin = a;
            }
        }
        return enYakin;
    }

    // ---------------- Kayıttan geri yükleme (KayitYoneticisi kullanır) ----------------

    public void setSure(double sure) {
        this.sure = sure;
    }

    public void istatistigiYukle(Istatistik istatistik) {
        this.istatistik = istatistik;
    }

    /** Otoparkın kaydedilmiş durumunu kurar: 'dolu' kadar park etmiş otomobil yerleştirir (kalan park süresi rastgele). */
    public void otoparkDurumunuYukle(Otopark o, int dolu, double gelir, boolean kapali) {
        for (int i = 0; i < dolu && i < o.getKapasite(); i++) {
            Otomobil a = new Otomobil(sonrakiId++, rastgele);
            a.setHedefOtopark(o);
            try {
                o.parkEt(a);
            } catch (OtoparkDoluHatasi hata) {
                break;      // döngü kapasiteyi aşmadığı için olmaz
            }
            a.parkEt(rastgeleSure(YUKLENEN_PARK_SURESI_EN_AZ, YUKLENEN_PARK_SURESI_EN_FAZLA));
            araclar.add(a);
        }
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
        olaylar.addFirst(saatYazisi(sure) + "  " + mesaj);
        if (olaylar.size() > OLAY_SAYISI) {
            olaylar.removeLast();
        }
    }

    /** Saniyeyi "dd:ss" yazısına çevirir. */
    public static String saatYazisi(double saniye) {
        int s = (int) saniye;
        return String.format("%02d:%02d", s / 60, s % 60);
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
    public Istatistik getIstatistik() { return istatistik; }
    public List<Arac> getAraclar() { return araclar; }
    public List<String> getOlaylar() { return olaylar; }
    public double getSure() { return sure; }
    public double getYogunluk() { return yogunluk; }
    public boolean isAkilliTrafik() { return akilliTrafik; }
    public boolean isAkilliOtopark() { return otoparkYonetimi.isAkilli(); }
    public OtoparkYonetimi getOtoparkYonetimi() { return otoparkYonetimi; }
}
