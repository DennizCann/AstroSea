# AstroSea iOS devri

AstroSea’nın mevcut Android uygulaması ürün ve davranış referansıdır. Hedef, Windows’ta Flutter ve Dart ile iPhone sürümünü geliştirmek. Ortak ekranları ve uygulama mantığını Windows’ta Android emülatöründe doğrula. iOS derleme, imzalama ve cihaz testleri için Mac ve Xcode erişimini erkenden planla. [Flutter platform kurulumu](https://docs.flutter.dev/platform-integration) · [Flutter iOS kurulumu](https://docs.flutter.dev/platform-integration/ios/setup)

- [GitHub deposu](https://github.com/DennizCann/AstroSea)
- [Doğrulanmış başlangıç sürümünün dosyaları](https://github.com/DennizCann/AstroSea/tree/8809332aa557531b51aab7ca95d7ae004e50a8df)
- Android referans projesi `C:\Users\deniz\AndroidStudioProjects\AstroSea`.
- Flutter başlangıç projesi `C:\Users\deniz\AndroidStudioProjects\astrosea_flutter`.

## Başlamadan önce

1. Yeni geliştirme sohbetini `astrosea_flutter` klasörüne bağla ve Android projesini yerel referans olarak kullan. Android’de `git status` ve `git diff` ile açık düzenlemeleri gör. GitHub bağlantısı oraya gönderilmiş dosyaları kapsar.
2. Mevcut Flutter başlangıç projesinden devam et. Android’deki açık düzenlemeleri koru ve Flutter çalışmasını kendi proje klasöründe sürdür.
3. Aktarılacak özellikleri ve iOS için gereken erişimleri belirle. Android emülatöründe geliştirme için Flutter uygulamasına farklı bir Android paket kimliği ver, böylece mevcut uygulamayla yan yana kurulabilsin. Canlı Firebase ortamında değişiklik yapmadan önce entegrasyonu yerelde doğrula.

## Kaynak haritası

| Konu | Başlangıç noktası |
| --- | --- |
| Ürün ve proje özeti | [`README.tr.md`](../README.tr.md), [`README.md`](../README.md) |
| Android ekranları ve akışları | `app/src/main/java/com/denizcan/astrosea/presentation/` ve `MainActivity.kt` |
| Kartlar, açılımlar ve dil kaynakları | `app/src/main/assets/`, `app/src/main/res/values*/`, `functions/data/reading-catalog.json` |
| Kimlik, yorum, üyelik ve hesap silme | `functions/index.js`, `functions/reading-service.js`, `functions/membership-service.js`, `firestore.rules` |
| Abonelik ve gizlilik | `app/src/main/java/com/denizcan/astrosea/billing/`, `docs/membership-rollout.md`, `docs/privacy-policy.html` |

Mevcut Kotlin ve Compose ekranlarını Dart ve Flutter widget’larıyla yeniden oluştururken uygun görselleri, kart verilerini ve ortak sunucu sözleşmelerini kullan. Sunucu işlevlerini yeniden kullanmadan önce kimlik, üyelik ve erişim davranışlarını doğrula. App Store aboneliklerini iOS tarafında ayrıca yapılandır. Anahtarları, imzalama dosyalarını ve yerel yapılandırmayı açık GitHub deposuna ekleme.

İlk teslimde giriş, ana sayfa ve bir tarot açılımını uçtan uca çalıştırmayı hedefle. Kalan ekranları, abonelikleri ve bildirimleri bundan sonra taşı. Mac ve Xcode erişimini ilk incelemede netleştir.
