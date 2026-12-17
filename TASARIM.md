# TASARIM — Akıllı Trafik ve Otopark Yönetim Simülatörü

Bu belge projenin tasarımıdır. Kod bu belgeye uyar; tasarım değişirse önce bu belge güncellenir.

## 1. Ne simüle ediliyor?

Yukarıdan bakılan bir şehir: ızgara düzeninde 48 ışıklı kavşak, onları birbirine bağlayan çift yönlü yollar,
şehrin kenarında 28 giriş/çıkış kapısı (kenara varan her yolda bir tane) yol kenarında 8 çok katlı otopark, 10 bina ve 8 düğmeli yaya geçidi.

- Simülasyonun bir takvimi vardır: 1 simülasyon saniyesi takvimde 1 dakikadır (bir gün 24 dakika sürer). Başlangıç 21 Aralık Pazartesi 06:30.
- Yoğun saatlerde (07-09 ve 17-19) şehre 1,6 kat, gece (23-06) 0,4 kat araç girer.
- Araçlar kapılardan şehre girer. Bir kısmı (%65) park etmek ister, geri kalanı şehirden geçip başka bir kapıdan çıkar.
- Araçlar şeritte sağdan gider, öndeki araca ve kırmızı ışığa göre yavaşlar ve durur.
- Her kavşağa gelmeden önce hedefine giden en kısa yolu hesaplar ve yön seçer (sinyal verir).
- Park etmek isteyen araç otoparka girer, bir süre park eder, sonra çıkıp şehri terk eder.
- Park eden araçtaki insanlar iner, yandaki binaya yürür, sonra dönüp aynı araçla çıkar.
- Ambulans hastaneden, polis karakoldan, itfaiye kendi binasından düğmeyle gönderilir; önlerindeki kavşakların ışıkları onlara yeşil yanar. Yolda yaklaştıkları araçlar (iki yönde de) kenara çekilir, acil araç orta çizgi üzerinden geçer.

İki "akıllı" sistem vardır; ikisi de kullanıcı tarafından açılıp kapatılır, böylece fark ekranda görülür:

| Sistem | Klasik mod | Akıllı mod |
|---|---|---|
| Trafik ışıkları | Her yön sırayla 6 sn yeşil (sabit süre) | Bekleyen aracı en çok olan yöne yeşil; kimse beklemiyorsa yeşil uzar, yeşil yön boşalınca erken biter |
| Rota | En kısa yol (uzunluk) | En kısa yol + yoğunluk cezası (şeritteki her araç maliyeti artırır), araçlar sıkışık yoldan kaçar |
| Yaya geçidi | İstek varsa yayalar tur sonunda (son yönden sonra) geçer | Bekleyen yaya sayısı en uzun araç kuyruğuyla karşılaştırılır; yayalar kalabalıksa hemen geçer |
| Otopark | Araç en yakın otoparka gider; doluysa kapıdan döner, sıradakini dener | Merkezi yönetim boş yeri olan en yakın otoparkta araca yer **rezerve eder**; araç boşuna dolaşmaz |

Her iki modda da: acil araca öncelik, otopark ücretinin doluluğa göre artması (dinamik ücret).

## 2. Harita

İki şehir aynı yöntemle kurulur: `Harita.izgaraKur(satir, sutun)` kavşakları, yolları ve kapıları ızgaraya dizer; kavşak araları
yatayda 260, dikeyde 240 birimdir, kenarlarda 180 ve 130 birim boşluk kalır. Kavşaklar soldan sağa, yukarıdan aşağıya numaralanır.

| Şehir | Kullanıldığı yer | Izgara | Boyut | Kavşak | Kapı | Yol | Otopark | Bina | Yaya geçidi |
|---|---|---|---|---|---|---|---|---|---|
| `Harita.buyukSehir` | Uygulama | 6 x 8 | 2180 x 1460 | 48 | 28 | 110 | 8 | 10 | 8 |
| `Harita.ornekSehir` | Testler: kurallar küçük şehirde elle hesaplanabilir | 3 x 4 | 1140 x 740 | 12 | 14 | 31 | 4 | 5 | 4 |

### Büyük şehrin otoparkları ve binaları

"Blok (i, j)": sol üst köşesi i. satır, j. sütundaki kavşak olan blok (0'dan başlar). Otopark bloğun bir kenarındaki şeride, bina başka bir kenarına bakar;
park edenler yola çıkmadan, bloğun içinden yürür.

| Otopark | Blok | Kat x yer = kapasite | Engelli | Şarj | Taban ücret | Binası |
|---|---|---|---|---|---|---|
| Merkez | (1, 3) | 3 x 12 = 36 | 3 | 4 | 20 TL | AVM |
| Çarşı | (2, 2) | 2 x 10 = 20 | 2 | 2 | 15 TL | Karakol |
| Hastane | (3, 5) | 2 x 12 = 24 | 4 | 2 | 25 TL | Hastane |
| Park | (2, 4) | 2 x 10 = 20 | 2 | 2 | 15 TL | Okul |
| Plaza | (0, 5) | 3 x 10 = 30 | 2 | 3 | 20 TL | AVM |
| Kampüs | (4, 2) | 2 x 10 = 20 | 2 | 2 | 10 TL | Okul |
| İstasyon | (0, 1) | 2 x 10 = 20 | 2 | 2 | 15 TL | Karakol |
| Sahil | (3, 0) | 2 x 10 = 20 | 3 | 2 | 15 TL | Hastane |

Ayrıca iki itfaiye vardır. Kazaya, türünün en yakın binasındaki ekip gider (`Harita.binaBul(tur, nokta)`). Ortadaki blok (2, 3) şehir parkıdır.
Başlangıç yoğunluğu 90 araç/dk'dır.

### Küçük şehir

```
        Kuzey 1    Kuzey 2    Kuzey 3    Kuzey 4
           |          |          |          |
Batı 1 -- K1 ------- K2 ------- K3 ------- K4 -- Doğu 1     (O4: K3->K4 şeridi)
           |          |          |          |
Batı 2 -- K5 ------- K6 ------- K7 ------- K8 -- Doğu 2
           |  (O2: K5->K6)  (O1: K7->K6)    |  (O3: K8->K12)
Batı 3 -- K9 ------- K10 ------ K11 ------ K12 -- Doğu 3
           |          |          |          |
        Güney 1    Güney 2    Güney 3    Güney 4
```

- Kavşaklar: x = 180, 440, 700, 960; y = 130, 370, 610. Kavşak kutusunun yarı genişliği 22 birim.
- Kapılar (SehirGirisi): şehrin kenarına varan her yol bir kapıyla dışarı açılır: kuzey ve güneyde her sütunda, batı ve doğuda her satırda.
- Yollar: komşu kavşaklar arası 17 yol + 14 kapı yolu = 31 yol, her biri 2 şerit (62 şerit).
- Otoparklar bir şeridin sağ kenarına bağlıdır; yalnızca o şeritten girilir ve o şeride çıkılır:

| Ad | Şerit | Kat x yer = kapasite | Engelli yeri | Şarj yeri | Taban ücret |
|---|---|---|---|---|---|
| O1 Merkez | K7 -> K6 | 3 x 8 = 24 | 2 | 3 | 20 TL |
| O2 Carsi | K5 -> K6 | 2 x 6 = 12 | 1 | 0 | 15 TL |
| O3 Hastane | K8 -> K12 | 2 x 8 = 16 | 3 | 2 | 25 TL |
| O4 Park | K3 -> K4 | 2 x 6 = 12 | 1 | 2 | 15 TL |

- **Otopark yerleşimi** yer sayısından hesaplanır (`Otopark.yerIleri`, `yerIceri`): her katta ortada 20 birimlik koridor, iki yanında
  karşılıklı iki sıra yer vardır. Yer 14 x 24 birimdir, araç boylamasına girer. Kattaki yer sayısı tekse yola yakın sıra bir yer uzundur.
  Sıraların ortasında 18 birimlik giriş boşluğu kalır: araç yoldan buradan koridora girer, yerinin önünde döner (`Otopark.parkYolu`);
  inenler koridordan geçip karşı boşluktan binaya yürür (`Otopark.yurumeYolu`).
- Araçlar otoparkı alttan doldurur; özel yerler (şarj, engelli) zemin kattadır. Haritada yalnızca zemin kat çizilir: üst kata giden araç
  koridorun girişindeki rampada haritadan kaybolur. Bütün katlar otopark penceresinde görünür.
- Düğmeli yaya geçitleri dört kavşağın birer kolundadır, otoparkların yanında: K4 (K3 kolu), K5 (K6 kolu), K6 (K10 kolu), K12 (K11 kolu).
- Binalar bir şeridin sağ kenarındadır. Her otoparkın bloğunda, öbür yola bakan bir bina vardır; park edenler yola çıkmadan, yürüme yolundan oraya gider:

| Bina | Şerit | Otoparkı | Acil aracı |
|---|---|---|---|
| AVM | K2 -> K3 | Merkez | |
| Karakol | K10 -> K9 | Çarşı | Polis |
| Hastane | K12 -> K11 | Hastane | Ambulans |
| Okul | K8 -> K7 | Park | |
| İtfaiye | K8 -> K4 | | İtfaiye |

- Ortadaki blok (K6-K7-K10-K11 arası) şehir parkıdır (ağaçlar, gölet); boş yerlerde süs binaları vardır: parka yakın bloklarda ofisler, sonra dükkanlar, şehrin kenarında bahçeli evler.
  Bunlar yalnızca süstür, modelde yoktur.

### Geometri
- Şerit, yolun ortasından 7 birim sağa kaydırılmış düz bir çizgidir. Sağ taraf, ilerleme yönü `(dx, dy)` iken `(-dy, dx)` yönüdür (ekranda y aşağı doğru büyür).
- Şerit kavşak tarafında kavşak yarıçapı kadar kısaltılır; kapı tarafında kısaltılmaz.
- Araç şerit üzerindeki konumunu tek bir sayıyla tutar: şeridin başından itibaren ön tamponunun mesafesi (`konum`).
- **Kavşaktan geçiş:** Araç sonraki şeride `konum = -gecisUzunlugu` ile geçer. Konum negatifken araç, eski şeridin bitiş noktasından yeni şeridin başlangıç noktasına
  ikinci dereceden Bezier eğrisiyle çizilir. Kontrol noktası iki şeridin doğrularının kesiştiği köşedir (ızgarada: yatay şeritten geliyorsa `(bitis.x, baslangic.y)`, dikeyden geliyorsa `(baslangic.x, bitis.y)`). Düz gidişte eğri düz çizgi olur.
  Araç geldiği şeridi hatırlar: arka tamponu eğrinin de gerisindeyse o şeridin üzerinde, şerit sonundan geriye doğru çizilir
  (U dönüşünde kontrol noktası başlangıçla aynıdır, eğriden geriye doğru bir yön çıkmaz).

## 3. Sınıflar ve sorumlulukları

Paketler: `trafik.model` (JavaFX'ten bağımsız simülasyon), `trafik.kayit` (dosyaya kaydetme), `trafik.arayuz` (JavaFX ekranı).

### trafik.model

| Sınıf | Tür | Sorumluluk |
|---|---|---|
| `Nokta` | sınıf | x, y koordinatı; uzaklık, ara nokta, Bezier eğrisi noktası, kırık çizgi üzerinde ilerleme |
| `Dugum` | **abstract** | Haritadaki bir düğüm: ad, konum, gelen ve çıkan şeritler. Soyut metotlar: `getYaricap()`, `gecisIzniVar(Serit gelen, Arac arac)` |
| `Kavsak` | Dugum'dan türer | Trafik ışığı: hangi gelen şeridin yeşil olduğu, faz (YESIL/SARI), geçen süre. Yaya geçidi varsa yeşillerin arasında yayalara sıra verir. Işık kontrolcüsünü kullanır, acil araca öncelik verir |
| `SehirGirisi` | Dugum'dan türer | Şehrin kenarındaki kapı. Araçlar buradan doğar, buraya varınca şehirden çıkar |
| `Hedef` | **interface** | Aracın gidebileceği yer: bir şerit ve üzerindeki nokta. `SehirGirisi`, `Otopark`, `Kaza` ve `Bina` uygular; rota ve araç hangisine gidildiğini bilmeden çalışır |
| `Takvim` | sınıf | Simülasyon süresini takvim tarihine ve saatine çevirir; saate göre trafik katsayısını verir |
| `Kaza` | sınıf, `Hedef` | Şeritteki kaza: kazalı araç, ekip (polis ve ambulans), kalan müdahale süresi |
| `Yol` | sınıf | İki düğüm arasındaki çift yönlü yol: iki şerit, kapalı/açık durumu, süreli yol çalışması (çalışma sürerken yol kapalıdır) |
| `Serit` | sınıf | Tek yönlü şerit: geometri, üzerindeki araçlar (öndekinden arkadakine sıralı), kavşağa en son giren araç, boşluk sorguları |
| `Arac` | **abstract** | Konum, hız, hedef, durum, bekleme süresi, içindeki insanlar; hareket kuralı (`ilerle`), çizim konumu ve açısı. Soyut: `getMaxHiz()`, `getTurAdi()` |
| `Otomobil` | Arac'tan türer | Normal araç; rastgele renk ve hız, park edebilir |
| `ElektrikliOtomobil` | Otomobil'den türer | Bataryası gittikçe azalan otomobil; azalınca şarj yeri ister, şarj yerinde park ederken dolar |
| `AcilArac` | **abstract**, Arac'tan türer | Göreve giden araç: park etmez, `oncelikliMi()` true döner; kavşaklar ona yeşil yakar, araçlar yol verir. Üssü olan binadan çıkar |
| `Ambulans`, `Polis`, `Itfaiye` | AcilArac'tan türer | Yalnızca boy, hız, renk, ad ve üste ayrılır |
| `YolVerme` | sınıf | Acil araca yol verme kuralları: kim kenara çekilir, acil araç ne zaman ortadan gider |
| `HavaDurumu` | enum | ACIK, YAGMURLU, KARLI; her birinin hız ve fren katsayısı |
| `AracDurumu` | enum | YOLDA, PARKA_GIRIYOR, PARKTA, PARKTAN_CIKIYOR, AYRILDI |
| `Bina` | sınıf, `Hedef` | Hastane, karakol...: içindeki insanlar, yola çıkmayı bekleyen acil araçlar, kapısı |
| `BinaTuru` | enum | HASTANE, KARAKOL, ITFAIYE, AVM, OKUL |
| `Ziyaret` | sınıf | Park eden araçtan inen insanların binaya gidip aynı araca dönmesi: aşaması ve yürüyenlerin yeri |
| `ZiyaretAsamasi` | enum | BINAYA_GIDIYOR, BINADA, ARACA_DONUYOR, BITTI |
| `YayaGecidi` | sınıf | Düğmeli yaya geçidi: bekleyen ve geçen yayalar, ışığa istek, geçiş süresi, çizim konumları |
| `Insan` | sınıf | Bir insan: adı ve kıyafetinin rengi. Araca binince haritadan kaybolur ama aynı nesne olarak aracın listesinde durur |
| `IsikRengi` | enum | YESIL, SARI, KIRMIZI, SONUK (elektrik kesik) |
| `IsikKontrolcusu` | **interface** | Bir kavşağın yeşilinin ne zaman biteceğine, sıradaki yeşile ve yayaların geçip geçmeyeceğine karar verir |
| `SabitSureliKontrol` | IsikKontrolcusu'nu uygular | Her yöne sırayla 6 sn yeşil; istek varsa tur sonunda yayalar |
| `AkilliKontrol` | IsikKontrolcusu'nu uygular | Bekleyen araç ve yaya sayısına göre karar |
| `Otopark` | sınıf | Bir ya da birkaç katın `ParkYeri` dizisi (`katNo(i)`), rezervasyon, park etme/çıkma, dinamik ücret, gelir, açık/kapalı, yer koordinatları |
| `ParkYeri` | sınıf | Tek bir park yeri: tipi ve içindeki araç (boş, rezerve ya da dolu); bir aracın buraya uygun olup olmadığını söyler |
| `YerTipi` | enum | NORMAL, ENGELLI, SARJ |
| `OtoparkKaydi` | sınıf | Otopark defterinin bir satırı: araç, giriş, çıkış, ücret. Her otopark son 200 kaydını tutar |
| `Bildirim` | sınıf | Otoparkın haritada kısa süre gösterdiği haber: giriş, çıkış, dolu, kapandı |
| `SarjKaydi` | sınıf | Harcama günlüğünün bir satırı: araç, otopark, zaman, kWh, tutar |
| `SarjGunlugu` | sınıf | Bütün şarj kayıtları; bir dönemin kayıtlarını ve dilim (saat/gün) toplamlarını verir |
| `Donem` | enum | GUNLUK, HAFTALIK, AYLIK: bir anın o dönemde olup olmadığını ve hangi dilime düştüğünü söyler |
| `OtoparkDoluHatasi` | Exception'dan türer | Dolu ya da kapalı otoparka park etmeye çalışınca fırlatılır |
| `OtoparkYonetimi` | sınıf | Araca hangi otoparka gideceğini seçer (klasik: en yakın; akıllı: araca uygun boş yeri olan en yakın + rezervasyon). `otoparkSec(arac, enFazlaMesafe)` yalnızca yol boyunca o mesafe içindeki otoparklara bakar |
| `Harita` | sınıf | Düğümler, yollar, otoparklar, binalar; iki şehri kurar; en kısa rota (Dijkstra); tıklanan yolu/otoparkı bulur |
| `Istatistik` | sınıf | Giren/çıkan/park eden araç, park bulamayan (park etmek isteyip park edemeden şehirden çıkan), yeniden yönlendirme, gelir, ortalama bekleme |
| `Simulasyon` | sınıf | Bütün modeli bir arada tutar ve `adim(dt)` ile ilerletir; araç üretir, kullanıcı komutlarını uygular, olay günlüğü tutar |

### trafik.kayit

| Sınıf | Sorumluluk |
|---|---|
| `KayitYoneticisi` | Simülasyonun durumunu metin dosyasına yazar ve dosyadan geri kurar |
| `KayitHatasi` | Exception'dan türer; dosya yok, okunamıyor ya da bozuksa fırlatılır |

### trafik.arayuz

| Sınıf | Sorumluluk |
|---|---|
| `Baslat` | `main` metodu; JavaFX'i başlatır (tek jar paketinde ana sınıf budur) |
| `Uygulama` | `Application`'dan türer; pencere, üst çubuk, animasyon döngüsü (`AnimationTimer`), fare tıklamaları |
| `HaritaCizici` | Çizim sırasını yönetir, her parçayı aşağıdaki sınıflara çizdirir; seçili aracın rotasını ve hedef işaretlerini çizer |
| `Gorunum` | Yakınlaştırma ve kaydırma: ölçek, ekran-harita koordinat çevirisi |
| `Cizim` | Bütün çizicilerin kullandığı küçük çizim işleri ve ortak renkler |
| `YolCizici` | Yollar, çizgiler, kapalı yol, kaza şeridi, ışıklar, yaya geçitleri. Yol genişliği modeldeki `Serit.GENISLIK`'ten türetilir |
| `OtoparkCizici` | Otoparkın zemin katı: koridor, çizgili yerler, rezervasyonlar |
| `EtiketCizici` | Haritadaki bütün yazılar |
| `InsanCizici` | Bir insanı üstten çizer |
| `HavaCizici` | Haritanın üstüne yağmur ya da kar çizer |
| `SehirSusleri` | Şehrin süsleri: blokları bölgelere ayırır, süs binalarını ve ağaçları yerleştirir (sabit tohumla rastgele; modelde yoktur) |
| `SehirParki` | Parkın göleti, yolları, bankları, ağaçları |
| `Gezgin` | Parkta gezen insan: kapalı bir yolu sabit hızla yürür |
| `BinaCizici` | Modeldeki binaları ve otoparktan onlara giden yürüme yolunu çizer |
| `SusBinasi` | **abstract** süs binası: gölge ve düzenli pencereler burada; çatı ve cephe soyut metotlardır |
| `Konut`, `Ofis`, `Dukkan` | SusBinasi'ndan türer; kendi çatısını ve cephesini çizer |
| `Agac` | Süs ağacı |
| `AracCizici` | Aracı çizer: gövde, camlar, farlar, stop lambaları, sinyal; acil araçta çakar |
| `KontrolPaneli` | Sağdaki panel: düğmeler, kaydırıcılar, mod seçimleri, istatistikler, grafik, olay günlüğü |
| `OtoparkPenceresi` | Haritada tıklanan otoparkın penceresi: doluluk, kapat/aç, katların görünümü, giriş-çıkış defteri |
| `KatGorunumu` | **abstract**; otoparkın bütün katlarının görünümü. `Platform.isSupported(SCENE3D)` ise 3D, değilse 2D alt sınıfı kurar |
| `KatGorunumu3D` | `SubScene` + `PerspectiveCamera`: beton katlar, kenar duvarı, kolonlar, park çizgileri; ölçüler otoparktan gelir. Fareyle döndürülür, kamera yapının tam sığdığı uzaklığa gelir |
| `Arac3D` | 3D otomobil: alçak gövde, geride küçük kabin, 4 tekerlek, farlar; rezervasyon için tel kutu |
| `KatGorunumu2D` | 3D desteklenmiyorsa: her kat karşılıklı iki sıra kutu |
| `RaporPenceresi` | Şarj harcama raporu: dönem seçimi, toplam, çubuk grafik (`BarChart`), harcama listesi |
| `AracBalonu` | Seçili aracın yanında duran bilgi balonu: hedef, durum, bekleme |

## 4. Bir simülasyon adımında olanlar — `Simulasyon.adim(dt)`

Arayüz her karede geçen süreyi hız çarpanıyla çarpar ve en fazla 1/30 sn'lik parçalar halinde `adim` çağırır.

1. `sure += dt`.
2. **Araç üretimi:** `uretimSayaci += dt * suAnkiYogunluk() / 60` (kaydırıcıdaki yoğunluk x `Takvim.yogunlukCarpani`). Sayaç 1'i geçtikçe rastgele bir kapıda (yolu açık ve girişi boşsa) yeni Otomobil doğar.
   %65 ihtimalle park etmek ister (`parkEtmekIstiyor`): `OtoparkYonetimi.otoparkSec` hedef otopark seçer. Park istemiyorsa ya da otopark seçilemezse
   hedefi başka bir kapıdır; park etmek isteyen araç bu isteği park edene ya da şehirden çıkana kadar taşır (aşağıda: yolda arama).
   Yola çıkan her araca (acil araçlar dahil) 1-4 insan biner (`Arac.bindir`).
3. **Işıklar:** her `Kavsak.guncelle(dt)`:
   - Gelen şeritlerden birinde acil araç varsa o şerit öncelikli: yeşil başka şeritteyse sarıya geçilir, sarı bitince yeşil ona verilir.
   - Yoksa YESIL fazında `kontrolcu.yesilBitsinMi(...)` true ise SARI'ya geçilir; SARI 1,5 sn sürer, sonra `kontrolcu.sonrakiYesil(...)` yeşil olur.
   - **Yaya geçidi** (`YayaGecidi`): her geçide gündüz dakikada ortalama 10 yaya gelir (araçlar gibi yoğun saatte 1,6, gece 0,4 kat); kullanıcı geçide
     tıklayarak da ekler. 4 yaya birikince ya da ilk gelen 20 sn bekleyince ışığa istek gider. Sarı bitip kavşak boşalınca kontrolcüye
     `yayalarGecsinMi` sorulur: evet ise bütün yönler kırmızı kalır ve bekleyenlerin hepsi 5 sn'de karşıya geçer, sonra yeni yeşil yanar.
     İki yeşil arasında en çok bir kez geçilir. Başlamış geçiş kesilmez; acil araç yaklaşırken yeni geçiş başlamaz.
     Elektrik kesikken istek varsa yayalar kavşağın ilk boş anında (2 sn boş kalınca) geçer, araçlar onları bekler.
4. **Araçlar:** her araç durumuna göre:
   - **YOLDA:** `bosluk` hesaplanır = aracın ön tamponunun gidebileceği en uzak mesafe:
     - öndeki aracın arka tamponuna kadar, 6 birim güvenlik payı bırakarak (öndeki yoksa ve sonraki şerit belliyse, sonraki şeritteki son araca bakılır);
     - aynı şeritten kavşağa benden hemen önce giren araç (öncü) başka yöne dönse de, arka tamponu kavşaktan çıkana kadar ona da güvenlik payı
       bırakılır: başka şeride geçtiği için "öndeki araç" olarak görünmez ama hâlâ önümdedir. İkimizin yolu kavşak girişinde (geldiğimiz şeridin
       sonunda) başlar; iki konum da o noktadan ölçülür. Şerit kavşağa en son gireni, araç da girerken öncüsünü hatırlar. Öncü önümde değilse
       (bir tur atıp aynı şeritten yeniden girdiysem) yok sayılır.;
     - hedef otopark bu şeritteyse otopark girişine kadar;
     - şeridin sonundaki düğüm `gecisIzniVar` vermiyorsa şerit sonuna (durma çizgisi) kadar.
     Sonra `arac.ilerle(dt, bosluk)`:
     `hedefHiz = min(maxHiz, sqrt(2 * 120 * bosluk))` (durma mesafesi formülü: bu hızla gidersem bosluk içinde durabilirim).
     Hava durumu iki sayıyı da küçültür: yağmurda en yüksek hız x 0,85 ve fren x 0,6; karda hız x 0,7 ve fren x 0,35.
     Araç yavaşlasa da frenleme mesafesi uzar (yağmurda yaklaşık 1,2, karda 1,4 kat), bu yüzden kırmızıya daha erken yavaşlar.
     Hız hedefin altındaysa 60 birim/sn² ivmeyle artar, üstündeyse hemen hedefe iner. Araç bosluk'tan fazla ilerleyemez.
     Hız 3'ün altındaysa bekleme süresine eklenir.
   - **Engelli yeri:** araçların %10'u engelli aracıdır. Engelli yerine yalnızca onlar park eder; engelli aracı önce engelli yerine,
     orası doluysa normal yere girer. Yalnızca engelli yeri boşsa otopark normal araç için doludur.
   - **Elektrikli araç ve şarj:** araçların %25'i elektriklidir (50 kWh batarya, birim yolda 0,002 kWh harcar, şehre %15-95 dolu girer).
     Doluluk %40'ın altındaysa araç park etmek ister ve önce şarj yeri olan en yakın otopark aranır; yoksa normal park yeri aranır.
     Şarj yerine yalnızca bu araçlar girer. PARKTA iken saniyede 0,8 kWh alır; otoparktan çıkarken aldığı enerji (kWh başına 9 TL)
     `SarjGunlugu`ne yazılır. Park ücreti otoparkın geliridir, şarj tutarı ona eklenmez; raporda ayrı görünür.
   - Otopark girişine vardıysa `Otopark.parkEt` denenir: başarılıysa ücret alınır, durum PARKA_GIRIYOR olur.
     `OtoparkDoluHatasi` yakalanırsa araç bu otoparkı "denendi" listesine ekler, yönetimden yeni otopark ister (yoksa bir kapıya yönelir ve yolda aramayı sürdürür), olay günlüğüne yazılır.
   - Şerit sonunu geçtiyse: sonu SehirGirisi ise araç şehirden ayrılır (istatistiğe bekleme süresi eklenir; park etmek isteyip edemediyse "park bulamayan" bir artar);
     Kavsak ise rotasının ilk şeridine geçer. Park etmek isteyip hedefi olmayan araç burada yönetime yeniden sorar (yolda arama), sonra yeni şerit için `yonSec` yapılır.
   - **Yolda arama:** `OtoparkYonetimi.otoparkSec(arac, YOLDA_ARAMA_MESAFESI)` ile yalnızca yol boyunca 400 birim içindeki otoparklara bakılır.
     Sınır olmasa uzaktaki araç, boşalan yeri yakındaki araçtan önce kapar ve yer o gelene kadar boş bekler (60 araç/dk'da park eden sayısı düşüyordu).
     Hedefi olan araç yolda hedef değiştirmez; yalnızca hedefi dolar ya da kapanırsa yenisini arar.
   - **Acil araca yol verme** (`YolVerme`; her YOLDA aracın ilerlemesinden önce). Ambulans, polis ve itfaiye aynı kurallara uyar.
     - **Acil araç** yol boşken kendi şeridinden gider. Bulunduğu yolda ona yol veren (kenara çekilmiş ya da çekilen) araç varken
       yolun ortasına kayar (`ORTAYA_KAYMA` = -7); yol veren kalmayınca şeridine döner.
     - **Acil araç nerede?** Kavşağa giren araç, arka tamponu eski şeritten çıkana kadar o şeritte de vardır (`seritteKonum`).
       Bu yüzden eski şeritte kenara çekilmiş araçlar, acil aracın arkası yanlarından geçene kadar kenarda kalır.
     - **Arkadan gelirse** (aynı şeritte, `KENARA_CEKILME_MESAFESI` = 120 içinde, arka tamponu henüz aracın önünü geçmemiş):
       otomobil kenara çekilip durur, kavşağa da girmez. Kavşağın içindeki araç durmaz ve çekilmez, önce kavşaktan çıkar.
     - **Karşıdan gelirse** (aynı yolun öbür şeridinde, 120 içinde, henüz yanından geçmemiş): otomobil kenara kayar ama durmaz,
       kenardan yoluna devam eder. Durursa acil aracın çıkacağı kavşağı tıkayabilirdi.
     - **İki acil araç karşılaşırsa** ikisi birden ortadan geçemez: önce yola çıkan (numarası küçük) ortadan gider, öteki onu
       yolun öbür ucundan itibaren görüp kenara kayar.
     - Kenara kaymış acil araç geçmeye çalışmadığı için önündeki otomobiller durmaz, yoluna devam edip kavşağı açar.
     - Ortadaki acil araç tam kenara çekilmiş otomobili engel saymaz (ne şeritteki öndeki araç ne kavşaktaki öncü olarak) ve
       yanından geçer; geçtiği araçların önüne çıktığı için şeritteki sırası konuma göre yeniden dizilir.
     - Acil araç yaklaşırken yola çıkılmaz: otoparktan ya da kapıdan çıkacak araç, çıkacağı yerde yol vermesi gerekiyorsa bekler.
     - `yanKayma` şerit ortasından uzaklıktır (artı sağa); hedefine `YAN_KAYMA_HIZI` (16 birim/sn) ile yaklaşır. Kenar +4 birimdir.
     - Ölçüler: şerit 14, otomobil 9, acil araç 10 birim geniş. Kenardaki araçlar yol ortasından 11 birim uzakta, acil araç orta
       çizgide: arada 1,5'er birim kalır.
   - **Acil araç çıkışı:** araç, üssünün önünde (kendi boyu ve arkasında 40 birim) yer açılınca şeride girer. O beklerken arkadan gelen otomobiller
     binanın önünü boş bırakır. Düğmeyle gönderilen araç üssüne en uzak kapıya gidip şehirden çıkar.
   - **Acil aracın ayrıcalıkları:** kapatılmış ya da yol çalışması olan yola da girer; gideceği şeritte yer aramaz, çünkü oradaki
     araçlar ona kenara çekilir (`Serit.girilebilirMi`, `Kavsak.gecisIzniVar`).
   - **Kaza** (`Kaza`; kullanıcı düğmeyle ya da yol menüsünden oluşturur, kendiliğinden olmaz):
     1. Seçilen otomobil olduğu yerde durur, yalnızca onun şeridi kapanır; bütün araçlar yön seçimini yeniler.
        Ekip arkadan geleceği için şerit bir kavşaktan başlamalı ve araç şeridin en az 90 birim ilerisinde olmalıdır. Önünde bina olan şeritte kaza olmaz (acil araç çıkışı tıkanırdı).
        Kazalı araç kaldırıma doğru savrulur; karşıdan yolun ortasından gelen acil araç ona değmez.
     2. Polis karakoldan, ambulans hastaneden çağrılır; hedefleri kazalı aracın hemen arkasıdır. O şeride yalnızca bu ekip girebilir.
     3. İkisi de kazanın 60 birim yakınında durunca 12 sn'lik müdahale başlar.
     4. Süre dolunca kazalı araç kaldırılır, şerit açılır, ekip üssüne döner (binaya varınca haritadan çıkar). Siren, ekip aracı kaza şeridinden çıkıp
        kendi şeridine dönünce susar; daha erken susarsa kenarda duran araçların yanından geçemez.
     Olay yerinde bekleyen ekip kavşaktan geçmeyeceği için ışığı kendine çevirmez.
   - **PARKA_GIRIYOR:** 1,6 sn'de girişten koridora, oradan yerine girer, sonra PARKTA.
   - **PARKTA:** park süresi (60-120 sn, takvimde 1-2 saat) dolunca ve inenler dönünce PARKTAN_CIKIYOR olur.
     Otoparkın yanında bina varsa araç yerine girince içindekiler iner (`Ziyaret`): otoparkın arkasındaki kaldırımdan binaya yürür
     (saniyede 10 birim), içeride kalır ve araç çıkmadan yetişecek kadar önce geri yürür. Aynı `Insan` nesneleri araçtan binanın listesine,
     oradan yine aynı araca geçer.
   - **PARKTAN_CIKIYOR:** 1,6 sn'de yerinden geri çıkıp koridordan yola ilerler; şeritte otopark önü boşsa yerini boşaltıp şeride girer, rastgele bir kapıya yönelir, YOLDA olur.
5. AYRILDI durumundaki araçlar listeden silinir.

### Yön seçimi — `Simulasyon.yonSec(arac)`
Araç bir şeride girdiğinde (ve yol kapanınca/açılınca) çağrılır:
- Şerit bir kapıda bitiyorsa sonraki şerit yoktur (araç çıkacak).
- Aracın duracağı hedef bu şeritte ve önündeyse (`Arac.duragiOnunde`) rota boştur. Aynı soru boşluk hesabında, park etmede ve sinyalde de kullanılır.
- Değilse `Harita.rotaBul` ile hedefe en kısa rota bulunur ve araçta saklanır (`rota`); araç kavşakta rotanın ilk şeridine geçer.
  Seçili aracın ekrandaki rotası bu listedir; yeniden hesaplanmaz, böylece çizilen yol aracın gideceği yolla aynıdır.
- Otoparka rota yoksa (yol kapalı) araç o otoparktan vazgeçip yenisini ister. Hiçbir yere rota yoksa açık, kapıya gitmeyen rastgele bir devam şeridi seçilir (kazaya giden ekip şehirden çıkmasın).

### En kısa rota — `Harita.rotaBul` (Dijkstra)
Graf düğümleri **şeritlerdir**; bir şeritten, bittiği düğümden çıkan şeritlere geçilir (U dönüşü hariç, kapalı şeritler hariç).
Maliyet = şerit uzunluğu (+ akıllı trafikte şeritteki araç sayısı x 40). En küçük toplam maliyetli şerit seçilip komşuları güncellenir;
hedef şeride ulaşınca `onceki` bağlantılarından geriye doğru rota çıkarılır. Rota yoksa `null` döner.

### Kavşağa giriş izni — `Kavsak.gecisIzniVar(gelen, arac)`
- Işık YESIL ve sonraki şerit açık ve sonraki şeritte bu araca yer varsa (`Serit.yerVarMi`) izin var.
- Işık SARI ise: fren yapan araç geçmez; fren yapmayan araç yalnızca durma mesafesi kalan yolun `SARIDA_GECME_KATSAYISI` (2) katından uzunsa geçer.
- Işık SONUK ise (elektrik kesintisi) **ilk duran ilk geçer**: kavşak en az 2 sn boş kalmalı (sürücüler sıranın kimde olduğunu anlar), araç çizgide en az 1 sn durmuş olmalı ve çizgidekiler
  içinde en uzun süredir duran o olmalıdır. Önü kapalı olan araç sırada sayılmaz. Acil araç varsa durup beklemeden önce o geçer.
  Elektrik gelince ışık sarıdan başlar: içerideki araç çıkmadan kimseye yeşil yanmaz.
- `SehirGirisi.gecisIzniVar` her zaman true (araç şehirden çıkar).

### Kavşak içindeki çizim
Kavşakta araç bir eğri (ikinci dereceden Bezier) üzerinde çizilir; konumu yeni şeritte eksidir. Aracın arka tamponu eğrinin de gerisindeyse
eski şeridin üzerinde, şerit sonundan geriye doğru çizilir (U dönüşünde eğrinin köşesi başlangıçla aynı noktadır, bu yüzden eski şerit kullanılır).

### Akıllı ışık — `AkilliKontrol`
- `yesilBitsinMi`: en az 3 sn yeşil kalır. Başka yönde bekleyen yoksa yeşil devam eder. 15 sn'yi geçtiyse biter. Yeşil şeritte kavşağa son 80 birimde yaklaşan araç kalmadıysa erken biter.
- `sonrakiYesil`: bekleyen aracı en çok olan şerit; eşitlikte sıradaki.
- `yayalarGecsinMi`: istek varsa ve bekleyen yaya en uzun araç kuyruğu kadar kalabalıksa (ya da 45 sn beklenmişse) evet. Bu durumda yeşil de
  en az süresi dolunca hemen biter. `SabitSureliKontrol` ise yalnızca son yönün yeşilinden sonra evet der.

## 5. Veri saklama

`KayitYoneticisi` simülasyonu `kullanıcı klasörü/.akilli-trafik/kayit.txt` dosyasına düz metin olarak yazar (paketlenmiş .exe'de de yazılabilir bir yer).
Her satır `anahtar=deger`:

```
# Akilli Trafik ve Otopark Simulatoru kayit dosyasi
kayitTarihi=2026-12-11 23:40
sure=312.5
yogunluk=30.0
hava=ACIK
elektrikKesik=false
akilliTrafik=true
akilliOtopark=true
istatistik=giren;cikan;parkEden;parkBulamayan;yenidenYonlendirme;gelir;toplamBekleme;beklemeOlculen
kapaliYol=K6-K7
yolCalismasi=K2-K3;85.0            (ad;kalan süre)
sonrakiId=105
otopark=Merkez;240.0;false           (ad;gelir;kapali)
parktaki=Merkez;4;61;yok;0;false;108.9;38.0    (otopark;park yeri;araç numarası;batarya kWh, elektrikli değilse yok;bu parkta alınan kWh;engelli;giriş;ücret)
sarj=Elektrikli #42;Merkez;130.5;21.1          (araç;otopark;zaman;kWh)
otoparkKaydi=Merkez;Otomobil #66;102.1;139.2;40.0   (otopark;araç;giriş;çıkış;ücret)
```

- **Kaydet:** ayarlar, istatistikler, kapalı yollar, her otoparkın geliri, açık/kapalı durumu, içindeki araçlar ve giriş-çıkış defteri, şarj harcamaları yazılır. Yoldaki araçlar, yayalar ve kazalar kaydedilmez.
- **Yükle:** yeni bir `Simulasyon` kurulur, ayarlar ve istatistik geri yüklenir, yollar kapatılır, otoparktaki araçlar numaraları ve giriş zamanlarıyla yerlerine konur (kalan park süresi ve içindeki insanlar rastgele; insanlar araçtan yeniden iner).
- Dosya yoksa, okunamıyorsa ya da bir satır bozuksa (sayı değil, bilinmeyen yol/otopark) `KayitHatasi` fırlatılır; arayüz bunu yakalayıp uyarı penceresinde gösterir, çalışan simülasyon bozulmaz.

## 6. Ekran ve etkileşimler

Pencere iki bölümdür: solda harita, sağda kontrol paneli. Harita gündüz renklerindedir (yeşil bahçe, kiremit çatı, gri asfalt); panel ve
pencereler koyu zeminde açık yazı, tek vurgu rengi amberdir. Trafik ışığı ve doluluk renkleri işlevseldir (yeşil/sarı/kırmızı).

**Yakınlaştırma ve kaydırma** (`Gorunum`): açılışta bütün şehir görünür. Fare tekeri imlecin altındaki noktayı yerinde tutarak yakınlaştırır
(en çok 5 piksel/birim, en az bütün şehir), sürüklemek haritayı kaydırır; haritanın dışına çıkılamaz. Sürükleme tıklama sayılmaz.

**Yazılar** (`EtiketCizici`) haritayla birlikte küçülmez: yeri haritadan, boyu (13-14 piksel) ekrandan gelir, hepsi koyu kutuda açık yazıdır.
Bekleyen sayısı, bildirim ve bina etiketleri yalnızca yakınlaşınca görünür.

**İki tuval:** alttaki tuvalde yerinde duranlar (binlerce pencere, çizgi) vardır ve yalnızca görünüm ya da elektrik değişince çizilir;
üsttekinde araçlar, insanlar, ışıklar ve yazılar vardır, her karede çizilir. Hepsi her karede çizilseydi ekran saniyede 5 kareye düşüyordu.

**Haritada görünenler**
- Asfalt yollar, kesikli orta çizgi, durma çizgileri; kapalı yolda kırmızı-beyaz bariyer ve "KAPALI".
- Kaza: çapraz duran, dörtlüleri yanan araç; kırmızı şerit, başında bariyer; "ekip yolda" ya da "müdahale 8 sn" etiketi.
- Elektrik kesikken ışıklar gri, binaların pencereleri karanlıktır, şehrin üstüne gölge iner.
- Süs binaları türüne göre ayrılır: evde kiremit beşik çatı, baca ve kapı; ofiste kat kat camlı yüksek cephe ve klimalı düz çatı; dükkanda
  çizgili tente ve vitrin. Hepsinin cephesi güneydedir, gölgesi boyuna göre uzar.
- Şehir parkı: gölet, çevresinde yürüyüş yolu, patikalar, banklar (bazılarında oturan var), ağaçlar ve gezen insanlar.
- Her gelen şeridin durma çizgisinde ışık (parlayan nokta). Bekleyen araç varsa ışığın yanında sayı rozeti.
- Düğmeli yaya geçidi: parlak çizgiler, yaya ışığı, kaldırımda bekleyen ve karşıya geçen yayalar; bekleyen sayısı kutusunun kenarı istek gidince amber olur.
- Binalar: adı, işareti ve içindeki insan sayısı; otoparktan yürüyen ve dönen insanlar.
- Otopark: park yerleri çizgili alan, ad, `dolu/kapasite`, kat sayısı, güncel ücret, doluluğa göre renkli çerçeve ve doluluk çubuğu. Rezerve yerin çerçevesi kesikli amberdir.
- Engelli yerleri mavi (♿), şarj yerleri yeşil (⚡) zeminlidir; engelli aracının tavanında mavi, elektrikli aracınkinde yeşil kare vardır.
- Araçlar: yönüne dönük gövde, ön cam, farlar; fren yaparken kırmızı stop lambaları; dönüşten önce yanıp sönen sinyal. Ambulans beyaz, polis lacivert, itfaiye kırmızı ve merdivenli; üçü de mavi-kırmızı çakarlı.
- Otopark bildirimleri: araç girince (ücretiyle), çıkınca, son yer dolunca, araç geri dönünce (kırmızı) ve otopark kapanıp açılınca girişin üstünde 5 sn görünen balon.
- Seçili aracın etrafında halka ve hedefine kadar kesikli rota çizgisi.

**Kontrol paneli** (üç sekme: Kontrol, İstatistik, Olaylar; saat ve başlat/duraklat hep üstte)
- Takvim saati ve tarihi; "+1 saat" takvimi ileri alır (yoğun saati beklemeden görmek için). Başlat/Duraklat, Yeniden başlat, Ambulans / Polis / İtfaiye gönder, Kaza oluştur, Elektriği kes / ver, Kaydet, Yükle.
- Simülasyon hızı (0,5x-4x); "Hızlı sar" basılıyken 60x (bir gün 24 saniye; haftalık ve aylık raporu görmek için). Trafik yoğunluğu (araç/dk, 10-150; saat katsayısı ve sonuç yanında yazar).
- Hava durumu: Açık / Yağmurlu / Karlı.
- Trafik modu: Sabit süreli / Akıllı. Otopark modu: Klasik / Akıllı.
- İstatistikler: şehirdeki araç, şu an bekleyen araç, ortalama bekleme, park eden, park bulamayan, dolu otoparktan dönen, toplam gelir.
- Son 2 takvim saatinde (120 sn) bekleyen araç sayısı grafiği (LineChart).
- Otopark listesi: doluluk çubukları ve ücretler.
- "Şarj harcama raporu": bugünün saatlerine, bu haftanın ya da bu ayın günlerine göre harcama grafiği, toplam ve liste.
- Olay günlüğü (son olaylar).

**Fare**
- Araca tıkla: seç. Rotası çizilir, yanında hedefini, durumunu, beklemesini, fren mesafesini ve elektrikliyse bataryasını ve içindeki (ya da inip binaya giden) insanların adlarını gösteren balon aracı izler; önündeki kırmızı şerit fren mesafesidir.
  Balondaki "Hedefini değiştir" düğmesine basılınca kapılar ve otoparklar işaretlenir; tıklanan yer aracın yeni hedefi olur (`Simulasyon.hedefDegistir`).
  Akıllı modda seçilen otoparkta yer ayrılır, yer yoksa hedef değişmez; klasik modda araç gidip görür.
- Yaya geçidine tıkla: geçide bir yaya gelir (birkaç tıklamayla ışığa istek gönderilir).
- Otoparka tıkla: penceresi açılır: fareyle döndürülebilen 3D katlar, giriş-çıkış defteri ve kapat/aç düğmesi (kapanınca rezervasyonlu araçlar başka otoparka yönlendirilir).
- Yola (sağ ya da sol) tıkla: açılan menüden yolu kapat/aç ya da 2 takvim saati süren yol çalışması başlat; çalışma bitince yol kendiliğinden açılır. Aynı menüden o yolda kaza oluşturulabilir. Her durumda bütün araçlar yön seçimini yeniler.

## 7. Hocanın 10 kriteri nerede?

| # | Kriter | Nerede |
|---|---|---|
| 1 | Veri saklama | `KayitYoneticisi.kaydet(Simulasyon, Path)` ve `yukle(Path)`: düz metin dosyası |
| 2 | En az 3 class | 72 sınıf/arayüz/enum (bkz. bölüm 3) |
| 3 | Inheritance | `Kavsak`, `SehirGirisi` extends `Dugum`; `Otomobil`, `AcilArac` extends `Arac`; `KatGorunumu2D`, `KatGorunumu3D` extends `KatGorunumu`; `Konut`, `Ofis`, `Dukkan` extends `SusBinasi`; `Ambulans`, `Polis`, `Itfaiye` extends `AcilArac`; `ElektrikliOtomobil` extends `Otomobil` (üç kuşak); `OtoparkDoluHatasi`, `KayitHatasi` extends `Exception`; `Uygulama` extends `Application` |
| 4 | Override / Overload | Override: `Kavsak.gecisIzniVar` / `SehirGirisi.gecisIzniVar`, `getYaricap`; `Otomobil`/`Ambulans`/`Polis`/`Itfaiye` `getMaxHiz`, `getTurAdi`; `AcilArac.oncelikliMi`, `AcilArac.ilerle`; `ElektrikliOtomobil.ilerle`, `sarjIstiyorMu`; `Arac.toString`; kontrolcülerin arayüz metotları; `Uygulama.start`. Overload: `OtoparkYonetimi.otoparkSec(Arac)` ve `otoparkSec(Arac, double)`; `Simulasyon.kazaOlustur()` ve `kazaOlustur(Yol)`; `Simulasyon()` ve `Simulasyon(Harita, long)`; `Istatistik()` ve `Istatistik(...)` |
| 5 | Constructor | Her model sınıfında; `Arac(int id, String renk, double uzunluk)` alt sınıflardan `super(...)` ile çağrılır; `Serit` geometrisini constructor'da hesaplar |
| 6 | Abstract | `Dugum` (getYaricap, gecisIzniVar), `Arac` (getMaxHiz, getTurAdi), `AcilArac`, `KatGorunumu` (guncelle), `SusBinasi` (catiCiz, cepheCiz) |
| 7 | Interface | `Hedef`; `IsikKontrolcusu`; `SabitSureliKontrol` ve `AkilliKontrol` uygular; `Kavsak` hangisinin kullanıldığını bilmeden çağırır |
| 8 | Encapsulation | Bütün alanlar `private`; `Otopark.yerler` dizisine yalnızca `rezerveEt`/`parkEt`/`cik` ile dokunulur (kapasite aşılamaz); `Istatistik` sayaçları yalnızca olay metotlarıyla artar; `Arac` konum/hız değişikliği yalnızca `ilerle` ve paket içi metotlarla |
| 9 | Arayüz | JavaFX: `Uygulama`, `HaritaCizici` (Canvas; yardımcıları `YolCizici`, `OtoparkCizici`, `BinaCizici`, `AracCizici`, `InsanCizici`, `EtiketCizici`, `SehirSusleri`, `HavaCizici`), `KontrolPaneli`, `AracBalonu`, `OtoparkPenceresi`, `RaporPenceresi` |
| 10 | Hata yakalama | `OtoparkDoluHatasi`: `Otopark.parkEt` fırlatır, `Simulasyon` yakalar ve aracı yönlendirir. `KayitHatasi`: `KayitYoneticisi` IOException/NumberFormatException'ı sarar, `Uygulama` yakalayıp uyarı gösterir |

## 8. Testler

`src/test/java/trafik/...` altında JUnit 5. Her testin beklenen sonucu yukarıdaki davranış kurallarından çıkarılmıştır:
takvim ve yoğun saat, otopark kapasitesi/rezervasyon/ücret, engelli yeri kuralı, katların alttan dolması, her yer sayısında yerleşimin sığması, büyük şehirde her kapıdan her yere rota ve trafiğin akması, şarj yeri ve harcama günlüğü, rapor dönemleri, araç hareket kuralı, havanın hıza ve frene etkisi, araç takibi, kırmızı ışıkta durma, rota, yol kapama ve yol çalışması,
sabit ve akıllı ışık kararları, elektrik kesintisinde geçiş sırası, yaya isteği ve iki ışığın yayalara sıra vermesi, acil araç önceliği, acil araca kenara çekilerek yol verme (arkadan ve karşıdan), acil aracın boş yolda kendi şeridinden gitmesi ve
yol verenler bitince şeridine dönmesi, iki acil aracın karşılaşması, kazanın başlangıcından ekibin dönüşüne kadar akışı, sık kazalarda kilitlenme olmaması, acil aracın binadan çıkışı, insanların binaya gidip aynı araca dönmesi,
kavşakta başka yöne dönen öncüye çarpmama, U dönüşünde çizim, otopark seçimi (klasik ve akıllı), dolu otoparkta yönlendirme, kullanıcının seçtiği hedef, park isteğinin korunması ve yolda arama mesafe sınırı,
kaydet/yükle ve bozuk dosya, uzun simülasyonda çarpışma ve kapasite aşımı olmaması.

## 9. Derleme, çalıştırma, paketleme

- Java 21, JavaFX 21, Maven. `mvn test`, `mvn javafx:run`.
- `mvn package` tek jar üretir (`target/akilli-trafik.jar`, JavaFX Windows kütüphaneleri dahil; ana sınıf `trafik.arayuz.Baslat`).
- Windows paketi: `paketle.bat` JDK 21'in `jpackage` aracıyla `--type app-image` üretir: `paket/AkilliTrafik/AkilliTrafik.exe`. Paket çıktıları commit'lenmez.
