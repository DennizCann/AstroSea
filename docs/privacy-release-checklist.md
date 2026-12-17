# Gizlilik düzenlemesi — 4 Kasım 2026

Bu dosya teknik değişiklikleri ve kod dışında kalan işleri ayırır. Hukuki uygunluk sertifikası değildir.

## Kodda tamamlananlar

- Parola `SharedPreferences` içine yazılmaz. Önceki sürümün `saved_password` kaydı uygulama başlangıcında temizlenir. “E-postamı hatırla” yalnızca e-postayı hatırlar. Firebase oturum yönetimi korunur.
- E-posta doğrulama rotasından e-posta/parola argümanları çıkarıldı. Firebase hesabı kayıt ekranında oluşturulur; doğrulama ekranı mevcut hesabı kullanır. Parola doğrulama ViewModel’ine aktarılmaz.
- Açık kullanıcı kimliği/e-posta içeren tespit edilmiş günlük mesajları temizlendi.
- Uygulama ve web aydınlatma metni TR/EN olarak eşleştirildi. Veri sorumlusu Deniz Can Demir ve iletişim adresi açıklandı; Firebase, Adapty, Groq, Analytics, AdMob/UMP ve Google Play amaçları ayrıldı. Doğrulanmamış fotoğraf yükleme, Crashlytics, Apple ödeme ve genel 5651 zorunluluğu iddiaları çıkarıldı.
- Aydınlatma metni “kabul” yerine “okudum” olarak sunulur. Bu kayıt analiz/reklam/tanıtım izni sayılmaz. Yeni kayıt ve Google girişinde metin sürümü saklanır; eski `kvkk_accepted` alanı uyumluluk için aydınlatma kaydı olarak korunur.
- Google hesap seçimi öncesinde güncel aydınlatma gösterilir; giriş seçeneklerinde metne her zaman erişilebilir.
- Firebase Analytics manifestte ve çalıştırma anında başlangıçta kapalıdır. Profilde ayrı isteğe bağlı tercih açılırsa otomatik ve özel olaylar ölçülür. Kapatmak yeni ölçümü durdurur ve yerel Analytics verisini sıfırlar; geçmiş sunucu verisini silmez. Firebase Analytics reklam depolama/kullanım/kişiselleştirme izinleri kapalı tutulur; AdMob UMP tercihi ayrı kalır.
- Premium **tanıtım bildirimleri** hesap + cihaz bazında ayrı ve başlangıçta kapalıdır. Alarm kurma ve bildirim teslimi sırasında tercih denetlenir. Kapatınca bekleyen alarmlar ve mevcut Premium tanıtım bildirimi kaldırılır. Günlük açılım hatırlatmaları ve uygulama içindeki Premium sayfasının 24 saat kuralı korunur.
- Gizlilik tercihleri ve hatırlanan e-posta cihaz yedeği/cihaz taşıma kapsamından çıkarıldı. Eski bulut yedeklerinin geriye dönük temizlendiği iddia edilmez.
- Hesap silme sonrası yerel Analytics/hatırlanan giriş verileri ve tanıtım tercihi temizlenir. Silme açıklamaları Firebase kapsamını ve ayrı sağlayıcı kayıtlarını açıklar.

## Yayına taşıma

1. Yeni Android sürümü/AAB hazırlanıp yüklenmelidir. Mevcut kurulu sürümler kendiliğinden değişmez.
2. `docs/privacy-policy.html` ile `docs/account-deletion.html` GitHub Pages’e; `public/account-deletion.html` Firebase Hosting’e yayımlanmalıdır. Bu çalışma dosyaları değiştirdi, bunları internete göndermedi. Cloud Function dağıtımı gerekmez.
3. Play Console Veri Güvenliği yanıtları yeni isteğe bağlı Analytics tercihiyle karşılaştırılmalıdır. Analytics isteğe bağlı oldu diye AdMob’un aynı veri türünü toplaması otomatik olarak “isteğe bağlı” sayılmaz; veri türü bazında tüm sağlayıcılar birlikte değerlendirilmelidir.
4. Gerçek cihazda kayıt/e-posta doğrulama, mevcut hesapla giriş, analiz aç/kapat, hesap değiştirince tanıtım tercihinin ayrılığı ve normal günlük bildirimler kontrol edilmelidir. Gerçek hesap silme testi yalnızca silinmesi amaçlanan ayrı hesapta yapılmalıdır.

## Kodun tamamlayamayacağı işler

- **Yurt dışı aktarım:** Firebase/Google, Adapty ve OpenAI için gerçek sözleşme tarafları, işlenen veri grupları, sunucu/alt işleyen ülkeleri ve KVKK madde 9 aktarım mekanizması doğrulanmalı; gerekiyorsa uygun standart sözleşme ve Kuruma bildirim tamamlanmalı. Sadece kayıt ekranındaki onay veya genel bir sağlayıcı DPA’sı bu kontrolün yerine geçmez. Bu çalışma sözleşme imzalamadı ve hukuki uygunluğu doğrulamadı. [KVKK açıklaması](https://www.kvkk.gov.tr/Icerik/2053/Yurtdisina-Aktarim)
- **Sağlayıcı silme süreci:** Firebase otomatik silme dışındaki Adapty, Analytics ve diğer sağlayıcı kayıtlarının taleple silinmesi/saklanması için aşağıdaki prosedür işletilmeli. Otomatik tüm-sağlayıcı silme entegrasyonu eklenmedi.
- **Saklama ve yaş hedefi:** Etkin olmayan hesapların saklama süresi, gerekli yasal ödeme kayıtları, hedef yaş grubu/mağaza beyanı ve çocuk kullanıcı yaklaşımı işletmeci tarafından netleştirilmelidir. Bu çalışma keyfi yaş sınırı veya yasal saklama süresi uydurmadı.
- **Veri minimizasyonu:** Kayıt akışının zorunlu doğum saati/yeri ve soyadı alanları bu sürümde korunmuştur. Bunları yalnızca ilgili astroloji özelliğinde isteyen bir akış ayrı ürün değişikliğidir; yalnızca tarot için zorunlu tutulmaması değerlendirilmelidir.
- VERBİS yükümlülüğü ve Türkiye dışındaki satış bölgelerinin gereklilikleri ayrıca değerlendirilmeli. Kod değişikliği bütün ülkelerde uyumluluk garantisi vermez.

## Veri silme talebini karşılama

1. Talebi destek adresinden alın; yalnızca gerekli kimlik/hesap doğrulamasını yapın. Parola veya kimlik fotokopisini varsayılan olarak istemeyin.
2. Silme öncesinde ilgili sağlayıcı profil/uygulama örneği kimliklerini yalnızca talebi tamamlamak için belirleyin; yeni bir süresiz kişisel veri listesi oluşturmayın.
3. Firebase hesabı ve `users/{uid}` altındaki veriler için mevcut `deleteAccount` işlevini kullanın. Adapty profilini sağlayıcının izin verdiği silme süreciyle ayrıca işleyin. Analytics geçmiş silme talebini ilgili uygulama örneği kimliği ve sağlayıcı araçları üzerinden yönetin; `resetAnalyticsData()` sunucudaki geçmişi silmez. OpenAI/Google teknik kayıtlarına ilişkin talepleri sağlayıcının veri işleme/silme kanallarından takip edin.
4. Yasal saklama zorunluluğu olan kaydı, gerekçesini ve süresini talep sahibine açıklayın; sonucu KVKK başvuru süresi içinde bildirin. Hesap silmenin aboneliği iptal etmediğini hatırlatın.
5. Hangi adımın gerçekten tamamlandığını kaydedin; tüm sağlayıcı verileri silinmeden “her şey silindi” yanıtı vermeyin.

## Hızlı cihaz kontrolü

- Temiz kurulumda Analytics/tanıtım anahtarları kapalı; kullanımı reddetmek açılımı engellemiyor.
- Analiz açıkken DebugView olay alıyor; kapatınca yeni olay gelmiyor. Yeniden başlatınca tercih korunuyor.
- Ücretsiz hesapta tanıtım açık/kapalı ve hesap değiştirme doğru; Android izin reddi tanıtım bildirimi göstermiyor.
- Yeni kayıt doğrulama e-postası alabiliyor; tekrar gönder yeni hesap oluşturmuyor. E-posta veya parola içeren doğrulama rotası yok.
- Günlük bildirim tercihi, elle Premium açma, üyelik ve normal yorum akışı korunuyor.

## Yapılan doğrulama

- Debug Kotlin derlemesi başarılı.
- 60 yerel birim testi geçti; parola saklama/navigasyon, Analytics başlangıç varsayılanları ve yedek dışlamaları için regresyon kontrolleri dahil.
- Android Lint: 0 hata; 325 uyarı ve 10 ipucu (proje genelindeki sonuç, sıfır uyarı iddiası yok).
- Hesap silme portalının JavaScript sözdizimi kontrolü başarılı.
- Gerçek cihaz izin/DebugView/giriş ve silme denemesi yapılmadı. Dış sağlayıcı sözleşmeleri ve canlı panel beyanları bu aşamada değiştirilmedi.
