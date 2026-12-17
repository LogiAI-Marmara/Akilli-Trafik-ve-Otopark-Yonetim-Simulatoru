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

import trafik.model.Harita;
import trafik.model.Istatistik;
import trafik.model.Otopark;
import trafik.model.Simulasyon;
import trafik.model.Yol;

/**
 * Simülasyonun durumunu düz metin dosyasına yazar ve geri okur. Her satır "anahtar=deger" biçimindedir.
 * Yoldaki araçlar kaydedilmez; ayarlar, istatistikler, kapalı yollar ve otoparkların durumu kaydedilir.
 */
public class KayitYoneticisi {
    private static final DateTimeFormatter TARIH_BICIMI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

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
        satirlar.add("yogunluk=" + sim.getYogunluk());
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
            satirlar.add("otopark=" + o.getAd() + ";" + o.parkEtmisAracSayisi() + ";" + o.getGelir() + ";" + o.isKapali());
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
            case "yogunluk" -> sim.setYogunluk(Double.parseDouble(deger));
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
                String[] p = parcala(deger, 4);
                Otopark o = harita.otoparkBul(p[0]);
                if (o == null) {
                    throw new KayitHatasi("bilinmeyen otopark: " + p[0]);
                }
                int dolu = Integer.parseInt(p[1]);
                if (dolu < 0 || dolu > o.getKapasite()) {
                    throw new KayitHatasi(o.getAd() + " için dolu yer sayısı geçersiz: " + dolu);
                }
                sim.otoparkDurumunuYukle(o, dolu, Double.parseDouble(p[2]), mantiksal(p[3]));
            }
            default -> throw new KayitHatasi("bilinmeyen anahtar: " + anahtar);
        }
    }

    private static Yol yolBul(Harita harita, String ad) throws KayitHatasi {
        Yol y = harita.yolBul(ad);
        if (y == null) {
            throw new KayitHatasi("bilinmeyen yol: " + ad);
        }
        return y;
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
