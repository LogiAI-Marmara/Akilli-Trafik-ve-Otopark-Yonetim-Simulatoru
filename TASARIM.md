# Akıllı Trafik ve Otopark Yönetim Simülatörü — Tasarım

Bu dosya projenin **bağlayıcı tasarımıdır**. Ekipteki herkes, kendisine verilen görevi sadece bu dosyaya bakarak koda dökebilmelidir.

- **Sabit olanlar:** sınıf adları, `public` metot imzaları, adım sırası, veritabanı şeması, ekran yerleşimi, ortak stil ve kurallar. Bunlar parçaların birbirine bağlandığı yerlerdir. Değiştirmek gerekirse önce ekip anlaşır, sonra bu dosya güncellenir, en son kod değişir.
- **Serbest olanlar:** metotların içinin nasıl yazılacağı, `private` yardımcı metotlar ve her bölümde **"Serbest alan"** diye ayrıca belirtilen kısımlar. Bunlar görevi yapan kişinin kararıdır.

Hocanın kuralları `PROJE_KURALLARI.md` dosyasındadır ve bölüm 1'de özetlenmiştir. Claude Code ile çalışırken uyulacak kurallar `CLAUDE.md` dosyasındadır.

---

## İçindekiler

1. Hocanın kuralları ve projede karşılıkları
2. Genel kurgu ve kademeler
3. Değişmeyecek temel kurallar
4. Kurulum ve proje yapısı
5. Kademe 1 — detaylı tasarım
   - 5.1 Senaryo
   - 5.2 Bir adımda olanlar
   - 5.3 Varsayılan ayarlar
   - 5.4 Araç ücretleri
   - 5.5 Model sınıfları
   - 5.6 Veritabanı
   - 5.7 Arayüz: sınıflar ve davranış
   - 5.8 Arayüz: wireframe
   - 5.9 Arayüz: ortak stil
   - 5.10 Test senaryoları
   - 5.11 Kademe 1 bitti sayılır, eğer
6. Kademe 2 — Akıllı sistem
7. Kademe 3 — Görsel cila
8. Kademe 4 — Kullanıcının kavşak eklemesi
9. Canlıya alma
10. İş bölümü ve çalışma düzeni
11. Doküman ve sunum

---

## 1. Hocanın kuralları ve projede karşılıkları

**Teslim edilecekler:** kaynak kod, proje dokümanı, sunum (her üye kendi kısmını anlatır), çalışan ve canlıya alınmış uygulama (indirme linki).

**Kod puanlaması:** 10 madde, her biri 10 puan. Hepsi **Kademe 1'de** karşılanır. Böylece proje hangi kademede kalırsa kalsın, kod tam puan alabilir.

| # | Kriter | Projede nerede |
|---|---|---|
| 1 | Veri saklama | SQLite veritabanı, `VeritabaniYoneticisi` (5.6) |
| 2 | En az 3 class | 20'den fazla sınıf |
| 3 | Inheritance | `Otomobil/Motosiklet/Kamyon extends Arac`; arayüzde `KavsakGorunumu/OtoparkGorunumu extends Pane` |
| 4 | Override / Overload | **Override:** `ucretHesapla`, `tipAdi`, `toString`. **Overload:** `adim()` / `adim(int n)`, `Ayarlar()` / `Ayarlar(...)`. K2'de `Simulasyon(...)` ve `Otopark(...)` constructor'ları |
| 5 | Constructor | Bütün sınıflarda |
| 6 | Abstract | `Arac` (abstract class ve abstract metotlar) |
| 7 | Interface | `IsikKontrolcusu`; uygulayan `SabitKontrolcu` (K2'de `AkilliKontrolcu`) |
| 8 | Encapsulation | Bütün model alanları `private`, erişim getter ve metotlarla |
| 9 | Arayüz | JavaFX ekranı (5.7–5.9) |
| 10 | Hata yakalama | Özel exception'lar: `OtoparkDoluException`, `VeriErisimException`. Ayrıca `IllegalArgumentException` (geçersiz ayar), `IllegalStateException` (biten simülasyon), `NumberFormatException` (hatalı giriş) ve bunları yakalayan try-catch blokları |

---

## 2. Genel kurgu ve kademeler

**Ne simüle ediliyor:**
- Araçlar rastgele zamanlarda kavşağa gelir. Işık kırmızıysa kuyrukta bekler, yeşil yandığında geçer.
- Kavşaktan geçen araç otoparka girmeye çalışır. Yer varsa belli bir süre park eder, çıkarken ücret öder. Yer yoksa geri çevrilir.
- "Akıllı" kısım, ışık sürelerinin trafiğe göre ayarlanması ve araçların uygun otoparka yönlendirilmesidir.
- Her simülasyonun sonucu ve park kayıtları veritabanına kaydedilir ve arayüzden incelenebilir.

| Kademe | İçerik | Durum |
|---|---|---|
| **K1 – Çekirdek** | 10 kod kriterinin tamamı: model, interface, SQLite, JavaFX ekranı, ortak stil, testler | **Zorunlu.** İlk teslim edilebilir sürüm |
| **K2 – Akıllı** | Akıllı ışık, ambulans, çoklu otopark ve yönlendirme, sabit/akıllı karşılaştırması | Hedef |
| **K3 – Görsel cila** | Animasyon, koyu tema, grafik, kaydırıcılar | Vakit kalırsa |
| **K4 – Kavşak ekleme** | Kullanıcı ekrana yeni, bağımsız kavşaklar ekler | Vakit kalırsa |
| **Canlıya alma** | Windows, Ubuntu ve Fedora paketleri, GitHub Releases | **Zorunlu.** En sonda yapılır; deneme K1 sonunda |

Her kademe bittiğinde proje çalışır ve teslim edilebilir durumdadır. Bir sonraki kademe öncekinin üstüne eklenir. Mevcut sınıflarda yalnızca bu dosyada yazan değişiklikler yapılır.

---

## 3. Değişmeyecek temel kurallar

1. **Model arayüzden bağımsızdır.** `simulator.model` paketindeki hiçbir sınıf JavaFX import etmez ve `System.out` kullanmaz. Model sadece değer döndürür. Ekrana yazmak ve çizmek `simulator.arayuz` paketinin işidir.
2. **Ekran durum tutmaz.** Görünüm sınıfları her adımda modeldeki güncel durumu okur ve kendini yeniden çizer.
3. **Zaman birimi "adım"dır.** Bütün süreler adım cinsindendir. Arayüzde gösterim için 1 adım = 5 dakika kabul edilir. Thread yazılmaz. Otomatik oynatma JavaFX `Timeline` ile yapılır.
4. **Tek `Random`, sabit seed.** Rastgelelik yalnızca `Simulasyon` içindeki tek `Random` nesnesinden gelir. `Math.random()` kullanılmaz. Aynı ayarlar ve aynı seed her zaman aynı sonucu verir.
5. **Global nesne yok.** `static` yalnızca `Arac` içindeki ID sayacında kullanılır.
6. **Sayılar koda gömülmez.** Simülasyon değerleri `Ayarlar` nesnesinden gelir. Araç tipine ait ücretler o sınıfta `private static final` sabit olarak durur.
7. **Görsel ayarlar merkezidir.** Bütün renkler, yazı tipleri, boşluklar ve kenarlıklar tek bir CSS dosyasında (`stil.css`) durur. Java kodunda renk ya da yazı tipi yazılmaz; kod yalnızca CSS sınıfı ekler (5.9).
8. **İsimlendirme:** Sınıf, metot ve değişken adları Türkçedir ama **Türkçe karakter içermez** (`Arac`, `kuyrukUzunlugu`, `gecisAdimi`). Kullanıcıya görünen metinler Türkçe karakterlidir ("Araç", "Geçiş").
9. **Kod ders seviyesindedir.** Kod ders slaytlarındaki yazım tarzına uyar. Derste görülmeyen yapılar kullanılmaz: Stream API, `record`, `Optional`, `var`, ok işaretli `switch` (`->`), text block, kendi generic sınıfını yazmak. Lambda yalnızca JavaFX olaylarında (buton tıklaması, `Timeline`) kullanılır. Yorumlar sadece anlamlı açıklama içerir. Hoca her satırı sorabilir; ekipte herkesin açıklayabileceği kod yazılır.
10. **`main` dalı her zaman derlenir ve çalışır.** Bozuk kod `main`'e girmez (10.2).

---

## 4. Kurulum ve proje yapısı

### 4.1 Araçlar

| Ne | Karar |
|---|---|
| İşletim sistemleri | Windows, Ubuntu, Fedora. Proje üçünde de aynı şekilde derlenir ve çalışır |
| Editör | Antigravity (ya da VS Code). Eklentiler: *Language Support for Java (Red Hat)*, *Debugger for Java*, *Maven for Java* |
| Yapay zekâ | Claude Code. Repodaki `CLAUDE.md` dosyasını otomatik okur |
| JDK | **JDK 21**. İçinde `jpackage` aracı da gelir |
| Derleme | **Maven**. Bilgisayarda kurulu olmalı; `mvn -v` çalışmalı |
| Bağımlılıklar | `org.openjfx:javafx-controls:21`, `org.xerial:sqlite-jdbc` (güncel sürüm). Başka dış kütüphane eklenmez |
| Maven eklentileri | `javafx-maven-plugin` (çalıştırma), `maven-shade-plugin` (tek jar paketleme, bölüm 9) |
| Kaynak kodlama | `pom.xml`'de `project.build.sourceEncoding = UTF-8` |
| Yazı tipi | **Inter**: açık lisanslı ve ücretsiz. Resmi kaynağından indirilen `Inter-Regular.ttf` ve `Inter-SemiBold.ttf` dosyaları projeye eklenir (5.9) |
| Sürüm kontrolü | Bu GitHub reposu |

**Çalıştırma:** `mvn javafx:run`

**Testler:** `simulator.TestSenaryolari` sınıfının `main` metodu çalıştırılır (5.10).

### 4.2 Windows ve Linux birlikte çalışırken

- **Dosya adı ile sınıf adı birebir aynı olmalı, büyük/küçük harf dahil.** Linux bu farkı ayırt eder, Windows ayırt etmez. Örneğin `Arac` sınıfı `arac.java` dosyasındaysa Windows'ta derlenir ama Linux'ta derlenmez.
- **Kodda sabit dosya yolu yazılmaz.** `C:\...` ya da `/home/...` gibi yollar kullanılmaz. Veritabanının yeri `System.getProperty("user.home")` ile bulunur (5.6). Yollar `java.nio.file.Paths.get(...)` ile birleştirilir.
- **Satır sonları:** Repoda `.gitattributes` dosyası bulunur. Bu dosya satır sonlarını herkes için aynı tutar. Böylece Windows'ta kaydedilen bir dosya Git'te "her satırı değişmiş" gibi görünmez.

### 4.3 Klasör yapısı (Kademe 1 sonu)

```
Akilli-Trafik-ve-Otopark-Yonetim-Simulatoru/
├── pom.xml
├── README.md
├── PROJE_KURALLARI.md
├── TASARIM.md                         (bu dosya)
├── CLAUDE.md
├── .gitattributes
└── src/main/
    ├── java/simulator/
    │   ├── model/
    │   │   ├── Arac.java                   (abstract)
    │   │   ├── Otomobil.java
    │   │   ├── Motosiklet.java
    │   │   ├── Kamyon.java
    │   │   ├── IsikKontrolcusu.java        (interface)
    │   │   ├── SabitKontrolcu.java
    │   │   ├── TrafikIsigi.java
    │   │   ├── Yol.java
    │   │   ├── Kavsak.java
    │   │   ├── ParkYeri.java
    │   │   ├── Otopark.java
    │   │   ├── OtoparkDoluException.java
    │   │   ├── Ayarlar.java
    │   │   ├── AdimRaporu.java
    │   │   ├── SimulasyonSonucu.java
    │   │   └── Simulasyon.java
    │   ├── veri/
    │   │   ├── VeritabaniYoneticisi.java
    │   │   ├── ParkKaydi.java
    │   │   ├── KavsakKaydi.java            (K4)
    │   │   └── VeriErisimException.java
    │   ├── arayuz/
    │   │   ├── Launcher.java
    │   │   ├── UygulamaFx.java
    │   │   ├── KavsakGorunumu.java
    │   │   ├── OtoparkGorunumu.java
    │   │   ├── GrafikGorunumu.java         (K3)
    │   │   └── GecmisGorunumu.java
    │   └── TestSenaryolari.java
    └── resources/simulator/arayuz/
        ├── stil.css
        ├── stil-koyu.css                   (K3)
        └── fonts/
            ├── Inter-Regular.ttf
            └── Inter-SemiBold.ttf
```

Paket ayrımı, kural 3.1'in kodda da görünmesini sağlar: `model` paketi `arayuz` paketinden habersizdir.

---

## 5. Kademe 1 — detaylı tasarım

### 5.1 Senaryo

- Bir **kavşak** var. Kesişen iki yön: **Kuzey-Güney (KG)** ve **Doğu-Batı (DB)**. Her yönün bir **yolu** ve o yolda bekleyen araçlardan oluşan bir **kuyruğu** var.
- Kavşaktaki **trafik ışığında** aynı anda yalnızca bir yön yeşil yanar. Yeşilin ne kadar süreceğine `IsikKontrolcusu` karar verir. K1'de bu `SabitKontrolcu`'dur ve süre her zaman 5 adımdır.
- Yeşil olan yönden her adımda en fazla 2 araç geçer.
- Geçen araç **otoparka** girmeye çalışır. Yer yoksa **geri çevrilir**. K1'de 1 otopark, 20 park yeri var.
- Park eden araç, gelirken rastgele belirlenen süre kadar (5–30 adım) kalır, sonra çıkar ve **ücret öder**.
- Simülasyon `toplamAdim` (100) adım sürer. Bitince sonucu ve park kayıtları veritabanına kaydedilir.

### 5.2 Bir adımda olanlar (sıra sabittir)

`Simulasyon.adim()` her çağrıldığında sırasıyla şunlar olur:

1. `adimNo` 1 artar.
2. **Otoparktan çıkış.** Her otoparkta süresi dolan araçlar çıkar. Süre dolma koşulu: `adimNo >= parkGirisAdimi + parkSuresi`. Ücret hesaplanır ve otoparkın gelirine eklenir.
3. **Yeni araç gelişi.** Her kavşak için önce KG, sonra DB yönünde:
   - `random.nextDouble() < gelmeOlasiligi` ise bir araç gelir.
   - Aracın tipi `random.nextDouble()` ile seçilir: `< 0.60` Otomobil, `< 0.85` Motosiklet, kalanı Kamyon.
   - Park süresi: `minParkSuresi + random.nextInt(maxParkSuresi - minParkSuresi + 1)`.
   - Araç o yönün kuyruğuna eklenir.
4. **Kavşak adımı.** Her kavşak için `kavsak.adim(adimNo)` çağrılır. Önce yeşil yönün kuyruğundan en fazla `gecisKapasitesi` kadar araç geçer, sonra ışık bir adım ilerler. Bu sırayla, yeşil süresi 5 ise o yön tam 5 adım boyunca geçiş yapar.
5. **Otoparka giriş.** Geçen her araç için:
   - `otoparkaGirerMi()` false dönerse (K2'deki ambulans) bu adım atlanır.
   - Değilse bir otopark seçilir. K1'de listede boş yeri olan ilk otopark seçilir; K2'de bu işi `YonlendirmeSistemi` yapar.
   - Seçilen otoparkta `aracGir` çağrılır.
   - Boş yer yoksa ya da `OtoparkDoluException` gelirse araç geri çevrilir.
6. Bu adımda olanlar bir `AdimRaporu` nesnesine yazılır ve döndürülür.

### 5.3 Varsayılan ayarlar

| Alan | Varsayılan | Geçerli aralık | Anlamı |
|---|---|---|---|
| `seed` | 42 | her `long` değer | Rastgelelik tohumu |
| `otoparkSayisi` | 1 | 1–5 | Otopark sayısı (K2'de artar) |
| `parkYeriSayisi` | 20 | 1–100 | **Her bir** otoparkın kapasitesi |
| `yesilSuresi` | 5 | 1–30 | Sabit kontrolcüde yeşil süresi (adım) |
| `gecisKapasitesi` | 2 | 1–10 | Yeşil yönden bir adımda geçebilecek en fazla araç |
| `gelmeOlasiligi` | 0.4 | 0.0–1.0 | Her yönde, her adımda araç gelme olasılığı |
| `minParkSuresi` | 5 | ≥ 1 | Park süresi alt sınırı (adım) |
| `maxParkSuresi` | 30 | ≥ `minParkSuresi` | Park süresi üst sınırı (adım) |
| `toplamAdim` | 100 | 10–1000 | Simülasyonun uzunluğu |

Bu değerlerle otopark ara sıra dolar. Böylece geri çevirme ve exception kodu da gerçekten çalışmış olur.

### 5.4 Araç ücretleri

| Tip | Formül (`sure` = park süresi, adım) | 10 adımda |
|---|---|---|
| Otomobil | `sure × 10` | 100 TL |
| Motosiklet | `sure × 5` | 50 TL |
| Kamyon | `50 + sure × 20` | 250 TL |

### 5.5 Model sınıfları (`simulator.model`)

Aşağıdaki `public` imzalar sabittir. Metotların içi ve `private` yardımcı metotlar serbesttir.

#### `Arac` (abstract)
```java
public abstract class Arac {
    private static int sayac = 0;
    private int id;
    private String plaka;            // "34 TRF " + id
    private int gelisAdimi;
    private int gecisAdimi = -1;     // -1 = henüz olmadı
    private int parkGirisAdimi = -1;
    private int parkCikisAdimi = -1;
    private int parkSuresi;
    private String otoparkAdi;       // park ettiği otopark; park etmediyse null
    private double odenenUcret;

    public Arac(int gelisAdimi, int parkSuresi)
    public static void sayaciSifirla()                 // her yeni Simulasyon'da çağrılır
    public abstract double ucretHesapla(int sure);
    public abstract String tipAdi();                   // "Otomobil", "Motosiklet", "Kamyon"
    public boolean oncelikliMi()     { return false; } // K2: Ambulans true döner
    public boolean otoparkaGirerMi() { return true; }  // K2: Ambulans false döner
    public String toString()                           // "Otomobil 34 TRF 7"
    // Bütün alanlar için getter.
    // Zaman alanları, otoparkAdi ve odenenUcret için setter.
}
```
`oncelikliMi` ve `otoparkaGirerMi` K1'de kullanılmasa da şimdiden yazılır. Böylece K2'de ambulans eklenirken `Arac`, `Yol` ve `Simulasyon`'un bu kısımları değişmez.

#### `Otomobil`, `Motosiklet`, `Kamyon` (extends `Arac`)
- Constructor: `public Otomobil(int gelisAdimi, int parkSuresi)`. İçinde `super(...)` çağrılır.
- `ucretHesapla` ve `tipAdi` metotlarını override eder (formüller 5.4'te).

#### `IsikKontrolcusu` (interface)
```java
public interface IsikKontrolcusu {
    int yesilSuresiBelirle(int yesilOlacakKuyruk, int kirmiziOlacakKuyruk);
    String ad();   // "Sabit" ya da "Akıllı"; veritabanına ve arayüze yazılır
}
```
Işık her yön değiştirdiğinde, yeni yeşil yönün ne kadar yeşil kalacağı bu metotla belirlenir.

#### `SabitKontrolcu` (implements `IsikKontrolcusu`)
- `public SabitKontrolcu(int sure)`
- Kuyruklara bakmaz, her zaman `sure` değerini döndürür. `ad()` → `"Sabit"`.

#### `TrafikIsigi`
```java
public TrafikIsigi(IsikKontrolcusu kontrolcu)
// başlangıçta KG yeşildir; süre kontrolcu.yesilSuresiBelirle(0, 0) ile alınır
public void adimIlerle(int kgKuyruk, int dbKuyruk)
// kalanSure 1 azalır; 0 olunca yön değişir ve yeni süre kontrolcüden alınır
public boolean kuzeyGuneyYesilMi()
public int getKalanSure()
public IsikKontrolcusu getKontrolcu()
```

#### `Yol`
```java
public Yol(String ad)                                    // "Kuzey-Güney", "Doğu-Batı"
public void aracEkle(Arac a)                             // oncelikliMi() true ise kuyruğun başına, değilse sonuna
public ArrayList<Arac> araclariGecir(int kapasite, int adim)
// kuyruğun başından en fazla kapasite kadar aracı çıkarır,
// gecisAdimi'ni yazar ve çıkan araçları döndürür
public int kuyrukUzunlugu()
public ArrayList<Arac> getKuyruk()                       // kuyruğun kopyası (arayüzde çizim için)
public String getAd()
```

#### `Kavsak`
```java
public Kavsak(String ad, IsikKontrolcusu kontrolcu, int gecisKapasitesi, double gelmeOlasiligi)
public ArrayList<Arac> adim(int adimNo)    // önce yeşil yönden geçiş, sonra isik.adimIlerle(...)
public Yol getKuzeyGuney()
public Yol getDoguBati()
public TrafikIsigi getIsik()
public double getGelmeOlasiligi()
public String getAd()
```
`gelmeOlasiligi` kavşağa aittir, çünkü K4'te her kavşağın kendi trafik yoğunluğu olacak.

#### `ParkYeri`
```java
public ParkYeri(int no)
public boolean bosMu()
public void aracYerlestir(Arac a)
public Arac aracCikar()
public Arac getArac()     // boşsa null
public int getNo()
```

#### `Otopark`
```java
public Otopark(String ad, int kapasite)
public void aracGir(Arac a, int adim) throws OtoparkDoluException
// aracı ilk boş yere koyar, parkGirisAdimi ve otoparkAdi'ni yazar; yer yoksa exception fırlatır
public ArrayList<Arac> suresiDolanlariCikar(int adim)
// parkCikisAdimi ve odenenUcret'i yazar, ücreti toplamGelir'e ekler, çıkan araçları döndürür
public boolean bosYerVarMi()
public int doluYerSayisi()
public int getKapasite()
public ParkYeri getYer(int i)
public double getToplamGelir()
public String getAd()     // "Otopark 1", "Otopark 2", ...
```

#### `OtoparkDoluException` (extends `Exception`)
- `public OtoparkDoluException(String mesaj)`
- Checked exception'dır. Bu yüzden `aracGir`'i çağıran kod, otoparkın dolu olma durumunu ele almak zorundadır.

#### `Ayarlar`
- 5.3'teki bütün alanlar `private final` olarak tutulur; her biri için getter vardır.
- `public Ayarlar()`: varsayılan değerlerle oluşturur.
- `public Ayarlar(long seed, int otoparkSayisi, int parkYeriSayisi, int yesilSuresi, int gecisKapasitesi, double gelmeOlasiligi, int minParkSuresi, int maxParkSuresi, int toplamAdim)`: değerleri 5.3'teki aralıklara göre kontrol eder. Geçersiz bir değer varsa `IllegalArgumentException` fırlatır. Mesaj, hangi alanın neden geçersiz olduğunu söyler.

#### `AdimRaporu`
Bir adımda olan olayların kaydıdır. Arayüzdeki olay günlüğü bundan beslenir. Işık ve kuyruk gibi anlık durumlar burada tutulmaz; görünümler onları doğrudan modelden okur.
```java
public AdimRaporu(int adimNo)
// alanlar: adimNo, gelenler, gecenler, parkEdenler, geriCevrilenler, cikanlar
//          (hepsi ArrayList<Arac>), buAdimGelir
// her liste için getter ve ekleme metodu
```

#### `SimulasyonSonucu`
Bir simülasyonun özet sonucudur. Veritabanına yazılır ve oradan okunur.
```java
// alanlar: id (veritabanı verir; kaydedilmemişse 0), tarih (String, "2026-12-05 14:30"),
//          isikTipi, gelenArac, parkEden, geriCevrilen, toplamGelir, ortalamaBekleme, ortalamaDoluluk
// bütün alanları alan constructor ve getter'lar
```
- `ortalamaBekleme`: Kavşaktan geçmiş araçların `gecisAdimi - gelisAdimi` değerlerinin ortalaması. Henüz geçen araç yoksa 0.
- `ortalamaDoluluk`: Her adımın sonundaki (toplam dolu yer / toplam kapasite) değerlerinin ortalaması, 0 ile 1 arasında.

#### `Simulasyon`
```java
public Simulasyon(Ayarlar ayarlar)
// Arac.sayaciSifirla(); new Random(seed); 1 kavşak (SabitKontrolcu(yesilSuresi) ile);
// otoparkSayisi kadar Otopark("Otopark i", parkYeriSayisi)
public AdimRaporu adim()                     // 5.2'deki adımlar; simülasyon bittiyse IllegalStateException
public ArrayList<AdimRaporu> adim(int n)     // n adım çalıştırır, simülasyon biterse durur (overload)
public boolean bittiMi()                     // adimNo >= toplamAdim
public SimulasyonSonucu sonucuAl()           // her an çağrılabilir; o ana kadarki değerleri döndürür
public ArrayList<Kavsak> getKavsaklar()
public ArrayList<Otopark> getOtoparklar()
public ArrayList<Arac> getParkEdenler()      // simülasyon boyunca park etmiş bütün araçlar
public int getAdimNo()
public int getToplamGeriCevrilen()
public Ayarlar getAyarlar()
```
Kavşaklar K1'de de `ArrayList<Kavsak>` içinde tutulur; K1'de listede tek kavşak vardır. K4'te bu listeye yeni kavşaklar eklenir.

### 5.6 Veritabanı (`simulator.veri`)

- **Veritabanı:** SQLite, tek bir dosya. Yeri `kullanıcı klasörü/AkilliTrafik/simulator.db`. Yol, `System.getProperty("user.home")` ve `Paths.get(...)` ile oluşturulur. Klasör yoksa oluşturulur. Uygulamanın kurulu olduğu klasöre yazılmaz, çünkü orada yazma izni olmayabilir.
- **Bağlantı:** JDBC ile, `jdbc:sqlite:<yol>` adresi kullanılarak. Sorgular yalnızca `PreparedStatement` ile yazılır.

#### Şema

Tablolar açılışta `CREATE TABLE IF NOT EXISTS` ile oluşturulur.

```sql
CREATE TABLE IF NOT EXISTS simulasyonlar (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    tarih            TEXT    NOT NULL,
    isik_tipi        TEXT    NOT NULL,
    seed             INTEGER NOT NULL,
    otopark_sayisi   INTEGER NOT NULL,
    park_yeri_sayisi INTEGER NOT NULL,
    yesil_suresi     INTEGER NOT NULL,
    gecis_kapasitesi INTEGER NOT NULL,
    gelme_olasiligi  REAL    NOT NULL,
    min_park_suresi  INTEGER NOT NULL,
    max_park_suresi  INTEGER NOT NULL,
    toplam_adim      INTEGER NOT NULL,
    gelen_arac       INTEGER NOT NULL,
    park_eden        INTEGER NOT NULL,
    geri_cevrilen    INTEGER NOT NULL,
    toplam_gelir     REAL    NOT NULL,
    ortalama_bekleme REAL    NOT NULL,
    ortalama_doluluk REAL    NOT NULL
);

CREATE TABLE IF NOT EXISTS park_kayitlari (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    simulasyon_id  INTEGER NOT NULL REFERENCES simulasyonlar(id),
    plaka          TEXT    NOT NULL,
    arac_tipi      TEXT    NOT NULL,
    otopark        TEXT    NOT NULL,
    giris_adimi    INTEGER NOT NULL,
    cikis_adimi    INTEGER,          -- simülasyon bittiğinde araç hâlâ içerideyse NULL
    ucret          REAL              -- çıkmadıysa NULL
);

CREATE TABLE IF NOT EXISTS ayarlar (
    id               INTEGER PRIMARY KEY CHECK (id = 1),   -- tek satır: son kullanılan ayarlar
    seed             INTEGER NOT NULL,
    otopark_sayisi   INTEGER NOT NULL,
    park_yeri_sayisi INTEGER NOT NULL,
    yesil_suresi     INTEGER NOT NULL,
    gecis_kapasitesi INTEGER NOT NULL,
    gelme_olasiligi  REAL    NOT NULL,
    min_park_suresi  INTEGER NOT NULL,
    max_park_suresi  INTEGER NOT NULL,
    toplam_adim      INTEGER NOT NULL
);
```

#### `VeritabaniYoneticisi`
```java
public VeritabaniYoneticisi(String dosyaYolu) throws VeriErisimException   // bağlanır ve tabloları oluşturur
public int simulasyonKaydet(SimulasyonSonucu s, Ayarlar a) throws VeriErisimException   // yeni kaydın id'sini döndürür
public void parkKayitlariniKaydet(int simulasyonId, ArrayList<Arac> araclar) throws VeriErisimException
public ArrayList<SimulasyonSonucu> gecmisiGetir() throws VeriErisimException   // en yeni kayıt en üstte
public ArrayList<ParkKaydi> parkKayitlariniGetir(int simulasyonId) throws VeriErisimException
public void ayarlariKaydet(Ayarlar a) throws VeriErisimException              // INSERT OR REPLACE, id = 1
public Ayarlar sonAyarlariGetir() throws VeriErisimException                  // kayıt yoksa null
public void kapat()
```
- `SQLException` sınıfın dışına çıkmaz. Yakalanır ve anlaşılır bir mesajla `VeriErisimException` olarak yeniden fırlatılır.
- `simulasyonKaydet` ve `parkKayitlariniKaydet` her zaman birlikte çağrılır (5.7).

#### `ParkKaydi`
Veritabanından okunan tek bir park kaydıdır. Alanları: `plaka`, `aracTipi`, `otopark`, `girisAdimi`, `cikisAdimi` (`Integer`, null olabilir), `ucret` (`Double`, null olabilir). Bir constructor ve getter'lar içerir.

#### `VeriErisimException` (extends `Exception`)
- `public VeriErisimException(String mesaj, Throwable sebep)`

### 5.7 Arayüz: sınıflar ve davranış (`simulator.arayuz`)

#### Sınıflar
```java
// Launcher: paketlenmiş jar'ın giriş noktası (bölüm 9). Application sınıfından türemez.
public class Launcher {
    public static void main(String[] args) { Application.launch(UygulamaFx.class, args); }
}

// UygulamaFx extends Application: pencereyi kurar; stil.css ve yazı tiplerini yükler;
// bölgeleri yerleştirir; butonları ve sekmeleri bağlar;
// Simulasyon ve VeritabaniYoneticisi nesnelerini tutar.

public class KavsakGorunumu extends Pane {
    public void guncelle(Kavsak k)                       // kavşağı modeldeki duruma göre baştan çizer
}
public class OtoparkGorunumu extends Pane {
    public void guncelle(ArrayList<Otopark> otoparklar)  // otopark kartlarını baştan çizer
}
public class GecmisGorunumu extends VBox {
    public GecmisGorunumu(VeritabaniYoneticisi vt)
    public void yenile()                                 // tabloyu veritabanından yeniden okur
}
```

**Çizim kuralı:** `KavsakGorunumu` ve `OtoparkGorunumu` JavaFX şekilleriyle çizilir: `Rectangle`, `Circle`, `Line`, `Label`. `Canvas` kullanılmaz. Her şekil rengini `stil.css`'teki bir sınıftan alır. Böylece renkler tek dosyadan değiştirilebilir ve K3'teki koyu tema bu görünümlere de uygulanır.

**Yükleme:** `stil.css` dosyası `getClass().getResource("/simulator/arayuz/stil.css")` ile sahneye eklenir. Yazı tipleri `stil.css` içinde `@font-face` ile yüklenir.

#### Davranış

| Olay | Ne olur |
|---|---|
| **Açılış** | `VeritabaniYoneticisi` açılır. `sonAyarlariGetir()` bir sonuç döndürürse o ayarlar, null dönerse `new Ayarlar()` kullanılır. `new Simulasyon(ayarlar)` oluşturulur ve ekran çizilir |
| **1 Adım** | `sim.adim()` çağrılır. Görünümler `guncelle(...)` ile, istatistikler `sonucuAl()` ile yenilenir. Rapor olay günlüğüne yazılır |
| **10 Adım** | `sim.adim(10)` çağrılır, ardından ekran yenilenir. Raporların hepsi günlüğe yazılır |
| **Oynat / Duraklat** | `Timeline` her 500 ms'de bir "1 Adım" işlemini yapar. Buton metni "Oynat" ile "Duraklat" arasında değişir. Oynatma sırasında `1 Adım`, `10 Adım` ve ayarlar bölümü pasif olur |
| **Simülasyon biter** (`bittiMi()` true) | Oynatma durur. `Sıfırla` dışındaki kontrol butonları pasif olur. `simulasyonKaydet` ve `parkKayitlariniKaydet` çağrılır, Geçmiş sekmesi yenilenir, başlık çubuğunda bitti bilgisi gösterilir |
| **Ayarlar → Uygula** | Formdaki değerlerle `new Ayarlar(...)` oluşturulur. `NumberFormatException` ya da `IllegalArgumentException` gelirse hata `Alert` ile gösterilir ve hiçbir şey değişmez. Başarılıysa `ayarlariKaydet` çağrılır ve yeni ayarlarla yeni bir `Simulasyon` başlar |
| **Sıfırla** | Aynı ayarlarla yeni bir `Simulasyon` başlar. Bitmemiş simülasyon kaydedilmez |
| **Veritabanı hatası** | `VeriErisimException` yakalanır ve `Alert` ile gösterilir. Simülasyon çalışmaya devam eder; yalnızca kayıt yapılamaz |

### 5.8 Arayüz: wireframe

**Pencere:** Açılış boyutu 1280×800, en küçük boyut 1100×700. İki sekme var: **Simülasyon** ve **Geçmiş**.

#### Sekme 1: Simülasyon

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ [A] Akıllı Trafik ve Otopark Simülatörü    Adım 37/100 · 03:05 · Işık: Sabit │
├──────────────────────────────────────────────────────┬───────────────────────┤
│ [B] KAVŞAK                                           │ [D] KONTROL           │
│                      │ KG │                          │ [ 1 Adım ] [ 10 Adım ]│
│                      │ ▣  │                          │ [ Oynat  ] [ Sıfırla ]│
│                      │ ▣  │  KG: 4 araç              │                       │
│                      │ ▣  │                          │ [E] AYARLAR           │
│                   (●)│ ▣  │                          │ Seed            [ 42 ]│
│  ────────────────────┼────┼──────────── → Otopark    │ Otopark sayısı  [  1 ]│
│  DB ▣ ▣ ▣ ▣ ▣ ▣ ▣ (●)│    │                          │ Park yeri       [ 20 ]│
│  ────────────────────┼────┼────────────              │ Yeşil süresi    [  5 ]│
│  DB: 7 araç          │    │                          │ Geçiş kapasitesi[  2 ]│
│                      │    │                          │ Gelme olasılığı [0.4 ]│
├──────────────────────────────────────────────────────┤ Min park süresi [  5 ]│
│ [C] OTOPARK                                          │ Max park süresi [ 30 ]│
│ ┌ Otopark 1 ───────────────────────┐                 │ Toplam adım     [100 ]│
│ │ ■ ■ □ ■ ■ ■ □ ■ ■ ■              │                 │ [      Uygula       ] │
│ │ ■ ■ ■ □ ■ ■ ■ ■ □ ■              │                 │                       │
│ │ Doluluk 17/20  [██████████░░] %85│                 │ [F] İSTATİSTİK        │
│ │ Gelir 1.940 TL                   │                 │ Gelen araç        58  │
│ └──────────────────────────────────┘                 │ Park eden         41  │
│                                                      │ Geri çevrilen      3  │
│                                                      │ Toplam gelir 3.210 TL │
│                                                      │ Ort. bekleme  2,4 adım│
│                                                      │ Anlık doluluk    %85  │
├──────────────────────────────────────────────────────┴───────────────────────┤
│ [G] OLAY GÜNLÜĞÜ                                                             │
│ Adım 37 · 2 geldi · 2 geçti · 1 park etti · 1 geri çevrildi · 1 çıktı (+410 TL)│
│ Adım 36 · 1 geldi · 2 geçti · 2 park etti · 0 geri çevrildi · 0 çıktı        │
└──────────────────────────────────────────────────────────────────────────────┘
```

#### Sekme 2: Geçmiş

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ [H] KAYITLI SİMÜLASYONLAR                                         [ Yenile ] │
│ # │ Tarih            │ Işık  │ Gelen │ Park │ Geri │ Gelir (TL) │ Ort.bek │ Ort.dol │
│ 12│ 2026-12-05 14:30 │ Sabit │  198  │ 152  │  11  │  12.480    │  2,6    │ %71     │
│ 11│ ...                                                                      │
├──────────────────────────────────────────────────────────────────────────────┤
│ [I] PARK KAYITLARI — Simülasyon #12                                          │
│ Plaka       │ Tip        │ Otopark    │ Giriş │ Çıkış │ Ücret (TL)           │
│ 34 TRF 7    │ Otomobil   │ Otopark 1  │  12   │  30   │ 180                  │
│ 34 TRF 9    │ Kamyon     │ Otopark 1  │  95   │  —    │ —                    │
└──────────────────────────────────────────────────────────────────────────────┘
```

#### Yerleşim ve boyut kuralları

- Başlık çubuğunun (A) yüksekliği **48 px**.
- Sağ panelin (D, E, F) genişliği sabit: **320 px**.
- Olay günlüğünün (G) yüksekliği sabit: **140 px**.
- Kalan alan simülasyon alanıdır. Üst kısmında kavşak (B, yüksekliğin %55'i), alt kısmında otopark (C, %45) yer alır.
- Pencere boyutu değiştiğinde yalnızca simülasyon alanı büyür ya da küçülür. B ve C, kendilerine verilen alana göre ölçeklenir. Bölgelerin yerini ve boyutunu yalnızca `UygulamaFx` belirler; görünümler kendi boyutlarını sabitlemez.
- Geçmiş sekmesinde H ve I dikeyde %55'e %45 oranında bölünür.

#### Bölgeler

| Bölge | Ne gösterir | Ayrıntı |
|---|---|---|
| **A – Başlık çubuğu** | Solda uygulama adı. Sağda `Adım {adimNo}/{toplamAdim}`, simülasyon saati ve kontrolcünün `ad()` değeri | Simülasyon saati = adım × 5 dakika, `SS:DD` biçiminde (37. adım → 03:05). Simülasyon bitince sağ tarafta "Simülasyon bitti · kaydedildi" yazar |
| **B – Kavşak** | Artı şeklinde bir kavşak. KG yolu dikey, DB yolu yatay | KG kuyruğu kuzey kolunda merkeze doğru, DB kuyruğu batı kolunda merkeze doğru dizilir. Her araç küçük bir kutudur; içinde tipinin harfi yazar (O / M / K). Kola sığmayan araçlar için son kutuda `+N` yazar. Her yönün durma çizgisinde bir ışık dairesi bulunur. Yeşil olan ışığın yanında kalan süre yazar. Her kolun yanında `KG: 4 araç` gibi bir etiket bulunur. Doğu kolunun ucunda "→ Otopark" yazar. Kavşaktan geçen araçlar çizilmez (animasyon K3'te) |
| **C – Otopark** | Her otopark için bir kart | Kartın başlığında otoparkın adı yazar. Altında park yeri ızgarası vardır: her satırda 10 yer bulunur, satır sayısı kapasiteye göre belirlenir. Boş yer içi boş bir karedir. Dolu yer, araç tipinin renginde dolu bir karedir ve içinde tip harfi yazar. Kartın altında doluluk (`17/20`, ilerleme çubuğu, yüzde) ve otoparkın geliri gösterilir. K1'de tek kart vardır. Birden fazla otopark olduğunda kartlar yan yana dizilir; sığmazsa yatay kaydırma çıkar |
| **D – Kontrol** | 2×2 düzende, panel genişliğine yayılan 4 buton: `1 Adım`, `10 Adım`, `Oynat`, `Sıfırla` | Oynatma sırasında `Oynat` butonunda "Duraklat" yazar. Davranışlar 5.7'de |
| **E – Ayarlar** | 9 alan, 5.3'teki sırayla. Etiket solda, giriş kutusu sağda. En altta panel genişliğinde `Uygula` butonu | Kutular açılışta kullanılan ayarlarla dolu gelir |
| **F – İstatistik** | Altı satır; solda etiket, sağda değer | Gelen araç, park eden, geri çevrilen, toplam gelir, ortalama bekleme (adım), anlık doluluk (%). Her adımdan sonra `sonucuAl()` ile güncellenir |
| **G – Olay günlüğü** | Her adım için bir satır. **En yeni satır en üstte** | Satır biçimi: `Adım N · X geldi · X geçti · X park etti · X geri çevrildi · X çıktı (+gelir TL)`. Değerler `AdimRaporu`'ndan alınır. En fazla 500 satır tutulur; eski satırlar silinir |
| **H – Kayıtlı simülasyonlar** | Tablo; en yeni kayıt en üstte. Sağ üstte `Yenile` butonu | Sütunlar: #, tarih, ışık tipi, gelen, park eden, geri çevrilen, gelir, ortalama bekleme, ortalama doluluk. Kayıt yoksa "Henüz kayıtlı simülasyon yok." yazar |
| **I – Park kayıtları** | H'de seçili olan simülasyonun park kayıtları | Sütunlar: plaka, tip, otopark, giriş adımı, çıkış adımı, ücret. Boş (NULL) değerler `—` olarak gösterilir. Seçim yoksa "Bir simülasyon seçin." yazar |

**K2 için ayrılan yerler** (K1'de çizilmez, yerleri şimdiden bellidir):
- E'nin en üstünde: `Işık tipi` seçim kutusu (`ComboBox`).
- D'nin üçüncü satırında, panel genişliğinde: `Karşılaştır` butonu.
- C'de: birden fazla otopark kartı (dizilme kuralı yukarıda).

### 5.9 Arayüz: ortak stil

Bütün görsel ayarlar `src/main/resources/simulator/arayuz/stil.css` dosyasındadır. Renkler bu dosyanın başında, `.root` içinde **değişken** olarak tanımlanır (JavaFX "looked-up color"). Diğer kurallar renk yazmak yerine bu değişkenleri kullanır. K3'teki koyu tema, aynı değişkenlere farklı değerler veren ikinci bir dosya olacak.

```css
.root {
    -renk-ana: #1F2A37;          /* antrasit: yazılar, başlık çubuğu, birincil butonlar */
    -renk-zemin: #F4F6F8;        /* pencere arka planı */
    -renk-yuzey: #FFFFFF;        /* kartlar ve paneller */
    -renk-vurgu: #F2A900;        /* trafik sarısı: Oynat butonu, adım sayacı, kalan süre */
    -renk-yazi-ikincil: #5B6B7B; /* etiketler, bölüm başlıkları */
    -renk-kenarlik: #DDE3E9;
    -renk-yol: #CBD2D9;
    -renk-isik-yesil: #2E9E5B;
    -renk-isik-kirmizi: #D64545;
    -renk-otomobil: #3B6EA8;
    -renk-motosiklet: #2A9D8F;
    -renk-kamyon: #8C5A2B;
    -fx-font-family: "Inter";
    -fx-font-size: 13px;
}
```

Bu değerler başlangıç değerleridir. Uygulama denenirken bu dosyadan değiştirilebilir.

#### Kurallar

- **Renk paleti:** Paletin iki ana rengi antrasit ve açık gri; vurgu rengi trafik sarısıdır. Işık renkleri ve araç renkleri bilgi taşıdığı için paletin dışında tutulur. Araç renklerinde kırmızı ve yeşil kullanılmaz, ışıklarla karışmasın diye. Her araç kutusunda tip harfi de yazar; bu, renkleri ayırt edemeyen kullanıcılar için de gereklidir.
- **Yazı tipi:** Inter, projenin içine gömülü. JavaFX'in varsayılan yazı tipi Windows, Ubuntu ve Fedora'da farklı olduğu için gömülü yazı tipi şarttır.
  - Uygulama başlığı 18 px, yarı kalın.
  - Bölüm başlıkları 12 px, yarı kalın, büyük harf, ikincil yazı renginde.
  - Normal metin 13 px.
  - İstatistik değerleri 15 px, yarı kalın.
- **Boşluk ve şekil:**
  - Boşluklar 8'in katları: 8, 16 ya da 24 px.
  - Köşe yuvarlaklığı kartlarda 6 px, butonlarda 4 px.
  - Kartlar beyaz zeminli ve 1 px kenarlıklı. Gölge kullanılmaz.
- **Butonlar:**
  - Birincil (`1 Adım`, `10 Adım`, `Uygula`): antrasit zemin, beyaz yazı.
  - Vurgu (`Oynat`/`Duraklat`): trafik sarısı zemin, antrasit yazı.
  - İkincil (`Sıfırla`, `Yenile`): beyaz zemin, antrasit kenarlık.
  - Fareyle üzerine gelince buton biraz koyulaşır. Pasif buton %45 opaklıkla görünür. Klavyeyle seçilen butonun çerçevesi görünür kalır.
- **İkon ve emoji kullanılmaz.** Butonlarda yalnızca metin yazar.
- **Metinler somut olur.** "Hemen başla" gibi genel ifadeler kullanılmaz; her metin ne olduğunu ya da ne yapacağını söyler.

#### Ortak CSS sınıfları

Kodda yalnızca bu sınıflar kullanılır. Yeni bir sınıf gerekirse önce `stil.css`'e ve bu tabloya eklenir.

| Grup | Sınıflar |
|---|---|
| Yapı | `baslik-cubugu`, `panel`, `kart`, `bolum-basligi` |
| Butonlar | `buton-birincil`, `buton-vurgu`, `buton-ikincil` |
| Araçlar | `arac-otomobil`, `arac-motosiklet`, `arac-kamyon` (K2'de `arac-ambulans`) |
| Kavşak | `yol`, `isik-yesil`, `isik-kirmizi`, `kuyruk-etiketi` |
| Grafik (K3) | Kod sınıf eklemez; `stil.css` JavaFX `LineChart`'ın kendi sınıflarını (`chart-plot-background`, `chart-title`, `axis`, `default-color0..3` vb.) `-renk-grafik-1..4` değişkenleriyle boyar |
| Otopark | `park-yeri-bos`, `doluluk-cubugu` |
| İstatistik | `istatistik-etiket`, `istatistik-deger` |
| Günlük | `gunluk` |

Kullanım örneği: `kutu.getStyleClass().add("arac-otomobil");`. Java kodunda `Color.web(...)`, `setFill(Color...)` ya da renk içeren `setStyle(...)` yazılmaz.

#### Serbest alan

Bu kuralların içinde kalmak şartıyla; araç kutularının ve ışıkların tam boyutları, yolların çizim ayrıntıları, ilerleme çubuğunun görünümü gibi ayrıntılar görevi yapan kişiye bırakılmıştır. Hocanın kurallarındaki beklenti: arayüz güzel ve etkileyici olmalı.

### 5.10 Test senaryoları (`TestSenaryolari`)

`main` metodu olan ayrı bir sınıftır. Her test için "GEÇTİ" ya da "KALDI" yazar. JUnit kullanılmaz. Bu testler, proje dokümanının 6. bölümüne de girer.

| # | Test | Beklenen |
|---|---|---|
| 1 | Ücretler | 10 adım için: Otomobil 100, Motosiklet 50, Kamyon 250 TL |
| 2 | Dolu otopark | Kapasitesi 2 olan otoparka 3. araç girmeye çalışınca `OtoparkDoluException` |
| 3 | Otoparktan çıkış | Süresi dolan araç çıkar, yeri boşalır, otoparkın geliri ücret kadar artar |
| 4 | Sabit ışık | Yeşil süresi 5 iken ışık tam 5 adımda bir yön değiştirir |
| 5 | Kırmızıda geçiş yok | Kırmızı yöndeki kuyruk o adımda kısalmaz |
| 6 | Geçiş kapasitesi | Yeşil yönden bir adımda en fazla `gecisKapasitesi` kadar araç geçer |
| 7 | Tekrarlanabilirlik | Aynı ayarlarla çalıştırılan iki simülasyonun sonunda `SimulasyonSonucu` değerleri aynıdır |
| 8 | Geçersiz ayar | `gelmeOlasiligi = 1.5` ile `Ayarlar` oluşturmak `IllegalArgumentException` fırlatır |
| 9 | Biten simülasyon | `bittiMi()` true iken `adim()` çağrısı `IllegalStateException` fırlatır |
| 10 | Veritabanı | Geçici bir dosyaya kaydedilen simülasyon geri okunduğunda değerler aynıdır |

### 5.11 Kademe 1 bitti sayılır, eğer

- [ ] Uygulama `mvn javafx:run` ile Windows, Ubuntu ve Fedora'da açılıyor
- [ ] 5.7'deki bütün davranışlar çalışıyor
- [ ] Ekran 5.8'deki yerleşimde ve pencere boyutu değişince bozulmuyor
- [ ] Bitmiş simülasyon Geçmiş sekmesinde görünüyor ve uygulama kapatılıp açıldığında hâlâ orada
- [ ] Son kullanılan ayarlar, uygulama kapatılıp açıldığında geri geliyor
- [ ] 5.10'daki 10 testin hepsi geçiyor
- [ ] `simulator.model` paketinde JavaFX importu ve `System.out` yok
- [ ] Java kodunda renk yok; bütün renkler `stil.css`'ten geliyor
- [ ] Bölüm 1'deki 10 kriterin her biri kodda gösterilebiliyor
- [ ] Paketleme denemesi yapıldı (9.2)
- [ ] Kod okuma turu yapıldı: herkes diğerlerinin kısmını da anlatabiliyor

---

## 6. Kademe 2 — Akıllı sistem

### 6.1 Eklenecekler

1. **`AkilliKontrolcu` (implements `IsikKontrolcusu`)**
   - Constructor: `public AkilliKontrolcu(int minSure, int maxSure)`. Kullanım: `new AkilliKontrolcu(3, 10)`.
   - Süre formülü: `minSure + yesilOlacakKuyruk / 2`. Sonuç `maxSure`'u geçemez.
   - `ad()` → `"Akıllı"`.
2. **`Ambulans` (extends `Arac`)**
   - `ucretHesapla` → 0, `tipAdi` → "Ambulans", `oncelikliMi` → true, `otoparkaGirerMi` → false.
   - Gelen araçların %3'ü ambulans olur. 5.2'deki tip seçimi şöyle değişir: `< 0.03` Ambulans, `< 0.60` Otomobil, `< 0.85` Motosiklet, kalanı Kamyon.
3. **İkinci `Simulasyon` constructor'ı (overload):** `Simulasyon(Ayarlar ayarlar, IsikKontrolcusu kontrolcu)`. Tek parametreli constructor bunu `new SabitKontrolcu(ayarlar.getYesilSuresi())` ile çağırır.
4. **Çoklu otopark**
   - İkinci `Otopark` constructor'ı (overload): `Otopark(String ad, int kapasite, double ucretCarpani)`. Mevcut constructor bunu 1.0 çarpanıyla çağırır.
   - Ücret = `arac.ucretHesapla(sure) × ucretCarpani`.
   - `otoparkSayisi` 1'den büyükse otoparkların çarpanları sırayla 1.5, 1.0, 0.8, 0.8, 0.8 olur. "Otopark 1" merkezi ve pahalı otoparktır.
5. **`YonlendirmeSistemi`**
   - `public Otopark otoparkSec(ArrayList<Otopark> otoparklar)`: boş yeri olanlar arasından doluluk oranı en düşük olanı seçer. Hepsi doluysa `null` döner ve araç geri çevrilir.
   - 5.2'nin 5. adımındaki otopark seçimini bu sınıf yapar.
6. **Arayüz**
   - Ayarlar bölümüne ışık tipi seçimi eklenir: Sabit / Akıllı.
   - `Karşılaştır` butonu: aynı ayarlar ve aynı seed ile bir sabit, bir akıllı simülasyon çalıştırır. Bunlar ekranda gösterilmeden sonuna kadar çalışır. Sonuçlar yan yana bir tabloda gösterilir ve ikisi de veritabanına kaydedilir.
   - Ambulans `arac-ambulans` sınıfıyla çizilir: beyaz zemin, kırmızı kenarlık. Kutunun içinde "A" yazar.

**Değişen mevcut kod ve kimin değiştirdiği:**

| Dosya | Değişiklik | Kim |
|---|---|---|
| `Simulasyon` | İkinci constructor; araç tipi seçimine ambulans | Kişi 3 |
| `Simulasyon` | Otoparkların ücret çarpanlarıyla oluşturulması (madde 4); 5.2'nin 5. adımında otopark seçiminin `YonlendirmeSistemi` ile yapılması (madde 5) | **Kişi 2** — Kişi 3'ün K2 işi `main`'e girdikten sonra, güncel `main`'den açılan dalda. `Simulasyon`'da yalnızca bu iki noktaya dokunulur |
| `Otopark` | Ücret çarpanı | Kişi 2 |
| `UygulamaFx`, `stil.css` | Işık tipi seçimi, `Karşılaştır`, `arac-ambulans` | Kişi 3 |

**Değişmeyen kod:** `Arac`, `Yol`, `Kavsak`, `TrafikIsigi` ve veritabanı şeması. Işık tipi zaten `isik_tipi` sütununda tutuluyor.

### 6.2 Yeni testler

- Akıllı kontrolcü: kuyruk 10 iken süre 8; kuyruk 30 iken süre 10 (üst sınır).
- Ambulans her zaman kuyruğun başına geçer ve otoparka girmez.
- Yönlendirme sistemi doluluk oranı en düşük otoparkı seçer; hepsi doluyken `null` döner.
- Ücret çarpanı ücrete doğru uygulanır.

### 6.3 Kademe 2 bitti sayılır, eğer

- [ ] Karşılaştırmada akıllı ışığın ortalama bekleme süresi sabit ışıktan düşük
- [ ] Yeni testler geçiyor ve K1 testleri hâlâ geçiyor
- [ ] K1'deki bütün davranışlar bozulmadan çalışıyor

---

## 7. Kademe 3 — Görsel cila

Model değişmez. Yalnızca `simulator.arayuz` paketi ve stil dosyaları değişir. Temel tasarım K1'de kurulmuştur; bu kademede iyileştirilir.

- **Koyu tema:** Aynı renk değişkenlerine koyu değerler veren `stil-koyu.css` dosyası eklenir. Başlık çubuğuna (A) bir tema butonu konur; butona basınca sahnedeki stil dosyası değiştirilir. K1'de bütün renkler değişkenlerden geldiği için başka bir değişiklik gerekmez.
- **Animasyon:** Araçlar kuyruktan kavşağa, oradan park yerine kayarak gider. Bunun için `TranslateTransition` ya da kendi ara konum hesabı kullanılabilir. Animasyon yalnızca görüntüdür; modeldeki durum her adımın sonunda zaten bellidir.
- **Araç görünümü:** Araç tipine göre farklı şekiller kullanılır ve bir açıklama kutusu (lejant) eklenir.
- **Ayarlar:** Park yeri sayısı, yeşil süresi ve gelme olasılığı kaydırıcılarla (`Slider`) da ayarlanabilir.
- **Grafik:** Kuyruk uzunluğunun ve otopark doluluğunun zaman içindeki değişimi `LineChart` ile gösterilir.

*Serbest alan:* Bunların hepsi görsel tercihlerdir. Hangilerinin yapılacağına vakte göre karar verilir.

**K2'den kalan küçük notlar** (ikisi de K3'te yapıldı):
- ~~`Karşılaştır` butonuna basınca ekrandaki simülasyon uyarı vermeden sıfırlanıyor.~~ Yarıda kalmış bir simülasyon varsa önce onay sorulur.
- ~~`.arac-ambulans` kuralında doğrudan `white` yazılı.~~ Artık `-renk-yuzey` kullanılır.

### 7.1 K3'te yapılanlar

Model değişmedi. Beş maddenin hepsi yapıldı.

| Madde | Nerede | Not |
|---|---|---|
| Koyu tema | `stil-koyu.css`, `UygulamaFx` (başlıktaki `Koyu tema` / `Açık tema` butonu) | Koyu dosya `stil.css`'in üstüne eklenir ve aynı değişkenleri ezer. Diyaloglar (`Alert`, `TextInputDialog`) ayrı pencerede açıldığı için sahnenin stil dosyaları onların `DialogPane`'ine de eklenir; koyu tema diyaloglara da uygulanır |
| Araç görünümü ve lejant | `KavsakGorunumu` | Otomobil yuvarlak köşeli dikdörtgen, Motosiklet daire, Kamyon uzun dikdörtgen, Ambulans elmas (`Polygon`); hepsinde tip harfi yazar. Lejant ilk kavşağın sol üstünde, başlığın altındadır |
| Animasyon | `KavsakGorunumu` | Geçen araçlar `TranslateTransition` ile durma çizgisinden kavşak merkezine, oradan doğu kolunun ucuna (otopark yönü) kayar. Geçen araç, önceki ve yeni kuyruk karşılaştırılarak bulunur |
| Kaydırıcılar | `UygulamaFx` | Park yeri, yeşil süresi ve gelme olasılığı kutularının altında `Slider` vardır; kutu ile kaydırıcı birbirini günceller |
| Grafik | `GrafikGorunumu`, `UygulamaFx` ("Grafikler" sekmesi) | Aşağıda |

#### `GrafikGorunumu` (extends `VBox`)
```java
public GrafikGorunumu()
public void guncelle(Simulasyon s)   // o anki durumu grafiklere yeni nokta olarak ekler;
                                     // farklı bir Simulasyon nesnesi gelirse eski çizgileri siler
```
- İki `LineChart` vardır. X ekseni adım numarasıdır.
  - **Kuyruk uzunluğu:** Her kavşak için ayrı bir çizgi (KG + DB kuyruğunun toplamı). Kavşak bazında seçildi, çünkü toplam kuyrukta hangi kavşağın tıkandığı görünmez.
  - **Otopark doluluğu:** Bütün otoparkların toplam doluluğu (%), 0–100 sabit eksen. İstatistikteki "Anlık doluluk" ile aynı ölçüdür.
- `UygulamaFx.ekraniYenile()` her çağrıldığında `guncelle(sim)` çağrılır. Aynı adım iki kez eklenmez. `Sıfırla`, `Uygula`, ışık tipi değişimi ve kavşak ekleme/kaldırma yeni bir `Simulasyon` oluşturduğu için grafik kendiliğinden temizlenir.
- Grafiğin geçmişi görünümde tutulur, çünkü model adım adım geçmiş saklamaz (K3'te model değişmez). Bu, "ekran durum tutmaz" kuralının tek istisnasıdır.
- Renkler `stil.css` ve `stil-koyu.css`'teki `-renk-grafik-1..4` değişkenlerinden gelir.

#### K3'te yapılmayan / sınırlı kalanlar
- Animasyon araçları park yerine kadar götürmez; kavşak görünümünün doğu ucunda biter. Otopark kartı ayrı bir görünümdür.
- Aynı adımda gelip hemen geçen araç (ör. yeşil yöne gelen ve kuyruğu boş bulan ambulans) önceki kuyrukta olmadığı için animasyonla gösterilmez. Bunu göstermek için modelin "bu adımda geçenler"i kavşak bazında vermesi gerekir.
- `10 Adım` tek seferde `sim.adim(10)` çağırdığı için grafiğe 10 adımda bir nokta eklenir; ara adımlar çizgiyle birleştirilir.

---

## 8. Kademe 4 — Kullanıcının kavşak eklemesi

- `Kavşak Ekle` butonuyla ekrana yeni ve **bağımsız** bir kavşak eklenir. Her kavşak 2 yönlüdür ve kendi gelme olasılığı vardır.
- Kavşaklardan geçen araçlar ortak otoparklara gider. Otoparkı `YonlendirmeSistemi` seçer.
- Model tarafındaki hazırlık K1'de yapılmıştır: `Simulasyon` kavşakları bir listede tutar.
- **Değişen mevcut kod:**
  - `Simulasyon`'a `public void kavsakEkle(Kavsak k)` metodu eklenir.
  - `KavsakGorunumu` birden fazla kavşağı yan yana çizecek şekilde düzenlenir.
- **Veritabanı:** Yeni tablo eklenir: `kavsaklar (id, ad, gelme_olasiligi, sira)`. Kullanıcının oluşturduğu kavşak düzeni bu tabloda saklanır ve açılışta geri yüklenir.

*Serbest alan:* Kavşakların ekrandaki yerleşimi.

### 8.1 K4'te yapılanlar

**Model**
- `Simulasyon.kavsakEkle(Kavsak k)`: kavşağı listenin sonuna ekler. 5.2'deki adım sırası değişmedi: yeni araç gelişi ve kavşak adımı listedeki her kavşak için sırayla yapılır, bütün kavşaklardan geçen araçlar 5. adımda `YonlendirmeSistemi`'nin seçtiği ortak otoparklara girer.
- `Kavsak` constructor'ı gelme olasılığını kontrol eder: 0.0–1.0 dışındaysa `IllegalArgumentException`.

**Veritabanı**
```sql
CREATE TABLE IF NOT EXISTS kavsaklar (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    ad               TEXT    NOT NULL,   -- "Kavşak 2", "Kavşak 3", ...
    gelme_olasiligi  REAL    NOT NULL,
    sira             INTEGER NOT NULL    -- 1'den başlar, ekleme sırası
);
```
```java
public void kavsaklariKaydet(ArrayList<Kavsak> kavsaklar) throws VeriErisimException
// eski düzeni siler, verilenleri sira = 1, 2, ... ile yazar; tek işlemde
public ArrayList<KavsakKaydi> kavsaklariGetir() throws VeriErisimException
// sıraya göre; kayıt yoksa boş liste
```
`KavsakKaydi` (`simulator.veri`): `ad`, `gelmeOlasiligi`, `sira`; constructor ve getter'lar. `ParkKaydi` ile aynı yapıdadır.

**Karar — tabloda yalnızca kullanıcının eklediği kavşaklar durur.** Kavşak 1, `Simulasyon` constructor'ında `Ayarlar`'dan oluşturulur ve gelme olasılığı zaten `ayarlar` tablosundadır. Aynı değerin iki tabloda tutulmaması için Kavşak 1 `kavsaklar` tablosuna yazılmaz.

**Arayüz**
- D bölgesinin dördüncü satırında iki buton: `Kavşak Ekle` ve `Kavşağı Kaldır` (ikincil buton). `Kavşak Ekle`, yeni kavşağın gelme olasılığını bir `TextInputDialog` ile sorar (varsayılan: ayarlardaki değer). Geçersiz giriş `Alert` ile gösterilir. `Kavşağı Kaldır` en son ekleneni kaldırır; eklenen kavşak yoksa pasiftir.
- Kavşak eklemek ya da kaldırmak simülasyonu **baştan başlatır** (yarıdaysa önce onay sorulur) ve düzeni hemen `kavsaklariKaydet` ile yazar. Çalışan simülasyona kavşak eklenmez; böylece kaydedilen her sonuç tek bir kavşak düzenine aittir ve aynı seed aynı sonucu verir.
- Açılışta `kavsaklariGetir()` ile düzen okunur. `UygulamaFx`, kavşakların gelme olasılıklarını bir listede tutar ve her yeni `Simulasyon`'u (ekrandaki, `Sıfırla`, `Uygula` ve `Karşılaştır`'ın iki simülasyonu) bu listeyle kurar. Bu yüzden Karşılaştır da bütün kavşaklarla çalışır.
- Eklenen kavşaklar ışık tipi, yeşil süresi ve geçiş kapasitesini ayarlardan alır; yalnızca gelme olasılığı kendinedir.
- En fazla **4 kavşak** eklenebilir (Kavşak 1 dahil). Daha fazlası ekranda okunmaz hale geliyordu.
- **Yerleşim:** Her kavşak ayrı bir `KavsakGorunumu` ile çizilir. `UygulamaFx`, bunları B bölgesinde yatay bir `HBox` içinde yan yana dizer. Her biri en az 440 px genişliktedir. Sığmazlarsa, otopark kartlarında olduğu gibi yatay kaydırma çıkar (1280 px pencerede 2 kavşak yan yana sığar). Kavşak başlığında adı ve gelme olasılığı yazar (`KAVŞAK 2 · GELME OLASILIĞI 0,30`). Lejant yalnızca ilk kavşakta çizilir (`setLejantGoster(boolean)`).
- **Tasarımdan sapma:** 8. bölüm "`KavsakGorunumu` birden fazla kavşağı yan yana çizecek şekilde düzenlenir" diyordu. Bunun yerine `KavsakGorunumu` tek kavşak çizmeye devam eder ve birden fazla örneği yan yana konur. Böylece `guncelle(Kavsak k)` imzası değişmedi ve her kavşağın animasyon durumu kendi görünümünde kalır. Eklenen tek `public` metot `setLejantGoster(boolean)`'dır.
- **İstatistik ve grafik:** İstatistik bölgesindeki (F) değerler bütün kavşakların toplamıdır (gelen araç, ortalama bekleme vb.), çünkü otoparklar ortaktır ve sonuç tek bir `SimulasyonSonucu`'dur. Kuyruklar Grafikler sekmesinde kavşak bazında ayrı çizgilerle gösterilir.

**Yeni testler (5.10'a ek)**

| # | Test | Beklenen |
|---|---|---|
| 15 | Kavşak ekleme | `kavsakEkle` sonrası listede 2 kavşak var; ilk kavşak yerinde, yeni kavşak sonda |
| 16 | Geçersiz kavşak olasılığı | Gelme olasılığı 1.5 olan `Kavsak` → `IllegalArgumentException` |
| 17 | Çoklu kavşakta araç akışı | Kavşak 1 olasılık 0.0, Kavşak 2 olasılık 1.0, yeşil 5, kapasite 2, 10 adım: 20 araç gelir, Kavşak 1 boş kalır, 15 araç geçer, Kavşak 2'de KG kuyruğu 5 / DB 0, geri çevrilen yok, park edenler "Otopark 1"de |
| 18 | Kavşaklar tablosu | Yazılan 2 kavşak aynı ad, olasılık ve sırayla okunur; 1 kavşakla yeniden yazınca 1, boş listeyle yazınca 0 kayıt kalır |

K3 modele dokunmadığı için K3'e ait model testi yoktur.

**K4'te yapılmayanlar**
- `simulasyonlar` tablosunda kavşak sayısı ve olasılıkları tutulmuyor. Geçmiş sekmesinde farklı kavşak düzenleriyle yapılmış çalışmalar ayırt edilemez. Bunun için şemaya bir sütun eklemek gerekir (10.3'e göre ekip kararı).
- Kavşaklar birbirine bağlı değildir (bir kavşaktan çıkan araç diğerine gitmez); 8. bölümdeki "bağımsız kavşak" tanımına uygun olarak hepsi doğrudan ortak otoparklara gider.

---

## 9. Canlıya alma

Bu bir masaüstü JavaFX uygulamasıdır. Canlı hali, **GitHub Releases** sayfasından indirilen paketlerdir. Ücretsizdir. İndirme linki proje dokümanının en altına eklenir.

### 9.1 Yöntem

1. **Tek jar:** `maven-shade-plugin` ile bütün bağımlılıkları içeren tek bir jar dosyası üretilir. Giriş noktası `simulator.arayuz.Launcher` sınıfıdır.
2. **İşletim sistemine özel paket:** JDK 21'deki `jpackage` aracıyla, içinde Java'nın da bulunduğu bir paket üretilir. Böylece kullanıcının ayrıca Java kurmasına gerek kalmaz. `jpackage` yalnızca üzerinde çalıştığı işletim sistemi için paket üretebilir; bu yüzden her paket kendi işletim sisteminde üretilir:

| Paket | Nerede üretilir | `jpackage` türü | Release'e yüklenen dosya |
|---|---|---|---|
| Windows | Windows kullanan üyenin bilgisayarında | `--type app-image` | zip dosyası |
| Ubuntu / Debian | Ubuntu kullanan üyenin bilgisayarında | `--type deb` | `.deb` dosyası |
| Fedora | Fedora kullanan üyenin bilgisayarında | `--type rpm` | `.rpm` dosyası |

3. Üç dosya aynı Release'e yüklenir: K1 için `v1.0`, sonraki kademelerde `v2.0` ve devamı. Mac paketi üretilmez.

Not: `.deb` paketi için Ubuntu'da `fakeroot` ve `dpkg-deb`, `.rpm` paketi için Fedora'da `rpm-build` paketinin kurulu olması gerekir.

### 9.2 Zamanlama

- **K1 bitince deneme:** 30–60 dakika ayrılır. Üç paket de üretilir. Her biri **paketi üretenden başka birinin bilgisayarında** açılır; simülasyon çalıştırılır ve veritabanına kayıt yapıldığı kontrol edilir. Bu adım atlanmaz. Paketleme son gün ilk kez denenirse ve sorun çıkarsa, zorunlu bir teslim kalemi riske girer.
- **Gerçek yayın:** En sonda, ulaşılan kademeyle yapılır.

---

## 10. İş bölümü ve çalışma düzeni

### 10.1 Kimin alanı ne

Her kişi kendi alanını modelden ekrana kadar yapar. Böylece sunumda herkes kendi kısmını baştan sona anlatabilir. Pencereye ve yerleşime yalnızca Kişi 3 dokunur. Kişi 1 ve Kişi 2, kendi görünümlerini `guncelle(...)` metoduyla çalışan ayrı parçalar olarak teslim eder.

| | Kişi 1 — Trafik | Kişi 2 — Otopark ve Veri | Kişi 3 — Simülasyon ve Uygulama |
|---|---|---|---|
| **K1 model** | `IsikKontrolcusu`, `SabitKontrolcu`, `TrafikIsigi`, `Yol`, `Kavsak` | `ParkYeri`, `Otopark`, `OtoparkDoluException` | `Simulasyon`, `AdimRaporu`, `SimulasyonSonucu` |
| **K1 veri** | — | `VeritabaniYoneticisi`, `ParkKaydi`, `VeriErisimException` | — |
| **K1 arayüz** | `KavsakGorunumu` (bölge B) | `OtoparkGorunumu` (bölge C), `GecmisGorunumu` (bölge H, I) | `UygulamaFx`, `Launcher`, bölge A, D, E, F, G; `stil.css`'in sahibi |
| **K1 test** | 4, 5, 6 | 1, 2, 3, 10 | 7, 8, 9 |
| **K2** | `AkilliKontrolcu`, `Ambulans` | Çoklu otopark, ücret çarpanı, `YonlendirmeSistemi`; bunların `Simulasyon`'a bağlanması (6.1'deki tablo) | İkinci constructor, karşılaştırma, ışık tipi seçimi |
| **K3** | Araç animasyonu ve görünümü | Grafikler | Koyu tema, kaydırıcılar, genel görsel düzen |
| **K4** | Çoklu kavşak çizimi | `kavsaklar` tablosu | Kavşak ekleme akışı |
| **Canlıya alma** | Kendi işletim sisteminin paketi | Kendi işletim sisteminin paketi | Kendi işletim sisteminin paketi ve Release |

### 10.2 Çalışma sırası

**Gün 0 — hep birlikte (2–3 saat):**
1. Maven projesi kurulur: `pom.xml`, paketler, `.gitattributes`. Üç bilgisayarda da boş bir JavaFX penceresi `mvn javafx:run` ile açılır.
2. `Arac`, `Otomobil`, `Motosiklet`, `Kamyon`, `Ayarlar` ve `IsikKontrolcusu` birlikte yazılır. Herkesin kodu bunlara bağlıdır.
3. `stil.css` (5.9'daki değişkenler ve bütün sınıflar) ve yazı tipi dosyaları eklenir.
4. Bu dosyadaki diğer bütün sınıflar, içleri boş metotlarla iskelet olarak oluşturulur. `UygulamaFx` iskeleti, bölgeleri 5.8'deki yerlerinde boş olarak gösterir. Hepsi `main`'e gönderilir. Böylece herkes diğerlerini beklemeden kendi kısmını yazabilir ve kendi görünümünü pencerede görebilir.

**Sonra paralel çalışma:**
- Herkes kendi dalında çalışır (örneğin `kisi1-trafik`).
- Kendi kısmı derlendiğinde ve testleri geçtiğinde `main` ile birleştirilir.
- Birleştirmeden önce `main`'in son hali kendi dala çekilir ve bir kez çalıştırılır; çakışmalar böylece erken görülür.
- Herkes yalnızca kendi dosyalarını değiştirir. Başkasının dosyasında değişiklik gerekiyorsa o kişiye söylenir.

**Kademe sonu — hep birlikte:** Uçtan uca deneme, "bitti sayılır" listesinin kontrolü, kod okuma turu ve ekran görüntülerinin alınması.

### 10.3 Değişiklik kuralı

Bu dosyadaki bir `public` imza, adım sırası, veritabanı şeması, yerleşim ya da CSS sınıfı değişecekse sıra şöyledir: önce ekipte konuşulur, sonra bu dosya güncellenir, en son kod değiştirilir. Bir sınıfın iç kısmını değiştirmek için kimseye sormak gerekmez.

### 10.4 Claude Code ile çalışma

Ekip kodu Claude Code ile yazabilir. Repodaki `CLAUDE.md` dosyası Claude Code tarafından otomatik okunur. Bu dosya Claude'u bu tasarıma ve ders seviyesine bağlar. Ancak Claude'un yazdığı kodun sahibi o kodu teslim eden kişidir: hoca kodu soracağı için, `main`'e giren her satırın o kişi tarafından anlaşılmış ve anlatılabilir olması gerekir.

---

## 11. Doküman ve sunum

### 11.1 Proje dokümanının bölümleri (kurallardaki sırayla)

| Bölüm | Bu dosyadaki kaynağı |
|---|---|
| 1. Giriş / Proje Tanımı | Bölüm 2: ne simüle edildiği, amaç, kapsam |
| 2. Tasarım | 5.2'deki adım akışından **akış diyagramı**; 5.5–5.7'den **sınıf diyagramı** ve paket yapısı; 5.6'dan veritabanı şeması diyagramı |
| 3. Kullanılan Teknolojiler | JavaFX, SQLite/JDBC, Maven, jpackage (bölüm 4 ve 9) |
| 4. Kodların Açıklanması | Bölüm 1'deki her kriter için kısa bir kod parçası (kodun tamamı değil) |
| 5. Arayüz / Ekran Görüntüleri | Toplam **8–10 görsel**; her kademenin sonunda alınır |
| 6. Proje Çıktıları / Test Senaryoları | 5.10 ve 6.2'deki testler ve sonuçları; K2'deki karşılaştırma tablosu |
| 7. Canlıya Alma | Bölüm 9; indirme linki dokümanın en altında |
| 8. Kaynakça | Bakılan dokümantasyon ve linkler |

Dokümanın ilgili bölümleri her kademe biterken yazılır; sona bırakılmaz.

### 11.2 Sunum

Her kişi 10.1'deki kendi alanını anlatır: hangi sınıfları yazdığını, kendi kısmında hangi OOP kavramlarının nerede kullanıldığını, yardım ettiği kısımları ve kendi kısmının ekranda çalışan halini.
