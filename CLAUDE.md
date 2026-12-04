# CLAUDE.md

Bu repo, Marmara Üniversitesi Nesne Yönelimli Programlama dersi için 3 kişilik bir ekibin projesidir: **Akıllı Trafik ve Otopark Yönetim Simülatörü** (Java 21, JavaFX, SQLite, Maven). Kodu öğrenciler teslim edecek ve hoca her satırı soracak. Bu yüzden yazdığın kod, onu teslim eden öğrencinin baştan sona anlatabileceği kod olmalıdır.

## Önce oku

- `TASARIM.md`: Bağlayıcı tasarım. Bir göreve başlamadan önce ilgili bölümünü oku.
- `PROJE_KURALLARI.md`: Hocanın kuralları. Bu dosyayı değiştirme.

## Tasarıma bağlılık

- `TASARIM.md`'deki sınıf adlarına, `public` metot imzalarına, adım sırasına (5.2), veritabanı şemasına (5.6), ekran yerleşimine (5.8) ve CSS sınıf adlarına (5.9) birebir uy.
- Bunlardan birini değiştirmek gerekiyorsa değiştirme. Kullanıcıya neyin neden değişmesi gerektiğini söyle ve onun kararını bekle. Bu kalemler ekipteki diğer kişilerin koduyla bağlantı noktalarıdır.
- Tasarımda karşılığı olmayan bir sınıf, özellik ya da bağımlılık ekleme. Gerekli görüyorsan öner.
- Yalnızca kullanıcının kendi alanındaki dosyaları değiştir (`TASARIM.md` 10.1). Başka bir kişinin dosyasında değişiklik gerekiyorsa bunu kullanıcıya söyle.
- Metotların içi, `private` yardımcı metotlar ve tasarımda "Serbest alan" denen kısımlar senin ve kullanıcının kararıdır.

## Kod seviyesi

- Kodu ders seviyesinde ve sade yaz. Ders slaytlarındaki tarzda: açık sınıf yapısı, `private` alanlar, getter/setter, klasik `for` ve `if`.
- Kullanma: Stream API, `record`, `Optional`, `var`, ok işaretli `switch` (`->`), text block, kendi generic sınıfını yazmak, reflection, gereksiz tasarım kalıpları. Lambda yalnızca JavaFX olaylarında (buton tıklaması, `Timeline`) kullanılabilir.
- İsimler Türkçe ama Türkçe karakter içermez (`Arac`, `kuyrukUzunlugu`). Kullanıcıya görünen metinler Türkçe karakterlidir.
- Dosya adı ile sınıf adı, büyük/küçük harf dahil, birebir aynı olmalı. Ekipte Linux kullananlar var.
- Yorumları yalnızca kodun ne yaptığını açıklamak için yaz. Karar gerekçesi ya da "şimdilik yeterli" gibi notlar yazma.

## Değişmeyen kurallar

- `simulator.model` paketinde JavaFX import edilmez ve `System.out` kullanılmaz.
- Rastgelelik yalnızca `Simulasyon` içindeki tek `Random` nesnesinden gelir.
- Java kodunda renk ve yazı tipi yazılmaz (`Color.web`, `setFill(Color...)`, renk içeren `setStyle` yok). Görünüm yalnızca `stil.css`'teki sınıflarla verilir.
- Kavşak ve otopark görünümleri JavaFX şekilleriyle çizilir; `Canvas` kullanılmaz.
- Kodda sabit dosya yolu yazılmaz. Yollar `user.home` ve `Paths.get(...)` ile oluşturulur.

## Bir değişiklikten sonra

1. `mvn compile` çalıştır; proje derlenmeli.
2. `simulator.TestSenaryolari` sınıfını çalıştır; bütün testler geçmeli.
3. Kullanıcıya ne yaptığını açıkla: hangi dosyalarda ne değişti, eklenen kod nasıl çalışıyor, kendi alanında hangi OOP kavramı nerede kullanıldı. Hocaya anlatacak olan kullanıcıdır; açıklama onun kodu anlayıp anlatabileceği kadar açık olmalı.
4. Commit, push ve merge işlemlerini yalnızca kullanıcı açıkça isterse yap.
