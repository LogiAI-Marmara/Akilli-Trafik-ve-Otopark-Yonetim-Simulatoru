package trafik.kayit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import trafik.model.Arac;
import trafik.model.Cekici;
import trafik.model.ElektrikliOtomobil;
import trafik.model.Harita;
import trafik.model.HavaDurumu;
import trafik.model.Istatistik;
import trafik.model.Otomobil;
import trafik.model.Otopark;
import trafik.model.OtoparkKaydi;
import trafik.model.SarjKaydi;
import trafik.model.SehirGirisi;
import trafik.model.Serit;
import trafik.model.Simulasyon;
import trafik.model.Yol;

/**
 * Simülasyonun durumunu düz metin dosyasına yazar ve geri okur. Her satır "anahtar=deger" biçimindedir.
 * Ayarlar, istatistikler, kapalı yollar, otoparkların durumu ve araç taşıyan çekiciler kaydedilir; yoldaki diğer araçlar kaydedilmez.
 */
public class KayitYoneticisi {
    private static final DateTimeFormatter TARIH_BICIMI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** Elektrikli olmayan aracın batarya alanına yazılan değer. */
    private static final String BATARYA_YOK = "yok";

    private final Random rastgele = new Random();   // yüklenen araçların rengi ve hızı kaydedilmez, yeniden seçilir
    private final Path dosya;
    private String sonKayitTarihi = "";

    public KayitYoneticisi(Path dosya) {
        this.dosya = dosya;
    }

    /** Kullanıcı klasöründeki varsayılan kayıt dosyası (paketlenmiş uygulamada da yazılabilir). */
    public static Path varsayilanDosya() {
        return Paths.get(System.getProperty("user.home"), ".akilli-trafik", "kayit.txt");
    }

    public void kaydet(Simulasyon sim) throws KayitHatasi {
        List<String> satirlar = new ArrayList<>();
        sonKayitTarihi = LocalDateTime.now().format(TARIH_BICIMI);
        satirlar.add("# Akilli Trafik ve Otopark Simulatoru kayit dosyasi");
        satirlar.add("kayitTarihi=" + sonKayitTarihi);
        satirlar.add("sure=" + sim.getSure());
        satirlar.add("sonrakiId=" + sim.getSonrakiId());
        satirlar.add("yogunluk=" + sim.getYogunluk());
        satirlar.add("hava=" + sim.getHava());
        satirlar.add("elektrikKesik=" + sim.isElektrikKesik());
        satirlar.add("akilliTrafik=" + sim.isAkilliTrafik());
        satirlar.add("akilliOtopark=" + sim.isAkilliOtopark());
        Istatistik i = sim.getIstatistik();
        satirlar.add("istatistik=" + i.getGiren() + ";" + i.getCikan() + ";" + i.getParkEden() + ";"
                + i.getParkBulamayan() + ";" + i.getYenidenYonlendirme() + ";" + i.getGelir() + ";"
                + i.getToplamBekleme() + ";" + i.getBeklemeOlculen());
        for (Yol y : sim.getHarita().getYollar()) {
            if (y.isCalismaVar()) {
                satirlar.add("yolCalismasi=" + y.getAd() + ";" + y.getCalismaKalanSure());
            } else if (y.isKapali()) {
                satirlar.add("kapaliYol=" + y.getAd());
            }
        }
        for (Otopark o : sim.getHarita().getOtoparklar()) {
            satirlar.add("otopark=" + o.getAd() + ";" + o.getGelir() + ";" + o.isKapali());
            for (Arac a : o.iceridekiAraclar()) {
                OtoparkKaydi k = o.kaydiBul(a);
                satirlar.add("parktaki=" + o.getAd() + ";" + o.yerIndeksi(a) + ";" + a.getId() + ";" + bataryaYazisi(a) + ";" + a.isEngelli() + ";"
                        + k.getGiris() + ";" + k.getUcret() + ";" + ((Otomobil) a).getBakiye());
            }
            for (OtoparkKaydi k : o.getDefter()) {
                if (!k.isIceride()) {
                    satirlar.add("otoparkKaydi=" + o.getAd() + ";" + k.getArac() + ";" + k.getGiris() + ";" + k.getCikis()
                            + ";" + k.getUcret());
                }
            }
        }
        for (Yol y : sim.getHarita().getYollar()) {
            cekicileriYaz(satirlar, y, "gidis", y.getGidis());
            cekicileriYaz(satirlar, y, "donus", y.getDonus());
        }
        for (SarjKaydi k : sim.getSarjGunlugu().getKayitlar()) {
            satirlar.add("sarj=" + k.getArac() + ";" + k.getOtopark() + ";" + k.getZaman() + ";" + k.getEnerji());
        }
        try {
            Files.createDirectories(dosya.getParent());
            Files.write(dosya, satirlar, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new KayitHatasi("Kayıt dosyası yazılamadı: " + dosya, e);
        }
    }

    /** Dosyadan yeni bir simülasyon kurar. Dosya yoksa ya da bozuksa KayitHatasi. */
    public Simulasyon yukle() throws KayitHatasi {
        List<String> satirlar;
        try {
            satirlar = Files.readAllLines(dosya, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new KayitHatasi("Henüz kayıt yok: " + dosya, e);
        } catch (IOException e) {
            throw new KayitHatasi("Kayıt dosyası okunamadı: " + dosya, e);
        }

        Simulasyon sim = new Simulasyon();
        for (int no = 1; no <= satirlar.size(); no++) {
            String satir = satirlar.get(no - 1).trim();
            if (satir.isEmpty() || satir.startsWith("#")) {
                continue;
            }
            int esittir = satir.indexOf('=');
            if (esittir < 0) {
                throw new KayitHatasi("Satır " + no + " bozuk ('=' yok): " + satir);
            }
            String anahtar = satir.substring(0, esittir);
            String deger = satir.substring(esittir + 1);
            try {
                satiriUygula(sim, anahtar, deger);
            } catch (NumberFormatException e) {
                throw new KayitHatasi("Satır " + no + " okunamadı (sayı bekleniyordu): " + satir, e);
            } catch (KayitHatasi e) {
                throw new KayitHatasi("Satır " + no + ": " + e.getMessage(), e);
            }
        }
        return sim;
    }

    private void satiriUygula(Simulasyon sim, String anahtar, String deger) throws KayitHatasi {
        Harita harita = sim.getHarita();
        switch (anahtar) {
            case "kayitTarihi" -> sonKayitTarihi = deger;
            case "sure" -> sim.setSure(Double.parseDouble(deger));
            case "sonrakiId" -> sim.sonrakiIdYukle(Integer.parseInt(deger));
            case "yogunluk" -> sim.setYogunluk(Double.parseDouble(deger));
            case "hava" -> sim.setHava(havaBul(deger));
            case "elektrikKesik" -> {
                if (mantiksal(deger)) {
                    sim.setElektrikKesik(true);
                }
            }
            case "akilliTrafik" -> sim.setAkilliTrafik(mantiksal(deger));
            case "akilliOtopark" -> sim.setAkilliOtopark(mantiksal(deger));
            case "istatistik" -> {
                String[] p = parcala(deger, 8);
                sim.istatistigiYukle(new Istatistik(Integer.parseInt(p[0]), Integer.parseInt(p[1]),
                        Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                        Double.parseDouble(p[5]), Double.parseDouble(p[6]), Integer.parseInt(p[7])));
            }
            case "kapaliYol" -> {
                Yol y = yolBul(harita, deger);
                if (!y.isKapali()) {
                    sim.yolDurumDegistir(y);
                }
            }
            case "yolCalismasi" -> {
                String[] p = parcala(deger, 2);
                sim.yolCalismasiBaslat(yolBul(harita, p[0]), Double.parseDouble(p[1]));
            }
            case "otopark" -> {
                String[] p = parcala(deger, 3);
                sim.otoparkDurumunuYukle(otoparkBul(harita, p[0]), Double.parseDouble(p[1]), mantiksal(p[2]));
            }
            case "parktaki" -> {
                // eski kayıtlarda son alan (bakiye) yoktur: o sürücü tam bakiyeyle yüklenir
                String[] p = deger.split(";").length == 8 ? parcala(deger, 8) : parcala(deger, 9);
                Otopark o = otoparkBul(harita, p[0]);
                Otomobil a = otomobilKur(Integer.parseInt(p[2]), p[3], Double.parseDouble(p[4]));
                a.setEngelli(mantiksal(p[5]));
                a.setBakiye(p.length == 9 ? Double.parseDouble(p[8]) : Otomobil.GUNLUK_BAKIYE);
                if (!sim.parktakiAraciYukle(o, Integer.parseInt(p[1]), a, Double.parseDouble(p[6]), Double.parseDouble(p[7]))) {
                    throw new KayitHatasi(o.getAd() + " otoparkında böyle boş bir yer yok: " + p[1]);
                }
            }
            case "otoparkKaydi" -> {
                String[] p = parcala(deger, 5);
                OtoparkKaydi k = new OtoparkKaydi(p[1], Double.parseDouble(p[2]), Double.parseDouble(p[4]));
                otoparkBul(harita, p[0]).kaydiYukle(k, Double.parseDouble(p[3]));
            }
            case "cekici" -> {
                String[] p = parcala(deger, 7);
                Yol y = yolBul(harita, p[1]);
                Serit s = p[2].equals("gidis") ? y.getGidis() : y.getDonus();
                Otomobil yuk = new Otomobil(Integer.parseInt(p[5]), p[6], Otomobil.EN_AZ_HIZ);
                sim.cekiciyiYukle(Integer.parseInt(p[0]), s, Double.parseDouble(p[3]), kapiBul(harita, p[4]), yuk);
            }
            case "sarj" -> {
                String[] p = parcala(deger, 4);
                sim.getSarjGunlugu().ekle(new SarjKaydi(p[0], p[1], Double.parseDouble(p[2]), Double.parseDouble(p[3])));
            }
            default -> throw new KayitHatasi("bilinmeyen anahtar: " + anahtar);
        }
    }

    /** Şeritte araç taşıyan çekiciler: "numara;yol;yön;konum;çıkacağı kapı;taşınanın numarası;taşınanın rengi". */
    private static void cekicileriYaz(List<String> satirlar, Yol y, String yon, Serit s) {
        for (Arac a : s.getAraclar()) {
            if (a instanceof Cekici c && c.getYuk() != null) {
                satirlar.add("cekici=" + c.getId() + ";" + y.getAd() + ";" + yon + ";" + c.getKonum() + ";"
                        + c.getHedef().getAd() + ";" + c.getYuk().getId() + ";" + c.getYuk().getRenk());
            }
        }
    }

    private static SehirGirisi kapiBul(Harita harita, String ad) throws KayitHatasi {
        for (SehirGirisi g : harita.getGirisler()) {
            if (g.getAd().equals(ad)) {
                return g;
            }
        }
        throw new KayitHatasi("bilinmeyen kapı: " + ad);
    }

    /** Elektrikli aracın bataryası ve bu parkta aldığı enerji; elektrikli değilse "yok;0". */
    private static String bataryaYazisi(Arac a) {
        if (a instanceof ElektrikliOtomobil e) {
            return e.getBatarya() + ";" + e.getAlinanEnerji();
        }
        return BATARYA_YOK + ";0";
    }

    private Otomobil otomobilKur(int id, String batarya, double alinanEnerji) {
        if (batarya.equals(BATARYA_YOK)) {
            return new Otomobil(id, rastgele);
        }
        return new ElektrikliOtomobil(id, rastgele, Double.parseDouble(batarya), alinanEnerji);
    }

    private static HavaDurumu havaBul(String ad) throws KayitHatasi {
        for (HavaDurumu h : HavaDurumu.values()) {
            if (h.name().equals(ad)) {
                return h;
            }
        }
        throw new KayitHatasi("bilinmeyen hava durumu: " + ad);
    }

    private static Yol yolBul(Harita harita, String ad) throws KayitHatasi {
        Yol y = harita.yolBul(ad);
        if (y == null) {
            throw new KayitHatasi("bilinmeyen yol: " + ad);
        }
        return y;
    }

    private static Otopark otoparkBul(Harita harita, String ad) throws KayitHatasi {
        Otopark o = harita.otoparkBul(ad);
        if (o == null) {
            throw new KayitHatasi("bilinmeyen otopark: " + ad);
        }
        return o;
    }

    private static String[] parcala(String deger, int beklenen) throws KayitHatasi {
        String[] parcalar = deger.split(";");
        if (parcalar.length != beklenen) {
            throw new KayitHatasi(beklenen + " değer bekleniyordu, " + parcalar.length + " bulundu");
        }
        return parcalar;
    }

    private static boolean mantiksal(String deger) throws KayitHatasi {
        if (deger.equals("true")) return true;
        if (deger.equals("false")) return false;
        throw new KayitHatasi("true/false bekleniyordu: " + deger);
    }

    public boolean kayitVarMi() {
        return Files.exists(dosya);
    }

    public String getSonKayitTarihi() { return sonKayitTarihi; }
    public Path getDosya() { return dosya; }
}
