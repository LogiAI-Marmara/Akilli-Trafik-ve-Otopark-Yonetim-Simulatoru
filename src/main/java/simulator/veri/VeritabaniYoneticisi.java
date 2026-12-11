package simulator.veri;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;

import simulator.model.Arac;
import simulator.model.Ayarlar;
import simulator.model.Kavsak;
import simulator.model.SimulasyonSonucu;

public class VeritabaniYoneticisi {
    private Connection baglanti;

    // Dosyaya bağlanır (klasör yoksa oluşturur) ve tabloları oluşturur.
    public VeritabaniYoneticisi(String dosyaYolu) throws VeriErisimException {
        try {
            Path klasor = Paths.get(dosyaYolu).getParent();
            if (klasor != null) {
                Files.createDirectories(klasor);
            }
            baglanti = DriverManager.getConnection("jdbc:sqlite:" + dosyaYolu);
            tablolariOlustur();
        } catch (IOException e) {
            throw new VeriErisimException("Veritabanı klasörü oluşturulamadı: " + dosyaYolu, e);
        } catch (SQLException e) {
            throw new VeriErisimException("Veritabanına bağlanılamadı: " + dosyaYolu, e);
        }
    }

    private void tablolariOlustur() throws SQLException {
        Statement st = baglanti.createStatement();
        try {
            st.execute("CREATE TABLE IF NOT EXISTS simulasyonlar ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "tarih TEXT NOT NULL, "
                    + "isik_tipi TEXT NOT NULL, "
                    + "seed INTEGER NOT NULL, "
                    + "otopark_sayisi INTEGER NOT NULL, "
                    + "park_yeri_sayisi INTEGER NOT NULL, "
                    + "yesil_suresi INTEGER NOT NULL, "
                    + "gecis_kapasitesi INTEGER NOT NULL, "
                    + "gelme_olasiligi REAL NOT NULL, "
                    + "min_park_suresi INTEGER NOT NULL, "
                    + "max_park_suresi INTEGER NOT NULL, "
                    + "toplam_adim INTEGER NOT NULL, "
                    + "gelen_arac INTEGER NOT NULL, "
                    + "park_eden INTEGER NOT NULL, "
                    + "geri_cevrilen INTEGER NOT NULL, "
                    + "toplam_gelir REAL NOT NULL, "
                    + "ortalama_bekleme REAL NOT NULL, "
                    + "ortalama_doluluk REAL NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS park_kayitlari ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "simulasyon_id INTEGER NOT NULL REFERENCES simulasyonlar(id), "
                    + "plaka TEXT NOT NULL, "
                    + "arac_tipi TEXT NOT NULL, "
                    + "otopark TEXT NOT NULL, "
                    + "giris_adimi INTEGER NOT NULL, "
                    + "cikis_adimi INTEGER, "
                    + "ucret REAL)");
            st.execute("CREATE TABLE IF NOT EXISTS ayarlar ("
                    + "id INTEGER PRIMARY KEY CHECK (id = 1), "
                    + "seed INTEGER NOT NULL, "
                    + "otopark_sayisi INTEGER NOT NULL, "
                    + "park_yeri_sayisi INTEGER NOT NULL, "
                    + "yesil_suresi INTEGER NOT NULL, "
                    + "gecis_kapasitesi INTEGER NOT NULL, "
                    + "gelme_olasiligi REAL NOT NULL, "
                    + "min_park_suresi INTEGER NOT NULL, "
                    + "max_park_suresi INTEGER NOT NULL, "
                    + "toplam_adim INTEGER NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS kavsaklar ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "ad TEXT NOT NULL, "
                    + "gelme_olasiligi REAL NOT NULL, "
                    + "sira INTEGER NOT NULL)");
        } finally {
            st.close();
        }
    }

    // Yeni kaydın id'sini döndürür.
    public int simulasyonKaydet(SimulasyonSonucu s, Ayarlar a) throws VeriErisimException {
        String sql = "INSERT INTO simulasyonlar (tarih, isik_tipi, seed, otopark_sayisi, park_yeri_sayisi, "
                + "yesil_suresi, gecis_kapasitesi, gelme_olasiligi, min_park_suresi, max_park_suresi, "
                + "toplam_adim, gelen_arac, park_eden, geri_cevrilen, toplam_gelir, ortalama_bekleme, "
                + "ortalama_doluluk) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            PreparedStatement ps = baglanti.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            try {
                ps.setString(1, s.getTarih());
                ps.setString(2, s.getIsikTipi());
                ps.setLong(3, a.getSeed());
                ps.setInt(4, a.getOtoparkSayisi());
                ps.setInt(5, a.getParkYeriSayisi());
                ps.setInt(6, a.getYesilSuresi());
                ps.setInt(7, a.getGecisKapasitesi());
                ps.setDouble(8, a.getGelmeOlasiligi());
                ps.setInt(9, a.getMinParkSuresi());
                ps.setInt(10, a.getMaxParkSuresi());
                ps.setInt(11, a.getToplamAdim());
                ps.setInt(12, s.getGelenArac());
                ps.setInt(13, s.getParkEden());
                ps.setInt(14, s.getGeriCevrilen());
                ps.setDouble(15, s.getToplamGelir());
                ps.setDouble(16, s.getOrtalamaBekleme());
                ps.setDouble(17, s.getOrtalamaDoluluk());
                ps.executeUpdate();
                ResultSet anahtarlar = ps.getGeneratedKeys();
                try {
                    anahtarlar.next();
                    return anahtarlar.getInt(1);
                } finally {
                    anahtarlar.close();
                }
            } finally {
                ps.close();
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Simülasyon sonucu kaydedilemedi.", e);
        }
    }

    // Bütün kayıtlar tek işlemde yazılır; biri başarısız olursa hiçbiri yazılmaz.
    public void parkKayitlariniKaydet(int simulasyonId, ArrayList<Arac> araclar) throws VeriErisimException {
        String sql = "INSERT INTO park_kayitlari (simulasyon_id, plaka, arac_tipi, otopark, giris_adimi, "
                + "cikis_adimi, ucret) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try {
            baglanti.setAutoCommit(false);
            try {
                PreparedStatement ps = baglanti.prepareStatement(sql);
                try {
                    for (int i = 0; i < araclar.size(); i++) {
                        Arac arac = araclar.get(i);
                        ps.setInt(1, simulasyonId);
                        ps.setString(2, arac.getPlaka());
                        ps.setString(3, arac.tipAdi());
                        ps.setString(4, arac.getOtoparkAdi());
                        ps.setInt(5, arac.getParkGirisAdimi());
                        if (arac.getParkCikisAdimi() == -1) {
                            ps.setNull(6, Types.INTEGER);
                            ps.setNull(7, Types.REAL);
                        } else {
                            ps.setInt(6, arac.getParkCikisAdimi());
                            ps.setDouble(7, arac.getOdenenUcret());
                        }
                        ps.executeUpdate();
                    }
                } finally {
                    ps.close();
                }
                baglanti.commit();
            } catch (SQLException e) {
                baglanti.rollback();
                throw e;
            } finally {
                baglanti.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Park kayıtları kaydedilemedi.", e);
        }
    }

    // En yeni kayıt en üstte.
    public ArrayList<SimulasyonSonucu> gecmisiGetir() throws VeriErisimException {
        ArrayList<SimulasyonSonucu> liste = new ArrayList<SimulasyonSonucu>();
        try {
            Statement st = baglanti.createStatement();
            try {
                ResultSet rs = st.executeQuery("SELECT id, tarih, isik_tipi, gelen_arac, park_eden, "
                        + "geri_cevrilen, toplam_gelir, ortalama_bekleme, ortalama_doluluk "
                        + "FROM simulasyonlar ORDER BY id DESC");
                while (rs.next()) {
                    liste.add(new SimulasyonSonucu(rs.getInt("id"), rs.getString("tarih"),
                            rs.getString("isik_tipi"), rs.getInt("gelen_arac"), rs.getInt("park_eden"),
                            rs.getInt("geri_cevrilen"), rs.getDouble("toplam_gelir"),
                            rs.getDouble("ortalama_bekleme"), rs.getDouble("ortalama_doluluk")));
                }
                rs.close();
            } finally {
                st.close();
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Geçmiş simülasyonlar okunamadı.", e);
        }
        return liste;
    }

    public ArrayList<ParkKaydi> parkKayitlariniGetir(int simulasyonId) throws VeriErisimException {
        ArrayList<ParkKaydi> liste = new ArrayList<ParkKaydi>();
        try {
            PreparedStatement ps = baglanti.prepareStatement("SELECT plaka, arac_tipi, otopark, giris_adimi, "
                    + "cikis_adimi, ucret FROM park_kayitlari WHERE simulasyon_id = ? ORDER BY id");
            try {
                ps.setInt(1, simulasyonId);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    Integer cikis = null;
                    Double ucret = null;
                    int cikisDeger = rs.getInt("cikis_adimi");
                    if (!rs.wasNull()) {
                        cikis = Integer.valueOf(cikisDeger);
                    }
                    double ucretDeger = rs.getDouble("ucret");
                    if (!rs.wasNull()) {
                        ucret = Double.valueOf(ucretDeger);
                    }
                    liste.add(new ParkKaydi(rs.getString("plaka"), rs.getString("arac_tipi"),
                            rs.getString("otopark"), rs.getInt("giris_adimi"), cikis, ucret));
                }
                rs.close();
            } finally {
                ps.close();
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Park kayıtları okunamadı.", e);
        }
        return liste;
    }

    // Tek satırlık tablo: son kullanılan ayarlar (id = 1).
    public void ayarlariKaydet(Ayarlar a) throws VeriErisimException {
        String sql = "INSERT OR REPLACE INTO ayarlar (id, seed, otopark_sayisi, park_yeri_sayisi, "
                + "yesil_suresi, gecis_kapasitesi, gelme_olasiligi, min_park_suresi, max_park_suresi, "
                + "toplam_adim) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            PreparedStatement ps = baglanti.prepareStatement(sql);
            try {
                ps.setLong(1, a.getSeed());
                ps.setInt(2, a.getOtoparkSayisi());
                ps.setInt(3, a.getParkYeriSayisi());
                ps.setInt(4, a.getYesilSuresi());
                ps.setInt(5, a.getGecisKapasitesi());
                ps.setDouble(6, a.getGelmeOlasiligi());
                ps.setInt(7, a.getMinParkSuresi());
                ps.setInt(8, a.getMaxParkSuresi());
                ps.setInt(9, a.getToplamAdim());
                ps.executeUpdate();
            } finally {
                ps.close();
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Ayarlar kaydedilemedi.", e);
        }
    }

    // Kayıt yoksa null döner.
    public Ayarlar sonAyarlariGetir() throws VeriErisimException {
        try {
            Statement st = baglanti.createStatement();
            try {
                ResultSet rs = st.executeQuery("SELECT seed, otopark_sayisi, park_yeri_sayisi, yesil_suresi, "
                        + "gecis_kapasitesi, gelme_olasiligi, min_park_suresi, max_park_suresi, toplam_adim "
                        + "FROM ayarlar WHERE id = 1");
                try {
                    if (!rs.next()) {
                        return null;
                    }
                    return new Ayarlar(rs.getLong("seed"), rs.getInt("otopark_sayisi"),
                            rs.getInt("park_yeri_sayisi"), rs.getInt("yesil_suresi"),
                            rs.getInt("gecis_kapasitesi"), rs.getDouble("gelme_olasiligi"),
                            rs.getInt("min_park_suresi"), rs.getInt("max_park_suresi"),
                            rs.getInt("toplam_adim"));
                } finally {
                    rs.close();
                }
            } finally {
                st.close();
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Son ayarlar okunamadı.", e);
        }
    }

    // Kullanıcının eklediği kavşakları yazar. Eski düzen silinir; hepsi tek işlemde yazılır.
    public void kavsaklariKaydet(ArrayList<Kavsak> kavsaklar) throws VeriErisimException {
        try {
            baglanti.setAutoCommit(false);
            try {
                Statement st = baglanti.createStatement();
                try {
                    st.executeUpdate("DELETE FROM kavsaklar");
                } finally {
                    st.close();
                }
                PreparedStatement ps = baglanti.prepareStatement(
                        "INSERT INTO kavsaklar (ad, gelme_olasiligi, sira) VALUES (?, ?, ?)");
                try {
                    for (int i = 0; i < kavsaklar.size(); i++) {
                        ps.setString(1, kavsaklar.get(i).getAd());
                        ps.setDouble(2, kavsaklar.get(i).getGelmeOlasiligi());
                        ps.setInt(3, i + 1);
                        ps.executeUpdate();
                    }
                } finally {
                    ps.close();
                }
                baglanti.commit();
            } catch (SQLException e) {
                baglanti.rollback();
                throw e;
            } finally {
                baglanti.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Kavşak düzeni kaydedilemedi.", e);
        }
    }

    // Kayıtlı kavşakları sıra numarasına göre döndürür; kayıt yoksa liste boştur.
    public ArrayList<KavsakKaydi> kavsaklariGetir() throws VeriErisimException {
        ArrayList<KavsakKaydi> liste = new ArrayList<KavsakKaydi>();
        try {
            Statement st = baglanti.createStatement();
            try {
                ResultSet rs = st.executeQuery("SELECT ad, gelme_olasiligi, sira FROM kavsaklar ORDER BY sira");
                while (rs.next()) {
                    liste.add(new KavsakKaydi(rs.getString("ad"), rs.getDouble("gelme_olasiligi"),
                            rs.getInt("sira")));
                }
                rs.close();
            } finally {
                st.close();
            }
        } catch (SQLException e) {
            throw new VeriErisimException("Kavşak düzeni okunamadı.", e);
        }
        return liste;
    }

    public void kapat() {
        try {
            baglanti.close();
        } catch (SQLException e) {
            // Kapatma sırasındaki hata kullanıcıyı ilgilendirmez.
        }
    }
}
