# TASARIM — Akıllı Trafik ve Otopark Yönetim Simülatörü

Bu belge projenin tasarımıdır. Kod bu belgeye uyar; tasarım değişirse önce bu belge güncellenir.

## 1. Ne simüle ediliyor?

Yukarıdan bakılan bir şehir: ızgara düzeninde 48 ışıklı kavşak, onları birbirine bağlayan çift yönlü yollar,
şehrin kenarında 28 giriş/çıkış kapısı (kenara varan her yolda bir tane), yol kenarında 8 çok katlı otopark, 10 bina, 8 düğmeli yaya geçidi ve bir park.

- Simülasyonun bir takvimi vardır: 1 simülasyon saniyesi takvimde 1 dakikadır (bir gün 24 dakika sürer). Başlangıç 21 Aralık Pazartesi 06:30.
- Yoğun saatlerde (07-09 ve 17-19) şehre 1,6 kat, gece (23-06) 0,4 kat araç girer.
- Araçlar kapılardan şehre girer. Bir kısmı (%65) park etmek ister, geri kalanı şehirden geçip başka bir kapıdan çıkar.
- Araçlar şeritte sağdan gider, öndeki araca ve kırmızı ışığa göre yavaşlar ve durur.
- Her kavşağa gelmeden önce hedefine giden en kısa yolu hesaplar ve yön seçer (sinyal verir).
- Park etmek isteyen araç otoparka girer, bir süre park eder, sonra çıkıp şehri terk eder.
- Park eden araçtaki insanlar iner, yandaki binaya yürür, sonra dönüp aynı araçla çıkar.
- Şehirdeki bütün insanlar (sürücüler, yolcular, yayalar, parktakiler) tek `Insan` sınıfındandır. Her birinin adı, görünüşü ve o an yaptığı işe uyan bir sözü vardır; tıklanınca profil kutusunda görünür.
- Ambulans hastaneden, polis karakoldan, itfaiye kendi binasından düğmeyle gönderilir; önlerindeki kavşakların ışıkları onlara yeşil yanar. Yolda yaklaştıkları araçlar (iki yönde de) kenara çekilir, acil araç orta çizgi üzerinden geçer.

İki "akıllı" sistem vardır; ikisi de kullanıcı tarafından açılıp kapatılır, böylece fark ekranda görülür:

| Sistem | Klasik mod | Akıllı mod |
|---|---|---|
| Trafik ışıkları | Her yön sırayla 6 sn yeşil (sabit süre) | Bekleyen aracı en çok olan yöne yeşil; kimse beklemiyorsa yeşil uzar, yeşil yön boşalınca erken biter |
| Rota | En kısa yol (uzunluk) | En kısa yol + yoğunluk cezası (şeritteki her araç maliyeti artırır), araçlar sıkışık yoldan kaçar |
| Yaya geçidi | İstek varsa yayalar tur sonunda (son yönden sonra) geçer | Bekleyen yaya sayısı en uzun araç kuyruğuyla karşılaştırılır; yayalar kalabalıksa hemen geçer |
| Otopark | Araç puanı en iyi otoparka (yol + ücret) gider; doluysa kapıdan döner, sıradakini dener | Merkezi yönetim boş yeri olanlar arasından seçip araca yer **rezerve eder**; araç boşuna dolaşmaz |

Her iki modda da: acil araca öncelik, otopark ücretinin doluluğa göre artması (dinamik ücret).

## 2. Harita

Şehri `Harita.sehirKur` kurar (uygulama da testler de bu şehri kullanır). `Harita.izgaraKur` kavşakları, yolları ve kapıları 6 satır,
8 sütunluk ızgaraya dizer; kavşak araları yatayda 260, dikeyde 240 birimdir, kenarlarda 180 ve 130 birim boşluk kalır; harita 2180 x 1460 birimdir.
Kavşaklar soldan sağa, yukarıdan aşağıya numaralanır (K1 sol üst, K8 sağ üst, K48 sağ alt); kapılar Kuzey/Güney 1-8, Batı/Doğu 1-6'dır.
110 yol vardır (82'si kavşaklar arası, 28'i kapı yolu), her biri 2 şerit. Kavşak kutusunun yarı genişliği 22 birimdir.

### Otoparklar ve binalar

"Blok (i, j)": sol üst köşesi i. satır, j. sütundaki kavşak olan blok (0'dan başlar). Otopark bloğun bir kenarındaki şeride, bina başka bir kenarına bakar;
park edenler yola çıkmadan, bloğun içinden yürür.

| Otopark | Blok | Kat x yer = kapasite | Engelli | Şarj | Taban ücret | Binası |
|---|---|---|---|---|---|---|
| Merkez | (1, 3) | 3 x 12 = 36 | 3 | 4 | 30 TL | AVM |
| Çarşı | (2, 2) | 2 x 10 = 20 | 2 | 2 | 30 TL | Karakol |
| Hastane | (3, 5) | 2 x 12 = 24 | 4 | 2 | 20 TL | Hastane |
| Park | (2, 4) | 2 x 10 = 20 | 2 | 2 | 25 TL | Okul |
| Plaza | (0, 5) | 3 x 10 = 30 | 2 | 3 | 12 TL | AVM |
| Kampüs | (4, 2) | 2 x 10 = 20 | 2 | 2 | 10 TL | Okul |
| İstasyon | (0, 1) | 2 x 10 = 20 | 2 | 2 | 10 TL | Karakol |
| Sahil | (3, 0) | 2 x 10 = 20 | 3 | 2 | 10 TL | Hastane |

Şehrin ortasındaki otoparklar (Merkez, Çarşı, Park) pahalı, kenardakiler ucuzdur.

**Park parası ve otopark seçimi**
- Her sürücünün park için günlük 100 ₺'si vardır (`Otomobil.GUNLUK_BAKIYE`), gece yarısı yeniden dolar. Şehre giren sürücü günün bir kısmını harcamış sayılır (10-100 ₺).
  Park ücreti girişte bakiyeden düşer; şarj tutarı düşmez.
- Seçim puanı `yol + ücret x 15`'tir, düşük olan seçilir (`YOL_BIRIMI_PER_LIRA`): 1 ₺ ucuza park etmek için 15 birim fazla yol göze alınır,
  yani merkez ile kenar arasındaki 20 ₺ fark yaklaşık bir buçuk blok yola değer.
- Akıllı modda puandaki ücret güncel ücrettir; klasik modda sürücü doluluğu bilmez, tabeladaki taban ücrete bakar.
- Parası yetmeyen otopark seçilmez. Hiçbirine yetmiyorsa araç yoluna devam eder ve her kavşakta yakınındaki (yol boyunca 400 birim) otoparkları yeniden sorar (otoparklar boşaldıkça ücret düşer);
  bulamadan şehirden çıkarsa "park bulamayan" sayılır.
- Yer ayrılırken söylenen ücret değişmez. Yer ayırmadan (klasik mod) gelip girişte parası yetmeyen araç döner, başka otopark arar.

Ayrıca iki itfaiye vardır. Kazaya, türünün en yakın binasındaki ekip gider (`Harita.binaBul(tur, nokta)`). Başlangıç yoğunluğu 90 araç/dk'dır.

- Otoparklar ve binalar bir şeridin sağ kenarına bağlıdır; otoparka yalnızca o şeritten girilir ve o şeride çıkılır.
- **Otopark yerleşimi** yer sayısından hesaplanır (`Otopark.yerIleri`, `yerIceri`): her katta ortada 20 birimlik koridor, iki yanında
  karşılıklı iki sıra yer vardır. Yer 14 x 24 birimdir, araç boylamasına girer. Kattaki yer sayısı tekse yola yakın sıra bir yer uzundur.
  Sıraların ortasında 22 birimlik giriş boşluğu kalır: araç yoldan buradan koridora girer, yerinin önünde döner (`Otopark.girisYolu`, `cikisYolu`); giren ve çıkan araç boşlukta yan yana sığar;
  inenler koridordan geçip karşı boşluktan binaya yürür (`Otopark.yurumeYolu`).
- **Rampalar:** katlar koridorun iki ucundaki rampalarla bağlıdır; ilerideki uçtan yukarı çıkılır, gerideki uçtan aşağı inilir. Her rampa
  40 birim uzar ve iki kolludur: alt kol yarım kat yükselir, uçtaki düzlükte dönülür, üst kol kalan yarım katı çıkıp üst katın koridoruna bağlanır.
- Araçlar otoparkı alttan doldurur; özel yerler (şarj, engelli) zemin kattadır. Haritada yalnızca zemin kat ve rampalar çizilir: üst kata giden araç
  rampayı çıkıp sonunda haritadan kaybolur, çıkarken inen rampanın başında görünür. Bütün katlar otopark penceresindedir.
- Düğmeli yaya geçitleri sekiz kavşağın birer kolundadır, otoparkların yanında: K20, K21, K28, K19, K6, K10, K39, K35.
- **Park** (`Park`): ortadaki bloktur (2, 3). Göletin çevresinde halka yürüyüş yolu, ona bağlanan dört patika, 12 bank vardır. 22 insan bu yollarda durmadan yürür,
  bankların yarısında biri oturur; trafiği etkilemezler.
- Boş yerlerde süs binaları vardır: parka yakın bloklarda ofisler, sonra dükkanlar, şehrin kenarında bahçeli evler. Süs binaları ve ağaçlar modelde yoktur.

### Geometri
- Şerit, yolun ortasından 7 birim sağa kaydırılmış düz bir çizgidir. Sağ taraf, ilerleme yönü `(dx, dy)` iken `(-dy, dx)` yönüdür (ekranda y aşağı doğru büyür).
- Şerit kavşak tarafında kavşak yarıçapı kadar kısaltılır; kapı tarafında kısaltılmaz.
- Araç şerit üzerindeki konumunu tek bir sayıyla tutar: şeridin başından itibaren ön tamponunun mesafesi (`konum`).
- **Kavşaktan geçiş:** Araç sonraki şeride `konum = -gecisUzunlugu` ile geçer. Konum negatifken araç, eski şeridin bitiş noktasından yeni şeridin başlangıç noktasına
  ikinci dereceden Bezier eğrisiyle çizilir. Kontrol noktası iki şeridin doğrularının kesiştiği köşedir (`Serit.gecisKontrolNoktasi`). Düz gidişte iki noktanın ortasıdır: eğri düz çizgi olur ve araç onu hep aynı hızla geçer.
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
| `Takvim` | sınıf | Simülasyon süresini takvim tarihine ve saatine çevirir; saate göre trafik katsayısını ve havanın ne kadar karanlık olduğunu verir |
| `Kaza` | sınıf, `Hedef` | Şeritteki kaza: kazalı araç, ekip (polis; yaralı varsa ambulans, araç yanıyorsa itfaiye), kalan müdahale süresi, çağrılan çekici |
| `Yol` | sınıf | İki düğüm arasındaki çift yönlü yol: iki şerit, kapalı/açık durumu, süreli yol çalışması (çalışma sürerken yol kapalıdır) |
| `Serit` | sınıf | Tek yönlü şerit: geometri, üzerindeki araçlar (öndekinden arkadakine sıralı), kavşağa en son giren araç, boşluk sorguları |
| `Arac` | **abstract** | Konum, hız, hedef, durum, bekleme süresi, içindeki insanlar (ilki sürücü) ve şu anki işleri (`getEylem`); hareket kuralı (`ilerle`), çizim konumu ve açısı. Soyut: `getMaxHiz()`, `getTurAdi()` |
| `Otomobil` | Arac'tan türer | Normal araç; rastgele renk ve hız, park edebilir; sürücünün günlük park bakiyesi (`odeyebilirMi`, `ode`, `bakiyeYenile` override) |
| `ElektrikliOtomobil` | Otomobil'den türer | Bataryası gittikçe azalan otomobil; azalınca şarj yeri ister, şarj yerinde park ederken dolar |
| `AcilArac` | **abstract**, Arac'tan türer | Göreve giden araç: park etmez, `oncelikliMi()` true döner; kavşaklar ona yeşil yakar, araçlar yol verir. Üssü olan binadan çıkar |
| `Ambulans`, `Polis`, `Itfaiye` | AcilArac'tan türer | Yalnızca boy, hız, renk, ad, üs ve görevle ayrılır |
| `Cekici` | Arac'tan türer | Kazalı aracı şeritten kaldırıp götüren kamyon. Acil araç değildir: sireni yoktur, ışıklarda bekler, ona yol verilmez |
| `YolVerme` | sınıf | Araçların yana kayma kuralları: acil araca kim yol verir, acil araç ne zaman ortadan gider, kazalı aracın yanından kim geçer |
| `HavaDurumu` | enum | ACIK, YAGMURLU, KARLI; her birinin hız ve fren katsayısı |
| `AracDurumu` | enum | YOLDA, PARKA_GIRIYOR, PARKTA, PARKTAN_CIKIYOR, AYRILDI |
| `Bina` | sınıf, `Hedef` | Hastane, karakol...: içindeki insanlar, yola çıkmayı bekleyen acil araçlar, kapısı |
| `BinaTuru` | enum | HASTANE, KARAKOL, ITFAIYE, AVM, OKUL; her birinin adı ve oraya gelenlerin işi (`Eylem`) |
| `Ziyaret` | sınıf | Park eden araçtan inen insanların binaya gidip aynı araca dönmesi: aşaması ve yürüyenlerin yeri |
| `ZiyaretAsamasi` | enum | BINAYA_GIDIYOR, BINADA, ARACA_DONUYOR, BITTI |
| `YayaGecidi` | sınıf | Düğmeli yaya geçidi: bekleyen ve geçen yayalar, ışığa istek, geçiş süresi, çizim konumları |
| `Insan` | sınıf | Şehirdeki her insan. Profili (ad, ten, saç, göz, kıyafet, gözlük, sakal) doğarken rastgele seçilir; yaptığı işi (`Eylem`), o işe uyan sözünü ve haritadaki yerini tutar. Parktakiler kendi yolunda yürür (`gez`, `yuru`); araca ya da binaya girince yeri null olur ama nesne aynıdır |
| `Eylem` | enum | İnsanın yaptığı ya da gittiği iş (hastaneye, okula, işe, alışverişe, eve, park yeri arama, kaza...): ekranda görünen adı ve söz havuzu |
| `SacSekli` | enum | KISA, KIVIRCIK, UZUN, TOPUZ, KEL, BASORTULU |
| `Park` | sınıf | Şehir parkı: gölet çevresindeki yürüyüş yolu, patikalar, banklar ve oradaki insanlar |
| `IsikRengi` | enum | YESIL, SARI, KIRMIZI, SONUK (elektrik kesik) |
| `IsikKontrolcusu` | **interface** | Bir kavşağın yeşilinin ne zaman biteceğine, sıradaki yeşile ve yayaların geçip geçmeyeceğine karar verir |
| `SabitSureliKontrol` | IsikKontrolcusu'nu uygular | Her yöne sırayla 6 sn yeşil; istek varsa tur sonunda yayalar |
| `AkilliKontrol` | IsikKontrolcusu'nu uygular | Bekleyen araç ve yaya sayısına göre karar |
| `Otopark` | sınıf | Bir ya da birkaç katın `ParkYeri` dizisi (`katNo(i)`), rezervasyon, park etme/çıkma, dinamik ücret, araca uygulanacak ücret (`ucretFor`), gelir, açık/kapalı, yer koordinatları |
| `ParkYeri` | sınıf | Tek bir park yeri: tipi ve içindeki araç (boş, rezerve ya da dolu) ve rezervasyonda sabitlenen ücret; bir aracın buraya uygun olup olmadığını söyler |
| `YerTipi` | enum | NORMAL, ENGELLI, SARJ |
| `OtoparkKaydi` | sınıf | Otopark defterinin bir satırı: araç, giriş, çıkış, ücret. Her otopark son 200 kaydını tutar |
| `Bildirim` | sınıf | Otoparkın haritada kısa süre gösterdiği haber: giriş, çıkış, dolu, kapandı |
| `SarjKaydi` | sınıf | Harcama günlüğünün bir satırı: araç, otopark, zaman, kWh, tutar |
| `SarjGunlugu` | sınıf | Bütün şarj kayıtları; bir dönemin kayıtlarını ve dilim (saat/gün) toplamlarını verir |
| `Donem` | enum | GUNLUK, HAFTALIK, AYLIK: bir anın o dönemde olup olmadığını ve hangi dilime düştüğünü söyler |
| `OtoparkDoluHatasi` | Exception'dan türer | Dolu ya da kapalı otoparka park etmeye çalışınca fırlatılır |
| `OtoparkYonetimi` | sınıf | Araca hangi otoparka gideceğini seçer (parası yeten ve puanı en düşük olan; akıllı: yalnızca araca uygun boş yeri olanlar + rezervasyon). `otoparkSec(arac, enFazlaMesafe)` yalnızca yol boyunca o mesafe içindeki otoparklara bakar |
| `Harita` | sınıf | Düğümler, yollar, otoparklar, binalar, park; şehri kurar; en kısa rota (Dijkstra); tıklanan yolu/otoparkı bulur |
| `Istatistik` | sınıf | Giren/çıkan/park eden araç, park bulamayan (park etmek isteyip park edemeden şehirden çıkan), yeniden yönlendirme, gelir, ortalama bekleme |
| `Simulasyon` | sınıf | Bütün modeli bir arada tutar ve `adim(dt)` ile ilerletir; araç ve yaya üretir, kullanıcı komutlarını uygular, tıklanan aracı ve insanı bulur, olay günlüğü tutar |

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
| `OtoparkCizici` | Otoparkın zemin katı: koridor, çizgili yerler, rampalar, rezervasyonlar |
| `EtiketCizici` | Haritadaki bütün yazılar; üst üste binmesinler diye her birine boş yer bulur |
| `InsanCizici` | Bir insanı üstten, profilindeki renklerle çizer |
| `HavaCizici` | Haritanın üstüne yağmur ya da kar çizer |
| `SehirSusleri` | Şehrin süsleri: blokları bölgelere ayırır, süs binalarını ve ağaçları yerleştirir (sabit tohumla rastgele; modelde yoktur) |
| `ParkCizici` | Modeldeki parkın göletini, yollarını, banklarını çizer; süs ağaçlarını dikler |
| `BinaCizici` | Modeldeki binaları ve otoparktan onlara giden yürüme yolunu çizer |
| `SusBinasi` | **abstract** süs binası: gölge ve düzenli pencereler burada; çatı ve cephe soyut metotlardır |
| `Konut`, `Ofis`, `Dukkan` | SusBinasi'ndan türer; kendi çatısını ve cephesini çizer |
| `Agac` | Süs ağacı |
| `AracCizici` | Aracı çizer: gövde, camlar, farlar, stop lambaları, sinyal; acil araçta çakar |
| `KontrolPaneli` | Sağdaki panel: düğmeler, kaydırıcılar, mod seçimleri, istatistikler, grafik, olay günlüğü |
| `OtoparkPenceresi` | Haritada tıklanan otoparkın penceresi: doluluk, kapat/aç, katların görünümü, giriş-çıkış defteri |
| `KatGorunumu` | **abstract**; otoparkın bütün katlarının görünümü. `Platform.isSupported(SCENE3D)` ise 3D, değilse 2D alt sınıfı kurar |
| `KatGorunumu3D` | `SubScene` + `PerspectiveCamera`: beton katlar, aralarındaki rampalar, kenar duvarı, kolonlar, park çizgileri; ölçüler otoparktan gelir. Fareyle döndürülür, kamera yapının tam sığdığı uzaklığa gelir |
| `Arac3D` | 3D otomobil: alçak gövde, geride küçük kabin, 4 tekerlek, farlar; rezervasyon için tel kutu |
| `KatGorunumu2D` | 3D desteklenmiyorsa: her kat karşılıklı iki sıra kutu |
| `RaporPenceresi` | Şarj harcama raporu: dönem seçimi, toplam, çubuk grafik (`BarChart`), harcama listesi |
| `SecimKutusu` | Seçili aracın ya da insanın yanında duran ve onu izleyen açılır kutu: araç balonu ve profil kartları yan yana |
| `AracBalonu` | Aracın bilgileri: hedef, durum, bekleme, inenler nerede |
| `ProfilKutusu` | Seçilen insanın ya da araçtakilerin kartları: resim, ad, iş, söz. Araçta önce sürücü, sonra yolcular |
| `ProfilResmi` | İnsanın 16 x 16 karelik piksel resmi: yüz, saç, sakal ve gözlük desenleri kodda, renkleri insanın özelliklerinden |

## 4. Bir simülasyon adımında olanlar — `Simulasyon.adim(dt)`

Arayüz her karede geçen süreyi hız çarpanıyla çarpar ve en fazla 1/30 sn'lik parçalar halinde `adim` çağırır.

1. `sure += dt`.
2. **Araç üretimi:** `uretimSayaci += dt * suAnkiYogunluk() / 60` (kaydırıcıdaki yoğunluk x `Takvim.yogunlukCarpani`). Sayaç 1'i geçtikçe rastgele bir kapıda (yolu açık ve girişi boşsa) yeni Otomobil doğar.
   %65 ihtimalle park etmek ister (`parkEtmekIstiyor`): `OtoparkYonetimi.otoparkSec` hedef otopark seçer. Park istemiyorsa ya da otopark seçilemezse
   hedefi başka bir kapıdır; park etmek isteyen araç bu isteği park edene ya da şehirden çıkana kadar taşır (aşağıda: yolda arama).
   Yola çıkan her araca (acil araçlar dahil) 1-4 insan biner (`Arac.bindir`); ilki sürücüdür. Her işin 8 sözü vardır; aynı araçtakilere karıştırılıp dağıtılır, kimse öbürünü tekrarlamaz.
   **İnsanların işi** (`Eylem`) her adımda aracınkiyle aynı tutulur (`Arac.getEylem`): kaza yaptıysa kaza; otoparka giriyorsa park ediyor; park etmeye gidiyorsa o otoparkın
   yanındaki binanın işi (hastaneye, okula...); yer bulamadıysa yer arıyor; yoksa aracın kendi amacı. Amaç saate göre seçilir (05-11 iş ya da okul, 11-17 alışveriş ya da gezi,
   sonra ev ya da gezi); otoparktan çıkan araç eve döner. Acil araçtakiler görevdedir, sonra üsse döner. Söz, kişinin sırasına göre o işin havuzundan gelir: iş değişince söz de değişir.
3. **Işıklar:** her `Kavsak.guncelle(dt)`:
   - Gelen şeritlerden birinde acil araç varsa o şerit öncelikli: yeşil başka şeritteyse sarıya geçilir, sarı bitince yeşil ona verilir.
   - Yoksa YESIL fazında `kontrolcu.yesilBitsinMi(...)` true ise SARI'ya geçilir; SARI 1,5 sn sürer, sonra `kontrolcu.sonrakiYesil(...)` yeşil olur.
   - **Yaya geçidi** (`YayaGecidi`): her geçide gündüz dakikada ortalama 10 yaya gelir (araçlar gibi yoğun saatte 1,6, gece 0,4 kat); kullanıcı geçide
     tıklayarak da ekler; yayaların işi de saate göredir (gezen yaya parka gider). 4 yaya birikince ya da ilk gelen 20 sn bekleyince ışığa istek gider. Sarı bitip kavşak boşalınca kontrolcüye
     `yayalarGecsinMi` sorulur: evet ise bütün yönler kırmızı kalır ve bekleyenlerin hepsi 5 sn'de karşıya geçer, sonra yeni yeşil yanar.
     İki yeşil arasında en çok bir kez geçilir. Başlamış geçiş kesilmez; acil araç yaklaşırken yeni geçiş başlamaz.
     Elektrik kesikken istek varsa yayalar kavşağın ilk boş anında (2 sn boş kalınca) geçer, araçlar onları bekler.
4. **Araçlar:** her araç durumuna göre:
   - **YOLDA:** `bosluk` hesaplanır = aracın ön tamponunun gidebileceği en uzak mesafe:
     - öndeki aracın arka tamponuna kadar, 6 birim güvenlik payı bırakarak (öndeki yoksa ve sonraki şerit belliyse, sonraki şeritteki son araca bakılır);
     - aynı şeritten kavşağa benden hemen önce giren araç (öncü) başka yöne dönse de, arka tamponu kavşaktan çıkana kadar ona da güvenlik payı
       bırakılır: başka şeride geçtiği için "öndeki araç" olarak görünmez ama hâlâ önümdedir. İkimizin yolu kavşak girişinde (geldiğimiz şeridin
       sonunda) başlar; iki konum da o noktadan ölçülür. Şerit kavşağa en son gireni, araç da girerken öncüsünü hatırlar. Öncü önümde değilse
       (bir tur atıp aynı şeritten yeniden girdiysem) yok sayılır. Kavşağın içindeyken pay 4 birim büyüktür: dönen aracın köşesi ön tamponundan öne taşar;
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
     Doluluk %40'ın altındaysa araç park etmek ister ve önce şarj yeri olan otoparklar arasından aranır; yoksa normal park yeri aranır.
     Şarj yerine yalnızca bu araçlar girer. PARKTA iken saniyede 0,8 kWh alır (elektrik kesikken şarj durur); otoparktan çıkarken aldığı enerji (kWh başına 9 TL)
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
       otomobil kenara çekilip durur, kavşağa da girmez. Kavşağın içindeki araç durmaz ve çekilmez, önce kavşaktan çıkar; arka tamponu kavşağı 12 birim geçene kadar kenardan ilerler.
       Otopark girişindeki araç da acil araç geçene kadar içeri dönmez.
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
   - **Acil araçlar birbirine değmesin:** görevdeki her acil aracın bulunduğu ve geçeceği şeritler işaretlenir; öbür acil araç rota ararken bunların karşı şeridini
     1500 birim daha uzun sayar (`Harita.ACIL_KARSILASMA_CEZASI`), yani başka yol varsa onu seçer. Yanında kenara çekilmiş araç olan acil araç sağa kaymaz.
   - **Kaza** (`Kaza`; kullanıcı düğmeyle ya da yol menüsünden oluşturur, kendiliğinden olmaz):
     1. Seçilen otomobil olduğu yerde durur, yalnızca onun şeridi kapanır; bütün araçlar yön seçimini yeniler.
        Ekip arkadan geleceği için şerit bir kavşaktan başlamalı ve kazalı aracın arkasında en kalabalık ekip (polis, ambulans, itfaiye) kavşağa taşmadan
        sıralanabilmelidir: araç en az boyların ve aralarındaki güvenlik mesafelerinin toplamı (105 birim) kadar ileride olmalıdır; yanından geçen ışıkta beklemeden şeridine dönebilsin diye şeridin sonuna da 30 birimden (`KAZA_SON_PAYI`) yakın olmaz. Önünde bina ya da otopark girişi olan şeritte kaza olmaz (çıkışları tıkanırdı);
        aynı yolun iki şeridinde aynı anda kaza olmaz (iki yönden kazanın yanından geçenler karşılaşırdı).
        Kazalı araç kaldırıma savrulur (`KAZA_SAVRULMASI`: ortası şeridin sağ kenarına gelir) ve kenarda sayılır: arkadan ya da karşıdan gelen acil araçlar yolun ortasından, yanından geçer.
        Kazaların %30'unda (`YANMA_ORANI`) araç alev alır; alevler müdahale bitince söner.
        Kazaların %50'sinde (`YARALI_ORANI`) yaralı vardır.
     2. Polis karakoldan, yaralı varsa ambulans hastaneden, araç yanıyorsa itfaiye kendi binasından çağrılır; hedefleri kazalı aracın hemen arkasıdır. O şeride yalnızca bu ekip girebilir.
     3. Ekip kazalı aracın arkasında sıraya girer. Hepsi, ekibin kuyruk boyu (araç boyları + güvenlik mesafeleri) içinde durunca 12 sn'lik müdahale başlar.
        Mesafe ekipten hesaplandığı için geliş sırası ve ekibin kalabalığı fark etmez.
     4. Süre dolunca ekip üssüne döner, çekici çağrılır; kazalı araç yerinde, şerit kapalı kalır. (Ekip aracı binaya varınca haritadan çıkar.) Siren, ekip aracı kaza şeridinden çıkıp
        kendi şeridine dönünce susar; daha erken susarsa kenarda duran araçların yanından geçemez.
     5. Ekip gidince kazanın arkasında kalmış araçlar sırayla kazalı aracın yanından geçip yola devam eder: en öndeki sola kayar
        (`KAZAYI_GECME_KAYMASI` = -4,5: sağ kenarı şerit ortasına gelir; karşı şeride taşar ama oradan geçene değmez). O yolda acil araç varken geçişe başlanmaz;
        biri geçerken yola giren acil araç da ortaya kaymaz, yolun ortasına taşmış araç da durup yol vermez, geçişini bitirir. Yoldan ortadan geçen acil aracın arkasındaki otomobil, yanda duran uzun aracı (çekici) da takip mesafesine sayar.
     6. Çekici, kazaya en yakın açık kapıdan girer (`Cekici`). Hedefi kaza olduğu için kapalı şeride girebilir (`Serit.girilebilirMi`); bunun dışında
        normal araç gibi sürer. Kazalı aracın arkasında durunca onu yükler: araç şeritten ve haritadan kalkar, çekicinin üstünde çizilir, şerit açılır,
        çekici rastgele bir kapıdan çıkar.
     Olay yerinde bekleyen ekip kavşaktan geçmeyeceği için ışığı kendine çevirmez.
   - **PARKA_GIRIYOR:** saniyede 60 birimle girişten koridora, oradan yerine (üst kata gidiyorsa rampaya) girer, sonra PARKTA.
   - **PARKTA:** park süresi (60-120 sn, takvimde 1-2 saat) dolunca, inenler dönünce ve otoparktan çıkan başka araç yoksa PARKTAN_CIKIYOR olur.
     Otoparkın yanında bina varsa araç yerine girince içindekiler iner (`Ziyaret`): otoparkın arkasındaki kaldırımdan binaya yürür
     (saniyede 10 birim), içeride kalır ve araç çıkmadan yetişecek kadar önce geri yürür. Aynı `Insan` nesneleri araçtan binanın listesine,
     oradan yine aynı araca geçer.
   - **PARKTAN_CIKIYOR:** yerinden geri çıkıp (üst kattaysa rampadan inip) koridordan girişe ilerler, yola taşmadan bekler; şeritte otopark önü boşsa yerini boşaltıp şeride girer, rastgele bir kapıya yönelir, YOLDA olur.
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
Maliyet = şerit uzunluğu (+ akıllı trafikte şeritteki araç sayısı x 40, acil araç için karşısından acil araç gelecekse + 1500). En küçük toplam maliyetli şerit seçilip komşuları güncellenir;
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
parktaki=Merkez;4;61;yok;0;false;108.9;38.0;62.0   (otopark;park yeri;araç numarası;batarya kWh, elektrikli değilse yok;bu parkta alınan kWh;engelli;giriş;ücret;kalan bakiye)
sarj=Elektrikli #42;Merkez;130.5;21.1          (araç;otopark;zaman;kWh)
otoparkKaydi=Merkez;Otomobil #66;102.1;139.2;40.0   (otopark;araç;giriş;çıkış;ücret)
```

- **Kaydet:** ayarlar, istatistikler, kapalı yollar, her otoparkın geliri, açık/kapalı durumu, içindeki araçlar ve giriş-çıkış defteri, şarj harcamaları yazılır. Araç taşıyan çekici de yazılır (`cekici=numara;yol;yön;konum;çıkacağı kapı;taşınanın numarası;taşınanın rengi`): yüklenince kasasındaki araçla yoluna devam eder. Yoldaki diğer araçlar, yayalar ve kazalar kaydedilmez: yüklenen şehirde kaza yoktur, kazanın kapattığı şerit açıktır, kazaya giden (henüz boş) çekici de gelmez.
- **Yükle:** yeni bir `Simulasyon` kurulur, ayarlar ve istatistik geri yüklenir, yollar kapatılır, otoparktaki araçlar numaraları ve giriş zamanlarıyla yerlerine konur (kalan park süresi ve içindeki insanlar rastgele; insanlar araçtan yeniden iner). Bakiye alanı olmayan eski kayıtta sürücüler tam bakiyeyle yüklenir.
- Dosya yoksa, okunamıyorsa ya da bir satır bozuksa (sayı değil, bilinmeyen yol/otopark) `KayitHatasi` fırlatılır; arayüz bunu yakalayıp uyarı penceresinde gösterir, çalışan simülasyon bozulmaz.

## 6. Ekran ve etkileşimler

Pencere iki bölümdür: solda harita, sağda kontrol paneli. Harita gündüz renklerindedir (yeşil bahçe, kiremit çatı, gri asfalt); panel ve
pencereler koyu zeminde açık yazı, tek vurgu rengi amberdir. Trafik ışığı ve doluluk renkleri işlevseldir (yeşil/sarı/kırmızı).

**Yakınlaştırma ve kaydırma** (`Gorunum`): açılışta bütün şehir görünür. Fare tekeri imlecin altındaki noktayı yerinde tutarak yakınlaştırır
(en çok 5 piksel/birim, en az bütün şehir), sürüklemek haritayı kaydırır; haritanın dışına çıkılamaz. Sürükleme tıklama sayılmaz.

**Yazılar** (`EtiketCizici`) haritayla birlikte küçülmez: yeri haritadan, boyu (13-14 piksel) ekrandan gelir, hepsi koyu kutuda açık yazıdır.
Bekleyen sayısı, bildirim ve bina etiketleri yalnızca yakınlaşınca görünür. Etiketler önem sırasıyla yazılır (köşe yazıları, kapalı yol ve kaza, kapılar, otoparklar,
park, binalar, bildirimler, bekleyen sayıları); yeri doluysa bir-iki satır yukarı ya da aşağı kayar, orası da doluysa o karede yazılmaz.

**Katmanlar:** alttan üste dört katman vardır:
1. şehir tuvali: yerinde duranlar (binlerce pencere, çizgi); yalnızca görünüm değişince çizilir,
2. karanlık: bütün haritayı örten koyu bir dikdörtgen; değişen yalnızca saydamlığıdır,
3. ışık tuvali: ışığı yanan pencereler; şehir tuvaliyle birlikte çizilir, karanlığın üstünde kaldığı için gece parlak görünür,
4. hareket tuvali: araçlar, insanlar, trafik ışıkları ve yazılar; her karede çizilir.

Hepsi her karede çizilseydi ekran saniyede 5 kareye düşüyordu.

**Karanlık** iki nedenle iner ve ikisi aynı dikdörtgendir (`HaritaCizici.karanlikOpakligi`): gece (`Takvim.karanlik`: 18:00-20:00 arasında yavaşça kararır, 05:00-06:30 arasında
aydınlanır) ve elektrik kesintisi. Her biri kalan ışığın yarısını keser; gece kesinti olursa ikisi birden etkiler. Elektrik kesikken ışık tuvali gizlenir.

**Haritada görünenler**
- Asfalt yollar, kesikli orta çizgi, durma çizgileri; kapalı yolda kırmızı-beyaz bariyer ve "KAPALI".
- Kaza: çapraz duran, dörtlüleri yanan araç; alev aldıysa üstünde titreyen alevler; kırmızı şerit, başında bariyer; "ekip yolda", "müdahale 8 sn" ya da "çekici yolda" etiketi.
- Çekici: sarı kabinli, düz kasalı kamyon; yüklediği araç kasasında durur.
- Elektrik kesikken trafik ışıkları gri, bütün pencereler karanlıktır, şehrin üstüne gölge iner. Gece de şehir kararır ama pencerelerin ışıkları yanar.
- Süs binaları türüne göre ayrılır: evde kiremit beşik çatı, baca ve kapı; ofiste kat kat camlı yüksek cephe ve klimalı düz çatı; dükkanda
  çizgili tente ve vitrin. Hepsinin cephesi güneydedir, gölgesi boyuna göre uzar.
- Şehir parkı: gölet, çevresinde yürüyüş yolu, patikalar, banklar (bazılarında oturan var), ağaçlar ve gezen insanlar.
- Her gelen şeridin durma çizgisinde ışık (parlayan nokta). Bekleyen araç varsa ışığın yanında sayı rozeti (kaza olan şeritte yoktur).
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
- İnsana tıkla (parkta, yaya geçidinde ya da otoparktan binaya yürürken): yanında onu izleyen **profil kutusu** açılır: piksel resmi, adı, yaptığı iş ve sözü. Araca binince, binaya girince ya da karşıya geçince kapanır.
- Araca tıkla: seç. Rotası çizilir, yanında hedefini, durumunu, beklemesini, fren mesafesini ve elektrikliyse bataryasını gösteren balon ve içindekilerin profil kartları (önce sürücü) aracı izler;
  park edip inenlerin nerede olduğu balonda yazar, boş araçta profil yoktur. Önündeki kırmızı şerit fren mesafesidir.
  Balondaki "Hedefini değiştir" düğmesine basılınca kapılar ve otoparklar işaretlenir; tıklanan yer aracın yeni hedefi olur (`Simulasyon.hedefDegistir`). Seçerken kutu gizlenir, seçince yeni hedefle geri gelir.
  Akıllı modda seçilen otoparkta yer ayrılır, yer yoksa hedef değişmez; klasik modda araç gidip görür.
- Yaya geçidine tıkla: geçide bir yaya gelir (birkaç tıklamayla ışığa istek gönderilir).
- Otoparka tıkla: penceresi açılır: fareyle döndürülebilen 3D katlar, giriş-çıkış defteri ve kapat/aç düğmesi (kapanınca rezervasyonlu araçlar başka otoparka yönlendirilir).
- Yola (sağ ya da sol) tıkla: açılan menüden yolu kapat/aç ya da 2 takvim saati süren yol çalışması başlat; çalışma bitince yol kendiliğinden açılır. Aynı menüden o yolda kaza oluşturulabilir. Her durumda bütün araçlar yön seçimini yeniler.

- **Kapanma:** araç balonu, profil, yol menüsü, uyarı, otopark ve rapor pencereleri, dışlarında herhangi bir yere (harita ya da panel) tıklanınca kapanır (`Uygulama.acikKutulariKapat`). Haritayı sürüklemek ve tekerlek tıklama değildir.

## 7. Hocanın 10 kriteri nerede?

| # | Kriter | Nerede |
|---|---|---|
| 1 | Veri saklama | `KayitYoneticisi.kaydet(Simulasyon, Path)` ve `yukle(Path)`: düz metin dosyası |
| 2 | En az 3 class | 78 sınıf/arayüz/enum (bkz. bölüm 3) |
| 3 | Inheritance | `Kavsak`, `SehirGirisi` extends `Dugum`; `Otomobil`, `AcilArac`, `Cekici` extends `Arac`; `KatGorunumu2D`, `KatGorunumu3D` extends `KatGorunumu`; `Konut`, `Ofis`, `Dukkan` extends `SusBinasi`; `Ambulans`, `Polis`, `Itfaiye` extends `AcilArac`; `ElektrikliOtomobil` extends `Otomobil` (üç kuşak); `OtoparkDoluHatasi`, `KayitHatasi` extends `Exception`; `Uygulama` extends `Application` |
| 4 | Override / Overload | Override: `Kavsak.gecisIzniVar` / `SehirGirisi.gecisIzniVar`, `getYaricap`; `Otomobil`/`Ambulans`/`Polis`/`Itfaiye`/`Cekici` `getMaxHiz`, `getTurAdi`; `AcilArac.oncelikliMi`, `getEylem`, `ilerle`; `ElektrikliOtomobil.ilerle`, `sarjIstiyorMu`; `Arac.toString`; kontrolcülerin arayüz metotları; `Uygulama.start`. Overload: `OtoparkYonetimi.otoparkSec(Arac)` ve `otoparkSec(Arac, double)`; `Simulasyon.kazaOlustur()` ve `kazaOlustur(Yol)`; `Simulasyon()` ve `Simulasyon(Harita, long)`; `Insan(Random, Eylem)` ve `Insan(Random, Eylem, int)`; `Istatistik()` ve `Istatistik(...)` |
| 5 | Constructor | Her model sınıfında; `Arac(int id, String renk, double uzunluk)` alt sınıflardan `super(...)` ile çağrılır; `Serit` geometrisini constructor'da hesaplar |
| 6 | Abstract | `Dugum` (getYaricap, gecisIzniVar), `Arac` (getMaxHiz, getTurAdi), `AcilArac`, `KatGorunumu` (guncelle), `SusBinasi` (catiCiz, cepheCiz) |
| 7 | Interface | `Hedef`; `IsikKontrolcusu`; `SabitSureliKontrol` ve `AkilliKontrol` uygular; `Kavsak` hangisinin kullanıldığını bilmeden çağırır |
| 8 | Encapsulation | Bütün alanlar `private`; `Otopark.yerler` dizisine yalnızca `rezerveEt`/`parkEt`/`cik` ile dokunulur (kapasite aşılamaz); `Istatistik` sayaçları yalnızca olay metotlarıyla artar; `Arac` konum/hız değişikliği yalnızca `ilerle` ve paket içi metotlarla |
| 9 | Arayüz | JavaFX: `Uygulama`, `HaritaCizici` (Canvas; yardımcıları `YolCizici`, `OtoparkCizici`, `BinaCizici`, `AracCizici`, `InsanCizici`, `EtiketCizici`, `SehirSusleri`, `ParkCizici`, `HavaCizici`), `KontrolPaneli`, `SecimKutusu` (`AracBalonu`, `ProfilKutusu`, `ProfilResmi`), `OtoparkPenceresi`, `RaporPenceresi` |
| 10 | Hata yakalama | `OtoparkDoluHatasi`: `Otopark.parkEt` fırlatır, `Simulasyon` yakalar ve aracı yönlendirir. `KayitHatasi`: `KayitYoneticisi` IOException/NumberFormatException'ı sarar, `Uygulama` yakalayıp uyarı gösterir |

## 8. Testler

`src/test/java/trafik/...` altında JUnit 5. Testler uygulamanın açtığı şehri kullanır; yalnızca tek bir kuralı yalıtan birkaç test bir-iki kavşaklı küçük bir yol kurar.
Her testin beklenen sonucu yukarıdaki davranış kurallarından çıkarılmıştır:
takvim ve yoğun saat, otopark kapasitesi/rezervasyon/ücret, engelli yeri kuralı, katların alttan dolması, her yer sayısında yerleşimin sığması, rampaların sokağa sığması, her kapıdan her yere rota ve trafiğin akması, insanların profili, işi ve sözü, acil araçların hiçbir araca değmemesi, şarj yeri ve harcama günlüğü, rapor dönemleri, araç hareket kuralı, havanın hıza ve frene etkisi, araç takibi, kırmızı ışıkta durma, rota, yol kapama ve yol çalışması,
sabit ve akıllı ışık kararları, elektrik kesintisinde geçiş sırası, yaya isteği ve iki ışığın yayalara sıra vermesi, acil araç önceliği, acil araca kenara çekilerek yol verme (arkadan ve karşıdan), acil aracın boş yolda kendi şeridinden gitmesi ve
yol verenler bitince şeridine dönmesi, iki acil aracın karşılaşması, kazanın başlangıcından ekibin dönüşüne ve çekicinin aracı alıp çıkmasına kadar akışı, yaralıya göre ekip, kazanın arkasında kalanların yanından geçmesi, çekici yoldayken kayıt, gece kararması, yanan kazaya itfaiyenin de gelmesi ve ekibin hangi sırayla dizilirse dizilsin varmış sayılması, sık kazalarda kilitlenme olmaması, acil aracın binadan çıkışı, insanların binaya gidip aynı araca dönmesi,
kavşakta başka yöne dönen öncüye çarpmama, U dönüşünde çizim, otopark seçimi (klasik ve akıllı), bakiyesi yetmeyenin ucuz otoparka gitmesi, ücretin bakiyeden düşmesi, elektrik kesintisinde şarjın durması, bakiyenin gece yarısı yenilenmesi, yer ayrılırkenki ücretin sabit kalması, parası yetmeyen otoparkın seçilmemesi, şeridin sonuna yakın kaza olmaması, dolu otoparkta yönlendirme, kullanıcının seçtiği hedef, park isteğinin korunması ve yolda arama mesafe sınırı,
kaydet/yükle (bakiye dahil, eski kayıt da) ve bozuk dosya, uzun simülasyonda çarpışma ve kapasite aşımı olmaması.

## 9. Derleme, çalıştırma, paketleme

- Java 21, JavaFX 21, Maven. `mvn test`, `mvn javafx:run`.
- `mvn package` tek jar üretir (`target/akilli-trafik.jar`, JavaFX Windows kütüphaneleri dahil; ana sınıf `trafik.arayuz.Baslat`).
- Windows paketi: `paketle.bat` JDK 21'in `jpackage` aracıyla `--type app-image` üretir: `paket/AkilliTrafik/AkilliTrafik.exe` (yaklaşık 160 MB; Java içindedir, başka bilgisayara klasörüyle kopyalanır). Betik JDK 21'i `JAVA_HOME`'da ya da bilinen klasörlerde arar. Paket çıktıları commit'lenmez.
- Kurulum dosyaları: `.github/workflows/paketler.yml` GitHub'ın makinelerinde Windows `.exe`, Linux `.deb` ve `.rpm`, Mac `.dmg` (Apple Silicon ve Intel) üretir; hepsi Java'yı içinde taşır, imzasızdır. Paketlerden önce `mvn test` çalışır; testler geçmezse paket üretilmez.
  Kod `yeni-ozellikler` ya da `main` dalına push'lanınca kendiliğinden çalışır, elle `gh workflow run paketler.yml --ref yeni-ozellikler` ile başlatılır. Linux paketleri temiz sistemlere kurulup açılarak denenir.
- Canlı adres: https://trafik.shikilabs.io. Sayfa `site/` klasöründedir; `site/yayinla.sh` son başarılı paketleri ve sayfayı sunucuya koyar, dosya boyutlarını sayfaya yazar.
