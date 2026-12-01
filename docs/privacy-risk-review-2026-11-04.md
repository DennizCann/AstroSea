> Bu rapor değişiklik öncesi incelemedir. Sonraki teknik düzeltmeler ve açık kalan işler [gizlilik yayın kontrol listesinde](privacy-release-checklist.md) kayıtlıdır.

# AstroSea — gizlilik ve yayın öncesi risk değerlendirmesi

İnceleme tarihi: 4 Kasım 2026.

Bu rapor çalışma klasöründeki Android kodu, sunucu kodu, Firestore kural dosyası ve yerel gizlilik metinleri ile resmî kaynakların karşılaştırılmasıdır. Uygulama kodu değiştirilmedi. Canlı Firebase/Analytics/AdMob/Adapty/Play ayarları, imzalanmış sözleşmeler ve yayımdaki AAB bu incelemede doğrulanmadı. Son eklenen Analytics kodu da incelemeye dahildir; mağazadaki eski sürümün aynı olduğu varsayılmamıştır. Bu çalışma hukuki uygunluk belgesi veya sızıntı testi değildir.

## Öncelikli sonuç

Doğrulanmış bir veri sızıntısı veya uygulanmış ceza bulgusu yok. Buna rağmen özellikle yurt dışı aktarımının dayanağı, aydınlatma/rıza ayrımı, erken başlayan ölçüm ve kimlik bilgilerinin uygulama içinde taşınması üzerinde çalışılmalı. Yalnızca metne “kabul ediyorum” eklemek bütün konuları çözmez.

| Öncelik | Bulgu | Ne yapmalıyız? |
| --- | --- | --- |
| Önce | Yurt dışı aktarım metni açık rızaya dayanıyor; uygun aktarım güvenceleri koddan anlaşılamıyor | Gerçek veri akışı ve hizmet sözleşmelerini KVKK m.9 bakımından doğrulamak |
| Önce | Aydınlatma ve rıza tek kabul altında; metinler uyumsuz | Aydınlatmayı ayrı sunmak, gerekiyorsa amaç bazlı rıza almak, web ve uygulamayı eşleştirmek |
| Önce | E-posta/şifre navigasyon adresinde; kişisel bilgiler bazı loglarda | Şifreyi navigasyondan kaldırmak, üretim loglarını temizlemek |
| Önce | Analytics varsayılan toplama; ayrı tercih ve geri çekme kontrolü yok | Hukuki dayanağı belirlemek; rıza gereken ölçümleri tercihten önce başlatmamak |
| Yayın öncesi | Premium tanıtım bildirimleri ayrı kullanıcı tercihi olmadan planlanıyor | Hizmet bildirimleri ve tanıtım bildirimlerini ayırmak |
| Yayın öncesi | Firebase hesap silme var; diğer alıcılar ve saklama süreleri belirsiz | Alıcı bazlı silme/saklama süreci ve doğru kullanıcı açıklaması oluşturmak |
| Tasarım kararı | Bütün kullanıcılar için soyadı, doğum saati ve şehir/ülke zorunlu | Her alanın gerekliliğini değerlendirmek; gerekli bilgiyi ilgili özellikte istemek |
| Yayın kararı | Çocuklara yönelik olmadığı yazıyor; yaşa uygun akış doğrulanmadı | Hedef yaş/ülkeler ve reklam-veri ayarlarını tutarlı belirlemek |

## 1. Yurt dışı aktarım: sözleşme ve yapılandırma kontrolü gerekli

**Kanıt:** [KvkkTexts.kt](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/util/KvkkTexts.kt:109) Firebase aktarımını teknik zorunluluk ve kayıt ekranındaki açık rızayla açıklıyor. Metin aynı dayanağı hukuki sebep bölümünde tekrar ediyor. Firebase, Adapty ve diğer alıcılar bakımından hangi KVKK aktarım mekanizmasının kurulduğu dosyalardan görülemiyor.

**Değerlendirme:** KVKK'nın güncel açıklamasında yeterlilik, uygun güvenceler ve arızi istisnalar birbirinden ayrılıyor. Sürekli bulut kullanımını sadece arızi aktarım için öngörülen açık rıza istisnasına dayandırmak yeterli kabul edilemez. Sözleşmelerin mevcut olup olmadığını bilmeden hukuka aykırı aktarım gerçekleştiği sonucuna da varılamaz. Bir sağlayıcının AB standart sözleşmesi sunması, tek başına Türk KVKK standart sözleşmesinin kurulduğunu göstermez.

**İş:** Google/Firebase, Adapty ve gerçekten kişisel veri alan diğer hizmetler için sözleşme tarafı, veri bölgesi, alt işleyenler, saklama süresi ve aktarım güvencesini çıkarmak; gereken sözleşme/bildirim işlemlerini uzmanla doğrulamak. Sadece metin değişikliğiyle kapanacak bir konu değildir.

Kaynak: [KVKK — Yurt Dışına Aktarım](https://www.kvkk.gov.tr/Icerik/2053/Yurtdisina-Aktarim).

## 2. Aydınlatma, açık rıza ve metinlerin doğruluğu

**Kanıt:** [KvkkTexts.kt](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/util/KvkkTexts.kt:30) “okudum ve kabul ediyorum” ifadesini kullanıyor. Kayıt akışı `kvkk_accepted` ve tarih saklıyor; ayrı amaçlara ait tercihler ve kabul edilen metnin sürümü görünmüyor. Google girişinde kullanıcı belgesi bu işlemden önce oluşturulabiliyor. [Uygulama içi metin](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/util/KvkkTexts.kt:67) veri sorumlusunu marka olarak tanımlıyor; gerçek kişi işletmecinin kimliği yeterince açık değil. [Web politikası](C:/Users/deniz/AndroidStudioProjects/AstroSea/docs/privacy-policy.html:81) Adapty, Groq ve Analytics'i listelerken uygulama içi alıcı açıklaması bunları aynı açıklıkta kapsamıyor. Uygulama içi metinde tarot için fotoğraf yükleme, Crashlytics, Apple ödeme ve genel 5651 log zorunluluğu gibi doğrulanmamış/genel ifadeler de bulunuyor.

**İş:** Gerçek veri sorumlusu kimliği ve iletişimi açıkça yazılmalı. Veriler, amaçlar, hukuki sebepler, alıcılar ve haklar doğru ve anlaşılır açıklanmalı; metinler tek doğrulanmış veri envanterine dayanmalı. Aydınlatma için “bilgilendirildim/okudum” ile gerekli açık rıza ayrı tutulmalı. Her işleme faaliyeti için otomatik olarak rıza istenmemeli. Rıza gerektiren işlemlerde ayrı, belirli ve geri alınabilir tercih uygulanmalı; sürüm/tarih/amaç kaydı tutulmalı. İlk veri aktarımından önce erişilebilir kısa bilgilendirme sağlanmalı.

Kaynaklar: [KVKK'nın 2026/347 sayılı ilke kararına ilişkin duyurusu](https://www.kvkk.gov.tr/Icerik/8710/veri-sorumlulari-tarafindan-acik-riza-ve-aydinlatma-metinlerinin-ayri-ayri-duzenlenmesi-gerektigi-hakkinda-kisisel-verileri-koruma-kurulunun-18-02-2026-tarihli-ve-2026-347-sayili-ilke-kararina-iliskin-kamuoyu-duyurusu), [Aydınlatma duyurusu](https://www.kvkk.gov.tr/Icerik/6765/AYDINLATMA-YUKUMLULUGUNUN-YERINE-GETIRILMESI-HAKKINDA-KAMUOYU-DUYURUSU).

## 3. Şifre taşıma ve kişisel bilgi içeren loglar

**Kanıt:** [AuthScreen.kt](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/presentation/auth/AuthScreen.kt:70) e-posta ve şifreyi navigasyon yoluna ekliyor. [Screen.kt](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/navigation/Screen.kt:6) aynı türden bir rota tanımlıyor. [EmailValidationViewModel.kt](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/presentation/auth/EmailValidationViewModel.kt:67) e-postayı logluyor; bazı başka sınıflar UID logluyor. Release yapılandırmasında bunları otomatik kaldıran etkin küçültme görünmüyor.

**Değerlendirme:** Bu, internet üzerinden yayımlanmış şifre veya kanıtlanmış bir sızıntı bulgusu değildir. Ancak şifreyi ekran adresine/saklanabilir navigasyon durumuna taşımak gereksiz maruziyettir. Logcat de herkese açık değildir; yine de kişisel bilgi yazılmamalı.

**İş:** Şifreyi rota ve kayıtlı ekran durumundan kaldırmak; kimlik doğrulamayı uygun kısa ömürlü bellek akışında yürütmek. Üretim loglarından e-posta/UID ve hassas hata içeriklerini ayıklamak. Kayıt, geri dönüş, ekran döndürme ve süreç yenilenmesinde şifrenin adres veya kalıcı duruma taşınmadığını doğrulamak.

Kaynak: [Android — Log Info Disclosure](https://developer.android.com/privacy-and-security/risks/log-info-disclosure).

## 4. Analytics ve üçüncü taraf SDK başlangıcı

**Kanıt:** [AndroidManifest.xml](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/AndroidManifest.xml:10) içinde Firebase Analytics toplamayı varsayılan kapatan ayar yok. Kodda `setAnalyticsCollectionEnabled` / Analytics rıza yönetimi bulunmadı. [AstroSeaApplication.kt](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/AstroSeaApplication.kt:30) Adapty'yi uygulama başlangıcında etkinleştiriyor. [Yeni ölçümler](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/util/AppAnalytics.kt:9) özel parametrelere profil/yorum metni eklemiyor; SDK'nın otomatik verileri ve uygulama örneği tanımlayıcıları bundan ayrı.

**İş:** Hangi SDK verisinin hizmet için gerekli, hangisinin analiz/reklam amacıyla işlendiğini belirlemek. Rıza gereken ülkeler/işlemler için toplamayı tercih öncesinde kapatıp tercihle başlatmak ve geri çekme imkânı sağlamak. AdMob UMP akışı tek başına bütün SDK'ların ve bütün ülkelerin yükümlülüklerini karşılıyor varsayılmamalı. Adapty'nin gerekli abonelik işlemleriyle isteğe bağlı ölçümleri ayrıca değerlendirilmeli. Analytics'in ücretsiz olması hukuki yükümlülükleri ortadan kaldırmaz.

Kaynaklar: [Firebase — Veri toplamayı yapılandırma](https://firebase.google.com/docs/analytics/android/configure-data-collection), [KVKK mobil uygulama rehberi](https://kvkk.gov.tr/SharedFolderServer/CMSFiles/8ba209bb-fa93-4479-84f0-dd55aac97a0f.pdf).

## 5. Tanıtım bildirimleri ve hizmet bildirimleri

**Kanıt:** [MainActivity.kt](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/MainActivity.kt:920) uygulama kapanırken uygun ücretsiz kullanıcılar için Premium hatırlatması planlıyor. Profilde günlük bildirim ayarı var; Premium tanıtımını ayrı kabul/ret ettiren tercih bulunmadı. Reklam sayfasının uygulama içinde açılmasıyla telefona tanıtım bildirimi göndermek farklı akışlardır.

**İş:** Günlük açılım hatırlatması, hesap/hizmet mesajı ve Premium tanıtımı birbirinden ayrılmalı. Tanıtım için gereken hukuki dayanak ve izin belirlenmeli; kullanıcı tanıtımı kapatırken hizmet bildirimlerini koruyabilmeli. Android bildirim izni tek başına bütün amaçlara verilmiş pazarlama rızası sayılmamalı.

Kaynak: [KVKK — Mobil uygulama anlık bildirim duyurusu](https://www.kvkk.gov.tr/Icerik/8578/mobil-uygulamalar-uzerinden-gonderilen-anlik-bildirimlere-iliskin-kamuoyu-duyurusu).

## 6. Hesap silme, alıcılar ve saklama süreleri

**Olumlu kanıt:** [Sunucudaki deleteAccount](C:/Users/deniz/AndroidStudioProjects/AstroSea/functions/index.js:175) Firebase kullanıcı belgesini alt koleksiyonlarıyla ve Auth hesabıyla siliyor. Uygulama içi ve [web'de silme akışı](C:/Users/deniz/AndroidStudioProjects/AstroSea/public/account-deletion.html) var; web sayfası hesap silmenin aboneliği iptal etmediğini açıklıyor.

**Açık konu:** İşlevde Adapty profili silme/anonimleştirme, Analytics kimliği sıfırlama veya alıcılara silme talebi süreci yok. Bu servislerin bütün kayıtlarının süresiz veya hukuka aykırı tutulduğunu göstermez; servis bazlı inceleme gerektirir. Yerel metinlerde kategori bazlı somut saklama süreleri ve zorunlu saklama istisnaları yeterince net değil. Android yedekleme kuralları da örnek varsayılan hâlde; hangi uygulama verisinin yedeğe girdiği ayrıca görülmeli.

**İş:** Profil/yorumlar, abonelik-muhasebe kayıtları, analitik ve güvenlik logları için saklama tablosu oluşturmak. Hukuken gerekli tutulan kayıtları gerekçesiyle ayırmak; diğer alıcılara silme/anonimleştirme prosedürünü belirlemek. Google Play'deki silme URL'sinin canlı çalıştığını doğrulamak. Kullanıcıya silmenin gerçek kapsamı ve süresi doğru açıklanmalı; “her yerde bütün kayıtlar anında silinir” sözü verilmemeli.

Kaynaklar: [Google Play — Hesap silme gereksinimleri](https://support.google.com/googleplay/android-developer/answer/13327111), [Adapty veri işleme sözleşmesi](https://adapty.io/data-processing-agreement/), [Firebase gizlilik ve saklama bilgileri](https://firebase.google.com/support/privacy).

## 7. Gereken kadar veri toplama ve yaş politikası

**Kanıt:** [Profil kontrolü](C:/Users/deniz/AndroidStudioProjects/AstroSea/app/src/main/java/com/denizcan/astrosea/presentation/profileCompletion/ProfileCompletionViewModel.kt:145) soyadı, doğum tarihi/saati ve şehir/ülke tamamlanmadan ana akışa izin vermiyor. Buna karşılık güncel tarot isteği kart kimlikleri, açılım ve dil içeriyor; bu profil alanlarını Groq'ya göndermiyor. Doğum haritasının gereksinimleri, bütün tarot kullanıcılarının gereksinimleriyle aynı değil. Web politikası 13 yaş altını hedeflemediğini söylüyor; incelenen tarih/profil akışında bu yaşla ilgili bir kontrol bulunmadı.

**İş:** Her alanın hangi özelliğe gerçekten gerektiğini belirlemek; takma ad veya ad yeterliyse soyadı zorunluluğunu kaldırmayı değerlendirmek. Doğum haritası verilerini özellik kullanılırken istemek veya gerekliliğini gerekçelendirmek. Hedef yaş grubunu netleştirip mağaza hedef kitle beyanı, içerik/reklam ayarları, yaşa uygun akış ve gerektiğinde ebeveyn sürecini uyumlu kurmak. “13 yaş altına yönelik değildir” ifadesi tüm ülke ve yükümlülükleri kendiliğinden çözmez.

Kaynak: [KVKK — Mobil uygulamalarda mahremiyet rehberi](https://kvkk.gov.tr/SharedFolderServer/CMSFiles/8ba209bb-fa93-4479-84f0-dd55aac97a0f.pdf).

## 8. Abonelik, fal anlatısı ve mağaza beyanı

**Olumlu kanıt:** Premium onay penceresi ürün fiyatı/dönemini gösteriyor; abonelik koşulları otomatik yenilemeyi ve Play üzerinden iptali açıklıyor. Profilde abonelik yönetimi bağlantısı var. Sunucu promptu kartları kesin bilgi, hastalık/ölüm veya garantili kazanç olarak sunmayı yasaklıyor.

**Doğrulanacaklar:** Gerçek cihazda üç planın toplam fiyatı ve döneminin, iptal/geri yükleme/yenileme açıklamalarının anlaşılır olması; Play'deki hedef kitle, reklam, Veri Güvenliği ve hesap silme beyanlarının son sürümle eşleşmesi. Bir tüketici uyuşmazlığında Play ödeme ekranının varlığı geliştiricinin bütün yükümlülüklerini kaldırmaz. Üretken yorumlarda prompt sınırlaması garanti değildir; sağlık/para/ilişki temalı örnekler yayın öncesi gözden geçirilmeli. Tüm ülkeler için hukuki uygunluk bu incelemede doğrulanmadı.

Kaynaklar: [Google Play abonelik politikası](https://support.google.com/googleplay/android-developer/answer/9900533), [Ticaret Bakanlığı abonelik rehberi](https://tuketici.ticaret.gov.tr/yayinlar/tuketici-bilgi-rehberi/abonelik-sozlesmeleri-hakkinda-bilgilendirme), [Google Play kullanıcı verileri politikası](https://support.google.com/googleplay/android-developer/answer/10144311).

## Mevcut olumlu temel ve kontrol sınırları

- Yerel Firestore kuralları kullanıcı verisini UID sahibiyle sınırlıyor; sunucuya ait üyelik/kota belgeleri istemciye kapalı. Canlıdaki kural sürümü ayrıca kontrol edilmeli.
- Groq gizli anahtarı sunucu secret olarak kullanılıyor. Güncel istek şeması profil/e-posta/doğum bilgilerini istemiyor; eski sürüm uyumluluk yolu ayrıca mevcut.
- Reklam yüklemesi UMP kontrolünden geçiyor ve reklam tercihlerini yeniden açma yolu bulunuyor. Türkiye/KVKK ile diğer ülkelerin tüm şartlarının sağlandığı bu tespitten çıkarılamaz.
- Kart ödemeleri uygulamanın kendi veritabanına yazılmıyor.
- Hesap silme işlevi ve web sayfası mevcut; kapsamı yukarıdaki alıcı bazlı süreçle tamamlanmalı.
- IP işlenmesi otomatik olarak ihlal veya sabit tazminat değildir. Firebase Auth ve AdMob gibi hizmetler IP işleyebilir; Analytics ise kendi açıklamasına göre IP adreslerini kaydetmez/saklamaz. Hizmetleri aynı davranıyormuş gibi tarif etmemek gerekir. [AdMob veri açıklaması](https://developers.google.com/admob/android/privacy/play-data-disclosure), [Firebase gizlilik bilgileri](https://firebase.google.com/support/privacy), [Analytics veri koruma açıklaması](https://support.google.com/analytics/answer/6004245).

## Uygulama planı

1. **Teknik düzeltme:** Şifreyi navigasyon adresinden kaldırmak; kişisel logları temizlemek. Kayıt/giriş ve doğrulama akışını tekrar kontrol etmek.
2. **Küçük veri envanteri:** Veri → amaç → alıcı → hukuki dayanak → ülke → saklama/silme şeklinde tabloyu tamamlamak. Gerçek veri sorumlusunu ve hedef yaş grubunu belirlemek.
3. **Dış teyit:** KVKK m.9 aktarım güvenceleri ve gerekli sözleşme/bildirimler için hizmet sağlayıcı belgelerini ve hukukçu değerlendirmesini almak. VERBİS durumunu ayrıca teyit etmek; vergi istisnası veya küçük geliştirici olmak bütün KVKK yükümlülüklerinden muafiyet değildir. [KVKK sicil istisnaları](https://www.kvkk.gov.tr/Icerik/2044/Veri-Sorumlulugu-Siciline-Kayit-Istisnalari).
4. **Tercihler ve metinler:** Aydınlatma/rıza ayrımı, Analytics'in gerekli tercih kontrolleri ve tanıtım bildirimi ayarını uygulamak; TR/EN uygulama-web metinlerini gerçek akışa göre eşitlemek. Eski kabulü yeni amaçlar için verilmiş rıza gibi kullanmamak.
5. **Silme ve yayın kontrolü:** Alıcı bazlı silme/saklama süreci, gerçek cihazda veri akışı ve abonelik kontrolleri, canlı Play beyanlarının eşleşmesi. Sonra yeni AAB yayımlamak.

İlk ve dördüncü adımlardaki kod işleri yapılabilir; sözleşme imzalama, hukuki dayanak seçimi, resmi bildirim ve işletmeci kimliği konusunda geliştiricinin ve gerektiğinde uzman hukukçunun kararı gerekir. Bu dış teyitler sonuçlanmadan kesin hukuki uygunluk veya sıfır ceza riski sözü verilemez.
