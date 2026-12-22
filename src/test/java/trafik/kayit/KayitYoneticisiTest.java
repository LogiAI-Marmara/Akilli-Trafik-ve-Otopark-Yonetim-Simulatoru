package trafik.kayit;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import trafik.model.Cekici;
import trafik.model.ElektrikliOtomobil;
import trafik.model.HavaDurumu;
import trafik.model.Istatistik;
import trafik.model.Otomobil;
import trafik.model.Otopark;
import trafik.model.OtoparkKaydi;
import trafik.model.SarjKaydi;
import trafik.model.Simulasyon;

/** Kaydet/Yükle: kaydedilen her şey geri gelir; bozuk ya da olmayan dosya KayitHatasi verir. */
class KayitYoneticisiTest {

    @TempDir
    Path klasor;

    @Test
    void kaydedilenDurum_aynenGeriYuklenir() throws KayitHatasi {
        Simulasyon sim = new Simulasyon();
        sim.setSure(125.5);
        sim.setYogunluk(45);
        sim.setHava(HavaDurumu.KARLI);
        sim.setAkilliTrafik(false);
        sim.setAkilliOtopark(false);
        sim.istatistigiYukle(new Istatistik(10, 8, 5, 1, 2, 300, 40, 8));
        sim.yolDurumDegistir(sim.getHarita().yolBul("K6-K7"));
        sim.yolCalismasiBaslat(sim.getHarita().yolBul("K2-K3"), 40);
        Otopark merkez = sim.getHarita().otoparkBul("Merkez");
        Otomobil engelli = new Otomobil(41, new Random(1));
        engelli.setEngelli(true);
        sim.parktakiAraciYukle(merkez, 2, engelli, 100, 30);
        sim.parktakiAraciYukle(merkez, 0, new ElektrikliOtomobil(42, new Random(1), 40, 4), 110, 33);
        sim.getSarjGunlugu().ekle(new SarjKaydi("Elektrikli #39", "Park", 90, 20));
        merkez.kaydiYukle(new OtoparkKaydi("Otomobil #40", 60, 20), 95);
        sim.otoparkDurumunuYukle(merkez, 120, false);
        sim.sonrakiIdYukle(43);
        Otopark park = sim.getHarita().otoparkBul("Park");
        sim.otoparkDurumDegistir(park);

        KayitYoneticisi kayit = new KayitYoneticisi(klasor.resolve("alt/kayit.txt"));
        kayit.kaydet(sim);
        Simulasyon yuklenen = kayit.yukle();

        assertEquals(125.5, yuklenen.getSure());
        assertEquals(45, yuklenen.getYogunluk());
        assertEquals(HavaDurumu.KARLI, yuklenen.getHava());
        assertFalse(yuklenen.isAkilliTrafik());
        assertFalse(yuklenen.isAkilliOtopark());
        Istatistik i = yuklenen.getIstatistik();
        assertEquals(10, i.getGiren());
        assertEquals(8, i.getCikan());
        assertEquals(5, i.getParkEden());
        assertEquals(1, i.getParkBulamayan());
        assertEquals(2, i.getYenidenYonlendirme());
        assertEquals(300, i.getGelir());
        assertEquals(5.0, i.ortalamaBekleme());
        assertTrue(yuklenen.getHarita().yolBul("K6-K7").isKapali());
        assertFalse(yuklenen.getHarita().yolBul("K5-K6").isKapali());
        assertEquals(40, yuklenen.getHarita().yolBul("K2-K3").getCalismaKalanSure());
        Otopark merkez2 = yuklenen.getHarita().otoparkBul("Merkez");
        assertEquals(2, merkez2.iceridekiAraclar().size());
        assertEquals("Elektrikli #42", merkez2.getDefter().get(0).getArac(), "en son giren başta");
        assertEquals(110, merkez2.getDefter().get(0).getGiris());
        assertTrue(merkez2.getDefter().get(0).isIceride());
        ElektrikliOtomobil elektrikli = (ElektrikliOtomobil) merkez2.iceridekiAraclar().get(0);   // şarj yerleri başta
        assertEquals(40, elektrikli.getBatarya());
        assertEquals(4, elektrikli.getAlinanEnerji());
        assertTrue(merkez2.iceridekiAraclar().get(1).isEngelli());
        assertEquals(180, yuklenen.getSarjGunlugu().getKayitlar().get(0).getTutar(), "20 kWh x 9 ₺");
        assertEquals(95, merkez2.getDefter().get(2).getCikis());
        assertEquals(43, yuklenen.getSonrakiId());
        assertEquals(120, merkez2.getGelir());
        assertEquals(2, yuklenen.getAraclar().size(), "park etmiş araçlar simülasyona eklenir");
        assertTrue(yuklenen.getHarita().otoparkBul("Park").isKapali());
        assertFalse(merkez2.isKapali());
    }

    @Test
    void aracTasiyanCekici_kaydedilipYuklenir() throws Exception {
        Path dosya = klasor.resolve("cekici.txt");
        Files.write(dosya, List.of("sonrakiId=50", "cekici=12;K20-K21;gidis;100.0;Doğu 3;7;#ff0000"), StandardCharsets.UTF_8);
        KayitYoneticisi kayit = new KayitYoneticisi(dosya);
        Simulasyon sim = kayit.yukle();
        Cekici c = (Cekici) sim.getAraclar().get(0);
        assertEquals("Otomobil #7", c.getYuk().toString());
        assertEquals("#ff0000", c.getYuk().getRenk());
        assertEquals("Doğu 3", c.getHedef().getAd());
        assertEquals(0, sim.getIstatistik().getGiren(), "yeniden şehre girmiş sayılmaz");
        kayit.kaydet(sim);
        assertTrue(Files.readAllLines(dosya, StandardCharsets.UTF_8).contains("cekici=12;K20-K21;gidis;100.0;Doğu 3;7;#ff0000"));
    }

    @Test
    void bakiye_kaydedilipYuklenir_eskiKayittaTamdir() throws Exception {
        Path dosya = klasor.resolve("bakiye.txt");
        Files.write(dosya, List.of("parktaki=Merkez;4;61;yok;0;false;10.0;30.0;42.0", "parktaki=Merkez;5;62;yok;0;false;10.0;30.0"),
                StandardCharsets.UTF_8);
        KayitYoneticisi kayit = new KayitYoneticisi(dosya);
        Simulasyon sim = kayit.yukle();
        assertEquals(42, ((Otomobil) sim.getAraclar().get(0)).getBakiye());
        assertEquals(Otomobil.GUNLUK_BAKIYE, ((Otomobil) sim.getAraclar().get(1)).getBakiye());
        kayit.kaydet(sim);
        assertTrue(Files.readString(dosya).contains(";30.0;42.0"));
    }

    @Test
    void dosyaYoksa_KayitHatasi() {
        KayitYoneticisi kayit = new KayitYoneticisi(klasor.resolve("yok.txt"));
        assertFalse(kayit.kayitVarMi());
        KayitHatasi hata = assertThrows(KayitHatasi.class, kayit::yukle);
        assertTrue(hata.getMessage().contains("Henüz kayıt yok"));
    }

    @Test
    void sayiOlmayanDeger_satirNumarasiylaHataVerir() throws Exception {
        Path dosya = klasor.resolve("bozuk.txt");
        Files.write(dosya, List.of("# yorum", "sure=abc"), StandardCharsets.UTF_8);
        KayitHatasi hata = assertThrows(KayitHatasi.class, () -> new KayitYoneticisi(dosya).yukle());
        assertTrue(hata.getMessage().startsWith("Satır 2"), hata.getMessage());
    }

    @Test
    void bilinmeyenOtopark_veEksikDeger_hataVerir() throws Exception {
        Path dosya = klasor.resolve("bozuk.txt");
        Files.write(dosya, List.of("otopark=Yok;0.0;false"), StandardCharsets.UTF_8);
        assertThrows(KayitHatasi.class, () -> new KayitYoneticisi(dosya).yukle());

        Files.write(dosya, List.of("istatistik=1;2;3"), StandardCharsets.UTF_8);
        assertThrows(KayitHatasi.class, () -> new KayitYoneticisi(dosya).yukle());

        List<String> fazla = new ArrayList<>();
        for (int i = 0; i <= new Simulasyon().getHarita().otoparkBul("Merkez").getKapasite(); i++) {
            fazla.add("parktaki=Merkez;" + i + ";" + i + ";yok;0;false;0.0;20.0");
        }
        Files.write(dosya, fazla, StandardCharsets.UTF_8);
        assertThrows(KayitHatasi.class, () -> new KayitYoneticisi(dosya).yukle(), "kapasiteden fazla dolu yer");
    }
}
