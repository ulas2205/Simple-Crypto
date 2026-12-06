# SimpleCrypto

Android için basit dosya şifreleme uygulaması. Kasa (vault) dosyası
yoktur; uygulama içinde klasörler oluşturulur, dosyalar ve klasörler
telefon depolamasından bu klasörlere şifreli kopyalanır.

## Kullanım

1. İlk açılışta uygulama parolasını belirleyin (en az 8 karakter;
   büyük harf, küçük harf, rakam ve noktalama zorunlu).
   Parola belirlenirken istenirse "3 yanlış parolada dosyaları kalıcı
   sil" seçeneği işaretlenebilir. Seçenek açıkken 3. yanlış denemede
   tüm şifreli dosyalar kalıcı silinir (uyarı ekranda yazar) ve parola
   sıfırlanır. Bu seçenek yalnızca ilk kurulumda seçilir; sonradan
   değiştirilemez. Kapalıyken sınırsız yanlış deneme yapılabilir.
   Parolayı unutursanız şifreli dosyalar açılamaz; kurtarma yolu yoktur.
2. Ana ekrandan klasör adı yazıp **Klasör oluştur**a basın.
3. Klâsöre girip **Dosya ekle** ile tek/çoklu dosya ya da
   **Klasör ekle** ile bütün bir klasör ağacı seçin.
4. Ekleme bitince uygulama, asıl dosyaların **kalıcı olarak
   silinip silinmeyeceğini** sorar. Silme çöp kutusuna gitmez.
   Silme izni yoksa dosya olduğu yerde kalır ve uygulama bunu yazar.
5. Kayıtlı dosyayı **Çöz** ile seçtiğiniz yere şifresi çözülmüş
   hâliyle kaydedin (dışa aktarım). **Sil** ile şifreli kopyayı
   kalıcı olarak silin.

## Şifreleme

- **AES-256-GCM** (her dosyada rastgele 12 baytlık nonce; bütünlük
  etiketi ile kurcalama fark edilir). Ham AES-CBC yerine GCM seçildi.
- Şifreli dosya ve alt klasör adları diskte rastgele tutulur; asıl
  ad, parola girildikten sonra uygulama içinde görünür.
- Parola girildikten sonra metin/resim dosyaları uygulama içinde
  önizlenebilir; tekli ya da işaretleyerek toplu dışa aktarma
  (şifre çözme) yapılabilir.
- Anahtar, uygulama parolasından **PBKDF2-HMAC-SHA256** ile
  600.000 turda türetilir (256 bit). Tuz rastgele üretilir.
- Şifreli dosyalar uygulamanın özel alanında
  `files/klasorler/<klasör>/` altında `<ad>.enc` olarak tutulur.
- Uygulama kaldırılırsa özel alandaki şifreli kopyalar da silinir.
  Önce **Çöz** ile dışa aktarmanız gerekir.

## Derleme (Windows)

```powershell
powershell -ExecutionPolicy Bypass -File android\build.ps1
```

Çıktı: `android\build\simplecrypto.apk`
(Gerekli: Android SDK build-tools 36, platforms android-37,
Android Studio JDK'su; betik yoksa `simplecrypto.jks` anahtarını
kendisi üretir.)

Kurulum:

```powershell
adb install -r android\build\simplecrypto.apk
```

## Notlar

- İzin: uygulama internet/dahili depolama izni istemez. Dosya ve
  klasör seçimi sistem dosya seçici (SAF) ile olur; seçilen öğeler
  için okuma/yazma izni kalıcı alınmaya çalışılır.
- "3 yanlış parolada sil" yalnızca ilk parola belirlemede
  seçilebilir; açıkken sayaç kalıcı tutulur, doğru parolada sıfırlanır.
- Asıl dosyayı silme, seçici/provider iznine bağlıdır. İzin
  verilmezse uygulama dosyayı silmez, sadece bilgi verir.

## Durum

İlk sürüm (1.0): parola, klasör oluşturma, dosya/klasör ekleme,
asıl dosyayı sorma ile kalıcı silme, çözme (dışa aktarım) ve
kalıcı silme işlevleri içerir.
