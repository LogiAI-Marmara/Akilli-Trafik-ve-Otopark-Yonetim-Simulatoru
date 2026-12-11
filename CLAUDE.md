# CLAUDE.md — bu repoda çalışırken

Bu repo 3 kişilik bir Nesne Yönelimli Programlama dersi projesidir: **Akıllı Trafik ve Otopark Yönetim Simülatörü**.
Tasarım `TASARIM.md`'dedir; hocanın kuralları `PROJE_KURALLARI.md`'dedir. Her işten önce ikisini oku.

## Bağlayıcı kurallar

1. **Tasarıma uy.** Kod `TASARIM.md` ile birebir uyumlu olmalı. Tasarımda olmayan bir sınıf, metot, davranış ya da kayıt alanı eklemeden önce
   `TASARIM.md`'yi güncelle; bir değişiklik bittiğinde belgenin hâlâ kodu doğru anlattığını kontrol et (sınıf tablosu, adım akışı, kriter tablosu).
2. **Hocanın 10 kriteri** (veri saklama, en az 3 class, inheritance, override/overload, constructor, abstract, interface, encapsulation,
   arayüz, hata yakalama) kodda doğal yerlerde karşılanır. Yalnızca kriteri karşılamak için yapay sınıf ya da metot ekleme.
   Bir kriterin yeri değişirse `TASARIM.md` bölüm 7'yi güncelle. `PROJE_KURALLARI.md`'deki "Alınan Kararlar" bölümü (varsa) hocanın kuralı değildir.
3. **Teknoloji sabit:** Java 21, JavaFX, Maven. Uygulama Windows'ta tek jar + `jpackage --type app-image` ile .exe olarak çalışabilmeli.
4. **Kod açıklanabilir olmalı.** Öğrenciler hocaya her sınıfı ve OOP kavramlarının yerini anlatacak, hoca her satırı sorabilir:
   - Ders seviyesinde, sade kod. Stream zinciri, lambda yığını, reflection, gereksiz tasarım kalıbı yok; düz döngü ve `if` tercih edilir.
   - Hareket, yol bulma gibi hesaplar birkaç cümleyle anlatılabilecek yöntemlerle yapılır (bkz. TASARIM.md bölüm 4).
   - Sınıf, metot ve değişken adları **Türkçe ama Türkçe karaktersiz** (`Kavsak`, `gecisIzniVar`). Kullanıcıya görünen metinlerde Türkçe karakter kullanılabilir.
   - Dosya adı ile sınıf adı büyük/küçük harf dahil aynı (ekipte Linux kullananlar var).
   - Yorumlar kısa ve Türkçe; "neden"i anlatır.
5. **Model JavaFX'ten bağımsızdır.** `trafik.model` ve `trafik.kayit` JavaFX import etmez; böylece testlerle denenebilir. Çizim yalnızca `trafik.arayuz`'dadır.
6. **Testler:** Model davranışı için JUnit testleri `src/test/java` altındadır. Yeni davranışın testini yazarken beklenen sonucu önce
   TASARIM.md'deki kuraldan çıkar, sonra testi yaz; testi kodu geçirmek için uydurma. Bütün testler geçmeli (`mvn test`).
   Testlerin geçmesi işin doğru olduğunu kanıtlamaz; uygulamayı açıp gözle de kontrol et.

## Komutlar

Bu bilgisayarda `java` komutu Java 8 olabilir; her şeyi Maven ve JDK 21 ile çalıştır.

```
mvn test            # testler
mvn javafx:run      # uygulamayı aç
mvn package         # target/akilli-trafik.jar (tek jar)
paketle.bat         # Windows app-image: paket/AkilliTrafik/AkilliTrafik.exe
```

`target/` ve `paket/` commit'lenmez.
